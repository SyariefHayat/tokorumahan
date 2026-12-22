import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { PurchasingPage } from "./PurchasingPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";
const LPG_ID = "00000000-0000-0000-0000-000000000003";

function renderPurchasing() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const router = createMemoryRouter(
    [{ path: "/purchasing", element: <PurchasingPage /> }],
    { initialEntries: ["/purchasing"] },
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
    { id: GALON_ID, code: "GALON", name: "Air Galon", is_active: true },
    { id: LPG_ID, code: "LPG", name: "LPG 3 kg", is_active: true },
  ],
  meta: { page: 1, per_page: 3, total: 3 },
};

beforeEach(() => {
  useAuthStore.getState().clearSession();
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe("REQ-F-INV-002 REQ-F-INV-003 REQ-F-INV-014 REQ-F-INV-015 PurchasingPage", () => {
  it("mengizinkan Pemilik mencatat kulakan dengan satuan karung dan menampilkan riwayat kulakan", async () => {
    const purchases: {
      id: number;
      business_unit_id: string;
      purchase_date: string;
      total_cost: number;
      paid_from_cash: boolean;
      payment_status: string;
      note: string | null;
      items: {
        product_id: number;
        product_name: string;
        quantity_purchased: number;
        unit_name: string;
        factor_to_base: number;
        quantity_base: number;
        line_cost: number;
        unit_cost: number;
        selling_price: number;
        batch_id: number;
        purchase_date: string;
      }[];
      created_by: number;
    }[] = [];

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") return jsonResponse(UNITS_PAYLOAD, 200);
      if (url.startsWith("/api/v1/products")) {
        return jsonResponse(
          {
            data: [
              {
                id: 1,
                business_unit_id: SEMBAKO_ID,
                category_id: 1,
                name: "Beras Ramos",
                base_unit: "kg",
                min_stock: 10,
                current_cost_price: 12000,
                current_selling_price: 14500,
                is_active: true,
                units: [{ unit_name: "karung", factor_to_base: 50 }],
                stock_qty: 0,
                stock_status: "habis",
              },
            ],
            meta: { page: 1, per_page: 100, total: 1 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/stock-purchases") && (!init?.method || init.method === "GET")) {
        return jsonResponse(
          { data: purchases, meta: { page: 1, per_page: 25, total: purchases.length } },
          200,
        );
      }
      if (url === "/api/v1/stock-purchases" && init?.method === "POST") {
        const created = {
          id: 1,
          business_unit_id: SEMBAKO_ID,
          purchase_date: "2026-12-23",
          total_cost: 600000,
          paid_from_cash: false,
          payment_status: "unpaid",
          note: "Agen Pasar",
          items: [
            {
              product_id: 1,
              product_name: "Beras Ramos",
              quantity_purchased: 1,
              unit_name: "karung",
              factor_to_base: 50,
              quantity_base: 50,
              line_cost: 600000,
              unit_cost: 12000,
              selling_price: 15000,
              batch_id: 1,
              purchase_date: "2026-12-23",
            },
          ],
          created_by: 1,
        };
        purchases.push(created);
        return jsonResponse({ data: created }, 201);
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "owner-token",
      user: { id: 1, username: "pemilik", full_name: "Ibu Sari", role: "owner", is_active: true },
    });

    const user = userEvent.setup();
    renderPurchasing();

    expect(await screen.findByText(/Catat Kulakan — Toko Sembako/)).toBeInTheDocument();

    await user.selectOptions(await screen.findByLabelText("Produk *"), "1");
    await user.selectOptions(screen.getByLabelText("Satuan"), "karung");
    await user.type(screen.getByLabelText("Qty *"), "1");
    await user.type(screen.getByLabelText("Total Biaya (Rp) *"), "600000");
    await user.clear(screen.getByLabelText("Harga Jual Batch *"));
    await user.type(screen.getByLabelText("Harga Jual Batch *"), "15000");
    await user.click(screen.getByRole("button", { name: "Simpan Kulakan" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/Kulakan #1 berhasil dicatat/);
    expect(await screen.findByText(/Belum Dibayar/)).toBeInTheDocument();
    expect(screen.getByText(/Batch #1/)).toBeInTheDocument();
  });

  it("memblokir halaman kulakan bagi sesi Kasir tanpa memanggil API kulakan (CON-10)", () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch");
    useAuthStore.getState().setAuthenticated({
      token: "cashier-token",
      user: { id: 2, username: "kasir", full_name: "Mbak Ani", role: "cashier", is_active: true },
    });

    renderPurchasing();

    expect(screen.getByText("Akses Khusus Pemilik")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Simpan Kulakan" })).not.toBeInTheDocument();
    expect(fetchSpy).not.toHaveBeenCalled();
  });
});
