package ru.coursework.gameselector.mapper.selection;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.coursework.gameselector.dto.response.selection.SelectionHistoryResponse;
import ru.coursework.gameselector.dto.response.selection.SelectionResponse;
import ru.coursework.gameselector.entity.selection.ResultItemEntity;
import ru.coursework.gameselector.entity.selection.SelectionResultEntity;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Преобразует сохранённые результаты в сводки истории и подробные позиции рейтинга. */
@Mapper(config = MappingConfig.class)
public interface SelectionMapper {
    @Mapping(target = "scenarioId", source = "originalScenarioId")
    @Mapping(target = "selectedGameId", source = "selectedGameOriginalId")
    SelectionHistoryResponse.Summary summary(SelectionResultEntity result);

    @Mapping(target = "gameId", source = "item.originalGameId")
    @Mapping(target = "game", source = "item.gameSnapshot")
    @Mapping(target = "actualValues", source = "item.actualValues")
    @Mapping(target = "deviationsByCriterion", source = "item.deviations")
    @Mapping(target = "limitingCriteria", source = "limitingCriteria")
    SelectionResponse.Alternative alternative(ResultItemEntity item, List<String> limitingCriteria);

    @Mapping(target = "scenarioId", source = "result.originalScenarioId")
    @Mapping(target = "selectedGameId", source = "result.selectedGameOriginalId")
    @Mapping(target = "snapshot", source = "result.snapshot")
    @Mapping(target = "exclusions", source = "result.exclusionReasons")
    @Mapping(target = "winner", source = "winner")
    @Mapping(target = "reasonCounts", source = "reasonCounts")
    @Mapping(target = "ranking", source = "ranking")
    SelectionResponse response(
            SelectionResultEntity result,
            JsonNode winner,
            Map<String, Long> reasonCounts,
            List<SelectionResponse.Alternative> ranking);
}
