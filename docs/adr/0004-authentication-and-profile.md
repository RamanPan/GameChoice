# ADR 0004: аутентификация, два транспорта JWT и профиль

Дата: 2026-11-12. Статус: принято для этапа 3.

DOCX и фактические JPA/миграции повторно прочитаны. Схема этапа 2 достаточна,
новых миграций нет. Регистрация всегда создаёт USER и профиль одной транзакцией.
Auth использует порт NewAccountProfile; реализация в profile предотвращает
обратную зависимость auth → profile. DTO не содержат JPA entities/хешей.

JWT реализуется стандартным Spring Security OAuth2 Resource Server + JOSE/Nimbus,
версии из закреплённого Boot BOM, без самодельного криптографического фильтра.
Это обработка собственных JWT, внешний OAuth server/Keycloak не добавляется.
HS256, ключ JWT_SECRET — Base64 случайных ≥32 байт (≥16 различных значений байта).
Проверка ключа при старте не выводит его значение. Нет встроенного рабочего ключа.
TTL по умолчанию 15 минут, разрешён 1–30 минут. Проверяются alg, issuer, audience,
exp/iat, UUID subject, непустые известные роли USER/ADMIN; clock skew 0.
Роли в подписанном JWT действуют до expiry; смена ролей/блокировка аккаунта
не является мгновенным отзывом уже выданного JWT. Refresh/denylist не добавляются.

API chain @Order(1), matcher /api/v1/**: только Authorization Bearer, STATELESS,
NullSecurityContextRepository, без cookie/query/form fallback. CSRF исключён
только внутри этой цепочки. Register/login публичны, admin/** требует ADMIN,
остальные API — USER либо ADMIN. Logout 204 требует Bearer и означает только
обязанность клиента удалить токен; тот остаётся валиден до expiry.

HTML chain @Order(2): cookie-only resolver, HttpOnly/SameSite=Lax/Path=/,
Secure по умолчанию и всегда при request.isSecure(). Domain опциональный,
одинаковый при установке/удалении. MaxAge равен TTL. Local HTTP может явно
использовать cookie-secure=false. JSESSIONID хранит только CSRF; SecurityContext
не сохраняется в сессии. POST login/logout и будущие HTML изменения защищены
CSRF. На GET/POST /login старый JWT-cookie игнорируется для повторного входа.
При невалидном cookie на защищённом маршруте cookie очищается и вход повторяется.
Form login проверяет credentials тем же AuthenticationManager/BCrypt(12),
что API; успех → 303 /login?success и JWT-cookie, ошибка → 303 /login?error.
Минимальный Thymeleaf login содержит CSRF и logout форму; бизнес-страниц нет.
В HTML стандартный BearerTokenAuthenticationFilter/JwtAuthenticationProvider
устанавливается явно после CsrfFilter, без resource-server DSL: этот DSL добавляет
CSRF exemption для resolved tokens, что недопустимо для cookie. Криптография и
проверка claims остаются стандартными NimbusJwtDecoder/JwtAuthenticationProvider.

Пароль регистрации: 12–64 символа, максимум 72 UTF-8 байта (предел BCrypt),
с верхним/нижним регистром, цифрой и специальным символом. Login ограничивает
длину/байты, но не повторяет требования силы. Ограничение credentials применяется
в AuthenticationProvider до BCrypt, независимо от URL, а не в фильтре по сырому
requestURI. Ошибка входа одинакова для
неизвестного email, неверного пароля и disabled user. DTO credentials имеют
redacted toString; ошибки не включают rejectedValue, пароль или токен.

PATCH profile: отсутствующее поле не меняет значение; явный null запрещён;
переданный набор/объект заменяет прежний целиком, пустой набор очищает его.
Жанры должны существовать; языки/платформы — точные коды, существующие в текущем
каталоге. Пустой каталог допускает пустые предпочтения. Характеристики ПК —
типизированные cpu/gpu, ramGb/diskGb; числа конечны/неотрицательны, строки ограничены.
Неизвестные поля DTO (role, ownerId и т.п.) дают 400. Principal UUID определяет
единственный профиль; чужой ID не принимается. Future scenario/result services
обязаны применять findByIdAndOwnerId и возвращать 404 для чужих объектов;
проверка URL/роли этого не заменяет.

Уточнение архитектурного документа: прежний предполагаемый problem+json
заменяется требуемым сейчас application/json: errorCode, message, timestamp,
path, fieldErrors. Существующих бизнес-API до этапа 3 не было. Коды 400/401/403/
404/409/500 едины для MVC и Security API. Подробности JWT/stack trace не выдаются.

Источники: [Spring Security JWT 6.5](https://docs.spring.io/spring-security/reference/6.5/servlet/oauth2/resource-server/jwt.html),
[CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html),
[session management](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html).
