package com.tokorumahan.api.users.adapters;

import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.InvalidBootstrapInputException;
import com.tokorumahan.contract.model.AuthLoginPost401Response;
import com.tokorumahan.contract.model.AuthLoginPost401ResponseError;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Penanganan error khusus adapter USR sesuai format standar ADR-0009.
 * Nilai input sensitif seperti PIN tidak pernah disertakan pada respons maupun log (CON-11).
 */
@RestControllerAdvice(assignableTypes = UsersController.class)
public class UsersExceptionHandler {

    @ExceptionHandler(BootstrapAlreadyCompletedException.class)
    public ResponseEntity<AuthLoginPost401Response> handleBootstrapAlreadyCompleted(
            BootstrapAlreadyCompletedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody("BOOTSTRAP_ALREADY_COMPLETED", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidBootstrapInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidBootstrapInput(
            InvalidBootstrapInputException ex) {
        Map<String, Object> details = Map.of("fields", ex.fieldErrors());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), details));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<AuthLoginPost401Response> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            String apiField = toApiFieldName(fieldError.getField());
            fields.putIfAbsent(apiField, toIndonesianMessage(apiField));
        }
        Map<String, Object> details = Map.of("fields", fields);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Data setup awal tidak valid. Periksa kembali masukan Anda.",
                        details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<AuthLoginPost401Response> handleUnreadableMessage(
            HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Format permintaan tidak valid. Periksa kembali data JSON yang dikirim.",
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
            case "fullName" -> "full_name";
            case "initialPin" -> "initial_pin";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "username" ->
                    "Username wajib diisi (3-50 karakter: huruf, angka, titik, garis bawah, atau tanda hubung).";
            case "full_name" -> "Nama lengkap wajib diisi (1-100 karakter).";
            case "initial_pin" -> "PIN awal wajib berupa 4 sampai 8 digit angka.";
            default -> "Nilai tidak valid.";
        };
    }
}
