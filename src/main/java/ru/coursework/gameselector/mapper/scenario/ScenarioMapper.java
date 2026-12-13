package ru.coursework.gameselector.mapper.scenario;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCriterionRequest;
import ru.coursework.gameselector.dto.response.scenario.ScenarioPageResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.entity.embedded.scenario.PreferredGenreSnapshot;
import ru.coursework.gameselector.entity.scenario.ScenarioCriterionEntity;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.mapper.MappingConfig;
import ru.coursework.gameselector.model.scenario.CriterionGoal;

/** Преобразует настройки сценария между запросами, сущностями и представлениями для клиента. */
@Mapper(config = MappingConfig.class)
public interface ScenarioMapper {
    @Mapping(target = "target", source = "targetValue")
    @Mapping(target = "min", source = "minValue")
    @Mapping(target = "max", source = "maxValue")
    CriterionGoal goal(ScenarioCriterionEntity row);

    CriterionGoal goal(ScenarioCriterionRequest row);

    @Mapping(target = "createdAt", source = "audit.createdAt")
    @Mapping(target = "updatedAt", source = "audit.updatedAt")
    ScenarioPageResponse.Summary summary(SelectionScenarioEntity scenario);

    ScenarioResponse.GenreSnapshot genre(PreferredGenreSnapshot snapshot);

    @Mapping(target = "createdAt", source = "scenario.audit.createdAt")
    @Mapping(target = "updatedAt", source = "scenario.audit.updatedAt")
    @Mapping(target = "criteria", source = "criteria")
    @Mapping(target = "preferredGenres", source = "preferredGenres")
    @Mapping(target = "filters", source = "filters")
    @Mapping(target = "readiness", source = "readiness")
    ScenarioResponse response(
            SelectionScenarioEntity scenario,
            List<ScenarioResponse.CriterionResponse> criteria,
            List<ScenarioResponse.GenreSnapshot> preferredGenres,
            ScenarioFilters filters,
            ScenarioResponse.Readiness readiness);
}
