package ru.coursework.gameselector.model.catalog;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Сопоставляет кодам из каталога и снимков результатов подписи для интерфейса. */
public final class CatalogLabels {
    public static final List<String> VISIBLE_LANGUAGES = List.of("ru", "en", "es", "ja", "zh", "pl");
    private static final Map<String, String> LANGUAGES =
            Map.of(
                    "ru",
                    "Русский",
                    "en",
                    "Английский",
                    "es",
                    "Испанский",
                    "ja",
                    "Японский",
                    "zh",
                    "Китайский",
                    "pl",
                    "Польский");
    private static final Map<String, String> GENRES =
            Map.ofEntries(
                    Map.entry("action", "Экшен"),
                    Map.entry("adventure", "Приключения"),
                    Map.entry("rpg", "Ролевые игры"),
                    Map.entry("role-playing", "Ролевые игры"),
                    Map.entry("strategy", "Стратегии"),
                    Map.entry("casual", "Казуальные игры"),
                    Map.entry("indie", "Инди"),
                    Map.entry("simulation", "Симуляторы"),
                    Map.entry("racing", "Гонки"),
                    Map.entry("sports", "Спорт"),
                    Map.entry("puzzle", "Головоломки"),
                    Map.entry("shooter", "Шутеры"),
                    Map.entry("horror", "Ужасы"),
                    Map.entry("survival", "Выживание"),
                    Map.entry("platformer", "Платформеры"),
                    Map.entry("fighting", "Файтинги"),
                    Map.entry("jrpg", "JRPG"),
                    Map.entry("jrpg — японские ролевые игры", "JRPG"),
                    Map.entry("fps", "Шутеры от первого лица"),
                    Map.entry("third-person shooter", "Шутеры от третьего лица"),
                    Map.entry("action rpg", "Ролевые экшены"),
                    Map.entry("tactical rpg", "Тактические RPG"),
                    Map.entry("crpg", "Классические компьютерные RPG"),
                    Map.entry("turn-based rpg", "Пошаговые RPG"),
                    Map.entry("metroidvania", "Метроидвании"),
                    Map.entry("roguelike", "Рогалики"),
                    Map.entry("roguelite", "Роглайты"),
                    Map.entry("soulslike", "Соулслайки"),
                    Map.entry("open world", "Открытый мир"),
                    Map.entry("stealth", "Стелс"),
                    Map.entry("card game", "Карточные игры"),
                    Map.entry("deckbuilder", "Коллекционирование колоды"),
                    Map.entry("turn-based strategy", "Пошаговые стратегии"),
                    Map.entry("real-time strategy", "Стратегии в реальном времени"),
                    Map.entry("grand strategy", "Глобальные стратегии"),
                    Map.entry("sandbox", "Песочницы"),
                    Map.entry("colony sim", "Симуляторы колонии"),
                    Map.entry("automation", "Автоматизация"),
                    Map.entry("farming sim", "Симуляторы фермы"),
                    Map.entry("walking sim", "Исследовательские приключения"),
                    Map.entry("visual novel", "Визуальные новеллы"),
                    Map.entry("rhythm", "Ритм-игры"));

    private CatalogLabels() {}

    public static String genre(String name) {
        return name == null ? "нет данных" : GENRES.getOrDefault(name.toLowerCase(Locale.ROOT), name);
    }

    public static String language(String code) {
        return LANGUAGES.getOrDefault(code, code);
    }

    public static String mode(String code) {
        return switch (code) {
            case "SINGLE_PLAYER" -> "Одиночная игра";
            case "COOPERATIVE" -> "Совместная игра";
            case "MULTIPLAYER" -> "Многопользовательская игра";
            default -> code;
        };
    }

    public static String platform(String code) {
        return switch (code) {
            case "WINDOWS", "PC" -> "PC";
            case "LINUX" -> "PC (Linux)";
            case "MACOS" -> "PC (macOS)";
            case "PS5" -> "PS5";
            case "PS4" -> "PS4";
            case "PS3" -> "PS3";
            case "PS_VITA" -> "PS Vita";
            case "XBOX_360" -> "Xbox 360";
            case "XBOX_SERIES" -> "Xbox Series X|S";
            case "XBOX_ONE" -> "Xbox One";
            case "NINTENDO_SWITCH" -> "Nintendo Switch";
            case "NINTENDO_SWITCH_2" -> "Nintendo Switch 2";
            default -> code;
        };
    }
}
