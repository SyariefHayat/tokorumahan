import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { InventoryPage } from "./InventoryPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";
const LPG_ID = "00000000-0000-0000-0000-000000000003";

function renderInventory() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const router = createMemoryRouter(
    [{ path: "/inventory", element: <InventoryPage /> }],
    { initialEntries: ["/inventory"] },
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

describe("REQ-F-INV-001 REQ-F-INV-007 REQ-F-INV-012 REQ-F-INV-015 InventoryPage", () => {
  it("mengizinkan Pemilik melihat batch, mencatat penyesuaian stok, dan mengelola daftar kulakan manual", async () => {
    const stockLevels = [
      {
        product_id: 1,
        business_unit_id: SEMBAKO_ID,
        name: "Beras Ramos",
        base_unit: "kg",
        min_stock: 10,
        stock_qty: 8,
        stock_status: "rendah",
      },
    ];
    const shoppingItems: {
      id: number;
      business_unit_id: string;
      product_id: number;
      product_name: string;
      planned_qty: number;
      unit_label: string | null;
      note: string | null;
      status: string;
    }[] = [];

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") return jsonResponse(UNITS_PAYLOAD, 200);
      if (url.startsWith("/api/v1/inventory/stock")) {
        return jsonResponse({ data: stockLevels, meta: { page: 1, per_page: 100, total: 1 } }, 200);
      }
      if (url.startsWith("/api/v1/inventory/low-stock")) {
        return jsonResponse({ data: stockLevels, meta: { page: 1, per_page: 25, total: 1 } }, 200);
      }
      if (url.startsWith("/api/v1/stock-review-flags")) {
        return jsonResponse({ data: [], meta: { page: 1, per_page: 25, total: 0 } }, 200);
      }
      if (url.startsWith("/api/v1/products/1/batches")) {
        return jsonResponse(
          {
            data: [
              {
                id: 5,
                received_at: "2026-12-22T02:00:00Z",
                initial_qty: 10,
                remaining_qty: 8,
                unit_cost: 12000,
                selling_price: 14500,
                source_type: "purchase",
                is_deficit: false,
              },
            ],
            meta: { page: 1, per_page: 25, total: 1 },
          },
          200,
        );
      }
      if (url === "/api/v1/stock-adjustments" && init?.method === "POST") {
        stockLevels[0] = { ...stockLevels[0], stock_qty: 18, stock_status: "aman" };
        return jsonResponse(
          {
            data: {
              id: 1,
              business_unit_id: SEMBAKO_ID,
              product_id: 1,
              batch_id: 6,
              adjustment_type: "correction",
              quantity_change: 10,
              unit_cost: 12000,
              reason: "Opname pagi",
              adjusted_by: 1,
              adjusted_at: "2026-12-23T05:00:00Z",
            },
          },
          201,
        );
      }
      if (url.startsWith("/api/v1/shopping-list") && (!init?.method || init.method === "GET")) {
        return jsonResponse(
          { data: shoppingItems, meta: { page: 1, per_page: 25, total: shoppingItems.length } },
          200,
        );
      }
      if (url === "/api/v1/shopping-list" && init?.method === "POST") {
        const created = {
          id: 1,
          business_unit_id: SEMBAKO_ID,
          product_id: 1,
          product_name: "Beras Ramos",
          planned_qty: 2,
          unit_label: "karung",
          note: "Agen baru",
          status: "pending",
        };
        shoppingItems.push(created);
        return jsonResponse({ data: created }, 201);
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "owner-token",
      user: { id: 1, username: "pemilik", full_name: "Ibu Sari", role: "owner", is_active: true },
    });

    const user = userEvent.setup();
    renderInventory();

    expect(await screen.findByText("Beras Ramos")).toBeInTheDocument();
    expect(await screen.findByText(/1 produk stok rendah/)).toBeInTheDocument();

    // Lihat batch dengan modal & harga jual per batch
    await user.click(screen.getByRole("button", { name: "Lihat Batch" }));
    expect(await screen.findByText(/Batch #5/)).toBeInTheDocument();

    // Catat penyesuaian stok positif
    await user.click(screen.getByRole("button", { name: "Catat Penyesuaian / Rusak" }));
    await user.selectOptions(screen.getByLabelText("Produk *"), "1");
    await user.type(screen.getByLabelText("Perubahan Kuantitas (satuan dasar) *"), "10");
    await user.type(screen.getByLabelText("Harga Modal / Satuan (wajib bila menambah stok)"), "12000");
    await user.type(screen.getByLabelText("Alasan Penyesuaian *"), "Opname pagi");
    await user.click(screen.getByRole("button", { name: "Simpan Penyesuaian" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/Penyesuaian stok berhasil/i);

    // Tambah item daftar belanja kulakan manual
    await user.click(screen.getByRole("tab", { name: "Daftar Kulakan Manual" }));
    await user.selectOptions(await screen.findByLabelText("Produk *"), "1");
    await user.type(screen.getByLabelText("Jumlah Rencana *"), "2");
    await user.type(screen.getByLabelText("Satuan (opsional)"), "karung");
    await user.click(screen.getByRole("button", { name: "Tambah ke Daftar Kulakan" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/daftar belanja kulakan/i);
  });

  it("menampilkan mode baca stok saja bagi Kasir tanpa tab penyesuaian atau modal batch (CON-10)", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") return jsonResponse(UNITS_PAYLOAD, 200);
      if (url.startsWith("/api/v1/inventory/stock")) {
        return jsonResponse(
          {
            data: [
              {
                product_id: 1,
                business_unit_id: SEMBAKO_ID,
                name: "Beras Ramos",
                base_unit: "kg",
                min_stock: 10,
                stock_qty: 20,
                stock_status: "aman",
              },
            ],
            meta: { page: 1, per_page: 100, total: 1 },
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

    renderInventory();

    expect(await screen.findByText("Beras Ramos")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Catat Penyesuaian / Rusak" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Lihat Batch" })).not.toBeInTheDocument();
    expect(screen.queryByRole("tab", { name: "Daftar Kulakan Manual" })).not.toBeInTheDocument();
  });
});
