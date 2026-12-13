package ru.coursework.gameselector.repository.projection.catalog;

/** Связывает идентификатор игры с кодом платформы при загрузке страницы каталога. */
public interface GamePlatformRow {
    Long getGameId();

    String getCode();
}
