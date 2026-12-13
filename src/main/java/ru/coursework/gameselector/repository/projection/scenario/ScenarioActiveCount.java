package ru.coursework.gameselector.repository.projection.scenario;

import java.util.UUID;

/** Возвращает число активных критериев одного сценария для отображения в списке. */
public interface ScenarioActiveCount {
    UUID getScenarioId();

    Long getActiveCount();
}
