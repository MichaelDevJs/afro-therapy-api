package com.afrotherapy.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        int code,
        Map<String, String> errors,
        String timestamp
) {
    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, message, data, 200, null, Instant.now().toString());
    }

    public static <T> ApiResponse<T> accepted(String message) {
        return new ApiResponse<>(true, message, null, 202, null, Instant.now().toString());
    }

    public static <T> ApiResponse<T> error(String message, int code) {
        return new ApiResponse<>(false, message, null, code, null, Instant.now().toString());
    }

    public static <T> ApiResponse<T> error(String message, int code, Map<String, String> errors) {
        return new ApiResponse<>(false, message, null, code, errors, Instant.now().toString());
    }
}
