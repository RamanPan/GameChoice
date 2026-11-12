package ru.coursework.gameselector.catalog.infrastructure.persistence;

public record GameGenreRow(Long gameId, Long genreId, String name, long version) {
}
