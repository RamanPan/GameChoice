# ADR0009: SSR каталог и сценарии

Дата:2026-11-12. Статус: принято для этапов11–12.

Прямое требование этапа11 — публичное чтение HTML каталога. Старый контракт
ADR0006 защищал Bearer REST: он сохранён на /api/v1/**. GET /games/** разрешён
гостям, CatalogReadService/CatalogReferenceService теперь доступны как
публичные read-only application операции; ADMIN write services не ослаблены.
SSR не выполняет HTTP вызовов к собственному API и не дублирует фильтрацию.

На этапе12 SSR сценариев использует existing ScenarioService/SelectionService
с cookie JWT, CSRF и owner. Существующие JSON DTO не меняются: отдельный
form DTO фиксирует строки восьми кодов, browser list получает batch counts.
Полный engine snapshot и Python алгоритм не меняются.

Поскольку этап12 требует redirect /selections/{id}, но запрещает подробный
result/history UI, этот URL пока показывает минимальный итог запуска.
NO_ALTERNATIVES — понятное отдельное состояние с причинами, engine error —
503, а не пустая рекомендация. Полная таблица рейтинга и история — этап13.
