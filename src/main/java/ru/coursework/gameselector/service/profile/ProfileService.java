package ru.coursework.gameselector.service.profile;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.dto.profile.ComputerCharacteristics;
import ru.coursework.gameselector.dto.request.profile.ProfilePatch;
import ru.coursework.gameselector.dto.response.profile.ProfileResponse;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.mapper.profile.ProfileMapper;
import ru.coursework.gameselector.model.catalog.CatalogLabels;
import ru.coursework.gameselector.model.catalog.CatalogReferenceValues;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;

/** Читает и изменяет профиль пользователя, сверяя предпочтения со справочниками приложения. */
@Service
@RequiredArgsConstructor
public class ProfileService {
    private final ProfileMapper responses;
    private final UserProfileRepository profiles;
    private final GenreRepository genres;
    private final GameRepository games;
    private final ObjectMapper mapper;

    @Transactional(readOnly = true)
    public ProfileResponse get(UUID currentUserId) {
        return response(ownProfile(currentUserId));
    }

    /** Возвращает настройки для автозаполнения, если у пользователя уже есть профиль. */
    @Transactional(readOnly = true)
    public Optional<ProfileResponse> findForPrefill(UUID currentUserId) {
        return profiles.findWithGenresByUserId(currentUserId).map(this::response);
    }

    @Transactional(readOnly = true)
    public Set<String> availableLanguages() {
        var languages = new HashSet<>(CatalogLabels.VISIBLE_LANGUAGES);
        languages.addAll(games.findExistingLanguageCodes(CatalogReferenceValues.LANGUAGES));
        return languages;
    }

    @Transactional(readOnly = true)
    public Set<String> availablePlatforms() {
        return CatalogReferenceValues.PLATFORMS;
    }

    /**
     * Обновляет только переданные поля профиля. Языки из фильтра каталога доступны даже без игр.
     * Для дополнительных языков проверяет наличие в каталоге. Пустая коллекция очищает выбор.
     *
     * @param currentUserId идентификатор владельца профиля
     * @param patch изменённые поля
     * @return обновлённый профиль
     */
    @Transactional
    public ProfileResponse patch(UUID currentUserId, ProfilePatch patch) {
        UserProfileEntity profile = ownProfile(currentUserId);
        if (patch.getDisplayName() != null) {
            if (patch.getDisplayName().isBlank()) {
                invalid("displayName", "Must not be blank");
            }
            profile.setDisplayName(patch.getDisplayName().strip());
        }
        if (patch.getPreferredLanguages() != null) {
            Set<String> values = patch.getPreferredLanguages();
            if (!values.isEmpty() && !availableLanguages().containsAll(values)) {
                invalid("preferredLanguages", "Unknown catalog language");
            }
            profile.setPreferredLanguages(mapper.valueToTree(values));
        }
        if (patch.getPreferredPlatforms() != null) {
            Set<String> values = patch.getPreferredPlatforms();
            if (!availablePlatforms().containsAll(values)) {
                invalid("preferredPlatforms", "Unknown platform code");
            }
            profile.setPreferredPlatforms(mapper.valueToTree(values));
        }
        if (patch.getPreferredGenreIds() != null) {
            var existing = genres.findAllById(patch.getPreferredGenreIds());
            if (existing.size() != patch.getPreferredGenreIds().size()) {
                invalid("preferredGenreIds", "Unknown genre");
            }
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
        return responses.response(
                profile,
                mapper.convertValue(profile.getPreferredLanguages(), new TypeReference<Set<String>>() {}),
                mapper.convertValue(profile.getPreferredPlatforms(), new TypeReference<Set<String>>() {}),
                mapper.convertValue(profile.getComputerCharacteristics(), ComputerCharacteristics.class));
    }

    private void invalid(String field, String message) {
        throw new ApiException(
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid profile fields", Map.of(field, message));
    }
}
