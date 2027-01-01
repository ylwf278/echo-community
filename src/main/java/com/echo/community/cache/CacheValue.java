package com.echo.community.cache;

public record CacheValue<T>(T data, boolean notFound, long logicalExpireAt) {
    public boolean expired(long now) {
        return logicalExpireAt <= now;
    }
}
