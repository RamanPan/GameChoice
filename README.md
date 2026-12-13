# GameChoice — подбор игр методом Чебышёвского целевого программирования

Курсовой проект по СППР. Пользователь задаёт цели и их веса, применяет фильтры к каталогу и получает ранжированный список игр с объяснением отклонений. Сценарий поддерживает восемь критериев, для расчёта нужны минимум шесть активных. Интерфейс позволяет сравнить от трёх до пяти игр из одного результата и вернуться к подбору через историю.

Стек проекта — Java 21, Spring Boot 3.5.16, Spring Data JPA, PostgreSQL 17, Liquibase, Thymeleaf, Bootstrap 5 и Python 3.10+.

## Быстрый запуск в Docker

Понадобятся Docker Engine или Docker Desktop с Compose v2 и поддержкой Linux-контейнеров. Скопируйте `.env.example` в `.env` командой `cp .env.example .env` или `Copy-Item .env.example .env` в PowerShell. Если `.env` уже настроен, используйте его.

Укажите в `.env` собственный `POSTGRES_PASSWORD` и `JWT_SECRET`. Ключ JWT должен быть Base64-строкой, декодируемой как минимум в 32 случайных байта. Если Python установлен локально, ключ можно сгенерировать так (в Windows замените `python3` на `py -3`):

```sh
python3 -c "import base64,secrets; print(base64.b64encode(secrets.token_bytes(48)).decode())"
```

Запишите значение в `.env` в формате `KEY=value`. Файл игнорируется Git и исключён из Docker build context.

```sh
docker compose config --quiet
docker compose --profile app up -d --build --wait
docker compose --profile app ps
```

Откройте <http://localhost:8080/games>. Если задан `APP_PORT`, используйте этот порт. JVM и Python для приложения находятся в образе. При первом запуске нужна сеть для загрузки образов, пакетов и Maven-зависимостей.

Команда `docker compose --profile app down` останавливает контейнеры с сохранением данных в томе `postgres_data`. При повторном запуске используйте действующие учётные данные уже инициализированной БД.

## Локальная разработка

Для запуска Java вне контейнера нужны JDK 21, Python 3.10+ и Docker для PostgreSQL. Укажите путь к JDK в `JAVA_HOME`. Maven Wrapper скачает Maven 3.9.16 с проверкой SHA-256. Движок подбора использует стандартную библиотеку Python.

В Linux и macOS:

```sh
docker compose up -d --wait db
./mvnw spring-boot:run
```

В Windows PowerShell:

```powershell
py -3 -c "import sys; print(sys.executable)"
docker compose up -d --wait db
.\mvnw.cmd spring-boot:run
```

На Windows укажите полученный путь в `PYTHON_EXECUTABLE` в `.env`. Java запускает один исполняемый файл, поэтому укажите путь к `python.exe` без аргументов.

`spring-boot:run` по умолчанию использует профили `local,demo`. Профиль `local` загружает `.env` и настраивает локальную БД и HTTP-cookie. Профиль `demo` добавляет демонстрационные данные отдельным changelog Liquibase. Для запуска только с `local` добавьте `-Dspring-boot.run.profiles=local`. Если БД уже содержит демо-данные от предыдущего запуска, они сохранятся. Для параллельного запуска Java и контейнера приложения задайте разные порты через `SERVER_PORT` и `APP_PORT`.

## Демонстрация

На странице `/register` создаётся учётная запись с ролью `USER`. Пароль должен содержать 12–64 символа, в том числе буквы в обоих регистрах, цифру и специальный символ. Ограничение для BCrypt — 72 байта UTF-8. Для входа используйте `/login`.

Чтобы создать администратора, до запуска с профилем `demo` задайте `DEMO_ADMIN_EMAIL` и `DEMO_ADMIN_PASSWORD` в `.env`. Bootstrap создаёт новую учётную запись с ролями `USER` и `ADMIN` и сохраняет роль и пароль уже зарегистрированного пользователя. После создания администратора переменные можно удалить из `.env`.

В демо-каталоге 51 игра. К [исходным 27 играм](src/main/resources/db/changelog/changes/007-demo-catalog.sql) [добавлены 23 игры](src/main/resources/db/changelog/changes/011-demo-series.sql) из серий Grand Theft Auto, Mass Effect, Dragon Age, Persona, Call of Duty и FIFA, а также Stellar Blade. [Миграция 012](src/main/resources/db/changelog/changes/012-demo-descriptions-gta-vi.sql) заменяет шаблонные описания и добавляет Grand Theft Auto VI. Для поиска шестой части можно ввести `GTA 6` или `GTA VI`.

Числовые показатели, возрастные ограничения и характеристики ПК заданы для учебных расчётов. Такие записи помечены `is_demo=true`. У Firewatch намеренно отсутствует оценка критиков, чтобы показать исключение игры при активном критерии. Для спортивных игр длительность соответствует примерному времени сезона в режиме карьеры.

Для создания двух демонстрационных сценариев и проверки результатов задайте новый адрес в `DEMO_USER_EMAIL`, пароль в `DEMO_USER_PASSWORD` и запустите помощник:

```sh
python3 scripts/demo/verify_demo.py --url http://localhost:8080
```

Помощник регистрирует пользователя, создаёт сценарии, сохраняет подборы и печатает ссылки на результаты. Для повторного запуска используйте новый адрес. Примеры запросов и входных данных движка находятся в [python/examples/demo](python/examples/demo).

## Страницы и API

