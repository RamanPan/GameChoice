package ru.coursework.gameselector.auth.infrastructure;

import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Validator;
import ru.coursework.gameselector.auth.web.RegisterRequest;
import ru.coursework.gameselector.auth.application.NewAccountProfile;
import ru.coursework.gameselector.auth.domain.RoleCode;
import ru.coursework.gameselector.auth.infrastructure.persistence.*;

/** Opt-in local demo bootstrap; never grants privileges to an existing account. */
@Component
@Profile("demo")
public class DemoAdminBootstrap implements ApplicationRunner {
    private final Environment environment;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final NewAccountProfile profiles;
    private final Validator validator;

    public DemoAdminBootstrap(Environment environment, UserRepository users, RoleRepository roles,
            PasswordEncoder passwords, NewAccountProfile profiles, Validator validator) {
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
        if (email.isEmpty() && password.isEmpty()) { return; }
        if (!validator.validate(new RegisterRequest(email, password, "Demo administrator")).isEmpty()) {
            throw new IllegalStateException("Set valid DEMO_ADMIN_EMAIL and DEMO_ADMIN_PASSWORD (12-64 characters, upper/lower/digit/symbol)");
        }
        if (users.findByNormalizedEmail(email).isPresent()) { return; }
        UserEntity user = new UserEntity(email, passwords.encode(password));
        user.addRole(roles.findById(RoleCode.USER).orElseThrow());
        user.addRole(roles.findById(RoleCode.ADMIN).orElseThrow());
        users.saveAndFlush(user);
        profiles.create(user.getId(), "Demo administrator");
    }
}
