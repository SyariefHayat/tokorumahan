import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import type {
  ListStockPurchases200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type { createStockPurchaseResponse } from "@/shared/api/generated/client/pembelian/pembelian";

export type StockPurchaseRecord = ListStockPurchases200DataItem;

export type CreatePurchaseMutationResult =
  | { kind: "success"; purchase: StockPurchaseRecord; idempotentReplay: boolean }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretCreatePurchaseResponse(
  response: createStockPurchaseResponse,
): CreatePurchaseMutationResult {
  if (response.status === 201 || response.status === 200) {
    return {
      kind: "success",
      purchase: response.data.data,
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

export function todayIsoWib(): string {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Jakarta",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(new Date());
}
