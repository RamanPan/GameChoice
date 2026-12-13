package ru.coursework.gameselector.config.security;

import jakarta.validation.Validator;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.dto.request.auth.RegisterRequest;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.service.auth.NewAccountProfile;

/**
 * При явном включении создаёт локального демонстрационного администратора, сохраняя права существующих
 * пользователей.
 */
@Component
@Profile("demo")
public class DemoAdminBootstrap implements ApplicationRunner {
    private final Environment environment;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final NewAccountProfile profiles;
    private final Validator validator;

    public DemoAdminBootstrap(
            Environment environment,
            UserRepository users,
            RoleRepository roles,
            PasswordEncoder passwords,
            NewAccountProfile profiles,
            Validator validator) {
        this.environment = environment;
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.profiles = profiles;
        this.validator = validator;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = environment.getProperty("DEMO_ADMIN_EMAIL", "").strip().toLowerCase(Locale.ROOT);
        String password = environment.getProperty("DEMO_ADMIN_PASSWORD", "");
        if (email.isEmpty() && password.isEmpty()) {
            return;
        }
        if (!validator.validate(new RegisterRequest(email, password, "Demo administrator")).isEmpty()) {
            throw new IllegalStateException(
                    "Set valid DEMO_ADMIN_EMAIL and DEMO_ADMIN_PASSWORD (12-64 characters, upper/lower/digit/symbol)");
        }
        if (users.findByNormalizedEmail(email).isPresent()) {
            return;
        }
        UserEntity user = new UserEntity(email, passwords.encode(password));
        user.addRole(roles.findById(RoleCode.USER).orElseThrow());
        user.addRole(roles.findById(RoleCode.ADMIN).orElseThrow());
        users.saveAndFlush(user);
        profiles.create(user.getId(), "Demo administrator");
    }
}
