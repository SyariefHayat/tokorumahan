import { LogOut, Store } from "lucide-react";
import type { ReactNode } from "react";
import { Link, Navigate } from "react-router";
import { Button } from "@/components/ui/button";
import { BootstrapGate } from "@/features/users/components/BootstrapGate";
import { useLogoutAction, useSessionSyncAndIdleLock } from "../hooks/use-auth";
import { useAuthStore } from "../store/auth-store";

export function RequireAuth({ children }: { children: ReactNode }) {
  const token = useAuthStore((s) => s.token);
  const locked = useAuthStore((s) => s.locked);
  const user = useAuthStore((s) => s.user);
  const { logout, isLoggingOut } = useLogoutAction();

  useSessionSyncAndIdleLock();

  if (!token) {
    return (
      <BootstrapGate>
        <Navigate to="/login" replace />
      </BootstrapGate>
    );
  }

  if (locked) {
    return <Navigate to="/unlock" replace />;
  }

  const roleLabel = user?.role === "owner" ? "Pemilik" : "Kasir";

  return (
    <div className="min-h-screen bg-background">
      <header className="border-b bg-card">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-4 py-3">
          <div className="flex items-center gap-4">
            <Link to="/" className="flex items-center gap-2">
              <Store className="size-5 text-primary" aria-hidden="true" />
              <span className="text-sm font-semibold">Toko Rumahan</span>
            </Link>
            <nav aria-label="Navigasi utama" className="flex items-center gap-3 text-sm">
              <Link to="/" className="text-muted-foreground hover:text-foreground">
                Dashboard
              </Link>
              <Link to="/master" className="text-muted-foreground hover:text-foreground">
                Unit &amp; Kategori
              </Link>
              <Link to="/products" className="text-muted-foreground hover:text-foreground">
                Produk
              </Link>
              <Link to="/inventory" className="text-muted-foreground hover:text-foreground">
                Persediaan
              </Link>
              {user?.role === "owner" && (
                <Link to="/purchasing" className="text-muted-foreground hover:text-foreground">
                  Kulakan
                </Link>
              )}
            </nav>
          </div>
          <div className="flex items-center gap-3">
            {user && (
              <div className="text-right text-xs sm:text-sm">
                <p className="font-medium leading-tight">{user.full_name}</p>
                <p className="text-muted-foreground">{roleLabel}</p>
              </div>
            )}
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={isLoggingOut}
              onClick={() => void logout()}
            >
              <LogOut className="size-4" aria-hidden="true" />
              Keluar
            </Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-5xl p-4">{children}</main>
    </div>
  );
}
