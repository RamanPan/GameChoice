package ru.coursework.gameselector.exception;

import java.util.Map;

public class InvalidCriterionException extends IllegalArgumentException {
    private final Map<String, String> fieldErrors;

    public InvalidCriterionException(Map<String, String> fields) {
        super("Invalid criterion");
        fieldErrors = Map.copyOf(fields);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
