import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import { todayIsoWib } from "@/features/purchasing/services/purchasing-service";
import { generateClientUuid } from "@/features/sales/services/sales-service";
import type {
  ListCashBalances200DataItem,
  ListCashTransactions200DataItem,
  ListCashTransfers200DataItem,
  ListExpenses200DataItem,
  ListOwnerWithdrawals200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  createCashTransferResponse,
  createExpenseResponse,
  createOwnerWithdrawalResponse,
} from "@/shared/api/generated/client/keuangan/keuangan";

export type CashBalanceRecord = ListCashBalances200DataItem;
export type CashTransactionRecord = ListCashTransactions200DataItem;
export type ExpenseRecord = ListExpenses200DataItem;
export type OwnerWithdrawalRecord = ListOwnerWithdrawals200DataItem;
export type CashTransferRecord = ListCashTransfers200DataItem;

export type FinanceMutationResult<T> =
  | { kind: "success"; value: T; idempotentReplay: boolean }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretFinanceMutationResponse<T>(
  response:
    | createExpenseResponse
    | createOwnerWithdrawalResponse
    | createCashTransferResponse,
): FinanceMutationResult<T> {
  if (response.status === 200 || response.status === 201) {
    return {
      kind: "success",
      value: response.data.data as T,
      idempotentReplay: response.status === 200,
    };
  }
  if (response.status === 423) return { kind: "session_locked" };
  if (response.status === 401) return { kind: "unauthenticated" };
  if (
    response.status === 403 ||
    response.status === 404 ||
    response.status === 409 ||
    response.status === 422
  ) {
    return {
      kind: "error",
      message:
        response.data.error?.message ??
        getDefaultErrorMessageForStatus(response.status),
    };
  }
  return { kind: "error", message: getDefaultErrorMessageForStatus(500) };
}

export function formatTxnTypeLabel(txnType: string): string {
  switch (txnType) {
    case "opening_balance":
      return "Saldo Awal";
    case "sale_cash":
      return "Penjualan Tunai";
    case "sale_refund":
      return "Pengembalian Batal Jual";
    case "sale_correction":
      return "Koreksi Penjualan";
    case "receivable_payment":
      return "Pembayaran Bon";
    case "stock_purchase":
      return "Pembayaran Kulakan";
    case "expense":
      return "Pengeluaran Operasional";
    case "owner_withdrawal":
      return "Penarikan Rumah Tangga";
    case "transfer_in":
      return "Transfer Masuk";
    case "transfer_out":
      return "Transfer Keluar";
    case "cash_difference":
      return "Selisih Kas";
    default:
      return txnType;
  }
}

export { generateClientUuid, todayIsoWib };
