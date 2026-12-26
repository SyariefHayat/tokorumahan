package com.tokorumahan.api.credit.adapters;

import com.tokorumahan.api.credit.CreditConflictException;
import com.tokorumahan.api.credit.CustomerNotFoundException;
import com.tokorumahan.api.credit.domain.CreditForbiddenException;
import com.tokorumahan.api.credit.domain.InvalidCreditInputException;
import com.tokorumahan.api.credit.domain.ReceivableNotFoundException;
import com.tokorumahan.api.master.BusinessUnitNotFoundException;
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

/**
 * Penanganan error adapter CRD sesuai ADR-0009.
 * Handler untuk {@link CustomerNotFoundException} dan {@link CreditConflictException} berlaku
 * juga saat dipicu oleh event penjualan bon dari SAL tanpa menciptakan siklus modul.
 */
@RestControllerAdvice
public class CreditExceptionHandler {

    @ExceptionHandler(CreditForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(CreditForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({CustomerNotFoundException.class, ReceivableNotFoundException.class})
    public ResponseEntity<AuthLoginPost401Response> handleCreditNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(CreditConflictException.class)
    public ResponseEntity<AuthLoginPost401Response> handleConflict(CreditConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody(ex.errorCode(), ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidCreditInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidCreditInput(InvalidCreditInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @RestControllerAdvice(assignableTypes = CreditController.class)
    public static class CreditControllerAdvice {

        @ExceptionHandler(BusinessUnitNotFoundException.class)
        public ResponseEntity<AuthLoginPost401Response> handleUnitNotFound(BusinessUnitNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorBody("NOT_FOUND", ex.getMessage(), null));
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
                            "Data pelanggan/piutang tidak valid. Periksa kembali masukan Anda.",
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
                            "Format parameter atau payload pelanggan/piutang tidak valid.",
                            null));
        }
    }

    private static AuthLoginPost401Response errorBody(
            String code, String message, Map<String, Object> details) {
        AuthLoginPost401ResponseError error = new AuthLoginPost401ResponseError(code, message);
        error.setDetails(details);
        return new AuthLoginPost401Response(error);
    }

    private static String toApiFieldName(String javaField) {
        return switch (javaField) {
            case "clientUuid" -> "client_uuid";
            case "businessUnitId" -> "business_unit_id";
            case "customerId" -> "customer_id";
            case "preferredReceivableId" -> "preferred_receivable_id";
            case "isActive" -> "is_active";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "name" -> "Nama pelanggan wajib diisi.";
            case "client_uuid" -> "client_uuid wajib diisi dengan format UUID yang valid.";
            case "customer_id" -> "Pelanggan wajib dipilih.";
            case "amount" -> "Nominal pembayaran bon harus minimal Rp1.";
            default -> "Nilai tidak valid.";
        };
    }
}
