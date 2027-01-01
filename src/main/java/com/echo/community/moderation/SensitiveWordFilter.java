package com.echo.community.moderation;

public interface SensitiveWordFilter {
    boolean containsSensitiveWord(String text);
}
