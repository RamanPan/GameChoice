package ru.coursework.gameselector.event;

import java.util.UUID;
import ru.coursework.gameselector.enums.selection.SelectionStatus;

/**
 * Сообщает о записи результата подбора в текущей транзакции. Обработчик журналирует событие после фиксации
 * изменений.
 */
public record SelectionCalculated(UUID resultId, SelectionStatus status, int rankedCount) {}
