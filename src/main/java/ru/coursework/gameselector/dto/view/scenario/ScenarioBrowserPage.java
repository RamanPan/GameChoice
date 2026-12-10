package ru.coursework.gameselector.dto.view.scenario;

import java.util.*;
import ru.coursework.gameselector.dto.response.scenario.ScenarioPageResponse;

public record ScenarioBrowserPage(ScenarioPageResponse page, Map<UUID, Long> activeCounts) {
    public ScenarioBrowserPage {
        activeCounts = Map.copyOf(activeCounts);
    }
}
