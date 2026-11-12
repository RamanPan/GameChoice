# Контракт auth/profile, этап 3

Решения: [ADR 0004](adr/0004-authentication-and-profile.md). Схема БД не менялась.
Классы находятся под `ru.coursework.gameselector`:
auth.application — AuthService, AccountPrincipal, DTO, порт NewAccountProfile;
auth.infrastructure — JWT, BCrypt provider, две SecurityFilterChain;
auth.web — API и браузерный контроллеры;
profile.application — ProfileService и DTO, profile.infrastructure — initializer;
shared.web — общий ApiError/ApiExceptionHandler/ApiErrors.

## HTTP API

| Маршрут | Успех | Контракт |
| --- | --- | --- |
| POST /api/v1/auth/register | 201 | JSON email/password/displayName → id/email/roles; только USER |
| POST /api/v1/auth/login | 200 | JSON email/password → accessToken/tokenType/expiresIn/expiresAt |
| POST /api/v1/auth/logout | 204 | Требует Bearer; клиент удаляет токен, сервер его не отзывает |
| GET /api/v1/profile | 200 | Профиль текущего principal |
| PATCH /api/v1/profile | 200 | Частичное изменение текущего профиля |

Регистрация создаёт пользователя, USER и профиль одной транзакцией. Email
strip/lowercase, Bean Validation и UNIQUE в PostgreSQL; гонка UNIQUE также даёт
409 ACCOUNT_EXISTS. Пароль 12–64 символа, ≤72 UTF-8 байта, верхний/нижний регистр,
цифра и символ. Только BCrypt(12) сохраняется в БД. ADMIN не назначается через API;
управление администраторами — отдельная будущая эксплуатационная процедура.
Неизвестные поля JSON запрещены, включая roles/role/ownerId/userId/passwordHash.

Login ошибки неизвестного пользователя/пароля/disabled account одинаковы:
401 INVALID_CREDENTIALS, "Invalid email or password". Синтаксически неверный
запрос — 400. Все API authentication challenges имеют WWW-Authenticate: Bearer.
Приватные ответы имеют Cache-Control: no-store; API login не устанавливает cookie.

JWT HS256: issuer/audience game-selector, subject UUID, roles USER/ADMIN,
iat/exp/jti. TTL 15m, конфигурация 1–30m. Подпись только HS256, clock skew 0,
проверяются exp, iat, срок не длиннее настроенного TTL и форма/набор ролей.
JWT_SECRET — Base64 случайных ≥32 байт; отсутствующий, короткий и очевидно
повторяющийся ключ запрещены при старте всех рабочих профилей. Зашитого ключа нет.
Тестовый public fixture существует только в src/test и не используется runtime.

## PATCH профиля

Поля: displayName (1–100, не blank), preferredLanguages (≤20 кодов до32),
preferredPlatforms (≤20 кодов до32), preferredGenreIds (≤50 положительных ID),
computerCharacteristics {cpu, gpu, ramGb, diskGb}. CPU/GPU ≤120 символов,
числа 0..1048576 ГБ. Неизвестные/нечисловые/NaN/Infinity значения запрещены.
Переданный объект/набор заменяет предыдущий, отсутствующее поле не меняется,
null запрещён, [] очищает набор. Пустой PATCH допустим как no-op.

Genre ID должен существовать; коды языков/платформ точно совпадают со значениями
текущего каталога. Пока каталог пуст, допустимы только пустые наборы этих предпочтений.
Это не новый справочник/CRUD. Проверка ссылок и получение/mapping профиля
выполняются в транзакции; owner определяется исключительно subject проверенного JWT.
Нет маршрута изменения профиля по произвольному userId.

## API ошибки

Content-Type application/json, поля всегда одной формы:

```json
{"errorCode":"UNAUTHORIZED","message":"Authentication required or token invalid","timestamp":"2026-11-12T10:00:00Z","path":"/api/v1/profile","fieldErrors":{}}
```

400 VALIDATION_FAILED/MALFORMED_REQUEST; 401 INVALID_CREDENTIALS/UNAUTHORIZED;
403 FORBIDDEN; 404 NOT_FOUND/PROFILE_NOT_FOUND; 409 ACCOUNT_EXISTS/CONFLICT;
500 INTERNAL_ERROR. Сообщения не включают email при входе, rejected values,
токен, JWT-причину, пароль/хеш или stack trace. Учебный API раньше не существовал,
поэтому переход от запланированного problem+json описан ADR, без миграции клиентов.

## Браузерный flow

GET /login — минимальный Thymeleaf template, создающий CSRF session/token.
POST /login принимает form email/password/_csrf и использует явно тот же
AuthenticationManager, что API; CredentialAuthenticationProvider ограничивает
credentials до BCrypt независимо от URL, включая encoded aliases.
Успех: 303 /login?success + game_selector_token; ошибка: 303 /login?error.
Старый JWT-cookie игнорируется на login для возможности повторного входа.

Cookie: HttpOnly, SameSite=Lax, Path=/, MaxAge=TTL, host-only по умолчанию;
JWT_COOKIE_DOMAIN задаётся одинаково при выдаче/очистке. Secure=true по умолчанию,
и всегда для HTTPS-запроса. Профиль local допускает false для HTTP localhost;
за HTTPS reverse proxy оставляйте JWT_COOKIE_SECURE=true.
POST /logout требует cookie + CSRF, возвращает 303 /login, очищает тот же cookie
с MaxAge=0 и инвалидирует CSRF-сессию. Сам JWT остаётся валиден до expiry.

HTML использует только cookie, Authorization Bearer не даёт HTML-аутентификацию.
JSESSIONID хранит CSRF, но не SecurityContext: только сессия не авторизует ни
HTML, ни API. HTML cookie JWT разбирает стандартный Spring filter/provider после
CsrfFilter; resource-server DSL здесь не используется из-за его CSRF exemptions.
API chain STATELESS, только Bearer header; cookie, query token и session игнорируются.
CSRF отключён исключительно для API chain, для HTML оставлен default repository.
Нет localStorage, refresh, denylist, Keycloak или внешнего auth server.

Будущие /api/v1/admin/** и /admin/** требуют ADMIN. Прочие бизнес-маршруты требуют
USER/ADMIN. URL/роль не заменяют ownership в будущих scenario/result services:
использовать findByIdAndOwnerId и 404 для чужого объекта. Эти сервисы ещё не созданы.

## Проверки и эксплуатационные ограничения

JwtConfigurationTest проверяет ключ/alg/issuer/audience/roles/time/signature;
PasswordPolicyTest — силу/UTF-8 лимит; TransportValidationTest — encoded login,
проверку до BCrypt и HTTPS/domain flags. AuthSecurityIntegrationTest использует
реальную PostgreSQL/Liquibase, реальные JWT/BCrypt, без mock auth/repositories.
HTML/error handlers для проверки будущих маршрутов существуют только в src/test.
ApplicationSmokeTest остаётся web-only с mock persistence; не доказывает auth.

```powershell
.\mvnw.cmd -B test
.\mvnw.cmd -B -DrequireDocker=true '-Dtest=AuthSecurityIntegrationTest' test
.\mvnw.cmd -B -DrequireDocker=true verify
```

Роль и enabled отражаются в новой выдаче JWT; уже выданные токены живут до exp.
Мгновенного отзыва нет. Rate limiting/восстановление пароля/refresh не реализованы
и не входят в этап. Не включайте HTTP-body/JDBC bind logging с credentials.
Runtime секреты хранятся в окружении или ignored .env, не в Git.
