package com.tokorumahan.api.auth.adapters;

import com.tokorumahan.api.auth.domain.InvalidAuthInputException;
import com.tokorumahan.api.auth.domain.InvalidCredentialsException;
import com.tokorumahan.api.auth.domain.SessionLockedException;
import com.tokorumahan.api.auth.domain.TooManyLoginAttemptsException;
import com.tokorumahan.contract.model.AuthLoginPost401Response;
import com.tokorumahan.contract.model.AuthLoginPost401ResponseError;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Penanganan error adapter AUTH sesuai format standar ADR-0009.
 * PIN dan token tidak pernah disertakan pada respons maupun log (CON-11).
 */
@RestControllerAdvice(assignableTypes = AuthController.class)
public class AuthExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(errorBody("UNAUTHENTICATED", ex.getMessage(), null));
    }

    @ExceptionHandler(SessionLockedException.class)
    public ResponseEntity<AuthLoginPost401Response> handleSessionLocked(SessionLockedException ex) {
        return ResponseEntity.status(HttpStatus.LOCKED)
                .body(errorBody("SESSION_LOCKED", ex.getMessage(), null));
    }

    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<AuthLoginPost401Response> handleTooManyAttempts(TooManyLoginAttemptsException ex) {
        Map<String, Object> details = Map.of("retry_after_seconds", ex.retryAfterSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.retryAfterSeconds()))
                .body(errorBody("TOO_MANY_ATTEMPTS", ex.getMessage(), details));
    }

    @ExceptionHandler(InvalidAuthInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidAuthInputException ex) {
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
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Data autentikasi tidak valid. Periksa kembali masukan Anda.",
                        Map.of("fields", fields)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<AuthLoginPost401Response> handleUnreadable(HttpMessageNotReadableException ex) {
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
            case "deviceId" -> "device_id";
            case "deviceLabel" -> "device_label";
            default -> javaField;
        };
    }

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "username" -> "Username wajib diisi.";
            case "pin" -> "PIN wajib berupa 4 sampai 8 digit angka.";
            case "device_id" -> "Identitas perangkat wajib diisi.";
            default -> "Nilai tidak valid.";
        };
    }
}
