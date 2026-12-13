package ru.coursework.gameselector.dto.form.profile;

import java.util.Set;
import ru.coursework.gameselector.dto.request.profile.ProfilePatch;

/** Принимает данные редактируемого профиля из браузерной формы. */
public class ProfileForm extends ProfilePatch {
    public ProfileForm() {
        setPreferredGenreIds(Set.of());
        setPreferredLanguages(Set.of());
        setPreferredPlatforms(Set.of());
    }
}
