package com.tokorumahan.api.master;

/**
 * Dilempar saat produk/operasi merujuk kategori yang tidak ada, tidak aktif,
 * atau berasal dari unit usaha berbeda (AC-MST-004, CON-02).
 */
public class InvalidCategoryReferenceException extends RuntimeException {

    public InvalidCategoryReferenceException(String message) {
        super(message);
    }
}
