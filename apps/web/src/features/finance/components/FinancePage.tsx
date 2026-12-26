import { useState } from "react";
import { Button } from "@/components/ui/button";
import { formatWibDateTime } from "@/features/products/services/product-service";
import { formatRupiah } from "@/shared/lib/format";
import { useFinanceWorkspace } from "../hooks/use-finance";
import { formatTxnTypeLabel, todayIsoWib } from "../services/finance-service";

export function FinancePage() {
  const ws = useFinanceWorkspace();
  const [activeTab, setActiveTab] = useState<
    "expenses" | "withdrawals" | "transfers" | "ledger"
  >("expenses");

  // Expense form
  const [expUnitId, setExpUnitId] = useState<string>("");
  const [expAmount, setExpAmount] = useState<string>("");
  const [expDate, setExpDate] = useState<string>(() => todayIsoWib());
  const [expDesc, setExpDesc] = useState<string>("");

  // Withdrawal form (Owner only)
  const [wdUnitId, setWdUnitId] = useState<string>("");
  const [wdAmount, setWdAmount] = useState<string>("");
  const [wdDate, setWdDate] = useState<string>(() => todayIsoWib());
  const [wdNote, setWdNote] = useState<string>("");

  // Transfer form (Owner only)
  const [trfFromUnitId, setTrfFromUnitId] = useState<string>("");
  const [trfToUnitId, setTrfToUnitId] = useState<string>("");
  const [trfAmount, setTrfAmount] = useState<string>("");
  const [trfDate, setTrfDate] = useState<string>(() => todayIsoWib());
  const [trfNote, setTrfNote] = useState<string>("");

  const handleSubmitExpense = async (e: React.FormEvent) => {
    e.preventDefault();
    const amount = Math.round(Number(expAmount));
    if (!expUnitId || !expDesc.trim() || !Number.isFinite(amount) || amount <= 0) {
      return;
    }
    const ok = await ws.handleRecordExpense({
      business_unit_id: expUnitId,
      amount,
      expense_date: expDate,
      description: expDesc.trim(),
    });
    if (ok) {
      setExpAmount("");
      setExpDesc("");
    }
  };

  const handleSubmitWithdrawal = async (e: React.FormEvent) => {
    e.preventDefault();
    const amount = Math.round(Number(wdAmount));
    if (!wdUnitId || !Number.isFinite(amount) || amount <= 0) return;
    const ok = await ws.handleRecordWithdrawal({
      business_unit_id: wdUnitId,
      amount,
      withdrawal_date: wdDate,
      note: wdNote.trim() || null,
    });
    if (ok) {
      setWdAmount("");
      setWdNote("");
    }
  };

  const handleSubmitTransfer = async (e: React.FormEvent) => {
    e.preventDefault();
    const amount = Math.round(Number(trfAmount));
    if (
      !trfFromUnitId ||
      !trfToUnitId ||
      trfFromUnitId === trfToUnitId ||
      !Number.isFinite(amount) ||
      amount <= 0
    ) {
      return;
    }
    const ok = await ws.handleRecordTransfer({
      from_business_unit_id: trfFromUnitId,
      to_business_unit_id: trfToUnitId,
      amount,
      transfer_date: trfDate,
      note: trfNote.trim() || null,
    });
    if (ok) {
      setTrfAmount("");
      setTrfNote("");
    }
  };

  return (
    <div className="mx-auto max-w-6xl space-y-6 p-4 md:p-6">
      <header className="flex flex-col gap-3 border-b pb-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            {ws.isOwner ? "Kas & Ledger Keuangan" : "Pengeluaran Operasional"}
          </h1>
          <p className="text-sm text-muted-foreground">
            {ws.isOwner
              ? "Saldo kas dipisahkan per unit usaha. Pembelian kulakan, pengeluaran operasional, penarikan rumah tangga, dan transfer tidak pernah dicampur."
              : "Kasir dapat mencatat pengeluaran operasional dan meninjau pengeluaran yang dicatat sendiri."}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button
            type="button"
            size="sm"
            variant={activeTab === "expenses" ? "default" : "outline"}
            onClick={() => setActiveTab("expenses")}
          >
            Pengeluaran
          </Button>
          {ws.isOwner && (
            <>
              <Button
                type="button"
                size="sm"
                variant={activeTab === "withdrawals" ? "default" : "outline"}
                onClick={() => setActiveTab("withdrawals")}
              >
                Penarikan Rumah Tangga
              </Button>
              <Button
                type="button"
                size="sm"
                variant={activeTab === "transfers" ? "default" : "outline"}
                onClick={() => setActiveTab("transfers")}
              >
                Transfer Antarunit
              </Button>
              <Button
                type="button"
                size="sm"
                variant={activeTab === "ledger" ? "default" : "outline"}
                onClick={() => setActiveTab("ledger")}
              >
                Buku Kas
              </Button>
            </>
          )}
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

      {/* Saldo kas per unit usaha: KHUSUS PEMILIK (CON-10, REQ-F-FIN-001, 012) */}
      {ws.isOwner && (
        <section aria-label="Saldo kas per unit usaha" className="grid gap-4 md:grid-cols-3">
          {ws.balances.map((b) => (
            <div key={b.business_unit_id} className="rounded-lg border p-4 space-y-2">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold">
                  {b.business_unit_name} ({b.business_unit_code})
                </h2>
              </div>
              <p className="text-xl font-bold">{formatRupiah(b.balance)}</p>
              <div className="space-y-0.5 text-xs text-muted-foreground border-t pt-2">
                <div className="flex justify-between">
                  <span>Penjualan Tunai</span>
                  <span>{formatRupiah(b.cash_sales)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Pembayaran Bon</span>
                  <span>{formatRupiah(b.receivable_payments)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Pembayaran Kulakan</span>
                  <span>{formatRupiah(b.stock_purchases)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Pengeluaran Operasional</span>
                  <span>{formatRupiah(b.expenses)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Penarikan Rumah Tangga</span>
                  <span>{formatRupiah(b.owner_withdrawals)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Transfer Masuk / Keluar</span>
                  <span>
                    {formatRupiah(b.transfers_in)} / {formatRupiah(b.transfers_out)}
                  </span>
                </div>
                {b.cash_difference !== 0 && (
                  <div className="flex justify-between">
                    <span>Selisih Kas</span>
                    <span>{formatRupiah(b.cash_difference)}</span>
                  </div>
                )}
              </div>
            </div>
          ))}
        </section>
      )}

      {activeTab === "expenses" && (
        <div className="grid gap-6 lg:grid-cols-12">
          <section className="space-y-3 rounded-lg border p-4 lg:col-span-5">
            <h2 className="text-base font-semibold">Catat Pengeluaran Operasional</h2>
            <form onSubmit={handleSubmitExpense} className="space-y-3">
              <div>
                <label htmlFor="exp-unit" className="block text-xs font-medium">
                  Unit Usaha *
                </label>
                <select
                  id="exp-unit"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={expUnitId}
                  onChange={(e) => {
                    setExpUnitId(e.target.value);
                    ws.resetExpenseUuid();
                  }}
                >
                  <option value="">-- Pilih Unit Usaha --</option>
                  {ws.units.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label htmlFor="exp-date" className="block text-xs font-medium">
                  Tanggal *
                </label>
                <input
                  id="exp-date"
                  type="date"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={expDate}
                  onChange={(e) => {
                    setExpDate(e.target.value);
                    ws.resetExpenseUuid();
                  }}
                />
              </div>
              <div>
                <label htmlFor="exp-amount" className="block text-xs font-medium">
                  Nominal (Rp) *
                </label>
                <input
                  id="exp-amount"
                  type="number"
                  min={1}
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={expAmount}
                  onChange={(e) => {
                    setExpAmount(e.target.value);
                    ws.resetExpenseUuid();
                  }}
                />
              </div>
              <div>
                <label htmlFor="exp-desc" className="block text-xs font-medium">
                  Keterangan / Alasan *
                </label>
                <input
                  id="exp-desc"
                  type="text"
                  required
                  placeholder="Contoh: Beli plastik kresek, bayar listrik"
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={expDesc}
                  onChange={(e) => {
                    setExpDesc(e.target.value);
                    ws.resetExpenseUuid();
                  }}
                />
              </div>
              <Button
                type="submit"
                className="w-full"
                disabled={ws.isSubmittingExpense || !expUnitId || !expAmount || !expDesc.trim()}
              >
                {ws.isSubmittingExpense
                  ? "Menyimpan..."
                  : ws.expenseFailed
                    ? "Coba Kirim Ulang Pengeluaran"
                    : "Simpan Pengeluaran"}
              </Button>
            </form>
          </section>

          <section className="space-y-3 rounded-lg border p-4 lg:col-span-7">
            <h2 className="text-base font-semibold">Daftar Pengeluaran Operasional</h2>
            {ws.expenses.length === 0 ? (
              <p className="text-sm text-muted-foreground">Belum ada pengeluaran tercatat.</p>
            ) : (
              <ul className="divide-y text-sm">
                {ws.expenses.map((ex) => (
                  <li key={ex.id} className="py-2 flex justify-between gap-2">
                    <div>
                      <p className="font-medium">{ex.description}</p>
                      <p className="text-xs text-muted-foreground">
                        {ex.expense_date} •{" "}
                        {ws.unitNameById.get(ex.business_unit_id) ?? ex.business_unit_id}
                      </p>
                    </div>
                    <span className="font-semibold text-destructive">
                      -{formatRupiah(ex.amount)}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}

      {ws.isOwner && activeTab === "withdrawals" && (
        <div className="grid gap-6 lg:grid-cols-12">
          <section className="space-y-3 rounded-lg border p-4 lg:col-span-5">
            <h2 className="text-base font-semibold">Catat Penarikan Rumah Tangga</h2>
            <form onSubmit={handleSubmitWithdrawal} className="space-y-3">
              <div>
                <label htmlFor="wd-unit" className="block text-xs font-medium">
                  Unit Usaha Asal *
                </label>
                <select
                  id="wd-unit"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={wdUnitId}
                  onChange={(e) => setWdUnitId(e.target.value)}
                >
                  <option value="">-- Pilih Unit Usaha --</option>
                  {ws.units.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label htmlFor="wd-date" className="block text-xs font-medium">
                  Tanggal *
                </label>
                <input
                  id="wd-date"
                  type="date"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={wdDate}
                  onChange={(e) => setWdDate(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="wd-amount" className="block text-xs font-medium">
                  Nominal (Rp) *
                </label>
                <input
                  id="wd-amount"
                  type="number"
                  min={1}
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={wdAmount}
                  onChange={(e) => setWdAmount(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="wd-note" className="block text-xs font-medium">
                  Catatan (Opsional)
                </label>
                <input
                  id="wd-note"
                  type="text"
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={wdNote}
                  onChange={(e) => setWdNote(e.target.value)}
                />
              </div>
              <Button
                type="submit"
                className="w-full"
                disabled={ws.isSubmittingWithdrawal || !wdUnitId || !wdAmount}
              >
                {ws.isSubmittingWithdrawal ? "Menyimpan..." : "Simpan Penarikan"}
              </Button>
            </form>
          </section>

          <section className="space-y-3 rounded-lg border p-4 lg:col-span-7">
            <h2 className="text-base font-semibold">Riwayat Penarikan Rumah Tangga</h2>
            {ws.withdrawals.length === 0 ? (
              <p className="text-sm text-muted-foreground">Belum ada penarikan tercatat.</p>
            ) : (
              <ul className="divide-y text-sm">
                {ws.withdrawals.map((w) => (
                  <li key={w.id} className="py-2 flex justify-between gap-2">
                    <div>
                      <p className="font-medium">{w.note || "Penarikan rumah tangga"}</p>
                      <p className="text-xs text-muted-foreground">
                        {w.withdrawal_date} •{" "}
                        {ws.unitNameById.get(w.business_unit_id) ?? w.business_unit_id}
                      </p>
                    </div>
                    <span className="font-semibold text-destructive">
                      -{formatRupiah(w.amount)}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}

      {ws.isOwner && activeTab === "transfers" && (
        <div className="grid gap-6 lg:grid-cols-12">
          <section className="space-y-3 rounded-lg border p-4 lg:col-span-5">
            <h2 className="text-base font-semibold">Transfer Kas Antarunit</h2>
            <p className="text-xs text-muted-foreground">
              Transfer internal hanya memindahkan saldo antarunit, bukan pendapatan maupun beban usaha.
            </p>
            <form onSubmit={handleSubmitTransfer} className="space-y-3">
              <div>
                <label htmlFor="trf-from" className="block text-xs font-medium">
                  Dari Unit *
                </label>
                <select
                  id="trf-from"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={trfFromUnitId}
                  onChange={(e) => setTrfFromUnitId(e.target.value)}
                >
                  <option value="">-- Pilih Unit Asal --</option>
                  {ws.units.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label htmlFor="trf-to" className="block text-xs font-medium">
                  Ke Unit *
                </label>
                <select
                  id="trf-to"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={trfToUnitId}
                  onChange={(e) => setTrfToUnitId(e.target.value)}
                >
                  <option value="">-- Pilih Unit Tujuan --</option>
                  {ws.units.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.name}
                    </option>
                  ))}
                </select>
              </div>
              {trfFromUnitId && trfToUnitId && trfFromUnitId === trfToUnitId && (
                <p className="text-xs text-destructive">
                  Unit tujuan harus berbeda dari unit asal.
                </p>
              )}
              <div>
                <label htmlFor="trf-date" className="block text-xs font-medium">
                  Tanggal *
                </label>
                <input
                  id="trf-date"
                  type="date"
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={trfDate}
                  onChange={(e) => setTrfDate(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="trf-amount" className="block text-xs font-medium">
                  Nominal (Rp) *
                </label>
                <input
                  id="trf-amount"
                  type="number"
                  min={1}
                  required
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={trfAmount}
                  onChange={(e) => setTrfAmount(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="trf-note" className="block text-xs font-medium">
                  Keterangan (Opsional)
                </label>
                <input
                  id="trf-note"
                  type="text"
                  className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  value={trfNote}
                  onChange={(e) => setTrfNote(e.target.value)}
                />
              </div>
              <Button
                type="submit"
                className="w-full"
                disabled={
                  ws.isSubmittingTransfer ||
                  !trfFromUnitId ||
                  !trfToUnitId ||
                  trfFromUnitId === trfToUnitId ||
                  !trfAmount
                }
              >
                {ws.isSubmittingTransfer ? "Memproses..." : "Simpan Transfer Kas"}
              </Button>
            </form>
          </section>

          <section className="space-y-3 rounded-lg border p-4 lg:col-span-7">
            <h2 className="text-base font-semibold">Riwayat Transfer Kas</h2>
            {ws.transfers.length === 0 ? (
              <p className="text-sm text-muted-foreground">Belum ada transfer tercatat.</p>
            ) : (
              <ul className="divide-y text-sm">
                {ws.transfers.map((t) => (
                  <li key={t.id} className="py-2 flex justify-between gap-2">
                    <div>
                      <p className="font-medium">
                        {ws.unitNameById.get(t.from_business_unit_id) ?? t.from_business_unit_id}{" "}
                        →{" "}
                        {ws.unitNameById.get(t.to_business_unit_id) ?? t.to_business_unit_id}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        {t.transfer_date} {t.note ? `• ${t.note}` : ""}
                      </p>
                    </div>
                    <span className="font-semibold">{formatRupiah(t.amount)}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}

      {ws.isOwner && activeTab === "ledger" && (
        <section className="space-y-3 rounded-lg border p-4">
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <h2 className="text-base font-semibold">Buku Kas (Append-Only)</h2>
            <div className="flex gap-2">
              <select
                aria-label="Filter unit buku kas"
                className="rounded-md border bg-background px-2 py-1 text-xs"
                value={ws.selectedUnitId}
                onChange={(e) => ws.setSelectedUnitId(e.target.value)}
              >
                <option value="">Semua Unit</option>
                {ws.units.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.name}
                  </option>
                ))}
              </select>
              <select
                aria-label="Filter jenis aktivitas kas"
                className="rounded-md border bg-background px-2 py-1 text-xs"
                value={ws.txnTypeFilter}
                onChange={(e) => ws.setTxnTypeFilter(e.target.value)}
              >
                <option value="">Semua Jenis</option>
                <option value="sale_cash">Penjualan Tunai</option>
                <option value="receivable_payment">Pembayaran Bon</option>
                <option value="stock_purchase">Pembayaran Kulakan</option>
                <option value="expense">Pengeluaran Operasional</option>
                <option value="owner_withdrawal">Penarikan Rumah Tangga</option>
                <option value="transfer_in">Transfer Masuk</option>
                <option value="transfer_out">Transfer Keluar</option>
                <option value="cash_difference">Selisih Kas</option>
              </select>
            </div>
          </div>

          {ws.transactions.length === 0 ? (
            <p className="text-sm text-muted-foreground">Belum ada pergerakan kas.</p>
          ) : (
            <ul className="divide-y text-sm">
              {ws.transactions.map((t) => (
                <li key={t.id} className="py-2 flex justify-between gap-2">
                  <div>
                    <p className="font-medium">
                      {formatTxnTypeLabel(t.txn_type)} —{" "}
                      {ws.unitNameById.get(t.business_unit_id) ?? t.business_unit_id}
                    </p>
                    <p className="text-xs text-muted-foreground">
                      {formatWibDateTime(t.occurred_at)} {t.note ? `• ${t.note}` : ""}
                    </p>
                  </div>
                  <span
                    className={`font-semibold ${
                      t.amount >= 0 ? "text-emerald-700" : "text-destructive"
                    }`}
                  >
                    {t.amount >= 0 ? `+${formatRupiah(t.amount)}` : formatRupiah(t.amount)}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}
    </div>
  );
}
