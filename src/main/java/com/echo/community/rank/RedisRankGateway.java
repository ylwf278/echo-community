package com.echo.community.rank;

import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("!test")
public class RedisRankGateway implements RankGateway {
    private static final String KEY = "rank:hot:post";
    private final StringRedisTemplate redis;

    public RedisRankGateway(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void increment(Long postId, double delta) {
        redis.opsForZSet().incrementScore(KEY, String.valueOf(postId), delta);
    }

    @Override
    public List<Long> top(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return redis.opsForZSet().reverseRange(KEY, 0, limit - 1).stream()
                .map(Long::valueOf)
                .toList();
    }
}
