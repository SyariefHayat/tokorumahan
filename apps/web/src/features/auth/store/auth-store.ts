import { create } from "zustand";
import type { PostAuthLogin200User } from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";

export type AuthUser = PostAuthLogin200User;

const DEFAULT_IDLE_LOCK_SECONDS = 300;

function generateSessionDeviceId(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return `web-${crypto.randomUUID()}`;
  }
  return `web-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

interface AuthState {
  /** Bearer token hanya disimpan di memori aplikasi (Decision Log #13, CON-11). */
  token: string | null;
  user: AuthUser | null;
  idleLockSeconds: number;
  locked: boolean;
  deviceId: string;
  setAuthenticated: (payload: {
    token: string;
    user: AuthUser;
    idleLockSeconds?: number;
  }) => void;
  updateUser: (user: AuthUser) => void;
  markLocked: () => void;
  markUnlocked: (newToken: string) => void;
  clearSession: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  token: null,
  user: null,
  idleLockSeconds: DEFAULT_IDLE_LOCK_SECONDS,
  locked: false,
  deviceId: generateSessionDeviceId(),
  setAuthenticated: ({ token, user, idleLockSeconds }) =>
    set({
      token,
      user,
      idleLockSeconds:
        idleLockSeconds && idleLockSeconds > 0
          ? idleLockSeconds
          : DEFAULT_IDLE_LOCK_SECONDS,
      locked: false,
    }),
  updateUser: (user) => set({ user }),
  markLocked: () =>
    set((state) => (state.token ? { locked: true } : state)),
  markUnlocked: (newToken) =>
    set({
      token: newToken,
      locked: false,
    }),
  clearSession: () =>
    set({
      token: null,
      user: null,
      locked: false,
      idleLockSeconds: DEFAULT_IDLE_LOCK_SECONDS,
    }),
}));
