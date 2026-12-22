import { z } from "zod";

export const purchaseItemRowSchema = z.object({
  product_id: z.string().min(1, "Produk wajib dipilih."),
  unit_name: z.string(),
  quantity_purchased: z
    .string()
    .trim()
    .min(1, "Kuantitas wajib diisi.")
    .refine((val) => {
      const num = Number(val);
      return Number.isFinite(num) && num > 0;
    }, "Kuantitas harus lebih besar dari 0."),
  line_cost: z
    .string()
    .trim()
    .min(1, "Biaya pembelian wajib diisi.")
    .refine((val) => {
      const num = Number(val);
      return Number.isInteger(num) && num >= 0;
    }, "Biaya pembelian harus bilangan bulat Rupiah minimal 0."),
  selling_price: z
    .string()
    .trim()
    .min(1, "Harga jual batch wajib diisi.")
    .refine((val) => {
      const num = Number(val);
      return Number.isInteger(num) && num >= 0;
    }, "Harga jual batch harus bilangan bulat Rupiah minimal 0."),
});

export const purchaseFormSchema = z.object({
  purchase_date: z
    .string()
    .regex(/^\d{4}-\d{2}-\d{2}$/, "Tanggal kulakan wajib diisi (YYYY-MM-DD)."),
  paid_from_cash: z.boolean(),
  note: z.string().trim().max(500, "Catatan maksimal 500 karakter."),
  items: z.array(purchaseItemRowSchema).min(1, "Minimal satu item kulakan harus diisi."),
});

export type PurchaseItemRowValues = z.infer<typeof purchaseItemRowSchema>;
export type PurchaseFormValues = z.infer<typeof purchaseFormSchema>;
