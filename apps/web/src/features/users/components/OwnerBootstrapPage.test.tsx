import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, describe, expect, it, vi } from "vitest";
import { LoginEntryPage } from "@/features/auth/components/LoginEntryPage";
import { OwnerBootstrapPage } from "./OwnerBootstrapPage";

function renderApp(initialEntries: string[] = ["/setup"]) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
      mutations: { retry: false },
    },
  });

  const router = createMemoryRouter(
    [
      { path: "/setup", element: <OwnerBootstrapPage /> },
      { path: "/login", element: <LoginEntryPage /> },
    ],
    { initialEntries },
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

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe("REQ-F-USR-001 REQ-F-USR-003 REQ-NFR-SEC-01 REQ-NFR-SEC-04 OwnerBootstrapPage", () => {
  it("menampilkan wizard tanpa pilihan role cashier, membuat akun owner, lalu mengarahkan ke /login", async () => {
    let bootstrapped = false;
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/users/bootstrap/status" && (!init?.method || init.method === "GET")) {
        return jsonResponse({ data: { bootstrap_required: !bootstrapped } }, 200);
      }
      if (url === "/api/v1/users/bootstrap" && init?.method === "POST") {
        const parsed = JSON.parse(String(init.body)) as Record<string, unknown>;
        expect(parsed).toEqual({
          username: "pemilik.toko",
          full_name: "Ibu Sari",
          initial_pin: "123456",
        });
        expect(parsed).not.toHaveProperty("role");
        bootstrapped = true;
        return jsonResponse(
          {
            data: {
              id: 1,
              username: "pemilik.toko",
              full_name: "Ibu Sari",
              role: "owner",
              is_active: true,
            },
          },
          201,
        );
      }
      return jsonResponse({}, 404);
    });

    const user = userEvent.setup();
    renderApp(["/setup"]);

    expect(await screen.findByRole("heading", { name: "Setup Awal Akun Pemilik" })).toBeInTheDocument();
    expect(screen.queryByText(/cashier|kasir/i)).not.toBeInTheDocument();

    await user.type(screen.getByLabelText("Username"), "pemilik.toko");
    await user.type(screen.getByLabelText("Nama Lengkap"), "Ibu Sari");
    await user.type(screen.getByLabelText("PIN Awal (4–8 digit angka)"), "123456");
    await user.type(screen.getByLabelText("Konfirmasi PIN Awal"), "123456");
    await user.click(screen.getByRole("button", { name: "Buat Akun Pemilik" }));

    expect(await screen.findByRole("heading", { name: "Setup Awal Berhasil" })).toBeInTheDocument();
    expect(screen.getByText("pemilik.toko")).toBeInTheDocument();
    expect(screen.getByText("Ibu Sari")).toBeInTheDocument();
    expect(screen.queryByText("123456")).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Lanjut ke Halaman Masuk" }));

    expect(await screen.findByRole("heading", { name: "Masuk ke Aplikasi" })).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent(/pemilik\.toko/i);
  });

  it("menutup form setup ketika status bootstrap_required bernilai false", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      jsonResponse({ data: { bootstrap_required: false } }, 200),
    );

    renderApp(["/setup"]);

    expect(await screen.findByRole("heading", { name: "Setup Awal Sudah Selesai" })).toBeInTheDocument();
    expect(screen.queryByLabelText("Username")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Masuk ke Aplikasi" })).toBeInTheDocument();
  });

  it("menangani validasi 422 lalu memungkinkan percobaan ulang, dan menangani konflik 409", async () => {
    let postAttempt = 0;
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/users/bootstrap/status") {
        return jsonResponse({ data: { bootstrap_required: true } }, 200);
      }
      if (url === "/api/v1/users/bootstrap" && init?.method === "POST") {
        postAttempt += 1;
        if (postAttempt === 1) {
          return jsonResponse(
            {
              error: {
                code: "VALIDATION_ERROR",
                message: "Data setup awal tidak valid.",
                details: { fields: { username: "Username tidak valid." } },
              },
            },
            422,
          );
        }
        return jsonResponse(
          {
            error: {
              code: "BOOTSTRAP_ALREADY_COMPLETED",
              message: "Setup awal sudah selesai. Silakan masuk melalui halaman login.",
            },
          },
          409,
        );
      }
      return jsonResponse({}, 404);
    });

    const user = userEvent.setup();
    renderApp(["/setup"]);

    await screen.findByRole("heading", { name: "Setup Awal Akun Pemilik" });
    await user.type(screen.getByLabelText("Username"), "pemilik1");
    await user.type(screen.getByLabelText("Nama Lengkap"), "Ibu Sari");
    await user.type(screen.getByLabelText("PIN Awal (4–8 digit angka)"), "1234");
    await user.type(screen.getByLabelText("Konfirmasi PIN Awal"), "1234");
    await user.click(screen.getByRole("button", { name: "Buat Akun Pemilik" }));

    expect(await screen.findByText("Username tidak valid.")).toBeInTheDocument();

    // Percobaan ulang mendapati 409 (mis. perangkat lain sudah menyelesaikan setup)
    await user.click(screen.getByRole("button", { name: "Buat Akun Pemilik" }));

    expect(await screen.findByRole("heading", { name: "Setup Awal Sudah Selesai" })).toBeInTheDocument();
  });

  it("mengarahkan pengguna dari /login ke /setup ketika bootstrap masih diperlukan", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      jsonResponse({ data: { bootstrap_required: true } }, 200),
    );

    renderApp(["/login"]);

    await waitFor(() => {
      expect(screen.getByRole("heading", { name: "Setup Awal Akun Pemilik" })).toBeInTheDocument();
    });
  });
});
