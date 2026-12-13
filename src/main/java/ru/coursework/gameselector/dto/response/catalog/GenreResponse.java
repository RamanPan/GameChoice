package ru.coursework.gameselector.dto.response.catalog;

/** Представляет жанр его идентификатором и названием. */
public record GenreResponse(Long id, String name, long version) {}
