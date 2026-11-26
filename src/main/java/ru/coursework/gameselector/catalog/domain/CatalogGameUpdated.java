package ru.coursework.gameselector.catalog.domain;

/** Local notification without account data or mutable entity references. */
public record CatalogGameUpdated(long gameId, String operation) { }
