package ru.coursework.gameselector.security.jwt;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.config.security.JwtProperties;

/** Формирует заголовки установки и удаления cookie с токеном браузерной сессии. */
@Component
public class JwtCookies {
    private final JwtProperties properties;

    public JwtCookies(JwtProperties properties) {
        this.properties = properties;
    }

    public String create(String token, HttpServletRequest request) {
        return cookie(token, properties.ttl(), request);
    }

    public String clear(HttpServletRequest request) {
        return cookie("", Duration.ZERO, request);
    }

    private String cookie(String value, Duration age, HttpServletRequest request) {
        var builder =
                ResponseCookie.from(properties.cookieName(), value)
                        .path("/")
                        .httpOnly(true)
                        .secure(properties.cookieSecure() || request.isSecure())
                        .sameSite("Lax")
                        .maxAge(age);
        if (properties.cookieDomain() != null && !properties.cookieDomain().isBlank()) {
            builder.domain(properties.cookieDomain());
        }
        return builder.build().toString();
    }
}
