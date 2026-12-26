import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type { BusinessUnitItem } from "@/features/master/services/master-service";
import { useListBusinessUnits } from "@/shared/api/generated/client/master/master";
import {
  getListInventoryStockQueryKey,
  getListLowStockQueryKey,
  getListProductBatchesQueryKey,
  getListShoppingListQueryKey,
  getListStockMovementsQueryKey,
  getListStockReviewFlagsQueryKey,
  useCreateShoppingListItem,
  useCreateStockAdjustment,
  useListInventoryStock,
  useListLowStock,
  useListProductBatches,
  useListShoppingList,
  useListStockMovements,
  useListStockReviewFlags,
  useResolveStockReviewFlag,
  useUpdateShoppingListItem,
} from "@/shared/api/generated/client/persediaan/persediaan";
import type {
  CreateShoppingListItemBody,
  CreateStockAdjustmentBody,
  ListInventoryStockStockStatus,
  UpdateShoppingListItemBody,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  interpretAdjustmentResponse,
  interpretResolveFlagResponse,
  interpretShoppingResponse,
  type ProductBatchItem,
  type ShoppingListEntry,
  type StockLevelItem,
  type StockMovementItem,
  type StockReviewFlagItem,
} from "../services/inventory-service";

export type InventoryTab = "stock" | "movements" | "shopping" | "flags";
export type StockStatusFilter = "all" | ListInventoryStockStockStatus;

