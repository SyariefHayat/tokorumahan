import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { bearerAuthHeaders } from "@/features/auth/services/auth-service";
import { useAuthStore } from "@/features/auth/store/auth-store";
import {
  getListCategoriesQueryKey,
  useCreateCategory,
  useListBusinessUnits,
  useListCategories,
  useUpdateCategory,
} from "@/shared/api/generated/client/master/master";
import {
  createCategoryFormSchema,
  type CreateCategoryFormValues,
} from "../schemas/master-form.schema";
import {
  interpretCategoryMutationResponse,
  type BusinessUnitItem,
  type CategoryItem,
} from "../services/master-service";

export function useMasterWorkspace() {
  const queryClient = useQueryClient();
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const markLocked = useAuthStore((s) => s.markLocked);
  const clearSession = useAuthStore((s) => s.clearSession);

  const isOwner = user?.role === "owner";
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>(null);
  const [activeOnly, setActiveOnly] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const authFetchOptions = token ? { headers: bearerAuthHeaders(token) } : undefined;

  const unitsQuery = useListBusinessUnits({
    query: {
      enabled: Boolean(token),
      retry: false,
    },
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

  const categoriesParams = effectiveUnitId
    ? { business_unit_id: effectiveUnitId, active_only: activeOnly }
    : undefined;

  const categoriesQuery = useListCategories(categoriesParams, {
    query: {
      enabled: Boolean(token) && Boolean(effectiveUnitId),
      retry: false,
    },
    fetch: authFetchOptions,
  });

  useEffect(() => {
    if (categoriesQuery.data?.status === 423) {
      markLocked();
    } else if (categoriesQuery.data?.status === 401) {
      clearSession();
    }
  }, [categoriesQuery.data, markLocked, clearSession]);

  const categories: CategoryItem[] =
    categoriesQuery.data?.status === 200 ? categoriesQuery.data.data.data : [];

  const createMutation = useCreateCategory({ fetch: authFetchOptions });
  const updateMutation = useUpdateCategory({ fetch: authFetchOptions });

  const createForm = useForm<CreateCategoryFormValues>({
    resolver: zodResolver(createCategoryFormSchema),
    defaultValues: { name: "" },
  });

  const invalidateCategories = async () => {
    await queryClient.invalidateQueries({
      queryKey: getListCategoriesQueryKey(),
    });
  };

  const handleCreateCategory = createForm.handleSubmit(async (values) => {
    if (!effectiveUnitId) {
      return;
    }
    setActionError(null);
    setActionSuccess(null);

    try {
      const response = await createMutation.mutateAsync({
        data: {
          business_unit_id: effectiveUnitId,
          name: values.name.trim(),
        },
      });
      const result = interpretCategoryMutationResponse(response);
      if (result.kind === "success") {
        createForm.reset({ name: "" });
        setActionSuccess(`Kategori "${result.category.name}" berhasil ditambahkan.`);
        await invalidateCategories();
        return;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return;
      }
      setActionError(result.message);
    } catch {
      setActionError("Tidak dapat terhubung ke server. Silakan coba lagi.");
    }
  });

  const handleToggleCategoryActive = async (category: CategoryItem) => {
    setActionError(null);
    setActionSuccess(null);

    try {
      const response = await updateMutation.mutateAsync({
        id: category.id,
        data: { is_active: !category.is_active },
      });
      const result = interpretCategoryMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess(
          result.category.is_active
            ? `Kategori "${result.category.name}" diaktifkan kembali.`
            : `Kategori "${result.category.name}" dinonaktifkan.`,
        );
        await invalidateCategories();
        return;
      }
      if (result.kind === "session_locked") {
        markLocked();
        return;
      }
      if (result.kind === "unauthenticated") {
        clearSession();
        return;
      }
      setActionError(result.message);
    } catch {
      setActionError("Tidak dapat terhubung ke server. Silakan coba lagi.");
    }
  };

  const handleRenameCategory = async (category: CategoryItem, newName: string) => {
    const trimmed = newName.trim();
    if (!trimmed) {
      setActionError("Nama kategori wajib diisi.");
      return false;
    }
    setActionError(null);
    setActionSuccess(null);

    try {
      const response = await updateMutation.mutateAsync({
        id: category.id,
        data: { name: trimmed },
      });
      const result = interpretCategoryMutationResponse(response);
      if (result.kind === "success") {
        setActionSuccess(`Kategori diperbarui menjadi "${result.category.name}".`);
        await invalidateCategories();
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
    setSelectedUnitId,
    activeOnly,
    setActiveOnly,
    categories,
    isLoadingUnits: unitsQuery.isLoading,
    isLoadingCategories: categoriesQuery.isLoading,
    createForm,
    handleCreateCategory,
    handleToggleCategoryActive,
    handleRenameCategory,
    isCreating: createMutation.isPending,
    isUpdating: updateMutation.isPending,
    actionError,
    actionSuccess,
  };
}
