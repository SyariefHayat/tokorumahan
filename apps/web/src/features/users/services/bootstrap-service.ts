import type {
  BootstrapOwner201Data,
  BootstrapOwner409Error,
  BootstrapOwner422Error,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type { bootstrapOwnerResponse } from "@/shared/api/generated/client/pengguna/pengguna";

export type BootstrapSubmissionResult =
  | { kind: "success"; user: BootstrapOwner201Data }
  | { kind: "already_completed"; message: string }
  | {
      kind: "validation_error";
      message: string;
      fieldErrors: Partial<Record<"username" | "full_name" | "initial_pin", string>>;
    }
  | { kind: "unexpected_error"; message: string };

function extractFieldErrors(
  details: BootstrapOwner422Error["details"] | undefined,
): Partial<Record<"username" | "full_name" | "initial_pin", string>> {
  if (!details || typeof details !== "object") {
    return {};
  }
  const fields = (details as { fields?: unknown }).fields;
  if (!fields || typeof fields !== "object") {
    return {};
  }

  const mapped: Partial<Record<"username" | "full_name" | "initial_pin", string>> = {};
  const record = fields as Record<string, unknown>;
  if (typeof record.username === "string") {
    mapped.username = record.username;
  }
  if (typeof record.full_name === "string") {
    mapped.full_name = record.full_name;
  }
  if (typeof record.initial_pin === "string") {
    mapped.initial_pin = record.initial_pin;
  }
  return mapped;
}

export function interpretBootstrapResponse(
  response: bootstrapOwnerResponse,
): BootstrapSubmissionResult {
  if (response.status === 201) {
    return {
      kind: "success",
      user: response.data.data,
    };
  }

  if (response.status === 409) {
    const err: BootstrapOwner409Error | undefined = response.data.error;
    return {
      kind: "already_completed",
      message:
        err?.message ??
        "Setup awal sudah selesai. Silakan masuk melalui halaman login.",
    };
  }

  if (response.status === 422) {
    const err: BootstrapOwner422Error | undefined = response.data.error;
    return {
      kind: "validation_error",
      message:
        err?.message ??
        "Data setup awal tidak valid. Periksa kembali masukan Anda.",
      fieldErrors: extractFieldErrors(err?.details),
    };
  }

  return {
    kind: "unexpected_error",
    message: "Terjadi kesalahan saat menyimpan akun Pemilik. Silakan coba lagi.",
  };
}
