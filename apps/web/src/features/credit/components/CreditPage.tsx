import { useState } from "react";
import { Button } from "@/components/ui/button";
import { formatWibDateTime } from "@/features/products/services/product-service";
import { formatRupiah } from "@/shared/lib/format";
import { useCreditWorkspace } from "../hooks/use-credit";

export function CreditPage() {
  const ws = useCreditWorkspace();
  const [activeTab, setActiveTab] = useState<"customers" | "receivables">(
    "customers",
  );

  // Add customer form
  const [newName, setNewName] = useState<string>("");
  const [newPhone, setNewPhone] = useState<string>("");
  const [newAddress, setNewAddress] = useState<string>("");
  const [newNote, setNewNote] = useState<string>("");

  // Payment form
  const [payCustomerId, setPayCustomerId] = useState<string>("");
  const [preferredRecId, setPreferredRecId] = useState<string>("");
  const [payAmount, setPayAmount] = useState<string>("");
  const [payNote, setPayNote] = useState<string>("");

  const handleAddCustomer = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newName.trim()) return;
    const ok = await ws.handleCreateCustomer({
      name: newName.trim(),
      phone: newPhone.trim() || null,
      address: newAddress.trim() || null,
      note: newNote.trim() || null,
    });
    if (ok) {
      setNewName("");
      setNewPhone("");
      setNewAddress("");
      setNewNote("");
    }
  };

  const handlePaySubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const custId = Number(payCustomerId);
    const amount = Math.round(Number(payAmount));
    if (!Number.isInteger(custId) || custId <= 0 || !Number.isFinite(amount) || amount <= 0) {
      return;
    }
    const prefId = preferredRecId.trim() ? Number(preferredRecId) : null;
    const result = await ws.handleRecordPayment({
      business_unit_id: ws.selectedUnitId || null,
      customer_id: custId,
      amount,
      preferred_receivable_id: prefId,
      note: payNote.trim() || null,
    });
    if (result) {
      setPayAmount("");
      setPreferredRecId("");
      setPayNote("");
    }
  };

  const openReceivablesForSelectedCustomer = ws.receivables.filter(
    (r) =>
      (!payCustomerId || r.customer_id === Number(payCustomerId)) &&
      (r.status === "open" || r.status === "partial"),
  );

  return (
    <div className="mx-auto max-w-6xl space-y-6 p-4 md:p-6">
      <header className="flex flex-col gap-3 border-b pb-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            Pelanggan &amp; Piutang Bon
          </h1>
          <p className="text-sm text-muted-foreground">
            Direktori pelanggan global lintas unit; piutang dan pembayaran bon selalu terikat unit usaha asal.
          </p>
        </div>
        <div className="flex gap-2">
          <Button
            type="button"
            variant={activeTab === "customers" ? "default" : "outline"}
            onClick={() => setActiveTab("customers")}
          >
            Pelanggan
          </Button>
          <Button
            type="button"
            variant={activeTab === "receivables" ? "default" : "outline"}
            onClick={() => setActiveTab("receivables")}
          >
            Piutang &amp; Pembayaran Bon
          </Button>
        </div>
      </header>

      {ws.actionError && (
        <div
          role="alert"
          className="rounded-md border border-destructive/40 bg-destructive/10 px-4 py-3 text-sm text-destructive"
        >
          {ws.actionError}
        </div>
      )}
      {ws.actionSuccess && (
        <div
          role="status"
          className="rounded-md border border-emerald-500/40 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-800"
        >
          {ws.actionSuccess}
        </div>
      )}

      {activeTab === "customers" ? (
        <div className="grid gap-6 lg:grid-cols-12">
          {/* Tambah pelanggan global */}
          <section className="space-y-3 rounded-lg border p-4 lg:col-span-5">
            <h2 className="text-base font-semibold">Tambah Pelanggan Bon</h2>
            <form onSubmit={handleAddCustomer} className="space-y-3">
              <div>
                <label htmlFor="cust-name" className="block text-xs font-medium">
                  Nama Pelanggan *
                </label>
                <input
                  id="cust-name"
                  type="text"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={newName}
                  onChange={(e) => setNewName(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="cust-phone" className="block text-xs font-medium">
                  No. Telepon (Opsional)
                </label>
                <input
                  id="cust-phone"
                  type="text"
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={newPhone}
                  onChange={(e) => setNewPhone(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="cust-address" className="block text-xs font-medium">
                  Alamat (Opsional)
                </label>
                <input
                  id="cust-address"
                  type="text"
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={newAddress}
                  onChange={(e) => setNewAddress(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="cust-note" className="block text-xs font-medium">
                  Keterangan (Opsional)
                </label>
                <input
                  id="cust-note"
                  type="text"
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={newNote}
                  onChange={(e) => setNewNote(e.target.value)}
                />
              </div>
              <Button
                type="submit"
                className="w-full"
                disabled={ws.isCreatingCustomer || !newName.trim()}
              >
                {ws.isCreatingCustomer ? "Menyimpan..." : "Simpan Pelanggan"}
              </Button>
            </form>
          </section>

          {/* Daftar pelanggan global + total sisa bon per unit */}
          <section className="space-y-3 rounded-lg border p-4 lg:col-span-7">
            <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
              <h2 className="text-base font-semibold">Direktori Pelanggan</h2>
              <input
                type="search"
                aria-label="Cari pelanggan"
                placeholder="Cari nama atau telepon..."
                className="rounded-md border bg-background px-3 py-1.5 text-sm sm:w-64"
                value={ws.customerSearch}
                onChange={(e) => ws.setCustomerSearch(e.target.value)}
              />
            </div>

            {ws.isLoadingCustomers ? (
              <p className="text-sm text-muted-foreground">Memuat pelanggan...</p>
            ) : ws.customers.length === 0 ? (
              <p className="text-sm text-muted-foreground">
                Belum ada data pelanggan bon.
              </p>
            ) : (
              <ul className="divide-y">
                {ws.customers.map((c) => (
                  <li key={c.id} className="py-3 space-y-1">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-sm font-semibold">
                          #{c.id} — {c.name}{" "}
                          {!c.is_active && (
                            <span className="text-xs font-normal text-destructive">
                              (Nonaktif)
                            </span>
                          )}
                        </p>
                        <p className="text-xs text-muted-foreground">
                          {[c.phone, c.address, c.note].filter(Boolean).join(" • ") ||
                            "Tanpa keterangan tambahan"}
                        </p>
                      </div>
                      {ws.isOwner && (
                        <Button
                          type="button"
                          size="sm"
                          variant="outline"
                          disabled={ws.isUpdatingCustomer}
                          onClick={() =>
                            ws.handleUpdateCustomer(c.id, {
                              is_active: !c.is_active,
                            })
                          }
                        >
                          {c.is_active ? "Nonaktifkan" : "Aktifkan"}
                        </Button>
                      )}
                    </div>
                    <div className="flex flex-wrap gap-2 pt-1 text-xs">
                      {c.total_receivable_by_unit.length === 0 ? (
                        <span className="text-muted-foreground">
                          Tidak ada bon terbuka
                        </span>
                      ) : (
                        c.total_receivable_by_unit.map((bal) => (
                          <span
                            key={bal.business_unit_id}
                            className="rounded bg-amber-100 px-2 py-0.5 font-medium text-amber-900"
                          >
                            {ws.unitNameById.get(bal.business_unit_id) ??
                              bal.business_unit_id}
                            : {formatRupiah(bal.remaining)}
                          </span>
                        ))
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      ) : (
        <div className="space-y-6">
          {/* Filter unit / pelanggan / status */}
          <section className="grid gap-3 rounded-lg border p-4 sm:grid-cols-3">
            <select
              aria-label="Filter unit usaha piutang"
              className="rounded-md border bg-background px-3 py-2 text-sm"
              value={ws.selectedUnitId}
              onChange={(e) => ws.setSelectedUnitId(e.target.value)}
            >
              <option value="">Semua Unit Usaha</option>
              {ws.units.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.name}
                </option>
              ))}
            </select>
            <select
              aria-label="Filter pelanggan piutang"
              className="rounded-md border bg-background px-3 py-2 text-sm"
              value={ws.selectedCustomerFilterId}
              onChange={(e) => ws.setSelectedCustomerFilterId(e.target.value)}
            >
              <option value="">Semua Pelanggan</option>
              {ws.customers.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            <select
              aria-label="Filter status piutang"
              className="rounded-md border bg-background px-3 py-2 text-sm"
              value={ws.statusFilter}
              onChange={(e) =>
                ws.setStatusFilter(
                  e.target.value as "" | "open" | "partial" | "paid" | "cancelled",
                )
              }
            >
              <option value="">Semua Status</option>
              <option value="open">Terbuka (open)</option>
              <option value="partial">Sebagian (partial)</option>
              <option value="paid">Lunas (paid)</option>
              <option value="cancelled">Dibatalkan (cancelled)</option>
            </select>
          </section>

          <div className="grid gap-6 lg:grid-cols-12">
            {/* Form Pembayaran Bon terpisah dari penjualan (Decision Log #1) */}
            <section className="space-y-3 rounded-lg border p-4 lg:col-span-5">
              <h2 className="text-base font-semibold">
                Catat Pembayaran Bon (Bukan Penjualan)
              </h2>
              <p className="text-xs text-muted-foreground">
                Bon pilihan dibayar terlebih dahulu; kelebihan dialokasikan otomatis ke bon terbuka pelanggan yang paling lama.
              </p>

              <form onSubmit={handlePaySubmit} className="space-y-3">
                <div>
                  <label
                    htmlFor="pay-customer"
                    className="block text-xs font-medium"
                  >
                    Pelanggan *
                  </label>
                  <select
                    id="pay-customer"
                    required
                    className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                    value={payCustomerId}
                    onChange={(e) => {
                      setPayCustomerId(e.target.value);
                      setPreferredRecId("");
                      ws.resetPendingPaymentUuid();
                    }}
                  >
                    <option value="">-- Pilih Pelanggan --</option>
                    {ws.customers.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label
                    htmlFor="pay-preferred-rec"
                    className="block text-xs font-medium"
                  >
                    Prioritas Bon yang Dibayar (Opsional)
                  </label>
                  <select
                    id="pay-preferred-rec"
                    className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                    value={preferredRecId}
                    onChange={(e) => {
                      setPreferredRecId(e.target.value);
                      ws.resetPendingPaymentUuid();
                    }}
                  >
                    <option value="">Otomatis dari bon tertua</option>
                    {openReceivablesForSelectedCustomer.map((r) => (
                      <option key={r.id} value={r.id}>
                        Bon #{r.id} ({r.sale_number}) — Sisa{" "}
                        {formatRupiah(r.remaining_amount)}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label
                    htmlFor="pay-amount"
                    className="block text-xs font-medium"
                  >
                    Nominal Pembayaran (Rp) *
                  </label>
                  <input
                    id="pay-amount"
                    type="number"
                    min={1}
                    required
                    className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                    value={payAmount}
                    onChange={(e) => {
                      setPayAmount(e.target.value);
                      ws.resetPendingPaymentUuid();
                    }}
                  />
                </div>

                <div>
                  <label htmlFor="pay-note" className="block text-xs font-medium">
                    Catatan (Opsional)
                  </label>
                  <input
                    id="pay-note"
                    type="text"
                    className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                    value={payNote}
                    onChange={(e) => setPayNote(e.target.value)}
                  />
                </div>

                <Button
                  type="submit"
                  className="w-full"
                  disabled={
                    ws.isRecordingPayment || !payCustomerId || !payAmount
                  }
                >
                  {ws.isRecordingPayment
                    ? "Memproses..."
                    : ws.paymentFailed
                      ? "Coba Kirim Ulang Pembayaran"
                      : "Simpan Pembayaran Bon"}
                </Button>
              </form>

              {ws.lastPayment && (
                <div className="rounded-md border border-emerald-500/40 bg-emerald-50/40 p-3 text-xs space-y-1">
                  <p className="font-semibold text-emerald-900">
                    Pembayaran #{ws.lastPayment.id} —{" "}
                    {formatRupiah(ws.lastPayment.amount)}
                  </p>
                  <p>
                    Sisa total bon pelanggan:{" "}
                    <strong>
                      {formatRupiah(ws.lastPayment.remaining_customer_total)}
                    </strong>
                  </p>
                  <ul className="list-disc pl-4">
                    {ws.lastPayment.allocations.map((a) => (
                      <li key={`${a.receivable_id}-${a.business_unit_id}`}>
                        Bon #{a.receivable_id} (
                        {ws.unitNameById.get(a.business_unit_id) ??
                          a.business_unit_id}
                        ): {formatRupiah(a.amount)}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </section>

            {/* Daftar Piutang & Ringkasan + Riwayat Pembayaran */}
            <section className="space-y-4 rounded-lg border p-4 lg:col-span-7">
              <div>
                <h2 className="text-base font-semibold">Daftar Piutang Bon</h2>
                {ws.isLoadingReceivables ? (
                  <p className="text-sm text-muted-foreground">Memuat piutang...</p>
                ) : ws.receivables.length === 0 ? (
                  <p className="text-sm text-muted-foreground">
                    Tidak ada data piutang bon.
                  </p>
                ) : (
                  <ul className="mt-2 divide-y text-sm">
                    {ws.receivables.map((r) => (
                      <li key={r.id} className="py-2 space-y-1">
                        <div className="flex justify-between font-medium">
                          <span>
                            Bon #{r.id} • {r.customer_name} ({r.sale_number})
                          </span>
                          <span>Sisa: {formatRupiah(r.remaining_amount)}</span>
                        </div>
                        <div className="flex justify-between text-xs text-muted-foreground">
                          <span>
                            Unit:{" "}
                            {ws.unitNameById.get(r.business_unit_id) ??
                              r.business_unit_id}{" "}
                            • Awal: {formatRupiah(r.original_amount)} • Dibayar:{" "}
                            {formatRupiah(r.paid_amount)}
                          </span>
                          <span className="uppercase font-semibold">
                            {r.status}
                          </span>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="border-t pt-3">
                <h3 className="text-sm font-semibold">Riwayat Pembayaran Bon</h3>
                {ws.payments.length === 0 ? (
                  <p className="text-xs text-muted-foreground">
                    Belum ada riwayat pembayaran bon.
                  </p>
                ) : (
                  <ul className="mt-2 divide-y text-xs">
                    {ws.payments.map((p) => (
                      <li key={p.id} className="py-2 flex justify-between">
                        <span>
                          #{p.id} • {p.customer_name} •{" "}
                          {formatWibDateTime(p.paid_at)} (
                          {ws.unitNameById.get(p.business_unit_id) ??
                            p.business_unit_id}
                          )
                        </span>
                        <span className="font-semibold">
                          {formatRupiah(p.amount)}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </section>
          </div>
        </div>
      )}
    </div>
  );
}
