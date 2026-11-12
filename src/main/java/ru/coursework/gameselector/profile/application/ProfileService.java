package ru.coursework.gameselector.profile.application;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GameRepository;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;
import ru.coursework.gameselector.profile.infrastructure.persistence.UserProfileEntity;
import ru.coursework.gameselector.profile.infrastructure.persistence.UserProfileRepository;
import ru.coursework.gameselector.shared.application.ApiException;

@Service
public class ProfileService {
    private final UserProfileRepository profiles;
    private final GenreRepository genres;
    private final GameRepository games;
    private final ObjectMapper mapper;

    public ProfileService(UserProfileRepository profiles, GenreRepository genres, GameRepository games, ObjectMapper mapper) {
        this.profiles = profiles;
        this.genres = genres;
        this.games = games;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(UUID currentUserId) { return response(ownProfile(currentUserId)); }
    @Transactional(readOnly=true)
    public Set<String> availableLanguages() {
        return games.findExistingLanguageCodes(ru.coursework.gameselector.catalog.domain.CatalogReferenceValues.LANGUAGES);
    }
    @Transactional(readOnly=true)
    public Set<String> availablePlatforms() {
        return games.findExistingPlatformCodes(ru.coursework.gameselector.catalog.domain.CatalogReferenceValues.PLATFORMS);
    }

    @Transactional
    public ProfileResponse patch(UUID currentUserId, ProfilePatch patch) {
        UserProfileEntity profile = ownProfile(currentUserId);
        if (patch.getDisplayName() != null) {
            if (patch.getDisplayName().isBlank()) { invalid("displayName", "Must not be blank"); }
            profile.setDisplayName(patch.getDisplayName().strip());
        }
        if (patch.getPreferredLanguages() != null) {
            Set<String> values = patch.getPreferredLanguages();
            if (!values.isEmpty() && !games.findExistingLanguageCodes(values).equals(values)) {
                invalid("preferredLanguages", "Unknown catalog language");
            }
            profile.setPreferredLanguages(mapper.valueToTree(values));
        }
        if (patch.getPreferredPlatforms() != null) {
            Set<String> values = patch.getPreferredPlatforms();
            if (!values.isEmpty() && !games.findExistingPlatformCodes(values).equals(values)) {
                invalid("preferredPlatforms", "Unknown catalog platform");
            }
            profile.setPreferredPlatforms(mapper.valueToTree(values));
        }
        if (patch.getPreferredGenreIds() != null) {
            var existing = genres.findAllById(patch.getPreferredGenreIds());
            if (existing.size() != patch.getPreferredGenreIds().size()) { invalid("preferredGenreIds", "Unknown genre"); }
            new HashSet<>(profile.getPreferredGenres()).forEach(profile::removePreferredGenre);
            existing.forEach(profile::addPreferredGenre);
        }
        if (patch.getComputerCharacteristics() != null) {
            profile.setComputerCharacteristics(mapper.valueToTree(patch.getComputerCharacteristics()));
        }
        profiles.flush();
        return response(profile);
    }

    private UserProfileEntity ownProfile(UUID currentUserId) {
        return profiles.findWithGenresByUserId(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profile not found"));
    }

    private ProfileResponse response(UserProfileEntity profile) {
        return new ProfileResponse(profile.getId(), profile.getDisplayName(),
                mapper.convertValue(profile.getPreferredLanguages(), new TypeReference<Set<String>>() {}),
                mapper.convertValue(profile.getPreferredPlatforms(), new TypeReference<Set<String>>() {}),
                profile.getPreferredGenres().stream().map(genre -> genre.getId()).collect(Collectors.toSet()),
                mapper.convertValue(profile.getComputerCharacteristics(), ComputerCharacteristics.class));
    }

    private void invalid(String field, String message) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid profile fields", Map.of(field, message));
    }
}
