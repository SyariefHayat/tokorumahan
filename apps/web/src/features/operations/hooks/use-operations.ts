import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useMemo, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type { BusinessUnitItem } from "@/features/master/services/master-service";
import type {
  CloseDailyOperationBody,
  CorrectDailyOperationBody,
  MarkNonOperationalBody,
  OpenDailyOperationBody,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import { useListBusinessUnits } from "@/shared/api/generated/client/master/master";
import {
  getGetClosingSummaryQueryKey,
  getListDailyOperationsQueryKey,
  useCloseDailyOperation,
  useCorrectDailyOperation,
  useGetClosingSummary,
  useListDailyOperations,
  useMarkNonOperational,
  useOpenDailyOperation,
} from "@/shared/api/generated/client/operasional-harian/operasional-harian";
import {
  interpretOperationsMutationResponse,
  type ClosingSummaryRecord,
  type DailyOperationRecord,
} from "../services/operations-service";

export function useOperationsWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";

  const [selectedUnitId, setSelectedUnitId] = useState<string>("");
  const [fromDate, setFromDate] = useState<string>("");
  const [toDate, setToDate] = useState<string>("");
  const [activeClosingId, setActiveClosingId] = useState<number | null>(null);
  const [activeCorrectionId, setActiveCorrectionId] = useState<number | null>(
    null,
  );
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const authFetchOptions = token
    ? { headers: bearerAuthHeaders(token) }
    : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token), retry: false },
    fetch: authFetchOptions,
  });

  const operationsQuery = useListDailyOperations(
    {
      business_unit_id: selectedUnitId || undefined,
      from: fromDate || undefined,
      to: toDate || undefined,
      page: 1,
      per_page: 50,
    },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  const closingSummaryQuery = useGetClosingSummary(activeClosingId ?? 0, {
    query: {
      enabled: Boolean(token) && isOwner && activeClosingId !== null,
      retry: false,
    },
    fetch: authFetchOptions,
  });

  useEffect(() => {
    const statuses = [
      unitsQuery.data?.status,
      operationsQuery.data?.status,
      closingSummaryQuery.data?.status,
    ];
    if (statuses.includes(423)) markLocked();
    else if (statuses.includes(401)) clearSession();
  }, [
    unitsQuery.data,
    operationsQuery.data,
    closingSummaryQuery.data,
    markLocked,
    clearSession,
  ]);

  const openMutation = useOpenDailyOperation({ fetch: authFetchOptions });
  const nonOpMutation = useMarkNonOperational({ fetch: authFetchOptions });
  const closeMutation = useCloseDailyOperation({ fetch: authFetchOptions });
  const correctMutation = useCorrectDailyOperation({ fetch: authFetchOptions });

  const businessUnits: BusinessUnitItem[] = useMemo(() => {
    if (unitsQuery.data?.status === 200) {
      return unitsQuery.data.data.data ?? [];
    }
    return [];
  }, [unitsQuery.data]);

  const operations: DailyOperationRecord[] = useMemo(() => {
    if (operationsQuery.data?.status === 200) {
      return operationsQuery.data.data.data ?? [];
    }
    return [];
  }, [operationsQuery.data]);

  const closingSummary: ClosingSummaryRecord | null = useMemo(() => {
    if (closingSummaryQuery.data?.status === 200) {
      return closingSummaryQuery.data.data.data;
    }
    return null;
  }, [closingSummaryQuery.data]);

  const invalidateOperations = async (opId?: number) => {
    await queryClient.invalidateQueries({
      queryKey: getListDailyOperationsQueryKey(),
    });
    if (opId !== undefined) {
      await queryClient.invalidateQueries({
        queryKey: getGetClosingSummaryQueryKey(opId),
      });
    }
  };

  async function submitOpen(body: OpenDailyOperationBody): Promise<boolean> {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await openMutation.mutateAsync({ data: body });
      const parsed = interpretOperationsMutationResponse(response);
      if (parsed.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (parsed.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      if (parsed.kind === "error") {
        setActionError(parsed.message);
        return false;
      }
      setActionSuccess(
        `Operasional harian tanggal ${parsed.value.operation_date} berhasil dibuka.`,
      );
      await invalidateOperations(parsed.value.id);
      return true;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Coba lagi.");
      return false;
    }
  }

  async function submitNonOperational(
    body: MarkNonOperationalBody,
  ): Promise<boolean> {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await nonOpMutation.mutateAsync({ data: body });
      const parsed = interpretOperationsMutationResponse(response);
      if (parsed.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (parsed.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      if (parsed.kind === "error") {
        setActionError(parsed.message);
        return false;
      }
      setActionSuccess(
        `Tanggal ${parsed.value.operation_date} ditandai tidak beroperasi.`,
      );
      await invalidateOperations(parsed.value.id);
      return true;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Coba lagi.");
      return false;
    }
  }

  async function submitClose(
    id: number,
    body: CloseDailyOperationBody,
  ): Promise<boolean> {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await closeMutation.mutateAsync({ id, data: body });
      const parsed = interpretOperationsMutationResponse(response);
      if (parsed.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (parsed.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      if (parsed.kind === "error") {
        setActionError(parsed.message);
        return false;
      }
      setActionSuccess(
        `Operasional harian tanggal ${parsed.value.operation_date} berhasil ditutup.`,
      );
      setActiveClosingId(null);
      await invalidateOperations(id);
      return true;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Coba lagi.");
      return false;
    }
  }

  async function submitCorrection(
    id: number,
    body: CorrectDailyOperationBody,
  ): Promise<boolean> {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await correctMutation.mutateAsync({ id, data: body });
      const parsed = interpretOperationsMutationResponse(response);
      if (parsed.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (parsed.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      if (parsed.kind === "error") {
        setActionError(parsed.message);
        return false;
      }
      setActionSuccess(
        `Koreksi operasional tanggal ${parsed.value.operation_date} berhasil dicatat.`,
      );
      setActiveCorrectionId(null);
      await invalidateOperations(id);
      return true;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Coba lagi.");
      return false;
    }
  }

  return {
    user,
    isOwner,
    businessUnits,
    operations,
    closingSummary,
    isLoadingOperations: operationsQuery.isLoading,
    isLoadingSummary: closingSummaryQuery.isLoading,
    selectedUnitId,
    setSelectedUnitId,
    fromDate,
    setFromDate,
    toDate,
    setToDate,
    activeClosingId,
    setActiveClosingId,
    activeCorrectionId,
    setActiveCorrectionId,
    actionError,
    actionSuccess,
    isSubmitting:
      openMutation.isPending ||
      nonOpMutation.isPending ||
      closeMutation.isPending ||
      correctMutation.isPending,
    submitOpen,
    submitNonOperational,
    submitClose,
    submitCorrection,
  };
}
