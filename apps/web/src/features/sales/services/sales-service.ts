import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import type {
  CreateSale201Data,
  ListSales200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  cancelSaleResponse,
  correctSaleResponse,
  createSaleResponse,
} from "@/shared/api/generated/client/penjualan/penjualan";

export type SaleRecord = CreateSale201Data;
export type SaleSummaryRecord = ListSales200DataItem;

export type PaymentMode = "cash" | "bon" | "mixed";
export type SubmissionStatus = "idle" | "sending" | "success" | "failed";

export interface CartLine {
  productId: number;
  name: string;
  baseUnit: string;
  unitPrice: number;
  availableStock: number | null;
  quantity: number;
}

export interface PaymentPreview {
  totalAmount: number;
  cashAmount: number;
  cashReceived: number;
  bonAmount: number;
  changeAmount: number;
  validationError: string | null;
}

export type SaleCreateMutationResult =
  | { kind: "success"; sale: SaleRecord; idempotentReplay: boolean }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export type SaleActionMutationResult =
  | { kind: "success"; sale: SaleRecord }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretCreateSaleResponse(
  response: createSaleResponse,
): SaleCreateMutationResult {
  if (response.status === 201 || response.status === 200) {
    return {
      kind: "success",
      sale: response.data.data,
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

export function interpretSaleActionResponse(
  response: cancelSaleResponse | correctSaleResponse,
): SaleActionMutationResult {
  if (response.status === 200) {
    return { kind: "success", sale: response.data.data };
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

/**
 * Pratinjau perhitungan subtotal/total di klien tanpa diskon (REQ-F-SAL-006, 018).
 * Backend tetap menjadi penentu harga batch dan total akhir (CON-10).
 */
export function computeCartTotal(cart: CartLine[]): number {
  return cart.reduce(
    (sum, item) => sum + Math.round(item.quantity * item.unitPrice),
    0,
  );
}

/**
 * Pratinjau pembayaran tunai/bon/campuran beserta kembalian dan validasi (REQ-F-SAL-009..011).
 */
export function computePaymentPreview(params: {
  totalAmount: number;
  mode: PaymentMode;
  mixedCashAmount: number;
  cashReceivedInput: number;
  customerIdInput: string;
}): PaymentPreview {
  const { totalAmount, mode, mixedCashAmount, cashReceivedInput, customerIdInput } =
    params;

  let cashAmount = totalAmount;
  if (mode === "bon") {
    cashAmount = 0;
  } else if (mode === "mixed") {
    cashAmount = Math.max(0, Math.round(mixedCashAmount || 0));
  }

  const bonAmount = Math.max(0, totalAmount - cashAmount);
  const cashReceived =
    mode === "bon" ? 0 : Math.max(0, Math.round(cashReceivedInput || 0));
  const changeAmount = Math.max(0, cashReceived - cashAmount);

  let validationError: string | null = null;
  if (totalAmount <= 0) {
    validationError = "Tambahkan minimal satu produk ke keranjang.";
  } else if (cashAmount > totalAmount) {
    validationError = "Bagian tunai tidak boleh melebihi total belanja.";
  } else if (bonAmount > 0) {
    const parsedCustomerId = Number(customerIdInput);
    if (!customerIdInput.trim() || !Number.isInteger(parsedCustomerId) || parsedCustomerId <= 0) {
      validationError = "Pilih/masukkan ID pelanggan untuk pembayaran bon.";
    }
  }

  if (!validationError && cashAmount > 0 && cashReceived < cashAmount) {
    validationError =
      "Uang tunai yang diterima kurang dari bagian tunai yang harus dibayar.";
  }

  return {
    totalAmount,
    cashAmount,
    cashReceived,
    bonAmount,
    changeAmount,
    validationError,
  };
}

export function generateClientUuid(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = Math.floor(Math.random() * 16);
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}
