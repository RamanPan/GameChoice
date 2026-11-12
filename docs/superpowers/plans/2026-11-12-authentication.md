# План этапа 3: auth/profile

Контракт: задание пользователя, DOCX, architecture.md и ADR 0004.
Один модуль Java 21/Boot 3.5.16, существующие миграции неизменны.

1. Зафиксировать flows, DTO/ошибки, профиль и конфигурацию JWT в ADR 0004.
2. Добавить resource-server starter и security-test (BOM), JWT configuration,
   строгую валидацию ключа/claims и transport-specific SecurityFilterChain.
3. Реализовать register/login/logout, атомарный profile initializer,
   BCrypt, generic login failure и минимальную браузерную login/logout flow.
4. Реализовать типизированные profile DTO/patch, owner из principal,
   проверку действующих catalog references и единые безопасные API errors.
5. Unit-тесты ключа/JWT/password; PostgreSQL integration/security tests для
   register/login/profile/roles, cookie separation, CSRF, session separation,
   невалидных JWT, logout semantics и негативного PATCH.
6. Обновить smoke test под новый HTTP-контракт, сохранив отдельный web-only
   профиль с явно mock persistence; реальные security tests используют PostgreSQL.
7. Запустить test/verify, review, ручные curl flows на Compose БД, diff --check
   и проверку секретов. Credentials/token ручных проверок — только ignored .tools.

Не реализовывать каталог/сценарии/результаты/админ CRUD/Python/полноценный UI.
