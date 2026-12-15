import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import type { BootstrapOwner201Data } from "@/shared/api/generated/client/aPISistemManajemenTokoKeluarga.schemas";
import {
  getGetOwnerBootstrapStatusQueryKey,
  useBootstrapOwner,
  useGetOwnerBootstrapStatus,
} from "@/shared/api/generated/client/pengguna/pengguna";
import {
  ownerBootstrapFormSchema,
  type OwnerBootstrapFormValues,
} from "../schemas/bootstrap-form.schema";
import { interpretBootstrapResponse } from "../services/bootstrap-service";

export function useOwnerBootstrapStatus() {
  const query = useGetOwnerBootstrapStatus({
    query: {
      retry: false,
      staleTime: 0,
    },
  });

  const bootstrapRequired =
    query.data?.status === 200 ? query.data.data.data.bootstrap_required : undefined;

  return {
    bootstrapRequired,
    isLoading: query.isLoading,
    isError: query.isError,
    refetch: query.refetch,
  };
}

export function useOwnerBootstrapWizard() {
  const queryClient = useQueryClient();
  const statusQuery = useOwnerBootstrapStatus();
  const mutation = useBootstrapOwner();

  const [createdOwner, setCreatedOwner] = useState<BootstrapOwner201Data | null>(null);
  const [alreadyCompletedMessage, setAlreadyCompletedMessage] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const form = useForm<OwnerBootstrapFormValues>({
    resolver: zodResolver(ownerBootstrapFormSchema),
    defaultValues: {
      username: "",
      full_name: "",
      initial_pin: "",
      confirm_pin: "",
    },
  });

  const onSubmit = form.handleSubmit(async (values) => {
    setSubmitError(null);

    try {
      const response = await mutation.mutateAsync({
        data: {
          username: values.username.trim(),
          full_name: values.full_name.trim(),
          initial_pin: values.initial_pin,
        },
      });

      const result = interpretBootstrapResponse(response);

      if (result.kind === "success") {
        // Hapus PIN dari state form segera setelah berhasil (CON-11)
        form.reset({
          username: "",
          full_name: "",
          initial_pin: "",
          confirm_pin: "",
        });
        setCreatedOwner(result.user);
        queryClient.setQueryData(getGetOwnerBootstrapStatusQueryKey(), {
          status: 200,
          data: { data: { bootstrap_required: false } },
          headers: new Headers(),
        });
        return;
      }

      if (result.kind === "already_completed") {
        form.setValue("initial_pin", "");
        form.setValue("confirm_pin", "");
        setAlreadyCompletedMessage(result.message);
        queryClient.setQueryData(getGetOwnerBootstrapStatusQueryKey(), {
          status: 200,
          data: { data: { bootstrap_required: false } },
          headers: new Headers(),
        });
        return;
      }

      if (result.kind === "validation_error") {
        setSubmitError(result.message);
        for (const [field, message] of Object.entries(result.fieldErrors)) {
          if (
            (field === "username" || field === "full_name" || field === "initial_pin") &&
            message
          ) {
            form.setError(field, { type: "server", message });
          }
        }
        return;
      }

      setSubmitError(result.message);
    } catch {
      setSubmitError(
        "Tidak dapat terhubung ke server. Periksa koneksi lalu coba lagi.",
      );
    }
  });

  return {
    form,
    onSubmit,
    isSubmitting: mutation.isPending,
    isLoadingStatus: statusQuery.isLoading,
    isStatusError: statusQuery.isError,
    refetchStatus: statusQuery.refetch,
    bootstrapRequired: statusQuery.bootstrapRequired,
    createdOwner,
    alreadyCompletedMessage,
    submitError,
  };
}
