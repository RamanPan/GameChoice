package ru.coursework.gameselector.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.controller.view.UiPresentation;

class UiPresentationTest {
    private final UiPresentation ui = new UiPresentation();

    @Test
    void roundsOnlyForDisplayAndPreservesMissingValues() {
        var original = new BigDecimal("1.23456789");
        assertThat(ui.number(original)).isEqualTo("1,235");
        assertThat(original.toPlainString()).isEqualTo("1.23456789");
        assertThat(ui.number(new BigDecimal("-1.2345"))).isEqualTo("-1,235");
        assertThat(ui.number(2026)).isEqualTo("2026");
        assertThat(ui.number(null)).isEqualTo("нет данных");
        var json = new ObjectMapper();
        assertThat(ui.number(json.nullNode())).isEqualTo("нет данных");
        assertThat(ui.number(json.valueToTree(new BigDecimal("0.0001234")))).isEqualTo("0");
    }

    @Test
    void formatsDatesWithOnlyDateHoursAndMinutes() {
        assertThat(ui.date(Instant.parse("2026-11-13T23:45:12Z"))).isEqualTo("13.11.2026 23:45");
        assertThat(ui.date(null)).isEqualTo("нет данных");
    }

    @Test
    void showsShortRolePlayingLabelsInPreferences() {
        assertThat(ui.preferenceGenre("RPG")).isEqualTo("RPG");
        assertThat(ui.preferenceGenre("JRPG")).isEqualTo("JRPG");
        assertThat(ui.preferenceGenre("JRPG — японские ролевые игры")).isEqualTo("JRPG");
        assertThat(ui.preferenceGenre("Action RPG")).isEqualTo("Ролевые экшены");
    }

    @Test
    void displaysAllGameModesInRussian() {
        assertThat(ui.modes(List.of("SINGLE_PLAYER", "COOPERATIVE", "MULTIPLAYER")))
                .isEqualTo("Одиночная игра, Совместная игра, Многопользовательская игра");
        assertThat(ui.modes(List.of())).isEqualTo("нет данных");
    }

    @Test
    void localizesCatalogAndSnapshotLabels() {
        assertThat(ui.genre("RPG")).isEqualTo("Ролевые игры");
        assertThat(ui.genre("Strategy")).isEqualTo("Стратегии");
        assertThat(ui.genre("JRPG")).isEqualTo("JRPG");
        assertThat(ui.genre("jrpg")).isEqualTo("JRPG");
        assertThat(ui.genre("JRPG — японские ролевые игры")).isEqualTo("JRPG");
        assertThat(ui.genre("Shooter")).isEqualTo("Шутеры");
        assertThat(ui.genre("Metroidvania")).isEqualTo("Метроидвании");
        assertThat(ui.genre("Авторский жанр")).isEqualTo("Авторский жанр");
        assertThat(ui.platforms(List.of("WINDOWS", "PS5", "NINTENDO_SWITCH"))).isEqualTo("PC, PS5, Nintendo Switch");
        assertThat(ui.language("ru")).isEqualTo("Русский");
        assertThat(ui.languages(List.of("ru", "de", "ja"))).isEqualTo("Русский, Японский");
        assertThat(ui.platform("NINTENDO_SWITCH_2")).isEqualTo("Nintendo Switch 2");
    }

    @Test
    void localizesResultStatuses() {
        assertThat(ui.status(ru.coursework.gameselector.enums.selection.SelectionStatus.SUCCESS)).isEqualTo("Успешно");
        assertThat(ui.status(ru.coursework.gameselector.enums.selection.SelectionStatus.NO_ALTERNATIVES))
                .isEqualTo("Нет подходящих игр");
        assertThat(ui.status(ru.coursework.gameselector.enums.selection.SelectionStatus.ERROR)).isEqualTo("Ошибка");
    }
}
