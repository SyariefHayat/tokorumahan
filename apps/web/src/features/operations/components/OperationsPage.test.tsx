import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { OperationsPage } from "./OperationsPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";

function renderOperations() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const router = createMemoryRouter(
    [{ path: "/operations", element: <OperationsPage /> }],
    { initialEntries: ["/operations"] },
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

beforeEach(() => {
  useAuthStore.getState().clearSession();
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe("REQ-F-OPS-001..012 OperationsPage", () => {
  it("menampilkan status operasional read-only untuk Kasir tanpa tombol mutasi Pemilik (CON-10)", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") {
        return jsonResponse({
          data: [
            {
              id: SEMBAKO_ID,
              code: "SEMBAKO",
              name: "Toko Sembako",
              is_active: true,
            },
          ],
          meta: { page: 1, per_page: 1, total: 1 },
        });
      }
      if (url.startsWith("/api/v1/daily-operations")) {
        return jsonResponse({
          data: [
            {
              id: 1,
              business_unit_id: SEMBAKO_ID,
              operation_date: "2026-12-27",
              status: "open",
              opening_balance: 200000,
              expected_cash: null,
              physical_cash: null,
              cash_difference: null,
              difference_reason: null,
              note: "Laci pagi",
              opened_by: 1,
              opened_at: "2026-12-27T01:00:00Z",
              closed_by: null,
              closed_at: null,
              corrections: [],
            },
          ],
          meta: { page: 1, per_page: 50, total: 1 },
        });
      }
      throw new Error(`Unexpected fetch: ${url}`);
    });

    useAuthStore.getState().setAuthenticated({
      token: "cashier-token",
      user: {
        id: 2,
        username: "kasir",
        full_name: "Mbak Ani",
        role: "cashier",
        is_active: true,
      },
    });

    renderOperations();

    expect(await screen.findByText("Buka")).toBeInTheDocument();
    expect(
      screen.getByText(/hanya dapat dilakukan oleh Pemilik/i),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Buka Operasional" }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Ringkasan & Tutup Hari" }),
    ).not.toBeInTheDocument();
  });

  it("memungkinkan Pemilik membuka hari, memeriksa ringkasan penutupan, menutup hari dengan selisih beralasan, dan mengoreksi hari tertutup", async () => {
    const user = userEvent.setup();
    const operationsState: Array<Record<string, unknown>> = [];

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      const method = init?.method ?? "GET";

      if (url === "/api/v1/business-units") {
        return jsonResponse({
          data: [
            {
              id: SEMBAKO_ID,
              code: "SEMBAKO",
              name: "Toko Sembako",
              is_active: true,
            },
            {
              id: GALON_ID,
              code: "GALON",
              name: "Air Galon",
              is_active: true,
            },
          ],
          meta: { page: 1, per_page: 2, total: 2 },
        });
      }

      if (url.startsWith("/api/v1/daily-operations?") && method === "GET") {
        return jsonResponse({
          data: operationsState,
          meta: { page: 1, per_page: 50, total: operationsState.length },
        });
      }

      if (url === "/api/v1/daily-operations/open" && method === "POST") {
        const body = JSON.parse(String(init?.body)) as {
          business_unit_id: string;
          operation_date: string;
          opening_balance: number;
          note: string | null;
        };
        const created = {
          id: 1,
          business_unit_id: body.business_unit_id,
          operation_date: body.operation_date,
          status: "open",
          opening_balance: body.opening_balance,
          expected_cash: null,
          physical_cash: null,
          cash_difference: null,
          difference_reason: null,
          note: body.note,
          opened_by: 1,
          opened_at: "2026-12-27T01:00:00Z",
          closed_by: null,
          closed_at: null,
          corrections: [],
        };
        operationsState.splice(0, operationsState.length, created);
        return jsonResponse({ data: created }, 201);
      }

      if (
        url === "/api/v1/daily-operations/1/closing-summary" &&
        method === "GET"
      ) {
        return jsonResponse({
          data: {
            daily_operation_id: 1,
            business_unit_id: SEMBAKO_ID,
            operation_date: "2026-12-27",
            opening_balance: 200000,
            transaction_count: 2,
            total_sales: 50000,
            cash_received: 50000,
            receivable_payments: 0,
            bon_created: 0,
            expenses: 10000,
            owner_withdrawals: 0,
            stock_purchases: 0,
            transfers_net: 0,
            expected_cash: 240000,
            low_or_empty_stock_count: 1,
            pending_sync_count: 0,
          },
        });
      }

      if (url === "/api/v1/daily-operations/1/close" && method === "POST") {
        const body = JSON.parse(String(init?.body)) as {
          physical_cash: number;
          difference_reason: string | null;
        };
        const closed = {
          ...operationsState[0],
          status: "closed",
          expected_cash: 240000,
          physical_cash: body.physical_cash,
          cash_difference: body.physical_cash - 240000,
          difference_reason: body.difference_reason,
          closed_by: 1,
          closed_at: "2026-12-27T13:00:00Z",
        };
        operationsState.splice(0, operationsState.length, closed);
        return jsonResponse({ data: closed }, 200);
      }

      if (
        url === "/api/v1/daily-operations/1/corrections" &&
        method === "POST"
      ) {
        const body = JSON.parse(String(init?.body)) as {
          reason: string;
          physical_cash: number | null;
        };
        const corrected = {
          ...operationsState[0],
          physical_cash: body.physical_cash ?? 240000,
          cash_difference: 0,
          difference_reason: null,
          corrections: [
            {
              id: 1,
              reason: body.reason,
              before_state: "{}",
              after_state: "{}",
              corrected_by: 1,
              corrected_at: "2026-12-27T14:00:00Z",
            },
          ],
        };
        operationsState.splice(0, operationsState.length, corrected);
        return jsonResponse({ data: corrected }, 200);
      }

      throw new Error(`Unexpected fetch: ${method} ${url}`);
    });

    useAuthStore.getState().setAuthenticated({
      token: "owner-token",
      user: {
        id: 1,
        username: "pemilik",
        full_name: "Ibu Sari",
        role: "owner",
        is_active: true,
      },
    });

    renderOperations();

    // Tunggu opsi unit usaha muncul lalu buka hari
    await screen.findAllByRole("option", { name: "Toko Sembako" });
    await user.selectOptions(
      screen.getByLabelText("Unit usaha buka operasional"),
      SEMBAKO_ID,
    );
    const openingInput = screen.getByLabelText("Saldo awal");
    await user.clear(openingInput);
    await user.type(openingInput, "200000");
    await user.click(screen.getByRole("button", { name: "Buka Operasional" }));

    expect(await screen.findByText(/berhasil dibuka/i)).toBeInTheDocument();

    // Buka panel ringkasan & tutup hari dengan selisih -Rp5.000
    await user.click(
      await screen.findByRole("button", { name: "Ringkasan & Tutup Hari" }),
    );
    expect(await screen.findByText("1 produk")).toBeInTheDocument();
    await user.type(screen.getByLabelText("Kas fisik"), "235000");
    await user.type(
      screen.getByLabelText("Alasan selisih kas"),
      "Salah kembalian",
    );
    await user.click(
      screen.getByRole("button", { name: "Konfirmasi Tutup Hari" }),
    );

    expect(await screen.findByText(/berhasil ditutup/i)).toBeInTheDocument();

    // Koreksi hari tertutup
    await user.click(
      await screen.findByRole("button", { name: "Koreksi Penutupan" }),
    );
    const corrPhysical = screen.getByLabelText("Koreksi kas fisik");
    await user.clear(corrPhysical);
    await user.type(corrPhysical, "240000");
    await user.type(
      screen.getByLabelText("Alasan koreksi operasional"),
      "Uang ditemukan di bawah laci",
    );
    await user.click(screen.getByRole("button", { name: "Simpan Koreksi" }));

    expect(
      await screen.findByText(/Uang ditemukan di bawah laci/),
    ).toBeInTheDocument();
  });
});
