package ru.coursework.gameselector.mapper.scenario;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.AfterMapping;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.coursework.gameselector.dto.form.scenario.ScenarioForm;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCreateRequest;
import ru.coursework.gameselector.dto.request.scenario.ScenarioCriterionRequest;
import ru.coursework.gameselector.dto.response.profile.ProfileResponse;
import ru.coursework.gameselector.dto.response.scenario.ScenarioResponse;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.mapper.MappingConfig;

/** Связывает строки браузерной формы с настройками критериев сценария. */
@Mapper(config = MappingConfig.class)
public interface ScenarioFormMapper {
    @Mapping(target = "criteria", expression = "java(criteria(form))")
    @Mapping(target = "filters", source = "form")
    ScenarioCreateRequest toCreateRequest(ScenarioForm form);

    ScenarioFilters filters(ScenarioForm form);

    /** Копирует только предпочтения, сохраняя начальные настройки всех восьми критериев. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "preferredGenreIds", source = "preferredGenreIds")
    @Mapping(target = "allowedPlatforms", source = "preferredPlatforms")
    @Mapping(target = "allowedLanguages", source = "preferredLanguages")
    ScenarioForm fromProfile(ProfileResponse profile);

    @Mapping(target = "rows", ignore = true)
    @Mapping(target = "preferredGenreIds", source = "preferredGenres")
    @Mapping(target = "allowedPlatforms", source = "filters.allowedPlatforms")
    @Mapping(target = "allowedLanguages", source = "filters.allowedLanguages")
    @Mapping(target = "allowedModes", source = "filters.allowedModes")
    @Mapping(target = "allowedAgeRatings", source = "filters.allowedAgeRatings")
    @Mapping(target = "excludedGenreIds", source = "filters.excludedGenreIds")
    ScenarioForm fromResponse(ScenarioResponse source);

    default Set<Long> preferredGenreIds(List<ScenarioResponse.GenreSnapshot> genres) {
        return genres.stream().map(ScenarioResponse.GenreSnapshot::id).collect(Collectors.toCollection(HashSet::new));
    }

    default List<ScenarioCriterionRequest> criteria(ScenarioForm form) {
        return form.getRows().stream()
                .filter(ScenarioForm.Row::isConfigured)
                .map(row ->
                        new ScenarioCriterionRequest(
                                row.getCode(),
                                row.getCode().goalType(),
                                row.isEnabled(),
                                row.getWeight(),
                                row.getTarget(),
                                row.getMin(),
                                row.getMax()))
                .toList();
    }

    @AfterMapping
    default void restoreRows(ScenarioResponse source, @MappingTarget ScenarioForm form) {
        form.getRows().forEach(row -> row.setEnabled(false));
        for (var entry : source.criteria()) {
            var goal = entry.goal();
            var row = form.getRows().get(goal.code().ordinal());
            row.setEnabled(goal.enabled());
            row.setWeight(goal.weight());
            row.setTarget(goal.target());
            row.setMin(goal.min());
            row.setMax(goal.max());
        }
    }
}
