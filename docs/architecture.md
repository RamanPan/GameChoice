# Архитектурный контракт

[Диаграммы последовательности основных пользовательских сценариев](sequence-diagrams.md)

Статус: этапы 1–13: backend и SSR auth/profile, каталог, сценарии, результаты/сравнение/история.
Проверки этапа14: [test-plan.md](test-plan.md), [performance.md](performance.md).
Источник — DOCX из `docs/requirements/`, прочитанный через XML внутри архива.
Текущая реализация: Application, health, security chain, Liquibase, JPA entities,
repositories, auth/profile services/API, JWT и минимальная форма login.
Добавлены ADMIN CRUD игр/жанров, read-only каталог с поиском/фильтрами/пагинацией
и чтение словарей. Python CLI, Java ProcessBuilder, REST подбор и immutable
история реализованы. Добавлены SSR регистрация/вход/профиль, общие фрагменты и
локальный Bootstrap. HTML каталог/ADMIN и формы сценариев реализованы.
Подробные результаты, сравнение3–5 и история реализованы: [results-ui.md](results-ui.md).
SSR контракты: [catalog-ui.md](catalog-ui.md), [scenario-ui.md](scenario-ui.md),
[ADR0009](adr/0009-public-catalog-and-scenario-ssr.md).
Контракт и обязательная CSRF regression: [browser-ui.md](browser-ui.md).
Математический контракт — [decision-model.md](decision-model.md).
Контракт хранения — [persistence.md](persistence.md), уточнения — [ADR 0003](adr/0003-persistence-and-history.md).
Контракт безопасности — [authentication.md](authentication.md), [ADR 0004](adr/0004-authentication-and-profile.md).
Контракт ADMIN каталога — [catalog-api.md](catalog-api.md), [ADR 0005](adr/0005-admin-catalog.md).
Контракт read-only API — [api.md](api.md), [ADR 0006](adr/0006-catalog-read-api.md).
Контракт сценариев — [scenarios-api.md](scenarios-api.md), [ADR 0007](adr/0007-scenario-contract.md).
Сценарии поддерживают черновики, ownership, copy и подготовку целей с Java scale;
POST/GET /api/v1/selections и GET /api/v1/selections/{id} реализованы.
Контракт pipeline/snapshot — [selections-api.md](selections-api.md).
Пакеты scenario.domain/application/web и
scenario.infrastructure.persistence разделяют правила, use cases, HTTP и JPA.
Контракт Python CLI v1 — [python-contract.md](python-contract.md),
[ADR0008](adr/0008-python-selection-engine.md); Java ProcessBuilder —
[integration-python.md](integration-python.md), этап8.

## Форма приложения и имена

Один Maven-модуль `ru.coursework:game-selector`, один Spring Boot процесс,
одна PostgreSQL БД. Модульность обеспечивается предметными пакетами,
без микросервисов, внешнего брокера и отдельного frontend build pipeline.
Корень `ru.coursework.gameselector`; точка входа `Application`.

| Пакет относительно корня | Ответственность и владение данными |
| --- | --- |
| `auth` | User, Role, BCrypt, выдача/проверка JWT, раздельные API/HTML SecurityFilterChain |
| `profile` | Профиль текущего пользователя, предпочтения и сведения о компьютере |
| `catalog` | Игры, жанры и справочники; изменения только ADMIN |
| `scenario` | Сценарии, цели, веса и жёсткие фильтры владельца |
| `selection` | Оркестрация подбора, результат, рейтинг, снимки входных данных, порт расчёта и Python-адаптер |
| `shared` | Только общие технические элементы; сейчас `web.HealthController` |

Пакеты закреплены `package-info.java`. В каждом предметном пакете по мере
появления кода используются `domain`, `application`, `infrastructure`, `web`.
Не создавать пустые сервисы/репозитории и интерфейсы без потребителя.
Домен не зависит от MVC, JPA-адаптеров или Python. Web зависит от application,
infrastructure реализует порты application/domain. JPA mapping и репозитории
принадлежат своему модулю; чужие JPA repositories из контроллеров запрещены.
Публичные application-операции/DTO обеспечивают взаимодействие между модулями,
без циклических зависимостей. `shared` не хранит бизнес-правила модулей.

## Схема взаимодействий

```mermaid
flowchart LR
    Browser[Браузер: Thymeleaf / Bootstrap 5] --> HTML[Spring MVC: HTML controllers]
    Client[HTTP клиент] --> API[Spring MVC: REST controllers]
    HTML --> App[Application: use cases]
    API --> App
    App --> Domain[Domain: инварианты / цели / фильтры]
    App --> JPA[JPA repositories / adapters]
    JPA --> DB[(PostgreSQL)]
    App --> Port[selection: SelectionEngine port]
    Port --> Adapter[PythonSelectionEngine adapter]
    Adapter -->|ProcessBuilder / UTF-8 JSON stdin| Python[Python 3 CLI]
    Python -->|JSON stdout / diagnostics stderr| Adapter
```

