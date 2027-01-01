package com.echo.community.cache;

import com.echo.community.web.dto.PostDetailResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import redis.embedded.RedisServer;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real-Redis evidence for claim.echo.multilevel_cache (L2_ prototype).
 *
 * Boots a real redis-server (embedded-redis bundles the native Windows binary, runs on 127.0.0.1:6379)
 * and drives the production RedisCacheGateway (spring-data-redis/Lettuce) over the real network protocol,
 * exercising: logical expiration + stale-while-revalidate, single-mutex rebuild, and null-value caching.
 * No in-memory substitutes, no H2, no mocks.
 */
class RealRedisCacheIntegrationTest {

    private static RedisServer redisServer;
    private static LettuceConnectionFactory factory;
    private static StringRedisTemplate redis;
    private static RedisCacheGateway gateway;
    private static ObjectMapper objectMapper;

    @BeforeAll
    static void start() throws IOException {
        redisServer = RedisServer.builder()
                .port(6379)
                .setting("bind 127.0.0.1")
                .setting("maxmemory 128M")
                .build();
        redisServer.start();

        factory = new LettuceConnectionFactory("127.0.0.1", 6379);
        factory.afterPropertiesSet();
        redis = new StringRedisTemplate(factory);
        redis.afterPropertiesSet();

        objectMapper = new ObjectMapper().findAndRegisterModules();
        gateway = new RedisCacheGateway(redis, objectMapper);
    }

    @AfterAll
    static void stop() {
        if (factory != null) {
            factory.destroy();
        }
        if (redisServer != null) {
            redisServer.stop();
        }
    }

    @Test
    void logicalExpiryAndMutexRebuildAgainstRealRedis() throws Exception {
        PostCacheService service = new PostCacheService(
                Caffeine.<Long, CacheValue<PostDetailResponse>>newBuilder().build(),
                gateway, objectMapper, 0, 60);
        AtomicInteger loads = new AtomicInteger();
        PostDetailResponse first = post("first");
        PostDetailResponse second = post("second");

        // 1) miss -> loader runs, value propagated to real Redis L2
        assertThat(service.getOrLoad(1L, () -> {
            loads.incrementAndGet();
            return Optional.of(first);
        })).contains(first);
        assertThat(redis.hasKey("post:detail:1")).isTrue();

        // 2) stale local served immediately; a single async rebuild is scheduled
        assertThat(service.getOrLoad(1L, () -> {
            loads.incrementAndGet();
            return Optional.of(second);
        })).contains(first);

        // 3) wait for the single async mutex rebuild to complete (bounded, not a fixed sleep)
        long deadline = System.currentTimeMillis() + 3000;
        while (loads.get() < 2 && System.currentTimeMillis() < deadline) {
            Thread.sleep(25);
        }
        assertThat(loads).hasValue(2); // mutex ensured only one rebuild ran

        // 4) after rebuild, fresh value is served from the real path
        assertThat(service.getOrLoad(1L, () -> Optional.of(second))).contains(second);
    }

    @Test
    void nullValueIsCachedAcrossRealRedis() {
        PostCacheService service = new PostCacheService(
                Caffeine.<Long, CacheValue<PostDetailResponse>>newBuilder().build(),
                gateway, objectMapper, 300, 300);
        AtomicInteger loads = new AtomicInteger();

        assertThat(service.getOrLoad(99L, () -> {
            loads.incrementAndGet();
            return Optional.empty();
        })).isEmpty();
        assertThat(redis.hasKey("post:detail:99")).isTrue();

        // loader must not be re-invoked: the empty marker is cached, avoiding re-population
        assertThat(service.getOrLoad(99L, () -> {
            loads.incrementAndGet();
            return Optional.of(post("x"));
        })).isEmpty();
        assertThat(loads).hasValue(1);
    }

    @Test
    void redisLockIsExclusiveThenReleased() {
        // Distinct key so this lock can never collide with a post's rebuild lock.
        String key = "lock:rebuild:post:detail:20001";
        String token = gateway.tryLock(key, 20);
        assertThat(token).isNotNull();
        assertThat(gateway.tryLock(key, 20)).isNull(); // SET NX -> second acquire rejected
        gateway.unlock(key, token);
        String token2 = gateway.tryLock(key, 20);
        assertThat(token2).isNotNull(); // released
        gateway.unlock(key, token2);    // never leak a lock for the next test
    }

    private PostDetailResponse post(String title) {
        return new PostDetailResponse(1L, 1L, "demo", title, "content",
                LocalDateTime.now(), LocalDateTime.now(), 0, 0, 0);
    }
}
