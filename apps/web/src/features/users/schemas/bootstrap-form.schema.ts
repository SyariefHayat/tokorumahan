import {
  BootstrapOwnerBody,
  bootstrapOwnerBodyFullNameMax,
  bootstrapOwnerBodyFullNameMin,
  bootstrapOwnerBodyInitialPinRegExp,
  bootstrapOwnerBodyUsernameMax,
  bootstrapOwnerBodyUsernameMin,
  bootstrapOwnerBodyUsernameRegExp,
} from "@/shared/api/generated/zod/pengguna/pengguna";
import { z } from "zod";

/**
 * Skema validasi form wizard bootstrap Pemilik pertama.
 * Memanfaatkan aturan dari kontrak OpenAPI hasil generate (BootstrapOwnerBody)
 * ditambah validasi konfirmasi PIN di sisi form.
 */
export const ownerBootstrapFormSchema = z
  .object({
    username: z
      .string()
      .trim()
      .min(
        bootstrapOwnerBodyUsernameMin,
        `Username minimal ${bootstrapOwnerBodyUsernameMin} karakter.`,
      )
      .max(
        bootstrapOwnerBodyUsernameMax,
        `Username maksimal ${bootstrapOwnerBodyUsernameMax} karakter.`,
      )
      .regex(
        bootstrapOwnerBodyUsernameRegExp,
        "Username hanya boleh berisi huruf, angka, titik, garis bawah, atau tanda hubung.",
      ),
    full_name: z
      .string()
      .trim()
      .min(bootstrapOwnerBodyFullNameMin, "Nama lengkap wajib diisi.")
      .max(
        bootstrapOwnerBodyFullNameMax,
        `Nama lengkap maksimal ${bootstrapOwnerBodyFullNameMax} karakter.`,
      ),
    initial_pin: z
      .string()
      .regex(
        bootstrapOwnerBodyInitialPinRegExp,
        "PIN awal harus terdiri dari 4 sampai 8 digit angka.",
      ),
    confirm_pin: z.string().min(1, "Konfirmasi PIN wajib diisi."),
  })
  .refine((data) => data.initial_pin === data.confirm_pin, {
    path: ["confirm_pin"],
    message: "Konfirmasi PIN tidak sama dengan PIN awal.",
  })
  .refine(
    (data) =>
      BootstrapOwnerBody.safeParse({
        username: data.username,
        full_name: data.full_name,
        initial_pin: data.initial_pin,
      }).success,
    {
      path: ["username"],
      message: "Format data setup tidak sesuai kontrak API.",
    },
  );

export type OwnerBootstrapFormValues = z.infer<typeof ownerBootstrapFormSchema>;
