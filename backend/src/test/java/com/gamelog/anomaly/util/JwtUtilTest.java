package com.gamelog.anomaly.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET =
            "unit-test-secret-key-for-game-log-anomaly-platform-0123456789";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 3_600_000L);

    @Test
    void shouldGenerateAndParseToken() {
        String token = jwtUtil.generateToken("admin", "ADMIN");

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("admin");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void shouldRejectTamperedToken() {
        String token = jwtUtil.generateToken("analyst", "ANALYST");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThat(jwtUtil.validateToken(tampered)).isFalse();
    }

    @Test
    void shouldRejectExpiredToken() throws InterruptedException {
        JwtUtil shortLived = new JwtUtil(SECRET, 1L);
        String token = shortLived.generateToken("admin", "ADMIN");
        Thread.sleep(50);

        assertThat(shortLived.validateToken(token)).isFalse();
    }
}
