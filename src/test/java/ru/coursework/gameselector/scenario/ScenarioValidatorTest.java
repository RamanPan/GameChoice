package ru.coursework.gameselector.scenario;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.validation.scenario.CriterionRules;
import ru.coursework.gameselector.validation.scenario.ScenarioValidator;

class ScenarioValidatorTest {
    @Test
    void genreDeletedAfterInitialValidationCannotSilentlyDisappearFromSnapshot() {
        GenreRepository genres = mock(GenreRepository.class);
        when(genres.findAllById(Set.of(42L))).thenReturn(List.of());
        var validator = new ScenarioValidator(new CriterionRules(Clock.systemUTC()), genres);
        assertThatThrownBy(() -> validator.preferredSnapshots(Set.of(42L)))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        error -> {
                            assertThat(error.getStatus().value()).isEqualTo(400);
                            assertThat(error.getFieldErrors()).containsKey("preferredGenreIds");
                        });
    }
}
