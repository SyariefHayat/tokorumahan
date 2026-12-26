import { useState } from "react";
import { Button } from "@/components/ui/button";
import {
  formatWibDateTime,
  getDisplaySellingPrice,
} from "@/features/products/services/product-service";
import { formatRupiah } from "@/shared/lib/format";
import { useSalesWorkspace } from "../hooks/use-sales";
import {
  computeCartTotal,
  computePaymentPreview,
  type PaymentMode,
} from "../services/sales-service";

export function SalesPage() {
  const ws = useSalesWorkspace();
  const [activeTab, setActiveTab] = useState<"pos" | "history">("pos");

  // Payment form state
  const [paymentMode, setPaymentMode] = useState<PaymentMode>("cash");
  const [mixedCashAmount, setMixedCashAmount] = useState<string>("0");
  const [cashReceivedInput, setCashReceivedInput] = useState<string>("");
  const [customerIdInput, setCustomerIdInput] = useState<string>("");
  const [customerNameInput, setCustomerNameInput] = useState<string>("");
  const [noteInput, setNoteInput] = useState<string>("");
  const [barcodeInput, setBarcodeInput] = useState<string>("");
  const [barcodeFeedback, setBarcodeFeedback] = useState<string | null>(null);

  // Cancel & correction states
  const [cancelReason, setCancelReason] = useState<string>("");
  const [showCorrectForm, setShowCorrectForm] = useState<boolean>(false);
  const [correctReason, setCorrectReason] = useState<string>("");
  const [correctQtyInput, setCorrectQtyInput] = useState<string>("1");
  const [correctCashAmount, setCorrectCashAmount] = useState<string>("0");
  const [correctCashReceived, setCorrectCashReceived] = useState<string>("0");
  const [correctCustomerId, setCorrectCustomerId] = useState<string>("");

  const cartTotal = computeCartTotal(ws.cart);
  const parsedCashReceived =
    cashReceivedInput.trim() === "" ? 0 : Number(cashReceivedInput);
  const parsedMixedCash =
    mixedCashAmount.trim() === "" ? 0 : Number(mixedCashAmount);

  const paymentPreview = computePaymentPreview({
    totalAmount: cartTotal,
    mode: paymentMode,
    mixedCashAmount: parsedMixedCash,
    cashReceivedInput: parsedCashReceived,
    customerIdInput,
  });

  const handleBarcodeSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setBarcodeFeedback(null);
    const code = barcodeInput.trim().toLowerCase();
    if (!code) return;
    const matched = ws.products.find(
      (p) =>
        (p.barcode && p.barcode.toLowerCase() === code) ||
        (p.code && p.code.toLowerCase() === code),
    );
    if (!matched) {
      setBarcodeFeedback(`Produk dengan barcode/kode "${barcodeInput.trim()}" tidak ditemukan pada unit ini.`);
      return;
    }
    ws.handleAddToCart(matched);
    setBarcodeInput("");
    setBarcodeFeedback(`Ditambahkan ke keranjang: ${matched.name}`);
  };

  const handleConfirmSale = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!ws.selectedUnitId || paymentPreview.validationError) return;

    const parsedCustomerId = customerIdInput.trim()
      ? Number(customerIdInput)
      : null;

    const created = await ws.handleSubmitSale({
      business_unit_id: ws.selectedUnitId,
      device_id: "web-pos",
      note: noteInput.trim() || null,
      items: ws.cart.map((c) => ({
        product_id: c.productId,
        quantity: c.quantity,
      })),
      payment: {
        cash_amount: paymentPreview.cashAmount,
        cash_received: paymentPreview.cashReceived,
        customer_id:
          paymentPreview.bonAmount > 0 || (parsedCustomerId && parsedCustomerId > 0)
            ? parsedCustomerId
            : null,
        customer_name: customerNameInput.trim() || null,
      },
    });

    if (created) {
      setCashReceivedInput("");
      setMixedCashAmount("0");
      setCustomerIdInput("");
      setCustomerNameInput("");
      setNoteInput("");
      setPaymentMode("cash");
    }
  };

  const handleOpenCorrectForm = () => {
    const detail = ws.selectedSaleDetail;
    if (!detail) return;
    setCorrectReason("");
    setCorrectQtyInput(String(detail.items[0]?.quantity ?? 1));
    setCorrectCashAmount(String(detail.payment.cash_amount));
    setCorrectCashReceived(String(detail.payment.cash_received));
    setCorrectCustomerId(detail.customer_id ? String(detail.customer_id) : "");
    setShowCorrectForm(true);
  };

  const handleSubmitCancel = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!ws.selectedSaleDetail || !cancelReason.trim()) return;
    const ok = await ws.handleCancelSale(ws.selectedSaleDetail.id, {
      reason: cancelReason.trim(),
    });
    if (ok) {
      setCancelReason("");
    }
  };

  const handleSubmitCorrection = async (e: React.FormEvent) => {
    e.preventDefault();
    const detail = ws.selectedSaleDetail;
    if (!detail || !correctReason.trim()) return;
    const firstItem = detail.items[0];
    if (!firstItem) return;
    const qty = Number(correctQtyInput);
    const cashAmt = Number(correctCashAmount);
    const cashRec = Number(correctCashReceived);
    const custId = correctCustomerId.trim() ? Number(correctCustomerId) : null;

    const ok = await ws.handleCorrectSale(detail.id, {
      reason: correctReason.trim(),
      items: detail.items.map((it, idx) => ({
        product_id: it.product_id,
        quantity: idx === 0 && qty > 0 ? qty : it.quantity,
      })),
      payment: {
        cash_amount: Number.isFinite(cashAmt) ? cashAmt : 0,
        cash_received: Number.isFinite(cashRec) ? cashRec : 0,
        customer_id: custId,
        customer_name: detail.customer_name ?? null,
      },
    });
    if (ok) {
      setShowCorrectForm(false);
      setCorrectReason("");
    }
  };

  return (
    <div className="mx-auto max-w-6xl space-y-6 p-4 md:p-6">
      <header className="flex flex-col gap-3 border-b pb-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Kasir &amp; Penjualan</h1>
          <p className="text-sm text-muted-foreground">
            Masuk sebagai{" "}
            <span className="font-medium text-foreground">
              {ws.user?.full_name ?? ws.user?.username ?? "-"}
            </span>{" "}
            ({ws.isOwner ? "Pemilik" : "Kasir"}) — Harga tetap tanpa diskon, perhitungan akhir di server.
          </p>
        </div>
        <div className="flex gap-2">
          <Button
            type="button"
            variant={activeTab === "pos" ? "default" : "outline"}
            onClick={() => setActiveTab("pos")}
          >
            Transaksi Baru
          </Button>
          <Button
            type="button"
            variant={activeTab === "history" ? "default" : "outline"}
            onClick={() => setActiveTab("history")}
          >
            Riwayat Penjualan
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

      {activeTab === "pos" ? (
        <div className="space-y-6">
          {/* Langkah 1: Pilih Unit Usaha (REQ-F-SAL-001) */}
          <section className="rounded-lg border p-4">
            <label
              htmlFor="sales-unit-select"
              className="block text-sm font-semibold"
            >
              1. Pilih Unit Usaha
            </label>
            <p className="mb-2 text-xs text-muted-foreground">
              Transaksi penjualan selalu terikat ke satu unit usaha.
            </p>
            <select
              id="sales-unit-select"
              aria-label="Pilih unit usaha"
              className="w-full rounded-md border bg-background px-3 py-2 text-sm sm:max-w-sm"
              value={ws.selectedUnitId}
              onChange={(e) => ws.handleSelectUnit(e.target.value)}
            >
              <option value="">-- Pilih Unit Usaha --</option>
              {ws.units.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.name} ({u.code})
                </option>
              ))}
            </select>
          </section>

          {/* Ringkasan transaksi setelah diakui server (AC-SAL-015) */}
          {ws.lastReceipt && (
            <section
              aria-label="Ringkasan transaksi berhasil"
              className="rounded-lg border border-emerald-500/50 bg-emerald-50/40 p-4 space-y-2"
            >
              <div className="flex items-center justify-between">
                <h2 className="text-base font-semibold text-emerald-900">
                  Ringkasan Transaksi: {ws.lastReceipt.sale_number}
                </h2>
                <Button
                  type="button"
                  size="sm"
                  variant="outline"
                  onClick={() => ws.setLastReceipt(null)}
                >
                  Tutup
                </Button>
              </div>
              <p className="text-xs text-muted-foreground">
                Waktu: {formatWibDateTime(ws.lastReceipt.sold_at)} • Kasir:{" "}
                {ws.lastReceipt.cashier.name}
              </p>
              <ul className="divide-y text-sm">
                {ws.lastReceipt.items.map((it) => (
                  <li key={it.product_id} className="flex justify-between py-1">
                    <span>
                      {it.name} × {it.quantity}
                    </span>
                    <span className="font-medium">{formatRupiah(it.subtotal)}</span>
                  </li>
                ))}
              </ul>
              <div className="border-t pt-2 text-sm space-y-1">
                <div className="flex justify-between font-semibold">
                  <span>Total</span>
                  <span>{formatRupiah(ws.lastReceipt.total_amount)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Tunai Dibayar</span>
                  <span>{formatRupiah(ws.lastReceipt.payment.cash_amount)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Uang Diterima</span>
                  <span>{formatRupiah(ws.lastReceipt.payment.cash_received)}</span>
                </div>
                {ws.lastReceipt.payment.change_amount > 0 && (
                  <div className="flex justify-between font-medium text-emerald-800">
                    <span>Kembalian</span>
                    <span>{formatRupiah(ws.lastReceipt.payment.change_amount)}</span>
                  </div>
                )}
                {ws.lastReceipt.payment.bon_amount > 0 && (
                  <div className="flex justify-between font-medium text-amber-800">
                    <span>
                      Sisa Bon{" "}
                      {ws.lastReceipt.customer_name
                        ? `(${ws.lastReceipt.customer_name})`
                        : ws.lastReceipt.customer_id
                          ? `(Pelanggan #${ws.lastReceipt.customer_id})`
                          : ""}
                    </span>
                    <span>{formatRupiah(ws.lastReceipt.payment.bon_amount)}</span>
                  </div>
                )}
              </div>
            </section>
          )}

          {!ws.selectedUnitId ? (
            <div className="rounded-lg border border-dashed p-6 text-center text-sm text-muted-foreground">
              Pilih unit usaha terlebih dahulu untuk mencari produk dan mulai mencatat penjualan.
            </div>
          ) : (
            <div className="grid gap-6 lg:grid-cols-12">
              {/* Kiri: Pencarian produk & katalog (REQ-F-SAL-002, 003) */}
              <section className="space-y-4 rounded-lg border p-4 lg:col-span-7">
                <h2 className="text-base font-semibold">2. Cari &amp; Pilih Produk</h2>

                <div className="grid gap-2 sm:grid-cols-2">
                  <input
                    type="search"
                    aria-label="Cari nama produk"
                    placeholder="Cari nama, kode, atau barcode..."
                    className="rounded-md border bg-background px-3 py-2 text-sm"
                    value={ws.searchText}
                    onChange={(e) => ws.setSearchText(e.target.value)}
                  />
                  <select
                    aria-label="Filter kategori produk"
                    className="rounded-md border bg-background px-3 py-2 text-sm"
                    value={ws.selectedCategoryId}
                    onChange={(e) => ws.setSelectedCategoryId(e.target.value)}
                  >
                    <option value="">Semua Kategori</option>
                    {ws.categories.map((cat) => (
                      <option key={cat.id} value={cat.id}>
                        {cat.name}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Input / pemindai barcode (REQ-F-SAL-003) */}
                <form onSubmit={handleBarcodeSubmit} className="flex gap-2">
                  <input
                    type="text"
                    aria-label="Pindai atau masukkan barcode"
                    placeholder="Scan / ketik barcode lalu Enter..."
                    className="flex-1 rounded-md border bg-background px-3 py-2 text-sm"
                    value={barcodeInput}
                    onChange={(e) => setBarcodeInput(e.target.value)}
                  />
                  <Button type="submit" variant="outline" size="sm">
                    Tambah Barcode
                  </Button>
                </form>
                {barcodeFeedback && (
                  <p className="text-xs text-muted-foreground">{barcodeFeedback}</p>
                )}

                {ws.isLoadingProducts ? (
                  <p className="text-sm text-muted-foreground">Memuat produk...</p>
                ) : ws.products.length === 0 ? (
                  <p className="text-sm text-muted-foreground">
                    Tidak ada produk aktif yang cocok pada unit ini.
                  </p>
                ) : (
                  <div className="grid gap-2 sm:grid-cols-2">
                    {ws.products.map((prod) => {
                      const price = getDisplaySellingPrice(prod);
                      const stockQty =
                        prod.id !== undefined
                          ? ws.stockByProductId.get(prod.id)
                          : undefined;
                      const isOutOfStock =
                        stockQty !== undefined && stockQty <= 0;
                      return (
                        <div
                          key={prod.id}
                          className="flex items-center justify-between rounded-md border p-3"
                        >
                          <div className="min-w-0 pr-2">
                            <p className="truncate text-sm font-medium">
                              {prod.name}
                            </p>
                            <p className="text-xs font-semibold text-foreground">
                              {formatRupiah(price)} / {prod.base_unit ?? "pcs"}
                            </p>
                            <p className="text-xs text-muted-foreground">
                              Stok:{" "}
                              {stockQty !== undefined
                                ? `${stockQty} ${prod.base_unit ?? ""}`
                                : "-"}
                            </p>
                          </div>
                          <Button
                            type="button"
                            size="sm"
                            disabled={isOutOfStock}
                            onClick={() => ws.handleAddToCart(prod)}
                          >
                            {isOutOfStock ? "Habis" : "Tambah"}
                          </Button>
                        </div>
                      );
                    })}
                  </div>
                )}
              </section>

              {/* Kanan: Keranjang & Pembayaran (REQ-F-SAL-004..011, 018) */}
              <section className="space-y-4 rounded-lg border p-4 lg:col-span-5">
                <h2 className="text-base font-semibold">3. Keranjang &amp; Pembayaran</h2>

                {ws.cart.length === 0 ? (
                  <p className="text-sm text-muted-foreground">
                    Keranjang masih kosong. Pilih produk di sebelah kiri.
                  </p>
                ) : (
                  <ul className="divide-y">
                    {ws.cart.map((item) => (
                      <li
                        key={item.productId}
                        className="flex flex-col gap-2 py-2 sm:flex-row sm:items-center sm:justify-between"
                      >
                        <div>
                          <p className="text-sm font-medium">{item.name}</p>
                          <p className="text-xs text-muted-foreground">
                            {formatRupiah(item.unitPrice)} / {item.baseUnit}
                          </p>
                        </div>
                        <div className="flex items-center gap-2">
                          <input
                            type="number"
                            step="0.001"
                            min="0.001"
                            aria-label={`Kuantitas ${item.name}`}
                            className="w-20 rounded-md border bg-background px-2 py-1 text-right text-sm"
                            value={item.quantity}
                            onChange={(e) =>
                              ws.handleUpdateCartQuantity(
                                item.productId,
                                Number(e.target.value),
                              )
                            }
                          />
                          <span className="w-24 text-right text-sm font-semibold">
                            {formatRupiah(Math.round(item.quantity * item.unitPrice))}
                          </span>
                          <Button
                            type="button"
                            size="sm"
                            variant="outline"
                            onClick={() => ws.handleRemoveFromCart(item.productId)}
                          >
                            Hapus
                          </Button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}

                <div className="flex items-center justify-between border-t pt-3 text-base font-bold">
                  <span>Total (Harga Tetap)</span>
                  <span>{formatRupiah(cartTotal)}</span>
                </div>

                <form onSubmit={handleConfirmSale} className="space-y-3 border-t pt-3">
                  <div>
                    <span className="mb-1 block text-xs font-medium">
                      Metode Pembayaran
                    </span>
                    <div className="grid grid-cols-3 gap-2">
                      {(
                        [
                          ["cash", "Tunai"],
                          ["bon", "Bon"],
                          ["mixed", "Campuran"],
                        ] as const
                      ).map(([modeKey, label]) => (
                        <Button
                          key={modeKey}
                          type="button"
                          size="sm"
                          variant={paymentMode === modeKey ? "default" : "outline"}
                          onClick={() => {
                            setPaymentMode(modeKey);
                            if (modeKey === "cash") {
                              setCashReceivedInput(String(cartTotal));
                            }
                          }}
                        >
                          {label}
                        </Button>
                      ))}
                    </div>
                  </div>

                  {paymentMode === "mixed" && (
                    <div>
                      <label
                        htmlFor="mixed-cash-amount"
                        className="block text-xs font-medium"
                      >
                        Bagian Tunai (Rp)
                      </label>
                      <input
                        id="mixed-cash-amount"
                        type="number"
                        min={0}
                        max={cartTotal}
                        className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                        value={mixedCashAmount}
                        onChange={(e) => setMixedCashAmount(e.target.value)}
                      />
                    </div>
                  )}

                  {paymentMode !== "bon" && (
                    <div>
                      <label
                        htmlFor="cash-received"
                        className="block text-xs font-medium"
                      >
                        Uang Tunai Diterima (Rp)
                      </label>
                      <input
                        id="cash-received"
                        type="number"
                        min={0}
                        className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                        value={cashReceivedInput}
                        onChange={(e) => setCashReceivedInput(e.target.value)}
                      />
                    </div>
                  )}

                  {paymentMode !== "cash" && (
                    <div className="grid gap-2 sm:grid-cols-2">
                      <div>
                        <label
                          htmlFor="customer-id"
                          className="block text-xs font-medium"
                        >
                          ID Pelanggan (Wajib untuk Bon)
                        </label>
                        <input
                          id="customer-id"
                          type="number"
                          min={1}
                          className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                          value={customerIdInput}
                          onChange={(e) => setCustomerIdInput(e.target.value)}
                        />
                      </div>
                      <div>
                        <label
                          htmlFor="customer-name"
                          className="block text-xs font-medium"
                        >
                          Nama Pelanggan (Opsional)
                        </label>
                        <input
                          id="customer-name"
                          type="text"
                          className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                          value={customerNameInput}
                          onChange={(e) => setCustomerNameInput(e.target.value)}
                        />
                      </div>
                    </div>
                  )}

                  <div>
                    <label htmlFor="sale-note" className="block text-xs font-medium">
                      Catatan (Opsional)
                    </label>
                    <input
                      id="sale-note"
                      type="text"
                      className="mt-1 w-full rounded-md border bg-background px-3 py-2 text-sm"
                      value={noteInput}
                      onChange={(e) => setNoteInput(e.target.value)}
                    />
                  </div>

                  {/* Pratinjau kembalian & sisa bon */}
                  <div className="rounded-md bg-muted/40 p-3 text-sm space-y-1">
                    <div className="flex justify-between">
                      <span>Bagian Tunai</span>
                      <span>{formatRupiah(paymentPreview.cashAmount)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span>Sisa Bon</span>
                      <span>{formatRupiah(paymentPreview.bonAmount)}</span>
                    </div>
                    <div className="flex justify-between font-semibold">
                      <span>Kembalian</span>
                      <span>{formatRupiah(paymentPreview.changeAmount)}</span>
                    </div>
                    <p className="pt-1 text-[11px] text-muted-foreground">
                      Status pengiriman:{" "}
                      {ws.submissionStatus === "sending"
                        ? "Sedang dikirim..."
                        : ws.submissionStatus === "failed"
                          ? "Gagal (siap kirim ulang dengan UUID sama)"
                          : ws.submissionStatus === "success"
                            ? "Berhasil diakui server"
                            : "Tertunda / siap konfirmasi"}
                    </p>
                  </div>

                  {paymentPreview.validationError && ws.cart.length > 0 && (
                    <p className="text-xs font-medium text-destructive">
                      {paymentPreview.validationError}
                    </p>
                  )}

                  <Button
                    type="submit"
                    className="w-full"
                    disabled={
                      ws.isSubmitting ||
                      ws.cart.length === 0 ||
                      Boolean(paymentPreview.validationError)
                    }
                  >
                    {ws.isSubmitting
                      ? "Menyimpan..."
                      : ws.submissionStatus === "failed"
                        ? "Coba Kirim Ulang Transaksi"
                        : "Konfirmasi & Simpan Penjualan"}
                  </Button>
                </form>
              </section>
            </div>
          )}
        </div>
      ) : (
        /* Tab 2: Riwayat Penjualan, Detail, Koreksi, & Pembatalan */
        <div className="grid gap-6 lg:grid-cols-12">
          <section className="space-y-3 rounded-lg border p-4 lg:col-span-6">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-semibold">Daftar Transaksi</h2>
              <select
                aria-label="Filter status transaksi"
                className="rounded-md border bg-background px-2 py-1 text-xs"
                value={ws.historyStatusFilter}
                onChange={(e) =>
                  ws.setHistoryStatusFilter(
                    e.target.value as "" | "completed" | "cancelled",
                  )
                }
              >
                <option value="">Semua Status</option>
                <option value="completed">Selesai</option>
                <option value="cancelled">Dibatalkan</option>
              </select>
            </div>

            {ws.isLoadingSales ? (
              <p className="text-sm text-muted-foreground">Memuat riwayat...</p>
            ) : ws.sales.length === 0 ? (
              <p className="text-sm text-muted-foreground">
                Belum ada transaksi penjualan.
              </p>
            ) : (
              <ul className="divide-y">
                {ws.sales.map((s) => (
                  <li key={s.id} className="py-2">
                    <button
                      type="button"
                      onClick={() => {
                        ws.setSelectedSaleId(s.id);
                        setShowCorrectForm(false);
                      }}
                      className={`w-full rounded-md p-2 text-left transition ${
                        ws.selectedSaleId === s.id
                          ? "bg-muted font-medium"
                          : "hover:bg-muted/50"
                      }`}
                    >
                      <div className="flex items-center justify-between text-sm">
                        <span className="font-semibold">{s.sale_number}</span>
                        <span>{formatRupiah(s.total_amount)}</span>
                      </div>
                      <div className="mt-1 flex items-center justify-between text-xs text-muted-foreground">
                        <span>
                          {formatWibDateTime(s.sold_at)} • {s.cashier_name}
                        </span>
                        <span
                          className={
                            s.status === "cancelled"
                              ? "font-medium text-destructive"
                              : "text-emerald-700"
                          }
                        >
                          {s.status === "cancelled" ? "Dibatalkan" : "Selesai"}
                          {s.correction_count > 0
                            ? ` (${s.correction_count}× koreksi)`
                            : ""}
                        </span>
                      </div>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className="space-y-4 rounded-lg border p-4 lg:col-span-6">
            <h2 className="text-base font-semibold">Detail Transaksi</h2>

            {ws.selectedSaleId === null ? (
              <p className="text-sm text-muted-foreground">
                Pilih satu transaksi dari daftar untuk melihat rincian, koreksi, atau pembatalan.
              </p>
            ) : ws.isLoadingDetail || !ws.selectedSaleDetail ? (
              <p className="text-sm text-muted-foreground">Memuat detail...</p>
            ) : (
              <div className="space-y-4 text-sm">
                <div className="space-y-1 border-b pb-3">
                  <div className="flex justify-between">
                    <span className="font-semibold">
                      {ws.selectedSaleDetail.sale_number}
                    </span>
                    <span className="uppercase text-xs font-semibold">
                      {ws.selectedSaleDetail.status}
                    </span>
                  </div>
                  <p className="text-xs text-muted-foreground">
                    Waktu: {formatWibDateTime(ws.selectedSaleDetail.sold_at)} • Kasir:{" "}
                    {ws.selectedSaleDetail.cashier.name}
                  </p>
                  {ws.selectedSaleDetail.cancellation_reason && (
                    <p className="rounded bg-destructive/10 p-2 text-xs text-destructive">
                      Alasan Pembatalan: {ws.selectedSaleDetail.cancellation_reason}
                    </p>
                  )}
                </div>

                <div>
                  <h3 className="mb-1 text-xs font-semibold uppercase text-muted-foreground">
                    Rincian Item &amp; Batch
                  </h3>
                  <ul className="divide-y">
                    {ws.selectedSaleDetail.items.map((it) => (
                      <li key={it.product_id} className="py-2 space-y-1">
                        <div className="flex justify-between font-medium">
                          <span>
                            {it.name} × {it.quantity}
                          </span>
                          <span>{formatRupiah(it.subtotal)}</span>
                        </div>
                        {it.allocations.map((a) => (
                          <p
                            key={`${it.product_id}-${a.batch_id}`}
                            className="text-xs text-muted-foreground"
                          >
                            Batch #{a.batch_id}: {a.quantity} ×{" "}
                            {formatRupiah(a.unit_price)} ={" "}
                            {formatRupiah(a.line_total)}
                            {ws.isOwner && a.unit_cost !== null && a.unit_cost !== undefined
                              ? ` (Modal: ${formatRupiah(a.unit_cost)})`
                              : ""}
                          </p>
                        ))}
                      </li>
                    ))}
                  </ul>
                </div>

                <div className="border-t pt-2 space-y-1">
                  <div className="flex justify-between font-semibold">
                    <span>Total</span>
                    <span>{formatRupiah(ws.selectedSaleDetail.total_amount)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Tunai / Diterima / Kembalian</span>
                    <span>
                      {formatRupiah(ws.selectedSaleDetail.payment.cash_amount)} /{" "}
                      {formatRupiah(ws.selectedSaleDetail.payment.cash_received)} /{" "}
                      {formatRupiah(ws.selectedSaleDetail.payment.change_amount)}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span>Bon</span>
                    <span>{formatRupiah(ws.selectedSaleDetail.payment.bon_amount)}</span>
                  </div>
                </div>

                {ws.selectedSaleDetail.corrections.length > 0 && (
                  <div className="border-t pt-2 space-y-1">
                    <h3 className="text-xs font-semibold uppercase text-muted-foreground">
                      Riwayat Koreksi
                    </h3>
                    {ws.selectedSaleDetail.corrections.map((c) => (
                      <div key={c.id} className="rounded bg-muted/40 p-2 text-xs">
                        <p className="font-medium">
                          {formatWibDateTime(c.corrected_at)} — {c.reason}
                        </p>
                      </div>
                    ))}
                  </div>
                )}

                {ws.selectedSaleDetail.status === "completed" && (
                  <div className="space-y-3 border-t pt-3">
                    {!showCorrectForm ? (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={handleOpenCorrectForm}
                      >
                        Koreksi Transaksi
                      </Button>
                    ) : (
                      <form
                        onSubmit={handleSubmitCorrection}
                        className="space-y-2 rounded-md border p-3"
                      >
                        <h3 className="text-xs font-semibold">
                          Form Koreksi Transaksi (Nilai Sebelum/Sesudah Tercatat)
                        </h3>
                        <div>
                          <label
                            htmlFor="correct-reason"
                            className="block text-xs font-medium"
                          >
                            Alasan Koreksi (Wajib)
                          </label>
                          <input
                            id="correct-reason"
                            type="text"
                            required
                            className="mt-1 w-full rounded-md border bg-background px-2 py-1 text-sm"
                            value={correctReason}
                            onChange={(e) => setCorrectReason(e.target.value)}
                          />
                        </div>
                        <div className="grid grid-cols-3 gap-2">
                          <div>
                            <label
                              htmlFor="correct-qty"
                              className="block text-xs"
                            >
                              Kuantitas Item #1
                            </label>
                            <input
                              id="correct-qty"
                              type="number"
                              step="0.001"
                              min="0.001"
                              className="mt-1 w-full rounded-md border bg-background px-2 py-1 text-sm"
                              value={correctQtyInput}
                              onChange={(e) => setCorrectQtyInput(e.target.value)}
                            />
                          </div>
                          <div>
                            <label
                              htmlFor="correct-cash"
                              className="block text-xs"
                            >
                              Bagian Tunai
                            </label>
                            <input
                              id="correct-cash"
                              type="number"
                              min={0}
                              className="mt-1 w-full rounded-md border bg-background px-2 py-1 text-sm"
                              value={correctCashAmount}
                              onChange={(e) => setCorrectCashAmount(e.target.value)}
                            />
                          </div>
                          <div>
                            <label
                              htmlFor="correct-received"
                              className="block text-xs"
                            >
                              Uang Diterima
                            </label>
                            <input
                              id="correct-received"
                              type="number"
                              min={0}
                              className="mt-1 w-full rounded-md border bg-background px-2 py-1 text-sm"
                              value={correctCashReceived}
                              onChange={(e) => setCorrectCashReceived(e.target.value)}
                            />
                          </div>
                        </div>
                        <div className="flex gap-2">
                          <Button type="submit" size="sm" disabled={ws.isCorrecting}>
                            Simpan Koreksi
                          </Button>
                          <Button
                            type="button"
                            size="sm"
                            variant="outline"
                            onClick={() => setShowCorrectForm(false)}
                          >
                            Batal
                          </Button>
                        </div>
                      </form>
                    )}

                    {/* AC-SAL-016: Pembatalan hanya tersedia untuk Pemilik; tidak ada tombol hapus (CON-04) */}
                    {ws.isOwner && (
                      <form
                        onSubmit={handleSubmitCancel}
                        className="space-y-2 rounded-md border border-destructive/30 p-3"
                      >
                        <label
                          htmlFor="cancel-reason"
                          className="block text-xs font-semibold text-destructive"
                        >
                          Batalkan Transaksi (Khusus Pemilik)
                        </label>
                        <input
                          id="cancel-reason"
                          type="text"
                          placeholder="Tulis alasan pembatalan..."
                          className="w-full rounded-md border bg-background px-2 py-1 text-sm"
                          value={cancelReason}
                          onChange={(e) => setCancelReason(e.target.value)}
                        />
                        <Button
                          type="submit"
                          size="sm"
                          variant="destructive"
                          disabled={ws.isCancelling || !cancelReason.trim()}
                        >
                          {ws.isCancelling ? "Membatalkan..." : "Batalkan Transaksi"}
                        </Button>
                      </form>
                    )}
                  </div>
                )}
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
