import { type FormEvent, useState } from "react";
import { formatRupiah } from "@/shared/lib/format";
import { useOperationsWorkspace } from "../hooks/use-operations";
import {
  formatOperationStatusLabel,
  todayIsoWib,
  type DailyOperationRecord,
} from "../services/operations-service";

export function OperationsPage() {
  const {
    user,
    isOwner,
    businessUnits,
    operations,
    closingSummary,
    isLoadingOperations,
    isLoadingSummary,
    selectedUnitId,
    setSelectedUnitId,
    fromDate,
    setFromDate,
    toDate,
    setToDate,
    activeClosingId,
    setActiveClosingId,
    activeCorrectionId,
    setActiveCorrectionId,
    actionError,
    actionSuccess,
    isSubmitting,
    submitOpen,
    submitNonOperational,
    submitClose,
    submitCorrection,
  } = useOperationsWorkspace();

  const [openUnitId, setOpenUnitId] = useState("");
  const [openDate, setOpenDate] = useState(() => todayIsoWib());
  const [openingBalance, setOpeningBalance] = useState("0");
  const [openNote, setOpenNote] = useState("");

  const [physicalCashInput, setPhysicalCashInput] = useState("");
  const [differenceReasonInput, setDifferenceReasonInput] = useState("");
  const [confirmPendingSync, setConfirmPendingSync] = useState(false);

  const [corrReason, setCorrReason] = useState("");
  const [corrOpening, setCorrOpening] = useState("");
  const [corrPhysical, setCorrPhysical] = useState("");
  const [corrDiffReason, setCorrDiffReason] = useState("");

  const unitNameById = new Map(businessUnits.map((u) => [u.id, u.name]));

  const parsedPhysicalCash = Number.parseInt(physicalCashInput, 10);
  const previewDifference =
    closingSummary !== null && Number.isFinite(parsedPhysicalCash)
      ? parsedPhysicalCash - closingSummary.expected_cash
      : null;

  async function handleOpenDay(e: FormEvent) {
    e.preventDefault();
    const balance = Number.parseInt(openingBalance, 10);
    if (!openUnitId || !openDate || Number.isNaN(balance) || balance < 0) {
      return;
    }
    const ok = await submitOpen({
      business_unit_id: openUnitId,
      operation_date: openDate,
      opening_balance: balance,
      note: openNote.trim() || null,
    });
    if (ok) {
      setOpeningBalance("0");
      setOpenNote("");
    }
  }

  async function handleMarkNonOp() {
    if (!openUnitId || !openDate) return;
    const ok = await submitNonOperational({
      business_unit_id: openUnitId,
      operation_date: openDate,
      note: openNote.trim() || null,
    });
    if (ok) {
      setOpenNote("");
    }
  }

  function startClosing(op: DailyOperationRecord) {
    setActiveCorrectionId(null);
    setActiveClosingId(op.id);
    setPhysicalCashInput("");
    setDifferenceReasonInput("");
    setConfirmPendingSync(false);
  }

  function startCorrection(op: DailyOperationRecord) {
    setActiveClosingId(null);
    setActiveCorrectionId(op.id);
    setCorrReason("");
    setCorrOpening(String(op.opening_balance));
    setCorrPhysical(op.physical_cash != null ? String(op.physical_cash) : "");
    setCorrDiffReason(op.difference_reason ?? "");
  }

  async function handleCloseDay(e: FormEvent) {
    e.preventDefault();
    if (activeClosingId === null) return;
    const physical = Number.parseInt(physicalCashInput, 10);
    if (Number.isNaN(physical) || physical < 0) return;
    await submitClose(activeClosingId, {
      physical_cash: physical,
      difference_reason: differenceReasonInput.trim() || null,
      confirm_pending_sync: confirmPendingSync,
    });
  }

  async function handleCorrectDay(e: FormEvent) {
    e.preventDefault();
    if (activeCorrectionId === null || !corrReason.trim()) return;
    const opening =
      corrOpening.trim() !== "" ? Number.parseInt(corrOpening, 10) : null;
    const physical =
      corrPhysical.trim() !== "" ? Number.parseInt(corrPhysical, 10) : null;
    await submitCorrection(activeCorrectionId, {
      reason: corrReason.trim(),
      opening_balance:
        opening !== null && !Number.isNaN(opening) ? opening : null,
      physical_cash:
        physical !== null && !Number.isNaN(physical) ? physical : null,
      difference_reason: corrDiffReason.trim() || null,
    });
  }

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-4 sm:p-6">
      <header className="space-y-1">
        <h1 className="text-2xl font-bold text-slate-900">
          Operasional Harian
        </h1>
        <p className="text-sm text-slate-600">
          Kelola status buka, tutup, saldo awal, rekonsiliasi kas fisik, dan
          koreksi harian per unit usaha (WIB).
          {user ? ` Masuk sebagai ${user.full_name}.` : ""}
        </p>
      </header>

      {actionError && (
        <div
          role="alert"
          className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-800"
        >
          {actionError}
        </div>
      )}
      {actionSuccess && (
        <div
          role="status"
          className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800"
        >
          {actionSuccess}
        </div>
      )}

      {!isOwner && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">
          Pembukaan hari, penutupan hari, penandaan tidak beroperasi, dan
          koreksi operasional hanya dapat dilakukan oleh Pemilik. Anda dapat
          memantau status operasional tiap unit di bawah ini.
        </div>
      )}

      {isOwner && (
        <section className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 className="mb-3 text-lg font-semibold text-slate-900">
            Buka Hari / Tandai Tidak Beroperasi
          </h2>
          <form
            onSubmit={handleOpenDay}
            className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4"
          >
            <label className="flex flex-col gap-1 text-sm">
              <span className="font-medium text-slate-700">Unit Usaha</span>
              <select
                aria-label="Unit usaha buka operasional"
                value={openUnitId}
                onChange={(e) => setOpenUnitId(e.target.value)}
                required
                className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="">Pilih unit usaha</option>
                {businessUnits.map((unit) => (
                  <option key={unit.id} value={unit.id}>
                    {unit.name}
                  </option>
                ))}
              </select>
            </label>

            <label className="flex flex-col gap-1 text-sm">
              <span className="font-medium text-slate-700">Tanggal (WIB)</span>
              <input
                aria-label="Tanggal operasional"
                type="date"
                value={openDate}
                onChange={(e) => setOpenDate(e.target.value)}
                required
                className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </label>

            <label className="flex flex-col gap-1 text-sm">
              <span className="font-medium text-slate-700">
                Saldo Awal (Rp)
              </span>
              <input
                aria-label="Saldo awal"
                type="number"
                min={0}
                step={1}
                value={openingBalance}
                onChange={(e) => setOpeningBalance(e.target.value)}
                required
                className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </label>

            <label className="flex flex-col gap-1 text-sm">
              <span className="font-medium text-slate-700">
                Catatan (opsional)
              </span>
              <input
                aria-label="Catatan operasional"
                type="text"
                maxLength={500}
                value={openNote}
                onChange={(e) => setOpenNote(e.target.value)}
                placeholder="Mis. uang receh laci atau alasan libur"
                className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </label>

            <div className="flex flex-wrap gap-2 sm:col-span-2 lg:col-span-4">
              <button
                type="submit"
                disabled={isSubmitting || !openUnitId}
                className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
              >
                Buka Operasional
              </button>
              <button
                type="button"
                disabled={isSubmitting || !openUnitId}
                onClick={handleMarkNonOp}
                className="rounded-lg border border-slate-300 bg-slate-100 px-4 py-2 text-sm font-semibold text-slate-800 hover:bg-slate-200 disabled:opacity-50"
              >
                Tandai Tidak Beroperasi
              </button>
            </div>
          </form>
        </section>
      )}

      {isOwner && activeClosingId !== null && (
        <section
          aria-label="Panel Penutupan Harian"
          className="rounded-xl border border-blue-200 bg-blue-50/40 p-4 shadow-sm"
        >
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-lg font-semibold text-slate-900">
              Ringkasan & Penutupan Harian #{activeClosingId}
            </h2>
            <button
              type="button"
              onClick={() => setActiveClosingId(null)}
              className="text-sm text-slate-600 hover:underline"
            >
              Tutup Panel
            </button>
          </div>

          {isLoadingSummary || !closingSummary ? (
            <p className="text-sm text-slate-600">
              Memuat ringkasan penutupan...
            </p>
          ) : (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
                <SummaryCard
                  label="Saldo Awal"
                  value={formatRupiah(closingSummary.opening_balance)}
                />
                <SummaryCard
                  label="Transaksi Selesai"
                  value={String(closingSummary.transaction_count)}
                />
                <SummaryCard
                  label="Total Penjualan"
                  value={formatRupiah(closingSummary.total_sales)}
                />
                <SummaryCard
                  label="Tunai Penjualan"
                  value={formatRupiah(closingSummary.cash_received)}
                />
                <SummaryCard
                  label="Pembayaran Bon"
                  value={formatRupiah(closingSummary.receivable_payments)}
                />
                <SummaryCard
                  label="Bon Baru"
                  value={formatRupiah(closingSummary.bon_created)}
                />
                <SummaryCard
                  label="Pengeluaran"
                  value={formatRupiah(closingSummary.expenses)}
                />
                <SummaryCard
                  label="Penarikan Pemilik"
                  value={formatRupiah(closingSummary.owner_withdrawals)}
                />
                <SummaryCard
                  label="Kulakan dari Kas"
                  value={formatRupiah(closingSummary.stock_purchases)}
                />
                <SummaryCard
                  label="Transfer Bersih"
                  value={formatRupiah(closingSummary.transfers_net)}
                />
                <SummaryCard
                  label="Kas Seharusnya"
                  value={formatRupiah(closingSummary.expected_cash)}
                  highlight
                />
                <SummaryCard
                  label="Stok Menipis / Habis"
                  value={`${closingSummary.low_or_empty_stock_count} produk`}
                />
              </div>

              {closingSummary.pending_sync_count > 0 && (
                <div className="rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-amber-900">
                  Masih ada {closingSummary.pending_sync_count} transaksi
                  offline yang belum tersinkronisasi.
                  <label className="mt-2 flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={confirmPendingSync}
                      onChange={(e) => setConfirmPendingSync(e.target.checked)}
                    />
                    <span>
                      Saya paham dan tetap ingin menutup operasional harian ini
                    </span>
                  </label>
                </div>
              )}

              <form onSubmit={handleCloseDay} className="space-y-3">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <label className="flex flex-col gap-1 text-sm">
                    <span className="font-medium text-slate-700">
                      Kas Fisik Dihitung (Rp)
                    </span>
                    <input
                      aria-label="Kas fisik"
                      type="number"
                      min={0}
                      step={1}
                      value={physicalCashInput}
                      onChange={(e) => setPhysicalCashInput(e.target.value)}
                      required
                      className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                    />
                  </label>

                  <label className="flex flex-col gap-1 text-sm">
                    <span className="font-medium text-slate-700">
                      Alasan Selisih Kas
                      {previewDifference !== null && previewDifference !== 0
                        ? " (wajib)"
                        : " (jika ada selisih)"}
                    </span>
                    <input
                      aria-label="Alasan selisih kas"
                      type="text"
                      maxLength={500}
                      value={differenceReasonInput}
                      onChange={(e) => setDifferenceReasonInput(e.target.value)}
                      required={
                        previewDifference !== null && previewDifference !== 0
                      }
                      placeholder="Contoh: salah kembalian atau uang tercecer"
                      className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                    />
                  </label>
                </div>

                {previewDifference !== null && (
                  <p className="text-sm font-medium text-slate-800">
                    Pratinjau selisih kas:{" "}
                    <span
                      className={
                        previewDifference === 0
                          ? "text-emerald-700"
                          : "text-red-700"
                      }
                    >
                      {previewDifference === 0
                        ? "Rp0 (Sesuai)"
                        : formatRupiah(previewDifference)}
                    </span>
                  </p>
                )}

                <button
                  type="submit"
                  disabled={isSubmitting || physicalCashInput === ""}
                  className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
                >
                  Konfirmasi Tutup Hari
                </button>
              </form>
            </div>
          )}
        </section>
      )}

      {isOwner && activeCorrectionId !== null && (
        <section
          aria-label="Panel Koreksi Penutupan"
          className="rounded-xl border border-amber-200 bg-amber-50/40 p-4 shadow-sm"
        >
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-lg font-semibold text-slate-900">
              Koreksi Operasional Tertutup #{activeCorrectionId}
            </h2>
            <button
              type="button"
              onClick={() => setActiveCorrectionId(null)}
              className="text-sm text-slate-600 hover:underline"
            >
              Batal
            </button>
          </div>
          <form onSubmit={handleCorrectDay} className="space-y-3">
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <label className="flex flex-col gap-1 text-sm">
                <span className="font-medium text-slate-700">
                  Saldo Awal Baru (Rp)
                </span>
                <input
                  aria-label="Koreksi saldo awal"
                  type="number"
                  min={0}
                  step={1}
                  value={corrOpening}
                  onChange={(e) => setCorrOpening(e.target.value)}
                  className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                />
              </label>

              <label className="flex flex-col gap-1 text-sm">
                <span className="font-medium text-slate-700">
                  Kas Fisik Baru (Rp)
                </span>
                <input
                  aria-label="Koreksi kas fisik"
                  type="number"
                  min={0}
                  step={1}
                  value={corrPhysical}
                  onChange={(e) => setCorrPhysical(e.target.value)}
                  className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                />
              </label>

              <label className="flex flex-col gap-1 text-sm">
                <span className="font-medium text-slate-700">
                  Alasan Selisih Baru (opsional)
                </span>
                <input
                  aria-label="Koreksi alasan selisih"
                  type="text"
                  maxLength={500}
                  value={corrDiffReason}
                  onChange={(e) => setCorrDiffReason(e.target.value)}
                  className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                />
              </label>
            </div>

            <label className="flex flex-col gap-1 text-sm">
              <span className="font-medium text-slate-700">
                Alasan Koreksi (wajib)
              </span>
              <input
                aria-label="Alasan koreksi operasional"
                type="text"
                maxLength={500}
                value={corrReason}
                onChange={(e) => setCorrReason(e.target.value)}
                required
                placeholder="Jelaskan penyebab koreksi untuk jejak audit"
                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              />
            </label>

            <button
              type="submit"
              disabled={isSubmitting || !corrReason.trim()}
              className="rounded-lg bg-amber-600 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-700 disabled:opacity-50"
            >
              Simpan Koreksi
            </button>
          </form>
        </section>
      )}

      <section className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
          <h2 className="text-lg font-semibold text-slate-900">
            Riwayat & Status Operasional
          </h2>
          <div className="flex flex-wrap gap-2">
            <select
              aria-label="Filter unit usaha"
              value={selectedUnitId}
              onChange={(e) => setSelectedUnitId(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            >
              <option value="">Semua Unit</option>
              {businessUnits.map((unit) => (
                <option key={unit.id} value={unit.id}>
                  {unit.name}
                </option>
              ))}
            </select>
            <input
              aria-label="Filter tanggal mulai"
              type="date"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <input
              aria-label="Filter tanggal akhir"
              type="date"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
          </div>
        </div>

        {isLoadingOperations ? (
          <p className="text-sm text-slate-600">
            Memuat data operasional harian...
          </p>
        ) : operations.length === 0 ? (
          <p className="text-sm text-slate-600">
            Belum ada catatan operasional harian untuk filter yang dipilih.
          </p>
        ) : (
          <div className="space-y-3">
            {operations.map((op) => (
              <article
                key={op.id}
                className="rounded-lg border border-slate-200 p-3"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="font-semibold text-slate-900">
                      {unitNameById.get(op.business_unit_id) ??
                        op.business_unit_id}
                    </span>
                    <span className="ml-2 text-sm text-slate-600">
                      {op.operation_date}
                    </span>
                    <span className="ml-2 inline-block rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-800">
                      {formatOperationStatusLabel(op.status)}
                    </span>
                  </div>

                  {isOwner && op.status === "open" && (
                    <button
                      type="button"
                      onClick={() => startClosing(op)}
                      className="rounded-lg bg-blue-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-blue-700"
                    >
                      Ringkasan & Tutup Hari
                    </button>
                  )}

                  {isOwner && op.status === "closed" && (
                    <button
                      type="button"
                      onClick={() => startCorrection(op)}
                      className="rounded-lg border border-amber-400 bg-amber-50 px-3 py-1.5 text-xs font-semibold text-amber-900 hover:bg-amber-100"
                    >
                      Koreksi Penutupan
                    </button>
                  )}
                </div>

                <div className="mt-2 grid grid-cols-2 gap-2 text-xs text-slate-700 sm:grid-cols-4">
                  <div>Saldo awal: {formatRupiah(op.opening_balance)}</div>
                  <div>
                    Kas seharusnya:{" "}
                    {op.expected_cash != null
                      ? formatRupiah(op.expected_cash)
                      : "-"}
                  </div>
                  <div>
                    Kas fisik:{" "}
                    {op.physical_cash != null
                      ? formatRupiah(op.physical_cash)
                      : "-"}
                  </div>
                  <div>
                    Selisih:{" "}
                    {op.cash_difference != null
                      ? formatRupiah(op.cash_difference)
                      : "-"}
                  </div>
                </div>

                {op.difference_reason && (
                  <p className="mt-1 text-xs text-slate-600">
                    Alasan selisih: {op.difference_reason}
                  </p>
                )}
                {op.note && (
                  <p className="mt-1 text-xs text-slate-600">
                    Catatan: {op.note}
                  </p>
                )}

                {op.corrections && op.corrections.length > 0 && (
                  <div className="mt-2 rounded bg-slate-50 p-2 text-xs text-slate-700">
                    <p className="font-semibold">
                      Riwayat Koreksi ({op.corrections.length}):
                    </p>
                    <ul className="mt-1 list-disc pl-4">
                      {op.corrections.map((c) => (
                        <li key={c.id}>{c.reason}</li>
                      ))}
                    </ul>
                  </div>
                )}
              </article>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}

function SummaryCard({
  label,
  value,
  highlight = false,
}: {
  label: string;
  value: string;
  highlight?: boolean;
}) {
  return (
    <div
      className={`rounded-lg border p-2.5 ${
        highlight
          ? "border-blue-300 bg-blue-100/70"
          : "border-slate-200 bg-white"
      }`}
    >
      <p className="text-xs text-slate-600">{label}</p>
      <p className="text-sm font-bold text-slate-900">{value}</p>
    </div>
  );
}
