package com.tokorumahan.api.products.adapters;

import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.InvalidCategoryReferenceException;
import com.tokorumahan.api.products.domain.DuplicateProductException;
import com.tokorumahan.api.products.domain.InvalidProductInputException;
import com.tokorumahan.api.products.domain.ProductForbiddenException;
import com.tokorumahan.api.products.domain.ProductNotFoundException;
import com.tokorumahan.contract.model.AuthLoginPost401Response;
import com.tokorumahan.contract.model.AuthLoginPost401ResponseError;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Penanganan error adapter PRD sesuai format standar ADR-0009. */
@RestControllerAdvice(assignableTypes = ProductsController.class)
public class ProductsExceptionHandler {

    @ExceptionHandler(ProductForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(ProductForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({ProductNotFoundException.class, BusinessUnitNotFoundException.class})
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(DuplicateProductException.class)
    public ResponseEntity<AuthLoginPost401Response> handleDuplicateProduct(DuplicateProductException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody("DUPLICATE_PRODUCT", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidCategoryReferenceException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidCategoryReference(
            InvalidCategoryReferenceException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("INVALID_CATEGORY_REFERENCE", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidProductInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidProductInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<AuthLoginPost401Response> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            String apiField = toApiFieldName(fieldError.getField());
            fields.putIfAbsent(apiField, toIndonesianMessage(apiField));
        }
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Data produk tidak valid. Periksa kembali masukan Anda.",
                        Map.of("fields", fields)));
    }

    @ExceptionHandler({
        HandlerMethodValidationException.class,
        ConstraintViolationException.class,
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<AuthLoginPost401Response> handleBadFormat(Exception ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Format parameter atau payload produk tidak valid. Periksa kembali masukan Anda.",
                        null));
    }

    private static AuthLoginPost401Response errorBody(
            String code,
            String message,
            Map<String, Object> details) {
        AuthLoginPost401ResponseError error = new AuthLoginPost401ResponseError(code, message);
        error.setDetails(details);
        return new AuthLoginPost401Response(error);
    }

    private static String toApiFieldName(String javaField) {
        return switch (javaField) {
            case "businessUnitId" -> "business_unit_id";
            case "categoryId" -> "category_id";
            case "baseUnit" -> "base_unit";
            case "minStock" -> "min_stock";
            case "costPrice" -> "cost_price";
            case "sellingPrice" -> "selling_price";
            case "currentCostPrice" -> "current_cost_price";
            case "currentSellingPrice" -> "current_selling_price";
            case "isActive" -> "is_active";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "business_unit_id" -> "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "name" -> "Nama produk wajib diisi (1-150 karakter).";
            case "base_unit" -> "Satuan dasar wajib diisi (1-50 karakter).";
            case "code" -> "Kode produk maksimal 50 karakter.";
            case "barcode" -> "Barcode maksimal 64 karakter.";
            case "min_stock" -> "Stok minimum tidak boleh negatif.";
            case "cost_price", "current_cost_price" -> "Harga modal tidak boleh negatif (bilangan bulat Rupiah).";
            case "selling_price", "current_selling_price" -> "Harga jual wajib diisi dan tidak boleh negatif (bilangan bulat Rupiah).";
            default -> "Nilai tidak valid.";
        };
    }
}
