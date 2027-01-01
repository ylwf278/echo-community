package com.echo.community.cache;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CacheValueTest {

    @Test
    void logicalExpiryIsInclusiveAtTheConfiguredBoundary() {
        CacheValue<String> value = new CacheValue<>("cached", false, 100L);

        assertThat(value.expired(99L)).isFalse();
        assertThat(value.expired(100L)).isTrue();
        assertThat(value.expired(101L)).isTrue();
    }
}