`SelectionEngine` — предполагаемый порт в `selection.application`,
`PythonSelectionEngine` — будущий адаптер в `selection.infrastructure`.
На этапе 1 их нет: потребитель появится при реализации подбора.
Контроллеры не запускают Python и не выполняют расчёт. Java проверяет
владельца, цели и доступные данные, применяет фильтры, формирует снимок;
Python рассчитывает отклонения, z, сумму и ранжирование.
Запись результата и его элементов — короткая транзакция после успешной
валидации ответа. Не держать транзакцию/соединение БД во время Python-процесса.
Снимок хранит цели, веса, масштабы, фильтры, значимые характеристики и версию
алгоритма для воспроизводимости. Локальные Spring-события `SelectionCalculated`
и `CatalogGameUpdated` публикуются внутри транзакций записи, обработчики
`@TransactionalEventListener` логируют только после commit. Rollback не
порождает запись об успешной операции. В логах только result/game ID,
status/count/operation, без owner/email/целей/паролей/JWT. Внешний брокер не нужен.

## Python и JSON

Отдельный CLI на стандартной библиотеке Python 3; фиксированные executable
и script из конфигурации, `ProcessBuilder` со списком аргументов, без shell
и пользовательских фрагментов команды. Вход — один JSON UTF-8 через stdin,
затем stdin закрывается. Stdout содержит только один JSON-ответ, stderr —
диагностику; оба потока нужно читать без взаимной блокировки и с лимитами.
Тайм-аут 5 секунд охватывает выполнение и обмен; при превышении завершать
процесс и его потомков, обрабатывать exit code. Сети и `eval` Python не нужны.

Предполагаемый вход: `scenarioId`, `criterionGoals` (code, target/min/max,
weight, scale), `candidates` (gameId и все активные значения).
Выход: `status`, `selectedGameId`, `ranking` (gameId, maxDeviation,
sumDeviation, deviationsByCriterion), `excludedCount`, ошибка при неуспехе.
Java проверяет структуру, конечность чисел, полноту и уникальность gameId,
принадлежность кандидатов снимку, порядок и согласованность winner/ranking.
Некорректный JSON, код завершения и тайм-аут — ошибка расчёта, а не «нет игр».
Схема v1, коды exit и сопоставление PreparedScenario зафиксированы в
[python-contract.md](python-contract.md). Лимиты потоков/процесса уточняются при
реализации адаптера; Python не применяет фильтры и не пересчитывает scale.

REST использует DTO и Bean Validation; JPA entities не сериализуются наружу.
Ошибки — единый `application/json`: errorCode/message/timestamp/path/fieldErrors,
без stack trace/секретов (уточнение ADR 0004);
предусмотреть 400, 401, 403, 404, 409, 500/503. Числа должны быть конечными,
нельзя подменять отсутствующее значение нулём. Округление — только для UI.

## Безопасность и ownership

Роли: USER работает с профилем, каталогом и собственными сценариями/результатами;
ADMIN управляет каталогом и справочниками. Администратор не получает неявный
доступ к частным сценариям/результатам других пользователей.
Идентификатор владельца берётся из проверенного principal, а не тела запроса.
Чтение, изменение, удаление, копирование, повторный расчёт сценария и доступ
к результату проверяют ownership в application; запросы к БД ограничиваются
ownerId. Для чужого или отсутствующего объекта возвращать 404, не раскрывая
наличие чужих данных. `/profile` всегда относится к текущему principal.

Целевая стратегия:

- `/api/v1/**`: JWT только из `Authorization: Bearer ...`, stateless. Cookie
  аутентификации полностью игнорируется на этих маршрутах. Лишь при этом
  условии для API разрешается исключение CSRF. Наличие browser cookie само
  по себе не даёт API права на чтение/запись. Перед включением исключения — тест.
- HTML: JWT в Secure HttpOnly-cookie, SameSite=Lax, ограниченный TTL.
  Изменяющие POST/PUT/PATCH/DELETE требуют CSRF-токен, в том числе logout.
  Формы Thymeleaf передают токен; JS использует выделенный CSRF header.
  SameSite не заменяет CSRF. Серверная CSRF-сессия допустима для HTML,
  бизнес-аутентификация при этом остаётся JWT.
- Будущая API цепочка отделяется matcher/order от HTML цепочки. Общий default
  — запрет; CORS не открывать всем origin. Пароли только BCrypt, подпись JWT
  из окружения, проверять срок/подпись/ожидаемые claims. Непустой достаточно
  стойкий секрет проверяется при старте. JWT использует HS256, issuer/audience,
  TTL 15m и стандартные Spring/Nimbus encoder/decoder; подробности ADR 0004.
