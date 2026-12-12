package com.library.member.config;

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

    private ResponseEntity<ApiError> error(int status, String message, Map<String, String> errors) {
        return ResponseEntity.status(status).body(new ApiError(status, message, errors));
    }
}
