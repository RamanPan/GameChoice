package ru.coursework.gameselector.profile.application;

import java.util.Set;
import java.util.UUID;

public record ProfileResponse(UUID userId, String displayName, Set<String> preferredLanguages,
        Set<String> preferredPlatforms, Set<Long> preferredGenreIds, ComputerCharacteristics computerCharacteristics) {
}
