package ru.coursework.gameselector.event;

/** Описывает операцию с игрой для локальных обработчиков без передачи сущности и данных учётной записи. */
public record CatalogGameUpdated(long gameId, String operation) {}
