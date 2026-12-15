import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { useNavigate } from "react-router";
import {
  getGetAuthMeQueryKey,
  useGetAuthMe,
  usePostAuthLogin,
  usePostAuthLogout,
  usePostAuthUnlock,
} from "@/shared/api/generated/client/auth/auth";
import {
  loginFormSchema,
  unlockFormSchema,
  type LoginFormValues,
  type UnlockFormValues,
} from "../schemas/auth-form.schema";
import {
  bearerAuthHeaders,
  interpretLoginResponse,
  interpretUnlockResponse,
} from "../services/auth-service";
import { useAuthStore } from "../store/auth-store";

export function useLoginForm() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const deviceId = useAuthStore((state) => state.deviceId);
  const setAuthenticated = useAuthStore((state) => state.setAuthenticated);
  const mutation = usePostAuthLogin();

  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const form = useForm<LoginFormValues>({
    resolver: zodResolver(loginFormSchema),
    defaultValues: {
      username: "",
      pin: "",
    },
  });

  const onSubmit = form.handleSubmit(async (values) => {
    setErrorMessage(null);
    const submittedPin = values.pin;
    form.setValue("pin", "");

    try {
      const response = await mutation.mutateAsync({
        data: {
          username: values.username.trim(),
          pin: submittedPin,
          device_id: deviceId,
          device_label: typeof navigator !== "undefined" ? navigator.userAgent.slice(0, 80) : "web",
        },
      });

      const result = interpretLoginResponse(response);
      if (result.kind === "success") {
        queryClient.removeQueries({ queryKey: getGetAuthMeQueryKey() });
        setAuthenticated({
          token: result.data.token,
          user: result.data.user,
          idleLockSeconds: result.data.idle_lock_seconds,
        });
        void navigate("/", { replace: true });
        return;
      }

      if (result.kind === "validation_error") {
        setErrorMessage(result.message);
        if (result.fieldErrors.username) {
          form.setError("username", { type: "server", message: result.fieldErrors.username });
        }
        if (result.fieldErrors.pin) {
          form.setError("pin", { type: "server", message: result.fieldErrors.pin });
        }
        return;
      }

      setErrorMessage(result.message);
    } catch {
      setErrorMessage("Tidak dapat terhubung ke server. Periksa koneksi lalu coba lagi.");
    }
  });

  return {
    form,
    onSubmit,
    isSubmitting: mutation.isPending,
    errorMessage,
  };
}

export function useUnlockForm() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const token = useAuthStore((state) => state.token);
  const markUnlocked = useAuthStore((state) => state.markUnlocked);
  const clearSession = useAuthStore((state) => state.clearSession);

  const mutation = usePostAuthUnlock({
    fetch: {
      headers: token ? bearerAuthHeaders(token) : undefined,
    },
  });

  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const form = useForm<UnlockFormValues>({
    resolver: zodResolver(unlockFormSchema),
    defaultValues: { pin: "" },
  });

  const onSubmit = form.handleSubmit(async (values) => {
    setErrorMessage(null);
    const submittedPin = values.pin;
    form.setValue("pin", "");

    if (!token) {
      clearSession();
      void navigate("/login", { replace: true });
      return;
    }

    try {
      const response = await mutation.mutateAsync({
        data: { pin: submittedPin },
      });

      const result = interpretUnlockResponse(response);
      if (result.kind === "success") {
        queryClient.removeQueries({ queryKey: getGetAuthMeQueryKey() });
        markUnlocked(result.token);
        void navigate("/", { replace: true });
        return;
      }

      if (result.kind === "session_expired") {
        clearSession();
        void navigate("/login", {
          replace: true,
          state: { authNotice: result.message },
        });
        return;
      }

      if (result.kind === "validation_error" && result.pinError) {
        form.setError("pin", { type: "server", message: result.pinError });
      }

      setErrorMessage(result.message);
    } catch {
      setErrorMessage("Tidak dapat terhubung ke server untuk membuka sesi. Coba lagi.");
    }
  });

  return {
    form,
    onSubmit,
    isSubmitting: mutation.isPending,
    errorMessage,
  };
}

export function useLogoutAction() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const token = useAuthStore((state) => state.token);
  const clearSession = useAuthStore((state) => state.clearSession);

  const mutation = usePostAuthLogout({
    fetch: {
      headers: token ? bearerAuthHeaders(token) : undefined,
    },
  });

  const logout = async () => {
    try {
      if (token) {
        await mutation.mutateAsync();
      }
    } catch {
      // Tetap bersihkan sesi memori klien meski koneksi terputus
    } finally {
      clearSession();
      queryClient.clear();
      void navigate("/login", { replace: true });
    }
  };

  return {
    logout,
    isLoggingOut: mutation.isPending,
  };
}

export function useSessionSyncAndIdleLock() {
  const token = useAuthStore((state) => state.token);
  const locked = useAuthStore((state) => state.locked);
  const idleLockSeconds = useAuthStore((state) => state.idleLockSeconds);
  const markLocked = useAuthStore((state) => state.markLocked);
  const clearSession = useAuthStore((state) => state.clearSession);
  const updateUser = useAuthStore((state) => state.updateUser);

  const meQuery = useGetAuthMe({
    query: {
      enabled: Boolean(token) && !locked,
      retry: false,
      staleTime: 0,
    },
    fetch: {
      headers: token ? bearerAuthHeaders(token) : undefined,
    },
  });

  useEffect(() => {
    const response = meQuery.data;
    if (!response) {
      return;
    }
    if (response.status === 200) {
      updateUser(response.data.data);
      return;
    }
    if (response.status === 423) {
      markLocked();
      return;
    }
    if (response.status === 401) {
      clearSession();
    }
  }, [meQuery.data, updateUser, markLocked, clearSession]);

  useEffect(() => {
    if (!token || locked) {
      return;
    }

    const timeoutMs = idleLockSeconds * 1000;
    let timerId = window.setTimeout(() => {
      markLocked();
    }, timeoutMs);

    const resetTimer = () => {
      window.clearTimeout(timerId);
      timerId = window.setTimeout(() => {
        markLocked();
      }, timeoutMs);
    };

    const events: Array<keyof WindowEventMap> = [
      "pointerdown",
      "keydown",
      "touchstart",
      "scroll",
    ];
    for (const eventName of events) {
      window.addEventListener(eventName, resetTimer, { passive: true });
    }

    return () => {
      window.clearTimeout(timerId);
      for (const eventName of events) {
        window.removeEventListener(eventName, resetTimer);
      }
    };
  }, [token, locked, idleLockSeconds, markLocked]);
}
