package ru.coursework.gameselector.dto.response.profile;

import java.util.Set;
import java.util.UUID;
import ru.coursework.gameselector.dto.profile.ComputerCharacteristics;

/** Представляет профиль пользователя с предпочтениями и характеристиками компьютера. */
public record ProfileResponse(
        UUID userId,
        String displayName,
        Set<String> preferredLanguages,
        Set<String> preferredPlatforms,
        Set<Long> preferredGenreIds,
        ComputerCharacteristics computerCharacteristics) {}
