# План этапа 5: чтение каталога

Контракт: задание, DOCX, architecture.md и ADR 0006. Один модуль, без новых
зависимостей/миграций; Bearer USER/ADMIN и ADMIN write API сохраняются.

1. Определить строгий query parser, allowlist sort, DTO карточки/страницы.
2. Реализовать Specification с EXISTS для связей и Criteria ordering/count.
3. Добавить две projection queries на ID страницы, readOnly service и controller;
   detail переиспользует существующий DTO/mapper.
4. PostgreSQL tests: q case/escape/empty, OR/AND, ranges, unknown refs, count,
   paging/stable sort/nulls, invalid inputs, detail/reference/access/read-only.
5. Hibernate statistics для нескольких размеров страницы и detail: число SQL
   ограничено и не растёт по одному запросу на карточку.
6. test/verify, review, реальные curl с q/двумя жанрами/языком/ценой/detail,
   diff --check/секреты и docs/api.md. Не переходить к этапу 6.
