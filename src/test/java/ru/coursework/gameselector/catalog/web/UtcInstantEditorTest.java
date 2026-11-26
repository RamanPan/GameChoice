package ru.coursework.gameselector.catalog.web;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UtcInstantEditorTest {
    @Test void roundTripsBrowserDatesInUtcWithoutZ() {
        var editor = new UtcInstantEditor();
        editor.setAsText("2026-11-13T16:30");
        assertThat(editor.getValue()).isEqualTo(Instant.parse("2026-11-13T16:30:00Z"));
        assertThat(editor.getAsText()).isEqualTo("2026-11-13T16:30:00");
        editor.setAsText("2026-11-13T16:30:00Z");
        assertThat(editor.getAsText()).isEqualTo("2026-11-13T16:30:00");
        editor.setAsText("");
        assertThat(editor.getValue()).isNull();
        assertThat(editor.getAsText()).isEmpty();
        assertThatThrownBy(() -> editor.setAsText("2026-02-30T16:30"))
                .isInstanceOf(java.time.DateTimeException.class);
    }
}
