--liquibase formatted sql
--changeset gameselector:009-expanded-genres
-- Preserve existing IDs and administrator-defined names, including Russian aliases.
INSERT INTO genres(name)
SELECT seed.name FROM (VALUES
    ('Shooter', 'Шутеры'),
    ('FPS', 'Шутеры от первого лица'),
    ('Third-Person Shooter', 'Шутеры от третьего лица'),
    ('JRPG', 'JRPG — японские ролевые игры'),
    ('Action RPG', 'Ролевые экшены'),
    ('Tactical RPG', 'Тактические RPG'),
    ('CRPG', 'Классические компьютерные RPG'),
    ('Turn-Based RPG', 'Пошаговые RPG'),
    ('Metroidvania', 'Метроидвании'),
    ('Roguelike', 'Рогалики'),
    ('Roguelite', 'Роглайты'),
    ('Soulslike', 'Соулслайки'),
    ('Open World', 'Открытый мир'),
    ('Stealth', 'Стелс'),
    ('Survival', 'Выживание'),
    ('Horror', 'Ужасы'),
    ('Puzzle', 'Головоломки'),
    ('Platformer', 'Платформеры'),
    ('Card Game', 'Карточные игры'),
    ('Deckbuilder', 'Коллекционирование колоды'),
    ('Turn-Based Strategy', 'Пошаговые стратегии'),
    ('Real-Time Strategy', 'Стратегии в реальном времени'),
    ('Grand Strategy', 'Глобальные стратегии'),
    ('Sandbox', 'Песочницы'),
    ('Colony Sim', 'Симуляторы колонии'),
    ('Automation', 'Автоматизация'),
    ('Farming Sim', 'Симуляторы фермы'),
    ('Walking Sim', 'Исследовательские приключения'),
    ('Racing', 'Гонки'),
    ('Sports', 'Спорт'),
    ('Fighting', 'Файтинги'),
    ('Visual Novel', 'Визуальные новеллы'),
    ('Rhythm', 'Ритм-игры')
) AS seed(name,label)
WHERE NOT EXISTS (SELECT 1 FROM genres existing
    WHERE lower(existing.name) IN (lower(seed.name),lower(seed.label)));
