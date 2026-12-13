package ru.coursework.gameselector.security.account;

import jakarta.validation.Validator;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import ru.coursework.gameselector.dto.request.auth.LoginRequest;

/** Ограничивает размер учётных данных перед проверкой пароля через BCrypt независимо от адреса входа. */
public class CredentialAuthenticationProvider implements AuthenticationProvider {
    private final AuthenticationProvider delegate;
    private final Validator validator;

    public CredentialAuthenticationProvider(AuthenticationProvider delegate, Validator validator) {
        this.delegate = delegate;
        this.validator = validator;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        Object credentials = authentication.getCredentials();
        if (!(credentials instanceof String password)
                || !validator.validate(new LoginRequest(authentication.getName(), password)).isEmpty()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return delegate.authenticate(authentication);
    }

    @Override
    public boolean supports(Class<?> type) {
        return delegate.supports(type);
    }
}
