package ru.coursework.gameselector.controller.view.selection;

import java.util.*;
import ru.coursework.gameselector.dto.response.selection.SelectionResponse;

/** Готовит цели и выбранные позиции сохранённого рейтинга для страницы сравнения. */
public final class ResultPresentation {
    private ResultPresentation() {}

    /** Содержит подпись, единицу измерения и отформатированное целевое значение критерия. */
    public record Goal(String code, String label, String unit, String type, String target) {}

    public static List<Goal> goals(SelectionResponse result) {
        List<Goal> goals = new ArrayList<>();
        var ui = new ru.coursework.gameselector.controller.view.UiPresentation();
        for (var entry : result.snapshot().path("criterionGoals")) {
            var goal = entry.has("goal") ? entry.path("goal") : entry;
            String code = goal.path("code").asText();
            String label =
                    switch (code) {
                        case "PRICE_RUB" -> "Стоимость";
                        case "PLAYER_RATING" -> "Отзывы игроков";
                        case "CRITIC_RATING" -> "Оценка критиков";
                        case "MAIN_STORY_HOURS" -> "Прохождение";
                        case "GENRE_MATCH" -> "Жанровое соответствие";
                        case "DIFFICULTY" -> "Сложность";
                        case "RELEASE_YEAR" -> "Год выпуска";
                        case "DISK_GB" -> "Место на диске";
                        default -> code;
                    };
            String unit =
                    switch (code) {
                        case "PRICE_RUB" -> "RUB";
                        case "PLAYER_RATING", "GENRE_MATCH" -> "%";
                        case "CRITIC_RATING" -> "баллы 0–100";
                        case "MAIN_STORY_HOURS" -> "часы";
                        case "DIFFICULTY" -> "шкала 1–5";
                        case "RELEASE_YEAR" -> "год";
                        case "DISK_GB" -> "ГБ";
                        default -> "";
                    };
            String type = goal.path("goalType").asText();
            String target =
                    type.equals("RANGE")
                            ? ui.number(goal.path("min")) + " … " + ui.number(goal.path("max"))
                            : ui.number(goal.path("target"));
            if (!goal.has("enabled") || goal.path("enabled").asBoolean()) {
                goals.add(new Goal(code, label, unit, type, target));
            }
        }
        return List.copyOf(goals);
    }

    /**
     * Отбирает игры из одного сохранённого результата, сохраняя порядок рейтинга независимо от порядка
     * выбора.
     *
     * @param result расчёт, из которого пользователь выбирает игры
     * @param ids идентификаторы от трёх до пяти различных игр этого рейтинга
     * @return позиции рейтинга для сравнительной таблицы
     */
    public static List<SelectionResponse.Alternative> comparison(SelectionResponse result, List<Long> ids) {
        if (ids == null || ids.size() < 3 || ids.size() > 5 || new HashSet<>(ids).size() != ids.size()) throw invalid();
        Set<Long> chosen = new HashSet<>(ids);
        var rows = result.ranking().stream().filter(row -> chosen.contains(row.gameId())).toList();
        if (rows.size() != ids.size()) throw invalid();
        return rows;
    }

    private static ru.coursework.gameselector.exception.ApiException invalid() {
        return new ru.coursework.gameselector.exception.ApiException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "INVALID_COMPARISON",
                "Выберите от трёх до пяти разных игр именно из этого результата.");
    }
}
