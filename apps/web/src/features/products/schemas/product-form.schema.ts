import { z } from "zod";

export const productUnitRowSchema = z.object({
  unit_name: z
    .string()
    .trim()
    .min(1, "Nama satuan alternatif wajib diisi.")
    .max(50, "Nama satuan maksimal 50 karakter."),
  factor_to_base: z
    .string()
    .trim()
    .min(1, "Faktor konversi wajib diisi.")
    .refine((val) => {
      const num = Number(val);
      return Number.isFinite(num) && num > 0;
    }, "Faktor konversi harus angka lebih besar dari 0."),
});

export const productFormSchema = z
  .object({
    category_id: z.string(),
    code: z.string().trim().max(50, "Kode produk maksimal 50 karakter."),
    barcode: z.string().trim().max(64, "Barcode maksimal 64 karakter."),
    name: z
      .string()
      .trim()
      .min(1, "Nama produk wajib diisi.")
      .max(150, "Nama produk maksimal 150 karakter."),
    base_unit: z
      .string()
      .trim()
      .min(1, "Satuan dasar wajib diisi.")
      .max(50, "Satuan dasar maksimal 50 karakter."),
    min_stock: z
      .string()
      .trim()
      .refine((val) => {
        if (val === "") return true;
        const num = Number(val);
        return Number.isFinite(num) && num >= 0;
      }, "Stok minimum tidak boleh negatif."),
    cost_price: z
      .string()
      .trim()
      .refine((val) => {
        if (val === "") return true;
        const num = Number(val);
        return Number.isInteger(num) && num >= 0;
      }, "Harga modal harus bilangan bulat Rupiah minimal 0."),
    selling_price: z
      .string()
      .trim()
      .min(1, "Harga jual wajib diisi.")
      .refine((val) => {
        const num = Number(val);
        return Number.isInteger(num) && num >= 0;
      }, "Harga jual harus bilangan bulat Rupiah minimal 0."),
    units: z.array(productUnitRowSchema),
  })
  .superRefine((values, ctx) => {
    const baseLower = values.base_unit.trim().toLowerCase();
    const seen = new Set<string>();
    values.units.forEach((unit, idx) => {
      const lower = unit.unit_name.trim().toLowerCase();
      if (lower && lower === baseLower) {
        ctx.addIssue({
          code: "custom",
          path: ["units", idx, "unit_name"],
          message: "Satuan alternatif tidak boleh sama dengan satuan dasar.",
        });
      }
      if (lower && seen.has(lower)) {
        ctx.addIssue({
          code: "custom",
          path: ["units", idx, "unit_name"],
          message: "Nama satuan alternatif tidak boleh duplikat.",
        });
      }
      seen.add(lower);
    });
  });

export type ProductUnitRowValues = z.infer<typeof productUnitRowSchema>;
export type ProductFormValues = z.infer<typeof productFormSchema>;
