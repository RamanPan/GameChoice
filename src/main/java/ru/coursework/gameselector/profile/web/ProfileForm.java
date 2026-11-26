package ru.coursework.gameselector.profile.web;
import java.util.Set;
import ru.coursework.gameselector.profile.application.*;

public class ProfileForm extends ProfilePatch {
    public ProfileForm() {
        setPreferredGenreIds(Set.of()); setPreferredLanguages(Set.of()); setPreferredPlatforms(Set.of());
    }
    public ProfilePatch patch() {
        var patch=new ProfilePatch(); patch.setDisplayName(getDisplayName());
        patch.setPreferredGenreIds(getPreferredGenreIds()); patch.setPreferredLanguages(getPreferredLanguages());
        patch.setPreferredPlatforms(getPreferredPlatforms());
        return patch;
    }
    public static ProfileForm from(ProfileResponse profile) {
        var form=new ProfileForm(); form.setDisplayName(profile.displayName());
        form.setPreferredGenreIds(profile.preferredGenreIds()); form.setPreferredLanguages(profile.preferredLanguages());
        form.setPreferredPlatforms(profile.preferredPlatforms());
        return form;
    }
}
