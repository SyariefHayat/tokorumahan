import {
  postAuthLoginBodyPinRegExp,
  postAuthUnlockBodyPinRegExp,
} from "@/shared/api/generated/zod/auth/auth";
import { z } from "zod";

export const loginFormSchema = z.object({
  username: z.string().trim().min(1, "Username wajib diisi."),
  pin: z
    .string()
    .regex(postAuthLoginBodyPinRegExp, "PIN wajib berupa 4 sampai 8 digit angka."),
});

export type LoginFormValues = z.infer<typeof loginFormSchema>;

export const unlockFormSchema = z.object({
  pin: z
    .string()
    .regex(postAuthUnlockBodyPinRegExp, "PIN wajib berupa 4 sampai 8 digit angka."),
});

export type UnlockFormValues = z.infer<typeof unlockFormSchema>;
