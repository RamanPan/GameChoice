# GameChoice. Архитектура и защита курсовой работы

**Короткий ответ для начала защиты**

> Я разработал систему поддержки принятия решений для выбора одной игры из каталога. Пользователь задаёт обязательные условия и цели с весами. Java исключает неподходящие игры и готовит сравнимые данные. Python для каждой оставшейся игры находит самый большой штраф за невыполненную цель. Первое место получает игра, у которой этот штраф меньше всего. Пользователь видит причину выбора, может сравнить альтернативы и проверить, как изменится результат при других приоритетах.

Основа разбора — [постановка задания](../requirements/coursework-task.md), исходный код, миграции и тесты. Ссылки на классы ведут к исходным файлам. Базовый пакет Java — [ru.coursework.gameselector](../../src/main/java/ru/coursework/gameselector).

**Навигация** · [Требования](#purpose) · [Архитектура](#architecture) · [Путь данных](#flow) · [Пакеты](#packages) · [Паттерны](#patterns) · [SOLID и DDD](#solid) · [База данных](#database) · [Доступ](#auth) · [Java и Python](#python) · [Ошибки](#errors) · [Тесты и показ](#tests)

**Маршрут показа за несколько минут** — откройте [форму](../../src/main/resources/templates/scenario/form.html), затем [`ScenarioPages.run`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioPages.java) → [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java) → [`SelectionFilter.evaluate`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionFilter.java) → [select_games](../../python/selection_engine.py) → [`SelectionStore.save`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) → [объяснение результата](../../src/main/resources/templates/selection/explanation.html). Для устного разбора на цифрах откройте [числовой пример](#example).

<a id="purpose"></a>

## 1. Назначение и выполнение требований

**Простыми словами.** Каталог отвечает на вопрос «какие игры есть», сценарий — «чего я хочу», результат — «какая игра лучше всего согласуется с этими целями на момент запуска». Один пользователь может сохранить несколько сценариев и получить несколько результатов по каждому.

**Зачем.** Для человека, которому нужен кооператив, одиночная игра бесполезна даже с отличными отзывами. А превышение бюджета на небольшую сумму может быть приемлемым компромиссом. Поэтому обязательные фильтры и мягкие цели обрабатываются по-разному.

| Пункт задания | Что реализовано и где показать | Граница реализации |
|---|---|---|
| п. 1. Аккаунт и профиль | [`AuthService.register`](../../src/main/java/ru/coursework/gameselector/service/auth/AuthService.java), [`ProfileService.get`](../../src/main/java/ru/coursework/gameselector/service/profile/ProfileService.java) и `patch`, [`BrowserProfileController.bind`](../../src/main/java/ru/coursework/gameselector/controller/profile/BrowserProfileController.java). Есть имя, жанры, языки, платформы, роли USER и ADMIN. | [`ComputerCharacteristics`](../../src/main/java/ru/coursework/gameselector/dto/profile/ComputerCharacteristics.java) с CPU, GPU, ОЗУ и диском доступен через `PATCH /api/v1/profile`. Обычная HTML-форма эти поля не редактирует. Автоматической проверки совместимости ПК с игрой нет. |
| п. 1–2. Сценарии | [`ScenarioController`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioController.java) и [`ScenarioService`](../../src/main/java/ru/coursework/gameselector/service/scenario/ScenarioService.java) поддерживают создание, чтение, изменение, копирование и удаление. Можно включать и отключать восемь критериев, задавать веса 1–5 и выбирать фильтры пяти категорий. | Направление каждой цели задано в [`CriterionCode.goalType`](../../src/main/java/ru/coursework/gameselector/enums/scenario/CriterionCode.java). Расчёт использует настройки конкретного сценария. Изменение профиля их не подменяет. |
| п. 3. Каталог | [`CatalogReadService.search`](../../src/main/java/ru/coursework/gameselector/service/catalog/CatalogReadService.java) и `get`, [`GameSpecifications.matching`](../../src/main/java/ru/coursework/gameselector/repository/specification/GameSpecifications.java), [список](../../src/main/resources/templates/catalog/list.html) и [карточка](../../src/main/resources/templates/catalog/detail.html). Поиск по названию и описанию, жанры, язык, платформа, диапазоны цены и года, сортировка и страницы. | В [демонстрационной миграции](../../src/main/resources/db/changelog/changes/007-demo-catalog.sql) 27 игр при минимуме 25. Числа учебные. Приложение не обновляет цены и оценки при запросе. |
| п. 3, 5–6. Администрирование | [`AdminCatalogPages`](../../src/main/java/ru/coursework/gameselector/controller/catalog/AdminCatalogPages.java), [`AdminGameController`](../../src/main/java/ru/coursework/gameselector/controller/catalog/AdminGameController.java), [`AdminGenreController`](../../src/main/java/ru/coursework/gameselector/controller/catalog/AdminGenreController.java), методы `create`, `update`, `delete` в [`GameAdminService`](../../src/main/java/ru/coursework/gameselector/service/catalog/GameAdminService.java) и [`GenreAdminService`](../../src/main/java/ru/coursework/gameselector/service/catalog/GenreAdminService.java). | Изменяются игры и жанры. Допустимые коды других справочников заданы в [`CatalogReferenceValues`](../../src/main/java/ru/coursework/gameselector/model/catalog/CatalogReferenceValues.java). |
| п. 4–6. Подбор и интерфейс | [`SelectionController.create`](../../src/main/java/ru/coursework/gameselector/controller/selection/SelectionController.java), [`ScenarioPages.receipt`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioPages.java), `compare`, `history`. Есть победитель, полный рейтинг, отклонения, ограничивающие критерии и причины исключений. | [`ResultPresentation.comparison`](../../src/main/java/ru/coursework/gameselector/controller/view/selection/ResultPresentation.java) принимает 3–5 разных игр из одного результата. При двух допустимых играх рейтинг доступен, сравнение недоступно. |
| п. 7–9. Запуск и проверка | [Dockerfile](../../Dockerfile), [Compose](../../docker-compose.yml), тесты из раздела 11. Два примера — [balanced](../../python/examples/demo/balanced-scenario.json) и [budget](../../python/examples/demo/budget-scenario.json). | Это готовые JSON-запросы. Миграции не создают каждому пользователю два сохранённых сценария. Функция `live` в [verify_demo.py](../../scripts/demo/verify_demo.py) создаёт их через API для демонстрационной учётной записи. |

<a id="architecture"></a>

## 2. Архитектура и взаимодействие компонентов

**Простыми словами.** Основное приложение — слоистый монолит на Java 21 и Spring Boot 3.5.16. У него два входа через Spring MVC. Один возвращает страницы Thymeleaf, второй — JSON по HTTP. У них общие сервисы и PostgreSQL. Для расчёта Java запускает локальный процесс Python 3.

~~~text
Браузер   → Spring Security → MVC-контроллеры страниц ─┐
Клиент API → Spring Security → REST-контроллеры ────────┴→ общие сервисы
                                                         ├→ JPA → PostgreSQL
                                                         └→ SelectionService
                                                              ↓ SelectionEngine
                                                         PythonSelectionEngine
                                                         stdin ↓    ↑ stdout
                                                         selection_engine.py
~~~

**Зачем.** Два клиента используют одинаковые правила расчёта и проверки владельца. Сервер формирует HTML, Bootstrap 5, CSS и JavaScript отвечают за оформление и подсказки. Обычная отправка формы не требует отдельного запроса к REST API из JavaScript. Python можно проверить на файле с числами без запуска веб-приложения.

**Что показать.** [`Application.main`](../../src/main/java/ru/coursework/gameselector/Application.java) и [pom.xml](../../pom.xml) задают точку входа и зависимости. В [application.yml](../../src/main/resources/application.yml) указаны параметры БД, JWT и Python, `open-in-view: false` и `ddl-auto: validate`. Схему меняет Liquibase, Hibernate проверяет соответствие. Сервисы загружают необходимые данные до передачи в шаблон. В Compose сервис `db` использует PostgreSQL 17 и том `postgres_data`. Сервис `app` включается профилем Compose `app`, ждёт готовности БД и запускает Spring с профилями `local,demo`. Java и Python находятся в одном образе приложения.

**Ограничения.** HTTP-запрос ждёт завершения вычисления. Каждый непустой запуск создаёт процесс. Java читает весь каталог для подбора. Рост каталога увеличит расход памяти, объём JSON и время сохранения истории. Независимого сетевого сервиса Python, очереди заданий и брокера сообщений в этой схеме нет.

<a id="flow"></a>

## 3. Полный путь данных от формы до рекомендации

### 3.1. Заполнение и сохранение

1. **Открытие.** `GET /scenarios/new` вызывает [`ScenarioPages.createForm`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioPages.java). Конструктор [`ScenarioForm`](../../src/main/java/ru/coursework/gameselector/dto/form/scenario/ScenarioForm.java) создаёт по строке на каждый [`CriterionCode`](../../src/main/java/ru/coursework/gameselector/enums/scenario/CriterionCode.java). Изначально все восемь включены с весом 1. Метод `options` добавляет варианты жанров, платформ, языков, режимов и возрастных рейтингов. При редактировании `GET /scenarios/{id}/edit` вызывает `edit` и [`ScenarioFormMapper.fromResponse`](../../src/main/java/ru/coursework/gameselector/mapper/scenario/ScenarioFormMapper.java) с восстановлением строк в `restoreRows`.
2. **Ввод.** В [form.html](../../src/main/resources/templates/scenario/form.html) пользователь заполняет имя, жанры, фильтры, `rows[i].enabled`, `weight` и `target` либо `min` и `max`. Функция `updateHints` в [scenario-form.js](../../src/main/resources/static/assets/scenario-form.js) считает активные строки, предупреждает о числе меньше шести, проверяет границы длительности и необходимость жанров. Кнопка запуска относится к отдельной форме. Во время синхронного запроса отдельного индикатора прогресса расчёта в форме нет.
3. **Отправка.** `POST /scenarios` обрабатывает `create`, `POST /scenarios/{id}` — `update`. Оба вызывают `ScenarioPages.save`. Защита проверяет cookie и CSRF. [`@CurrentUserId`](../../src/main/java/ru/coursework/gameselector/security/web/CurrentUserId.java) извлекает UUID из JWT. Метод `bind` разрешает конкретные поля, в том числе восемь индексов строк. Код критерия и направление цели определяет сервер. Ошибки привязки и `@Valid` попадают в `BindingResult`.
4. **Преобразование.** `ScenarioFormMapper.toCreateRequest` собирает [`ScenarioCreateRequest`](../../src/main/java/ru/coursework/gameselector/dto/request/scenario/ScenarioCreateRequest.java). В `criteria` попадают строки, для которых `Row.isConfigured()` истинно. Выключенная строка с заполненной целью или изменённым весом сохраняется и проходит проверку. Пустую выключенную строку с весом 1 можно пропустить. Для изменения собирается [`ScenarioPatchRequest`](../../src/main/java/ru/coursework/gameselector/dto/request/scenario/ScenarioPatchRequest.java) с версией. Если набор любимых жанров прежний, форма не заменяет их сохранённые названия.
5. **Проверка и запись.** [`ScenarioService.create`](../../src/main/java/ru/coursework/gameselector/service/scenario/ScenarioService.java) или `patch` вызывает [`ScenarioValidator.issues`](../../src/main/java/ru/coursework/gameselector/validation/scenario/ScenarioValidator.java) с `forCalculation=false`. Проверяются заданные цели и справочники. `replaceCriteria` обновляет строки критериев, `replacePreferred` сохраняет ID и названия жанров, [`ScenarioFiltersCodec.encode`](../../src/main/java/ru/coursework/gameselector/json/scenario/ScenarioFiltersCodec.java) сериализует фильтры. Запись проходит в транзакции. При устаревшей версии возвращается 409. После успеха браузер переходит на `/scenarios/{id}/edit`.

**Важный вопрос на защите.** Почему можно сохранить пять целей? Такой набор можно доработать позже. Готовность к запуску вычисляется отдельно в `ScenarioService.response`. Для расчёта порог обязателен, отдельного статуса черновика в таблице нет.

### 3.2. Запуск и согласованное чтение

6. **Запуск сохранённых значений.** Кнопка «Запустить подбор» отправляет `POST /scenarios/{id}/run`. `ScenarioPages.run` получает сценарий владельца и вызывает `SelectionService.create(owner, id)`. Несохранённые изменения формы не передаются. Через API сначала выполняется `POST /api/v1/scenarios`, затем `POST /api/v1/selections` с телом `{"scenarioId":"<UUID сохранённого сценария>"}`. Список игр, значения штрафов и ID владельца клиент не задаёт.
7. **Начало расчёта.** У [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java) стоит `Propagation.NEVER`. Метод должен вызываться вне транзакции. [`SelectionStore.snapshot`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) открывает отдельную транзакцию чтения с `REQUIRES_NEW` и `REPEATABLE_READ`. Это позволяет прочитать согласованную версию сценария и каталога несколькими запросами.
8. **Подготовка целей.** `ScenarioService.prepareForCalculation` через `owned` ищет пару «ID сценария, ID владельца». Метод `response` повторно проверяет данные с `forCalculation=true` и вызывает [`CriterionScalePolicy.scale`](../../src/main/java/ru/coursework/gameselector/service/scenario/CriterionScalePolicy.java). Если активных целей меньше шести или есть другие ошибки, `requireValid` останавливает запуск до Python. В [`PreparedScenario`](../../src/main/java/ru/coursework/gameselector/service/scenario/PreparedScenario.java) остаются только активные цели. Отдельно `ScenarioService.get` возвращает полное состояние для истории, включая отключённые настройки.
9. **Чтение каталога.** [`GameRepository.findSelectionCatalog`](../../src/main/java/ru/coursework/gameselector/repository/catalog/GameRepository.java) загружает игры с жанрами. `initializeSelectionPlatforms`, `initializeSelectionLanguages` и `initializeSelectionModes` отдельными запросами заполняют коллекции тех же сущностей. Так не приходится соединять все многозначные связи одним запросом. [`GameMapper.response`](../../src/main/java/ru/coursework/gameselector/mapper/catalog/GameMapper.java) превращает сущности в [`GameResponse`](../../src/main/java/ru/coursework/gameselector/dto/response/catalog/GameResponse.java). После выхода из `snapshot` транзакция чтения завершена. Поиск и страница, открытые в каталоге, не ограничивают подбор.

### 3.3. Фильтры и подготовка чисел

10. **Отсев в Java.** [`SelectionFilter.evaluate`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionFilter.java) для каждой игры собирает список причин. Внутри разрешённой категории достаточно одного совпадения, между категориями требуется выполнение всех включённых условий. Пустой фильтр пропускается. Для запрещённых жанров любое пересечение исключает игру. При заданном возрастном фильтре неизвестный рейтинг также исключает её.

    Например, Windows или Linux и русский язык пропустят игру с Linux и русским. Если у неё есть запрещённый жанр, появится `EXCLUDED_GENRE`. Если к тому же нет активной оценки критиков, добавится `MISSING_CRITIC_RATING`. Это одна исключённая игра с двумя причинами, поэтому сумма счётчиков причин может превосходить `excludedCount`.

11. **Фактические значения.** Java берёт характеристики только активных целей. Отсутствие значения даёт `MISSING_<код>`, неконечное при преобразовании в `double` — `INVALID_<код>`. Для `GENRE_MATCH` вычисляется `100 × число совпадений / число жанров игры`. При двух совпадениях из трёх получается около 66,67 %. Игра без жанров получает `MISSING_GENRE_MATCH`. Пустой список предпочтений при включённом критерии отклоняется заранее.
12. **Развилка.** У игры без причин исключения появляется `EngineRequest.Candidate(gameId, values)`. Исключения остаются в Java с ID, названием и причинами. Если кандидатов нет, `SelectionService.create` сразу формирует `NO_ALTERNATIVES` без запуска Python и переходит к сохранению. Иначе вызывает `engine.calculate`. Формат обмена разобран в разделе 9.

### 3.4. Вычисление в Python

13. **Отклонение от цели.** В [selection_engine.py](../../python/selection_engine.py) функция `select_games` вызывает `_request`, затем для каждой пары «игра, активная цель» вычисляет `raw_deviation` и `_weighted`. Пусть `f` — факт, `t` — цель, `L` и `U` — границы. Штраф возникает только за нежелательное отклонение `d`.

| Критерий | Тип | Как вычисляется d | Масштаб s из Java |
|---|---|---|---|
| Цена, `PRICE_RUB` | UPPER | `max(0, f − t)` | Бюджет больше нуля |
| Отзывы игроков, `PLAYER_RATING` | LOWER | `max(0, t − f)` | 100 |
| Критики, `CRITIC_RATING` | LOWER | `max(0, t − f)` | 100 |
| Часы, `MAIN_STORY_HOURS` | RANGE | `max(0, L − f, f − U)` | `max(1, U − L)` |
| Жанры, `GENRE_MATCH` | LOWER | `max(0, t − f)` | 100 |
| Сложность, `DIFFICULTY` | EXACT | `abs(f − t)` | 4 |
| Год выхода, `RELEASE_YEAR` | LOWER | `max(0, t − f)` | 10 |
| Диск, `DISK_GB` | UPPER | `max(0, f − t)` | Лимит ГБ больше нуля |

14. **Приведение к общей шкале.** Штраф `a = w × d / s`. Деление на масштаб делает рубли, годы и баллы сопоставимыми. Для одной цели у всех игр одинаковый масштаб, заданный сценарием. При нулевой ширине интервала часов деление остаётся определённым. Увеличение веса усиливает штраф только при нарушенной цели.
15. **Ранжирование.** Для игры `z = max(a)`, `S = sum(a)` по активным критериям. В коде сумму считает `math.fsum`. Сортировка по возрастанию тройки `(z, S, gameId)` отдаёт приоритет наименьшему худшему отклонению. При равном максимуме выигрывает меньшая сумма, при двойном равенстве — меньший числовой ID. `_response` берёт первую игру рейтинга.

**Почему перебор даёт решение задачи Чебышёва.** В модели из п. 4.1 задания выбирается ровно одна игра. Если выбрана игра j, допустимое z должно быть не меньше каждого её штрафа. Минимальное такое z равно их максимуму. Достаточно оценить этот максимум для каждой допустимой игры и выбрать наименьший. Для N кандидатов и K целей вычисление занимает `O(N × K)`, сортировка полного рейтинга — `O(N log N)`. Программа использует числа с плавающей точкой binary64. Математическая эквивалентность перебора не устраняет погрешность представления дробей.

<a id="example"></a>

### 3.5. Пример для доски. Почему меняется победитель

> Ниже сохранён пример для прежней версии каталога и формулы. Текущие входные данные находятся в `python/examples/demo`.

Возьмём [balanced-engine.json](../../python/examples/demo/balanced-engine.json). Все веса равны 1. Бюджет 1000 ₽, обе оценки от 80, длительность 20–60 часов, соответствие жанру «Приключения» (Adventure, `900125`) 100 %, сложность 3, год от 2020, диск до 50 ГБ. Жёсткие фильтры в исходном сценарии пусты. В демонстрационном каталоге у Firewatch отсутствует оценка критиков, поэтому Java должна исключить эту игру. В готовом файле для Python уже 26 кандидатов и `excludedCount = 1`.

| Место | Игра и ID | Ненулевые штрафы | z | S |
|---|---|---|---:|---:|
| 1 | Hollow Knight, 900005 | цена 0,50, сложность 0,25, год 0,30 | 0,50 | 1,05 |
| 2 | Celeste, 900006 | цена 0,50, сложность 0,50, часы 0,30, год 0,20 | 0,50 | 1,50 |
| 3 | Tomb Raider, 900024 | цена 0,50, часы 0,20, год 0,70 | 0,70 | 1,40 |
| 4 | Terraria, 900004 | год 0,90 | 0,90 | 0,90 |

**Разбор первой строки.** У Hollow Knight цена 1500 ₽, поэтому штраф `(1500 − 1000) / 1000 = 0,50`. Сложность 4 даёт `abs(4 − 3) / 4 = 0,25`. Год 2017 даёт `(2020 − 2017) / 10 = 0,30`. Остальные пять целей выполнены. Максимум равен 0,50, сумма — 1,05.

- У Celeste тот же максимум. Первое место определила меньшая сумма Hollow Knight. У Celeste сразу два ограничивающих критерия — цена и сложность.
- У Terraria сумма даже меньше, чем у победителя. Но её самое сильное отставание, девять лет, даёт 0,90. Этот пример показывает разницу между минимаксом и сортировкой по сумме.
- В [budget-engine.json](../../python/examples/demo/budget-engine.json) вес цены равен 5. У Hollow Knight ценовой штраф возрастает до `5 × 500 / 1000 = 2,50`. Игра опускается на пятое место с `S = 3,05`. Terraria стоит 1000 ₽, её штраф за цену остаётся нулевым. Она побеждает с `z = S = 0,90`.

**Как объяснить z.** Это безразмерный штраф. Он может быть больше 1. Значение 0,50 ничего не говорит о вероятности того, что игра понравится. При `z = 0` выполнены все активные цели. Результаты выше относятся к указанным файлам примеров. После редактирования каталога порядок может измениться.

### 3.6. Обратный путь и история

16. **Проверка ответа.** [`PythonSelectionEngine.calculate`](../../src/main/java/ru/coursework/gameselector/client/python/PythonSelectionEngine.java) читает ответ и вызывает [`EngineResultValidator.validate`](../../src/main/java/ru/coursework/gameselector/client/python/EngineResultValidator.java). Сбой процесса или недостоверный ответ приводит к 503. В этой ветке `SelectionStore.save` не вызывается.
17. **Запись.** `SelectionStore.save` открывает новую транзакцию. Код находит текущий сценарий с `PESSIMISTIC_READ` и проверяет владельца, если сценарий ещё существует. Сохранившиеся игры-кандидаты блокируются на чтение в порядке ID. Если объект успели удалить, исходный ID и данные из входного снимка остаются. Изменения каталога за время вычисления не заменяют ранее прочитанные факты.
18. **Состав результата.** В [`SelectionResultEntity`](../../src/main/java/ru/coursework/gameselector/entity/selection/SelectionResultEntity.java) записываются владелец, время, статус, победитель, причины исключений и JSON-снимок. В нём есть `schemaVersion`, `algorithmVersion = chebyshev-binary64-v1`, сценарий, цели со шкалами, фильтры, жанры и кандидаты с карточками и фактами. В `snapshot.criterionGoals` входят и отключённые настройки. В запрос Python попадают только активные. `addItem` добавляет для каждой позиции [`ResultItemEntity`](../../src/main/java/ru/coursework/gameselector/entity/selection/ResultItemEntity.java) с местом от 1, ID, карточкой, z, S и деталями отклонений. `saveAndFlush` и публикация [`SelectionCalculated`](../../src/main/java/ru/coursework/gameselector/event/SelectionCalculated.java) выполняются в общей транзакции. Ошибка записи откатывает и заголовок, и позиции.
19. **Ответ.** `SelectionStore.response` считает частоты причин и находит все критерии, чей `weightedDeviation` точно равен максимуму игры. При нулевом максимуме условию отвечают все активные критерии. [`SelectionMapper.alternative`](../../src/main/java/ru/coursework/gameselector/mapper/selection/SelectionMapper.java) и `response` собирают [`SelectionResponse`](../../src/main/java/ru/coursework/gameselector/dto/response/selection/SelectionResponse.java). API возвращает `201 Created`, тело и `Location`. Браузер получает перенаправление на `GET /selections/{id}`, где ID относится уже к результату.
20. **Вывод.** `ScenarioPages.receipt` повторно читает результат по владельцу. [`ResultPresentation.goals`](../../src/main/java/ru/coursework/gameselector/controller/view/selection/ResultPresentation.java) восстанавливает подписи и активные цели из снимка. [receipt.html](../../src/main/resources/templates/scenario/receipt.html) показывает итог и счётчики причин, [explanation.html](../../src/main/resources/templates/selection/explanation.html) — победителя, рейтинг и расшифровку. [`UiPresentation.number`](../../src/main/java/ru/coursework/gameselector/controller/view/UiPresentation.java) округляет числа до трёх знаков только для отображения. В шаблоне ограничители выделены текстом в таблице. При равенстве чисел на экране порядок может определяться более точными значениями.
21. **Сравнение и повтор.** `GET /selections/{id}/compare?gameIds=…` сохраняет порядок исходного рейтинга. [Сравнение](../../src/main/resources/templates/selection/compare.html) использует сохранённые факты. `GET /selections` вызывает `history`, данные готовит `SelectionStore.historyForBrowser`. [История](../../src/main/resources/templates/selection/history.html) ведёт к старому результату или новому расчёту. Новый запуск использует текущие сохранённые настройки и актуальный каталог. После удаления сценария его результат доступен, прямой повтор по удалённому сценарию недоступен. Автоматического восстановления старой версии сценария из снимка нет.

<a id="packages"></a>

## 4. Пакеты и ответственность классов

**Простыми словами.** Сначала код делится по технической роли, затем по предмету. Например, `controller.scenario`, `service.scenario` и `entity.scenario` относятся к одной функции, но лежат в разных ветках. `scenario` описывает настройки, `selection` — запуск и его результат.

| Пакет | За что отвечает и что открыть |
|---|---|
| `controller`, `controller.binding`, `controller.view` | HTTP-маршруты, разбор параметров и подготовка модели. [`CatalogPages`](../../src/main/java/ru/coursework/gameselector/controller/catalog/CatalogPages.java), [`CatalogQueryParser`](../../src/main/java/ru/coursework/gameselector/controller/binding/CatalogQueryParser.java), [`ScenarioPages`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioPages.java), [`ResultPresentation.goals`](../../src/main/java/ru/coursework/gameselector/controller/view/selection/ResultPresentation.java). |
| `dto.form`, `dto.request`, `dto.response`, `dto.view` | Данные формы, вход и выход API, данные отдельной страницы. Сопоставить [`ScenarioForm`](../../src/main/java/ru/coursework/gameselector/dto/form/scenario/ScenarioForm.java), [`ScenarioCreateRequest`](../../src/main/java/ru/coursework/gameselector/dto/request/scenario/ScenarioCreateRequest.java), [`SelectionResponse`](../../src/main/java/ru/coursework/gameselector/dto/response/selection/SelectionResponse.java) и [`SelectionHistoryView`](../../src/main/java/ru/coursework/gameselector/dto/view/selection/SelectionHistoryView.java). |
| `service.auth`, `service.profile`, `service.catalog` | Регистрация в [`AuthService.register`](../../src/main/java/ru/coursework/gameselector/service/auth/AuthService.java), изменение профиля в [`ProfileService.patch`](../../src/main/java/ru/coursework/gameselector/service/profile/ProfileService.java), чтение каталога и административная запись в разных сервисах. |
| `service.scenario`, `service.selection` | [`ScenarioService.prepareForCalculation`](../../src/main/java/ru/coursework/gameselector/service/scenario/ScenarioService.java) готовит цели. [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java) задаёт порядок действий, [`SelectionFilter.evaluate`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionFilter.java) отсеивает игры, [`SelectionStore.snapshot`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) и `save` управляют чтением и записью. |
| `model`, `enums`, `validation` | Понятия и правила. [`CriterionGoal`](../../src/main/java/ru/coursework/gameselector/model/scenario/CriterionGoal.java) хранит цель в исходных единицах, [`CriterionCode`](../../src/main/java/ru/coursework/gameselector/enums/scenario/CriterionCode.java) задаёт направление, [`CriterionRules.validate`](../../src/main/java/ru/coursework/gameselector/validation/scenario/CriterionRules.java) проверяет одну цель, [`ScenarioValidator.issues`](../../src/main/java/ru/coursework/gameselector/validation/scenario/ScenarioValidator.java) — весь набор. |
| `entity`, `repository` | JPA-сущности, связи и запросы. [`SelectionScenarioEntity.addCriterion`](../../src/main/java/ru/coursework/gameselector/entity/scenario/SelectionScenarioEntity.java), [`SelectionScenarioRepository.findByIdAndOwnerId`](../../src/main/java/ru/coursework/gameselector/repository/scenario/SelectionScenarioRepository.java), [`GameRepository.findSelectionCatalog`](../../src/main/java/ru/coursework/gameselector/repository/catalog/GameRepository.java). |
| `mapper`, `json` | Преобразования через MapStruct и явная обработка JSON. [`MappingConfig`](../../src/main/java/ru/coursework/gameselector/mapper/MappingConfig.java), [`ScenarioFormMapper.criteria`](../../src/main/java/ru/coursework/gameselector/mapper/scenario/ScenarioFormMapper.java), [`ScenarioFiltersCodec.encode`](../../src/main/java/ru/coursework/gameselector/json/scenario/ScenarioFiltersCodec.java) и `decode`. |
| `client.python`, `config`, `security` | Запуск процесса, создание компонентов Spring и проверка доступа. [`PythonConfiguration.pythonSelectionEngine`](../../src/main/java/ru/coursework/gameselector/config/python/PythonConfiguration.java), [`SecurityConfiguration.apiSecurity`](../../src/main/java/ru/coursework/gameselector/config/security/SecurityConfiguration.java), [`JwtTokenService.issue`](../../src/main/java/ru/coursework/gameselector/security/jwt/JwtTokenService.java). |
| `exception.handler`, `event`, `listener` | Преобразование ошибок и обработка событий. [`ApiExceptionHandler.application`](../../src/main/java/ru/coursework/gameselector/exception/handler/ApiExceptionHandler.java), [`BrowserErrors.application`](../../src/main/java/ru/coursework/gameselector/exception/handler/BrowserErrors.java), [`SelectionOperationLog.committed`](../../src/main/java/ru/coursework/gameselector/listener/SelectionOperationLog.java). |

**Зачем и где предел.** Такой порядок удобен для поиска всех HTTP-входов или всех запросов к БД. Для изменения одной функции приходится переходить между пакетами. В задании предложены четыре слоя DDD и группировка по предметным областям. Фактически предметные подпакеты вложены в технические, отдельного независимого модуля `domain` нет.

<a id="patterns"></a>

## 5. Архитектурные и проектные паттерны

**Простыми словами.** Контроллеры принимают запросы, сервисы определяют порядок действий, а репозитории и адаптеры скрывают детали хранения и запуска процесса. События позволяют добавить журналирование после записи результата.

| Приём | Где виден и зачем нужен | Ограничение |
|---|---|---|
| MVC и слой сервисов | [`ScenarioPages.run`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioPages.java) принимает запрос, [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java) управляет расчётом, шаблон выводит модель. REST-контроллер повторно использует сервис. | В `ScenarioPages` одновременно собраны формы, история, результат и сравнение. |
| Repository и Specification | [`GameRepository`](../../src/main/java/ru/coursework/gameselector/repository/catalog/GameRepository.java) предоставляет операции JPA, [`GameSpecifications.matching`](../../src/main/java/ru/coursework/gameselector/repository/specification/GameSpecifications.java) строит условие поиска из [`CatalogQuery`](../../src/main/java/ru/coursework/gameselector/model/catalog/CatalogQuery.java). Это позволяет сочетать необязательные условия. | Подбор применяет собственный [`SelectionFilter`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionFilter.java) в памяти. В [`SelectionStore`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) есть и прямые запросы через `EntityManager`. |
| DTO и Mapper | [`ScenarioMapper.goal`](../../src/main/java/ru/coursework/gameselector/mapper/scenario/ScenarioMapper.java) отделяет запрос от представления цели, [`SelectionMapper.alternative`](../../src/main/java/ru/coursework/gameselector/mapper/selection/SelectionMapper.java) формирует ответ из позиции. Формы не привязываются прямо к JPA-сущности. | Часть преобразований написана вручную. [`PreparedScenario`](../../src/main/java/ru/coursework/gameselector/service/scenario/PreparedScenario.java) использует вложенные типы [`ScenarioResponse`](../../src/main/java/ru/coursework/gameselector/dto/response/scenario/ScenarioResponse.java). |
| Адаптер и внедрение зависимостей | `SelectionService` получает [`SelectionEngine`](../../src/main/java/ru/coursework/gameselector/client/python/SelectionEngine.java) через конструктор. [`PythonSelectionEngine.calculate`](../../src/main/java/ru/coursework/gameselector/client/python/PythonSelectionEngine.java) переводит вызов в обмен JSON с процессом. | В рабочем коде один вычислитель. Динамического выбора между несколькими алгоритмами нет. |
| Декоратор | [`CredentialAuthenticationProvider.authenticate`](../../src/main/java/ru/coursework/gameselector/security/account/CredentialAuthenticationProvider.java) проверяет вход перед вызовом делегата `DaoAuthenticationProvider`. Оба используют контракт `AuthenticationProvider`. | Обёртка добавляет ограничения на вход. Их нужно учитывать при замене провайдера. |
| Наблюдатель через события Spring | [`GameAdminService`](../../src/main/java/ru/coursework/gameselector/service/catalog/GameAdminService.java) публикует [`CatalogGameUpdated`](../../src/main/java/ru/coursework/gameselector/event/CatalogGameUpdated.java) при создании, изменении и удалении. `SelectionStore.save` публикует [`SelectionCalculated`](../../src/main/java/ru/coursework/gameselector/event/SelectionCalculated.java). [`CatalogOperationLog.committed`](../../src/main/java/ru/coursework/gameselector/listener/CatalogOperationLog.java) и [`SelectionOperationLog.committed`](../../src/main/java/ru/coursework/gameselector/listener/SelectionOperationLog.java) с `@TransactionalEventListener` пишут журнал после успешной фиксации. | События локальные. Нет долговечной очереди или гарантии повторной доставки. История хранится в таблицах результатов. |
| Post/Redirect/Get | После успешных `ScenarioPages.save` и `run` браузер открывает отдельный GET. Обновление страницы результата не повторяет POST. | Две самостоятельные отправки запуска могут создать два результата. |

<a id="solid"></a>

## 6. SOLID и элементы DDD

**Простыми словами.** SOLID помогает обсуждать обязанности классов и последствия изменений. DDD помогает связать устройство программы с понятиями задачи. Лучше всего это видно на различии между изменяемым сценарием пользователя и зафиксированным результатом одного запуска.

### 6.1. SOLID на конкретных примерах

| Принцип | Пример и польза | Где заканчивается аргумент |
|---|---|---|
| S — единственная ответственность | [`SelectionFilter.evaluate`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionFilter.java) определяет допуск, [`CriterionScalePolicy.scale`](../../src/main/java/ru/coursework/gameselector/service/scenario/CriterionScalePolicy.java) задаёт масштаб, [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java) координирует шаги. Изменение правила допуска локализовано. | [`SelectionStore`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) совмещает запросы, блокировки, сборку JSON, поиск ограничителей и подготовку истории для браузера. |
| O — открытость расширению | Другую реализацию [`SelectionEngine.calculate`](../../src/main/java/ru/coursework/gameselector/client/python/SelectionEngine.java) можно подключить через конфигурацию Spring, сохранив вызов в сервисе. | Добавление девятого критерия затронет перечисление, форму и её лимиты, валидацию, шкалы, фильтр, SQL и Python. Состав критериев фиксирован. |
| L — подстановка | Клиент `SelectionEngine` ожидает согласованный рейтинг либо ошибку. [`PythonSelectionEngine`](../../src/main/java/ru/coursework/gameselector/client/python/PythonSelectionEngine.java) и тестовая замена в [`ScenarioBrowserIntegrationTest.successEngine`](../../src/test/java/ru/coursework/gameselector/scenario/ScenarioBrowserIntegrationTest.java) позволяют проверить ожидаемое поведение клиента. | Единственная рабочая реализация не даёт оснований заявлять о доказанной взаимозаменяемости разных движков. Возврат пустого успеха при сбое нарушил бы ожидания сервиса. |
| I — разделение интерфейсов | Регистрации достаточно [`NewAccountProfile.create`](../../src/main/java/ru/coursework/gameselector/service/auth/NewAccountProfile.java), подбору — `SelectionEngine.calculate`. Им не нужны остальные операции профиля или управление процессами. | Репозитории Spring Data предоставляют более широкий набор CRUD-методов, чем требуется для отдельных операций. |
| D — инверсия зависимостей | [`AuthService`](../../src/main/java/ru/coursework/gameselector/service/auth/AuthService.java) зависит от `NewAccountProfile`, который реализует [`AccountProfileInitializer`](../../src/main/java/ru/coursework/gameselector/service/profile/AccountProfileInitializer.java). `SelectionService` зависит от интерфейса вычислителя и не создаёт `ProcessBuilder`. | `SelectionStore` напрямую зависит от JPA и Jackson. Сам контракт `SelectionEngine` находится в `client.python` и использует DTO протокола. |

### 6.2. Что можно назвать элементами DDD

- **Единый язык предметной области.** [`CriterionGoal`](../../src/main/java/ru/coursework/gameselector/model/scenario/CriterionGoal.java) выражает одну цель, [`PreparedScenario`](../../src/main/java/ru/coursework/gameselector/service/scenario/PreparedScenario.java) — подготовленные настройки. [`SelectionScenarioEntity`](../../src/main/java/ru/coursework/gameselector/entity/scenario/SelectionScenarioEntity.java) имеет собственный ID и меняется со временем. Каждый [`SelectionResultEntity`](../../src/main/java/ru/coursework/gameselector/entity/selection/SelectionResultEntity.java) представляет отдельный факт расчёта. Это позволяет объяснить, почему повтор не перезаписывает историю.
- **Группы связанных сущностей.** Сценарий управляет строками через `addCriterion` и `removeCriterion`. Результат присоединяет позиции через `addItem` и запрещает добавление после получения ID. Их можно рассматривать как границы двух агрегатов для этих операций. Репозитории обращаются к родительским объектам.
- **Правила и события.** [`CriterionRules.validate`](../../src/main/java/ru/coursework/gameselector/validation/scenario/CriterionRules.java) и `CriterionScalePolicy.scale` выражают правила задачи отдельно от HTTP. [`SelectionCalculated`](../../src/main/java/ru/coursework/gameselector/event/SelectionCalculated.java) и [`CatalogGameUpdated`](../../src/main/java/ru/coursework/gameselector/event/CatalogGameUpdated.java) сообщают о фактах внутри приложения. Публикацию инициируют сервисы, а текущие слушатели ведут журнал.

**Ограничения DDD.** Инварианты распределены между валидаторами, сервисами, сущностями и SQL. Сам конструктор `CriterionGoal` не гарантирует корректность цели. Сущности несут JPA-аннотации, сервисы работают с HTTP-статусами в [`ApiException`](../../src/main/java/ru/coursework/gameselector/exception/ApiException.java), а `SelectionFilter` принимает [`GameResponse`](../../src/main/java/ru/coursework/gameselector/dto/response/catalog/GameResponse.java). Поэтому точная характеристика — слоистое приложение с отдельными приёмами DDD. Строгой изоляции домена от инфраструктуры и формально выделенных ограниченных контекстов код не показывает.

<a id="database"></a>

## 7. Структура БД и целостность истории

**Простыми словами.** Пользователь владеет сценариями и результатами. Сценарий описывает желаемое, игра хранит факты, позиция результата связывает эти факты с вычисленными штрафами на конкретную дату.

**Что показать.** [Основной журнал Liquibase](../../src/main/resources/db/changelog/db.changelog-master.yml) включает изменения 001–006 и 009. [Демонстрационный журнал](../../src/main/resources/db/changelog/db.changelog-demo.yml) дополнительно включает 007, 008 и 010. Его выбирает [application-demo.yml](../../src/main/resources/application-demo.yml).

| Область и SQL | Связи и важные поля | Соответствие Java |
|---|---|---|
| [001. Учётные записи](../../src/main/resources/db/changelog/changes/001-identity.sql) | `users` M:N `roles` через `user_roles`. `users` 1:0..1 `user_profiles` по общему UUID, профиль создаётся при регистрации. Нормализованный email уникален. | [`UserEntity.addRole`](../../src/main/java/ru/coursework/gameselector/entity/auth/UserEntity.java), [`RoleEntity`](../../src/main/java/ru/coursework/gameselector/entity/auth/RoleEntity.java), [`UserProfileEntity`](../../src/main/java/ru/coursework/gameselector/entity/profile/UserProfileEntity.java), [`AccountProfileInitializer.create`](../../src/main/java/ru/coursework/gameselector/service/profile/AccountProfileInitializer.java). |
| [002. Игры](../../src/main/resources/db/changelog/changes/002-catalog.sql) | `games` M:N `genres` через `game_genres`. У игры несколько языков, платформ и режимов в `game_languages`, `game_platforms`, `game_modes`. Первичный ключ каждой пары запрещает дубликаты. | [`GameEntity.addGenre`](../../src/main/java/ru/coursework/gameselector/entity/catalog/GameEntity.java) и `@ManyToMany`. Наборы кодов отображены через `@ElementCollection`. Отдельных Java-сущностей GameGenre и GameLanguage нет. |
| [003. Сценарии](../../src/main/resources/db/changelog/changes/003-scenarios.sql) и [006. Жанры сценария](../../src/main/resources/db/changelog/changes/006-scenario-preferred-genres.sql) | `profile_preferred_genres` связывает профиль с жанрами. `users` 1:N `selection_scenarios` 1:N `scenario_criteria`. Код критерия уникален внутри сценария. `filters` хранится в JSONB. `scenario_preferred_genres` хранит ссылки на жанры и снимки названий. | [`SelectionScenarioEntity`](../../src/main/java/ru/coursework/gameselector/entity/scenario/SelectionScenarioEntity.java), [`ScenarioCriterionEntity`](../../src/main/java/ru/coursework/gameselector/entity/scenario/ScenarioCriterionEntity.java), [`PreferredGenreSnapshot`](../../src/main/java/ru/coursework/gameselector/entity/embedded/scenario/PreferredGenreSnapshot.java). [`GoalTypeConverter.convertToDatabaseColumn`](../../src/main/java/ru/coursework/gameselector/entity/converter/GoalTypeConverter.java) переводит UPPER и LOWER в UPPER_BOUND и LOWER_BOUND. |
| [004. История](../../src/main/resources/db/changelog/changes/004-history.sql) | `users` 1:N `selection_results` 1:0..N `result_items`. У сценария может быть много запусков. В результате ссылка на исходный сценарий необязательна. Позиция уникальна по паре «результат, место» и по паре «результат, исходный ID игры». | [`SelectionResultEntity.addItem`](../../src/main/java/ru/coursework/gameselector/entity/selection/SelectionResultEntity.java), [`ResultItemEntity`](../../src/main/java/ru/coursework/gameselector/entity/selection/ResultItemEntity.java). Порядок чтения задан `@OrderBy("rank ASC")`. |

**Зачем сочетать связи и снимки.** Внешние ключи проверяют текущие связи. Составной ключ `(scenario_id, owner_id)` запрещает привязать результат к сценарию другого пользователя. После удаления сценария обнуляется только `scenario_id`. После удаления игры обнуляются ссылки `selected_game_id` и `game_id`. Колонки `original_scenario_id`, `selected_game_original_id`, `original_game_id` и JSONB-снимки сохраняются. Старую карточку можно показать даже после изменения названия или цены игры.

**Защита данных.** Триггеры `guard_selection_result_history` и `guard_result_item_history` из 004 допускают при обновлении только обнуление соответствующих живых ссылок. [005. Защита удаления](../../src/main/resources/db/changelog/changes/005-history-deletion-guard.sql) блокирует DELETE заголовков и позиций. В изменяемых сущностях, например сценарии, `@Version` помогает обнаружить конкурирующую правку. Есть проверки диапазонов, веса, обязательных источника и даты при известной оценке критиков. Примеры индексов — `ix_games_price`, `ix_game_genres_genre` и `ix_results_owner_date`.

**Ограничения.** Карточки кандидатов дублируются в снимке и позициях. История растёт с каждым запуском. Для исключённых игр сохранены ID, названия и причины, но не полный исходный каталог. Значения внутри JSONB, например ID запрещённых жанров, нельзя проверить обычным внешним ключом на каждый элемент. Поэтому важна повторная серверная проверка перед расчётом.

<a id="auth"></a>

## 8. Аутентификация и авторизация

**Простыми словами.** Аутентификация устанавливает, кто вошёл. Авторизация проверяет, доступно ли этому человеку конкретное действие и принадлежит ли ему запрошенный объект.

1. **Регистрация.** [`AuthController.register`](../../src/main/java/ru/coursework/gameselector/controller/auth/AuthController.java) и [`BrowserAuthController.register`](../../src/main/java/ru/coursework/gameselector/controller/auth/BrowserAuthController.java) используют [`AuthService.register`](../../src/main/java/ru/coursework/gameselector/service/auth/AuthService.java). Email очищается от окружающих пробелов и приводится к нижнему регистру. [`SecurityConfiguration.passwordEncoder`](../../src/main/java/ru/coursework/gameselector/config/security/SecurityConfiguration.java) создаёт BCrypt с параметром стоимости 12. Сохраняется хеш. Регистрация назначает USER и создаёт профиль в той же транзакции. [`DemoAdminBootstrap.run`](../../src/main/java/ru/coursework/gameselector/config/security/DemoAdminBootstrap.java) при профиле `demo` и заданных учётных данных создаёт новую запись USER + ADMIN. Существующему аккаунту роль не добавляет.
2. **Проверка пароля.** Для API `AuthService.login` вызывает `AuthenticationManager`. Для страницы `POST /login` обрабатывает механизм `formLogin`. [`CredentialAuthenticationProvider.authenticate`](../../src/main/java/ru/coursework/gameselector/security/account/CredentialAuthenticationProvider.java) проверяет формат данных, затем делегирует проверку `DaoAuthenticationProvider`. [`AccountUserDetailsService.loadUserByUsername`](../../src/main/java/ru/coursework/gameselector/security/account/AccountUserDetailsService.java) читает хеш, активность и роли аккаунта.
3. **Выдача и проверка JWT.** [`JwtTokenService.issue`](../../src/main/java/ru/coursework/gameselector/security/jwt/JwtTokenService.java) подписывает токен HS256. В нём есть UUID пользователя в `sub`, роли, издатель, аудитория, время выдачи, истечение и уникальный ID. [`JwtConfiguration.jwtKey`](../../src/main/java/ru/coursework/gameselector/config/security/JwtConfiguration.java) читает ключ из настройки `JWT_SECRET` в Base64 и проверяет его длину и разнообразие байтов. `jwtDecoder` и `validClaims` проверяют подпись, время, издателя, аудиторию, UUID и допустимые роли. Срок по умолчанию 15 минут, допустимы 1–30 минут. `jwtAuthenticationConverter` преобразует роли в полномочия с префиксом `ROLE_`.

| | API — `SecurityConfiguration.apiSecurity` | Страницы — `SecurityConfiguration.htmlSecurity` |
|---|---|---|
| Передача JWT | Заголовок `Authorization: Bearer <JWT>`. Цепочка `/api/v1/**` работает без состояния сессии. | [`JwtCookies.create`](../../src/main/java/ru/coursework/gameselector/security/jwt/JwtCookies.java) выдаёт `game_selector_token` с HttpOnly и SameSite=Lax. [`CookieTokenResolver.resolve`](../../src/main/java/ru/coursework/gameselector/security/jwt/CookieTokenResolver.java) извлекает токен. Secure включён по умолчанию, для локального HTTP предусмотрено отключение. |
| Доступ и CSRF | Публичны POST регистрации и входа. Для чтения каталога через API нужен токен. CSRF отключён в этой цепочке, cookie не даёт доступа к API. | Гость может читать `/games` и карточки. Для изменения данных требуется CSRF-токен формы. Фильтр JWT из cookie добавлен после `CsrfFilter`. Сессия может использоваться для CSRF при проверке самого JWT на каждом запросе. |
| Выход | `AuthController.logout` возвращает 204. Клиенту нужно удалить Bearer-токен. | `BrowserAuthController.logout` инвалидирует существующую сессию, очищает cookie и отвечает 303 на `/login`. |

**Зачем две цепочки.** Браузер автоматически прикладывает cookie к запросу. Разделение способов передачи токена не позволяет такой cookie неявно разрешить запись через API без CSRF-проверки. Для одного приложения собственная выдача JWT обходит необходимость разворачивать отдельный сервер идентификации.

**Права и владение.** `/admin/**` и `/api/v1/admin/**` требуют ADMIN. Методы административных сервисов дополнительно защищены `@PreAuthorize`. Для сценариев и подбора допускаются USER и ADMIN. [`CurrentUserId`](../../src/main/java/ru/coursework/gameselector/security/web/CurrentUserId.java) читает `sub`, затем [`ScenarioService.owned`](../../src/main/java/ru/coursework/gameselector/service/scenario/ScenarioService.java) и [`SelectionStore.get`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) ищут запись методом `findByIdAndOwnerId`. Для чужого и отсутствующего ID ответ одинаков — 404. Административная роль сама по себе не снимает эту проверку.

**Ограничение.** Выход не отзывает уже выданные копии JWT на сервере. До истечения срока такой токен может оставаться действительным. Роли берутся из токена, поэтому изменение ролей в БД не отражается мгновенно в уже выданном JWT.

<a id="python"></a>

## 9. Взаимодействие Java и Python

**Простыми словами.** Java отвечает за пользователей, данные и допустимость игры. Python получает готовые числа, считает штрафы и сортирует. База и HTTP ему не требуются. Код алгоритма и обмена со стандартными потоками находится в [python/selection_engine.py](../../python/selection_engine.py).

**Контракт.** В этом обмене есть три разных представления данных. Смешивать их при показе не стоит.

| Граница | Содержимое | Что открыть |
|---|---|---|
| Клиент → Java | При сохранении передаются настройки, при запуске достаточно ID сценария. | [`ScenarioCreateRequest`](../../src/main/java/ru/coursework/gameselector/dto/request/scenario/ScenarioCreateRequest.java), [`SelectionController.CreateRequest`](../../src/main/java/ru/coursework/gameselector/controller/selection/SelectionController.java), [пример настроек](../../python/examples/demo/balanced-scenario.json). |
| Java → Python | `schemaVersion=1`, `scenarioId`, `criterionGoals` с полями `code, goalType, target, min, max, weight, scale`, `candidates` с `gameId` и словарём `values`, `excludedCount`. | [`EngineRequest`](../../src/main/java/ru/coursework/gameselector/client/python/EngineRequest.java), вложенные `Goal` и `Candidate`, [полный вход движка](../../python/examples/demo/balanced-engine.json). |
| Python → Java | `status, selectedGameId, ranking, excludedCount, error`. В каждой позиции `gameId, maxDeviation, sumDeviation, deviationsByCriterion`. | [`EngineResult`](../../src/main/java/ru/coursework/gameselector/client/python/EngineResult.java), вложенные `Item` и `Deviation`, функции `select_games` и `_response`. Название игры и причины исключений добавляет Java. |

**Один фрагмент обмена для Hollow Knight.** В запросе для `PRICE_RUB` переданы цель 1000, вес 1, масштаб 1000, фактическое значение 1500. В ответе внутри `deviationsByCriterion` появится следующий элемент.

~~~json
{
  "PRICE_RUB": {
    "actual": 1500.0,
    "rawDeviation": 500.0,
    "scale": 1000.0,
    "weight": 1,
    "weightedDeviation": 0.5
  }
}
~~~

**Как работает процесс и зачем нужны проверки.**

1. [`PythonSelectionEngine.calculate`](../../src/main/java/ru/coursework/gameselector/client/python/PythonSelectionEngine.java) получает разрешение семафора. При занятых местах возвращается ошибка `BUSY`. Jackson сериализует запрос с ограничением размера. `ProcessBuilder(config.executable(), config.script())` использует заданные конфигурацией пути. Пользовательский JSON передаётся по stdin в UTF-8.
2. Три задачи одновременно записывают stdin и читают stdout и stderr. Так заполненный канал диагностики не мешает чтению результата. По умолчанию в [application.yml](../../src/main/resources/application.yml) заданы два процесса, 5 секунд ожидания и лимиты 1 МиБ, 4 МиБ и 8 КиБ соответственно. [`PythonProperties`](../../src/main/java/ru/coursework/gameselector/config/python/PythonProperties.java) не допускает тайм-аут более 5 секунд. При превышении времени `stop` принудительно завершает процесс и обнаруженных потомков. В `finally` освобождается место.
3. В Python `main` читает байты, `handle_json` разбирает один JSON, `_request` и `_goal` проверяют версию, UUID, 6–8 уникальных целей, веса, положительные масштабы и полноту фактов. Отклоняются повторные ключи, NaN и Infinity. В stdout записывается один JSON. Диагностика идёт в stderr. Успех и штатное отсутствие альтернатив дают код 0, ошибка запроса — 2, арифметики — 3, непредвиденная ошибка — 1.
4. Java проверяет код завершения, UTF-8, обязательные поля и десериализацию. [`EngineResultValidator.validate`](../../src/main/java/ru/coursework/gameselector/client/python/EngineResultValidator.java) сопоставляет с запросом число исключений, ID без пропусков и повторов, критерии, факты, веса и масштабы. Проверяются конечность чисел, максимум, сумма с допуском на погрешность сложения, порядок и первое место. В лог при наличии stderr попадают количество байтов и код завершения. Содержимое потока не копируется пользователю.

**Ограничения.** Java проверяет согласованность готовых штрафов и итогов, но не выводит заново каждый `rawDeviation` из цели и факта. Ошибку самой формулы должны выявлять независимые контрольные примеры. При изменении контракта нужно синхронно обновлять код на двух языках. Переполнение каналов, занятость всех мест и сбой запуска приводят к одной внешней ошибке. Пять секунд относятся к работе адаптера. Полное время HTTP-запроса включает также чтение и запись в БД.

<a id="errors"></a>

## 10. Валидация и обработка ошибок

**Простыми словами.** Форма помогает заметить ошибку сразу. Сервер повторяет проверки для любого клиента, а БД защищает записанные данные. Отдельно проверяется ответ процесса. Это позволяет отличить неверный ввод от отсутствия подходящих игр и от технической неисправности.

**Что показать и почему проверки разделены.**

- [`RegisterRequest`](../../src/main/java/ru/coursework/gameselector/dto/request/auth/RegisterRequest.java) и [`PasswordPolicyValidator.isValid`](../../src/main/java/ru/coursework/gameselector/validation/auth/PasswordPolicyValidator.java) проверяют email и требования к паролю регистрации. Длина 12–64, до 72 байт UTF-8, нужны верхний и нижний регистр, цифра и специальный символ. [`ScenarioCriterionRequest`](../../src/main/java/ru/coursework/gameselector/dto/request/scenario/ScenarioCriterionRequest.java) проверяет обязательные поля и вес 1–5.
- [`CriterionRules.validate`](../../src/main/java/ru/coursework/gameselector/validation/scenario/CriterionRules.java) проверяет направление цели, форму скалярного значения или интервала, точность и диапазоны. Например, бюджет и диск положительны, оценки в пределах 0–100, сложность целая от 1 до 5, для часов `0 ≤ min ≤ max`. [`ScenarioValidator.issues`](../../src/main/java/ru/coursework/gameselector/validation/scenario/ScenarioValidator.java) проверяет повторы, справочники, жанры для `GENRE_MATCH` и минимальное число активных целей при запуске.
- [`GameCatalogRules.validate`](../../src/main/java/ru/coursework/gameselector/validation/catalog/GameCatalogRules.java) требует источник и дату для заполненной оценки критиков. Игра без оценки может находиться в каталоге. При активной цели по критикам она будет исключена, при отключённой отсутствие этой оценки не препятствует расчёту.
- Для API [`ApiExceptionHandler`](../../src/main/java/ru/coursework/gameselector/exception/handler/ApiExceptionHandler.java) и [`ApiErrors.body`](../../src/main/java/ru/coursework/gameselector/exception/handler/ApiErrors.java) формируют [`ApiError`](../../src/main/java/ru/coursework/gameselector/dto/response/ApiError.java) с полями `errorCode, message, timestamp, path, fieldErrors`. Для отказов в цепочке безопасности используется `ApiErrors.write`. В браузере [`ScenarioPages.mapErrors`](../../src/main/java/ru/coursework/gameselector/controller/scenario/ScenarioPages.java) сопоставляет индексы переданных целей со строками формы, [`BrowserErrors`](../../src/main/java/ru/coursework/gameselector/exception/handler/BrowserErrors.java) выбирает страницу ошибки.

| Ситуация | Поведение и точка в коде |
|---|---|
| Плохой JSON или неизвестное поле | 400, `ApiExceptionHandler.malformed`, код `MALFORMED_REQUEST`. |
| Пять активных целей при запуске, интервал 40–20 | 400, `VALIDATION_FAILED`. `ScenarioPages.run` или `save` возвращает форму с ошибками. |
| Нет действительного JWT в закрытом API / нет роли ADMIN | 401 / 403, [`SecurityConfiguration.apiSecurity`](../../src/main/java/ru/coursework/gameselector/config/security/SecurityConfiguration.java). Браузер без входа может быть перенаправлен на `/login`. |
| Чужой результат / старая версия сценария | 404 в [`SelectionStore.get`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionStore.java) / 409 в [`ScenarioService.patch`](../../src/main/java/ru/coursework/gameselector/service/scenario/ScenarioService.java). |
| После исключений остался пустой набор | `NO_ALTERNATIVES`, нет победителя, рейтинг пуст, причины сохранены. API возвращает 201 за созданную запись истории. |
| Тайм-аут, сбой процесса или неверный ответ Python | 503, `SELECTION_ENGINE_UNAVAILABLE` в [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java). В браузере [engine-error.html](../../src/main/resources/templates/scenario/engine-error.html). Новая запись истории не создаётся, хотя схема БД допускает статус ERROR. |
| Непредвиденное исключение | 500, `ApiExceptionHandler.unexpected` или `BrowserErrors.unexpected`. В ответе нет стека исключения. |

**Ограничения.** Подсказка о числе целей в JavaScript сама не блокирует отдельную кнопку запуска. Решающая проверка выполняется сервером. Часть сообщений валидаторов написана по-английски. Клиенту трудно различить причины 503 без дополнительной диагностики.

<a id="tests"></a>

## 11. Тестирование и показ преподавателю

**Простыми словами.** Формулы можно проверить на маленьком примере без инфраструктуры. Отдельно нужно доказать, что приложение передаёт правильные числа, сохраняет все позиции вместе и показывает результат только владельцу. Поэтому в репозитории есть несколько уровней проверок.

| Что проверяется | Конкретный тест или сценарий | Что он доказывает |
|---|---|---|
| Математика Python | [test_selection_engine.py](../../python/tests/test_selection_engine.py), `DeviationTest`, `RankingTest.test_numeric_game_id_breaks_full_tie`, `SelectionEngineTest.test_weight_changes_winner` | Все четыре типа цели, нулевые и положительные отклонения, порядок по z, S и ID, влияние веса. `test_all_candidate_and_goal_permutations_are_identical` проверяет независимость от порядка входа. |
| Правила Java | [`CriterionScalePolicyTest.rangeZeroWidthAndNarrowRangeHaveScaleOne`](../../src/test/java/ru/coursework/gameselector/scenario/CriterionScalePolicyTest.java), [`ScenarioValidatorTest.genreDeletedAfterInitialValidationCannotSilentlyDisappearFromSnapshot`](../../src/test/java/ru/coursework/gameselector/scenario/ScenarioValidatorTest.java) | Нормализация узкого интервала и защита от пропажи выбранного жанра. |
| Реальный процесс | [`PythonSelectionEngineTest.realPythonMatchesManualExample`](../../src/test/java/ru/coursework/gameselector/selection/PythonSelectionEngineTest.java), `invalidJsonIsControlled`, `timeoutAtFiveSecondsTerminatesPidAndAdapterCanBeReused` | Вызов скрипта, контроль ошибок формата и завершение зависшего процесса. |
| Сценарий от API до БД | [`SelectionPipelineIntegrationTest.realPipelineHistoryOwnershipAndRecalculation`](../../src/test/java/ru/coursework/gameselector/scenario/SelectionPipelineIntegrationTest.java), `filterOrWithinAndBetweenAndMultipleReasons`, `emptyAndEngineFailureAreDistinctAndNoFailureRowIsStored`, `databaseFailureRollsBackResultAndEveryItem` | Spring Boot, MockMvc, PostgreSQL через Testcontainers, Mockito Spy для движка. Проверяются повторный запуск, фильтры, разница между пустым ответом и сбоем, откат записи. |
| HTML | [`ScenarioBrowserIntegrationTest.fiveGoalsSaveAsDraftButRunIsRejectedBeforeEngine`](../../src/test/java/ru/coursework/gameselector/scenario/ScenarioBrowserIntegrationTest.java) и `resultsCompareThreeHistoryAndFrozenFacts` | Формы и страницы через MockMvc. Здесь движок заменён с помощью `@MockitoBean`. Это проверка представления и управления запуском. |
| Доступ и каталог | [`AuthSecurityIntegrationTest.cookieSessionAndQueryTokenNeverAuthenticateApiAndBadBearerDoesNotFallBack`](../../src/test/java/ru/coursework/gameselector/security/AuthSecurityIntegrationTest.java), [`CatalogAdminIntegrationTest.serviceLayerAlsoRejectsUserWithoutHttpSecurity`](../../src/test/java/ru/coursework/gameselector/catalog/CatalogAdminIntegrationTest.java) | Разделение способов входа и проверка прав даже при прямом вызове сервиса. |
| История и транзакции | [`PostgresPersistenceTest.resultSnapshotsAndRankingSurviveEditingAndDeletionOfGameAndScenario`](../../src/test/java/ru/coursework/gameselector/persistence/PostgresPersistenceTest.java), `historyRejectsSqlMutationWrongOwnerAndDuplicateRanks`, [`OperationEventsTest.eventsAreObservedOnlyAfterSuccessfulCommit`](../../src/test/java/ru/coursework/gameselector/OperationEventsTest.java) | Ограничения PostgreSQL и публикация в журнал только после успешной фиксации. |
| Работа в браузере | [browser-smoke.ps1](../../scripts/qa/browser-smoke.ps1) и [browser_smoke.py](../../scripts/qa/browser_smoke.py), функции `navigate` и `fill` | Работа с настоящими страницами, сохранение, запуск, мобильный размер окна, повтор и переход к истории. |

**Как воспроизвести проверки из корня проекта в PowerShell.** Первые две команды используют Python. Для последней нужны JDK 21, Maven Wrapper, доступный Docker и Python для интеграционных тестов.

~~~powershell
python -m unittest discover -s python/tests
python scripts/demo/verify_demo.py
.\mvnw.cmd -B "-DrequireDocker=true" verify
~~~

**Что проверено при подготовке материала.** Все тесты Python прошли (61 из 61). `verify_demo.py` без `--url` подтвердил 26 мест в каждом готовом примере и победителей 900005 и 900004. Этот режим обращается только к Python. Java-тесты, запуск PostgreSQL и браузерные сценарии здесь разобраны по исходникам, без повторного запуска. Часть тестов помечена `@Testcontainers(disabledWithoutDocker = true)`, поэтому без Docker возможны пропуски. [`DockerRequirementTest.dockerMustBeAvailableWhenExplicitlyRequired`](../../src/test/java/ru/coursework/gameselector/persistence/DockerRequirementTest.java) делает отсутствие Docker явной ошибкой при указанном флаге.

**Предел проверки производительности.** В задании ориентир — 3 секунды для 200 допустимых игр и восьми критериев с выводом результата. `SelectionPipelineIntegrationTest.syntheticTwoHundredCandidatesPerformance` выполняет один прогрев и пять измерений [`SelectionService.create`](../../src/main/java/ru/coursework/gameselector/service/selection/SelectionService.java), сохраняет время и число подготовленных SQL-операторов в `target/selection-performance.json`. В замер не входят переход по HTTP и отрисовка HTML. По одному этому тесту нельзя подтвердить выполнение ориентира для всей страницы.

### Сценарий устной демонстрации

1. Войти как USER, открыть карточку Firewatch и показать отсутствие оценки критиков. Объяснить, когда это исключает игру.
2. Создать и сохранить сценарий из раздела 3.5. Запустить его отдельной кнопкой. На исходных демонстрационных данных показать 26 мест и одну причину исключения.
3. Сравнить Hollow Knight, Celeste и Terraria. На первой паре объяснить роль суммы при одинаковом максимуме, на третьей игре — почему меньшая сумма сама по себе не даёт победу.
4. Скопировать сценарий, изменить только вес цены с 1 на 5, сохранить и снова запустить. Объяснить, почему у Terraria штраф за цену остаётся нулевым.
5. Открыть оба результата в истории. Завершить выводом о том, что система показывает компромисс между целями и позволяет проверить, как личные приоритеты влияют на выбор.
