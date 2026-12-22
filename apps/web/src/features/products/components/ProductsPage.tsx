import { zodResolver } from "@hookform/resolvers/zod";
import {
  History,
  Package,
  Pencil,
  Plus,
  Power,
  Scale,
  Search,
  Store,
  Trash2,
  X,
} from "lucide-react";
import { useState } from "react";
import { useFieldArray, useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { formatRupiah } from "@/shared/lib/format";
import { type ActiveFilter, useProductsWorkspace } from "../hooks/use-products";
import {
  type ProductFormValues,
  productFormSchema,
} from "../schemas/product-form.schema";
import {
  formatWibDateTime,
  getDisplaySellingPrice,
  isOwnerProduct,
  type OwnerProductItem,
  type ProductItem,
} from "../services/product-service";

const EMPTY_FORM_VALUES: ProductFormValues = {
  category_id: "",
  code: "",
  barcode: "",
  name: "",
  base_unit: "",
  min_stock: "0",
  cost_price: "0",
  selling_price: "",
  units: [],
};

interface UnitDraftRow {
  unit_name: string;
  factor_to_base: string;
}

export function ProductsPage() {
  const {
    isOwner,
    units,
    selectedUnit,
    selectedUnitId,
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
    isLoadingUnits,
    isLoadingProducts,
    isLoadingPriceHistory,
    isCreating,
    isUpdating,
    isSavingUnits,
    actionError,
    actionSuccess,
    handleCreateProduct,
    handleUpdateProduct,
    handleReplaceUnits,
  } = useProductsWorkspace();

  const [formOpen, setFormOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<OwnerProductItem | null>(
    null,
  );
  const [unitsEditorProduct, setUnitsEditorProduct] =
    useState<OwnerProductItem | null>(null);
  const [unitDrafts, setUnitDrafts] = useState<UnitDraftRow[]>([]);
  const [unitEditorError, setUnitEditorError] = useState<string | null>(null);

  const form = useForm<ProductFormValues>({
    resolver: zodResolver(productFormSchema),
    defaultValues: EMPTY_FORM_VALUES,
  });

  const { fields: unitFields, append: appendUnitField, remove: removeUnitField } =
    useFieldArray({
      control: form.control,
      name: "units",
    });

  const categoryMap = new Map(categories.map((c) => [c.id, c.name]));

  const openCreateForm = () => {
    setEditingProduct(null);
    setUnitsEditorProduct(null);
    setHistoryProductId(null);
    form.reset(EMPTY_FORM_VALUES);
    setFormOpen(true);
  };

  const openEditForm = (product: OwnerProductItem) => {
    setEditingProduct(product);
    setUnitsEditorProduct(null);
    form.reset({
      category_id: product.category_id != null ? String(product.category_id) : "",
      code: product.code ?? "",
      barcode: product.barcode ?? "",
      name: product.name ?? "",
      base_unit: product.base_unit ?? "",
      min_stock: String(product.min_stock ?? 0),
      cost_price: String(product.current_cost_price ?? 0),
      selling_price: String(product.current_selling_price ?? 0),
      units: [],
    });
    setFormOpen(true);
  };

  const closeForm = () => {
    setFormOpen(false);
    setEditingProduct(null);
    form.reset(EMPTY_FORM_VALUES);
  };

  const openUnitsEditor = (product: OwnerProductItem) => {
    setFormOpen(false);
    setEditingProduct(null);
    setUnitEditorError(null);
    setUnitsEditorProduct(product);
    setUnitDrafts(
      (product.units ?? []).map((u) => ({
        unit_name: u.unit_name,
        factor_to_base: String(u.factor_to_base),
      })),
    );
  };

  const onSubmitProduct = form.handleSubmit(async (values) => {
    if (!selectedUnitId) {
      return;
    }

    const parsedCategoryId = values.category_id ? Number(values.category_id) : null;
    const parsedMinStock = values.min_stock === "" ? 0 : Number(values.min_stock);
    const parsedCostPrice = values.cost_price === "" ? 0 : Number(values.cost_price);
    const parsedSellingPrice = Number(values.selling_price);

    if (editingProduct?.id != null) {
      const ok = await handleUpdateProduct(editingProduct.id, {
        category_id: parsedCategoryId,
        code: values.code.trim() || null,
        barcode: values.barcode.trim() || null,
        name: values.name.trim(),
        min_stock: parsedMinStock,
        current_cost_price: parsedCostPrice,
        current_selling_price: parsedSellingPrice,
      });
      if (ok) {
        closeForm();
      }
      return;
    }

    const ok = await handleCreateProduct({
      business_unit_id: selectedUnitId,
      category_id: parsedCategoryId ?? undefined,
      code: values.code.trim() || undefined,
      barcode: values.barcode.trim() || undefined,
      name: values.name.trim(),
      base_unit: values.base_unit.trim(),
      min_stock: parsedMinStock,
      cost_price: parsedCostPrice,
      selling_price: parsedSellingPrice,
      units: values.units.map((u) => ({
        unit_name: u.unit_name.trim(),
        factor_to_base: Number(u.factor_to_base),
      })),
    });
    if (ok) {
      closeForm();
    }
  });

  const onSaveUnits = async () => {
    if (!unitsEditorProduct?.id) {
      return;
    }
    setUnitEditorError(null);

    const baseLower = (unitsEditorProduct.base_unit ?? "").trim().toLowerCase();
    const seen = new Set<string>();
    const payload = [];

    for (const row of unitDrafts) {
      const name = row.unit_name.trim();
      const factor = Number(row.factor_to_base);
      if (!name) {
        setUnitEditorError("Nama satuan alternatif tidak boleh kosong.");
        return;
      }
      if (name.toLowerCase() === baseLower) {
        setUnitEditorError(
          `Satuan alternatif tidak boleh sama dengan satuan dasar (${unitsEditorProduct.base_unit}).`,
        );
        return;
      }
      if (seen.has(name.toLowerCase())) {
        setUnitEditorError(`Satuan alternatif "${name}" duplikat.`);
        return;
      }
      if (!Number.isFinite(factor) || factor <= 0) {
        setUnitEditorError(`Faktor konversi untuk "${name}" harus lebih besar dari 0.`);
        return;
      }
      seen.add(name.toLowerCase());
      payload.push({ unit_name: name, factor_to_base: factor });
    }

    const ok = await handleReplaceUnits(unitsEditorProduct.id, payload);
    if (ok) {
      setUnitsEditorProduct(null);
    }
  };

  const handleToggleProductActive = async (product: ProductItem) => {
    if (product.id == null) {
      return;
    }
    const nextActive = !(product.is_active ?? true);
    await handleUpdateProduct(
      product.id,
      { is_active: nextActive },
      nextActive
        ? `Produk "${product.name ?? ""}" diaktifkan kembali.`
        : `Produk "${product.name ?? ""}" dinonaktifkan.`,
    );
  };

  const historyProduct = products.find((p) => p.id === historyProductId) ?? null;

  return (
    <div className="space-y-6">
      <header className="space-y-1">
        <h1 className="text-xl font-semibold">Katalog Produk</h1>
        <p className="text-sm text-muted-foreground">
          {isOwner
            ? "Kelola produk per unit usaha, satuan konversi pembelian, harga modal/jual, dan riwayat harga."
            : "Cari produk aktif per unit usaha berdasarkan nama, kode, kategori, atau barcode."}
        </p>
      </header>

      <section aria-labelledby="product-units-heading" className="space-y-3">
        <h2
          id="product-units-heading"
          className="text-sm font-semibold uppercase tracking-wide text-muted-foreground"
        >
          Unit Usaha
        </h2>

        {isLoadingUnits ? (
          <p className="text-sm text-muted-foreground">Memuat daftar unit usaha...</p>
        ) : (
          <div className="grid gap-3 sm:grid-cols-3">
            {units.map((unit) => {
              const isSelected = unit.id === selectedUnitId;
              return (
                <button
                  key={unit.id}
                  type="button"
                  onClick={() => {
                    closeForm();
                    setUnitsEditorProduct(null);
                    handleSelectUnit(unit.id);
                  }}
                  aria-pressed={isSelected}
                  className={`flex flex-col items-start rounded-xl border p-4 text-left transition-colors ${
                    isSelected
                      ? "border-primary bg-primary/5 ring-2 ring-primary/20"
                      : "bg-card hover:bg-muted/40"
                  }`}
                >
                  <div className="mb-1 flex w-full items-center justify-between gap-2">
                    <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-primary">
                      <Store className="size-3.5" aria-hidden="true" />
                      {unit.code}
                    </span>
                    <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[11px] font-medium text-emerald-800">
                      {unit.is_active ? "Aktif" : "Nonaktif"}
                    </span>
                  </div>
                  <span className="text-base font-semibold">{unit.name}</span>
                </button>
              );
            })}
          </div>
        )}
      </section>

      {selectedUnit && (
        <section
          aria-labelledby="catalog-heading"
          className="space-y-4 rounded-xl border bg-card p-5"
        >
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Package className="size-4 text-primary" aria-hidden="true" />
              <h2 id="catalog-heading" className="text-base font-semibold">
                Produk — {selectedUnit.name} ({selectedUnit.code})
              </h2>
            </div>

            {isOwner && (
              <Button type="button" onClick={openCreateForm}>
                <Plus className="size-4" aria-hidden="true" />
                Tambah Produk
              </Button>
            )}
          </div>

          {actionError && (
            <div
              role="alert"
              className="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm text-destructive"
            >
              {actionError}
            </div>
          )}

          {actionSuccess && (
            <div
              role="status"
              className="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-900"
            >
              {actionSuccess}
            </div>
          )}

          <div className="grid gap-3 sm:grid-cols-3">
            <div className="relative">
              <label htmlFor="product-search" className="sr-only">
                Cari nama, kode, atau barcode
              </label>
              <Search
                className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"
                aria-hidden="true"
              />
              <input
                id="product-search"
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Cari nama, kode, atau barcode..."
                className="flex h-10 w-full rounded-md border border-input bg-background pl-9 pr-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              />
            </div>

            <div>
              <label htmlFor="product-category-filter" className="sr-only">
                Filter kategori
              </label>
              <select
                id="product-category-filter"
                value={selectedCategoryId}
                onChange={(e) => setSelectedCategoryId(e.target.value)}
                className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              >
                <option value="">Semua kategori</option>
                {categories.map((cat) => (
                  <option key={cat.id} value={String(cat.id)}>
                    {cat.name}
                    {cat.is_active ? "" : " (Nonaktif)"}
                  </option>
                ))}
              </select>
            </div>

            {isOwner && (
              <div>
                <label htmlFor="product-status-filter" className="sr-only">
                  Filter status produk
                </label>
                <select
                  id="product-status-filter"
                  value={activeFilter}
                  onChange={(e) => setActiveFilter(e.target.value as ActiveFilter)}
                  className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
                >
                  <option value="all">Semua status</option>
                  <option value="active">Hanya aktif</option>
                  <option value="inactive">Hanya nonaktif</option>
                </select>
              </div>
            )}
          </div>

          {isOwner && formOpen && (
            <form
              onSubmit={onSubmitProduct}
              noValidate
              className="space-y-4 rounded-lg border bg-muted/20 p-4"
            >
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold">
                  {editingProduct ? `Ubah Produk: ${editingProduct.name}` : "Tambah Produk Baru"}
                </h3>
                <Button type="button" variant="ghost" size="sm" onClick={closeForm}>
                  <X className="size-4" aria-hidden="true" />
                  Tutup
                </Button>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <div className="space-y-1">
                  <label htmlFor="prod-name" className="text-xs font-medium">
                    Nama Produk *
                  </label>
                  <input
                    id="prod-name"
                    type="text"
                    placeholder="Contoh: Beras Ramos 5kg"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("name")}
                  />
                  {form.formState.errors.name && (
                    <p className="text-xs text-destructive" role="alert">
                      {form.formState.errors.name.message}
                    </p>
                  )}
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-category" className="text-xs font-medium">
                    Kategori ({selectedUnit.name})
                  </label>
                  <select
                    id="prod-category"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("category_id")}
                  >
                    <option value="">Tanpa kategori</option>
                    {activeCategories.map((cat) => (
                      <option key={cat.id} value={String(cat.id)}>
                        {cat.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-code" className="text-xs font-medium">
                    Kode Produk (opsional)
                  </label>
                  <input
                    id="prod-code"
                    type="text"
                    placeholder="Contoh: BRS-01"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("code")}
                  />
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-barcode" className="text-xs font-medium">
                    Barcode (opsional)
                  </label>
                  <input
                    id="prod-barcode"
                    type="text"
                    placeholder="Contoh: 8991234567890"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("barcode")}
                  />
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-base-unit" className="text-xs font-medium">
                    Satuan Dasar *
                  </label>
                  <input
                    id="prod-base-unit"
                    type="text"
                    disabled={Boolean(editingProduct)}
                    placeholder="Contoh: kg, pcs, galon, tabung"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm disabled:opacity-60"
                    {...form.register("base_unit")}
                  />
                  {form.formState.errors.base_unit && (
                    <p className="text-xs text-destructive" role="alert">
                      {form.formState.errors.base_unit.message}
                    </p>
                  )}
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-min-stock" className="text-xs font-medium">
                    Stok Minimum
                  </label>
                  <input
                    id="prod-min-stock"
                    type="number"
                    step="0.001"
                    min="0"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("min_stock")}
                  />
                  {form.formState.errors.min_stock && (
                    <p className="text-xs text-destructive" role="alert">
                      {form.formState.errors.min_stock.message}
                    </p>
                  )}
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-cost-price" className="text-xs font-medium">
                    Harga Modal (Rp)
                  </label>
                  <input
                    id="prod-cost-price"
                    type="number"
                    step="1"
                    min="0"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("cost_price")}
                  />
                  {form.formState.errors.cost_price && (
                    <p className="text-xs text-destructive" role="alert">
                      {form.formState.errors.cost_price.message}
                    </p>
                  )}
                </div>

                <div className="space-y-1">
                  <label htmlFor="prod-selling-price" className="text-xs font-medium">
                    Harga Jual (Rp) *
                  </label>
                  <input
                    id="prod-selling-price"
                    type="number"
                    step="1"
                    min="0"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                    {...form.register("selling_price")}
                  />
                  {form.formState.errors.selling_price && (
                    <p className="text-xs text-destructive" role="alert">
                      {form.formState.errors.selling_price.message}
                    </p>
                  )}
                </div>
              </div>

              {!editingProduct && (
                <div className="space-y-2 border-t pt-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-medium">
                      Satuan Pembelian Alternatif (mis. 1 karung = 50 kg)
                    </span>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() =>
                        appendUnitField({ unit_name: "", factor_to_base: "" })
                      }
                    >
                      <Plus className="size-3.5" aria-hidden="true" />
                      Tambah Satuan
                    </Button>
                  </div>

                  {unitFields.map((field, index) => (
                    <div key={field.id} className="flex flex-wrap items-start gap-2">
                      <div className="flex-1 min-w-[140px]">
                        <input
                          type="text"
                          placeholder="Nama satuan (mis. karung)"
                          aria-label={`Nama satuan alternatif ${index + 1}`}
                          className="flex h-9 w-full rounded-md border border-input bg-background px-3 text-sm"
                          {...form.register(`units.${index}.unit_name`)}
                        />
                        {form.formState.errors.units?.[index]?.unit_name && (
                          <p className="text-xs text-destructive" role="alert">
                            {form.formState.errors.units[index]?.unit_name?.message}
                          </p>
                        )}
                      </div>
                      <div className="w-36">
                        <input
                          type="number"
                          step="0.001"
                          min="0.001"
                          placeholder="Isi (mis. 50)"
                          aria-label={`Faktor konversi ${index + 1}`}
                          className="flex h-9 w-full rounded-md border border-input bg-background px-3 text-sm"
                          {...form.register(`units.${index}.factor_to_base`)}
                        />
                        {form.formState.errors.units?.[index]?.factor_to_base && (
                          <p className="text-xs text-destructive" role="alert">
                            {form.formState.errors.units[index]?.factor_to_base?.message}
                          </p>
                        )}
                      </div>
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        onClick={() => removeUnitField(index)}
                        aria-label={`Hapus satuan alternatif ${index + 1}`}
                      >
                        <Trash2 className="size-4" aria-hidden="true" />
                      </Button>
                    </div>
                  ))}
                </div>
              )}

              <div className="flex justify-end gap-2">
                <Button type="button" variant="outline" onClick={closeForm}>
                  Batal
                </Button>
                <Button type="submit" disabled={isCreating || isUpdating}>
                  {isCreating || isUpdating
                    ? "Menyimpan..."
                    : editingProduct
                      ? "Simpan Perubahan"
                      : "Simpan Produk"}
                </Button>
              </div>
            </form>
          )}

          {isOwner && unitsEditorProduct && (
            <div className="space-y-3 rounded-lg border bg-muted/20 p-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold">
                  Atur Satuan Pembelian — {unitsEditorProduct.name} (Satuan dasar:{" "}
                  {unitsEditorProduct.base_unit})
                </h3>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => setUnitsEditorProduct(null)}
                >
                  <X className="size-4" aria-hidden="true" />
                  Tutup
                </Button>
              </div>

              {unitEditorError && (
                <p className="text-xs text-destructive" role="alert">
                  {unitEditorError}
                </p>
              )}

              <div className="space-y-2">
                {unitDrafts.length === 0 && (
                  <p className="text-xs text-muted-foreground">
                    Belum ada satuan pembelian alternatif. Klik Tambah Satuan untuk menambahkan.
                  </p>
                )}
                {unitDrafts.map((row, idx) => (
                  <div key={idx} className="flex flex-wrap items-center gap-2">
                    <input
                      type="text"
                      value={row.unit_name}
                      onChange={(e) => {
                        const next = [...unitDrafts];
                        next[idx] = { ...next[idx], unit_name: e.target.value };
                        setUnitDrafts(next);
                      }}
                      placeholder="Nama satuan (mis. karung)"
                      aria-label={`Edit nama satuan ${idx + 1}`}
                      className="flex h-9 flex-1 min-w-[140px] rounded-md border border-input bg-background px-3 text-sm"
                    />
                    <input
                      type="number"
                      step="0.001"
                      min="0.001"
                      value={row.factor_to_base}
                      onChange={(e) => {
                        const next = [...unitDrafts];
                        next[idx] = { ...next[idx], factor_to_base: e.target.value };
                        setUnitDrafts(next);
                      }}
                      placeholder="Faktor konversi"
                      aria-label={`Edit faktor konversi ${idx + 1}`}
                      className="flex h-9 w-36 rounded-md border border-input bg-background px-3 text-sm"
                    />
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      onClick={() =>
                        setUnitDrafts(unitDrafts.filter((_, i) => i !== idx))
                      }
                      aria-label={`Hapus baris satuan ${idx + 1}`}
                    >
                      <Trash2 className="size-4" aria-hidden="true" />
                    </Button>
                  </div>
                ))}
              </div>

              <div className="flex flex-wrap justify-between gap-2 pt-1">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    setUnitDrafts([
                      ...unitDrafts,
                      { unit_name: "", factor_to_base: "" },
                    ])
                  }
                >
                  <Plus className="size-3.5" aria-hidden="true" />
                  Tambah Satuan
                </Button>
                <div className="flex gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => setUnitsEditorProduct(null)}
                  >
                    Batal
                  </Button>
                  <Button
                    type="button"
                    size="sm"
                    disabled={isSavingUnits}
                    onClick={() => void onSaveUnits()}
                  >
                    {isSavingUnits ? "Menyimpan..." : "Simpan Satuan"}
                  </Button>
                </div>
              </div>
            </div>
          )}

          {isOwner && historyProductId !== null && (
            <div className="space-y-3 rounded-lg border bg-muted/20 p-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold">
                  Riwayat Perubahan Harga — {historyProduct?.name ?? `#${historyProductId}`}
                </h3>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => setHistoryProductId(null)}
                >
                  <X className="size-4" aria-hidden="true" />
                  Tutup
                </Button>
              </div>

              {isLoadingPriceHistory ? (
                <p className="text-sm text-muted-foreground">Memuat riwayat harga...</p>
              ) : priceHistory.length === 0 ? (
                <p className="text-sm text-muted-foreground">
                  Belum ada riwayat perubahan harga.
                </p>
              ) : (
                <ul className="divide-y rounded-md border bg-background">
                  {priceHistory.map((entry, idx) => (
                    <li
                      key={`${entry.changed_at ?? idx}-${idx}`}
                      className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 text-xs sm:text-sm"
                    >
                      <div className="space-y-0.5">
                        <p>
                          Modal:{" "}
                          <span className="text-muted-foreground">
                            {entry.old_cost_price != null
                              ? formatRupiah(entry.old_cost_price)
                              : "Awal"}
                          </span>{" "}
                          →{" "}
                          <span className="font-medium">
                            {formatRupiah(entry.new_cost_price ?? 0)}
                          </span>
                        </p>
                        <p>
                          Jual:{" "}
                          <span className="text-muted-foreground">
                            {entry.old_selling_price != null
                              ? formatRupiah(entry.old_selling_price)
                              : "Awal"}
                          </span>{" "}
                          →{" "}
                          <span className="font-medium">
                            {formatRupiah(entry.new_selling_price ?? 0)}
                          </span>
                        </p>
                      </div>
                      <span className="text-xs text-muted-foreground">
                        {formatWibDateTime(entry.changed_at)}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}

          {isLoadingProducts ? (
            <p className="text-sm text-muted-foreground">Memuat daftar produk...</p>
          ) : products.length === 0 ? (
            <p className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
              Belum ada produk yang cocok pada unit usaha ini.
            </p>
          ) : (
            <ul className="divide-y rounded-lg border">
              {products.map((product) => {
                const ownerView = isOwner && isOwnerProduct(product);
                const categoryName =
                  product.category_id != null
                    ? (categoryMap.get(product.category_id) ?? `Kategori #${product.category_id}`)
                    : "Tanpa kategori";

                return (
                  <li
                    key={product.id}
                    className="flex flex-col gap-3 p-4 sm:flex-row sm:items-start sm:justify-between"
                  >
                    <div className="space-y-1.5">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold">{product.name}</span>
                        <span
                          className={`rounded-full px-2 py-0.5 text-[11px] font-medium ${
                            product.is_active
                              ? "bg-emerald-100 text-emerald-800"
                              : "bg-muted text-muted-foreground"
                          }`}
                        >
                          {product.is_active ? "Aktif" : "Nonaktif"}
                        </span>
                        <span className="rounded-full bg-secondary px-2 py-0.5 text-[11px] text-secondary-foreground">
                          {categoryName}
                        </span>
                      </div>

                      <div className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted-foreground">
                        <span>Satuan dasar: {product.base_unit}</span>
                        {product.code && <span>Kode: {product.code}</span>}
                        {product.barcode && <span>Barcode: {product.barcode}</span>}
                        <span>
                          Stok: {product.stock_qty ?? 0} {product.base_unit} ({product.stock_status ?? "habis"})
                        </span>
                      </div>

                      <div className="flex flex-wrap gap-x-4 gap-y-1 text-sm">
                        {ownerView && (
                          <span className="text-muted-foreground">
                            Harga Modal:{" "}
                            <strong className="text-foreground">
                              {formatRupiah(product.current_cost_price ?? 0)}
                            </strong>
                          </span>
                        )}
                        <span className="text-muted-foreground">
                          Harga Jual:{" "}
                          <strong className="text-foreground">
                            {formatRupiah(getDisplaySellingPrice(product))}
                          </strong>
                        </span>
                        {ownerView && (
                          <span className="text-xs text-muted-foreground self-center">
                            Stok Min: {product.min_stock ?? 0} {product.base_unit}
                          </span>
                        )}
                      </div>

                      {ownerView && product.units && product.units.length > 0 && (
                        <div className="flex flex-wrap gap-1.5 pt-0.5">
                          {product.units.map((u) => (
                            <span
                              key={u.unit_name}
                              className="rounded border bg-muted/40 px-2 py-0.5 text-xs"
                            >
                              1 {u.unit_name} = {u.factor_to_base} {product.base_unit}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>

                    {ownerView && (
                      <div className="flex flex-wrap items-center gap-1.5">
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() => openEditForm(product)}
                        >
                          <Pencil className="size-3.5" aria-hidden="true" />
                          Ubah
                        </Button>
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() => openUnitsEditor(product)}
                        >
                          <Scale className="size-3.5" aria-hidden="true" />
                          Satuan
                        </Button>
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() =>
                            setHistoryProductId(
                              historyProductId === product.id
                                ? null
                                : (product.id ?? null),
                            )
                          }
                        >
                          <History className="size-3.5" aria-hidden="true" />
                          Riwayat Harga
                        </Button>
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          disabled={isUpdating}
                          onClick={() => void handleToggleProductActive(product)}
                        >
                          <Power className="size-3.5" aria-hidden="true" />
                          {product.is_active ? "Nonaktifkan" : "Aktifkan"}
                        </Button>
                      </div>
                    )}
                  </li>
                );
              })}
            </ul>
          )}
        </section>
      )}
    </div>
  );
}
