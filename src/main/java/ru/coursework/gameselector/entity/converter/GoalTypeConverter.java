package ru.coursework.gameselector.entity.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.coursework.gameselector.enums.scenario.GoalType;

/** Сопоставляет тип цели с его строковым представлением в существующей схеме базы данных. */
@Converter
public class GoalTypeConverter implements AttributeConverter<GoalType, String> {
    @Override
    public String convertToDatabaseColumn(GoalType value) {
        if (value == null) {
            return null;
        }
        return switch (value) {
            case UPPER -> "UPPER_BOUND";
            case LOWER -> "LOWER_BOUND";
            case EXACT, RANGE -> value.name();
        };
    }

    @Override
    public GoalType convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }
        return switch (value) {
            case "UPPER_BOUND" -> GoalType.UPPER;
            case "LOWER_BOUND" -> GoalType.LOWER;
            case "EXACT" -> GoalType.EXACT;
            case "RANGE" -> GoalType.RANGE;
            default -> throw new IllegalArgumentException("Unknown persisted goal type");
        };
    }
}
