package ru.coursework.gameselector.scenario.application;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.scenario.domain.*;
import ru.coursework.gameselector.scenario.infrastructure.persistence.*;

@Component
public class ScenarioMapper {
    private final ObjectMapper json;
    private final CriterionScalePolicy scales;
    private final ScenarioValidator validator;
    public ScenarioMapper(ObjectMapper json, CriterionScalePolicy scales, ScenarioValidator validator) {
        this.json = json; this.scales = scales; this.validator = validator;
    }
    public CriterionGoal goal(ScenarioCriterionEntity row) {
        return new CriterionGoal(row.getCode(), row.getGoalType(), row.isEnabled(), row.getWeight(),
                row.getTargetValue(), row.getMinValue(), row.getMaxValue());
    }
    public List<CriterionGoal> goals(SelectionScenarioEntity scenario) {
        return scenario.getCriteria().stream().map(this::goal).sorted(Comparator.comparing(CriterionGoal::code)).toList();
    }
    public ScenarioFilters filters(SelectionScenarioEntity scenario) { return json.convertValue(scenario.getFilters(), ScenarioFilters.class); }
    public JsonNode filtersJson(ScenarioFilters filters) {
        try {
            // Use the same numeric node types as a JSONB reload (e.g. small genre IDs are IntNode).
            // valueToTree on Set<Long> creates LongNode and causes spurious Hibernate dirty/version updates.
            return json.readTree(json.writeValueAsString(filters));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot encode validated scenario filters", error);
        }
    }
    public Set<Long> preferredIds(SelectionScenarioEntity scenario) {
        return scenario.getPreferredGenres().stream().map(PreferredGenreSnapshot::getId).collect(Collectors.toUnmodifiableSet());
    }
    public ScenarioResponse response(SelectionScenarioEntity scenario) {
        var goals = goals(scenario);
        var filters = filters(scenario);
        var issues = validator.issues(goals, preferredIds(scenario), filters, true);
        var criteria = goals.stream().map(goal -> {
            java.math.BigDecimal scale = null;
            try { scale = scales.scale(goal); } catch (InvalidCriterionException ignored) {
                // A legacy invalid row is readable as an unready draft; never send it to calculation.
            }
            return new ScenarioResponse.CriterionResponse(goal, scale);
        }).toList();
        var preferred = scenario.getPreferredGenres().stream().sorted(Comparator.comparing(PreferredGenreSnapshot::getId))
                .map(genre -> new ScenarioResponse.GenreSnapshot(genre.getId(), genre.getName())).toList();
        return new ScenarioResponse(scenario.getId(), scenario.getName(), scenario.getVersion(),
                scenario.getAudit().getCreatedAt(), scenario.getAudit().getUpdatedAt(), criteria, preferred, filters,
                new ScenarioResponse.Readiness(issues.isEmpty(), validator.activeCount(goals), ScenarioValidator.MINIMUM_ACTIVE, issues));
    }
    public ScenarioPageResponse.Summary summary(SelectionScenarioEntity scenario) {
        return new ScenarioPageResponse.Summary(scenario.getId(), scenario.getName(), scenario.getVersion(),
                scenario.getAudit().getCreatedAt(), scenario.getAudit().getUpdatedAt());
    }
}
