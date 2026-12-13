package ru.coursework.gameselector.model.catalog;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/** Перечисляет допустимые коды характеристик игр. Жанры хранятся отдельно в базе данных. */
public final class CatalogReferenceValues {
    public static final Set<String> LANGUAGES = Set.copyOf(Arrays.asList(Locale.getISOLanguages()));
    public static final Set<String> PLATFORMS =
            Set.of(
                    "WINDOWS",
                    "LINUX",
                    "MACOS",
                    "PS5",
                    "PS4",
                    "XBOX_SERIES",
                    "XBOX_ONE",
                    "NINTENDO_SWITCH",
                    "NINTENDO_SWITCH_2",
                    "PS3",
                    "PS_VITA",
                    "XBOX_360");
    public static final Set<String> MODES = Set.of("SINGLE_PLAYER", "COOPERATIVE", "MULTIPLAYER");
    public static final Set<String> AGE_RATINGS = Set.of("0+", "6+", "12+", "16+", "18+");

    private CatalogReferenceValues() {}
}
