# SSR auth/profile — этап10

Рабочие страницы: GET /login, GET /register, POST /register, POST /login,
POST /logout, GET /profile, POST /profile. GET / перенаправляет на вход
или профиль. HTML и /api/v1/** используют отдельные контроллеры.
Регистрация вызывает AuthService.register, профиль — ProfileService напрямую;
сервер не обращается к собственному REST API. После регистрации — вход,
после login — /profile; сохранение профиля использует redirect + flash.

## Навигация и ресурсы

По явному уточнению пользователя показываются только работающие ссылки.
Гость: вход/регистрация; USER/ADMIN: профиль, роль и POST-выход.
Каталог, сценарии, история и админка появятся в меню вместе с их HTML-страницами.
Авторизация ADMIN на сервере сохранена; скрытие ссылок её не заменяет.

Общие Thymeleaf fragments: head/header/footer/flash/form errors.
Есть error views400/403/404/500, безопасные HTML errors отдельно от ApiError.
Auto escaping, labels, fieldset/legend, aria-invalid/описания ошибок, skip link,
клавиатурный focus, viewport meta и адаптивная сетка.
Bootstrap5.3.8 CSS и MIT LICENSE находятся в static/vendor/bootstrap.
Источник: https://cdn.jsdelivr.net/npm/bootstrap@5.3.8/dist/css/bootstrap.min.css
(скачан при разработке, CDN в браузере не используется).
Upstream SHA256: d85327d99c7a3ee1f9b5d0500d1370acea3ad2db39c163c2f51f232baedbdede.
Локально добавлен завершающий LF; никаких npm/frontend build tools.
Bootstrap JS не нужен; app.js только переводит фокус на неверное поле.
Никаких AJAX mutation, localStorage/sessionStorage или токенов в DOM/URL.

## Профиль

Email read-only, без name в форме. Изменяются displayName, жанры, языки,
платформы, cpu/gpu/ramGb/diskGb. Owner берётся только из проверенного JWT.
Binding allowlist исключает ownerId/role; неожиданные form/query параметры
отклоняются. Проверяется parameter map, а не весь suppressedFields:
Spring MVC может добавлять в binder также обычные HTTP headers.
Служебные поля CSRF и checkbox markers разрешены.

Языки/платформы выбираются из фактических значений каталога, как требует
существующий ProfileService. Сохранённые, но уже отсутствующие значения
показываются выбранными с предупреждением; пользователь осознанно снимает
их, вместо молчаливой потери предпочтений при сохранении другого поля.
Пустые checkbox-наборы корректно очищаются. Жанры проверяются по справочнику.
PC и остальные поля используют Bean Validation; ошибка не отражает пароль.

## Security regression и найденная причина браузерного403

API принимает только Bearer, cookie не авторизует /api/v1/**.
HTML использует только JWT HttpOnly cookie; SameSite=Lax, Secure в HTTPS
(и по default рабочей конфигурации), local HTTP — явное исключение профиляlocal.
Установка/удаление cookie используют JwtCookies с одинаковыми path/domain.
Сессия нужна только для CSRF/flash, аутентификация в неё не сохраняется.
Все mutation forms содержат серверный CSRF. Logout — только POST.

Реальный Edge smoke выявил, что явный sessionCreationPolicy(IF_REQUIRED)
в Security6.5 включает implicit SessionManagementFilter. При NullSecurityContextRepository
каждая cookie JWT-аутентификация считалась новым входом и удаляла session CSRF,
включая запросы CSS/favicon. В HTML chain применяется
requireExplicitAuthenticationStrategy(true), а IF_REQUIRED оставлен как default:
его явный setter конфликтует с explicit strategy в этой версии.
Form login по-прежнему выполняет fixation/CSRF strategies один раз при входе.
CSRF не отключён и cookie не переведена в Bearer API.
Не возвращать implicit SessionManagementFilter в HTML chain без regression.

## Реальные проверки 2026-11-12

mvnw.cmd -B -DrequireDocker=true test:202 теста,0 failures/errors/skips.
AuthSecurityIntegrationTest включает реальный CSRF из Thymeleaf без
.with(csrf()), одну сессию login→profile, загрузку CSS до POST,
отказ со старым токеном входа, browser headers/checkbox markers.
Проверены регистрацию/ошибки/BCrypt, login/logout flags, собственный профиль,
несанкционированные поля, stale preferences, USER→ADMIN403 и cookie→API401.

Edge headless: реальная регистрация→вход→сохранение PC/имени→выход;
HttpOnly/SameSite=Lax, JWT отсутствует в HTML, POST безCSRF403.
Viewport390×844 без горизонтального overflow; screenshot визуально проверен.
Временный аккаунт удалён, сервер и браузер остановлены.
Изолированные browser profiles и diagnostic helpers — ignored .tools,
они не являются частью приложения или обязательной проверки сборки.

Следующий этап: HTML каталог; затем сценарии/история/результаты по существующим
application contracts. Ни одна из этих страниц не создана на этапе10.
