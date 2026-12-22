package com.tokorumahan.api.inventory.adapters;

import com.tokorumahan.api.inventory.domain.InsufficientStockException;
import com.tokorumahan.api.inventory.domain.InvalidInventoryInputException;
import com.tokorumahan.api.inventory.domain.InventoryForbiddenException;
import com.tokorumahan.api.inventory.domain.InventoryNotFoundException;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.products.ProductNotFoundException;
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

/** Penanganan error adapter INV sesuai format standar ADR-0009. */
@RestControllerAdvice(assignableTypes = InventoryController.class)
public class InventoryExceptionHandler {

    @ExceptionHandler(InventoryForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(InventoryForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({
        InventoryNotFoundException.class,
        BusinessUnitNotFoundException.class,
        ProductNotFoundException.class
    })
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInsufficientStock(InsufficientStockException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody("INSUFFICIENT_STOCK", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidInventoryInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidInventoryInputException ex) {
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
                        "Data persediaan tidak valid. Periksa kembali masukan Anda.",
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
                        "Format parameter atau payload persediaan tidak valid. Periksa kembali masukan Anda.",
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
            case "productId" -> "product_id";
            case "batchId" -> "batch_id";
            case "adjustmentType" -> "adjustment_type";
            case "quantityChange" -> "quantity_change";
            case "unitCost" -> "unit_cost";
            case "sellingPrice" -> "selling_price";
            case "plannedQty" -> "planned_qty";
            case "unitLabel" -> "unit_label";
            case "resolutionNote" -> "resolution_note";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "business_unit_id" -> "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "product_id" -> "Produk wajib dipilih.";
            case "adjustment_type" -> "Jenis penyesuaian wajib dipilih (correction, damaged, atau lost).";
            case "quantity_change" -> "Perubahan kuantitas wajib diisi.";
            case "unit_cost" -> "Harga modal tidak boleh negatif.";
            case "reason" -> "Alasan penyesuaian wajib diisi.";
            case "planned_qty" -> "Jumlah rencana kulakan harus lebih besar dari 0.";
            case "resolution_note" -> "Catatan penyelesaian wajib diisi.";
            default -> "Nilai tidak valid.";
        };
    }
}
