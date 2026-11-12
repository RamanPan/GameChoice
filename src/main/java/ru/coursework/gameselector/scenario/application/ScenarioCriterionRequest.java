package ru.coursework.gameselector.scenario.application;

import java.math.BigDecimal;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import ru.coursework.gameselector.catalog.application.json.CatalogIntegerDeserializer;
import ru.coursework.gameselector.scenario.domain.*;

public record ScenarioCriterionRequest(@NotNull CriterionCode code, @NotNull GoalType goalType,
        @NotNull Boolean enabled,
        @NotNull @Min(1) @Max(5) @JsonDeserialize(using = CatalogIntegerDeserializer.class) Integer weight,
        BigDecimal target, BigDecimal min, BigDecimal max) {
    public CriterionGoal toGoal() { return new CriterionGoal(code, goalType, enabled, weight, target, min, max); }
}
