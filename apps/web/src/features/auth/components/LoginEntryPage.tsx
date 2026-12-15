import { CheckCircle2, KeyRound, Store } from "lucide-react";
import { Navigate, useLocation } from "react-router";
import { Button } from "@/components/ui/button";
import { BootstrapGate } from "@/features/users/components/BootstrapGate";
import { useLoginForm } from "../hooks/use-auth";
import { useAuthStore } from "../store/auth-store";

interface LoginNavigationState {
  bootstrapCompleted?: boolean;
  username?: string;
  authNotice?: string;
}

export function LoginEntryPage() {
  const location = useLocation();
  const state = (location.state ?? {}) as LoginNavigationState;
  const token = useAuthStore((s) => s.token);
  const locked = useAuthStore((s) => s.locked);

  const { form, onSubmit, isSubmitting, errorMessage } = useLoginForm();

  if (token) {
    return <Navigate to={locked ? "/unlock" : "/"} replace />;
  }

  const {
    register,
    formState: { errors },
  } = form;

  return (
    <BootstrapGate>
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <section
          aria-labelledby="login-heading"
          className="w-full max-w-md rounded-xl border bg-card p-6 text-card-foreground shadow-sm"
        >
          <header className="mb-6 space-y-2">
            <div className="flex items-center gap-2 text-primary">
              <Store className="size-5" aria-hidden="true" />
              <span className="text-xs font-semibold uppercase tracking-wide">
                Sistem Manajemen Toko Rumahan
              </span>
            </div>
            <div className="flex items-center gap-2.5">
              <KeyRound className="size-5 text-primary" aria-hidden="true" />
              <h1 id="login-heading" className="text-xl font-semibold">
                Masuk ke Aplikasi
              </h1>
            </div>
            <p className="text-sm text-muted-foreground">
              Masukkan username dan PIN pribadi Anda untuk memulai sesi.
            </p>
          </header>

          {state.bootstrapCompleted && (
            <div
              role="status"
              className="mb-4 flex items-start gap-2 rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900"
            >
              <CheckCircle2 className="mt-0.5 size-4 shrink-0 text-emerald-700" aria-hidden="true" />
              <p>
                Setup akun Pemilik{" "}
                {state.username ? (
                  <strong className="font-semibold">{state.username}</strong>
                ) : null}{" "}
                berhasil. Silakan masuk dengan username dan PIN yang baru dibuat.
              </p>
            </div>
          )}

          {state.authNotice && (
            <div
              role="status"
              className="mb-4 rounded-lg border bg-muted/50 px-3 py-2.5 text-sm text-foreground"
            >
              {state.authNotice}
            </div>
          )}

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
              <label htmlFor="login-username" className="block text-sm font-medium">
                Username
              </label>
              <input
                id="login-username"
                type="text"
                autoComplete="username"
                defaultValue={state.username ?? ""}
                placeholder="Masukkan username"
                aria-invalid={errors.username ? "true" : "false"}
                className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
                {...register("username")}
              />
              {errors.username && (
                <p className="text-xs text-destructive" role="alert">
                  {errors.username.message}
                </p>
              )}
            </div>

            <div className="space-y-1.5">
              <label htmlFor="login-pin" className="block text-sm font-medium">
                PIN (4–8 digit angka)
              </label>
              <input
                id="login-pin"
                type="password"
                inputMode="numeric"
                autoComplete="current-password"
                maxLength={8}
                placeholder="Masukkan PIN"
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

            <Button
              type="submit"
              size="lg"
              className="w-full"
              disabled={isSubmitting}
            >
              {isSubmitting ? "Memeriksa Kredensial..." : "Masuk"}
            </Button>
          </form>
        </section>
      </main>
    </BootstrapGate>
  );
}
