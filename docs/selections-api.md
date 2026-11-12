# Подбор и история — API этапа9

Pipeline: Bearer owner → REPEATABLE_READ snapshot сценария/каталога →
жёсткие фильтры + активные actual values → Python без транзакции →
короткая транзакция записи результата и всех строк → immutable history.
Исходная постановка: DOCX разделы2/4/6. Контракты:
[decision-model.md](decision-model.md), [integration-python.md](integration-python.md).

## REST

Все методы требуют Bearer USER/ADMIN. ADMIN также ограничен своим owner.
JSON ownerId запрещён. Чужой/отсутствующий scenario/result UUID возвращает404.
Ошибки — общий ApiError.400 — невалидный сценарий/параметры;401 — нет Bearer;
503 SELECTION_ENGINE_UNAVAILABLE — технический сбой/timeout движка, без строки истории.

```sh
curl -X POST http://localhost:8080/api/v1/selections \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"scenarioId":"70000000-0000-4000-8000-000000000007"}'
curl -H "Authorization: Bearer $TOKEN" 'http://localhost:8080/api/v1/selections?page=0&size=20'
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/selections/RESULT_UUID
```

POST201 + Location и detail. Каждый повтор создаёт новый UUID с актуальным
каталогом, старые результаты не меняются. GET list200:
content[]{id,scenarioId,calculatedAt,status,selectedGameId,excludedCount},
page,size,totalElements,totalPages. Порядок calculatedAt DESC,id ASC.
page≥0,size1..50 (default20), offset ограничен integer.
GET detail200: id,scenarioId,calculatedAt,status,selectedGameId,winner,
excludedCount,reasonCounts,exclusions,snapshot,ranking.
Статус SUCCESS соответствует реальному CLI v1 (не вводится псевдоним OK).
NO_ALTERNATIVES — сохранённый бизнес-результат с пустым ranking/winner=null.
На пустых кандидатах движок не вызывается. ERROR не сохраняется как успех.

ranking[]: rank(1-based),gameId,game (полный frozen GameResponse),
maxDeviation(z),sumDeviation(S),limitingCriteria[],actualValues,
deviationsByCriterion. При z=0 все нулевые активные критерии являются
ограничителями в смысле равенства максимуму. **z — безразмерный штраф,
не процент соответствия**. Полный snapshot доступен только owner.

## Фильтры и причины

allowedPlatforms/languages/modes/ageRatings: OR внутри, AND между категориями.
Пустая категория выключена. Любое пересечение excludedGenreIds исключает.
Nullable неизвестный ageRating при включённой категории исключается.
У каждой исключённой игры gameId,title,reasons[]:
PLATFORM_MISMATCH,LANGUAGE_MISMATCH,MODE_MISMATCH,AGE_RATING_MISMATCH,
EXCLUDED_GENRE,MISSING_<CODE>,INVALID_<CODE>. reasonCounts считает игры по
каждому коду; сумма агрегатов может превышать excludedCount, поскольку причин
у игры бывает несколько. excludedCount — число уникальных исключённых игр.

Soft values собираются только по активным кодам. Missing critic исключает,
когда CRITIC_RATING активен; null не подменяется0.
GENRE_MATCH=100*intersection/preferredCount, предпочтения исключительно
из снимка сценария. Для дроби Java использует DECIMAL128, затем wire binary64.
Scales уже проверены CriterionScalePolicy при prepareForCalculation.
Никаких скрытых PC/profile фильтров или штрафов.

## Консистентность и хранение

SelectionStore.snapshot — отдельная REQUIRES_NEW readOnly REPEATABLE_READ
транзакция. Один effective snapshot включает версию/имя/цели/scale/предпочтения/
фильтры и полный GameResponse. Каталог читается четырьмя fetch-запросами
(жанры, платформы, языки, режимы), без декартова умножения всех коллекций.
После возврата в SelectionService транзакции нет (Propagation.NEVER).
Сценарий с<6 active отклоняется до чтения каталога/запуска Python/записи результата.

SelectionStore.save — отдельная короткая транзакция: родитель + cascade PERSIST
ResultItems. Live сценарий и оставшиеся игры кратко блокируются PESSIMISTIC_READ;
игры одним запросом в порядкеID. Их актуальные поля не используются для вывода.
При удалении во время расчёта live FK=null, originalScenarioId/originalGameId/
selectedGameOriginalId и снимок сохраняются. Новые конструкторы сущностей
разделяют live-reference и исходный ID; применённые миграции не меняются.

snapshot содержит schemaVersion1,algorithmVersion=chebyshev-binary64-v1,
scenarioId,scenario (версия/имя/все настроенные цели, включая disabled),criterionGoals,filters,preferredGenres,
candidates[]{gameId,game,values}. Это расширенный history snapshot, не прямой
stdin CLI: criterionGoals здесь сохраняет application goal+scale, а CLI
получает отдельный типизированный EngineRequest. Exclusions отдельным JSONB.
Immutable сущности и существующие SQL guards защищают историю; GET не читает
текущие Game/Profile для отображения результата. Новых changeSets не требуется.

## Проверки и UI10–13

SelectionPipelineIntegrationTest использует PostgreSQL Testcontainers,
настоящий Python ProcessBuilder и Bearer MockMvc без общей тестовой транзакции.
Проверены OR/AND/исключения/nullableage,6-criterion readiness,503 без ложной
истории,profilevsScenario,repeatability,foreignADMIN404,изменение/удаление
каталога и сценария после входного snapshot, отсутствие транзакции в engine.
Числовой fixture повторяет z/S примера Python: .5/.75, .5/1, .625/.625.
Для integer критиков каталога штраф третьей игры .625 получен disk162.5
при H100, а не дробной critic17.5 из самостоятельного CLI-примера.

UI должен отображать status, frozen winner, штрафы z/S, limitingCriteria,
активные цели/scales и причины. Причины локализуются по кодам; не трактовать
z как процент. NO_ALTERNATIVES показывается отдельно от503; повторный запуск
POST с scenarioId создаёт новую запись. HTML/UI в этом этапе не создавались.
