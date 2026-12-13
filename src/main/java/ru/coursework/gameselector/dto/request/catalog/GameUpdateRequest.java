package ru.coursework.gameselector.dto.request.catalog;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import ru.coursework.gameselector.json.catalog.CatalogLongDeserializer;

/** Передаёт новое состояние карточки и версию игры, которую редактировал администратор. */
public class GameUpdateRequest extends GameWriteRequest {
    @NotNull
    @PositiveOrZero
    @JsonDeserialize(using = CatalogLongDeserializer.class)
    private Long version;

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
