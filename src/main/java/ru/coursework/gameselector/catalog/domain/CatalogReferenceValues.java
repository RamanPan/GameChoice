package ru.coursework.gameselector.catalog.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/** Initial PC catalog vocabulary. Persistent genres are maintained separately. */
public final class CatalogReferenceValues {
    public static final Set<String> LANGUAGES = Set.copyOf(Arrays.asList(Locale.getISOLanguages()));
    public static final Set<String> PLATFORMS = Set.of("WINDOWS", "LINUX", "MACOS");
    public static final Set<String> MODES = Set.of("SINGLE_PLAYER", "COOPERATIVE", "MULTIPLAYER");
    public static final Set<String> AGE_RATINGS = Set.of("0+", "6+", "12+", "16+", "18+");
    private CatalogReferenceValues() { }
}
