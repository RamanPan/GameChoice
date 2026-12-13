package ru.coursework.gameselector.exception;

/** Сообщает причину сбоя при запуске расчётного модуля или обмене данными с ним. */
public class SelectionEngineException extends RuntimeException {
    /** Указывает причину отказа расчётного модуля для обработки на стороне Java. */
    public enum Reason {
        BUSY,
        INPUT,
        TIMEOUT,
        PROCESS,
        OUTPUT,
        CLOSED
    }

    private final Reason reason;

    public SelectionEngineException(Reason reason) {
        super("Selection engine unavailable: " + reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
