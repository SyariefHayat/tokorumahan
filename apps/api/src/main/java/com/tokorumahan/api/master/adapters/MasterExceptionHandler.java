package com.tokorumahan.api.master.adapters;

import com.tokorumahan.api.master.BusinessUnitNotFoundException;
import com.tokorumahan.api.master.InvalidCategoryReferenceException;
import com.tokorumahan.api.master.domain.CategoryNotFoundException;
import com.tokorumahan.api.master.domain.DuplicateCategoryException;
import com.tokorumahan.api.master.domain.InvalidMasterInputException;
import com.tokorumahan.api.master.domain.MasterForbiddenException;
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
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Penanganan error adapter MST sesuai format standar ADR-0009. */
@RestControllerAdvice(assignableTypes = MasterController.class)
public class MasterExceptionHandler {

    @ExceptionHandler(MasterForbiddenException.class)
    public ResponseEntity<AuthLoginPost401Response> handleForbidden(MasterForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", ex.getMessage(), null));
    }

    @ExceptionHandler({BusinessUnitNotFoundException.class, CategoryNotFoundException.class})
    public ResponseEntity<AuthLoginPost401Response> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", ex.getMessage(), null));
    }

    @ExceptionHandler(DuplicateCategoryException.class)
    public ResponseEntity<AuthLoginPost401Response> handleDuplicateCategory(DuplicateCategoryException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorBody("DUPLICATE_CATEGORY", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidCategoryReferenceException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidCategoryReference(
            InvalidCategoryReferenceException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("INVALID_CATEGORY_REFERENCE", ex.getMessage(), null));
    }

    @ExceptionHandler(InvalidMasterInputException.class)
    public ResponseEntity<AuthLoginPost401Response> handleInvalidInput(InvalidMasterInputException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody("VALIDATION_ERROR", ex.getMessage(), Map.of("fields", ex.fieldErrors())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<AuthLoginPost401Response> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            String apiField = "businessUnitId".equals(fieldError.getField())
                    ? "business_unit_id"
                    : fieldError.getField();
            fields.putIfAbsent(apiField, toIndonesianMessage(apiField));
        }
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Data master tidak valid. Periksa kembali masukan Anda.",
                        Map.of("fields", fields)));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<AuthLoginPost401Response> handleBadFormat(Exception ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(errorBody(
                        "VALIDATION_ERROR",
                        "Format parameter atau payload tidak valid. Periksa kembali masukan Anda.",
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

    private static String toIndonesianMessage(String apiField) {
        return switch (apiField) {
            case "business_unit_id" -> "Unit usaha wajib dipilih dengan format UUID yang valid.";
            case "name" -> "Nama wajib diisi (1-100 karakter).";
            default -> "Nilai tidak valid.";
        };
    }
}
