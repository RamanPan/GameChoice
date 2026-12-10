package ru.coursework.gameselector.event;

/** Local notification without account data or mutable entity references. */
public record CatalogGameUpdated(long gameId, String operation) {}
