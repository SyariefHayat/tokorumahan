package com.tokorumahan.api.finance.adapters;

import com.tokorumahan.api.finance.domain.FinanceConflictException;
import com.tokorumahan.api.finance.domain.FinanceForbiddenException;
import com.tokorumahan.api.finance.domain.InvalidFinanceInputException;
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

/** Penanganan error adapter FIN sesuai ADR-0009. */
@RestControllerAdvice(assignableTypes = FinanceController.class)
public class FinanceExceptionHandler {

    @ExceptionHandler(FinanceForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(FinanceForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler(BusinessUnitNotFoundException.class)
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(BusinessUnitNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidFinanceInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidFinanceInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @ExceptionHandler(FinanceConflictException.class)
    public ResponseEntity<AuthLoginPost401Response> handleConflict(FinanceConflictException ex) {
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
                        "Data transaksi keuangan tidak valid. Periksa kembali masukan Anda.",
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
                        "Format parameter atau payload keuangan tidak valid.",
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
            case "clientUuid" -> "client_uuid";
            case "businessUnitId" -> "business_unit_id";
            case "fromBusinessUnitId" -> "from_business_unit_id";
            case "toBusinessUnitId" -> "to_business_unit_id";
            case "expenseDate" -> "expense_date";
            case "withdrawalDate" -> "withdrawal_date";
            case "transferDate" -> "transfer_date";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "client_uuid" -> "client_uuid wajib diisi dengan format UUID yang valid.";
            case "business_unit_id", "from_business_unit_id", "to_business_unit_id" ->
                "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "amount" -> "Nominal harus minimal Rp1.";
            case "description" -> "Keterangan wajib diisi.";
            default -> "Nilai tidak valid.";
        };
    }
}
