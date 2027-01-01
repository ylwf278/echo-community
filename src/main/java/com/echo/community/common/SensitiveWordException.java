package com.echo.community.common;

public class SensitiveWordException extends RuntimeException {
    public SensitiveWordException(String message) {
        super(message);
    }
}