| Маршрут | Назначение |
| --- | --- |
| `GET /health` | Проверка доступности приложения. Ответ `UP` |
| `/games`, `/games/{id}` | Публичный каталог и карточка игры |
| `/register`, `/login`, `/profile` | Регистрация, вход и личные настройки |
| `/scenarios`, `/scenarios/new`, `/scenarios/{id}/edit` | Сценарии, цели и фильтры пользователя |
| `/selections`, `/selections/{id}` | История и объяснение результата |
| `/selections/{id}/compare` | Сравнение по повторяющемуся параметру `gameIds` |
| `/admin/games`, `/admin/genres` | Управление каталогом с ролью `ADMIN` |
| `POST /api/v1/auth/register` | Создание пользователя, ответ `201 Created` |
| `POST /api/v1/auth/login` | Выдача Bearer JWT |
| `/api/v1/profile`, `/api/v1/games`, `/api/v1/reference/*` | Профиль, каталог и справочники по Bearer JWT |
| `/api/v1/scenarios`, `/api/v1/selections` | Сценарии, расчёты и история текущего пользователя |
| `/api/v1/admin/games`, `/api/v1/admin/genres` | API управления каталогом с ролью `ADMIN` |

Защищённые API-маршруты принимают `Authorization: Bearer <JWT>`. Браузер использует HttpOnly-cookie и проверку CSRF для изменяющих запросов. Запрос чужого сценария или результата возвращает `404`, а запрос административного маршрута без роли `ADMIN` — `403`. [Аутентификация](docs/authentication.md) · [Каталог](docs/api.md) · [Сценарии](docs/scenarios-api.md) · [Подбор и история](docs/selections-api.md)

## Структура проекта

Java-приложение собрано в одном Maven-модуле `ru.coursework:game-selector`. Точка входа — `ru.coursework.gameselector.Application`. Внутри слоёв используются предметные подпакеты `auth`, `catalog`, `profile`, `scenario` и `selection`, например `service.catalog`, `entity.scenario` и `dto.response.selection`.

| Пакет или каталог | Ответственность |
| --- | --- |
| `controller` | REST API и HTML-страницы |
| `service`, `validation` | Операции приложения, транзакционные границы и проверка входных данных |
| `repository`, `entity` | Запросы Spring Data JPA и модели PostgreSQL. Пакетные выборки каталога и счётчик активных критериев используют интерфейсные проекции |
| `dto`, `mapper` | Запросы, ответы, формы и преобразования MapStruct 1.6.3 |
| `config.security`, `security` | Настройки JWT, привязанные к record, и отдельные цепочки безопасности для API и HTML |
| `client.python`, `python/selection_engine.py` | Запуск отдельного процесса Python и передача JSON через stdin/stdout |
| `src/main/resources` | Thymeleaf-шаблоны, статика, конфигурация и миграции Liquibase |

Maven генерирует реализации MapStruct в `target/generated-sources/annotations`. Lombok генерирует конструкторы и аксессоры на этапе компиляции. Сохранённые результаты хранят снимки исходных данных, поэтому последующие изменения каталога или сценария не пересчитывают историю. [Математическая модель](docs/decision-model.md) · [Протокол Python](docs/python-contract.md) · [Хранение результатов](docs/persistence.md)

## Проверки

```sh
./mvnw -B -DrequireDocker=true clean verify
python3 -m unittest discover -s python/tests -v
git diff --check
```

В Windows используйте `.\mvnw.cmd` и `py -3`. Для Java-тестов интеграции с Python при необходимости задайте `PYTHON_EXECUTABLE` в окружении. Флаг `-DrequireDocker=true` требует доступного Docker. Интеграционные тесты запускают PostgreSQL через Testcontainers в отдельном контейнере. Собранный JAR находится в `target/game-selector-0.0.1-SNAPSHOT.jar`.

Дополнительные браузерные и контейнерные проверки для Windows описаны в [плане тестирования](docs/test-plan.md). Скрипты лежат в [scripts/qa](scripts/qa).

## Переменные окружения

| Переменная | Назначение |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Имя БД, пользователь и пароль. Имя и пользователь по умолчанию — `game_selector` |
| `POSTGRES_PORT` | Опубликованный порт PostgreSQL, по умолчанию `5432` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Переопределение JDBC-настроек |
| `JWT_SECRET`, `JWT_TTL` | Обязательный ключ и срок действия токена от 1 до 60 минут, по умолчанию `1h` с момента входа |
| `JWT_COOKIE_SECURE`, `JWT_COOKIE_DOMAIN` | Флаг Secure и необязательный домен cookie. В профиле `local` Secure по умолчанию выключен |
| `PYTHON_EXECUTABLE`, `PYTHON_SCRIPT` | Исполняемый файл и скрипт. По умолчанию `python3` и `python/selection_engine.py` |
| `PYTHON_TIMEOUT`, `PYTHON_MAX_PROCESSES` | Тайм-аут расчёта `5s` и максимум два одновременных процесса по умолчанию |
| `DEMO_ADMIN_EMAIL`, `DEMO_ADMIN_PASSWORD` | Создание нового администратора в профиле `demo` |
| `APP_PORT`, `SERVER_PORT` | Опубликованный порт контейнера и порт локального приложения соответственно. По умолчанию `8080` |
| `SPRING_PROFILES_ACTIVE` | Выбор Spring-профилей при прямом запуске JAR |

При ошибке подключения к БД начните с `docker compose ps db` и `docker compose logs --tail 80 db`. Если вход на локальном HTTP не сохраняется, проверьте профиль `local` и `JWT_COOKIE_SECURE=false`. При ошибке запуска подбора проверьте, что `PYTHON_EXECUTABLE` указывает на исполняемый файл и доступен `PYTHON_SCRIPT`. Ошибка процесса возвращает `503`. «Нет альтернатив» — отдельный результат, при котором стоит проверить фильтры и значения активных критериев.
