package ru.coursework.gameselector.event;

import java.util.UUID;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

/** Published inside the result write transaction; handled only after commit. */
public record SelectionCalculated(UUID resultId, SelectionStatus status, int rankedCount) {}
