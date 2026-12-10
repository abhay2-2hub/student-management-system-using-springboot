package com.sms.exception;

import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;

public record ApiErrorResponse(
        String error,
        String code,
        int status,
        LocalDateTime timestamp,
        String requestId
) {
    public static ApiErrorResponse of(String error, String code, HttpStatus status, String requestId) {
        return new ApiErrorResponse(
                error,
                code,
                status.value(),
                LocalDateTime.now(),
                requestId != null && !requestId.isBlank() ? requestId : "none"
        );
    }
}
