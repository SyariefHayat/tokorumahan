import { Lock, LogOut } from "lucide-react";
import { Navigate } from "react-router";
import { Button } from "@/components/ui/button";
import { useLogoutAction, useUnlockForm } from "../hooks/use-auth";
import { useAuthStore } from "../store/auth-store";

export function UnlockSessionPage() {
  const token = useAuthStore((s) => s.token);
  const locked = useAuthStore((s) => s.locked);
  const user = useAuthStore((s) => s.user);

  const { form, onSubmit, isSubmitting, errorMessage } = useUnlockForm();
  const { logout, isLoggingOut } = useLogoutAction();

  if (!token) {
    return <Navigate to="/login" replace />;
  }

  if (!locked) {
    return <Navigate to="/" replace />;
  }

  const {
    register,
    formState: { errors },
  } = form;

  return (
    <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
      <section
        aria-labelledby="unlock-heading"
        className="w-full max-w-md rounded-xl border bg-card p-6 text-card-foreground shadow-sm"
      >
        <header className="mb-6 space-y-2">
          <div className="flex items-center gap-3">
            <div className="flex size-11 items-center justify-center rounded-full bg-amber-100 text-amber-800">
              <Lock className="size-5" aria-hidden="true" />
            </div>
            <div>
              <h1 id="unlock-heading" className="text-lg font-semibold">
                Sesi Terkunci
              </h1>
              <p className="text-sm text-muted-foreground">
                Sesi dikunci otomatis setelah 5 menit tidak aktif.
              </p>
            </div>
          </div>
          {user && (
            <p className="rounded-lg border bg-muted/40 px-3 py-2 text-sm">
              Akun aktif: <strong className="font-semibold">{user.full_name}</strong> (
              {user.username})
            </p>
          )}
        </header>

        {errorMessage && (
          <div
            role="alert"
            className="mb-4 rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2.5 text-sm text-destructive"
          >
            {errorMessage}
          </div>
        )}

        <form onSubmit={onSubmit} noValidate className="space-y-4">
          <div className="space-y-1.5">
            <label htmlFor="unlock-pin" className="block text-sm font-medium">
              Masukkan PIN untuk Melanjutkan
            </label>
            <input
              id="unlock-pin"
              type="password"
              inputMode="numeric"
              autoComplete="current-password"
              maxLength={8}
              placeholder="Masukkan PIN (4–8 digit)"
              aria-invalid={errors.pin ? "true" : "false"}
              className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              {...register("pin")}
            />
            {errors.pin && (
              <p className="text-xs text-destructive" role="alert">
                {errors.pin.message}
              </p>
            )}
          </div>

          <div className="flex flex-col gap-2">
            <Button
              type="submit"
              size="lg"
              className="w-full"
              disabled={isSubmitting || isLoggingOut}
            >
              {isSubmitting ? "Memverifikasi PIN..." : "Buka Kunci"}
            </Button>
            <Button
              type="button"
              variant="outline"
              size="lg"
              className="w-full"
              disabled={isSubmitting || isLoggingOut}
              onClick={() => void logout()}
            >
              <LogOut className="size-4" aria-hidden="true" />
              {isLoggingOut ? "Keluar..." : "Keluar"}
            </Button>
          </div>
        </form>
      </section>
    </main>
  );
}
