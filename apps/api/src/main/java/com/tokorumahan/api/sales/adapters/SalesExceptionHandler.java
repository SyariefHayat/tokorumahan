package com.tokorumahan.api.sales.adapters;

import com.tokorumahan.api.inventory.InsufficientStockException;
import com.tokorumahan.api.inventory.InvalidInventoryInputException;
import com.tokorumahan.api.inventory.InventoryNotFoundException;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.products.ProductNotFoundException;
import com.tokorumahan.api.sales.domain.InvalidSaleInputException;
import com.tokorumahan.api.sales.domain.SaleConflictException;
import com.tokorumahan.api.sales.domain.SaleNotFoundException;
import com.tokorumahan.api.sales.domain.SalesForbiddenException;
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

/** Penanganan error adapter SAL sesuai format standar ADR-0009. */
@RestControllerAdvice(assignableTypes = SalesController.class)
public class SalesExceptionHandler {

    @ExceptionHandler(SalesForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(SalesForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({
        SaleNotFoundException.class,
        BusinessUnitNotFoundException.class,
        ProductNotFoundException.class,
        InventoryNotFoundException.class
    })
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidSaleInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidSaleInput(InvalidSaleInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @ExceptionHandler(InvalidInventoryInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInventoryInput(InvalidInventoryInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @ExceptionHandler(SaleConflictException.class)
    public ResponseEntity<AuthLoginPost401Response> handleConflict(SaleConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody(ex.errorCode(), ex.getMessage(), null));
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInsufficientStock(InsufficientStockException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody("INSUFFICIENT_STOCK", ex.getMessage(), null));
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
                        "Data penjualan tidak valid. Periksa kembali masukan Anda.",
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
                        "Format parameter atau payload penjualan tidak valid. Periksa kembali masukan Anda.",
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
            case "clientUuid" -> "client_uuid";
            case "businessUnitId" -> "business_unit_id";
            case "payment.cashAmount" -> "payment.cash_amount";
            case "payment.cashReceived" -> "payment.cash_received";
            case "payment.customerId" -> "payment.customer_id";
            case "payment.customerName" -> "payment.customer_name";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "client_uuid" -> "client_uuid wajib diisi dengan format UUID yang valid.";
            case "business_unit_id" -> "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "items" -> "Minimal satu item produk wajib diisi.";
            case "payment" -> "Rincian pembayaran wajib diisi.";
            case "payment.cash_amount" -> "Nominal tunai wajib diisi dan tidak boleh negatif.";
            case "reason" -> "Alasan wajib diisi.";
            default -> "Nilai tidak valid.";
        };
    }
}
