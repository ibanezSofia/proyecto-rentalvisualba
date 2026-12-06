package com.rentalvisualba.shared.error;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ApiException extends ResponseStatusException {
    private final String code;
    private final Map<String, Object> details;

    public ApiException(HttpStatus status, String code, String reason, Map<String, Object> details) {
        super(status, reason);
        this.code = code;
        this.details = details;
    }

    public String code() { return code; }

    public Map<String, Object> details() { return details; }

    public static ApiException conflict(String code, String reason) {
        return new ApiException(HttpStatus.CONFLICT, code, reason, Map.of());
    }

    public static ApiException conflict(String code, String reason, Map<String, Object> details) {
        return new ApiException(HttpStatus.CONFLICT, code, reason, details);
    }
}
