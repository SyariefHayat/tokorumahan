import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { FinancePage } from "./FinancePage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";

function renderFinance() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const router = createMemoryRouter(
    [{ path: "/finance", element: <FinancePage /> }],
    { initialEntries: ["/finance"] },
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

describe("REQ-F-FIN-001..015 FinancePage", () => {
  it("mengizinkan Kasir mencatat pengeluaran operasional dengan retry UUID sama tanpa memanggil API kas Pemilik (CON-10)", async () => {
    const calledUrls: string[] = [];
    const uuids: string[] = [];
    let attempt = 0;

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      calledUrls.push(url);
      if (url === "/api/v1/business-units") {
        return jsonResponse(
          {
            data: [{ id: SEMBAKO_ID, code: "SEMBAKO", name: "Toko Sembako", is_active: true }],
            meta: { page: 1, per_page: 1, total: 1 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/expenses") && (!init?.method || init.method === "GET")) {
        return jsonResponse({ data: [], meta: { page: 1, per_page: 25, total: 0 } }, 200);
      }
      if (url === "/api/v1/expenses" && init?.method === "POST") {
        const body = JSON.parse(String(init.body)) as { client_uuid: string };
        uuids.push(body.client_uuid);
        attempt += 1;
        if (attempt === 1) throw new TypeError("Network error");
        return jsonResponse(
          {
            data: {
              id: 1,
              client_uuid: body.client_uuid,
              business_unit_id: SEMBAKO_ID,
              amount: 15000,
              expense_date: "2026-12-27",
              description: "Beli plastik",
              recorded_by: 2,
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
    renderFinance();

    expect(await screen.findByRole("option", { name: "Toko Sembako" })).toBeInTheDocument();
    // Kasir tidak melihat tab saldo, penarikan, transfer, atau buku kas
    expect(screen.queryByRole("button", { name: "Penarikan Rumah Tangga" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Transfer Antarunit" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Buku Kas" })).not.toBeInTheDocument();
    expect(calledUrls.some((u) => u.includes("/cash/balances"))).toBe(false);

    await user.selectOptions(screen.getByLabelText("Unit Usaha *"), SEMBAKO_ID);
    await user.type(screen.getByLabelText("Nominal (Rp) *"), "15000");
    await user.type(screen.getByLabelText("Keterangan / Alasan *"), "Beli plastik");

    await user.click(screen.getByRole("button", { name: "Simpan Pengeluaran" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/Gagal mengirim pengeluaran/);

    await user.click(screen.getByRole("button", { name: "Coba Kirim Ulang Pengeluaran" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/Pengeluaran operasional #1 berhasil dicatat/);
    expect(uuids).toHaveLength(2);
    expect(uuids[0]).toBe(uuids[1]);
  });

  it("menampilkan saldo kas terpisah per unit dan mengizinkan Pemilik mencatat transfer antarunit", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") {
        return jsonResponse(
          {
            data: [
              { id: SEMBAKO_ID, code: "SEMBAKO", name: "Toko Sembako", is_active: true },
              { id: GALON_ID, code: "GALON", name: "Air Galon", is_active: true },
            ],
            meta: { page: 1, per_page: 2, total: 2 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/cash/balances")) {
        return jsonResponse(
          {
            data: [
              {
                business_unit_id: SEMBAKO_ID,
                business_unit_code: "SEMBAKO",
                business_unit_name: "Toko Sembako",
                opening_balance: 0,
                balance: 100000,
                cash_sales: 100000,
                receivable_payments: 0,
                expenses: 0,
                owner_withdrawals: 0,
                transfers_in: 0,
                transfers_out: 0,
                stock_purchases: 0,
                cash_difference: 0,
              },
              {
                business_unit_id: GALON_ID,
                business_unit_code: "GALON",
                business_unit_name: "Air Galon",
                opening_balance: 0,
                balance: 20000,
                cash_sales: 20000,
                receivable_payments: 0,
                expenses: 0,
                owner_withdrawals: 0,
                transfers_in: 0,
                transfers_out: 0,
                stock_purchases: 0,
                cash_difference: 0,
              },
            ],
            meta: { page: 1, per_page: 2, total: 2 },
          },
          200,
        );
      }
      if (url === "/api/v1/cash-transfers" && init?.method === "POST") {
        return jsonResponse(
          {
            data: {
              id: 5,
              client_uuid: null,
              from_business_unit_id: SEMBAKO_ID,
              to_business_unit_id: GALON_ID,
              amount: 30000,
              transfer_date: "2026-12-27",
              note: "Modal",
              recorded_by: 1,
            },
          },
          201,
        );
      }
      return jsonResponse({ data: [], meta: { page: 1, per_page: 25, total: 0 } }, 200);
    });

    useAuthStore.getState().setAuthenticated({
      token: "owner-token",
      user: { id: 1, username: "pemilik", full_name: "Ibu Sari", role: "owner", is_active: true },
    });

    const user = userEvent.setup();
    renderFinance();

    expect(await screen.findByText(/Toko Sembako \(SEMBAKO\)/)).toBeInTheDocument();
    expect(screen.getByText(/Air Galon \(GALON\)/)).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Transfer Antarunit" }));
    await user.selectOptions(screen.getByLabelText("Dari Unit *"), SEMBAKO_ID);
    await user.selectOptions(screen.getByLabelText("Ke Unit *"), GALON_ID);
    await user.type(screen.getByLabelText("Nominal (Rp) *"), "30000");
    await user.click(screen.getByRole("button", { name: "Simpan Transfer Kas" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/Transfer kas antarunit #5 berhasil dicatat/);
  });
});
