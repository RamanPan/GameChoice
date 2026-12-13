package ru.coursework.gameselector.auth.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import jakarta.servlet.http.Cookie;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import ru.coursework.gameselector.config.security.JwtProperties;
import ru.coursework.gameselector.security.account.CredentialAuthenticationProvider;
import ru.coursework.gameselector.security.jwt.CookieTokenResolver;
import ru.coursework.gameselector.security.jwt.JwtCookies;

class TransportValidationTest {
    @Test
    void oversizedCredentialsNeverReachPasswordHashing() {
        AuthenticationProvider delegate = mock(AuthenticationProvider.class);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var provider = new CredentialAuthenticationProvider(delegate, factory.getValidator());
            var credentials =
                    UsernamePasswordAuthenticationToken.unauthenticated("user@example.test", "x".repeat(1000));
            assertThatThrownBy(() -> provider.authenticate(credentials)).isInstanceOf(BadCredentialsException.class);
            verifyNoInteractions(delegate);
        }
    }

    @Test
    void encodedLoginPathStillIgnoresStaleCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/%6cogin");
        request.setServletPath("/login");
        request.setCookies(new Cookie("game_selector_token", "stale"));
        assertThat(new CookieTokenResolver("game_selector_token").resolve(request)).isNull();
    }

    @Test
    void httpsCookieAndDeletionKeepPathDomainAndFlags() {
        JwtProperties properties =
                new JwtProperties(
                        null,
                        java.time.Duration.ofMinutes(15),
                        "game-selector",
                        "game-selector",
                        "game_selector_token",
                        false,
                        "example.test");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSecure(true);
        JwtCookies cookies = new JwtCookies(properties);
        for (String value : new String[] {cookies.create("token", request), cookies.clear(request)}) {
            assertThat(value).contains("Path=/", "Domain=example.test", "Secure", "HttpOnly", "SameSite=Lax");
        }
        assertThat(cookies.clear(request)).contains("Max-Age=0");
    }
}
