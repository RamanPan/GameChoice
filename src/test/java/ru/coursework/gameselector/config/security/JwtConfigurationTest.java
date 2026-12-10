package ru.coursework.gameselector.config.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import ru.coursework.gameselector.security.TestJwtKey;

class JwtConfigurationTest {
    private final JwtConfiguration configuration = new JwtConfiguration();
    private final Instant now = Instant.parse("2026-11-12T10:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @ParameterizedTest
    @ValueSource(strings = {"", "short", "not-base64!", "YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE="})
    void missingOrWeakKeysFailWithoutExposingTheirValue(String secret) {
        JwtProperties properties = properties(secret);
        assertThatThrownBy(() -> configuration.jwtKey(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("JWT_SECRET must encode a random key of at least 32 bytes in Base64");
        assertThat(properties.toString()).doesNotContain(secret.isEmpty() ? "missing-secret" : secret);
    }

    @Test
    void validSignedTokenIsAcceptedAndAlgorithmIsRestricted() {
        JwtProperties properties = properties();
        var key = configuration.jwtKey(properties);
        var encoder = configuration.jwtEncoder(key);
        var decoder = configuration.jwtDecoder(key, properties, clock);
        var claims = claims().build();
        String token =
                encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                        .getTokenValue();
        assertThat(decoder.decode(token).getClaimAsStringList("roles")).containsExactly("USER");
        String otherAlgorithm =
                encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS384).build(), claims))
                        .getTokenValue();
        assertThatThrownBy(() -> decoder.decode(otherAlgorithm)).isInstanceOf(JwtException.class);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "expired",
                "issuer",
                "audience",
                "role",
                "roles-missing",
                "subject",
                "future-iat",
                "missing-exp",
                "long-exp"
            })
    void invalidClaimsAreRejected(String invalid) {
        JwtProperties properties = properties();
        var builder = claims();
        switch (invalid) {
            case "expired" -> builder.issuedAt(now.minusSeconds(1000)).expiresAt(now.minusSeconds(100));
            case "issuer" -> builder.issuer("other");
            case "audience" -> builder.audience(List.of("other"));
            case "role" -> builder.claim("roles", List.of("ROOT"));
            case "roles-missing" -> builder.claim("roles", List.of());
            case "subject" -> builder.subject("not-a-uuid");
            case "future-iat" -> builder.issuedAt(now.plusSeconds(10));
            case "missing-exp" -> builder.claims(values -> values.remove("exp"));
            case "long-exp" -> builder.expiresAt(now.plusSeconds(3600));
            default -> throw new IllegalArgumentException(invalid);
        }
        var key = configuration.jwtKey(properties);
        String token =
                configuration
                        .jwtEncoder(key)
                        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), builder.build()))
                        .getTokenValue();
        assertThatThrownBy(() -> configuration.jwtDecoder(key, properties, clock).decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void signatureFromAnotherKeyIsRejected() {
        byte[] bytes = new byte[64];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) (i + 64);
        }
        var other = properties(Base64.getEncoder().encodeToString(bytes));
        String token =
                configuration
                        .jwtEncoder(configuration.jwtKey(other))
                        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims().build()))
                        .getTokenValue();
        JwtProperties expected = properties();
        assertThatThrownBy(
                        () -> configuration.jwtDecoder(configuration.jwtKey(expected), expected, clock).decode(token))
                .isInstanceOf(JwtException.class);
    }

    @EnableConfigurationProperties(JwtProperties.class)
    static class BindingConfiguration {}

    @Test
    void bindsDefaultAndExplicitSettingsWithoutPrintingTheSecret() {
        var runner = new ApplicationContextRunner().withUserConfiguration(BindingConfiguration.class);
        runner.run(context -> assertThat(context.getBean(JwtProperties.class)).isEqualTo(properties(null)));
        runner.withPropertyValues(
                        "app.jwt.secret=test-secret",
                        "app.jwt.ttl=8m",
                        "app.jwt.issuer=test-issuer",
                        "app.jwt.audience=test-audience",
                        "app.jwt.cookie-name=test_cookie",
                        "app.jwt.cookie-secure=false",
                        "app.jwt.cookie-domain=example.test")
                .run(context -> {
                    var bound = context.getBean(JwtProperties.class);
                    assertThat(bound)
                            .isEqualTo(
                                    new JwtProperties(
                                            "test-secret",
                                            java.time.Duration.ofMinutes(8),
                                            "test-issuer",
                                            "test-audience",
                                            "test_cookie",
                                            false,
                                            "example.test"));
                    assertThat(bound.toString()).isEqualTo("JwtProperties[redacted]");
                });
    }

    private JwtProperties properties() {
        return properties(TestJwtKey.encoded());
    }

    private JwtProperties properties(String secret) {
        return new JwtProperties(
                secret,
                java.time.Duration.ofMinutes(15),
                "game-selector",
                "game-selector",
                "game_selector_token",
                true,
                null);
    }

    private JwtClaimsSet.Builder claims() {
        return JwtClaimsSet.builder()
                .issuer("game-selector")
                .audience(List.of("game-selector"))
                .subject(UUID.randomUUID().toString())
                .issuedAt(now.minusSeconds(1))
                .expiresAt(now.plusSeconds(899))
                .claim("roles", List.of("USER"));
    }
}
