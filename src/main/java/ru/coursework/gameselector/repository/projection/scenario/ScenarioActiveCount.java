package ru.coursework.gameselector.repository.projection.scenario;

import java.util.UUID;

public interface ScenarioActiveCount {
    UUID getScenarioId();

    Long getActiveCount();
}
