package ru.coursework.gameselector.catalog.application;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import ru.coursework.gameselector.catalog.application.json.CatalogLongDeserializer;

public class GameUpdateRequest extends GameWriteRequest {
    @NotNull @PositiveOrZero
    @JsonDeserialize(using = CatalogLongDeserializer.class)
    private Long version;
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
