package com.echo.community.cache;

import com.echo.community.web.dto.PostDetailResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Service
public class PostCacheService {
    private static final String KEY_PREFIX = "post:detail:";
    private static final String LOCK_PREFIX = "lock:rebuild:";

    private final Cache<Long, CacheValue<PostDetailResponse>> localCache;
    private final CacheGateway gateway;
    private final ObjectMapper objectMapper;
    private final long logicalTtlSeconds;
    private final long redisTtlSeconds;

    public PostCacheService(Cache<Long, CacheValue<PostDetailResponse>> localCache,
                             CacheGateway gateway,
                             ObjectMapper objectMapper,
                             @Value("${echo.cache.post.logical-ttl-seconds:60}") long logicalTtlSeconds,
                             @Value("${echo.cache.post.redis-ttl-seconds:300}") long redisTtlSeconds) {
        this.localCache = localCache;
        this.gateway = gateway;
        this.objectMapper = objectMapper;
        this.logicalTtlSeconds = logicalTtlSeconds;
        this.redisTtlSeconds = redisTtlSeconds;
    }

    public Optional<PostDetailResponse> getOrLoad(Long postId, Supplier<Optional<PostDetailResponse>> loader) {
        CacheValue<PostDetailResponse> local = localCache.getIfPresent(postId);
        if (local != null) {
            if (!local.expired(now())) {
                return unwrap(local);
            }
            scheduleRebuild(postId, loader);
            return unwrap(local);
        }

        String key = key(postId);
        CacheValue<String> distributed = safeGet(key);
        if (distributed != null) {
            CacheValue<PostDetailResponse> converted = decode(distributed);
            localCache.put(postId, converted);
            if (!converted.expired(now())) {
                return unwrap(converted);
            }
            scheduleRebuild(postId, loader);
            return unwrap(converted);
        }

        Optional<PostDetailResponse> loaded = loader.get();
        CacheValue<PostDetailResponse> value = new CacheValue<>(loaded.orElse(null), loaded.isEmpty(), expireAt());
        localCache.put(postId, value);
        safePut(key, encode(value), redisTtlSeconds);
        return loaded;
    }

    public void evict(Long postId) {
        localCache.invalidate(postId);
        safeDelete(key(postId));
    }

    private void scheduleRebuild(Long postId, Supplier<Optional<PostDetailResponse>> loader) {
        String lockKey = LOCK_PREFIX + key(postId);
        String token = safeTryLock(lockKey, Math.max(5, logicalTtlSeconds));
        if (token == null) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                Optional<PostDetailResponse> loaded = loader.get();
                CacheValue<PostDetailResponse> value = new CacheValue<>(loaded.orElse(null), loaded.isEmpty(), expireAt());
                localCache.put(postId, value);
                safePut(key(postId), encode(value), redisTtlSeconds);
            } finally {
                safeUnlock(lockKey, token);
            }
        });
    }

    private Optional<PostDetailResponse> unwrap(CacheValue<PostDetailResponse> value) {
        return value.notFound() ? Optional.empty() : Optional.of(value.data());
    }

    private CacheValue<PostDetailResponse> decode(CacheValue<String> value) {
        if (value.notFound()) {
            return new CacheValue<>(null, true, value.logicalExpireAt());
        }
        try {
            return new CacheValue<>(objectMapper.readValue(value.data(), PostDetailResponse.class), false,
                    value.logicalExpireAt());
        } catch (JsonProcessingException ex) {
            return new CacheValue<>(null, true, 0);
        }
    }

    private CacheValue<String> encode(CacheValue<PostDetailResponse> value) {
        if (value.notFound()) {
            return new CacheValue<>(null, true, value.logicalExpireAt());
        }
        try {
            return new CacheValue<>(objectMapper.writeValueAsString(value.data()), false, value.logicalExpireAt());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("cannot serialize post cache", ex);
        }
    }

    private CacheValue<String> safeGet(String key) {
        try {
            return gateway.get(key);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private void safePut(String key, CacheValue<String> value, long ttlSeconds) {
        try {
            gateway.put(key, value, ttlSeconds);
        } catch (RuntimeException ignored) {
            // Cache failure must not break the read path.
        }
    }

    private void safeDelete(String key) {
        try {
            gateway.delete(key);
        } catch (RuntimeException ignored) {
            // The database remains the source of truth.
        }
    }

    private String safeTryLock(String key, long ttlSeconds) {
        try {
            return gateway.tryLock(key, ttlSeconds);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private void safeUnlock(String key, String token) {
        try {
            gateway.unlock(key, token);
        } catch (RuntimeException ignored) {
            // Lock TTL provides the final release safeguard.
        }
    }

    private String key(Long postId) {
        return KEY_PREFIX + postId;
    }

    private long now() {
        return System.currentTimeMillis();
    }

    private long expireAt() {
        return now() + Duration.ofSeconds(logicalTtlSeconds).toMillis();
    }
}
