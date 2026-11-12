package ru.coursework.gameselector.scenario.application;
import java.util.*;
public record ScenarioBrowserPage(ScenarioPageResponse page,Map<UUID,Long> activeCounts){
    public ScenarioBrowserPage{activeCounts=Map.copyOf(activeCounts);}
}
