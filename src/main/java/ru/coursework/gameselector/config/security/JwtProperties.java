package ru.coursework.gameselector.config.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Хранит параметры выпуска и проверки токенов доступа. */
@ConfigurationProperties("app.jwt")
public record JwtProperties(
        String secret,
        @DefaultValue("15m") Duration ttl,
        @DefaultValue("game-selector") String issuer,
        @DefaultValue("game-selector") String audience,
        @DefaultValue("game_selector_token") String cookieName,
        @DefaultValue("true") boolean cookieSecure,
        String cookieDomain) {
    public JwtProperties {
        cookieDomain = cookieDomain == null ? "" : cookieDomain;
    }

    @Override
    public String toString() {
        return "JwtProperties[redacted]";
    }
}
