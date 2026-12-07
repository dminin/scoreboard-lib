package com.sportradar.scoreboard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BuildSmokeTest {

    @Test
    void testToolchainRuns() {
        assertThat(Runtime.version().feature()).isGreaterThanOrEqualTo(21);
    }
}
