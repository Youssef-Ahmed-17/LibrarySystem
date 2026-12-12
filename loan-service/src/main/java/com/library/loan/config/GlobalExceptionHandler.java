package com.library.loan.config;

import feign.FeignException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    record ApiError(int status, String message, Map<String, String> errors) { }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new HashMap<>();
        e.getBindingResult().getFieldErrors()
            .forEach(f -> errors.put(f.getField(), f.getDefaultMessage()));
        return error(400, "Validation failed", errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> badJson(HttpMessageNotReadableException e) {
        return error(400, "Invalid request body", Map.of());
    }

    // business errors thrown from the services (404, 409, ...)
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiError> business(ResponseStatusException e) {
        return error(e.getStatusCode().value(), e.getReason(), Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden(AccessDeniedException e) {
        return error(403, "You are not allowed to do this", Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> database(DataIntegrityViolationException e) {
        return error(409, "Data conflicts with an existing record", Map.of());
    }

    @ExceptionHandler(FeignException.class)
    ResponseEntity<ApiError> otherService(FeignException e) {
        if (e.status() == 404) return error(404, "Member or book not found", Map.of());
        if (e.status() == 409) return error(409, "The book is not available", Map.of());
        return error(503, "Another service is not available, try again", Map.of());
    }

    private ResponseEntity<ApiError> error(int status, String message, Map<String, String> errors) {
        return ResponseEntity.status(status).body(new ApiError(status, message, errors));
    }
}
