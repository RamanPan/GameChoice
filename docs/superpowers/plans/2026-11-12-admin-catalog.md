# План этапа 4: ADMIN каталог

Контракт: DOCX, architecture.md, decision-model.md, ADR 0005.
Один Maven-модуль Java 21/Boot 3.5.16; auth и применённые миграции сохраняются.

1. Зафиксировать плоские DTO, PUT/version, справочники, ошибки и delete policy.
2. Добавить каталог DTO/валидацию чисел/URL, словари кодов и explicit mapper.
3. Реализовать транзакционные game/genre services с @PreAuthorize ADMIN,
   атомарную замену связей, 400/404/409 и чтение справочников USER/ADMIN.
4. Добавить контроллеры POST/GET(one)/PUT/DELETE admin games/genres и reference GET.
5. PostgreSQL integration tests: CRUD, все связи/дедупликация, nullable critics,
   неизвестные ссылки/диапазоны/URL/даты, stale version, конфликт жанра,
   USER403/anonymous401 и запрет прямого вызова сервиса без ADMIN.
6. Сохранить/удалить игру с историей и проверить снимки/ID/FK через JPA/SQL.
7. mvnw test/verify, независимое ревью, реальные curl ADMIN/USER, diff --check
   и проверка секретов; обновить документацию. Не переходить к этапу 5.
