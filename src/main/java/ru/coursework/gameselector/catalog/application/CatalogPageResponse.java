package ru.coursework.gameselector.catalog.application;

import java.util.List;

public record CatalogPageResponse(List<GameCardResponse> content, int page, int size, long totalElements,
        int totalPages, boolean first, boolean last, List<String> sort) {
}
