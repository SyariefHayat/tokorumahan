import { Layers, Pencil, Plus, Power, Store } from "lucide-react";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { useMasterWorkspace } from "../hooks/use-master";

export function MasterPage() {
  const {
    isOwner,
    units,
    selectedUnit,
    selectedUnitId,
    setSelectedUnitId,
    activeOnly,
    setActiveOnly,
    categories,
    isLoadingUnits,
    isLoadingCategories,
    createForm,
    handleCreateCategory,
    handleToggleCategoryActive,
    handleRenameCategory,
    isCreating,
    isUpdating,
    actionError,
    actionSuccess,
  } = useMasterWorkspace();

  const [editingCategoryId, setEditingCategoryId] = useState<number | null>(null);
  const [editingName, setEditingName] = useState("");

  const {
    register,
    formState: { errors },
  } = createForm;

  const startEdit = (id: number, currentName: string) => {
    setEditingCategoryId(id);
    setEditingName(currentName);
  };

  const cancelEdit = () => {
    setEditingCategoryId(null);
    setEditingName("");
  };

  return (
    <div className="space-y-6">
      <header className="space-y-1">
        <h1 className="text-xl font-semibold">Unit Usaha &amp; Kategori</h1>
        <p className="text-sm text-muted-foreground">
          Tiga unit usaha tetap (Sembako, Air Galon, LPG 3 kg) beserta kategori produk yang terikat per unit.
        </p>
      </header>

      <section aria-labelledby="units-heading" className="space-y-3">
        <h2 id="units-heading" className="text-sm font-semibold uppercase tracking-wide text-muted-foreground">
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
                  onClick={() => setSelectedUnitId(unit.id)}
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
        <section aria-labelledby="categories-heading" className="space-y-4 rounded-xl border bg-card p-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Layers className="size-4 text-primary" aria-hidden="true" />
              <h2 id="categories-heading" className="text-base font-semibold">
                Kategori — {selectedUnit.name} ({selectedUnit.code})
              </h2>
            </div>

            <label className="inline-flex cursor-pointer items-center gap-2 text-sm text-muted-foreground">
              <input
                type="checkbox"
                checked={activeOnly}
                onChange={(e) => setActiveOnly(e.target.checked)}
                className="size-4 rounded border-input"
              />
              Hanya kategori aktif
            </label>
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

          {isOwner && (
            <form onSubmit={handleCreateCategory} noValidate className="flex flex-col gap-2 sm:flex-row">
              <div className="flex-1 space-y-1">
                <label htmlFor="category-name" className="sr-only">
                  Nama kategori baru
                </label>
                <input
                  id="category-name"
                  type="text"
                  placeholder={`Tambah kategori di ${selectedUnit.name}...`}
                  aria-invalid={errors.name ? "true" : "false"}
                  className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
                  {...register("name")}
                />
                {errors.name && (
                  <p className="text-xs text-destructive" role="alert">
                    {errors.name.message}
                  </p>
                )}
              </div>
              <Button type="submit" size="lg" disabled={isCreating}>
                <Plus className="size-4" aria-hidden="true" />
                {isCreating ? "Menyimpan..." : "Tambah Kategori"}
              </Button>
            </form>
          )}

          {isLoadingCategories ? (
            <p className="text-sm text-muted-foreground">Memuat kategori...</p>
          ) : categories.length === 0 ? (
            <p className="rounded-lg border border-dashed p-4 text-center text-sm text-muted-foreground">
              Belum ada kategori untuk unit {selectedUnit.name}.
            </p>
          ) : (
            <ul className="divide-y rounded-lg border">
              {categories.map((category) => {
                const isEditing = editingCategoryId === category.id;
                return (
                  <li
                    key={category.id}
                    className="flex flex-wrap items-center justify-between gap-3 px-4 py-3"
                  >
                    {isEditing ? (
                      <form
                        onSubmit={async (e) => {
                          e.preventDefault();
                          const ok = await handleRenameCategory(category, editingName);
                          if (ok) {
                            cancelEdit();
                          }
                        }}
                        className="flex flex-1 flex-wrap items-center gap-2"
                      >
                        <input
                          type="text"
                          aria-label="Ubah nama kategori"
                          value={editingName}
                          onChange={(e) => setEditingName(e.target.value)}
                          className="h-9 flex-1 rounded-md border border-input bg-background px-3 text-sm"
                        />
                        <Button type="submit" size="sm" disabled={isUpdating}>
                          Simpan
                        </Button>
                        <Button type="button" variant="outline" size="sm" onClick={cancelEdit}>
                          Batal
                        </Button>
                      </form>
                    ) : (
                      <>
                        <div className="flex items-center gap-2.5">
                          <span className="font-medium">{category.name}</span>
                          <span
                            className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                              category.is_active
                                ? "bg-emerald-100 text-emerald-800"
                                : "bg-muted text-muted-foreground"
                            }`}
                          >
                            {category.is_active ? "Aktif" : "Nonaktif"}
                          </span>
                        </div>

                        {isOwner && (
                          <div className="flex items-center gap-2">
                            <Button
                              type="button"
                              variant="outline"
                              size="sm"
                              disabled={isUpdating}
                              onClick={() => startEdit(category.id, category.name)}
                            >
                              <Pencil className="size-3.5" aria-hidden="true" />
                              Ubah
                            </Button>
                            <Button
                              type="button"
                              variant="outline"
                              size="sm"
                              disabled={isUpdating}
                              onClick={() => void handleToggleCategoryActive(category)}
                            >
                              <Power className="size-3.5" aria-hidden="true" />
                              {category.is_active ? "Nonaktifkan" : "Aktifkan"}
                            </Button>
                          </div>
                        )}
                      </>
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
