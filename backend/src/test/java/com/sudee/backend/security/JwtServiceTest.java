package com.sudee.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sudee.backend.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-at-least-32-bytes-long-2026";
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void generateTokenStoresUserIdAnd24HourExpiry() {
        JwtService service = new JwtService(properties(SECRET, 24), Clock.fixed(NOW, ZoneOffset.UTC));

        String token = service.generateToken(42L);

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .clock(() -> Date.from(NOW))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.getIssuedAt()).isEqualTo(Date.from(NOW));
        assertThat(claims.getExpiration()).isEqualTo(Date.from(NOW.plus(Duration.ofHours(24))));
        assertThat(service.parseUserId(token)).isEqualTo(42L);
    }

    @Test
    void parseUserIdRejectsExpiredToken() {
        JwtService issuer = new JwtService(properties(SECRET, 24), Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.generateToken(1L);
        JwtService verifier = new JwtService(properties(SECRET, 24),
                Clock.offset(Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofHours(24).plusSeconds(1)));

        assertThrows(JwtException.class, () -> verifier.parseUserId(token));
    }

    @Test
    void parseUserIdRejectsTamperedToken() {
        JwtService service = new JwtService(properties(SECRET, 24), Clock.fixed(NOW, ZoneOffset.UTC));
        String token = service.generateToken(1L);
        String tampered = token.substring(0, token.length() - 1) + (token.endsWith("A") ? "B" : "A");

        assertThrows(JwtException.class, () -> service.parseUserId(tampered));
    }

    @Test
    void parseUserIdRejectsTokenSignedWithAnotherKey() {
        JwtService issuer = new JwtService(properties("another-secret-key-at-least-32-bytes-long-2026", 24),
                Clock.fixed(NOW, ZoneOffset.UTC));
        JwtService verifier = new JwtService(properties(SECRET, 24), Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.generateToken(1L);

        assertThrows(JwtException.class, () -> verifier.parseUserId(token));
    }

    @Test
    void constructorRejectsShortSecret() {
        assertThatThrownBy(() -> new JwtService(properties("short", 24), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void defaultExpirationIs24Hours() {
        assertThat(new JwtProperties().getExpirationHours()).isEqualTo(24);
    }

    private JwtProperties properties(String secret, long expirationHours) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setExpirationHours(expirationHours);
        return properties;
    }
}
