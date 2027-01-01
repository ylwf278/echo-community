package com.echo.community.rank;

import java.util.List;

public interface RankGateway {
    void increment(Long postId, double delta);

    List<Long> top(int limit);
}
