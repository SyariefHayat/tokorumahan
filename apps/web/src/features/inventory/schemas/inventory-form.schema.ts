import { z } from "zod";

export const stockAdjustmentFormSchema = z
  .object({
    product_id: z.string().min(1, "Produk wajib dipilih."),
    batch_id: z.string(),
    adjustment_type: z.enum(["correction", "damaged", "lost"]),
    quantity_change: z
      .string()
      .trim()
      .min(1, "Perubahan kuantitas wajib diisi.")
      .refine((val) => {
        const num = Number(val);
        return Number.isFinite(num) && num !== 0;
      }, "Perubahan kuantitas harus berupa angka dan tidak boleh 0."),
    unit_cost: z
      .string()
      .trim()
      .refine((val) => {
        if (val === "") return true;
        const num = Number(val);
        return Number.isFinite(num) && num >= 0;
      }, "Harga modal per satuan tidak boleh negatif."),
    selling_price: z
      .string()
      .trim()
      .refine((val) => {
        if (val === "") return true;
        const num = Number(val);
        return Number.isInteger(num) && num >= 0;
      }, "Harga jual batch harus bilangan bulat Rupiah minimal 0."),
    reason: z
      .string()
      .trim()
      .min(1, "Alasan penyesuaian wajib diisi.")
      .max(500, "Alasan maksimal 500 karakter."),
  })
  .superRefine((values, ctx) => {
    const qty = Number(values.quantity_change);
    if (!Number.isFinite(qty) || qty === 0) {
      return;
    }
    if (
      (values.adjustment_type === "damaged" || values.adjustment_type === "lost") &&
      qty > 0
    ) {
      ctx.addIssue({
        code: "custom",
        path: ["quantity_change"],
        message: "Barang rusak atau hilang harus memakai nilai negatif (mis. -2).",
      });
    }
    if (values.adjustment_type === "correction" && qty > 0 && values.unit_cost === "") {
      ctx.addIssue({
        code: "custom",
        path: ["unit_cost"],
        message: "Harga modal per satuan wajib diisi saat menambah stok.",
      });
    }
  });

export const shoppingItemFormSchema = z.object({
  product_id: z.string().min(1, "Produk wajib dipilih."),
  planned_qty: z
    .string()
    .trim()
    .min(1, "Jumlah rencana kulakan wajib diisi.")
    .refine((val) => {
      const num = Number(val);
      return Number.isFinite(num) && num > 0;
    }, "Jumlah rencana harus lebih besar dari 0."),
  unit_label: z.string().trim().max(50, "Label satuan maksimal 50 karakter."),
  note: z.string().trim().max(500, "Catatan maksimal 500 karakter."),
});

export type StockAdjustmentFormValues = z.infer<typeof stockAdjustmentFormSchema>;
export type ShoppingItemFormValues = z.infer<typeof shoppingItemFormSchema>;
