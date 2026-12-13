package ru.coursework.gameselector.dto.response.catalog;

import java.util.List;

public record CatalogPageResponse(
        List<GameCardResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        List<String> sort) {}
