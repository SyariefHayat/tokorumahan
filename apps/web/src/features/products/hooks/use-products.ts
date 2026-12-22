import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type {
  BusinessUnitItem,
  CategoryItem,
} from "@/features/master/services/master-service";
import {
  useListBusinessUnits,
  useListCategories,
} from "@/shared/api/generated/client/master/master";
import {
  getListProductPriceHistoryQueryKey,
  getListProductsQueryKey,
  useCreateProduct,
  useListProductPriceHistory,
  useListProducts,
  useReplaceProductUnits,
  useUpdateProduct,
} from "@/shared/api/generated/client/produk/produk";
import type {
  CreateProductBody,
  ListProductsParams,
  ReplaceProductUnitsBodyItem,
  UpdateProductBody,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  interpretProductMutationResponse,
  interpretProductUnitsMutationResponse,
  type PriceHistoryItem,
  type ProductItem,
} from "../services/product-service";

export type ActiveFilter = "all" | "active" | "inactive";

export function useProductsWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedCategoryId, setSelectedCategoryId] = useState<string>("");
  const [activeFilter, setActiveFilter] = useState<ActiveFilter>(
    isOwner ? "all" : "active",
  );
  const [historyProductId, setHistoryProductId] = useState<number | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const authFetchOptions = token ? { headers: bearerAuthHeaders(token) } : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token), retry: false },
    fetch: authFetchOptions,
  });

  useEffect(() => {
    if (unitsQuery.data?.status === 423) {
      markLocked();
    } else if (unitsQuery.data?.status === 401) {
      clearSession();
    }
  }, [unitsQuery.data, markLocked, clearSession]);

  const units: BusinessUnitItem[] =
    unitsQuery.data?.status === 200 ? unitsQuery.data.data.data : [];
  const effectiveUnitId = selectedUnitId ?? units[0]?.id ?? null;

  const categoriesQuery = useListCategories(
    effectiveUnitId ? { business_unit_id: effectiveUnitId } : undefined,
    {
      query: { enabled: Boolean(token) && Boolean(effectiveUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  useEffect(() => {
    if (categoriesQuery.data?.status === 423) {
      markLocked();
    } else if (categoriesQuery.data?.status === 401) {
      clearSession();
    }
  }, [categoriesQuery.data, markLocked, clearSession]);

  const categories: CategoryItem[] =
    categoriesQuery.data?.status === 200 ? categoriesQuery.data.data.data : [];
  const activeCategories = categories.filter((c) => c.is_active);

  const productParams: ListProductsParams | undefined = effectiveUnitId
    ? {
        business_unit_id: effectiveUnitId,
        q: searchQuery.trim() || undefined,
        category_id: selectedCategoryId ? Number(selectedCategoryId) : undefined,
        is_active:
          activeFilter === "active"
            ? true
            : activeFilter === "inactive"
              ? false
              : undefined,
        page: 1,
        per_page: 50,
      }
    : undefined;

  const productsQuery = useListProducts(productParams, {
    query: { enabled: Boolean(token) && Boolean(effectiveUnitId), retry: false },
    fetch: authFetchOptions,
  });

  useEffect(() => {
    if (productsQuery.data?.status === 423) {
      markLocked();
    } else if (productsQuery.data?.status === 401) {
      clearSession();
    }
  }, [productsQuery.data, markLocked, clearSession]);

  const products: ProductItem[] =
    productsQuery.data?.status === 200 ? (productsQuery.data.data.data ?? []) : [];

  const priceHistoryQuery = useListProductPriceHistory(
    historyProductId ?? 0,
    { page: 1, per_page: 25 },
    {
      query: {
        enabled: Boolean(token) && isOwner && historyProductId !== null,
        retry: false,
      },
      fetch: authFetchOptions,
    },
  );

  useEffect(() => {
    if (priceHistoryQuery.data?.status === 423) {
      markLocked();
    } else if (priceHistoryQuery.data?.status === 401) {
      clearSession();
    }
  }, [priceHistoryQuery.data, markLocked, clearSession]);

  const priceHistory: PriceHistoryItem[] =
    priceHistoryQuery.data?.status === 200 ? priceHistoryQuery.data.data.data : [];

  const createMutation = useCreateProduct({ fetch: authFetchOptions });
  const updateMutation = useUpdateProduct({ fetch: authFetchOptions });
  const replaceUnitsMutation = useReplaceProductUnits({ fetch: authFetchOptions });

  const invalidateProducts = async (productId?: number) => {
    await queryClient.invalidateQueries({ queryKey: getListProductsQueryKey() });
    if (productId !== undefined) {
      await queryClient.invalidateQueries({
        queryKey: getListProductPriceHistoryQueryKey(productId),
      });
    }
  };

  const handleSelectUnit = (unitId: string) => {
    setSelectedUnitId(unitId);
    setSelectedCategoryId("");
    setHistoryProductId(null);
    setActionError(null);
    setActionSuccess(null);
  };

  const handleCreateProduct = async (payload: CreateProductBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await createMutation.mutateAsync({ data: payload });
      const result = interpretProductMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess(`Produk "${result.product.name ?? payload.name}" berhasil ditambahkan.`);
        await invalidateProducts(result.product.id);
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

  const handleUpdateProduct = async (
    productId: number,
    payload: UpdateProductBody,
    successMessage?: string,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await updateMutation.mutateAsync({ id: productId, data: payload });
      const result = interpretProductMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          successMessage ??
            `Produk "${result.product.name ?? ""}" berhasil diperbarui.`,
        );
        await invalidateProducts(productId);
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

  const handleReplaceUnits = async (
    productId: number,
    unitsPayload: ReplaceProductUnitsBodyItem[],
  ) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await replaceUnitsMutation.mutateAsync({
        id: productId,
        data: unitsPayload,
      });
      const result = interpretProductUnitsMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess("Satuan pembelian dan faktor konversi berhasil disimpan.");
        await invalidateProducts(productId);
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
    categories,
    activeCategories,
    products,
    searchQuery,
    setSearchQuery,
    selectedCategoryId,
    setSelectedCategoryId,
    activeFilter,
    setActiveFilter,
    historyProductId,
    setHistoryProductId,
    priceHistory,
    isLoadingUnits: unitsQuery.isLoading,
    isLoadingProducts: productsQuery.isLoading,
    isLoadingPriceHistory: priceHistoryQuery.isLoading,
    isCreating: createMutation.isPending,
    isUpdating: updateMutation.isPending,
    isSavingUnits: replaceUnitsMutation.isPending,
    actionError,
    actionSuccess,
    handleCreateProduct,
    handleUpdateProduct,
    handleReplaceUnits,
  };
}
