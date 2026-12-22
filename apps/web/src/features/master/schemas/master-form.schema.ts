import {
  createCategoryBodyNameMax,
  createCategoryBodyNameMin,
  updateCategoryBodyNameMax,
  updateCategoryBodyNameMin,
} from "@/shared/api/generated/zod/master/master";
import { z } from "zod";

export const createCategoryFormSchema = z.object({
  name: z
    .string()
    .trim()
    .min(createCategoryBodyNameMin, "Nama kategori wajib diisi.")
    .max(
      createCategoryBodyNameMax,
      `Nama kategori maksimal ${createCategoryBodyNameMax} karakter.`,
    ),
});

export type CreateCategoryFormValues = z.infer<typeof createCategoryFormSchema>;

export const renameCategoryFormSchema = z.object({
  name: z
    .string()
    .trim()
    .min(updateCategoryBodyNameMin, "Nama kategori wajib diisi.")
    .max(
      updateCategoryBodyNameMax,
      `Nama kategori maksimal ${updateCategoryBodyNameMax} karakter.`,
    ),
});

export type RenameCategoryFormValues = z.infer<typeof renameCategoryFormSchema>;
