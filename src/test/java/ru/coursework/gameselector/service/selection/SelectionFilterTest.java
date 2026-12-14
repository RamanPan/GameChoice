package ru.coursework.gameselector.service.selection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static ru.coursework.gameselector.enums.scenario.CriterionCode.GENRE_MATCH;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.dto.response.catalog.GameResponse;
import ru.coursework.gameselector.dto.response.catalog.GenreResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse.CriterionResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse.GenreSnapshot;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.model.scenario.CriterionGoal;
import ru.coursework.gameselector.service.scenario.PreparedScenario;

class SelectionFilterTest {
    private final GenreResponse rpg = new GenreResponse(1L, "RPG", 0);
    private final GenreResponse action = new GenreResponse(2L, "Action", 0);
    private final GenreResponse strategy = new GenreResponse(3L, "Strategy", 0);

    @Test
    void measuresShareOfGameGenresRegardlessOfExtraPreferences() {
        var game = mock(GameResponse.class);
        when(game.genres()).thenReturn(List.of(rpg, action));
        assertThat(score(game, strategy)).isEqualByComparingTo("0");
        assertThat(score(game, rpg)).isEqualByComparingTo("50");
        assertThat(score(game, rpg, strategy)).isEqualByComparingTo("50");
        assertThat(score(game, rpg, action, strategy)).isEqualByComparingTo("100");
    }

    @Test
    void missingGameGenresExcludeCandidateWhenGenreMatchIsRequired() {
        var game = mock(GameResponse.class);
        when(game.genres()).thenReturn(List.of());
        var result = evaluate(game, rpg);
        assertThat(result.candidates()).isEmpty();
        assertThat(result.excluded().getFirst().reasons()).containsExactly("MISSING_GENRE_MATCH");
    }

    private BigDecimal score(GameResponse game, GenreResponse... preferred) {
        return evaluate(game, preferred).candidates().getFirst().values().get(GENRE_MATCH);
    }

    private SelectionFilter.Evaluated evaluate(GameResponse game, GenreResponse... preferred) {
        var hundred = BigDecimal.valueOf(100);
        var goal = new CriterionGoal(GENRE_MATCH, GENRE_MATCH.goalType(), true, 1, hundred, null, null);
        var genres = List.of(preferred).stream()
                .map(g -> new GenreSnapshot(g.id(), g.name()))
                .toList();
        var scenario = new PreparedScenario(
                UUID.randomUUID(), 0, "Genres", List.of(new CriterionResponse(goal, hundred)), genres, ScenarioFilters.empty());
        return new SelectionFilter().evaluate(scenario, List.of(game));
    }
}
