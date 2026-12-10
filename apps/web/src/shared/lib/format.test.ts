import { describe, expect, it } from "vitest";
import { formatRupiah } from "./format";

describe("REQ-F-AUD-006 formatRupiah", () => {
  it("menampilkan Rupiah tanpa desimal", () => {
    expect(formatRupiah(15000).replace(/\s/g, " ")).toBe("Rp 15.000");
  });
});
