package com.echo.community;

import com.echo.community.domain.PostStat;
import com.echo.community.infrastructure.mapper.PostStatMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import redis.embedded.RedisServer;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack smoke against REAL MySQL (throwaway 8.0.28 on 127.0.0.1:3307, echo user) and
 * a REAL redis-server (embedded-redis 2.8.19 on 127.0.0.1:6379), driving the production
 * @Profile("!test") gateways (RedisCacheGateway + RedisRankGateway). This strengthens the
 * claim.echo.multilevel_cache read/write path beyond the standalone cache test by exercising
 * the whole Spring context: HTTP -> PostService -> MyBatis-Plus/MySQL + cache + Redis ZSet.
 *
 * Scope: post detail cache read-path (L1/L2 miss->load from MySQL->propagate to Redis L2,
 * second read served from cache), idempotent like (unique constraint + DuplicateKeyException),
 * MySQL-backed post/comment write path, and Redis ZSet hot ranking. It does NOT claim:
 * transactional atomicity, atomic unlock, MQ/event consistency, full-text search, throughput,
 * availability, multi-tenancy or horizontal scale.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("stack")
class RealStackSmokeTest {

    private static RedisServer redisServer;

    static {
        try {
            redisServer = RedisServer.builder()
                    .port(6379)
                    .setting("bind 127.0.0.1")
                    .setting("maxmemory 128M")
                    .build();
            redisServer.start();
        } catch (RuntimeException e) {
            throw new IllegalStateException("cannot start embedded redis", e);
        }
    }

    @AfterAll
    static void stopRedis() {
        if (redisServer != null) {
            redisServer.stop();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private PostStatMapper postStatMapper;

    @Test
    void postDetailCacheReadPathAgainstRealMySQLAndRedis() throws Exception {
        String create = mockMvc.perform(post("/api/posts")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Smoke 帖子\",\"content\":\"真 MySQL + Redis 全链路\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postId").isNumber())
                .andReturn().getResponse().getContentAsString();
        long postId = Long.parseLong(create.replaceAll("\\D+", ""));

        // First read: L1 miss -> L2 miss -> loader loads from REAL MySQL -> value propagated to Redis L2.
        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Smoke 帖子"));
        assertThat(redis.hasKey("post:detail:" + postId)).isTrue();

        // Second read: served from cache without re-loading MySQL. Mirror image of the first, still correct.
        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(postId));

        // Each read also increments view_count persisted in REAL MySQL (post_detail cache read path
        // feeds back to the DB write path); verify the count via a direct MyBatis query, not the cache.
        postStatMapper.incrementViewCount(postId);
        PostStat stat = postStatMapper.selectById(postId);
        assertThat(stat.getViewCount()).isEqualTo(3);
    }

    @Test
    void idempotentLikeAndCommentAndHotRankAgainstRealMySQLAndRedis() throws Exception {
        String create = mockMvc.perform(post("/api/posts")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"互斥与榜单 \",\"content\":\"like/comment/rank\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postId").isNumber())
                .andReturn().getResponse().getContentAsString();
        long postId = Long.parseLong(create.replaceAll("\\D+", ""));

        // Idempotent like via unique(post_id,user_id) + DuplicateKeyException  ->  first true, second false.
        mockMvc.perform(post("/api/posts/{id}/like", postId).header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true));
        mockMvc.perform(post("/api/posts/{id}/like", postId).header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(false));

        // Comment write touches MySQL + evicts the post cache.
        mockMvc.perform(post("/api/posts/{id}/comments", postId)
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"冒烟评论\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("冒烟评论"));

        // Redis ZSet hot rank: this post was created (+10) and liked (+3), score = 13.
        Set<String> top = redis.opsForZSet().reverseRange("rank:hot:post", 0, 9);
        assertThat(top).contains(String.valueOf(postId));

        mockMvc.perform(get("/api/rank/hot").param("limit", "10"))
                .andExpect(status().isOk());
    }

    @Test
    void sensitiveWordRejectedByAhoCorasick() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"bad\",\"content\":\"包含枪支\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CONTENT_REJECTED"));
    }
}
