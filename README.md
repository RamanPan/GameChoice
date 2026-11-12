# GameChoice

Этап14: [план, coverage и реальные проверки](docs/test-plan.md),
[performance200×8](docs/performance.md). Воспроизводимые smoke/check scripts — `scripts/qa/`.

Этап13: [результаты, сравнение3–5 и история](docs/results-ui.md).

Этапы11–12: [SSR каталог/ADMIN](docs/catalog-ui.md), [формы сценариев и запуск](docs/scenario-ui.md).

Этап10: SSR регистрация/вход/профиль, локальный Bootstrap и CSRF — [browser-ui.md](docs/browser-ui.md).

Этап9: pipeline подбора и история — [REST контракт](docs/selections-api.md).

Учебный сервис выбора компьютерной игры методом Chebyshev Goal Programming.
Этап 9: PostgreSQL/Liquibase/JPA, auth/profile, каталог, сценарии, Python и подбор.
`GET /health` → `200 text/plain UP` — liveness. Реализованы auth/profile API
и минимальная браузерная форма /login с CSRF и JWT-cookie. Добавлены ADMIN API
каталога, GET /api/v1/games с фильтрами/поиском/пагинацией, подробная карточка
и справочники. Каталог требует USER/ADMIN Bearer по архитектурному контракту.
Сценарии поддерживают ownership, PATCH/version, copy, снимок жанров и явные фильтры.
Черновики допускаются; подготовка целей к расчёту требует≥6 активных критериев.
Реализованы Python CLI Chebyshev GP и Java ProcessBuilder-адаптер этапа8.
Контракт и ресурсные лимиты: [integration-python.md](docs/integration-python.md).
Бизнес-страницы ещё не реализованы. Демоигры не добавляются автоматически.

## Требования и контракт

Исходная постановка прочитана из
[DOCX](docs/requirements/СППР_Постановка_курсовой_Chebyshev_Goal_Programming_Игры.docx)
через `word/document.xml` внутри ZIP. Файл
[серии промптов](docs/prompts/Codex_Chebyshev_Games_15_prompts.md) — вспомогательный план.
Действующий контракт для следующих этапов:

