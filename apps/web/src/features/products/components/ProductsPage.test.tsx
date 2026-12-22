import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { ProductsPage } from "./ProductsPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";
const LPG_ID = "00000000-0000-0000-0000-000000000003";

function renderProducts() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
      mutations: { retry: false },
    },
  });
  const router = createMemoryRouter(
    [{ path: "/products", element: <ProductsPage /> }],
    { initialEntries: ["/products"] },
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

const CATEGORIES_PAYLOAD = {
  data: [{ id: 1, business_unit_id: SEMBAKO_ID, name: "Beras", is_active: true }],
  meta: { page: 1, per_page: 25, total: 1 },
};

beforeEach(() => {
  useAuthStore.getState().clearSession();
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe("REQ-F-PRD-001 REQ-F-PRD-004 REQ-F-PRD-008 REQ-F-PRD-010 ProductsPage", () => {
  it("mengizinkan Pemilik menambah produk dengan satuan konversi, melihat riwayat harga, dan menonaktifkan tanpa hapus", async () => {
    const products: {
      id: number;
      business_unit_id: string;
      category_id: number | null;
      code: string | null;
      barcode: string | null;
      name: string;
      base_unit: string;
      min_stock: number;
      current_cost_price: number;
      current_selling_price: number;
      is_active: boolean;
      units: { unit_name: string; factor_to_base: number }[];
      stock_qty: number;
      stock_status: string;
    }[] = [
      {
        id: 1,
        business_unit_id: SEMBAKO_ID,
        category_id: 1,
        code: "BRS-01",
        barcode: "8991234567890",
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
    ];

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") {
        return jsonResponse(UNITS_PAYLOAD, 200);
      }
      if (url.startsWith("/api/v1/categories")) {
        return jsonResponse(CATEGORIES_PAYLOAD, 200);
      }
      if (url.startsWith("/api/v1/products/1/price-history")) {
        return jsonResponse(
          {
            data: [
              {
                old_cost_price: 11500,
                new_cost_price: 12000,
                old_selling_price: 14000,
                new_selling_price: 14500,
                changed_by: 1,
                changed_at: "2026-12-23T04:00:00Z",
              },
            ],
            meta: { page: 1, per_page: 25, total: 1 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/products") && (!init?.method || init.method === "GET")) {
        return jsonResponse(
          { data: products, meta: { page: 1, per_page: 50, total: products.length } },
          200,
        );
      }
      if (url === "/api/v1/products" && init?.method === "POST") {
        const body = JSON.parse(String(init.body)) as {
          business_unit_id: string;
          name: string;
          base_unit: string;
          cost_price?: number;
          selling_price: number;
          units?: { unit_name: string; factor_to_base: number }[];
        };
        const created = {
          id: 2,
          business_unit_id: body.business_unit_id,
          category_id: 1,
          code: null,
          barcode: null,
          name: body.name,
          base_unit: body.base_unit,
          min_stock: 0,
          current_cost_price: body.cost_price ?? 0,
          current_selling_price: body.selling_price,
          is_active: true,
          units: body.units ?? [],
          stock_qty: 0,
          stock_status: "habis",
        };
        products.push(created);
        return jsonResponse({ data: created }, 201);
      }
      if (url === "/api/v1/products/1" && init?.method === "PATCH") {
        products[0] = { ...products[0], is_active: false };
        return jsonResponse({ data: products[0] }, 200);
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "owner-token",
      user: { id: 1, username: "pemilik", full_name: "Ibu Sari", role: "owner", is_active: true },
    });

    const user = userEvent.setup();
    renderProducts();

    expect(await screen.findByText("Beras Ramos")).toBeInTheDocument();
    expect(screen.getByText(/1 karung = 50 kg/)).toBeInTheDocument();
    expect(screen.getByText(/Harga Modal:/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^Hapus$/i })).not.toBeInTheDocument();

    // Lihat riwayat harga (Owner only, waktu tampil WIB)
    await user.click(screen.getByRole("button", { name: "Riwayat Harga" }));
    expect(await screen.findByText(/Riwayat Perubahan Harga — Beras Ramos/)).toBeInTheDocument();
    expect(await screen.findByText(/WIB/)).toBeInTheDocument();

    // Tambah produk baru
    await user.click(screen.getByRole("button", { name: "Tambah Produk" }));
    await user.type(screen.getByLabelText("Nama Produk *"), "Gula Pasir 1kg");
    await user.type(screen.getByLabelText("Satuan Dasar *"), "kg");
    await user.clear(screen.getByLabelText("Harga Modal (Rp)"));
    await user.type(screen.getByLabelText("Harga Modal (Rp)"), "14000");
    await user.type(screen.getByLabelText("Harga Jual (Rp) *"), "16500");
    await user.click(screen.getByRole("button", { name: "Simpan Produk" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/Gula Pasir 1kg/);
    expect(await screen.findByText("Gula Pasir 1kg")).toBeInTheDocument();

    // Nonaktifkan produk pertama (CON-04)
    const deactivateButtons = screen.getAllByRole("button", { name: "Nonaktifkan" });
    await user.click(deactivateButtons[0]);
    expect(await screen.findByRole("status")).toHaveTextContent(/dinonaktifkan/i);
  });

  it("menyembunyikan harga modal dan tombol tulis pada sesi Kasir (CON-10)", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") {
        return jsonResponse(UNITS_PAYLOAD, 200);
      }
      if (url.startsWith("/api/v1/categories")) {
        return jsonResponse(CATEGORIES_PAYLOAD, 200);
      }
      if (url.startsWith("/api/v1/products")) {
        return jsonResponse(
          {
            data: [
              {
                id: 1,
                business_unit_id: SEMBAKO_ID,
                category_id: 1,
                code: "BRS-01",
                barcode: "8991234567890",
                name: "Beras Ramos",
                base_unit: "kg",
                sale_price: 14500,
                stock_qty: 0,
                stock_status: "habis",
                is_active: true,
              },
            ],
            meta: { page: 1, per_page: 50, total: 1 },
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

    renderProducts();

    expect(await screen.findByText("Beras Ramos")).toBeInTheDocument();
    expect(screen.getByText(/Harga Jual:/)).toBeInTheDocument();
    expect(screen.queryByText(/Harga Modal:/)).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Tambah Produk" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Riwayat Harga" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nonaktifkan" })).not.toBeInTheDocument();
  });
});
