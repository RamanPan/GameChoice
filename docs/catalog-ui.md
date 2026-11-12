# SSR каталог и ADMIN — этап11

Публичные GET /games и /games/{id}. ADMIN GET /admin/games,
GET /admin/games/new, GET /admin/games/{id}/edit; POST /admin/games
и /admin/games/{id}; GET /admin/games/{id}/delete — только подтверждение,
POST /admin/games/{id}/delete — фактическое удаление.
Жанры: GET/POST /admin/genres, POST /admin/genres/{id}/edit и /delete.

CatalogPages использует CatalogReadService и CatalogQueryParser, ADMIN —
GameAdminService/GenreAdminService. JPA entity в шаблоны не передаются.
Фильтры q/genreIds/platforms/languages/yearFrom/yearTo/priceFrom/priceTo,
page,size,sort имеют смысл REST контракта. HTML adapter убирает пустые
optional range fields, которые нативная GET форма отправляет как пустые строки.
Строгий REST parser не ослаблен. Page links сохраняют все параметры;
query values кодируются form-safe, включая literal '+'→%2B.
UI sort — один основной ключ плюс стабильный ID, серверный allowlist сохранён.

Обложка имеет локальный SVG fallback при null/ошибке загрузки, включая lazy
images, которые успели завершиться до defer JS. NULL оценки — «нет данных»,
демонстрационные значения помечены на карточках и рядом с характеристиками.
Detail содержит источники,UTC даты,разработчика/издателя,языки/режимы/возраст,
требования ПК. Рейтинг не подменяется нулём.

GameForm переиспользует ограничения GameUpdateRequest, при создании
отображается в GameCreateRequest; backend проверяет поля и все связи атомарно.
Blank optional strings→null, пустые наборы явно очищаются. Версия обязательна
для update; при409 сохраняется исходная введённая версия, в том числе
у жанра, поэтому retry не перетирает конкурентные изменения.
FK/UNIQUE/optimistic conflicts безопасно отображаются как409 без SQL текста.

Публичность относится к HTML. API /api/v1/games и /reference по-прежнему
требуют Bearer; cookie не авторизует API. Application read-only сервисы
разрешают публичные вызовы; write services и /admin/** требуют ADMIN.
Все HTML mutation защищены CSRF. См. ADR0009.

Проверены девять новых MockMvc сценариев и настоящий Edge:
guest catalog/detail,ADMIN create/edit/delete,genre create,USERadmin403,
fallback недоступной обложки,390px без overflow. Скриншоты действительно
созданы: .tools/catalog-mobile.png и .tools/catalog-detail-mobile.png.
Нет новых зависимостей, внешних game API и frontend build tools.
