package com.echo.community.moderation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcSensitiveWordFilterTest {
    private final AcSensitiveWordFilter filter = new AcSensitiveWordFilter("ab,bc,敏感");

    @Test
    void matchesMultipleAndOverlappingWords() {
        assertTrue(filter.containsSensitiveWord("xxabcxx"));
        assertTrue(filter.containsSensitiveWord("这是敏感内容"));
    }

    @Test
    void returnsFalseForCleanAndEmptyText() {
        assertFalse(filter.containsSensitiveWord("ordinary content"));
        assertFalse(filter.containsSensitiveWord(""));
        assertFalse(filter.containsSensitiveWord(null));
    }

    @Test
    void followsFailureLinksAfterPartialPrefixMismatch() {
        AcSensitiveWordFilter fallbackFilter = new AcSensitiveWordFilter("abc,bcd");

        assertTrue(fallbackFilter.containsSensitiveWord("abbcd"));
    }
}
