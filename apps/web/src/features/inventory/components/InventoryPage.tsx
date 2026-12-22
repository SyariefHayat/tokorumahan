import { zodResolver } from "@hookform/resolvers/zod";
import {
  AlertTriangle,
  ArrowDownUp,
  Boxes,
  CheckCircle2,
  ClipboardList,
  Layers,
  Plus,
  Store,
  X,
} from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { formatWibDateTime } from "@/features/products/services/product-service";
import { formatRupiah } from "@/shared/lib/format";
import {
  type InventoryTab,
  type StockStatusFilter,
  useInventoryWorkspace,
} from "../hooks/use-inventory";
import {
  type ShoppingItemFormValues,
  shoppingItemFormSchema,
  type StockAdjustmentFormValues,
  stockAdjustmentFormSchema,
} from "../schemas/inventory-form.schema";
import {
  movementTypeLabel,
  stockStatusLabel,
} from "../services/inventory-service";

export function InventoryPage() {
  const {
    isOwner,
    units,
    selectedUnit,
    selectedUnitId,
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
    isLoadingUnits,
    isLoadingStock,
    isLoadingBatches,
    isLoadingMovements,
    isLoadingShopping,
    isSubmittingAdjustment,
    isSubmittingShopping,
    isResolvingFlag,
    actionError,
    actionSuccess,
    handleCreateAdjustment,
    handleCreateShoppingItem,
    handleUpdateShoppingItem,
    handleResolveFlag,
  } = useInventoryWorkspace();

  const [adjustmentOpen, setAdjustmentOpen] = useState(false);
  const [resolveNotes, setResolveNotes] = useState<Record<number, string>>({});

  const adjustmentForm = useForm<StockAdjustmentFormValues>({
    resolver: zodResolver(stockAdjustmentFormSchema),
    defaultValues: {
      product_id: "",
      batch_id: "",
      adjustment_type: "correction",
      quantity_change: "",
      unit_cost: "",
      selling_price: "",
      reason: "",
    },
  });

  const shoppingForm = useForm<ShoppingItemFormValues>({
    resolver: zodResolver(shoppingItemFormSchema),
    defaultValues: {
      product_id: "",
      planned_qty: "",
      unit_label: "",
      note: "",
    },
  });

  const openFlagsCount = reviewFlags.filter((f) => f.status === "open").length;
  const depletedCount = lowStockItems.filter((s) => s.stock_status === "habis").length;
  const lowCount = lowStockItems.filter((s) => s.stock_status === "rendah").length;

  const productNameMap = new Map(
    stockLevels.map((s) => [s.product_id ?? 0, s.name ?? `Produk #${s.product_id}`]),
  );

  const onSubmitAdjustment = adjustmentForm.handleSubmit(async (values) => {
    if (!selectedUnitId) return;
    const ok = await handleCreateAdjustment({
      business_unit_id: selectedUnitId,
      product_id: Number(values.product_id),
      batch_id: values.batch_id ? Number(values.batch_id) : undefined,
      adjustment_type: values.adjustment_type,
      quantity_change: Number(values.quantity_change),
      unit_cost: values.unit_cost !== "" ? Number(values.unit_cost) : undefined,
      selling_price:
        values.selling_price !== "" ? Number(values.selling_price) : undefined,
      reason: values.reason.trim(),
    });
    if (ok) {
      adjustmentForm.reset();
      setAdjustmentOpen(false);
    }
  });

  const onSubmitShoppingItem = shoppingForm.handleSubmit(async (values) => {
    if (!selectedUnitId) return;
    const ok = await handleCreateShoppingItem({
      business_unit_id: selectedUnitId,
      product_id: Number(values.product_id),
      planned_qty: Number(values.planned_qty),
      unit_label: values.unit_label.trim() || undefined,
      note: values.note.trim() || undefined,
    });
    if (ok) {
      shoppingForm.reset();
    }
  });

  const batchProduct = stockLevels.find((s) => s.product_id === batchProductId) ?? null;

  return (
    <div className="space-y-6">
      <header className="space-y-1">
        <h1 className="text-xl font-semibold">Persediaan &amp; Batch Stok</h1>
        <p className="text-sm text-muted-foreground">
          {isOwner
            ? "Pantau saldo stok per unit usaha, batch penerimaan & HPP, penyesuaian beralasan, daftar kulakan manual, dan konflik sinkronisasi."
            : "Pantau ketersediaan stok produk per unit usaha secara terpisah."}
        </p>
      </header>

      <section aria-labelledby="inv-units-heading" className="space-y-3">
        <h2
          id="inv-units-heading"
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
                  onClick={() => handleSelectUnit(unit.id)}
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
        <section className="space-y-4 rounded-xl border bg-card p-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Boxes className="size-4 text-primary" aria-hidden="true" />
              <h2 className="text-base font-semibold">
                Persediaan — {selectedUnit.name} ({selectedUnit.code})
              </h2>
            </div>

            {isOwner && (
              <Button
                type="button"
                onClick={() => {
                  setActiveTab("stock");
                  setAdjustmentOpen((prev) => !prev);
                }}
              >
                <Plus className="size-4" aria-hidden="true" />
                Catat Penyesuaian / Rusak
              </Button>
            )}
          </div>

          {isOwner && (depletedCount > 0 || lowCount > 0 || openFlagsCount > 0) && (
            <div className="flex flex-wrap gap-2 text-xs">
              {depletedCount > 0 && (
                <span className="inline-flex items-center gap-1 rounded-full bg-destructive/15 px-3 py-1 font-medium text-destructive">
                  <AlertTriangle className="size-3.5" aria-hidden="true" />
                  {depletedCount} produk stok habis
                </span>
              )}
              {lowCount > 0 && (
                <span className="inline-flex items-center gap-1 rounded-full bg-amber-100 px-3 py-1 font-medium text-amber-900">
                  {lowCount} produk stok rendah
                </span>
              )}
              {openFlagsCount > 0 && (
                <span className="inline-flex items-center gap-1 rounded-full bg-orange-100 px-3 py-1 font-medium text-orange-900">
                  {openFlagsCount} konflik stok perlu ditinjau
                </span>
              )}
            </div>
          )}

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

          {isOwner && (
            <div role="tablist" aria-label="Menu persediaan" className="flex flex-wrap gap-2 border-b pb-3">
              {(
                [
                  { id: "stock", label: "Stok & Batch", icon: Boxes },
                  { id: "movements", label: "Pergerakan Stok", icon: ArrowDownUp },
                  { id: "shopping", label: "Daftar Kulakan Manual", icon: ClipboardList },
                  {
                    id: "flags",
                    label: `Tinjauan Konflik${openFlagsCount > 0 ? ` (${openFlagsCount})` : ""}`,
                    icon: AlertTriangle,
                  },
                ] as { id: InventoryTab; label: string; icon: typeof Boxes }[]
              ).map(({ id, label, icon: Icon }) => (
                <Button
                  key={id}
                  type="button"
                  role="tab"
                  aria-selected={activeTab === id}
                  variant={activeTab === id ? "default" : "outline"}
                  size="sm"
                  onClick={() => setActiveTab(id)}
                >
                  <Icon className="size-3.5" aria-hidden="true" />
                  {label}
                </Button>
              ))}
            </div>
          )}

          {activeTab === "stock" && (
            <div className="space-y-4">
              {isOwner && adjustmentOpen && (
                <form
                  onSubmit={onSubmitAdjustment}
                  noValidate
                  className="space-y-3 rounded-lg border bg-muted/20 p-4"
                >
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-semibold">
                      Catat Penyesuaian Stok / Barang Rusak / Hilang
                    </h3>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      onClick={() => setAdjustmentOpen(false)}
                    >
                      <X className="size-4" aria-hidden="true" />
                      Tutup
                    </Button>
                  </div>

                  <div className="grid gap-3 sm:grid-cols-2">
                    <div className="space-y-1">
                      <label htmlFor="adj-product" className="text-xs font-medium">
                        Produk *
                      </label>
                      <select
                        id="adj-product"
                        className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                        {...adjustmentForm.register("product_id")}
                      >
                        <option value="">Pilih produk...</option>
                        {stockLevels.map((s) => (
                          <option key={s.product_id} value={String(s.product_id)}>
                            {s.name} (Stok: {s.stock_qty ?? 0} {s.base_unit})
                          </option>
                        ))}
                      </select>
                      {adjustmentForm.formState.errors.product_id && (
                        <p className="text-xs text-destructive" role="alert">
                          {adjustmentForm.formState.errors.product_id.message}
                        </p>
                      )}
                    </div>

                    <div className="space-y-1">
                      <label htmlFor="adj-type" className="text-xs font-medium">
                        Jenis Penyesuaian *
                      </label>
                      <select
                        id="adj-type"
                        className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                        {...adjustmentForm.register("adjustment_type")}
                      >
                        <option value="correction">Koreksi Opname (+/-)</option>
                        <option value="damaged">Barang Rusak (-)</option>
                        <option value="lost">Barang Hilang (-)</option>
                      </select>
                    </div>

                    <div className="space-y-1">
                      <label htmlFor="adj-qty" className="text-xs font-medium">
                        Perubahan Kuantitas (satuan dasar) *
                      </label>
                      <input
                        id="adj-qty"
                        type="number"
                        step="0.001"
                        placeholder="Mis. 10 atau -2"
                        className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                        {...adjustmentForm.register("quantity_change")}
                      />
                      {adjustmentForm.formState.errors.quantity_change && (
                        <p className="text-xs text-destructive" role="alert">
                          {adjustmentForm.formState.errors.quantity_change.message}
                        </p>
                      )}
                    </div>

                    <div className="space-y-1">
                      <label htmlFor="adj-batch" className="text-xs font-medium">
                        ID Batch Fisik (opsional saat pengurangan)
                      </label>
                      <input
                        id="adj-batch"
                        type="number"
                        min="1"
                        placeholder="Kosongkan untuk alokasi otomatis"
                        className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                        {...adjustmentForm.register("batch_id")}
                      />
                    </div>

                    <div className="space-y-1">
                      <label htmlFor="adj-cost" className="text-xs font-medium">
                        Harga Modal / Satuan (wajib bila menambah stok)
                      </label>
                      <input
                        id="adj-cost"
                        type="number"
                        step="0.01"
                        min="0"
                        placeholder="Mis. 12000"
                        className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                        {...adjustmentForm.register("unit_cost")}
                      />
                      {adjustmentForm.formState.errors.unit_cost && (
                        <p className="text-xs text-destructive" role="alert">
                          {adjustmentForm.formState.errors.unit_cost.message}
                        </p>
                      )}
                    </div>

                    <div className="space-y-1">
                      <label htmlFor="adj-sell" className="text-xs font-medium">
                        Harga Jual Batch (Rp, opsional)
                      </label>
                      <input
                        id="adj-sell"
                        type="number"
                        step="1"
                        min="0"
                        placeholder="Default harga jual produk"
                        className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                        {...adjustmentForm.register("selling_price")}
                      />
                    </div>
                  </div>

                  <div className="space-y-1">
                    <label htmlFor="adj-reason" className="text-xs font-medium">
                      Alasan Penyesuaian *
                    </label>
                    <input
                      id="adj-reason"
                      type="text"
                      placeholder="Contoh: Hasil stok opname sore / karung sobek"
                      className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                      {...adjustmentForm.register("reason")}
                    />
                    {adjustmentForm.formState.errors.reason && (
                      <p className="text-xs text-destructive" role="alert">
                        {adjustmentForm.formState.errors.reason.message}
                      </p>
                    )}
                  </div>

                  <div className="flex justify-end gap-2">
                    <Button
                      type="button"
                      variant="outline"
                      onClick={() => setAdjustmentOpen(false)}
                    >
                      Batal
                    </Button>
                    <Button type="submit" disabled={isSubmittingAdjustment}>
                      {isSubmittingAdjustment ? "Menyimpan..." : "Simpan Penyesuaian"}
                    </Button>
                  </div>
                </form>
              )}

              <div className="flex flex-wrap items-center gap-2">
                <label htmlFor="stock-status-filter" className="text-xs font-medium text-muted-foreground">
                  Status stok:
                </label>
                <select
                  id="stock-status-filter"
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value as StockStatusFilter)}
                  className="h-9 rounded-md border border-input bg-background px-3 text-sm"
                >
                  <option value="all">Semua status</option>
                  <option value="aman">Aman</option>
                  <option value="rendah">Stok Rendah</option>
                  <option value="habis">Stok Habis</option>
                </select>
              </div>

              {isOwner && batchProductId !== null && (
                <div className="space-y-3 rounded-lg border bg-muted/20 p-4">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-semibold">
                      Daftar Batch — {batchProduct?.name ?? `Produk #${batchProductId}`}
                    </h3>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      onClick={() => setBatchProductId(null)}
                    >
                      <X className="size-4" aria-hidden="true" />
                      Tutup
                    </Button>
                  </div>

                  {isLoadingBatches ? (
                    <p className="text-sm text-muted-foreground">Memuat batch persediaan...</p>
                  ) : productBatches.length === 0 ? (
                    <p className="text-sm text-muted-foreground">Belum ada batch tercatat.</p>
                  ) : (
                    <ul className="divide-y rounded-md border bg-background">
                      {productBatches.map((b) => (
                        <li
                          key={b.id}
                          className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 text-xs sm:text-sm"
                        >
                          <div className="space-y-0.5">
                            <p className="font-medium">
                              Batch #{b.id} ({b.source_type})
                              {b.is_deficit && (
                                <span className="ml-2 rounded bg-destructive/15 px-1.5 py-0.5 text-[11px] text-destructive">
                                  Defisit
                                </span>
                              )}
                            </p>
                            <p className="text-xs text-muted-foreground">
                              Sisa: {b.remaining_qty} / {b.initial_qty} {batchProduct?.base_unit} · Modal:{" "}
                              {formatRupiah(b.unit_cost ?? 0)} · Jual:{" "}
                              {formatRupiah(b.selling_price ?? 0)}
                            </p>
                          </div>
                          <span className="text-xs text-muted-foreground">
                            {formatWibDateTime(b.received_at)}
                          </span>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              )}

              {isLoadingStock ? (
                <p className="text-sm text-muted-foreground">Memuat data stok...</p>
              ) : stockLevels.length === 0 ? (
                <p className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
                  Belum ada produk pada unit usaha ini.
                </p>
              ) : (
                <ul className="divide-y rounded-lg border">
                  {stockLevels.map((item) => (
                    <li
                      key={item.product_id}
                      className="flex flex-wrap items-center justify-between gap-3 p-4"
                    >
                      <div className="space-y-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-semibold">{item.name}</span>
                          <span
                            className={`rounded-full px-2 py-0.5 text-[11px] font-medium ${
                              item.stock_status === "aman"
                                ? "bg-emerald-100 text-emerald-800"
                                : item.stock_status === "rendah"
                                  ? "bg-amber-100 text-amber-900"
                                  : "bg-destructive/15 text-destructive"
                            }`}
                          >
                            {stockStatusLabel(item.stock_status)}
                          </span>
                        </div>
                        <p className="text-xs text-muted-foreground">
                          Stok saat ini:{" "}
                          <strong className="text-foreground">
                            {item.stock_qty ?? 0} {item.base_unit}
                          </strong>
                          {isOwner && (
                            <>
                              {" "}
                              · Batas minimum: {item.min_stock ?? 0} {item.base_unit}
                            </>
                          )}
                        </p>
                      </div>

                      {isOwner && (
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() =>
                            setBatchProductId(
                              batchProductId === item.product_id
                                ? null
                                : (item.product_id ?? null),
                            )
                          }
                        >
                          <Layers className="size-3.5" aria-hidden="true" />
                          Lihat Batch
                        </Button>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}

          {isOwner && activeTab === "movements" && (
            <div className="space-y-3">
              {isLoadingMovements ? (
                <p className="text-sm text-muted-foreground">Memuat riwayat pergerakan...</p>
              ) : movements.length === 0 ? (
                <p className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
                  Belum ada riwayat pergerakan stok pada unit ini.
                </p>
              ) : (
                <ul className="divide-y rounded-lg border">
                  {movements.map((m) => (
                    <li
                      key={m.id}
                      className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 text-sm"
                    >
                      <div className="space-y-0.5">
                        <p className="font-medium">
                          {productNameMap.get(m.product_id ?? 0) ?? `Produk #${m.product_id}`} ·{" "}
                          <span className="text-muted-foreground">
                            {movementTypeLabel(m.movement_type)}
                          </span>
                        </p>
                        <p className="text-xs text-muted-foreground">
                          Perubahan:{" "}
                          <strong
                            className={
                              (m.quantity_change ?? 0) > 0
                                ? "text-emerald-700"
                                : "text-destructive"
                            }
                          >
                            {(m.quantity_change ?? 0) > 0 ? `+${m.quantity_change}` : m.quantity_change}
                          </strong>
                          {m.batch_id != null && <> · Batch #{m.batch_id}</>}
                          {m.note && <> · {m.note}</>}
                        </p>
                      </div>
                      <span className="text-xs text-muted-foreground">
                        {formatWibDateTime(m.occurred_at)}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}

          {isOwner && activeTab === "shopping" && (
            <div className="space-y-4">
              <p className="text-xs text-muted-foreground">
                Daftar belanja kulakan disusun manual oleh Pemilik (tanpa prediksi otomatis dan tidak menambah stok sampai pembelian dicatat).
              </p>

              <form
                onSubmit={onSubmitShoppingItem}
                noValidate
                className="grid gap-3 rounded-lg border bg-muted/20 p-4 sm:grid-cols-4"
              >
                <div className="space-y-1">
                  <label htmlFor="shop-product" className="text-xs font-medium">
                    Produk *
                  </label>
                  <select
                    id="shop-product"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                    {...shoppingForm.register("product_id")}
                  >
                    <option value="">Pilih produk...</option>
                    {stockLevels.map((s) => (
                      <option key={s.product_id} value={String(s.product_id)}>
                        {s.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1">
                  <label htmlFor="shop-qty" className="text-xs font-medium">
                    Jumlah Rencana *
                  </label>
                  <input
                    id="shop-qty"
                    type="number"
                    step="0.001"
                    min="0.001"
                    placeholder="Mis. 2"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                    {...shoppingForm.register("planned_qty")}
                  />
                </div>

                <div className="space-y-1">
                  <label htmlFor="shop-unit" className="text-xs font-medium">
                    Satuan (opsional)
                  </label>
                  <input
                    id="shop-unit"
                    type="text"
                    placeholder="Mis. karung / dus"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                    {...shoppingForm.register("unit_label")}
                  />
                </div>

                <div className="space-y-1">
                  <label htmlFor="shop-note" className="text-xs font-medium">
                    Catatan (opsional)
                  </label>
                  <input
                    id="shop-note"
                    type="text"
                    placeholder="Agen / catatan"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                    {...shoppingForm.register("note")}
                  />
                </div>

                <div className="sm:col-span-4 flex justify-end">
                  <Button type="submit" disabled={isSubmittingShopping}>
                    <Plus className="size-4" aria-hidden="true" />
                    Tambah ke Daftar Kulakan
                  </Button>
                </div>
              </form>

              {isLoadingShopping ? (
                <p className="text-sm text-muted-foreground">Memuat daftar kulakan...</p>
              ) : shoppingItems.length === 0 ? (
                <p className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
                  Belum ada item di daftar belanja kulakan manual.
                </p>
              ) : (
                <ul className="divide-y rounded-lg border">
                  {shoppingItems.map((item) => (
                    <li
                      key={item.id}
                      className="flex flex-wrap items-center justify-between gap-2 p-4 text-sm"
                    >
                      <div className="space-y-0.5">
                        <p className="font-medium">
                          {item.product_name} — {item.planned_qty}{" "}
                          {item.unit_label ?? ""}
                        </p>
                        <p className="text-xs text-muted-foreground">
                          Status: {item.status}
                          {item.note && <> · {item.note}</>}
                        </p>
                      </div>
                      {item.status === "pending" && item.id != null && (
                        <div className="flex gap-1.5">
                          <Button
                            type="button"
                            size="sm"
                            variant="outline"
                            disabled={isSubmittingShopping}
                            onClick={() =>
                              void handleUpdateShoppingItem(item.id!, {
                                status: "purchased",
                              })
                            }
                          >
                            <CheckCircle2 className="size-3.5" aria-hidden="true" />
                            Sudah Dibeli
                          </Button>
                          <Button
                            type="button"
                            size="sm"
                            variant="outline"
                            disabled={isSubmittingShopping}
                            onClick={() =>
                              void handleUpdateShoppingItem(item.id!, {
                                status: "cancelled",
                              })
                            }
                          >
                            Batalkan
                          </Button>
                        </div>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}

          {isOwner && activeTab === "flags" && (
            <div className="space-y-3">
              {reviewFlags.length === 0 ? (
                <p className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
                  Tidak ada konflik stok yang perlu ditinjau pada unit ini.
                </p>
              ) : (
                <ul className="divide-y rounded-lg border">
                  {reviewFlags.map((flag) => (
                    <li key={flag.id} className="space-y-2 p-4 text-sm">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <p className="font-medium">
                          {productNameMap.get(flag.product_id ?? 0) ??
                            `Produk #${flag.product_id}`}{" "}
                          · Stok sesudah: {flag.stock_after}
                        </p>
                        <span className="text-xs text-muted-foreground">
                          {flag.status === "open" ? "Perlu Ditinjau" : "Selesai"} ·{" "}
                          {formatWibDateTime(flag.detected_at)}
                        </span>
                      </div>

                      {flag.status === "open" && flag.id != null ? (() => {
                        const flagId = flag.id;
                        return (
                        <div className="flex flex-col gap-2 sm:flex-row">
                          <input
                            type="text"
                            value={resolveNotes[flagId] ?? ""}
                            onChange={(e) =>
                              setResolveNotes({
                                ...resolveNotes,
                                [flagId]: e.target.value,
                              })
                            }
                            placeholder="Catatan hasil pengecekan fisik (wajib)..."
                            aria-label={`Catatan resolusi konflik #${flagId}`}
                            className="flex h-9 flex-1 rounded-md border border-input bg-background px-3 text-sm"
                          />
                          <Button
                            type="button"
                            size="sm"
                            disabled={
                              isResolvingFlag ||
                              !(resolveNotes[flagId] ?? "").trim()
                            }
                            onClick={() =>
                              void handleResolveFlag(
                                flagId,
                                resolveNotes[flagId] ?? "",
                              )
                            }
                          >
                            Tandai Selesai Ditinjau
                          </Button>
                        </div>
                        );
                      })() : (
                        flag.resolution_note && (
                          <p className="text-xs text-muted-foreground">
                            Resolusi: {flag.resolution_note}
                          </p>
                        )
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </section>
      )}
    </div>
  );
}
