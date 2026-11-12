package ru.coursework.gameselector.auth.infrastructure;

import java.time.Duration;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class JwtCookies {
    private final JwtProperties properties;
    public JwtCookies(JwtProperties properties) { this.properties = properties; }
    public String create(String token, HttpServletRequest request) { return cookie(token, properties.getTtl(), request); }
    public String clear(HttpServletRequest request) { return cookie("", Duration.ZERO, request); }

    private String cookie(String value, Duration age, HttpServletRequest request) {
        var builder = ResponseCookie.from(properties.getCookieName(), value).path("/")
                .httpOnly(true).secure(properties.isCookieSecure() || request.isSecure()).sameSite("Lax").maxAge(age);
        if (properties.getCookieDomain() != null && !properties.getCookieDomain().isBlank()) {
            builder.domain(properties.getCookieDomain());
        }
        return builder.build().toString();
    }
}
