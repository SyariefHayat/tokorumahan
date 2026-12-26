package com.tokorumahan.api.operations.adapters;

import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.operations.domain.DailyOperationNotFoundException;
import com.tokorumahan.api.operations.domain.InvalidOperationsInputException;
import com.tokorumahan.api.operations.domain.OperationsConflictException;
import com.tokorumahan.api.operations.domain.OperationsForbiddenException;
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

/** Penanganan error adapter OPS sesuai ADR-0009. */
@RestControllerAdvice(assignableTypes = OperationsController.class)
public class OperationsExceptionHandler {

    @ExceptionHandler(OperationsForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(OperationsForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({DailyOperationNotFoundException.class, BusinessUnitNotFoundException.class})
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidOperationsInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidOperationsInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @ExceptionHandler(OperationsConflictException.class)
    public ResponseEntity<AuthLoginPost401Response> handleConflict(OperationsConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody(ex.errorCode(), ex.getMessage(), null));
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
                        "Data operasional harian tidak valid. Periksa kembali masukan Anda.",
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
                        "Format parameter atau payload operasional harian tidak valid.",
                        null));
    }

    private static AuthLoginPost401Response errorBody(
            String code, String message, Map<String, Object> details) {
        AuthLoginPost401ResponseError error = new AuthLoginPost401ResponseError(code, message);
        error.setDetails(details);
        return new AuthLoginPost401Response(error);
    }

    private static String toApiFieldName(String javaField) {
        return switch (javaField) {
            case "businessUnitId" -> "business_unit_id";
            case "operationDate" -> "operation_date";
            case "openingBalance" -> "opening_balance";
            case "physicalCash" -> "physical_cash";
            case "differenceReason" -> "difference_reason";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "business_unit_id" -> "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "operation_date" -> "Tanggal operasional wajib diisi dengan format YYYY-MM-DD.";
            case "opening_balance" -> "Saldo awal harus minimal Rp0.";
            case "physical_cash" -> "Kas fisik harus minimal Rp0.";
            case "reason" -> "Alasan wajib diisi.";
            case "difference_reason" -> "Alasan selisih kas terlalu panjang.";
            default -> "Nilai tidak valid.";
        };
    }
}
