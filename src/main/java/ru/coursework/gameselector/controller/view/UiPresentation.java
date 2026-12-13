package ru.coursework.gameselector.controller.view;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.model.catalog.CatalogLabels;

/** Форматирует значения для отображения в HTML-шаблонах. */
@Component("ui")
public class UiPresentation {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneOffset.UTC);

    public String number(Object value) {
        if (value == null || value instanceof JsonNode node && (node.isNull() || node.isMissingNode())) {
            return "нет данных";
        }
        String text = value instanceof JsonNode node ? node.asText() : value.toString();
        if (text.isBlank()) {
            return "нет данных";
        }
        return new BigDecimal(text)
                .setScale(3, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ',');
    }

    public String date(Instant value) {
        return value == null ? "нет данных" : DATE.format(value);
    }

    public String genre(String value) {
        return CatalogLabels.genre(value);
    }

    /** В предпочтениях профиля дополнительно сокращает название RPG. */
    public String preferenceGenre(String value) {
        String label = genre(value);
        return label.equalsIgnoreCase(CatalogLabels.genre("RPG")) ? "RPG" : label;
    }

    public String language(String value) {
        return CatalogLabels.language(value);
    }

    public String platform(String value) {
        return CatalogLabels.platform(value);
    }

    public String status(ru.coursework.gameselector.enums.selection.SelectionStatus value) {
        return switch (value) {
            case SUCCESS -> "Успешно";
            case NO_ALTERNATIVES -> "Нет подходящих игр";
            case ERROR -> "Ошибка";
        };
    }

    public String languages(Iterable<?> values) {
        return labels(values, true);
    }

    public String platforms(Iterable<?> values) {
        return labels(values, false);
    }

    public String modes(List<String> codes) {
        return codes.isEmpty() ? "нет данных" : String.join(", ", codes.stream().map(CatalogLabels::mode).toList());
    }

    private String labels(Iterable<?> values, boolean languages) {
        var labels = new ArrayList<String>();
        for (Object value : values) {
            String code = value instanceof JsonNode node ? node.asText() : value.toString();
            if (!languages || CatalogLabels.VISIBLE_LANGUAGES.contains(code)) {
                labels.add(languages ? language(code) : platform(code));
            }
        }
        return labels.isEmpty() ? "нет данных" : String.join(", ", labels);
    }
}
