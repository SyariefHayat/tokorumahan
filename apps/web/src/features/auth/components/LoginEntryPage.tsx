import { CheckCircle2, KeyRound } from "lucide-react";
import { useLocation } from "react-router";
import { BootstrapGate } from "@/features/users/components/BootstrapGate";

interface LoginNavigationState {
  bootstrapCompleted?: boolean;
  username?: string;
}

export function LoginEntryPage() {
  const location = useLocation();
  const state = (location.state ?? {}) as LoginNavigationState;

  return (
    <BootstrapGate>
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <section className="w-full max-w-md space-y-4 rounded-xl border bg-card p-6 text-card-foreground shadow-sm">
          <div className="flex items-center gap-3">
            <div className="flex size-10 items-center justify-center rounded-full bg-primary/10 text-primary">
              <KeyRound className="size-5" aria-hidden="true" />
            </div>
            <div>
              <h1 className="text-lg font-semibold">Masuk ke Aplikasi</h1>
              <p className="text-sm text-muted-foreground">
                Autentikasi identitas dan PIN dikelola oleh modul AUTH.
              </p>
            </div>
          </div>

          {state.bootstrapCompleted && (
            <div
              role="status"
              className="flex items-start gap-2 rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900"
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
        </section>
      </main>
    </BootstrapGate>
  );
}
