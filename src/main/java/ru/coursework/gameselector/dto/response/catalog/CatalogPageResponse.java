package ru.coursework.gameselector.dto.response.catalog;

import java.util.List;

/** Описывает найденные игры, применённую сортировку и границы текущей страницы. */
public record CatalogPageResponse(
        List<GameCardResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        List<String> sort) {}
