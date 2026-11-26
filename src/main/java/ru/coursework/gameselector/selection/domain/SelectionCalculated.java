package ru.coursework.gameselector.selection.domain;

import java.util.UUID;

/** Published inside the result write transaction; handled only after commit. */
public record SelectionCalculated(UUID resultId, SelectionStatus status, int rankedCount) { }
