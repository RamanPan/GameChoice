package ru.coursework.gameselector.repository.projection.catalog;

/** Возвращает сведения об одном жанре игры при пакетной загрузке карточек. */
public interface GameGenreRow {
    Long getGameId();

    Long getGenreId();

    String getName();

    long getVersion();
}
