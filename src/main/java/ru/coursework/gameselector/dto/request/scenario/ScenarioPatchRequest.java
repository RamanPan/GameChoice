package ru.coursework.gameselector.dto.request.scenario;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Set;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;
import ru.coursework.gameselector.json.catalog.CatalogLongDeserializer;

/** Задаёт изменения сценария и ожидаемую версию для защиты от одновременного редактирования. */
public class ScenarioPatchRequest {
    @NotNull
    @PositiveOrZero
    @JsonDeserialize(using = CatalogLongDeserializer.class)
    private Long version;

    @Size(max = 200)
    private String name;

    @Size(max = 8)
    private List<@NotNull @Valid ScenarioCriterionRequest> criteria;

    @Size(max = 100)
    private Set<@NotNull @Positive Long> preferredGenreIds;

    @Valid private ScenarioFilters filters;

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long value) {
        version = value;
    }

    public String getName() {
        return name;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setName(String value) {
        name = value;
    }

    public List<ScenarioCriterionRequest> getCriteria() {
        return criteria;
    }

    @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
    public void setCriteria(List<ScenarioCriterionRequest> value) {
        criteria = List.copyOf(value);
    }

    public Set<Long> getPreferredGenreIds() {
        return preferredGenreIds;
    }

    @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
    @JsonDeserialize(contentUsing = CatalogLongDeserializer.class)
    public void setPreferredGenreIds(Set<Long> value) {
        preferredGenreIds = Set.copyOf(value);
    }

    public ScenarioFilters getFilters() {
        return filters;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setFilters(ScenarioFilters value) {
        filters = value;
    }
}
