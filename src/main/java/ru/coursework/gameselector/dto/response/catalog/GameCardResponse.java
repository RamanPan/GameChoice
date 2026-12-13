package ru.coursework.gameselector.dto.response.catalog;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Содержит данные для краткой карточки игры в результатах поиска. */
public record GameCardResponse(
        Long id,
        String title,
        String coverUrl,
        int releaseYear,
        BigDecimal priceRub,
        List<GenreResponse> genres,
        Integer playerRating,
        Integer criticRating,
        List<String> platforms,
        @JsonProperty("is_demo") boolean demo,
        String dataSource,
        Instant dataUpdatedAt) {}
