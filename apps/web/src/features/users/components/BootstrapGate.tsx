import type { ReactNode } from "react";
import { Navigate } from "react-router";
import { useOwnerBootstrapStatus } from "../hooks/use-owner-bootstrap";

/**
 * Mengarahkan aplikasi ke wizard setup (/setup) ketika akun Pemilik pertama belum dibuat.
 */
export function BootstrapGate({ children }: { children: ReactNode }) {
  const { bootstrapRequired, isLoading } = useOwnerBootstrapStatus();

  if (isLoading) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <p className="text-sm text-muted-foreground">Memeriksa status aplikasi...</p>
      </main>
    );
  }

  if (bootstrapRequired === true) {
    return <Navigate to="/setup" replace />;
  }

  return <>{children}</>;
}
