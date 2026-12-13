package ru.coursework.gameselector.exception;

public class SelectionEngineException extends RuntimeException {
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
