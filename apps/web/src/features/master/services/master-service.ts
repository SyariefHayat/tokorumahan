import { getDefaultErrorMessageForStatus } from "@/features/auth/services/auth-service";
import type {
  CreateCategory201Data,
  ListBusinessUnits200DataItem,
  ListCategories200DataItem,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import type {
  createCategoryResponse,
  updateCategoryResponse,
} from "@/shared/api/generated/client/master/master";

export type BusinessUnitItem = ListBusinessUnits200DataItem;
export type CategoryItem = ListCategories200DataItem;

export type MasterMutationResult =
  | { kind: "success"; category: CreateCategory201Data }
  | { kind: "session_locked" }
  | { kind: "unauthenticated" }
  | { kind: "error"; message: string };

export function interpretCategoryMutationResponse(
  response: createCategoryResponse | updateCategoryResponse,
): MasterMutationResult {
  if (response.status === 200 || response.status === 201) {
    return { kind: "success", category: response.data.data };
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
