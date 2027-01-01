package com.echo.community.web;

import org.springframework.stereotype.Component;

@Component
public class UserContext {
    public Long currentUserId(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            return 1L;
        }
        try {
            return Long.valueOf(headerValue);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("X-User-Id must be a number");
        }
    }
}
