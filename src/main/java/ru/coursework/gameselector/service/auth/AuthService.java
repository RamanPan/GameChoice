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

/** Регистрирует пользователей и выдаёт токены после проверки учётных данных. */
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

    /**
     * Приводит адрес к нижнему регистру, сохраняет хеш пароля и назначает роль пользователя. Создаёт
     * профиль в той же транзакции, что и учётную запись.
     *
     * @param email адрес электронной почты для входа
     * @param password исходный пароль для хеширования
     * @param displayName имя для отображения в профиле
     * @return данные зарегистрированной учётной записи
     * @throws ApiException если адрес уже зарегистрирован
     */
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

    /**
     * Проверяет учётные данные через Spring Security и выпускает токен для подтверждённой учётной записи.
     *
     * @param email адрес электронной почты
     * @param password пароль пользователя
     * @return токен доступа со сроком действия
     */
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
