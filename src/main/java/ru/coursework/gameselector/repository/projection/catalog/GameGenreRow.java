package ru.coursework.gameselector.repository.projection.catalog;

public interface GameGenreRow {
    Long getGameId();

    Long getGenreId();

    String getName();

    long getVersion();
}