export function useInventoryWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<InventoryTab>("stock");
  const [statusFilter, setStatusFilter] = useState<StockStatusFilter>("all");
  const [batchProductId, setBatchProductId] = useState<number | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const authFetchOptions = token ? { headers: bearerAuthHeaders(token) } : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token), retry: false },
    fetch: authFetchOptions,
  });

  useEffect(() => {
    if (unitsQuery.data?.status === 423) markLocked();
    else if (unitsQuery.data?.status === 401) clearSession();
  }, [unitsQuery.data, markLocked, clearSession]);

  const units: BusinessUnitItem[] =
    unitsQuery.data?.status === 200 ? unitsQuery.data.data.data : [];
  const effectiveUnitId = selectedUnitId ?? units[0]?.id ?? null;

  const stockQuery = useListInventoryStock(
    effectiveUnitId
      ? {
          business_unit_id: effectiveUnitId,
          stock_status: statusFilter === "all" ? undefined : statusFilter,
          page: 1,
          per_page: 100,
        }
      : undefined,
    {
      query: { enabled: Boolean(token) && Boolean(effectiveUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  const lowStockQuery = useListLowStock(
    effectiveUnitId ? { business_unit_id: effectiveUnitId } : undefined,
    {
      query: {
        enabled: Boolean(token) && isOwner && Boolean(effectiveUnitId),
        retry: false,
      },
      fetch: authFetchOptions,
    },
  );

  const batchesQuery = useListProductBatches(
    batchProductId ?? 0,
    { only_remaining: false },
    {
      query: {
        enabled: Boolean(token) && isOwner && batchProductId !== null,
        retry: false,
      },
      fetch: authFetchOptions,
    },
  );

  const movementsQuery = useListStockMovements(
    effectiveUnitId
      ? { business_unit_id: effectiveUnitId, page: 1, per_page: 50 }
      : undefined,
    {
      query: {
        enabled:
          Boolean(token) &&
          isOwner &&
          Boolean(effectiveUnitId) &&
          activeTab === "movements",
        retry: false,
      },
      fetch: authFetchOptions,
    },
  );

  const shoppingQuery = useListShoppingList(
    effectiveUnitId ? { business_unit_id: effectiveUnitId } : undefined,
    {
      query: {
        enabled:
          Boolean(token) &&
          isOwner &&
          Boolean(effectiveUnitId) &&
          activeTab === "shopping",
        retry: false,
      },
      fetch: authFetchOptions,
    },
  );

  const reviewFlagsQuery = useListStockReviewFlags(
    effectiveUnitId ? { business_unit_id: effectiveUnitId } : undefined,
    {
      query: {
        enabled: Boolean(token) && isOwner && Boolean(effectiveUnitId),
        retry: false,
      },
      fetch: authFetchOptions,
    },
  );

  useEffect(() => {
    const statuses = [
      stockQuery.data?.status,
      lowStockQuery.data?.status,
      batchesQuery.data?.status,
      movementsQuery.data?.status,
      shoppingQuery.data?.status,
      reviewFlagsQuery.data?.status,
    ];
    if (statuses.includes(423)) markLocked();
    else if (statuses.includes(401)) clearSession();
  }, [
    stockQuery.data,
    lowStockQuery.data,
    batchesQuery.data,
    movementsQuery.data,
    shoppingQuery.data,
    reviewFlagsQuery.data,
    markLocked,
    clearSession,
  ]);

  const stockLevels: StockLevelItem[] =
    stockQuery.data?.status === 200 ? stockQuery.data.data.data : [];
  const lowStockItems: StockLevelItem[] =
    lowStockQuery.data?.status === 200 ? lowStockQuery.data.data.data : [];
  const productBatches: ProductBatchItem[] =
    batchesQuery.data?.status === 200 ? batchesQuery.data.data.data : [];
  const movements: StockMovementItem[] =
    movementsQuery.data?.status === 200 ? movementsQuery.data.data.data : [];
  const shoppingItems: ShoppingListEntry[] =
    shoppingQuery.data?.status === 200 ? shoppingQuery.data.data.data : [];
  const reviewFlags: StockReviewFlagItem[] =
    reviewFlagsQuery.data?.status === 200 ? reviewFlagsQuery.data.data.data : [];

  const createAdjustmentMutation = useCreateStockAdjustment({ fetch: authFetchOptions });
  const createShoppingMutation = useCreateShoppingListItem({ fetch: authFetchOptions });
  const updateShoppingMutation = useUpdateShoppingListItem({ fetch: authFetchOptions });
  const resolveFlagMutation = useResolveStockReviewFlag({ fetch: authFetchOptions });

  const invalidateInventory = async (productId?: number) => {
    await queryClient.invalidateQueries({ queryKey: getListInventoryStockQueryKey() });
    await queryClient.invalidateQueries({ queryKey: getListLowStockQueryKey() });
    await queryClient.invalidateQueries({ queryKey: getListStockMovementsQueryKey() });
    await queryClient.invalidateQueries({ queryKey: getListStockReviewFlagsQueryKey() });
    if (productId !== undefined) {
      await queryClient.invalidateQueries({
        queryKey: getListProductBatchesQueryKey(productId),
      });
    }
  };

  const handleSelectUnit = (unitId: string) => {
    setSelectedUnitId(unitId);
    setBatchProductId(null);
    setActionError(null);
    setActionSuccess(null);
  };

  const handleCreateAdjustment = async (payload: CreateStockAdjustmentBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createAdjustmentMutation.mutateAsync({ data: payload });
      const result = interpretAdjustmentResponse(response);
      if (result.kind === "success") {
        setActionSuccess("Penyesuaian stok berhasil dicatat dan saldo telah diperbarui.");
        await invalidateInventory(payload.product_id);
        return true;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      setActionError(result.message);
      return false;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Silakan coba lagi.");
      return false;
    }
  };

  const handleCreateShoppingItem = async (payload: CreateShoppingListItemBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createShoppingMutation.mutateAsync({ data: payload });
      const result = interpretShoppingResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          `Item "${result.data.product_name ?? ""}" ditambahkan ke daftar belanja kulakan.`,
        );
        await queryClient.invalidateQueries({ queryKey: getListShoppingListQueryKey() });
        return true;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      setActionError(result.message);
      return false;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Silakan coba lagi.");
      return false;
    }
  };

  const handleUpdateShoppingItem = async (
    id: number,
    payload: UpdateShoppingListItemBody,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await updateShoppingMutation.mutateAsync({ id, data: payload });
      const result = interpretShoppingResponse(response);
      if (result.kind === "success") {
        setActionSuccess("Status daftar belanja kulakan berhasil diperbarui.");
        await queryClient.invalidateQueries({ queryKey: getListShoppingListQueryKey() });
        return true;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      setActionError(result.message);
      return false;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Silakan coba lagi.");
      return false;
    }
  };

  const handleResolveFlag = async (id: number, resolutionNote: string) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await resolveFlagMutation.mutateAsync({
        id,
        data: { resolution_note: resolutionNote.trim() },
      });
      const result = interpretResolveFlagResponse(response);
      if (result.kind === "success") {
        setActionSuccess("Penanda konflik stok telah ditutup.");
        await queryClient.invalidateQueries({ queryKey: getListStockReviewFlagsQueryKey() });
        return true;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return false;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return false;
      }
      setActionError(result.message);
      return false;
    } catch {
      setActionError("Tidak dapat terhubung ke server. Silakan coba lagi.");
      return false;
    }
  };

  const selectedUnit = units.find((u) => u.id === effectiveUnitId) ?? null;

  return {
    isOwner,
    units,
    selectedUnit,
    selectedUnitId: effectiveUnitId,
    handleSelectUnit,
    activeTab,
    setActiveTab,
    statusFilter,
    setStatusFilter,
    batchProductId,
    setBatchProductId,
    stockLevels,
    lowStockItems,
    productBatches,
    movements,
    shoppingItems,
    reviewFlags,
    isLoadingUnits: unitsQuery.isLoading,
    isLoadingStock: stockQuery.isLoading,
    isLoadingBatches: batchesQuery.isLoading,
    isLoadingMovements: movementsQuery.isLoading,
    isLoadingShopping: shoppingQuery.isLoading,
    isSubmittingAdjustment: createAdjustmentMutation.isPending,
    isSubmittingShopping:
      createShoppingMutation.isPending || updateShoppingMutation.isPending,
    isResolvingFlag: resolveFlagMutation.isPending,
    actionError,
    actionSuccess,
    handleCreateAdjustment,
    handleCreateShoppingItem,
    handleUpdateShoppingItem,
    handleResolveFlag,
  };
}
