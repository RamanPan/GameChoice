package ru.coursework.gameselector.config.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Настраивает компоненты подписания и проверки JWT. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfiguration {
    @Bean
    SecretKey jwtKey(JwtProperties properties) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(properties.secret() == null ? "" : properties.secret());
        } catch (IllegalArgumentException error) {
            throw new IllegalStateException("JWT_SECRET must encode a random key of at least 32 bytes in Base64");
        }
        Set<Byte> distinct = new HashSet<>();
        for (byte value : bytes) {
            distinct.add(value);
        }
        if (bytes.length < 32 || distinct.size() < 16) {
            throw new IllegalStateException("JWT_SECRET must encode a random key of at least 32 bytes in Base64");
        }
        if (properties.ttl() == null
                || properties.ttl().compareTo(Duration.ofMinutes(1)) < 0
                || properties.ttl().compareTo(Duration.ofMinutes(30)) > 0
                || properties.issuer() == null
                || properties.issuer().isBlank()
                || properties.audience() == null
                || properties.audience().isBlank()) {
            throw new IllegalStateException("JWT TTL must be 1-30 minutes; issuer and audience are required");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtKey, JwtProperties properties, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        timestamps,
                        new JwtIssuerValidator(properties.issuer()),
                        jwt ->
                                validClaims(jwt, properties, clock)
                                        ? OAuth2TokenValidatorResult.success()
                                        : OAuth2TokenValidatorResult.failure(
                                                new OAuth2Error("invalid_token", "Invalid token", null))));
        return decoder;
    }

    private boolean validClaims(Jwt jwt, JwtProperties properties, Clock clock) {
        try {
            UUID.fromString(jwt.getSubject());
            Object roles = jwt.getClaims().get("roles");
            return jwt.getAudience().contains(properties.audience())
                    && jwt.getIssuedAt() != null
                    && jwt.getExpiresAt() != null
                    && !jwt.getIssuedAt().isAfter(clock.instant())
                    && jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                    && !jwt.getExpiresAt().isAfter(jwt.getIssuedAt().plus(properties.ttl()))
                    && roles instanceof List<?> list
                    && !list.isEmpty()
                    && list.stream().allMatch(role -> Set.of("USER", "ADMIN").contains(role));
        } catch (RuntimeException error) {
            return false;
        }
    }
}
