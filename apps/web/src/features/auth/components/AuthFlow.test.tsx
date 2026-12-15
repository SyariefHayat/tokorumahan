import "@testing-library/jest-dom/vitest";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useAuthStore } from "../store/auth-store";
import { LoginEntryPage } from "./LoginEntryPage";
import { RequireAuth } from "./RequireAuth";
import { UnlockSessionPage } from "./UnlockSessionPage";

function renderAuthApp(initialEntries: string[] = ["/login"]) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
      mutations: { retry: false },
    },
  });

  const router = createMemoryRouter(
    [
      {
        path: "/",
        element: (
          <RequireAuth>
            <div>Dashboard Toko</div>
          </RequireAuth>
        ),
      },
      { path: "/login", element: <LoginEntryPage /> },
      { path: "/unlock", element: <UnlockSessionPage /> },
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

beforeEach(() => {
  useAuthStore.getState().clearSession();
  window.localStorage.clear();
  window.sessionStorage.clear();
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe("REQ-F-USR-002 REQ-F-USR-006 REQ-F-USR-007 REQ-NFR-SEC-01 REQ-NFR-SEC-03 AuthFlow", () => {
  it("melakukan login valid, menyimpan token hanya di memori, dan mendukung logout", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/users/bootstrap/status") {
        return jsonResponse({ data: { bootstrap_required: false } }, 200);
      }
      if (url === "/api/v1/auth/login" && init?.method === "POST") {
        return jsonResponse(
          {
            token: "secret-memory-token-1",
            expires_in: 86400,
            idle_lock_seconds: 300,
            user: {
              id: 1,
              username: "pemilik.toko",
              full_name: "Ibu Sari",
              role: "owner",
              is_active: true,
            },
          },
          200,
        );
      }
      if (url === "/api/v1/auth/me") {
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
          200,
        );
      }
      if (url === "/api/v1/auth/logout" && init?.method === "POST") {
        return new Response(null, { status: 204 });
      }
      return jsonResponse({}, 404);
    });

    const user = userEvent.setup();
    renderAuthApp(["/login"]);

    await screen.findByRole("heading", { name: "Masuk ke Aplikasi" });
    await user.type(screen.getByLabelText("Username"), "pemilik.toko");
    await user.type(screen.getByLabelText("PIN (4–8 digit angka)"), "123456");
    await user.click(screen.getByRole("button", { name: "Masuk" }));

    expect(await screen.findByText("Dashboard Toko")).toBeInTheDocument();
    expect(screen.getByText("Ibu Sari")).toBeInTheDocument();

    // Token hanya disimpan di memori, bukan Web Storage (Decision Log #13, CON-11)
    expect(useAuthStore.getState().token).toBe("secret-memory-token-1");
    expect(window.localStorage.length).toBe(0);
    expect(window.sessionStorage.length).toBe(0);

    await user.click(screen.getByRole("button", { name: "Keluar" }));
    expect(await screen.findByRole("heading", { name: "Masuk ke Aplikasi" })).toBeInTheDocument();
    expect(useAuthStore.getState().token).toBeNull();
  });

  it("menampilkan pesan error Bahasa Indonesia untuk 401 dan 429 pada login", async () => {
    let attempt = 0;
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/users/bootstrap/status") {
        return jsonResponse({ data: { bootstrap_required: false } }, 200);
      }
      if (url === "/api/v1/auth/login" && init?.method === "POST") {
        attempt += 1;
        if (attempt === 1) {
          return jsonResponse(
            { error: { code: "UNAUTHENTICATED", message: "Username atau PIN salah." } },
            401,
          );
        }
        return jsonResponse(
          {
            error: {
              code: "TOO_MANY_ATTEMPTS",
              message: "Terlalu banyak percobaan PIN salah. Silakan coba lagi setelah jeda keamanan berakhir.",
            },
          },
          429,
        );
      }
      return jsonResponse({}, 404);
    });

    const user = userEvent.setup();
    renderAuthApp(["/login"]);

    await screen.findByRole("heading", { name: "Masuk ke Aplikasi" });
    await user.type(screen.getByLabelText("Username"), "pemilik.toko");
    await user.type(screen.getByLabelText("PIN (4–8 digit angka)"), "000000");
    await user.click(screen.getByRole("button", { name: "Masuk" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Username atau PIN salah.");

    await user.type(screen.getByLabelText("PIN (4–8 digit angka)"), "000000");
    await user.click(screen.getByRole("button", { name: "Masuk" }));

    expect(await screen.findByRole("alert")).toHaveTextContent(/Terlalu banyak percobaan PIN salah/i);
  });

  it("mengalihkan ke /unlock saat sesi terkunci (423), menolak PIN salah, dan membuka kembali saat PIN benar", async () => {
    let unlocked = false;
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = typeof input === "string" ? input : input.toString();
      if (url === "/api/v1/auth/me") {
        if (!unlocked) {
          return jsonResponse(
            {
              error: {
                code: "SESSION_LOCKED",
                message: "Sesi terkunci. Masukkan PIN untuk melanjutkan.",
              },
            },
            423,
          );
        }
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
          200,
        );
      }
      if (url === "/api/v1/auth/unlock" && init?.method === "POST") {
        const body = JSON.parse(String(init.body)) as { pin: string };
        if (body.pin === "999999") {
          return jsonResponse(
            { error: { code: "UNAUTHENTICATED", message: "PIN salah. Sesi tetap terkunci." } },
            401,
          );
        }
        unlocked = true;
        return jsonResponse({ token: "rotated-token-2" }, 200);
      }
      return jsonResponse({}, 404);
    });

    useAuthStore.getState().setAuthenticated({
      token: "initial-token-1",
      user: {
        id: 1,
        username: "pemilik.toko",
        full_name: "Ibu Sari",
        role: "owner",
        is_active: true,
      },
      idleLockSeconds: 300,
    });

    const user = userEvent.setup();
    renderAuthApp(["/"]);

    // 423 dari /auth/me mengalihkan ke layar sesi terkunci
    expect(await screen.findByRole("heading", { name: "Sesi Terkunci" })).toBeInTheDocument();

    // PIN salah tidak membuka sesi
    await user.type(screen.getByLabelText("Masukkan PIN untuk Melanjutkan"), "999999");
    await user.click(screen.getByRole("button", { name: "Buka Kunci" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("PIN salah. Sesi tetap terkunci.");
    expect(screen.getByRole("heading", { name: "Sesi Terkunci" })).toBeInTheDocument();

    // PIN benar membuka sesi dan memperbarui token di memori
    await user.type(screen.getByLabelText("Masukkan PIN untuk Melanjutkan"), "123456");
    await user.click(screen.getByRole("button", { name: "Buka Kunci" }));

    expect(await screen.findByText("Dashboard Toko")).toBeInTheDocument();
    expect(useAuthStore.getState().token).toBe("rotated-token-2");
    expect(useAuthStore.getState().locked).toBe(false);
  });
});
