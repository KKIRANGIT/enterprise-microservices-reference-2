package com.interview.notification.config;

import com.interview.platform.common.api.ApiError;
import com.interview.platform.common.exception.BusinessException;
import com.interview.platform.common.exception.ResourceNotFoundException;
import com.interview.platform.common.logging.CorrelationIdFilter;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;

@Configuration
public class WebSupportConfig {

    @Bean
    public Filter correlationIdFilter() {
        return new CorrelationIdFilter();
    }

    @RestControllerAdvice
    static class GlobalExceptionHandler {

        @ExceptionHandler(ResourceNotFoundException.class)
        ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
            return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, List.of());
        }

        @ExceptionHandler(BusinessException.class)
        ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest request) {
            return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, List.of());
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
            List<String> details = ex.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .toList();
            return build(HttpStatus.BAD_REQUEST, "Validation failed", request, details);
        }

        @ExceptionHandler(ConstraintViolationException.class)
        ResponseEntity<ApiError> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
            List<String> details = ex.getConstraintViolations().stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .toList();
            return build(HttpStatus.BAD_REQUEST, "Constraint violation", request, details);
        }

        @ExceptionHandler(Exception.class)
        ResponseEntity<ApiError> handleGeneric(Exception ex, HttpServletRequest request) {
            return build(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), request, List.of());
        }

        private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request, List<String> details) {
            String correlationId = request.getHeader(CorrelationIdFilter.HEADER_NAME);
            ApiError error = ApiError.of(status.value(), status.getReasonPhrase(), message,
                    request.getRequestURI(), correlationId, details);
            return ResponseEntity.status(status).body(error);
        }
    }
}
