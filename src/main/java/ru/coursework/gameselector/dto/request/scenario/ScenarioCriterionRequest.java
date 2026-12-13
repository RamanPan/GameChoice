package ru.coursework.gameselector.dto.request.scenario;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;
import ru.coursework.gameselector.json.catalog.CatalogIntegerDeserializer;

/** Описывает цель одного критерия, её вес и признак включения в расчёт. */
public record ScenarioCriterionRequest(
        @NotNull CriterionCode code,
        @NotNull GoalType goalType,
        @NotNull Boolean enabled,
        @NotNull @Min(1) @Max(5) @JsonDeserialize(using = CatalogIntegerDeserializer.class) Integer weight,
        BigDecimal target,
        BigDecimal min,
        BigDecimal max) {}
