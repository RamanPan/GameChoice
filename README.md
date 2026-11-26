# GameChoice — выбор игры методом Chebyshev Goal Programming

Курсовая СППР: Java 21 / Spring Boot 3, PostgreSQL / Liquibase, JWT / CSRF,
Thymeleaf / Bootstrap 5 и Python CLI. Пользователь задаёт 8 целей, получает
рейтинг с объяснением ограничивающего критерия, сравнивает 3–5 игр и сохраняет
историю. Минимум 6 критериев должны быть активны.

Демо содержит 27 **существующих** игр: Portal 2, Terraria, Hollow Knight,
Stardew Valley, Hades, The Witcher 3 и другие. Названия, разработчики,
издатели, платформы, жанры и ссылки сверены с публичными карточками Steam;
числовые показатели, возраст и требования ПК — **демонстрационные данные**,
`is_demo=true`, а не официальная статистика Steam/Metacritic/HLTB.
У Firewatch намеренно отсутствует critic rating. Детали происхождения:
[demo-data.md](docs/demo-data.md).

Для защиты: [объяснение метода](docs/course-defense.md),
[сценарий на 5–7 минут](docs/demo-script.md),
[фактическая приёмка](docs/acceptance-report.md).

## Требования

Для запуска на host: JDK **21**, Python **3.10+**, Docker Engine/Desktop с
Compose v2 и доступом к Linux containers. Maven **3.9.16** скачает Wrapper
(`mvnw` / `mvnw.cmd`, закреплён SHA-256); установленный Maven не обязателен.
`JAVA_HOME` должен указывать на JDK 21. Python использует только standard library.
Для полного Docker-варианта на host нужны только Docker/Compose: Java 21,
Maven и Python 3 устанавливаются **в образе**, Python host не используется.
Первый build требует сети для Maven dependencies и base images/packages.

## Настройка

Из корня чистого checkout (не перезаписывайте уже настроенный `.env`):

```sh
cp .env.example .env
```

Windows PowerShell:

```powershell
Copy-Item .env.example .env
$env:JAVA_HOME='C:/path/to/jdk-21'
py -3 -c "import sys; print(sys.executable)"
```

Отредактируйте `.env`: собственный `POSTGRES_PASSWORD`, `JWT_SECRET`, при
необходимости `POSTGRES_PORT` (например 55432). JWT_SECRET — Base64 минимум
32 случайных байт. Сгенерировать значение можно командой ниже; вставьте его
только в `.env`, не публикуйте:

```sh
python3 -c "import base64,secrets; print(base64.b64encode(secrets.token_bytes(48)).decode())"
```

