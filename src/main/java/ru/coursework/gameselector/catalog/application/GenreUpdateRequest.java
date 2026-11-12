package ru.coursework.gameselector.catalog.application;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import ru.coursework.gameselector.catalog.application.json.CatalogLongDeserializer;

public record GenreUpdateRequest(@NotBlank @Size(max = 100) String name,
        @NotNull @PositiveOrZero @JsonDeserialize(using = CatalogLongDeserializer.class) Long version) {
}
