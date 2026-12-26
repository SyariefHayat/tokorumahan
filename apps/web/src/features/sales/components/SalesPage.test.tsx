import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { SalesPage } from "./SalesPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";

function renderSales() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const router = createMemoryRouter(
    [{ path: "/sales", element: <SalesPage /> }],
    { initialEntries: ["/sales"] },
  );
  return render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

const UNITS_PAYLOAD = {
  data: [
    { id: SEMBAKO_ID, code: "SEMBAKO", name: "Toko Sembako", is_active: true },
  ],
  meta: { page: 1, per_page: 1, total: 1 },
};

beforeEach(() => {
  useAuthStore.getState().clearSession();
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe("REQ-F-SAL-001..020 SalesPage", () => {
  it("meminta pemilihan unit usaha, mendukung keranjang & kembalian, mempertahankan client_uuid saat retry, dan menampilkan ringkasan transaksi", async () => {
    const capturedClientUuids: string[] = [];
    let attempt = 0;

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") return jsonResponse(UNITS_PAYLOAD, 200);
      if (url.startsWith("/api/v1/categories")) {
        return jsonResponse({ data: [], meta: { page: 1, per_page: 25, total: 0 } }, 200);
      }
      if (url.startsWith("/api/v1/products")) {
        return jsonResponse(
          {
            data: [
              {
                id: 1,
                business_unit_id: SEMBAKO_ID,
                category_id: null,
                name: "Beras Ramos",
                base_unit: "kg",
                barcode: "899001",
                sale_price: 14000,
                is_active: true,
              },
            ],
            meta: { page: 1, per_page: 100, total: 1 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/inventory/stock")) {
        return jsonResponse(
          {
            data: [{ product_id: 1, stock_qty: 10, stock_status: "aman" }],
            meta: { page: 1, per_page: 100, total: 1 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/sales") && (!init?.method || init.method === "GET")) {
        return jsonResponse({ data: [], meta: { page: 1, per_page: 25, total: 0 } }, 200);
      }
      if (url === "/api/v1/sales" && init?.method === "POST") {
        const parsed = JSON.parse(String(init.body)) as { client_uuid: string };
        capturedClientUuids.push(parsed.client_uuid);
        attempt += 1;
        if (attempt === 1) {
          throw new TypeError("Network error");
        }
        return jsonResponse(
          {
            data: {
              id: 1,
              sale_number: "SAL-20261227-000001",
              client_uuid: parsed.client_uuid,
              business_unit_id: SEMBAKO_ID,
              sold_at: "2026-12-27T03:00:00Z",
              cashier: { id: 2, name: "Mbak Ani" },
              customer_id: null,
              customer_name: null,
              total_amount: 14000,
              status: "completed",
              items: [
                {
                  product_id: 1,
                  name: "Beras Ramos",
                  quantity: 1,
                  subtotal: 14000,
                  allocations: [
                    {
                      batch_id: 1,
                      quantity: 1,
                      unit_price: 14000,
                      line_total: 14000,
                      unit_cost: null,
                    },
                  ],
                },
              ],
              payment: {
                cash_amount: 14000,
                cash_received: 20000,
                change_amount: 6000,
                bon_amount: 0,
              },
              receivable_id: null,
              stock_review_flagged: false,
              cancellation_reason: null,
              cancelled_by: null,
              cancelled_at: null,
              corrections: [],
            },
          },
          201,
        );
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "cashier-token",
      user: { id: 2, username: "kasir", full_name: "Mbak Ani", role: "cashier", is_active: true },
    });

    const user = userEvent.setup();
    renderSales();

    // AC-SAL-001: harus pilih unit dulu
    expect(
      screen.getByText(/Pilih unit usaha terlebih dahulu/),
    ).toBeInTheDocument();

    await screen.findByRole("option", { name: /Toko Sembako/ });
    await user.selectOptions(
      screen.getByLabelText("Pilih unit usaha"),
      SEMBAKO_ID,
    );

    // Tambah produk ke keranjang
    expect(await screen.findByText("Beras Ramos")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Tambah" }));

    // AC-SAL-011: uang kurang -> tombol konfirmasi nonaktif dan peringatan tampil
    const cashInput = screen.getByLabelText("Uang Tunai Diterima (Rp)");
    await user.clear(cashInput);
    await user.type(cashInput, "10000");
    expect(
      screen.getByText(/Uang tunai yang diterima kurang/),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Konfirmasi & Simpan Penjualan" }),
    ).toBeDisabled();

    // AC-SAL-010: masukkan Rp20.000 -> kembalian Rp6.000
    await user.clear(cashInput);
    await user.type(cashInput, "20000");
    await user.click(
      screen.getByRole("button", { name: "Konfirmasi & Simpan Penjualan" }),
    );

    // Percobaan pertama gagal jaringan -> tidak tampil berhasil, tombol kirim ulang muncul
    expect(await screen.findByRole("alert")).toHaveTextContent(/Gagal mengirim ke server/);
    expect(
      screen.queryByLabelText("Ringkasan transaksi berhasil"),
    ).not.toBeInTheDocument();

    // Retry kedua -> memakai client_uuid yang SAMA persis (CON-08, CON-09)
    await user.click(
      screen.getByRole("button", { name: "Coba Kirim Ulang Transaksi" }),
    );
    expect(
      await screen.findByLabelText("Ringkasan transaksi berhasil"),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", {
        name: /Ringkasan Transaksi: SAL-20261227-000001/,
      }),
    ).toBeInTheDocument();
    expect(capturedClientUuids).toHaveLength(2);
    expect(capturedClientUuids[0]).toBe(capturedClientUuids[1]);
  });

  it("menyembunyikan tombol pembatalan dan harga modal bagi Kasir pada riwayat penjualan (AC-SAL-016, CON-10)", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") return jsonResponse(UNITS_PAYLOAD, 200);
      if (url.startsWith("/api/v1/sales/1")) {
        return jsonResponse(
          {
            data: {
              id: 1,
              sale_number: "SAL-20261227-000001",
              client_uuid: "11111111-1111-1111-1111-111111111111",
              business_unit_id: SEMBAKO_ID,
              sold_at: "2026-12-27T03:00:00Z",
              cashier: { id: 2, name: "Mbak Ani" },
              customer_id: null,
              customer_name: null,
              total_amount: 14000,
              status: "completed",
              items: [
                {
                  product_id: 1,
                  name: "Beras Ramos",
                  quantity: 1,
                  subtotal: 14000,
                  allocations: [
                    {
                      batch_id: 1,
                      quantity: 1,
                      unit_price: 14000,
                      line_total: 14000,
                      unit_cost: null,
                    },
                  ],
                },
              ],
              payment: {
                cash_amount: 14000,
                cash_received: 14000,
                change_amount: 0,
                bon_amount: 0,
              },
              receivable_id: null,
              stock_review_flagged: false,
              cancellation_reason: null,
              cancelled_by: null,
              cancelled_at: null,
              corrections: [],
            },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/sales")) {
        return jsonResponse(
          {
            data: [
              {
                id: 1,
                sale_number: "SAL-20261227-000001",
                business_unit_id: SEMBAKO_ID,
                cashier_id: 2,
                cashier_name: "Mbak Ani",
                customer_id: null,
                customer_name: null,
                sold_at: "2026-12-27T03:00:00Z",
                total_amount: 14000,
                cash_amount: 14000,
                bon_amount: 0,
                status: "completed",
                correction_count: 0,
              },
            ],
            meta: { page: 1, per_page: 25, total: 1 },
          },
          200,
        );
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "cashier-token",
      user: { id: 2, username: "kasir", full_name: "Mbak Ani", role: "cashier", is_active: true },
    });

    const user = userEvent.setup();
    renderSales();

    await user.click(screen.getByRole("button", { name: "Riwayat Penjualan" }));
    await user.click(await screen.findByText("SAL-20261227-000001"));

    expect(await screen.findByText(/Batch #1:/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Koreksi Transaksi" })).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Batalkan Transaksi" }),
    ).not.toBeInTheDocument();
    expect(screen.queryByText(/Modal:/)).not.toBeInTheDocument();
  });
});
