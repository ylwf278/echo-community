package com.echo.community.rank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HotRankServiceTest {
    @Test
    void accumulatesWeightedEventsAndReturnsTopPosts() {
        InMemoryRankGateway gateway = new InMemoryRankGateway();
        HotRankService service = new HotRankService(gateway);

        service.onPostCreated(1L);
        service.onLiked(1L);
        service.onViewed(2L);
        service.onCommented(2L);
        service.onPostCreated(2L);

        assertThat(service.top(2)).containsExactly(2L, 1L);
    }

    @Test
    void ordersEqualScoresDeterministicallyAndHonorsLimit() {
        InMemoryRankGateway gateway = new InMemoryRankGateway();
        HotRankService service = new HotRankService(gateway);

        service.onPostCreated(2L);
        service.onPostCreated(1L);
        service.onPostCreated(3L);

        assertThat(service.top(2)).containsExactly(1L, 2L);
        assertThat(service.top(1)).containsExactly(1L);
    }
}
