package ru.coursework.gameselector.security.jwt;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/** Извлекает JWT из cookie браузера и пропускает запрос к странице входа. */
public class CookieTokenResolver implements BearerTokenResolver {
    private static final RequestMatcher LOGIN = PathPatternRequestMatcher.withDefaults().matcher("/login");
    private final String name;

    public CookieTokenResolver(String name) {
        this.name = name;
    }

    @Override
    public String resolve(HttpServletRequest request) {
        if (LOGIN.matches(request)) {
            return null;
        }
        String token = null;
        if (request.getCookies() != null) {
            for (var cookie : request.getCookies()) {
                if (cookie.getName().equals(name)) {
                    if (token != null || cookie.getValue().isEmpty() || cookie.getValue().length() > 4096) {
                        throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
                    }
                    token = cookie.getValue();
                }
            }
        }
        return token;
    }
}
