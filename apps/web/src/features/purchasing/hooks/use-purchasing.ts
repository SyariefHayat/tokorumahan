import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type { BusinessUnitItem } from "@/features/master/services/master-service";
import {
  isOwnerProduct,
  type OwnerProductItem,
} from "@/features/products/services/product-service";
import { useListBusinessUnits } from "@/shared/api/generated/client/master/master";
import {
  getListStockPurchasesQueryKey,
  useCreateStockPurchase,
  useListStockPurchases,
} from "@/shared/api/generated/client/pembelian/pembelian";
import {
  getListInventoryStockQueryKey,
  getListLowStockQueryKey,
  getListStockMovementsQueryKey,
} from "@/shared/api/generated/client/persediaan/persediaan";
import { useListProducts } from "@/shared/api/generated/client/produk/produk";
import type { CreateStockPurchaseBody } from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  interpretCreatePurchaseResponse,
  type StockPurchaseRecord,
} from "../services/purchasing-service";

export function usePurchasingWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const authFetchOptions = token ? { headers: bearerAuthHeaders(token) } : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token) && isOwner, retry: false },
    fetch: authFetchOptions,
  });

  const units: BusinessUnitItem[] =
    unitsQuery.data?.status === 200 ? unitsQuery.data.data.data : [];
  const effectiveUnitId = selectedUnitId ?? units[0]?.id ?? null;

  const productsQuery = useListProducts(
    effectiveUnitId
      ? { business_unit_id: effectiveUnitId, is_active: true, page: 1, per_page: 100 }
      : undefined,
    {
      query: { enabled: Boolean(token) && isOwner && Boolean(effectiveUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  const purchasesQuery = useListStockPurchases(
    effectiveUnitId
      ? { business_unit_id: effectiveUnitId, page: 1, per_page: 25 }
      : undefined,
    {
      query: { enabled: Boolean(token) && isOwner && Boolean(effectiveUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  useEffect(() => {
    const statuses = [
      unitsQuery.data?.status,
      productsQuery.data?.status,
      purchasesQuery.data?.status,
    ];
    if (statuses.includes(423)) markLocked();
    else if (statuses.includes(401)) clearSession();
  }, [unitsQuery.data, productsQuery.data, purchasesQuery.data, markLocked, clearSession]);

  const ownerProducts: OwnerProductItem[] =
    productsQuery.data?.status === 200
      ? (productsQuery.data.data.data ?? []).filter(isOwnerProduct)
      : [];

  const purchases: StockPurchaseRecord[] =
    purchasesQuery.data?.status === 200 ? purchasesQuery.data.data.data : [];

  const createMutation = useCreateStockPurchase({ fetch: authFetchOptions });

  const handleSelectUnit = (unitId: string) => {
    setSelectedUnitId(unitId);
    setActionError(null);
    setActionSuccess(null);
  };

  const handleCreatePurchase = async (payload: CreateStockPurchaseBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createMutation.mutateAsync({ data: payload });
      const result = interpretCreatePurchaseResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          result.idempotentReplay
            ? `Kulakan #${result.purchase.id} sudah tercatat sebelumnya (idempoten).`
            : `Kulakan #${result.purchase.id} berhasil dicatat dan stok telah masuk ke batch persediaan.`,
        );
        await queryClient.invalidateQueries({ queryKey: getListStockPurchasesQueryKey() });
        await queryClient.invalidateQueries({ queryKey: getListInventoryStockQueryKey() });
        await queryClient.invalidateQueries({ queryKey: getListLowStockQueryKey() });
        await queryClient.invalidateQueries({ queryKey: getListStockMovementsQueryKey() });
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
    products: ownerProducts,
    purchases,
    isLoadingUnits: unitsQuery.isLoading,
    isLoadingPurchases: purchasesQuery.isLoading,
    isSubmitting: createMutation.isPending,
    actionError,
    actionSuccess,
    handleCreatePurchase,
  };
}
