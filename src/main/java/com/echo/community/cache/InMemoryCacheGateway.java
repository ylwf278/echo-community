package com.echo.community.cache;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("test")
public class InMemoryCacheGateway implements CacheGateway {
    private final Map<String, CacheValue<String>> values = new ConcurrentHashMap<>();
    private final Map<String, String> locks = new ConcurrentHashMap<>();

    @Override
    public CacheValue<String> get(String key) {
        return values.get(key);
    }

    @Override
    public void put(String key, CacheValue<String> value, long ttlSeconds) {
        values.put(key, value);
    }

    @Override
    public void delete(String key) {
        values.remove(key);
    }

    @Override
    public String tryLock(String key, long ttlSeconds) {
        String token = UUID.randomUUID().toString();
        return locks.putIfAbsent(key, token) == null ? token : null;
    }

    @Override
    public void unlock(String key, String token) {
        locks.remove(key, token);
    }
}
