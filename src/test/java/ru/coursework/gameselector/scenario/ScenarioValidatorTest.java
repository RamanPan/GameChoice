package ru.coursework.gameselector.scenario;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;
import ru.coursework.gameselector.scenario.application.ScenarioValidator;
import ru.coursework.gameselector.scenario.domain.CriterionRules;
import ru.coursework.gameselector.shared.application.ApiException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScenarioValidatorTest {
    @Test void genreDeletedAfterInitialValidationCannotSilentlyDisappearFromSnapshot() {
        GenreRepository genres = mock(GenreRepository.class);
        when(genres.findAllById(Set.of(42L))).thenReturn(List.of());
        var validator = new ScenarioValidator(new CriterionRules(Clock.systemUTC()), genres);
        assertThatThrownBy(() -> validator.preferredSnapshots(Set.of(42L)))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getStatus().value()).isEqualTo(400);
                    assertThat(error.getFieldErrors()).containsKey("preferredGenreIds");
                });
    }
}
