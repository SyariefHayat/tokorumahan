import { CheckCircle2, Lock, ShieldCheck, Store } from "lucide-react";
import { useNavigate } from "react-router";
import { Button } from "@/components/ui/button";
import { useOwnerBootstrapWizard } from "../hooks/use-owner-bootstrap";

export function OwnerBootstrapPage() {
  const navigate = useNavigate();
  const {
    form,
    onSubmit,
    isSubmitting,
    isLoadingStatus,
    isStatusError,
    refetchStatus,
    bootstrapRequired,
    createdOwner,
    alreadyCompletedMessage,
    submitError,
  } = useOwnerBootstrapWizard();

  const goToLogin = (username?: string, fromBootstrap = false) => {
    void navigate("/login", {
      replace: true,
      state: fromBootstrap
        ? { bootstrapCompleted: true, username }
        : undefined,
    });
  };

  if (createdOwner) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <section
          aria-labelledby="bootstrap-success-heading"
          className="w-full max-w-md rounded-xl border bg-card p-6 text-card-foreground shadow-sm"
        >
          <div className="mb-4 flex items-center gap-3">
            <div className="flex size-11 items-center justify-center rounded-full bg-emerald-100 text-emerald-700">
              <CheckCircle2 className="size-6" aria-hidden="true" />
            </div>
            <div>
              <h1 id="bootstrap-success-heading" className="text-lg font-semibold">
                Setup Awal Berhasil
              </h1>
              <p className="text-sm text-muted-foreground">
                Akun Pemilik pertama sudah dibuat dan setup ditutup permanen.
              </p>
            </div>
          </div>

          <dl className="mb-6 space-y-2 rounded-lg border bg-muted/30 p-4 text-sm">
            <div className="flex justify-between gap-2">
              <dt className="text-muted-foreground">Username</dt>
              <dd className="font-medium">{createdOwner.username}</dd>
            </div>
            <div className="flex justify-between gap-2">
              <dt className="text-muted-foreground">Nama Lengkap</dt>
              <dd className="font-medium">{createdOwner.full_name}</dd>
            </div>
            <div className="flex justify-between gap-2">
              <dt className="text-muted-foreground">Peran</dt>
              <dd className="font-medium">Pemilik (owner)</dd>
            </div>
          </dl>

          <Button
            type="button"
            className="w-full"
            size="lg"
            onClick={() => goToLogin(createdOwner.username, true)}
          >
            Lanjut ke Halaman Masuk
          </Button>
        </section>
      </main>
    );
  }

  if (isLoadingStatus) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <section className="w-full max-w-md rounded-xl border bg-card p-6 text-center shadow-sm">
          <p className="text-sm text-muted-foreground">
            Memeriksa status setup awal sistem...
          </p>
        </section>
      </main>
    );
  }

  if (isStatusError) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <section className="w-full max-w-md space-y-4 rounded-xl border bg-card p-6 text-center shadow-sm">
          <h1 className="text-lg font-semibold">Gagal Memeriksa Status Setup</h1>
          <p className="text-sm text-muted-foreground">
            Server tidak merespons. Pastikan koneksi dan layanan API aktif, lalu coba lagi.
          </p>
          <Button type="button" onClick={() => void refetchStatus()}>
            Coba Lagi
          </Button>
        </section>
      </main>
    );
  }

  if (bootstrapRequired === false || alreadyCompletedMessage !== null) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
        <section
          aria-labelledby="bootstrap-closed-heading"
          className="w-full max-w-md space-y-4 rounded-xl border bg-card p-6 text-card-foreground shadow-sm"
        >
          <div className="flex items-center gap-3">
            <div className="flex size-11 items-center justify-center rounded-full bg-muted text-foreground">
              <Lock className="size-5" aria-hidden="true" />
            </div>
            <div>
              <h1 id="bootstrap-closed-heading" className="text-lg font-semibold">
                Setup Awal Sudah Selesai
              </h1>
              <p className="text-sm text-muted-foreground">
                {alreadyCompletedMessage ??
                  "Akun Pemilik pertama sudah terdaftar. Silakan masuk melalui halaman login."}
              </p>
            </div>
          </div>

          <Button
            type="button"
            className="w-full"
            size="lg"
            onClick={() => goToLogin()}
          >
            Masuk ke Aplikasi
          </Button>
        </section>
      </main>
    );
  }

  const {
    register,
    formState: { errors },
  } = form;

  return (
    <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
      <section
        aria-labelledby="bootstrap-heading"
        className="w-full max-w-md rounded-xl border bg-card p-6 text-card-foreground shadow-sm"
      >
        <header className="mb-6 space-y-2">
          <div className="flex items-center gap-2 text-primary">
            <Store className="size-5" aria-hidden="true" />
            <span className="text-xs font-semibold uppercase tracking-wide">
              Sistem Manajemen Toko Rumahan
            </span>
          </div>
          <h1 id="bootstrap-heading" className="text-xl font-semibold">
            Setup Awal Akun Pemilik
          </h1>
          <p className="text-sm text-muted-foreground">
            Buat akun Pemilik pertama untuk mulai menggunakan aplikasi. Langkah ini hanya dapat dilakukan satu kali.
          </p>
        </header>

        <div className="mb-5 flex items-center gap-2 rounded-lg border bg-muted/40 px-3 py-2 text-xs text-muted-foreground">
          <ShieldCheck className="size-4 shrink-0 text-primary" aria-hidden="true" />
          <span>
            Peran akun ditetapkan otomatis sebagai{" "}
            <strong className="font-semibold text-foreground">Pemilik (owner)</strong>.
          </span>
        </div>

        {submitError && (
          <div
            role="alert"
            className="mb-4 rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2.5 text-sm text-destructive"
          >
            {submitError}
          </div>
        )}

        <form onSubmit={onSubmit} noValidate className="space-y-4">
          <div className="space-y-1.5">
            <label htmlFor="username" className="block text-sm font-medium">
              Username
            </label>
            <input
              id="username"
              type="text"
              autoComplete="username"
              placeholder="contoh: pemilik.toko"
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
            <label htmlFor="full_name" className="block text-sm font-medium">
              Nama Lengkap
            </label>
            <input
              id="full_name"
              type="text"
              autoComplete="name"
              placeholder="contoh: Ibu Sari"
              aria-invalid={errors.full_name ? "true" : "false"}
              className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              {...register("full_name")}
            />
            {errors.full_name && (
              <p className="text-xs text-destructive" role="alert">
                {errors.full_name.message}
              </p>
            )}
          </div>

          <div className="space-y-1.5">
            <label htmlFor="initial_pin" className="block text-sm font-medium">
              PIN Awal (4–8 digit angka)
            </label>
            <input
              id="initial_pin"
              type="password"
              inputMode="numeric"
              autoComplete="new-password"
              maxLength={8}
              placeholder="Masukkan 4–8 digit PIN"
              aria-invalid={errors.initial_pin ? "true" : "false"}
              className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              {...register("initial_pin")}
            />
            {errors.initial_pin && (
              <p className="text-xs text-destructive" role="alert">
                {errors.initial_pin.message}
              </p>
            )}
          </div>

          <div className="space-y-1.5">
            <label htmlFor="confirm_pin" className="block text-sm font-medium">
              Konfirmasi PIN Awal
            </label>
            <input
              id="confirm_pin"
              type="password"
              inputMode="numeric"
              autoComplete="new-password"
              maxLength={8}
              placeholder="Ulangi PIN awal"
              aria-invalid={errors.confirm_pin ? "true" : "false"}
              className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              {...register("confirm_pin")}
            />
            {errors.confirm_pin && (
              <p className="text-xs text-destructive" role="alert">
                {errors.confirm_pin.message}
              </p>
            )}
          </div>

          <Button
            type="submit"
            size="lg"
            className="w-full"
            disabled={isSubmitting}
          >
            {isSubmitting ? "Menyimpan Akun Pemilik..." : "Buat Akun Pemilik"}
          </Button>
        </form>
      </section>
    </main>
  );
}
