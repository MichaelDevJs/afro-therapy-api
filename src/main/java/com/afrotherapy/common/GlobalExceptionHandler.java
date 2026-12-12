package com.afrotherapy.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );
        String message = errors.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .reduce((left, right) -> left + ", " + right)
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(ApiResponse.error(message, 400, errors));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        log.warn("Unreadable request");
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "The request could not be read. Check the form and try again.",
                400
        ));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApi(ApiException ex) {
        ApiResponse<Void> body = ex.getErrors() == null || ex.getErrors().isEmpty()
                ? ApiResponse.error(ex.getMessage(), ex.getStatus())
                : ApiResponse.error(ex.getMessage(), ex.getStatus(), ex.getErrors());
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler({MaxUploadSizeExceededException.class, MultipartException.class})
    public ResponseEntity<ApiResponse<Void>> handleUpload(Exception ex) {
        log.warn("Brand or form upload rejected");
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "Each image must be 5 MB or smaller. Use PNG, JPEG or WebP.",
                400
        ));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissing(NoResourceFoundException ex) {
        return ResponseEntity.status(404).body(ApiResponse.error("Resource not found", 404));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unhandled API error", ex);
        return ResponseEntity.internalServerError().body(ApiResponse.error(
                "Something went wrong. Please try again.",
                500
        ));
    }
}
