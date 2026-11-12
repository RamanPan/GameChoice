# ADR 0006: read-only каталог и пагинация без дублирования

Дата: 2026-11-12. Статус: принято для этапа 5.

DOCX, реальная модель, архитектура и ADMIN API прочитаны. Существующий контракт
требует USER/ADMIN Bearer для каталога/справочников: исключение из анонимного
доступа в задании применяется, SecurityFilterChain не меняются.
Схема не имеет soft delete: удалённая физически игра автоматически отсутствует.

GET /api/v1/games использует Specification/Criteria. q — literal substring без
учёта регистра в title либо description; пустой/пробельный q не ограничивает.
%, _ и backslash экранируются, не становятся клиентскими SQL wildcard.
Внутри genreIds/platforms/languages — OR, между категориями и диапазонами — AND.
Связи проверяются correlated EXISTS: внешняя выборка/COUNT не размножаются,
DISTINCT по корню не требуется. Положительный неизвестный genreId даёт пустой
результат, неизвестный код платформы/языка — 400.

page >=0, size 1..50, default page0/size20; offset должен помещаться в int JPA.
sort — повторяемый field[,asc|desc], allowlist id/title/releaseYear/priceRub/
playerRating/criticRating. Default id,asc. При отсутствии явного id он добавляется
как id,asc; title сравнивается case-insensitive, NULL рейтингов всегда последние.
Sort строится Criteria из allowlist, не из произвольного имени колонки.

Пагинация применяется только к корневым games. Для ID текущей страницы два
DTO projection-запроса получают жанры и платформы, без collection fetch pagination,
без вызова lazy-коллекций из цикла. До 4 SELECT для непустой страницы, включая
COUNT (Spring Data может пропустить COUNT последней/пустой страницы).
GET detail повторно использует GameResponse/GameMapper и существующий EntityGraph
жанров: остальные три коллекции читаются внутри readOnly-транзакции, до4 SELECT.

Страница имеет собственный стабильный DTO, без сериализации PageImpl/JPA entity.
Карточка содержит is_demo/dataSource/dataUpdatedAt и nullable ratings;
деталь — все характеристики/справочники/источники. Неизвестные query keys,
некорректные scalar значения/диапазоны/sort/size дают существующий ApiError400.
Query collections поддерживают repeated и comma-separated значения.

Существующие reference endpoints сохранены и задокументированы в docs/api.md.
Новые зависимости, миграции, HTML, сценарии и подбор не нужны. Contains-поиск
может сканировать таблицу; pg_trgm/новые индексы без измеренной необходимости
не добавляются в учебный каталог. OFFSET-пагинация стабильна при неизменных
данных, но не является снимком между независимыми HTTP-запросами.
