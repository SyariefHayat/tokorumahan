import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useMemo, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type { BusinessUnitItem } from "@/features/master/services/master-service";
import type {
  CreateCustomerBody,
  CreateReceivablePaymentBody,
  UpdateCustomerBody,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  getListReceivablePaymentsQueryKey,
  getListReceivablesQueryKey,
  getListReceivableSummaryQueryKey,
  useCreateReceivablePayment,
  useListReceivablePayments,
  useListReceivables,
  useListReceivableSummary,
} from "@/shared/api/generated/client/bon-piutang/bon-piutang";
import { useListBusinessUnits } from "@/shared/api/generated/client/master/master";
import {
  getListCustomersQueryKey,
  useCreateCustomer,
  useListCustomers,
  useUpdateCustomer,
} from "@/shared/api/generated/client/pelanggan/pelanggan";
import {
  generateClientUuid,
  interpretCustomerMutationResponse,
  interpretPaymentMutationResponse,
  type CustomerRecord,
  type ReceivablePaymentRecord,
  type ReceivableRecord,
  type ReceivableSummaryRecord,
} from "../services/credit-service";

export function useCreditWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";

  const [customerSearch, setCustomerSearch] = useState<string>("");
  const [selectedUnitId, setSelectedUnitId] = useState<string>("");
  const [selectedCustomerFilterId, setSelectedCustomerFilterId] =
    useState<string>("");
  const [statusFilter, setStatusFilter] = useState<
    "" | "open" | "partial" | "paid" | "cancelled"
  >("");
  const [pendingPaymentUuid, setPendingPaymentUuid] = useState<string>(() =>
    generateClientUuid(),
  );
  const [paymentFailed, setPaymentFailed] = useState<boolean>(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);
  const [lastPayment, setLastPayment] =
    useState<ReceivablePaymentRecord | null>(null);

  const authFetchOptions = token
    ? { headers: bearerAuthHeaders(token) }
    : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token), retry: false },
    fetch: authFetchOptions,
  });

  const customersQuery = useListCustomers(
    { q: customerSearch.trim() || undefined, page: 1, per_page: 100 },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  const receivablesQuery = useListReceivables(
    {
      business_unit_id: selectedUnitId || undefined,
      customer_id: selectedCustomerFilterId
        ? Number(selectedCustomerFilterId)
        : undefined,
      status: statusFilter || undefined,
      page: 1,
      per_page: 50,
    },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  const summaryQuery = useListReceivableSummary(
    {
      business_unit_id: selectedUnitId || undefined,
      page: 1,
      per_page: 50,
    },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  const paymentsQuery = useListReceivablePayments(
    {
      business_unit_id: selectedUnitId || undefined,
      customer_id: selectedCustomerFilterId
        ? Number(selectedCustomerFilterId)
        : undefined,
      page: 1,
      per_page: 25,
    },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  useEffect(() => {
    const statuses = [
      unitsQuery.data?.status,
      customersQuery.data?.status,
      receivablesQuery.data?.status,
      summaryQuery.data?.status,
      paymentsQuery.data?.status,
    ];
    if (statuses.includes(423)) markLocked();
    else if (statuses.includes(401)) clearSession();
  }, [
    unitsQuery.data,
    customersQuery.data,
    receivablesQuery.data,
    summaryQuery.data,
    paymentsQuery.data,
    markLocked,
    clearSession,
  ]);

  const units: BusinessUnitItem[] =
    unitsQuery.data?.status === 200 ? unitsQuery.data.data.data : [];
  const customers: CustomerRecord[] =
    customersQuery.data?.status === 200 ? customersQuery.data.data.data : [];
  const receivables: ReceivableRecord[] =
    receivablesQuery.data?.status === 200 ? receivablesQuery.data.data.data : [];
  const summaries: ReceivableSummaryRecord[] =
    summaryQuery.data?.status === 200 ? summaryQuery.data.data.data : [];
  const payments: ReceivablePaymentRecord[] =
    paymentsQuery.data?.status === 200 ? paymentsQuery.data.data.data : [];

  const unitNameById = useMemo(() => {
    const map = new Map<string, string>();
    if (unitsQuery.data?.status === 200) {
      for (const u of unitsQuery.data.data.data) {
        if (u.id && u.name) map.set(u.id, u.name);
      }
    }
    return map;
  }, [unitsQuery.data]);

  const createCustomerMutation = useCreateCustomer({ fetch: authFetchOptions });
  const updateCustomerMutation = useUpdateCustomer({ fetch: authFetchOptions });
  const createPaymentMutation = useCreateReceivablePayment({
    fetch: authFetchOptions,
  });

  const handleCreateCustomer = async (body: CreateCustomerBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createCustomerMutation.mutateAsync({ data: body });
      const result = interpretCustomerMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          `Pelanggan "${result.customer.name}" berhasil ditambahkan ke direktori global.`,
        );
        await queryClient.invalidateQueries({
          queryKey: getListCustomersQueryKey(),
        });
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
      setActionError("Tidak dapat terhubung ke server saat menambah pelanggan.");
      return false;
    }
  };

  const handleUpdateCustomer = async (id: number, body: UpdateCustomerBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await updateCustomerMutation.mutateAsync({
        id,
        data: body,
      });
      const result = interpretCustomerMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess(`Data pelanggan "${result.customer.name}" diperbarui.`);
        await queryClient.invalidateQueries({
          queryKey: getListCustomersQueryKey(),
        });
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
      setActionError("Tidak dapat terhubung ke server saat memperbarui pelanggan.");
      return false;
    }
  };

  const resetPendingPaymentUuid = () => {
    setPendingPaymentUuid(generateClientUuid());
    setPaymentFailed(false);
  };

  const handleRecordPayment = async (
    bodyWithoutUuid: Omit<CreateReceivablePaymentBody, "client_uuid">,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createPaymentMutation.mutateAsync({
        data: {
          ...bodyWithoutUuid,
          client_uuid: pendingPaymentUuid,
        },
      });
      const result = interpretPaymentMutationResponse(response);
      if (result.kind === "success") {
        setPaymentFailed(false);
        setLastPayment(result.payment);
        setActionSuccess(
          result.idempotentReplay
            ? `Pembayaran bon #${result.payment.id} sudah tercatat sebelumnya (idempoten).`
            : `Pembayaran bon #${result.payment.id} berhasil dicatat dan dialokasikan.`,
        );
        setPendingPaymentUuid(generateClientUuid());
        await queryClient.invalidateQueries({
          queryKey: getListCustomersQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getListReceivablesQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getListReceivableSummaryQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getListReceivablePaymentsQueryKey(),
        });
        return result.payment;
      }
      if (result.kind === "session_locked") {
        setPaymentFailed(true);
        markLocked();
        return null;
      }
      if (result.kind === "unauthenticated") {
        setPaymentFailed(true);
        clearSession();
        return null;
      }
      setPaymentFailed(true);
      setActionError(result.message);
      return null;
    } catch {
      setPaymentFailed(true);
      setActionError(
        "Gagal mengirim pembayaran ke server. Gunakan 'Coba Kirim Ulang' dengan ID transaksi yang sama.",
      );
      return null;
    }
  };

  return {
    user,
    isOwner,
    units,
    unitNameById,
    customers,
    receivables,
    summaries,
    payments,
    customerSearch,
    setCustomerSearch,
    selectedUnitId,
    setSelectedUnitId,
    selectedCustomerFilterId,
    setSelectedCustomerFilterId,
    statusFilter,
    setStatusFilter,
    paymentFailed,
    resetPendingPaymentUuid,
    actionError,
    actionSuccess,
    lastPayment,
    setLastPayment,
    isLoadingCustomers: customersQuery.isLoading,
    isLoadingReceivables: receivablesQuery.isLoading,
    isCreatingCustomer: createCustomerMutation.isPending,
    isUpdatingCustomer: updateCustomerMutation.isPending,
    isRecordingPayment: createPaymentMutation.isPending,
    handleCreateCustomer,
    handleUpdateCustomer,
    handleRecordPayment,
  };
}
