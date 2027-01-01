package com.echo.community.cache;

import com.echo.community.web.dto.PostDetailResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class PostCacheServiceTest {
    @Test
    void servesExpiredLocalValueAndRebuildsOnlyOnce() throws Exception {
        InMemoryCacheGateway gateway = new InMemoryCacheGateway();
        PostCacheService service = new PostCacheService(
                Caffeine.<Long, CacheValue<PostDetailResponse>>newBuilder().build(),
                gateway,
                new ObjectMapper().findAndRegisterModules(),
                0,
                60);
        AtomicInteger loads = new AtomicInteger();
        PostDetailResponse first = post("first");
        PostDetailResponse second = post("second");

        assertThat(service.getOrLoad(1L, () -> {
            loads.incrementAndGet();
            return Optional.of(first);
        })).contains(first);

        assertThat(service.getOrLoad(1L, () -> {
            loads.incrementAndGet();
            return Optional.of(second);
        })).contains(first);

        Thread.sleep(150);
        assertThat(loads).hasValue(2);
        assertThat(service.getOrLoad(1L, () -> Optional.of(second))).contains(second);
    }

    private PostDetailResponse post(String title) {
        return new PostDetailResponse(1L, 1L, "demo", title, "content",
                LocalDateTime.now(), LocalDateTime.now(), 0, 0, 0);
    }
}
