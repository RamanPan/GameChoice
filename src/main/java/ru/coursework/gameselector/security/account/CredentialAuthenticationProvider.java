package ru.coursework.gameselector.security.account;

import jakarta.validation.Validator;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import ru.coursework.gameselector.dto.request.auth.LoginRequest;

/** Bounds credentials before BCrypt for every authentication entry point, regardless of URL spelling. */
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
