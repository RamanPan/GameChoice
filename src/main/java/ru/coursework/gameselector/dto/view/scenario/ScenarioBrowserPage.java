package ru.coursework.gameselector.dto.view.scenario;

import java.util.*;
import ru.coursework.gameselector.dto.response.scenario.ScenarioPageResponse;

/** Дополняет страницу сценариев количеством активных целей каждого сценария. */
public record ScenarioBrowserPage(ScenarioPageResponse page, Map<UUID, Long> activeCounts) {
    public ScenarioBrowserPage {
        activeCounts = Map.copyOf(activeCounts);
    }
}
