import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import type {
  CreateProduct201Data,
  ListProductPriceHistory200DataItem,
  ListProducts200DataItem,
  ReplaceProductUnits200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  createProductResponse,
  replaceProductUnitsResponse,
  updateProductResponse,
} from "@/shared/api/generated/client/produk/produk";

export type ProductItem = ListProducts200DataItem;
export type OwnerProductItem = Extract<
  ListProducts200DataItem,
  { current_selling_price?: number }
>;
export type CashierProductItem = Extract<
  ListProducts200DataItem,
  { sale_price?: number }
>;
export type ProductUnitItem = ReplaceProductUnits200DataItem;
export type PriceHistoryItem = ListProductPriceHistory200DataItem;

export function isOwnerProduct(item: ProductItem): item is OwnerProductItem {
  return "current_cost_price" in item || "current_selling_price" in item;
}

export function getDisplaySellingPrice(item: ProductItem): number {
  if (isOwnerProduct(item)) {
    return item.current_selling_price ?? 0;
  }
  return item.sale_price ?? 0;
}

const wibDateTimeFormatter = new Intl.DateTimeFormat("id-ID", {
  timeZone: "Asia/Jakarta",
  dateStyle: "medium",
  timeStyle: "short",
});

export function formatWibDateTime(iso: string | undefined): string {
  if (!iso) {
    return "-";
  }
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) {
    return iso;
  }
  return `${wibDateTimeFormatter.format(parsed)} WIB`;
}

export type ProductMutationResult =
  | { kind: "success"; product: CreateProduct201Data }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretProductMutationResponse(
  response: createProductResponse | updateProductResponse,
): ProductMutationResult {
  if (response.status === 200 || response.status === 201) {
    return { kind: "success", product: response.data.data };
  }
  if (response.status === 423) {
    return { kind: "session_locked" };
  }
  if (response.status === 401) {
    return { kind: "unauthenticated" };
  }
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
  return {
    kind: "error",
    message: getDefaultErrorMessageForStatus(500),
  };
}

export type ProductUnitsMutationResult =
  | { kind: "success"; units: ReplaceProductUnits200DataItem[] }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretProductUnitsMutationResponse(
  response: replaceProductUnitsResponse,
): ProductUnitsMutationResult {
  if (response.status === 200) {
    return { kind: "success", units: response.data.data };
  }
  if (response.status === 423) {
    return { kind: "session_locked" };
  }
  if (response.status === 401) {
    return { kind: "unauthenticated" };
  }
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
  return {
    kind: "error",
    message: getDefaultErrorMessageForStatus(500),
  };
}