- [Архитектура, пакеты, безопасность и маршруты](docs/architecture.md).
- [Восемь критериев и математическая модель](docs/decision-model.md).
- [ADR 0001: технологические решения](docs/adr/0001-foundation.md).
- [ADR 0002: DISK_GB и H вместо RAM/M](docs/adr/0002-disk-normalization.md).
- [Хранение данных: таблицы, mappings, ограничения и тесты](docs/persistence.md).
- [ADR 0003: PostgreSQL и неизменяемая история](docs/adr/0003-persistence-and-history.md).
- [Auth/profile: маршруты, DTO, токены, CSRF и ошибки](docs/authentication.md).
- [ADR 0004: раздельные Bearer/cookie политики](docs/adr/0004-authentication-and-profile.md).
- [ADMIN каталог: DTO, маршруты и curl](docs/catalog-api.md), [ADR 0005](docs/adr/0005-admin-catalog.md).
- [Read-only каталог и справочники: параметры, JSON, SQL и curl](docs/api.md), [ADR 0006](docs/adr/0006-catalog-read-api.md).
- [Сценарии: CRUD/copy, DTO, черновики, масштабы и snapshot](docs/scenarios-api.md), [ADR 0007](docs/adr/0007-scenario-contract.md).
- [Python CLI: JSON v1, числовой профиль и команды](docs/python-contract.md), [ADR 0008](docs/adr/0008-python-selection-engine.md).
- [Ручной пример минимакса](docs/decision-model.md#ручной-пример-этапа-7), [готовый JSON](python/examples/selection_request.json).

## Закреплённые версии

| Компонент | Версия | Обоснование |
| --- | --- | --- |
| Java | 21 (`--release 21`) | Требование задания, LTS; использовать JDK 21 для сборки и запуска |
| Spring Boot | 3.5.16 | Стабильный доступный релиз линии 3.5.x, подтверждён Maven Central; Boot 4 не используется |
| Maven | 3.9.16 | Стабильная линия 3.9.x; одинаковая сборка через Wrapper |
| Maven Wrapper | 3.3.4, `only-script` | Официальные скрипты Apache, без wrapper JAR; SHA-256 Maven закреплён в properties |
| PostgreSQL | 17.11-bookworm | Одинаковый закреплённый образ для Compose и Testcontainers |
| Testcontainers | 1.21.4 | Версия Boot BOM; только test scope, JUnit Jupiter и PostgreSQL |

Версии прямых и транзитивных библиотек закреплены родителем/BOM Spring Boot
3.5.16; версии lifecycle-плагинов наследуются из этого же родителя, Boot plugin
явно 3.5.16. Не используются диапазоны и динамические версии зависимостей.
`0.0.1-SNAPSHOT` — версия самого учебного приложения.
Список разрешённых зависимостей находится в [pom.xml](pom.xml): MVC, Validation,
Thymeleaf, Security + стандартный OAuth2 Resource Server/JOSE для собственных JWT,
JPA, PostgreSQL driver, Liquibase, Boot Test, Testcontainers, Security Test.
Bootstrap и Python будут добавлены на своих этапах; сейчас внешних UI-ресурсов нет.

Источники версий: [Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/),
[управление зависимостями](https://docs.spring.io/spring-boot/3.5/reference/using/build-systems.html),
[Maven](https://maven.apache.org/download.cgi),
[Wrapper](https://maven.apache.org/tools/wrapper/).
Согласно [объявлению релиза](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/),
3.5.16 — последний OSS-релиз поколения 3.5.x; линия выбрана по условию учебного задания.

## Сборка и тесты

Нужны JDK 21 и доступ к Maven Central при первом запуске. Установленный Maven
не требуется. Wrapper кэширует Maven в пользовательском `.m2/wrapper/dists`,
зависимости Maven по умолчанию в `.m2/repository`.
Проверьте `JAVA_HOME`: он должен указывать на каталог JDK 21, не на `bin`.

PowerShell:

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-21'
.\mvnw.cmd -version
.\mvnw.cmd -B -DskipTests compile
.\mvnw.cmd -B test
.\mvnw.cmd -B verify
git diff --check
```

Linux/macOS (если файл перенесён с Windows, сначала `chmod +x mvnw`):

```sh
./mvnw -version
./mvnw -B -DskipTests compile
./mvnw -B test
./mvnw -B verify
git diff --check
```

`ApplicationSmokeTest` сам активирует `test`: поднимает MVC и настоящие security
chains, проверяет health, требование аутентификации и POST без CSRF. Профиль
**явно** исключает DataSource/Hibernate JPA/repositories; пять repositories
заменены mock только в этом web-only smoke test. JWT public fixture — только src/test.
H2 и фиктивного PostgreSQL нет. Этот тест не подтверждает работу PostgreSQL,
JPA, Liquibase, ролей или JWT.
Их проверяет `AuthSecurityIntegrationTest`: реальный PostgreSQL, BCrypt/JWT,
API/HTML login, профиль, роли, негативные токены, cookie/session isolation и CSRF.
`CatalogReadIntegrationTest` проверяет поиск/OR/AND/count/страницы/сортировку/null,
сохранённую Bearer-политику и SQL bound: 4 SELECT для1/10/50 карточек и detail
на свежем persistence context. `CatalogAdminIntegrationTest` проверяет CRUD/историю.

`PostgresPersistenceTest` активирует отдельный `postgres-test` без исключения
автоконфигурации БД. Testcontainers создаёт чистую PostgreSQL, Liquibase выполняет
пять changeSets, Hibernate валидирует схему. Тесты проверяют повторную миграцию,
repositories, FK/CHECK/unique, JSONB, optimistic locking, ownership и историю.
Если Docker недоступен, этот класс явно пропускается. Для обязательной приёмки:

```powershell
.\mvnw.cmd -B -DrequireDocker=true test
.\mvnw.cmd -B -DrequireDocker=true verify
.\mvnw.cmd -B '-Dtest=PostgresPersistenceTest#liquibaseCreatesAllTablesAndSecondLoadDoesNotDuplicateChangesOrRoles+repositoriesRoundTripRolesProfileAndAllCatalogCollectionsWithUnknownCritic' test
```

`DockerRequirementTest` при `-DrequireDocker=true` требует Docker и превращает
его отсутствие в ошибку сборки. Без этого флага пропускается только эта
дополнительная проверка обязательности Docker (это видно в отчёте Surefire).
Compose-БД и Testcontainers-БД независимы: тесты не изменяют локальный volume.

## Запуск

Приложение auth/profile требует БД. Профиль test зарезервирован для web-only
JUnit smoke с mock persistence, а не для запуска auth без PostgreSQL.
`curl.exe http://localhost:8080/health` возвращает `UP` после рабочего запуска.

Для `local` нужен запущенный Docker Desktop / Docker Engine:

```powershell
Copy-Item .env.example .env
# Замените POSTGRES_PASSWORD в .env собственным локальным значением.
# Задайте JWT_SECRET: Base64 случайных >=32 байт; пустой/слабый ключ остановит старт.
python -c "import base64,secrets; from pathlib import Path; p=Path('.env'); s=p.read_text(); p.write_text(s.replace('JWT_SECRET=\n','JWT_SECRET='+base64.b64encode(secrets.token_bytes(32)).decode()+'\n'))"
docker compose up -d db
docker compose ps db
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
docker compose logs db
```

Не перезаписывайте существующий `.env`. Формат файла — простые строки
`KEY=value`, без кавычек и shell-выражений; используйте, например, случайный
пароль из букв/цифр. Compose читает `.env`; профиль `local` импортирует этот
же файл как Java properties. Значения `DB_*` из окружения имеют приоритет.
Без профиля `.env` не импортируется и все `DB_*` обязательны.
Если 5432 занят/запрещён ОС, измените `POSTGRES_PORT`, например на 55432:
local автоматически использует этот порт. При недоступной БД запуск завершается
ошибкой, перехода в режим без persistence нет.

Сервис называется `db`, volume `postgres_data` (с префиксом Compose-проекта).
Первый запуск создаёт БД/пользователя из `.env`; изменение этих переменных
не меняет учётные данные уже инициализированного volume. `docker compose down`
сохраняет данные. Не используйте `down -v`, если данные требуется сохранить.
При будущем добавлении приложения в Compose задавайте ему
`DB_URL=jdbc:postgresql://db:5432/<имя БД>` и зависимость от healthy `db`.

| Переменная | Поведение |
| --- | --- |
| `DB_URL` | Обязательна без профиля; local строит URL из `POSTGRES_PORT`/`POSTGRES_DB` из `.env` (5432/game_selector по умолчанию) |
| `DB_USERNAME` | Обязательна без профиля; local использует `POSTGRES_USER` (game_selector по умолчанию) |
| `DB_PASSWORD` | Обязательна без профиля; local использует `POSTGRES_PASSWORD` из `.env`, пароля по умолчанию нет |
| `JWT_SECRET` | Обязательный Base64-ключ >=32 случайных байт; local читает .env, без профиля — окружение |
| `JWT_TTL` | По умолчанию `15m`, допустимо 1–30m |
| `JWT_COOKIE_SECURE` | По умолчанию true; в local false для HTTP; для HTTPS всегда Secure |
| `JWT_COOKIE_DOMAIN` | Пусто: host-only cookie; опциональный одинаковый domain при выдаче/удалении |
| `PYTHON_EXECUTABLE` | Интерпретатор, default `python3` (Windows: `python` или абсолютный путь) |
| `PYTHON_SCRIPT` | Скрипт адаптера, default `python/selection_engine.py` |

Liquibase включён; master: `db/changelog/db.changelog-master.yml`.
JPA использует `ddl-auto=validate`, `open-in-view=false`. Таблицы создаются
миграциями; повторный запуск не дублирует схему и справочные роли USER/ADMIN.
Нет профиля по умолчанию, который отключал бы БД.

Не сохраняйте реальные секреты в Git; `.env` игнорируется и импортируется
только профилем local. JWT cookie — HttpOnly, SameSite=Lax, с CSRF для изменяющих
браузерных запросов; Secure для HTTPS. Подробные запросы/ответы и честный контракт
logout (без отзыва JWT) зафиксированы в authentication.md.

## Уточнение нормализации

Восьмой критерий — `DISK_GB`, масштаб `H > 0` (ГБ). RAM/M из упомянутой
в серии промптов ошибочной формулировки не применяются. В найденном DOCX
раздел 4.1 уже говорит о месте на диске; подробности в ADR 0002.