- Выход из HTML очищает cookie; обычный stateless JWT остаётся действителен
  до expiry. API logout не обещает немедленного отзыва без отдельного механизма.
  Не логировать пароли, JWT и частные данные профиля.

Текущая политика: API register/login публичны; прочие API требуют USER/ADMIN,
admin/** — ADMIN. HTML GET/POST login публичен, POST login защищён CSRF,
logout/бизнес-маршруты требуют JWT-cookie и CSRF для изменений. Аутентификация
не сохраняется в сессии. Автосоздание стандартного пользователя Boot исключено;
используется явный account-backed provider, общего fallback account нет.

## Карта маршрутов

Реализованы GET `/health`, API auth/register/login/logout, GET/PATCH API profile
и HTML GET/POST `/login`, POST `/logout`; ADMIN POST/GET(one)/PUT/DELETE games/genres
и GET `/api/v1/reference/{genres,languages,platforms,modes,age-ratings}`.
Реализованы GET `/api/v1/games` и `/api/v1/games/{id}`; доступ USER/ADMIN
сохранён по действующему контракту, без анонимного чтения.
Прочие маршруты ниже **планируются**,
их обработчики не созданы; политика роли/аутентификации уже действует.

| REST | Назначение / будущий доступ |
| --- | --- |
| `POST /api/v1/auth/register`, `/api/v1/auth/login` | Регистрация/вход, публичные после реализации |
| `POST /api/v1/auth/logout` | Завершение клиентской аутентификации |
| `GET/PATCH /api/v1/profile` | Текущий пользователь |
| `GET /api/v1/games`, `/api/v1/games/{id}` | Каталог/карточка, USER или ADMIN |
| `GET/POST /api/v1/scenarios` | Собственные сценарии |
| `GET/PATCH/DELETE /api/v1/scenarios/{id}` | Владение сценарием |
| `POST /api/v1/scenarios/{id}/copy` | Копирование собственного сценария |
| `POST /api/v1/selections` | Расчёт по собственному сценарию |
| `GET /api/v1/selections`, `/api/v1/selections/{id}` | Собственная история/результат |
| `POST /api/v1/admin/games` | ADMIN создаёт игру |
| `PUT/DELETE /api/v1/admin/games/{id}` | ADMIN изменяет/удаляет |
| `GET/POST /api/v1/admin/genres`, `PUT/DELETE /api/v1/admin/genres/{id}` | ADMIN управляет жанрами |

| HTML | Назначение / будущий доступ |
| --- | --- |
| `GET /`, `/login`, `/register` | Начало/вход/регистрация |
| `POST /login`, `/register`, `/logout` | HTML формы с CSRF |
| `GET /profile`, `POST /profile` | Собственный профиль |
| `GET /games`, `/games/{id}` | Каталог и карточка |
| `GET /scenarios`, `/scenarios/new`, `/scenarios/{id}/edit` | Сценарии владельца |
| `POST /scenarios`, `/scenarios/{id}`, `/scenarios/{id}/delete`, `/scenarios/{id}/copy` | Формы владельца с CSRF |
| `POST /scenarios/{id}/run`, `GET /selections`, `/selections/{id}` | Расчёт/история/результат владельца |
| `GET /selections/{id}/compare` | Сравнение минимум трёх игр из собственного результата |
| `GET /admin/games`, `/admin/games/new`, `/admin/games/{id}/edit`, `/admin/genres` | ADMIN формы |
| `POST /admin/games`, `/admin/games/{id}`, `/admin/games/{id}/delete`, `/admin/genres`, `/admin/genres/{id}`, `/admin/genres/{id}/delete` | ADMIN изменения с CSRF |

И HTML, и REST используют одни application use cases; HTML controller не делает
HTTP-вызов собственного API. Имена отдельных будущих routes уточняются с
обновлением контракта до реализации.

## Профили и границы проверки

Обычный профиль требует DB_URL/DB_USERNAME/DB_PASSWORD; `local` импортирует
`.env` как properties, строит URL/username из POSTGRES_* и берёт пароль из
DB_PASSWORD либо POSTGRES_PASSWORD. Он подключается к настоящему PostgreSQL. При отказе БД
запуск завершается ошибкой. `ddl-auto=validate`, `open-in-view=false`.
Liquibase включён и выполняет последовательные SQL changeSets.

Только явно выбранный `test` исключает `DataSourceAutoConfiguration`,
`HibernateJpaAutoConfiguration`, `JpaRepositoriesAutoConfiguration`.
Он нужен для smoke test веб-контекста без persistence, не является рабочим
профилем и не заменяет интеграционную проверку PostgreSQL/Liquibase.
Отдельный `postgres-test` в src/test/resources включает Liquibase и JPA validate,
получает URL/credentials от Testcontainers; H2 не используется.
Security не меняется между профилями. Actuator не подключён.
