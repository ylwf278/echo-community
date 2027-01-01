package com.echo.community.rank;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HotRankService {
    private final RankGateway gateway;

    public HotRankService(RankGateway gateway) {
        this.gateway = gateway;
    }

    public void onPostCreated(Long postId) {
        gateway.increment(postId, 10);
    }

    public void onLiked(Long postId) {
        gateway.increment(postId, 3);
    }

    public void onCommented(Long postId) {
        gateway.increment(postId, 5);
    }

    public void onViewed(Long postId) {
        gateway.increment(postId, 1);
    }

    public List<Long> top(int limit) {
        return gateway.top(limit);
    }
}
