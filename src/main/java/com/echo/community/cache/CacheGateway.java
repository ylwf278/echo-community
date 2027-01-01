package com.echo.community.cache;

public interface CacheGateway {
    CacheValue<String> get(String key);

    void put(String key, CacheValue<String> value, long ttlSeconds);

    void delete(String key);

    String tryLock(String key, long ttlSeconds);

    void unlock(String key, String token);
}
