import { zodResolver } from "@hookform/resolvers/zod";
import { Lock, Plus, ShoppingBag, Store, Trash2 } from "lucide-react";
import { useFieldArray, useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { formatRupiah } from "@/shared/lib/format";
import { usePurchasingWorkspace } from "../hooks/use-purchasing";
import {
  type PurchaseFormValues,
  purchaseFormSchema,
} from "../schemas/purchasing-form.schema";
import { todayIsoWib } from "../services/purchasing-service";

function createDefaultFormValues(): PurchaseFormValues {
  return {
    purchase_date: todayIsoWib(),
    paid_from_cash: false,
    note: "",
    items: [
      {
        product_id: "",
        unit_name: "",
        quantity_purchased: "",
        line_cost: "",
        selling_price: "",
      },
    ],
  };
}

export function PurchasingPage() {
  const {
    isOwner,
    units,
    selectedUnit,
    selectedUnitId,
    handleSelectUnit,
    products,
    purchases,
    isLoadingUnits,
    isLoadingPurchases,
    isSubmitting,
    actionError,
    actionSuccess,
    handleCreatePurchase,
  } = usePurchasingWorkspace();

  const form = useForm<PurchaseFormValues>({
    resolver: zodResolver(purchaseFormSchema),
    defaultValues: createDefaultFormValues(),
  });

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: "items",
  });

  if (!isOwner) {
    return (
      <div className="rounded-xl border bg-card p-6 text-center space-y-2">
        <Lock className="mx-auto size-6 text-muted-foreground" aria-hidden="true" />
        <h1 className="text-lg font-semibold">Akses Khusus Pemilik</h1>
        <p className="text-sm text-muted-foreground">
          Pencatatan dan riwayat pembelian/kulakan beserta harga modal hanya dapat diakses oleh Pemilik.
        </p>
      </div>
    );
  }

  const productById = new Map(products.map((p) => [String(p.id), p]));

  const onSubmit = form.handleSubmit(async (values) => {
    if (!selectedUnitId) return;
    const clientUuid =
      typeof crypto !== "undefined" && typeof crypto.randomUUID === "function"
        ? crypto.randomUUID()
        : undefined;

    const ok = await handleCreatePurchase({
      business_unit_id: selectedUnitId,
      client_uuid: clientUuid,
      purchase_date: values.purchase_date,
      paid_from_cash: values.paid_from_cash,
      note: values.note.trim() || null,
      items: values.items.map((row) => ({
        product_id: Number(row.product_id),
        unit_name: row.unit_name.trim() || null,
        quantity_purchased: Number(row.quantity_purchased),
        line_cost: Number(row.line_cost),
        selling_price: Number(row.selling_price),
      })),
    });

    if (ok) {
      form.reset(createDefaultFormValues());
    }
  });

  return (
    <div className="space-y-6">
      <header className="space-y-1">
        <h1 className="text-xl font-semibold">Pembelian / Kulakan</h1>
        <p className="text-sm text-muted-foreground">
          Catat kulakan per unit usaha dengan konversi satuan otomatis (mis. 1 karung = 50 kg), pembuatan batch persediaan, dan status pembayaran terpisah dari HPP.
        </p>
      </header>

      <section aria-labelledby="pur-units-heading" className="space-y-3">
        <h2
          id="pur-units-heading"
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
                    handleSelectUnit(unit.id);
                    form.reset(createDefaultFormValues());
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
        <>
          <section
            aria-labelledby="pur-form-heading"
            className="space-y-4 rounded-xl border bg-card p-5"
          >
            <div className="flex items-center gap-2">
              <ShoppingBag className="size-4 text-primary" aria-hidden="true" />
              <h2 id="pur-form-heading" className="text-base font-semibold">
                Catat Kulakan — {selectedUnit.name} ({selectedUnit.code})
              </h2>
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

            <form onSubmit={onSubmit} noValidate className="space-y-4">
              <div className="grid gap-3 sm:grid-cols-3">
                <div className="space-y-1">
                  <label htmlFor="pur-date" className="text-xs font-medium">
                    Tanggal Kulakan *
                  </label>
                  <input
                    id="pur-date"
                    type="date"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                    {...form.register("purchase_date")}
                  />
                  {form.formState.errors.purchase_date && (
                    <p className="text-xs text-destructive" role="alert">
                      {form.formState.errors.purchase_date.message}
                    </p>
                  )}
                </div>

                <div className="space-y-1 sm:col-span-2">
                  <label htmlFor="pur-note" className="text-xs font-medium">
                    Catatan / Agen (opsional)
                  </label>
                  <input
                    id="pur-note"
                    type="text"
                    placeholder="Contoh: Agen Pasar Baru, tempo 7 hari"
                    className="flex h-10 w-full rounded-md border border-input bg-background px-3 text-sm"
                    {...form.register("note")}
                  />
                </div>
              </div>

              <label className="inline-flex cursor-pointer items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  className="size-4 rounded border-input"
                  {...form.register("paid_from_cash")}
                />
                <span>
                  Dibayar langsung dari kas unit (bila tidak dicentang, stok tetap masuk tanpa mengurangi kas)
                </span>
              </label>

              <div className="space-y-3 border-t pt-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                    Rincian Barang Kulakan
                  </span>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      append({
                        product_id: "",
                        unit_name: "",
                        quantity_purchased: "",
                        line_cost: "",
                        selling_price: "",
                      })
                    }
                  >
                    <Plus className="size-3.5" aria-hidden="true" />
                    Tambah Baris
                  </Button>
                </div>

                {fields.map((field, idx) => {
                  const selectedProdId = form.watch(`items.${idx}.product_id`);
                  const prod = productById.get(selectedProdId);
                  return (
                    <div
                      key={field.id}
                      className="grid gap-2 rounded-lg border bg-muted/20 p-3 sm:grid-cols-6"
                    >
                      <div className="space-y-1 sm:col-span-2">
                        <label
                          htmlFor={`pur-item-prod-${idx}`}
                          className="text-xs font-medium"
                        >
                          Produk *
                        </label>
                        <select
                          id={`pur-item-prod-${idx}`}
                          className="flex h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
                          {...form.register(`items.${idx}.product_id`, {
                            onChange: (e) => {
                              const picked = productById.get(e.target.value);
                              if (picked) {
                                form.setValue(`items.${idx}.unit_name`, picked.base_unit ?? "");
                                if (picked.current_selling_price != null) {
                                  form.setValue(
                                    `items.${idx}.selling_price`,
                                    String(picked.current_selling_price),
                                  );
                                }
                              }
                            },
                          })}
                        >
                          <option value="">Pilih produk...</option>
                          {products.map((p) => (
                            <option key={p.id} value={String(p.id)}>
                              {p.name}
                            </option>
                          ))}
                        </select>
                        {form.formState.errors.items?.[idx]?.product_id && (
                          <p className="text-xs text-destructive" role="alert">
                            {form.formState.errors.items[idx]?.product_id?.message}
                          </p>
                        )}
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor={`pur-item-unit-${idx}`}
                          className="text-xs font-medium"
                        >
                          Satuan
                        </label>
                        <select
                          id={`pur-item-unit-${idx}`}
                          className="flex h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
                          {...form.register(`items.${idx}.unit_name`)}
                        >
                          <option value="">{prod?.base_unit ?? "Satuan dasar"}</option>
                          {prod?.base_unit && (
                            <option value={prod.base_unit}>{prod.base_unit} (dasar)</option>
                          )}
                          {(prod?.units ?? []).map((u) => (
                            <option key={u.unit_name} value={u.unit_name}>
                              {u.unit_name} ({u.factor_to_base} {prod?.base_unit})
                            </option>
                          ))}
                        </select>
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor={`pur-item-qty-${idx}`}
                          className="text-xs font-medium"
                        >
                          Qty *
                        </label>
                        <input
                          id={`pur-item-qty-${idx}`}
                          type="number"
                          step="0.001"
                          min="0.001"
                          placeholder="Mis. 2"
                          className="flex h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
                          {...form.register(`items.${idx}.quantity_purchased`)}
                        />
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor={`pur-item-cost-${idx}`}
                          className="text-xs font-medium"
                        >
                          Total Biaya (Rp) *
                        </label>
                        <input
                          id={`pur-item-cost-${idx}`}
                          type="number"
                          step="1"
                          min="0"
                          placeholder="Mis. 1200000"
                          className="flex h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
                          {...form.register(`items.${idx}.line_cost`)}
                        />
                      </div>

                      <div className="flex items-end gap-1">
                        <div className="flex-1 space-y-1">
                          <label
                            htmlFor={`pur-item-sell-${idx}`}
                            className="text-xs font-medium"
                          >
                            Harga Jual Batch *
                          </label>
                          <input
                            id={`pur-item-sell-${idx}`}
                            type="number"
                            step="1"
                            min="0"
                            placeholder="Rp"
                            className="flex h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
                            {...form.register(`items.${idx}.selling_price`)}
                          />
                        </div>
                        {fields.length > 1 && (
                          <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            onClick={() => remove(idx)}
                            aria-label={`Hapus baris ${idx + 1}`}
                          >
                            <Trash2 className="size-4" aria-hidden="true" />
                          </Button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="flex justify-end">
                <Button type="submit" disabled={isSubmitting}>
                  {isSubmitting ? "Menyimpan Kulakan..." : "Simpan Kulakan"}
                </Button>
              </div>
            </form>
          </section>

          <section
            aria-labelledby="pur-history-heading"
            className="space-y-3 rounded-xl border bg-card p-5"
          >
            <h2 id="pur-history-heading" className="text-base font-semibold">
              Riwayat Kulakan — {selectedUnit.name}
            </h2>

            {isLoadingPurchases ? (
              <p className="text-sm text-muted-foreground">Memuat riwayat kulakan...</p>
            ) : purchases.length === 0 ? (
              <p className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
                Belum ada catatan kulakan pada unit usaha ini.
              </p>
            ) : (
              <ul className="divide-y rounded-lg border">
                {purchases.map((p) => (
                  <li key={p.id} className="space-y-2 p-4 text-sm">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold">Kulakan #{p.id}</span>
                        <span className="text-xs text-muted-foreground">
                          {p.purchase_date}
                        </span>
                        <span
                          className={`rounded-full px-2 py-0.5 text-[11px] font-medium ${
                            p.payment_status === "paid"
                              ? "bg-emerald-100 text-emerald-800"
                              : "bg-amber-100 text-amber-900"
                          }`}
                        >
                          {p.payment_status === "paid" ? "Dibayar dari Kas" : "Belum Dibayar"}
                        </span>
                      </div>
                      <span className="font-semibold">
                        {formatRupiah(p.total_cost ?? 0)}
                      </span>
                    </div>

                    {p.note && (
                      <p className="text-xs text-muted-foreground">Catatan: {p.note}</p>
                    )}

                    <ul className="space-y-1 text-xs text-muted-foreground">
                      {(p.items ?? []).map((item, idx) => (
                        <li key={`${p.id}-${idx}`}>
                          {item.product_name}: {item.quantity_purchased} {item.unit_name} →{" "}
                          {item.quantity_base} satuan dasar · Modal/satuan:{" "}
                          {formatRupiah(item.unit_cost ?? 0)} · Jual batch:{" "}
                          {formatRupiah(item.selling_price ?? 0)}
                          {item.batch_id != null && <> · Batch #{item.batch_id}</>}
                        </li>
                      ))}
                    </ul>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </>
      )}
    </div>
  );
}
