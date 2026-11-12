# Этап12: SSR сценарии

Контракт: ScenarioService create/list/get/patch/copy/delete, SelectionService.create.
Owner только из Jwt subject; все POST через cookie+CSRF, без REST self-calls.

1. Form backing DTO: восемь строк, код и тип цели определены enum, поля enabled,
   weight,target/min/max; name/version, preferredGenreIds и пять явных фильтров.
2. GET /scenarios и /new, GET /{id}/edit; POST create/update/copy/delete/run.
   Ошибки сохраняют введённое состояние и исходную version.
3. Черновики разрешены существующим backend. Run повторно проверяет≥6 active.
4. UI: единицы/направления, OR/AND, счётчик активных, range/genre hints,
   математический пример без процентов полезности. JS не рассчитывает рейтинг.
5. Run вызывает SelectionService вне транзакции контроллера; success redirect
   /selections/{id}, NO_ALTERNATIVES — отдельное состояние с причинами,
   технический сбой —503. Подробный result/history UI сюда не входит.
6. MockMvc: все8,5/6active,copy,ownership,CSRF,range/genre,run с fake engine.
7. Полный Maven test, browser smoke, docs и diff check.

Перед новой реализацией не выдавать результаты предыдущих этапов за её проверки.
