import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useMemo, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type { BusinessUnitItem } from "@/features/master/services/master-service";
import type {
  CreateCashTransferBody,
  CreateExpenseBody,
  CreateOwnerWithdrawalBody,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  getListCashBalancesQueryKey,
  getListCashTransactionsQueryKey,
  getListCashTransfersQueryKey,
  getListExpensesQueryKey,
  getListOwnerWithdrawalsQueryKey,
  useCreateCashTransfer,
  useCreateExpense,
  useCreateOwnerWithdrawal,
  useListCashBalances,
  useListCashTransactions,
  useListCashTransfers,
  useListExpenses,
  useListOwnerWithdrawals,
} from "@/shared/api/generated/client/keuangan/keuangan";
import { useListBusinessUnits } from "@/shared/api/generated/client/master/master";
import {
  generateClientUuid,
  interpretFinanceMutationResponse,
  type CashBalanceRecord,
  type CashTransactionRecord,
  type CashTransferRecord,
  type ExpenseRecord,
  type OwnerWithdrawalRecord,
} from "../services/finance-service";

export function useFinanceWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";

  const [selectedUnitId, setSelectedUnitId] = useState<string>("");
  const [txnTypeFilter, setTxnTypeFilter] = useState<string>("");
  const [expenseClientUuid, setExpenseClientUuid] = useState<string>(() =>
    generateClientUuid(),
  );
  const [withdrawalClientUuid, setWithdrawalClientUuid] = useState<string>(() =>
    generateClientUuid(),
  );
  const [transferClientUuid, setTransferClientUuid] = useState<string>(() =>
    generateClientUuid(),
  );
  const [expenseFailed, setExpenseFailed] = useState<boolean>(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const authFetchOptions = token
    ? { headers: bearerAuthHeaders(token) }
    : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token), retry: false },
    fetch: authFetchOptions,
  });

  const balancesQuery = useListCashBalances(undefined, {
    query: { enabled: Boolean(token) && isOwner, retry: false },
    fetch: authFetchOptions,
  });

  const transactionsQuery = useListCashTransactions(
    {
      business_unit_id: selectedUnitId || undefined,
      txn_type: txnTypeFilter || undefined,
      page: 1,
      per_page: 50,
    },
    {
      query: { enabled: Boolean(token) && isOwner, retry: false },
      fetch: authFetchOptions,
    },
  );

  const expensesQuery = useListExpenses(
    {
      business_unit_id: selectedUnitId || undefined,
      page: 1,
      per_page: 25,
    },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  const withdrawalsQuery = useListOwnerWithdrawals(
    {
      business_unit_id: selectedUnitId || undefined,
      page: 1,
      per_page: 25,
    },
    {
      query: { enabled: Boolean(token) && isOwner, retry: false },
      fetch: authFetchOptions,
    },
  );

  const transfersQuery = useListCashTransfers(
    { page: 1, per_page: 25 },
    {
      query: { enabled: Boolean(token) && isOwner, retry: false },
      fetch: authFetchOptions,
    },
  );

  useEffect(() => {
    const statuses = [
      unitsQuery.data?.status,
      balancesQuery.data?.status,
      transactionsQuery.data?.status,
      expensesQuery.data?.status,
      withdrawalsQuery.data?.status,
      transfersQuery.data?.status,
    ];
    if (statuses.includes(423)) markLocked();
    else if (statuses.includes(401)) clearSession();
  }, [
    unitsQuery.data,
    balancesQuery.data,
    transactionsQuery.data,
    expensesQuery.data,
    withdrawalsQuery.data,
    transfersQuery.data,
    markLocked,
    clearSession,
  ]);

  const units: BusinessUnitItem[] =
    unitsQuery.data?.status === 200 ? unitsQuery.data.data.data : [];
  const balances: CashBalanceRecord[] =
    balancesQuery.data?.status === 200 ? balancesQuery.data.data.data : [];
  const transactions: CashTransactionRecord[] =
    transactionsQuery.data?.status === 200
      ? transactionsQuery.data.data.data
      : [];
  const expenses: ExpenseRecord[] =
    expensesQuery.data?.status === 200 ? expensesQuery.data.data.data : [];
  const withdrawals: OwnerWithdrawalRecord[] =
    withdrawalsQuery.data?.status === 200
      ? withdrawalsQuery.data.data.data
      : [];
  const transfers: CashTransferRecord[] =
    transfersQuery.data?.status === 200 ? transfersQuery.data.data.data : [];

  const unitNameById = useMemo(() => {
    const map = new Map<string, string>();
    if (unitsQuery.data?.status === 200) {
      for (const u of unitsQuery.data.data.data) {
        if (u.id && u.name) map.set(u.id, u.name);
      }
    }
    return map;
  }, [unitsQuery.data]);

  const createExpenseMutation = useCreateExpense({ fetch: authFetchOptions });
  const createWithdrawalMutation = useCreateOwnerWithdrawal({
    fetch: authFetchOptions,
  });
  const createTransferMutation = useCreateCashTransfer({
    fetch: authFetchOptions,
  });

  const invalidateFinanceQueries = async () => {
    await queryClient.invalidateQueries({
      queryKey: getListExpensesQueryKey(),
    });
    if (isOwner) {
      await queryClient.invalidateQueries({
        queryKey: getListCashBalancesQueryKey(),
      });
      await queryClient.invalidateQueries({
        queryKey: getListCashTransactionsQueryKey(),
      });
      await queryClient.invalidateQueries({
        queryKey: getListOwnerWithdrawalsQueryKey(),
      });
      await queryClient.invalidateQueries({
        queryKey: getListCashTransfersQueryKey(),
      });
    }
  };

  const resetExpenseUuid = () => {
    setExpenseClientUuid(generateClientUuid());
    setExpenseFailed(false);
  };

  const handleRecordExpense = async (
    bodyWithoutUuid: Omit<CreateExpenseBody, "client_uuid">,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createExpenseMutation.mutateAsync({
        data: { ...bodyWithoutUuid, client_uuid: expenseClientUuid },
      });
      const result = interpretFinanceMutationResponse<ExpenseRecord>(response);
      if (result.kind === "success") {
        setExpenseFailed(false);
        setActionSuccess(
          result.idempotentReplay
            ? `Pengeluaran #${result.value.id} sudah tercatat sebelumnya (idempoten).`
            : `Pengeluaran operasional #${result.value.id} berhasil dicatat.`,
        );
        setExpenseClientUuid(generateClientUuid());
        await invalidateFinanceQueries();
        return true;
      }
      if (result.kind === "session_locked") {
        setExpenseFailed(true);
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        setExpenseFailed(true);
        clearSession();
        return false;
      }
      setExpenseFailed(true);
      setActionError(result.message);
      return false;
    } catch {
      setExpenseFailed(true);
      setActionError(
        "Gagal mengirim pengeluaran ke server. Gunakan 'Coba Kirim Ulang' dengan ID transaksi yang sama.",
      );
      return false;
    }
  };

  const handleRecordWithdrawal = async (
    bodyWithoutUuid: Omit<CreateOwnerWithdrawalBody, "client_uuid">,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createWithdrawalMutation.mutateAsync({
        data: { ...bodyWithoutUuid, client_uuid: withdrawalClientUuid },
      });
      const result =
        interpretFinanceMutationResponse<OwnerWithdrawalRecord>(response);
      if (result.kind === "success") {
        setActionSuccess(
          `Penarikan rumah tangga #${result.value.id} berhasil dicatat.`,
        );
        setWithdrawalClientUuid(generateClientUuid());
        await invalidateFinanceQueries();
        return true;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      setActionError(result.message);
      return false;
    } catch {
      setActionError("Tidak dapat terhubung ke server saat mencatat penarikan.");
      return false;
    }
  };

  const handleRecordTransfer = async (
    bodyWithoutUuid: Omit<CreateCashTransferBody, "client_uuid">,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createTransferMutation.mutateAsync({
        data: { ...bodyWithoutUuid, client_uuid: transferClientUuid },
      });
      const result =
        interpretFinanceMutationResponse<CashTransferRecord>(response);
      if (result.kind === "success") {
        setActionSuccess(
          `Transfer kas antarunit #${result.value.id} berhasil dicatat secara atomik.`,
        );
        setTransferClientUuid(generateClientUuid());
        await invalidateFinanceQueries();
        return true;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      setActionError(result.message);
      return false;
    } catch {
      setActionError("Tidak dapat terhubung ke server saat mencatat transfer kas.");
      return false;
    }
  };

  return {
    user,
    isOwner,
    units,
    unitNameById,
    balances,
    transactions,
    expenses,
    withdrawals,
    transfers,
    selectedUnitId,
    setSelectedUnitId,
    txnTypeFilter,
    setTxnTypeFilter,
    expenseFailed,
    resetExpenseUuid,
    actionError,
    actionSuccess,
    isSubmittingExpense: createExpenseMutation.isPending,
    isSubmittingWithdrawal: createWithdrawalMutation.isPending,
    isSubmittingTransfer: createTransferMutation.isPending,
    handleRecordExpense,
    handleRecordWithdrawal,
    handleRecordTransfer,
  };
}
