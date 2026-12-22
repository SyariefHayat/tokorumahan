package com.tokorumahan.api.purchasing.adapters;

import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.products.ProductNotFoundException;
import com.tokorumahan.api.purchasing.domain.InvalidPurchaseInputException;
import com.tokorumahan.api.purchasing.domain.PurchaseNotFoundException;
import com.tokorumahan.api.purchasing.domain.PurchasingForbiddenException;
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

/** Penanganan error adapter PUR sesuai format standar ADR-0009. */
@RestControllerAdvice(assignableTypes = PurchasingController.class)
public class PurchasingExceptionHandler {

    @ExceptionHandler(PurchasingForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(PurchasingForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({
        PurchaseNotFoundException.class,
        BusinessUnitNotFoundException.class,
        ProductNotFoundException.class
    })
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidPurchaseInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidPurchaseInputException ex) {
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
                        "Data kulakan tidak valid. Periksa kembali masukan Anda.",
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
                        "Format parameter atau payload kulakan tidak valid. Periksa kembali masukan Anda.",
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
            case "clientUuid" -> "client_uuid";
            case "purchaseDate" -> "purchase_date";
            case "paidFromCash" -> "paid_from_cash";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "business_unit_id" -> "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "purchase_date" -> "Tanggal kulakan wajib diisi (YYYY-MM-DD).";
            case "items" -> "Minimal satu item kulakan wajib diisi.";
            default -> "Nilai tidak valid.";
        };
    }
}
