package ru.coursework.gameselector.service.profile;

import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;
import ru.coursework.gameselector.service.auth.NewAccountProfile;

/** Создаёт начальный профиль и связывает его с зарегистрированной учётной записью. */
@Component
public class AccountProfileInitializer implements NewAccountProfile {
    private final UserRepository users;
    private final UserProfileRepository profiles;

    public AccountProfileInitializer(UserRepository users, UserProfileRepository profiles) {
        this.users = users;
        this.profiles = profiles;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void create(UUID userId, String displayName) {
        profiles.save(new UserProfileEntity(users.getReferenceById(userId), displayName));
    }
}
