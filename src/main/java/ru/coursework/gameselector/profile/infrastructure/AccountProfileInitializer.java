package ru.coursework.gameselector.profile.infrastructure;

import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.auth.application.NewAccountProfile;
import ru.coursework.gameselector.auth.infrastructure.persistence.UserRepository;
import ru.coursework.gameselector.profile.infrastructure.persistence.UserProfileEntity;
import ru.coursework.gameselector.profile.infrastructure.persistence.UserProfileRepository;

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
