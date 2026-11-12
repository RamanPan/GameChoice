# ADR 0003: PostgreSQL, JPA и неизменяемая история

Дата: 2026-11-12. Статус: принято для этапа 2.

## Согласование с предыдущими документами

Исходный DOCX повторно прочитан; перечисленные сущности и восемь критериев
совпадают с этапом 1. Уточнения данного этапа:

- JPA entities размещаются в `<feature>.infrastructure.persistence`, а не
  в domain. Так сохраняется правило независимости domain от JPA из architecture.md.
  Имена имеют суффикс Entity; repositories находятся рядом. Связи между
  persistence-моделями направлены auth/catalog → profile/scenario → selection
  по смыслу зависимости: profile зависит от auth/catalog, scenario от auth,
  selection от auth/scenario/catalog; обратных коллекций между модулями нет.
- В каталоге `disk_gb > 0` по текущему заданию; это уточняет `actual ≥ 0`
  этапа 1. Цена может быть нулевой. Неизвестные оценки, длительность и сложность
  допускаются как NULL; критик с известной оценкой обязательно имеет источник/дату.
- Черновик сценария допускает 0–8 строк целей. Каждая строка имеет уникальный
  code, корректные тип/числа/вес. Полноту набора и ≥6 активных проверит application
  перед расчётом; row CHECK не может корректно выразить межстрочное ограничение.

## Типы и связи

UUID для User/SelectionScenario/SelectionResult, BIGINT identity для Game,
Genre, ScenarioCriterion, ResultItem; Role — строковый ключ USER/ADMIN.
Профиль использует UUID пользователя как PK/FK (@MapsId).
Деньги numeric(14,2), часы/диск numeric(14,3); цели и штрафы — numeric без
фиксированной scale, чтобы хранение не округляло результат ранжирования.
Оценки, годы, сложность и место в рейтинге — integer. Время — timestamptz/Instant.
Mutable aggregates имеют @Version, created_at/updated_at.

Жанры — справочник и join-таблицы; языки/платформы/режимы игры — Set<String>
в отдельных таблицах с уникальным ключом (game_id, value). Предпочтения языков,
платформ, характеристики ПК и составные фильтры — JSONB. Фильтры сохраняют
множественные значения и OR/AND-семантику из decision-model.md.
JSONB отображается штатным Hibernate @JdbcTypeCode(SqlTypes.JSON) + Jackson.
JSON-геттеры/сеттеры делают deepCopy; коллекции не выдаются изменяемыми наружу.

Normalized email хранится lowercase/trimmed и уникален; у жанра уникален
lower(name), имя без внешних пробелов. BCrypt хранится только в поле hash;
CHECK проверяет формат, а не криптографическую корректность хеша.
Роли USER/ADMIN — единственные начальные справочные данные, игры не добавляются.

## История и delete policy

SelectionResult и ResultItem — append-only в ORM (@Immutable, нет setters).
DB triggers запрещают DELETE и изменение содержимого, разрешая только установку live FK
в NULL при удалении исходной записи. Результат хранит original_scenario_id,
selected_game_original_id и полный snapshot; элемент — original_game_id,
game_snapshot, actual_values и deviations. Live FK scenario_id/selected_game_id/
game_id используют ON DELETE SET NULL. Значения original ID не являются FK.
Поэтому удаление игры/сценария сохраняет название, критерии, штрафы и порядок.
FK результата на (scenario_id, owner_id) гарантирует соответствие владельца.
Удаление пользователя с историей/сценариями запрещено (RESTRICT).
FK result_items → selection_results — RESTRICT; JPA cascade REMOVE на историю нет.
Каскад допустим только для дочерней конфигурации сценария и связей каталога/профиля.

snapshot имеет schemaVersion, algorithmVersion, scenarioId, criterionGoals,
filters, preferredGenres, candidates. Это входной снимок, не ссылка на изменяемый
сценарий. Полная проверка вложенных DTO появится в application/адаптере;
БД сейчас проверяет обязательные ключи и верхнеуровневые JSON-типы.
Статусы завершённого расчёта: SUCCESS / NO_ALTERNATIVES / ERROR.

## Запросы и проверка

Все ассоциации LAZY, без двустороннего обхода пользователей/каталога.
Детальное чтение сценария/результата использует EntityGraph; страницы сначала
читают только корни (без collection fetch join с pagination).
Коллекции каталога читаются пакетно (@BatchSize). Безопасные equals/hashCode
используют persistent class и ненулевой ID, hash не меняется после persist.

Liquibase включён, ddl-auto=validate; master включает последовательные SQL
changeSets. Ранее применённых changeSets на этапе 1 не было. Новые изменения
после применения добавляются отдельными changeSets.
ChangeSet 005 отдельно добавляет DELETE guards, поскольку 001–004 уже прошли
проверку на чистом PostgreSQL до этого уточнения. История удаляется только
как часть явно спланированной административной миграции с пересмотром политики,
обычный DML и JPA delete её не удаляют.
PostgreSQL 17.11-bookworm закреплён одинаково для Compose и Testcontainers.
Testcontainers JUnit/PostgreSQL — только test scope, версия из Boot 3.5.16 BOM.
Smoke profile test сохраняется без persistence; отдельные PostgreSQL-тесты
не активируют его. При недоступном Docker они явно помечаются skipped;
CI/приёмка запускаются с -DrequireDocker=true, чтобы отсутствие БД было ошибкой.
