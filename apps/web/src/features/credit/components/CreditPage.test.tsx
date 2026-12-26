import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import type { CustomerRecord } from "../services/credit-service";
import { CreditPage } from "./CreditPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";

function renderCredit() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const router = createMemoryRouter(
    [{ path: "/credit", element: <CreditPage /> }],
    { initialEntries: ["/credit"] },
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

describe("REQ-F-CRD-001..012 CreditPage", () => {
  it("mengizinkan Kasir menambah pelanggan global, mencatat pembayaran bon dengan alokasi lintas unit & retry UUID sama, dan menyembunyikan tombol nonaktifkan pelanggan", async () => {
    const customers: CustomerRecord[] = [
      {
        id: 1,
        name: "Bu Rina",
        phone: "08123",
        address: "RT 01",
        note: null,
        is_active: true,
        total_receivable_by_unit: [
          { business_unit_id: SEMBAKO_ID, remaining: 20000 },
          { business_unit_id: GALON_ID, remaining: 15000 },
        ],
      },
    ];
    const paymentUuids: string[] = [];
    let payAttempts = 0;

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
      if (url.startsWith("/api/v1/customers") && (!init?.method || init.method === "GET")) {
        return jsonResponse(
          { data: customers, meta: { page: 1, per_page: 100, total: customers.length } },
          200,
        );
      }
      if (url === "/api/v1/customers" && init?.method === "POST") {
        const created = {
          id: 2,
          name: "Pak Dedi",
          phone: "08999",
          address: null,
          note: null,
          is_active: true,
          total_receivable_by_unit: [],
        };
        customers.push(created);
        return jsonResponse({ data: created }, 201);
      }
      if (url.startsWith("/api/v1/receivables/summary")) {
        return jsonResponse({ data: [], meta: { page: 1, per_page: 50, total: 0 } }, 200);
      }
      if (url.startsWith("/api/v1/receivables")) {
        return jsonResponse(
          {
            data: [
              {
                id: 1,
                business_unit_id: SEMBAKO_ID,
                customer_id: 1,
                customer_name: "Bu Rina",
                sale_id: 1,
                sale_number: "SAL-001",
                original_amount: 20000,
                paid_amount: 0,
                remaining_amount: 20000,
                status: "open",
                created_at: "2026-12-27T01:00:00Z",
                payments: [],
              },
              {
                id: 2,
                business_unit_id: GALON_ID,
                customer_id: 1,
                customer_name: "Bu Rina",
                sale_id: 2,
                sale_number: "SAL-002",
                original_amount: 15000,
                paid_amount: 0,
                remaining_amount: 15000,
                status: "open",
                created_at: "2026-12-27T02:00:00Z",
                payments: [],
              },
            ],
            meta: { page: 1, per_page: 50, total: 2 },
          },
          200,
        );
      }
      if (url.startsWith("/api/v1/receivable-payments") && (!init?.method || init.method === "GET")) {
        return jsonResponse({ data: [], meta: { page: 1, per_page: 25, total: 0 } }, 200);
      }
      if (url === "/api/v1/receivable-payments" && init?.method === "POST") {
        const parsed = JSON.parse(String(init.body)) as { client_uuid: string };
        paymentUuids.push(parsed.client_uuid);
        payAttempts += 1;
        if (payAttempts === 1) {
          throw new TypeError("Network error");
        }
        return jsonResponse(
          {
            data: {
              id: 10,
              client_uuid: parsed.client_uuid,
              business_unit_id: GALON_ID,
              customer_id: 1,
              customer_name: "Bu Rina",
              amount: 25000,
              paid_at: "2026-12-27T04:00:00Z",
              received_by: 2,
              note: null,
              allocations: [
                { receivable_id: 2, business_unit_id: GALON_ID, amount: 15000 },
                { receivable_id: 1, business_unit_id: SEMBAKO_ID, amount: 10000 },
              ],
              unit_breakdown: [
                { business_unit_id: GALON_ID, amount: 15000 },
                { business_unit_id: SEMBAKO_ID, amount: 10000 },
              ],
              remaining_customer_total: 10000,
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
    renderCredit();

    // Direktori pelanggan tampil, tombol Nonaktifkan disembunyikan untuk Kasir
    expect(await screen.findByText(/#1 — Bu Rina/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nonaktifkan" })).not.toBeInTheDocument();

    // Tambah pelanggan baru
    await user.type(screen.getByLabelText("Nama Pelanggan *"), "Pak Dedi");
    await user.click(screen.getByRole("button", { name: "Simpan Pelanggan" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/Pak Dedi/);

    // Pindah ke tab Piutang & Pembayaran Bon
    await user.click(screen.getByRole("button", { name: "Piutang & Pembayaran Bon" }));
    await screen.findByText(/Bon #2 • Bu Rina/);

    await user.selectOptions(screen.getByLabelText("Pelanggan *"), "1");
    await user.selectOptions(screen.getByLabelText("Prioritas Bon yang Dibayar (Opsional)"), "2");
    await user.type(screen.getByLabelText("Nominal Pembayaran (Rp) *"), "25000");

    // Kirim pertama gagal jaringan -> retry kedua memakai client_uuid sama
    await user.click(screen.getByRole("button", { name: "Simpan Pembayaran Bon" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/Gagal mengirim pembayaran/);

    await user.click(screen.getByRole("button", { name: "Coba Kirim Ulang Pembayaran" }));
    expect(await screen.findByRole("status")).toHaveTextContent(/Pembayaran bon #10 berhasil dicatat/);
    expect(paymentUuids).toHaveLength(2);
    expect(paymentUuids[0]).toBe(paymentUuids[1]);
  });
});
