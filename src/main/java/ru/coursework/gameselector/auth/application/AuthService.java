package ru.coursework.gameselector.auth.application;

import java.util.Locale;
import java.util.Set;
import java.sql.SQLException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.auth.domain.RoleCode;
import ru.coursework.gameselector.auth.infrastructure.JwtTokenService;
import ru.coursework.gameselector.auth.infrastructure.persistence.RoleRepository;
import ru.coursework.gameselector.auth.infrastructure.persistence.UserEntity;
import ru.coursework.gameselector.auth.infrastructure.persistence.UserRepository;
import ru.coursework.gameselector.shared.application.ApiException;

@Service
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final NewAccountProfile profiles;
    private final AuthenticationManager authentication;
    private final JwtTokenService tokens;

    public AuthService(UserRepository users, RoleRepository roles, PasswordEncoder passwords,
            NewAccountProfile profiles, AuthenticationManager authentication, JwtTokenService tokens) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.profiles = profiles;
        this.authentication = authentication;
        this.tokens = tokens;
    }

    @Transactional
    public AccountResponse register(String email, String password, String displayName) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        if (users.findByNormalizedEmail(normalized).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_EXISTS", "Account already exists");
        }
        UserEntity user = new UserEntity(normalized, passwords.encode(password));
        user.addRole(roles.findById(RoleCode.USER).orElseThrow());
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException error) {
            if (error.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_EXISTS", "Account already exists");
            }
            throw error;
        }
        profiles.create(user.getId(), displayName.strip());
        return new AccountResponse(user.getId(), user.getNormalizedEmail(), Set.of(RoleCode.USER));
    }

    public TokenResponse login(String email, String password) {
        var result = authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        return tokens.issue((AccountPrincipal) result.getPrincipal());
    }
    @Transactional(readOnly=true)
    public AccountResponse account(java.util.UUID owner) {
        var user=users.findById(owner).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"ACCOUNT_NOT_FOUND","Account not found"));
        return new AccountResponse(user.getId(),user.getNormalizedEmail(),
                user.getRoles().stream().map(role -> role.getCode()).collect(java.util.stream.Collectors.toSet()));
    }
}
