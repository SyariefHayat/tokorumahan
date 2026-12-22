import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import type {
  ListInventoryStock200DataItem,
  ListProductBatches200DataItem,
  ListShoppingList200DataItem,
  ListStockMovements200DataItem,
  ListStockReviewFlags200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  createShoppingListItemResponse,
  createStockAdjustmentResponse,
  resolveStockReviewFlagResponse,
  updateShoppingListItemResponse,
} from "@/shared/api/generated/client/persediaan/persediaan";

export type StockLevelItem = ListInventoryStock200DataItem;
export type ProductBatchItem = ListProductBatches200DataItem;
export type StockMovementItem = ListStockMovements200DataItem;
export type ShoppingListEntry = ListShoppingList200DataItem;
export type StockReviewFlagItem = ListStockReviewFlags200DataItem;

export type InventoryMutationResult<T> =
  | { kind: "success"; data: T }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretAdjustmentResponse(
  response: createStockAdjustmentResponse,
): InventoryMutationResult<number | undefined> {
  if (response.status === 201) {
    return { kind: "success", data: response.data.data.id };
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

export function interpretShoppingResponse(
  response: createShoppingListItemResponse | updateShoppingListItemResponse,
): InventoryMutationResult<ShoppingListEntry> {
  if (response.status === 200 || response.status === 201) {
    return { kind: "success", data: response.data.data };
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

export function interpretResolveFlagResponse(
  response: resolveStockReviewFlagResponse,
): InventoryMutationResult<StockReviewFlagItem> {
  if (response.status === 200) {
    return { kind: "success", data: response.data.data };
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

export function movementTypeLabel(type: string | undefined): string {
  switch (type) {
    case "opening":
      return "Stok Awal";
    case "purchase":
      return "Kulakan";
    case "sale":
      return "Penjualan";
    case "sale_cancel":
      return "Batal Jual";
    case "adjustment":
      return "Penyesuaian";
    case "damaged":
      return "Barang Rusak";
    case "lost":
      return "Barang Hilang";
    default:
      return type ?? "-";
  }
}

export function stockStatusLabel(status: string | undefined): string {
  switch (status) {
    case "aman":
      return "Aman";
    case "rendah":
      return "Stok Rendah";
    case "habis":
      return "Stok Habis";
    default:
      return "-";
  }
}
