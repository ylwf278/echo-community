package com.echo.community.rank;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
@Profile("test")
public class InMemoryRankGateway implements RankGateway {
    private final Map<Long, Double> scores = new ConcurrentHashMap<>();

    @Override
    public void increment(Long postId, double delta) {
        scores.merge(postId, delta, Double::sum);
    }

    @Override
    public java.util.List<Long> top(int limit) {
        return scores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }
}
