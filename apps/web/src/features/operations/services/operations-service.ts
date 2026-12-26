import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import { todayIsoWib } from "@/features/purchasing/services/purchasing-service";
import type {
  GetClosingSummary200Data,
  ListDailyOperations200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  closeDailyOperationResponse,
  correctDailyOperationResponse,
  markNonOperationalResponse,
  openDailyOperationResponse,
} from "@/shared/api/generated/client/operasional-harian/operasional-harian";

export type DailyOperationRecord = ListDailyOperations200DataItem;
export type ClosingSummaryRecord = GetClosingSummary200Data;

export type OperationsMutationResult =
  | { kind: "success"; value: DailyOperationRecord }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretOperationsMutationResponse(
  response:
    | openDailyOperationResponse
    | markNonOperationalResponse
    | closeDailyOperationResponse
    | correctDailyOperationResponse,
): OperationsMutationResult {
  if (response.status === 200 || response.status === 201) {
    return {
      kind: "success",
      value: response.data.data as DailyOperationRecord,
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

export function formatOperationStatusLabel(status: string): string {
  switch (status) {
    case "open":
      return "Buka";
    case "closed":
      return "Tutup";
    case "non_operational":
      return "Tidak Beroperasi";
    default:
      return status;
  }
}

export { todayIsoWib };
