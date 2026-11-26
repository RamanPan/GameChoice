package ru.coursework.gameselector.catalog;

import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.catalog.application.CatalogReferenceService;
import ru.coursework.gameselector.catalog.application.ReferenceValue;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class CatalogReferenceServiceTest {
    private final CatalogReferenceService refs = new CatalogReferenceService(mock(GenreRepository.class));

    @Test void offersExactlyRequestedLanguagesInRussian() {
        assertThat(refs.languages()).containsExactly(
                new ReferenceValue("ru", "Русский"), new ReferenceValue("en", "Английский"),
                new ReferenceValue("es", "Испанский"), new ReferenceValue("ja", "Японский"),
                new ReferenceValue("zh", "Китайский"), new ReferenceValue("pl", "Польский"));
    }

    @Test void offersReadablePcAndConsolePlatformsWithStableCodes() {
        assertThat(refs.platforms()).contains(new ReferenceValue("WINDOWS", "PC"),
                new ReferenceValue("PS5", "PS5"), new ReferenceValue("XBOX_SERIES", "Xbox Series X|S"),
                new ReferenceValue("NINTENDO_SWITCH", "Nintendo Switch"));
    }
}
