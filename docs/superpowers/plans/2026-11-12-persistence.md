# План этапа 2: хранение данных

**Цель:** Liquibase-схема, JPA mappings/repositories и PostgreSQL-тесты.
**Контракт:** ADR 0003, architecture.md, decision-model.md и DOCX.
Реализация в текущем checkout; файлы этапа 1 и документы пользователя сохраняются.
Один Maven-модуль Java 21/Boot 3.5.16; без сервисов, API, Python и HTML.

1. Инспекция и ADR: типы, ownership, nullable оценки, FK delete policy,
   immutable snapshots, размещение persistence-кода, стратегия интеграционных тестов.
2. Compose db: pinned PostgreSQL, volume, .env.example, healthcheck, loopback port.
3. Миграции: 001 users/profile; 002 catalog; 003 profile genres/scenarios/criteria;
   004 results/items/history guards. Проверки диапазонов, уникальности, индексы.
4. JPA: общая безопасная identity equality; mutable versioned aggregates;
   JSONB deep copies; LAZY связи; immutable history; Spring Data repositories.
5. Тесты: чистая миграция и повторное применение; Hibernate validate; repository
   roundtrip/ownership/связи; CHECK/FK/unique; сохранение истории после удаления;
   запрет изменения snapshot; equality до/после persist и для proxy.
6. Запуск Docker/чистой PostgreSQL, mvnw test/verify, compose logs, diff --check,
   проверка секретов. При недоступном Docker — явные skipped и честный блокер.

Приоритет проверки: ownership при неверной паре owner/scenario; NULL критика;
NaN/Infinity в numeric; удаление игры с результатом; повторная миграция.
Коммит, демоданные и следующий этап не входят в работу.
