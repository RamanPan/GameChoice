package ru.coursework.gameselector.service.auth;

import java.sql.SQLException;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.dto.response.auth.AccountResponse;
import ru.coursework.gameselector.dto.response.auth.TokenResponse;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.mapper.auth.AccountMapper;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.security.account.AccountPrincipal;
import ru.coursework.gameselector.security.jwt.JwtTokenService;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountMapper accounts;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final NewAccountProfile profiles;
    private final AuthenticationManager authentication;
    private final JwtTokenService tokens;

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
        return accounts.response(user);
    }

    public TokenResponse login(String email, String password) {
        var result = authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        return tokens.issue((AccountPrincipal) result.getPrincipal());
    }

    @Transactional(readOnly = true)
    public AccountResponse account(java.util.UUID owner) {
        var user =
                users.findById(owner)
                        .orElseThrow(
                                () -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found"));
        return accounts.response(user);
    }
}
