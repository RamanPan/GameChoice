# Контракт хранения, этап 2

Решения и отличия от этапа 1: [ADR 0003](adr/0003-persistence-and-history.md).
Модель критериев: [decision-model.md](decision-model.md).

## Схема и mappings

Все классы ниже находятся в
`ru.coursework.gameselector.<модуль>.infrastructure.persistence`.

| Таблицы | Модуль / JPA |
| --- | --- |
| users, user_roles | auth / UserEntity, ManyToMany LAZY на RoleEntity |
| roles | auth / RoleEntity, ключ enum RoleCode USER/ADMIN |
| user_profiles, profile_preferred_genres | profile / UserProfileEntity, @MapsId пользователя, preferredGenres LAZY |
| games, game_genres | catalog / GameEntity, ManyToMany LAZY на GenreEntity |
| genres | catalog / GenreEntity |
| game_languages, game_platforms, game_modes | catalog / ElementCollection Set<String>, LAZY, batch 32 |
| selection_scenarios | scenario / SelectionScenarioEntity, owner LAZY, criteria aggregate |
| scenario_criteria | scenario / ScenarioCriterionEntity, parent LAZY; cascade/orphan removal только внутри сценария |
| scenario_preferred_genres | scenario / PreferredGenreSnapshot, ElementCollection Set, frozen id/name; genre FK RESTRICT |
| selection_results | selection / SelectionResultEntity, owner/scenario/selectedGame LAZY, @Immutable |
| result_items | selection / ResultItemEntity, result/game LAZY, @Immutable; cascade PERSIST со стороны результата |

Справочные наборы строк в каталоге уникальны по паре (game_id, value).
Коды режимов: SINGLE_PLAYER, COOPERATIVE, MULTIPLAYER; возрастные рейтинги:
0+, 6+, 12+, 16+, 18+ либо NULL, если неизвестен.
Коды платформ и языков — непустые строки до 32 символов, их будущая нормализация
принадлежит application. Игры/жанры — BIGINT identity, users/scenarios/results —
UUID, профиль имеет тот же UUID, что пользователь.

Mutable entities имеют @Version. Встраиваемый AuditMetadata содержит Instant
createdAt/updatedAt, заполняемые Hibernate; SQL defaults поддерживают прямые
INSERT. Прямой SQL UPDATE должен сам обновлять updated_at/version, если нужен
тот же аудит/optimistic locking; обычные операции планируются через JPA.
PersistentEntity задаёт equality по persistent class и ненулевому ID,
без обращения к связям. Hash стабилен до/после INSERT, proxy не инициализируется.
Исключение этапа6: ScenarioAuditMetadata обновляет audit явно на уровне агрегата,
чтобы PATCH дочернего веса повышал root version; см. ADR0007.

Сущности не используются как HTTP DTO. Контроллеров хранения данных нет.
Методы изменения scalar fields не заменяют application-валидацию; конечная
проверка ограничений сохраняется в PostgreSQL и тестируется реальным SQL.

## Миграции

Master: `src/main/resources/db/changelog/db.changelog-master.yml`.

| ChangeSet | Содержимое |
| --- | --- |
| 001-identity | users, roles, user_roles, user_profiles; только роли USER/ADMIN как начальные данные |
| 002-catalog | games, genres, жанры/языки/платформы/режимы игр, индексы каталога |
| 003-scenarios | предпочтения жанров профиля, scenarios, criteria, ownership/date index |
| 004-history | results, items, composite owner FK, UPDATE guards истории |
| 005-history-deletion-guard | DELETE guards для append-only результатов и элементов |
| 006-scenario-preferred-genres | отдельные frozen id/name жанров сценария, parent CASCADE / genre RESTRICT |

ChangeSets 004/005 используют splitStatements=false для функций PL/pgSQL.
Оператор JSONB `?&` выражен через эквивалент `jsonb_exists_all`, чтобы JDBC
не интерпретировал знак вопроса как параметр при выполнении DDL.
Liquibase управляет порядком и checksums, runAlways/runOnChange отсутствуют.
После применения содержимое changeSet не меняется — добавляется следующий.
Демокаталог не создаётся на этом этапе.

## Диапазоны и целостность

- Email lowercase/trimmed, NOT NULL и UNIQUE; hash имеет формат BCrypt.
  Настоящая проверка email и хеширование появятся на этапе auth.
- Название игры, год, цена, диск, источник/дата данных обязательны.
  Год 1–9999, цена ≥0, диск >0. Оценки 0–100, сложность 1–5,
  длительность ≥0 могут быть NULL. Известная оценка критиков требует source/date.
  Все numeric-поля исключают NaN/Infinity. Неизвестное значение не равно нулю.