На Windows используйте `py -3 -c ...`. Формат `.env`: `KEY=value`, без кавычек,
shell-подстановок и пробелов по краям. Для паролей удобно использовать случайные
буквы/цифры; избегайте `$`, `#`, `\` из-за различий Compose и Java properties.
Файл игнорируется Git и исключён из Docker build context.

Для host в `.env` задайте `PYTHON_EXECUTABLE` абсолютным путём из `sys.executable`
на Windows (прямые `/` допустимы). Значение `py -3` не подходит для ProcessBuilder:
это команда с аргументом, а настройка принимает путь к одному executable.
В Docker всегда используется свой `python3` и `/app/python/selection_engine.py`.

## Запуск: PostgreSQL в Docker, Java на host

```sh
docker compose up -d db
./mvnw spring-boot:run
```

Windows:

```powershell
docker compose up -d db
.\mvnw.cmd spring-boot:run
```

Maven `spring-boot:run` по умолчанию выбирает `local,demo` (настройка в pom.xml).
Профиль `local` импортирует `.env`, задаёт localhost JDBC и HTTP cookies,
`demo` — отдельный Liquibase changelog с 27 играми. Для host-каталога без demo
добавьте `-Dspring-boot.run.profiles=local`. Docker app явно выбирает `local,demo`.
Переменные процесса имеют приоритет над `.env`. Остановка Java: Ctrl+C.

## Полный запуск в Docker

```sh
docker compose config --quiet
docker compose --profile app up -d --build --wait
docker compose --profile app ps
```

Откройте <http://localhost:8080/games>. Дождитесь `healthy` у app и db.
Вариант foreground: `docker compose --profile app up --build`.
Остановка с сохранением каталога/истории:

```sh
docker compose --profile app down
```

Не запускайте host и app-контейнер одновременно на одном порту8080.
`APP_PORT` меняет опубликованный порт контейнера; host при необходимости
настройте через `SERVER_PORT`. PostgreSQL доступен только на loopback.
Named volume `postgres_data` сохраняет данные между перезапусками.
Смена пароля в `.env` не меняет пароль существующего PostgreSQL volume.
Не удаляйте volume с нужными данными; используйте прежние credentials либо
отдельный Compose project для чистой демонстрации.

## USER, ADMIN и два демонстрационных сценария

USER создаётся на <http://localhost:8080/register>. Политика пароля:
12–64 символа, верхний/нижний регистр, цифра, специальный символ, ≤72 байт UTF-8.
Вход — <http://localhost:8080/login>. Пароли сохраняются только как BCrypt.

Для ADMIN до старта задайте собственные `DEMO_ADMIN_EMAIL` и
`DEMO_ADMIN_PASSWORD` в `.env`. Bootstrap активен только в профиле `demo`,
валидирует пару и создаёт **новый** аккаунт USER+ADMIN. Существующий аккаунт
не повышается в роли и не получает новый пароль. После создания можно очистить
эти две переменные и перезапустить приложение: вход сохранится. Никакого
общего demo-пароля или JWT secret в Git нет.

Для создания двух сценариев через настоящий API можно использовать helper
(host Python нужен только для этого необязательного helper). Выберите новый
email и собственный пароль через environment:

```sh
export DEMO_USER_EMAIL='your-demo-user@example.test'
read -rs DEMO_USER_PASSWORD; export DEMO_USER_PASSWORD
python3 scripts/demo/verify_demo.py --url http://localhost:8080
```

PowerShell (пароль не попадает в историю команд):

```powershell
$env:DEMO_USER_EMAIL='your-demo-user@example.test'
$env:DEMO_USER_PASSWORD=[System.Net.NetworkCredential]::new('',(Read-Host 'USER password' -AsSecureString)).Password
py -3 scripts/demo/verify_demo.py --url http://localhost:8080
Remove-Item Env:DEMO_USER_PASSWORD
```

Helper регистрирует нового USER, сохраняет оба сценария и результаты,
проверяет весь ranking, историю, HTML login/compare3 и CSRF; печатает ссылки
результатов без токенов/паролей. Повтор с тем же email вернёт409 — используйте
уже созданные сценарии в UI либо новый email.
Fixtures доступны отдельно в `python/examples/demo/*-scenario.json` для
`POST /api/v1/scenarios`; `*-engine.json` — вход production Python CLI.

На неизменённом demo-каталоге balanced (цена вес1): **Hollow Knight**,
z=0.5, S=1.05; budget (цена вес5): **Terraria**, z=0.9, S=0.9.
Это расчёт по учебным значениям, не объективный рейтинг качества игр.

## Страницы и API

| URL | Доступ / назначение |
| --- | --- |
| `/health` | public liveness, `UP` |
| `/games`, `/games/{id}` | публичный каталог и карточка |
| `/register`, `/login` | регистрация и вход |
| `/profile` | собственный профиль USER/ADMIN |
| `/scenarios`, `/scenarios/new`, `/scenarios/{uuid}/edit` | собственные цели/фильтры, copy/run/delete |
| `/selections`, `/selections/{uuid}` | собственная история и объяснение |
| `/selections/{uuid}/compare?gameIds=900005&gameIds=900006&gameIds=900024` | compare3, только ID из этого результата |
| `/admin/games`, `/admin/genres` | ADMIN управление каталогом |
| `POST /api/v1/auth/register`, `/api/v1/auth/login` | выдача собственного Bearer JWT |
| `/api/v1/profile`, `/api/v1/games`, `/api/v1/reference/*` | API с Bearer |
| `/api/v1/scenarios`, `/api/v1/selections` | API сценариев, расчётов, истории с ownership |
| `/api/v1/admin/games`, `/api/v1/admin/genres` | ADMIN API |

API принимает только `Authorization: Bearer <JWT>`; browser использует
HttpOnly JWT-cookie и CSRF на изменяющих формах. Чужие scenario/result →404,
USER→ADMIN →403. Logout browser удаляет cookie; Bearer живёт до TTL.
Контракты: [auth](docs/authentication.md), [catalog](docs/api.md),
[scenarios](docs/scenarios-api.md), [selection](docs/selections-api.md).

## Проверки

```sh
./mvnw -B clean verify
./mvnw -B -DrequireDocker=true clean verify
python3 -m unittest discover -s python/tests -v
python3 scripts/demo/verify_demo.py
python3 scripts/qa/check_repository.py
git diff --check
git status --short
```

Windows: `./mvnw` заменяется на `.\mvnw.cmd`, `python3` на `py -3`.
Для Java→Python tests задайте `PYTHON_EXECUTABLE` реальным путём Python.
`-DrequireDocker=true` обязателен для строгой приёмки: без Docker часть
интеграций иначе skipped. Используется настоящий PostgreSQL Testcontainers,
без H2; рабочая Compose-БД не изменяется тестами. Performance fixture содержит
200 synthetic кандидатов ×8 целей, а рабочий каталог —27 записей.

Дополнительные Windows smoke runners:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/qa/release-smoke.ps1 -PythonExecutable C:/path/to/python.exe
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/qa/browser-smoke.ps1 -PythonExecutable C:/path/to/python.exe
```

Первый создаёт отдельный уникальный Compose project на портах18080/55439,
fresh volume, временные credentials, проверяет реальные USER/ADMIN, полный
ranking, restart/SIGTERM и удаляет только свои контейнеры/volume. Второй
запускает реальный Chromium/Edge с CDP, использует Compose db, отдельную
временную БД и собранный `target/*.jar`. Release-логи — в игнорируемом
`.tools/release/`, browser-логи/экраны — в `target/qa/`. Реальные demo-кадры
включены отдельно в [docs/screenshots](docs/screenshots/README.md).
Конкретные выполненные команды и ограничения — [acceptance report](docs/acceptance-report.md).

## Переменные окружения

| Переменная | Значение / смысл |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | имя/пользователь/обязательный собственный пароль db |
| `POSTGRES_PORT` | host port PostgreSQL, default5432 |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | явное переопределение JDBC для host; контейнер использует db:5432 |
| `JWT_SECRET` | обязательный Base64 ≥32 random bytes |
| `JWT_TTL` | default15m |
| `JWT_COOKIE_SECURE` | false для local HTTP, true для HTTPS |
| `SPRING_PROFILES_ACTIVE` | окружение при запуске jar; demo требует local,demo; Maven задаёт profiles в plugin |
| `PYTHON_EXECUTABLE`, `PYTHON_SCRIPT` | executable и существующий script path; default python3, python/selection_engine.py |
| `PYTHON_TIMEOUT` | default5s, максимум5s |
| `PYTHON_MAX_PROCESSES` | default2; pipe/input/output limits см. application.yml |
| `DEMO_ADMIN_EMAIL`, `DEMO_ADMIN_PASSWORD` | opt-in bootstrap нового ADMIN, только demo |
| `DEMO_USER_EMAIL`, `DEMO_USER_PASSWORD` | только helper создания двух сценариев |
| `APP_PORT` | Docker app host port, default8080 |

## Диагностика

DB connection refused: `docker compose ps db`, `docker compose logs --tail 80 db`,
проверьте `POSTGRES_PORT`/`DB_URL`, свободный порт и readiness healthcheck.
Password authentication failed после смены `.env`: проверьте credentials уже
существующего volume. `docker compose config --quiet` проверяет конфигурацию;
полный `config` раскрывает секреты, не публикуйте его вывод.

Invalid JWT secret: сгенерируйте новый Base64 ключ описанным способом;
при смене ключа старые токены перестанут работать. Ошибка cookie/login на HTTP:
проверьте `local` и `JWT_COOKIE_SECURE=false`.

Python startup/path error: из корня проверьте
`python3 --version`, `python3 scripts/demo/verify_demo.py`, существование
`python/selection_engine.py`, `PYTHON_EXECUTABLE` без аргументов. На Windows
найдите executable через `py -3 -c "import sys; print(sys.executable)"`.
Timeout/ошибка процесса →503, без ложного победителя и успешной записи истории;
смотрите category в server logs. «Нет альтернатив» — отдельный бизнес-результат,
проверьте фильтры и missing values, это не ошибка Python.

В Docker: `docker compose logs --tail 100 app`,
`docker compose exec app python3 --version`, `docker compose exec app id`.
Обложки требуют доступа к Steam CDN; при отсутствии сети UI использует локальный
`/assets/game-cover.svg`, Bootstrap уже находится в репозитории.

Исходная [постановка](docs/requirements/СППР_Постановка_курсовой_Chebyshev_Goal_Programming_Игры.docx),
[test-plan](docs/test-plan.md), [архитектура](docs/architecture.md),
[математический контракт](docs/decision-model.md), [Python integration](docs/integration-python.md).
