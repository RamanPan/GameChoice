package ru.coursework.gameselector.auth.infrastructure;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.validation.Validation;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.coursework.gameselector.config.security.DemoAdminBootstrap;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.service.auth.NewAccountProfile;

class DemoAdminBootstrapTest {
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final NewAccountProfile profiles = mock(NewAccountProfile.class);

    private DemoAdminBootstrap bootstrap(MockEnvironment environment) {
        return new DemoAdminBootstrap(
                environment,
                users,
                roles,
                passwords,
                profiles,
                Validation.buildDefaultValidatorFactory().getValidator());
    }

    @Test
    void absentCredentialsCreateNothing() {
        bootstrap(new MockEnvironment()).run(null);
        verifyNoInteractions(users, roles, passwords, profiles);
    }

    @Test
    void partialOrWeakCredentialsFailWithoutWrites() {
        var environment = new MockEnvironment().withProperty("DEMO_ADMIN_EMAIL", "admin@example.test");
        assertThrows(IllegalStateException.class, () -> bootstrap(environment).run(null));
        environment.withProperty("DEMO_ADMIN_PASSWORD", "weak");
        assertThrows(IllegalStateException.class, () -> bootstrap(environment).run(null));
        verifyNoInteractions(users, roles, passwords, profiles);
    }

    @Test
    void existingUserIsNeverPromotedOrPasswordReset() {
        var environment =
                new MockEnvironment()
                        .withProperty("DEMO_ADMIN_EMAIL", " ADMIN@example.test ")
                        .withProperty("DEMO_ADMIN_PASSWORD", java.util.UUID.randomUUID() + "aA1!");
        when(users.findByNormalizedEmail("admin@example.test"))
                .thenReturn(Optional.of(new UserEntity("admin@example.test", "existing hash")));
        bootstrap(environment).run(null);
        verify(users).findByNormalizedEmail("admin@example.test");
        verifyNoMoreInteractions(users);
        verifyNoInteractions(roles, passwords, profiles);
    }
}
