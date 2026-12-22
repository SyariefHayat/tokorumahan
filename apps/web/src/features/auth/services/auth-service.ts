import type {
  PostAuthLogin200,
  PostAuthLogin401Error,
  PostAuthLogin422Error,
  PostAuthLogin429Error,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  postAuthLoginResponse,
  postAuthUnlockResponse,
} from "@/shared/api/generated/client/auth/auth";

export type LoginSubmissionResult =
  | { kind: "success"; data: PostAuthLogin200 }
  | { kind: "unauthenticated"; message: string }
  | {
      kind: "validation_error";
      message: string;
      fieldErrors: Partial<Record<"username" | "pin", string>>;
    }
  | { kind: "too_many_attempts"; message: string }
  | { kind: "unexpected_error"; message: string };

export type UnlockSubmissionResult =
  | { kind: "success"; token: string }
  | { kind: "invalid_pin"; message: string }
  | { kind: "session_expired"; message: string }
  | { kind: "validation_error"; message: string; pinError?: string }
  | { kind: "too_many_attempts"; message: string }
  | { kind: "unexpected_error"; message: string };

export function bearerAuthHeaders(token: string): Record<string, string> {
  return {
    Authorization: `Bearer ${token}`,
  };
}

export function getDefaultErrorMessageForStatus(status: number): string {
  switch (status) {
    case 401:
      return "Sesi tidak valid atau kredensial salah. Silakan masuk kembali.";
    case 403:
      return "Anda tidak memiliki izin untuk mengakses fitur ini.";
    case 404:
      return "Data yang diminta tidak ditemukan.";
    case 409:
      return "Permintaan bertentangan dengan kondisi data saat ini.";
    case 422:
      return "Data yang dikirim tidak valid. Periksa kembali masukan Anda.";
    case 423:
      return "Sesi terkunci karena tidak aktif. Masukkan PIN untuk melanjutkan.";
    case 429:
      return "Terlalu banyak percobaan PIN salah. Silakan coba lagi setelah 15 menit.";
    default:
      return "Terjadi gangguan pada server. Silakan coba lagi.";
  }
}

function extractFieldErrors(
  details: PostAuthLogin422Error["details"] | undefined,
): Partial<Record<"username" | "pin", string>> {
  if (!details || typeof details !== "object") {
    return {};
  }
  const fields = (details as { fields?: unknown }).fields;
  if (!fields || typeof fields !== "object") {
    return {};
  }
  const record = fields as Record<string, unknown>;
  const mapped: Partial<Record<"username" | "pin", string>> = {};
  if (typeof record.username === "string") {
    mapped.username = record.username;
  }
  if (typeof record.pin === "string") {
    mapped.pin = record.pin;
  }
  return mapped;
}

export function interpretLoginResponse(
  response: postAuthLoginResponse,
): LoginSubmissionResult {
  if (response.status === 200) {
    return { kind: "success", data: response.data };
  }

  if (response.status === 401) {
    const err: PostAuthLogin401Error | undefined = response.data.error;
    return {
      kind: "unauthenticated",
      message: err?.message ?? "Username atau PIN salah.",
    };
  }

  if (response.status === 422) {
    const err: PostAuthLogin422Error | undefined = response.data.error;
    return {
      kind: "validation_error",
      message: err?.message ?? getDefaultErrorMessageForStatus(422),
      fieldErrors: extractFieldErrors(err?.details),
    };
  }

  if (response.status === 429) {
    const err: PostAuthLogin429Error | undefined = response.data.error;
    return {
      kind: "too_many_attempts",
      message: err?.message ?? getDefaultErrorMessageForStatus(429),
    };
  }

  return {
    kind: "unexpected_error",
    message: getDefaultErrorMessageForStatus(500),
  };
}

export function interpretUnlockResponse(
  response: postAuthUnlockResponse,
): UnlockSubmissionResult {
  if (response.status === 200) {
    return { kind: "success", token: response.data.token };
  }

  if (response.status === 401) {
    const message = response.data.error?.message;
    if (message && message.toLowerCase().includes("pin salah")) {
      return { kind: "invalid_pin", message };
    }
    return {
      kind: "session_expired",
      message: message ?? getDefaultErrorMessageForStatus(401),
    };
  }

  if (response.status === 422) {
    const err = response.data.error;
    const fields = extractFieldErrors(err?.details);
    return {
      kind: "validation_error",
      message: err?.message ?? getDefaultErrorMessageForStatus(422),
      pinError: fields.pin,
    };
  }

  if (response.status === 429) {
    return {
      kind: "too_many_attempts",
      message: response.data.error?.message ?? getDefaultErrorMessageForStatus(429),
    };
  }

  return {
    kind: "unexpected_error",
    message: getDefaultErrorMessageForStatus(500),
  };
}
