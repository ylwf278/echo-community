package com.echo.community.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Component
@Profile("!test")
public class RedisCacheGateway implements CacheGateway {
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public RedisCacheGateway(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Override
    public CacheValue<String> get(String key) {
        String value = redis.opsForValue().get(key);
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.readValue(value, objectMapper.getTypeFactory()
                    .constructParametricType(CacheValue.class, String.class));
        } catch (JsonProcessingException ex) {
            redis.delete(key);
            return null;
        }
    }

    @Override
    public void put(String key, CacheValue<String> value, long ttlSeconds) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value),
                    Duration.ofSeconds(ttlSeconds));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("cannot serialize cache value", ex);
        }
    }

    @Override
    public void delete(String key) {
        redis.delete(key);
    }

    @Override
    public String tryLock(String key, long ttlSeconds) {
        String token = UUID.randomUUID().toString();
        Boolean acquired = redis.opsForValue().setIfAbsent(key, token, Duration.ofSeconds(ttlSeconds));
        return Boolean.TRUE.equals(acquired) ? token : null;
    }

    @Override
    public void unlock(String key, String token) {
        String current = redis.opsForValue().get(key);
        if (token.equals(current)) {
            redis.delete(key);
        }
    }
}