- Непустое имя жанра без крайних пробелов, уникален lower(name).
- Каждая строка scenario_criteria уникальна по (scenario_id, criterion_code).
  Код определяет тип цели из decision-model.md. Вес 1–5; scalar цель требует
  только target, диапазон — только min/max с 0≤min≤max. Бюджет/дисковая цель >0,
  рейтинги/жанры 0–100, сложность и год — целые в допустимых диапазонах.
  Черновик не обязан сразу содержать ≥6 активных целей; проверка перед расчётом
  относится к следующему application-этапу.
- Результат принадлежит owner; composite FK (scenario_id, owner_id) не позволяет
  сослаться на чужой сценарий. SUCCESS требует исходного ID победителя;
  NO_ALTERNATIVES/ERROR не имеют победителя. ERROR требует текст ошибки.
  excluded_count совпадает с размером массива exclusion_reasons.
- Место в рейтинге >0, уникальны (result_id, rank) и (result_id, original_game_id).
  z≥0, sum≥z; численные штрафы/цели хранятся как numeric без фиксированной scale.
  Согласованность rank с математической сортировкой проверит будущий application.

## JSONB и неизменяемая история

Hibernate @JdbcTypeCode(SqlTypes.JSON) + Jackson JsonNode; дополнительных
библиотек JSONB нет. Все JSON values копируются на входе/выходе.
Профиль: массивы preferred_languages/platforms, объект computer_characteristics.
Сценарий: объект filters с будущими массивами разрешённых/запрещённых значений.

Обязательный snapshot результата:

```json
{
  "schemaVersion": 1,
  "algorithmVersion": "version-of-engine",
  "scenarioId": "UUID",
  "criterionGoals": [],
  "filters": {},
  "preferredGenres": [],
  "candidates": []
}
```

Пустые массивы допустимы в схеме для ошибок/отсутствия альтернатив. При реальном
расчёте application записывает полный набор целей с weight/scale, фильтры,
предпочтения и данные всех кандидатов; вложенный JSON-контракт будет проверяться
DTO и тестами расчётного адаптера. Это структура хранения, не реализация расчёта.
Элемент рейтинга хранит original_game_id, game_snapshot (включая название),
actual_values и deviations; содержимое должно сохраняться независимо от каталога.

ON DELETE SET NULL применяется к live scenario/game references, а исходные ID
не являются FK. UPDATE guards допускают лишь обнуление live ссылок, сохраняя
остальные столбцы. DELETE guards запрещают удаление истории, включая результаты
без элементов. Удаление пользователей с историей запрещает FK RESTRICT.
Результаты нельзя менять через getters или JpaRepository.delete: ORM не обновляет
@Immutable entities, а БД отдельно запрещает UPDATE содержимого и DELETE.

## Repositories и fetch plans

UserRepository, RoleRepository, UserProfileRepository, GameRepository,
GenreRepository, SelectionScenarioRepository, SelectionResultRepository.
Отдельных repositories для join tables, criteria и items нет: это части агрегатов.
Наследуемые общие методы Spring Data доступны инфраструктуре; они не заменяют
ownership/ролевую проверку будущего application.

Для сценария/результата есть findByIdAndOwnerId с EntityGraph criteria/items;
history/list queries тоже фильтруют ownerId. Для профиля/игры детальные queries
подгружают жанры, UserRepository по email подгружает роли. Страницы не используют
collection fetch join, чтобы не получить пагинацию в памяти. Остальные
коллекции игры @BatchSize(32). Для будущего каталога есть JpaSpecificationExecutor
и pageable LIKE-pattern query (экранирование пользовательского pattern делает
application; prefix search использует lower(title) text_pattern_ops index).
FK/фильтры, price/year и owner/date имеют индексы. Подстрочный поиск не обещает
эффективность prefix-индекса; pg_trgm не добавлен без потребности.

## Проверки

PostgresPersistenceTest: реальный postgres:17.11-bookworm, отдельный контейнер
на класс, транзакция с rollback на каждый тест. Ни H2, ни ddl-auto=create нет.
Сначала Liquibase, затем Hibernate validate; повторный SpringLiquibase проверяет
checksums/отсутствие повторного применения. Constraint tests используют savepoints,
чтобы каждый ошибочный SQL проверял собственный SQLSTATE, а не aborted transaction.
Проверяются связи/repositories, nullable критик, CHECK/FK/unique, формы целей,
финитность numeric, ownership, JSONB, optimistic locking, proxy equality,
удаление/редактирование исходной игры/сценария и неизменность истории.
Команды и поведение при недоступном Docker — в README.
