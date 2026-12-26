import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import { generateClientUuid } from "@/features/sales/services/sales-service";
import type {
  ListCustomers200DataItem,
  ListReceivablePayments200DataItem,
  ListReceivables200DataItem,
  ListReceivableSummary200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type { createReceivablePaymentResponse } from "@/shared/api/generated/client/bon-piutang/bon-piutang";
import type {
  createCustomerResponse,
  updateCustomerResponse,
} from "@/shared/api/generated/client/pelanggan/pelanggan";

export type CustomerRecord = ListCustomers200DataItem;
export type ReceivableRecord = ListReceivables200DataItem;
export type ReceivableSummaryRecord = ListReceivableSummary200DataItem;
export type ReceivablePaymentRecord = ListReceivablePayments200DataItem;

export type CustomerMutationResult =
  | { kind: "success"; customer: CustomerRecord }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export type PaymentMutationResult =
  | { kind: "success"; payment: ReceivablePaymentRecord; idempotentReplay: boolean }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretCustomerMutationResponse(
  response: createCustomerResponse | updateCustomerResponse,
): CustomerMutationResult {
  if (response.status === 200 || response.status === 201) {
    return { kind: "success", customer: response.data.data };
  }
  if (response.status === 423) return { kind: "session_locked" };
  if (response.status === 401) return { kind: "unauthenticated" };
  if (
    response.status === 403 ||
    response.status === 404 ||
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

export function interpretPaymentMutationResponse(
  response: createReceivablePaymentResponse,
): PaymentMutationResult {
  if (response.status === 200 || response.status === 201) {
    return {
      kind: "success",
      payment: response.data.data,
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

export { generateClientUuid };
