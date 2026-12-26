import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useMemo, useState } from "react";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type {
  BusinessUnitItem,
  CategoryItem,
} from "@/features/master/services/master-service";
import {
  getDisplaySellingPrice,
  type ProductItem,
} from "@/features/products/services/product-service";
import type {
  CancelSaleBody,
  CorrectSaleBody,
  CreateSaleBody,
} from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  useListBusinessUnits,
  useListCategories,
} from "@/shared/api/generated/client/master/master";
import {
  getGetSaleByIdQueryKey,
  getListSalesQueryKey,
  useCancelSale,
  useCorrectSale,
  useCreateSale,
  useGetSaleById,
  useListSales,
} from "@/shared/api/generated/client/penjualan/penjualan";
import {
  getListInventoryStockQueryKey,
  getListLowStockQueryKey,
  useListInventoryStock,
} from "@/shared/api/generated/client/persediaan/persediaan";
import { useListProducts } from "@/shared/api/generated/client/produk/produk";
import {
  generateClientUuid,
  interpretCreateSaleResponse,
  interpretSaleActionResponse,
  type CartLine,
  type SaleRecord,
  type SaleSummaryRecord,
  type SubmissionStatus,
} from "../services/sales-service";

export function useSalesWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";

  // AC-SAL-001: Unit usaha harus dipilih secara sadar sebelum kasir memulai transaksi.
  const [selectedUnitId, setSelectedUnitId] = useState<string>("");
  const [searchText, setSearchText] = useState<string>("");
  const [selectedCategoryId, setSelectedCategoryId] = useState<string>("");
  const [cart, setCart] = useState<CartLine[]>([]);
  const [pendingClientUuid, setPendingClientUuid] = useState<string>(() =>
    generateClientUuid(),
  );
  const [submissionStatus, setSubmissionStatus] =
    useState<SubmissionStatus>("idle");
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);
  const [lastReceipt, setLastReceipt] = useState<SaleRecord | null>(null);
  const [selectedSaleId, setSelectedSaleId] = useState<number | null>(null);
  const [historyStatusFilter, setHistoryStatusFilter] = useState<
    "" | "completed" | "cancelled"
  >("");

  const authFetchOptions = token
    ? { headers: bearerAuthHeaders(token) }
    : undefined;

  const unitsQuery = useListBusinessUnits({
    query: { enabled: Boolean(token), retry: false },
    fetch: authFetchOptions,
  });

  const categoriesQuery = useListCategories(
    selectedUnitId ? { business_unit_id: selectedUnitId } : undefined,
    {
      query: { enabled: Boolean(token) && Boolean(selectedUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  const productsQuery = useListProducts(
    selectedUnitId
      ? {
          business_unit_id: selectedUnitId,
          is_active: true,
          q: searchText.trim() || undefined,
          category_id: selectedCategoryId
            ? Number(selectedCategoryId)
            : undefined,
          page: 1,
          per_page: 100,
        }
      : undefined,
    {
      query: { enabled: Boolean(token) && Boolean(selectedUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  const stockQuery = useListInventoryStock(
    selectedUnitId
      ? { business_unit_id: selectedUnitId, page: 1, per_page: 100 }
      : undefined,
    {
      query: { enabled: Boolean(token) && Boolean(selectedUnitId), retry: false },
      fetch: authFetchOptions,
    },
  );

  const salesQuery = useListSales(
    {
      business_unit_id: selectedUnitId || undefined,
      status: historyStatusFilter || undefined,
      page: 1,
      per_page: 25,
    },
    {
      query: { enabled: Boolean(token), retry: false },
      fetch: authFetchOptions,
    },
  );

  const saleDetailQuery = useGetSaleById(selectedSaleId ?? 0, {
    query: { enabled: Boolean(token) && selectedSaleId !== null, retry: false },
    fetch: authFetchOptions,
  });

  useEffect(() => {
    const statuses = [
      unitsQuery.data?.status,
      categoriesQuery.data?.status,
      productsQuery.data?.status,
      stockQuery.data?.status,
      salesQuery.data?.status,
      saleDetailQuery.data?.status,
    ];
    if (statuses.includes(423)) markLocked();
    else if (statuses.includes(401)) clearSession();
  }, [
    unitsQuery.data,
    categoriesQuery.data,
    productsQuery.data,
    stockQuery.data,
    salesQuery.data,
    saleDetailQuery.data,
    markLocked,
    clearSession,
  ]);

  const units: BusinessUnitItem[] =
    unitsQuery.data?.status === 200 ? unitsQuery.data.data.data : [];
  const categories: CategoryItem[] =
    categoriesQuery.data?.status === 200 ? categoriesQuery.data.data.data : [];
  const products: ProductItem[] =
    productsQuery.data?.status === 200 ? (productsQuery.data.data.data ?? []) : [];
  const sales: SaleSummaryRecord[] =
    salesQuery.data?.status === 200 ? salesQuery.data.data.data : [];
  const selectedSaleDetail: SaleRecord | null =
    saleDetailQuery.data?.status === 200 ? saleDetailQuery.data.data.data : null;

  const stockByProductId = useMemo(() => {
    const map = new Map<number, number>();
    if (stockQuery.data?.status === 200) {
      for (const s of stockQuery.data.data.data) {
        if (s.product_id !== undefined && s.stock_qty !== undefined) {
          map.set(s.product_id, s.stock_qty);
        }
      }
    }
    return map;
  }, [stockQuery.data]);

  const createMutation = useCreateSale({ fetch: authFetchOptions });
  const cancelMutation = useCancelSale({ fetch: authFetchOptions });
  const correctMutation = useCorrectSale({ fetch: authFetchOptions });

  const handleSelectUnit = (unitId: string) => {
    setSelectedUnitId(unitId);
    setSelectedCategoryId("");
    setSearchText("");
    setCart([]);
    setPendingClientUuid(generateClientUuid());
    setSubmissionStatus("idle");
    setActionError(null);
    setActionSuccess(null);
  };

  const handleAddToCart = (product: ProductItem) => {
    const prodId = product.id;
    if (prodId === undefined) return;
    const price = getDisplaySellingPrice(product);
    const available = stockByProductId.get(prodId) ?? null;

    setCart((prev) => {
      const existing = prev.find((c) => c.productId === prodId);
      if (existing) {
        return prev.map((c) =>
          c.productId === prodId
            ? { ...c, quantity: Number((c.quantity + 1).toFixed(3)) }
            : c,
        );
      }
      return [
        ...prev,
        {
          productId: prodId,
          name: product.name ?? "Produk",
          baseUnit: product.base_unit ?? "pcs",
          unitPrice: price,
          availableStock: available,
          quantity: 1,
        },
      ];
    });
    setPendingClientUuid(generateClientUuid());
    setSubmissionStatus("idle");
    setActionError(null);
  };

  const handleUpdateCartQuantity = (productId: number, quantity: number) => {
    if (Number.isNaN(quantity) || quantity <= 0) {
      handleRemoveFromCart(productId);
      return;
    }
    setCart((prev) =>
      prev.map((c) =>
        c.productId === productId
          ? { ...c, quantity: Number(quantity.toFixed(3)) }
          : c,
      ),
    );
    setPendingClientUuid(generateClientUuid());
    setSubmissionStatus("idle");
    setActionError(null);
  };

  const handleRemoveFromCart = (productId: number) => {
    setCart((prev) => prev.filter((c) => c.productId !== productId));
    setPendingClientUuid(generateClientUuid());
    setSubmissionStatus("idle");
    setActionError(null);
  };

  const handleSubmitSale = async (
    payloadWithoutUuid: Omit<CreateSaleBody, "client_uuid">,
  ) => {
    setActionError(null);
    setActionSuccess(null);
    setSubmissionStatus("sending");

    try {
      const response = await createMutation.mutateAsync({
        data: {
          ...payloadWithoutUuid,
          client_uuid: pendingClientUuid,
        },
      });
      const result = interpretCreateSaleResponse(response);
      if (result.kind === "success") {
        setSubmissionStatus("success");
        setLastReceipt(result.sale);
        setActionSuccess(
          result.idempotentReplay
            ? `Transaksi ${result.sale.sale_number} sudah tercatat sebelumnya (idempoten).`
            : `Transaksi ${result.sale.sale_number} berhasil dicatat.`,
        );
        setCart([]);
        setPendingClientUuid(generateClientUuid());
        await queryClient.invalidateQueries({
          queryKey: getListSalesQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getListInventoryStockQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getListLowStockQueryKey(),
        });
        return result.sale;
      }
      if (result.kind === "session_locked") {
        setSubmissionStatus("failed");
        markLocked();
        return null;
      }
      if (result.kind === "unauthenticated") {
        setSubmissionStatus("failed");
        clearSession();
        return null;
      }
      setSubmissionStatus("failed");
      setActionError(result.message);
      return null;
    } catch {
      // CON-08 & CON-09: pertahankan keranjang & client_uuid yang sama agar retry aman!
      setSubmissionStatus("failed");
      setActionError(
        "Gagal mengirim ke server. Keranjang dipertahankan — gunakan 'Coba Kirim Ulang' dengan ID transaksi yang sama.",
      );
      return null;
    }
  };

  const handleCancelSale = async (saleId: number, body: CancelSaleBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await cancelMutation.mutateAsync({
        id: saleId,
        data: body,
      });
      const result = interpretSaleActionResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          `Transaksi ${result.sale.sale_number} berhasil dibatalkan dan stok dikembalikan ke batch asal.`,
        );
        await queryClient.invalidateQueries({
          queryKey: getListSalesQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getGetSaleByIdQueryKey(saleId),
        });
        await queryClient.invalidateQueries({
          queryKey: getListInventoryStockQueryKey(),
        });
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
      setActionError("Tidak dapat terhubung ke server untuk membatalkan transaksi.");
      return false;
    }
  };

  const handleCorrectSale = async (saleId: number, body: CorrectSaleBody) => {
    setActionError(null);
    setActionSuccess(null);
    try {
      const response = await correctMutation.mutateAsync({
        id: saleId,
        data: body,
      });
      const result = interpretSaleActionResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          `Koreksi transaksi ${result.sale.sale_number} berhasil dicatat dengan riwayat sebelum/sesudah.`,
        );
        await queryClient.invalidateQueries({
          queryKey: getListSalesQueryKey(),
        });
        await queryClient.invalidateQueries({
          queryKey: getGetSaleByIdQueryKey(saleId),
        });
        await queryClient.invalidateQueries({
          queryKey: getListInventoryStockQueryKey(),
        });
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
      setActionError("Tidak dapat terhubung ke server untuk mengoreksi transaksi.");
      return false;
    }
  };

  return {
    user,
    isOwner,
    units,
    categories,
    products,
    stockByProductId,
    sales,
    selectedSaleId,
    setSelectedSaleId,
    selectedSaleDetail,
    isLoadingDetail: saleDetailQuery.isLoading,
    selectedUnitId,
    handleSelectUnit,
    searchText,
    setSearchText,
    selectedCategoryId,
    setSelectedCategoryId,
    historyStatusFilter,
    setHistoryStatusFilter,
    cart,
    pendingClientUuid,
    submissionStatus,
    actionError,
    actionSuccess,
    lastReceipt,
    setLastReceipt,
    isLoadingUnits: unitsQuery.isLoading,
    isLoadingProducts: productsQuery.isLoading,
    isLoadingSales: salesQuery.isLoading,
    isSubmitting: createMutation.isPending,
    isCancelling: cancelMutation.isPending,
    isCorrecting: correctMutation.isPending,
    handleAddToCart,
    handleUpdateCartQuantity,
    handleRemoveFromCart,
    handleSubmitSale,
    handleCancelSale,
    handleCorrectSale,
  };
}
