import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "@/features/auth/store/auth-store";
import { MasterPage } from "./MasterPage";

const SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
const GALON_ID = "00000000-0000-0000-0000-000000000002";
const LPG_ID = "00000000-0000-0000-0000-000000000003";

function renderMaster() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
      mutations: { retry: false },
    },
  });
  const router = createMemoryRouter(
    [{ path: "/master", element: <MasterPage /> }],
    { initialEntries: ["/master"] },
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

describe("REQ-F-PRD-001 REQ-F-PRD-007 REQ-F-SAL-001 MasterPage", () => {
  it("menampilkan 3 unit usaha dan mengizinkan Pemilik menambah serta menonaktifkan kategori", async () => {
    const categories = [
      { id: 1, business_unit_id: SEMBAKO_ID, name: "Beras", is_active: true },
    ];

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") {
        return jsonResponse(UNITS_PAYLOAD, 200);
      }
      if (url.startsWith("/api/v1/categories") && (!init?.method || init.method === "GET")) {
        return jsonResponse(
          {
            data: categories,
            meta: { page: 1, per_page: 25, total: categories.length },
          },
          200,
        );
      }
      if (url === "/api/v1/categories" && init?.method === "POST") {
        const body = JSON.parse(String(init.body)) as { business_unit_id: string; name: string };
        const created = {
          id: 2,
          business_unit_id: body.business_unit_id,
          name: body.name,
          is_active: true,
        };
        categories.push(created);
        return jsonResponse({ data: created }, 201);
      }
      if (url === "/api/v1/categories/1" && init?.method === "PATCH") {
        categories[0] = { ...categories[0], is_active: false };
        return jsonResponse({ data: categories[0] }, 200);
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "owner-token",
      user: { id: 1, username: "pemilik", full_name: "Ibu Sari", role: "owner", is_active: true },
    });

    const user = userEvent.setup();
    renderMaster();

    expect(await screen.findByText("Toko Sembako")).toBeInTheDocument();
    expect(screen.getByText("Air Galon")).toBeInTheDocument();
    expect(screen.getByText("LPG 3 kg")).toBeInTheDocument();
    expect(await screen.findByText("Beras")).toBeInTheDocument();

    await user.type(screen.getByLabelText("Nama kategori baru"), "Minyak Goreng");
    await user.click(screen.getByRole("button", { name: "Tambah Kategori" }));

    expect(await screen.findByRole("status")).toHaveTextContent(/Minyak Goreng/);
    expect(await screen.findByText("Minyak Goreng")).toBeInTheDocument();

    const deactivateButtons = screen.getAllByRole("button", { name: "Nonaktifkan" });
    await user.click(deactivateButtons[0]);

    expect(await screen.findByRole("status")).toHaveTextContent(/dinonaktifkan/i);
  });

  it("menampilkan mode baca saja bagi Kasir tanpa tombol tulis kategori", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/business-units") {
        return jsonResponse(UNITS_PAYLOAD, 200);
      }
      if (url.startsWith("/api/v1/categories")) {
        return jsonResponse(
          {
            data: [{ id: 1, business_unit_id: SEMBAKO_ID, name: "Beras", is_active: true }],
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

    renderMaster();

    expect(await screen.findByText("Toko Sembako")).toBeInTheDocument();
    expect(await screen.findByText("Beras")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Tambah Kategori" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nonaktifkan" })).not.toBeInTheDocument();
  });
});
