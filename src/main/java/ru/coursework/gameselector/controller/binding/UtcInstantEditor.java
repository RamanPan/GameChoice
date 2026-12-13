package ru.coursework.gameselector.controller.binding;

import java.beans.PropertyEditorSupport;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Интерпретирует значение поля {@code datetime-local} как время UTC согласно подписи формы. */
public final class UtcInstantEditor extends PropertyEditorSupport {
    @Override
    public void setAsText(String text) {
        if (text == null || text.isBlank()) {
            setValue(null);
            return;
        }
        String value = text.strip();
        setValue(value.endsWith("Z") ? Instant.parse(value) : LocalDateTime.parse(value).toInstant(ZoneOffset.UTC));
    }

    @Override
    public String getAsText() {
        return getValue() == null
                ? ""
                : DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
                        .withZone(ZoneOffset.UTC)
                        .format((Instant) getValue());
    }
}
