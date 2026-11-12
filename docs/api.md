# Read-only API каталога — контракт этапа 5

Подбор и история этапа9: [selections-api.md](selections-api.md).
HTML каталог публичен по требованию этапа11 — [catalog-ui.md](catalog-ui.md).
Защита описанных здесь REST маршрутов Bearer остаётся прежней.

Основание: DOCX, [architecture.md](architecture.md),
[ADR 0006](adr/0006-catalog-read-api.md). ADMIN операции описаны отдельно
в [catalog-api.md](catalog-api.md), а токены — в [authentication.md](authentication.md).

## Доступ и методы

Действующая документация закрепила Bearer USER/ADMIN для каталога. Эта политика
сохранена: без Authorization Bearer — 401, JWT-cookie и браузерная сессия не
авторизуют API. GET разрешён USER/ADMIN; запись остаётся только через ADMIN API
с дополнительной сервисной проверкой роли. Read endpoints не создают/меняют данные.

- `GET /api/v1/games` — фильтруемая страница карточек.
- `GET /api/v1/games/{id}` — полный GameResponse, актуальные справочники и источники.
- Положительный отсутствующий ID — 404 GAME_NOT_FOUND; malformed/неположительный
  ID — 400. SQL/JPA сообщения не возвращаются.

## Query параметры списка

| Параметр | Контракт |
| --- | --- |
| q | До200 символов, trim; literal substring в title **или** description без учёта регистра. Пустой/пробельный q не фильтрует. %, _ и backslash — обычные символы |
| genreIds | До50 уникальных положительных BIGINT ID; OR. Неизвестный положительный ID сам по себе даёт пустую выборку |
| platforms | До20 кодов из `/reference/platforms`; OR |
| languages | До200 ISO 639-1 кодов из `/reference/languages`; OR |
| yearFrom / yearTo | Целые 1..9999, включительные границы; from ≤ to. Можно задать только одну границу |
| priceFrom / priceTo | Неотрицательные конечные RUB, до12 целых и2 значащих дробных цифр; включительные границы, from ≤ to |
| page | Нумерация с0; default0, ≥0; offset page*size должен помещаться в int JPA |
| size | Default20, 1..50 |
| sort | Повторяемый `field[,asc|desc]`; направление по умолчанию asc; default `id,asc` |

Multi-select поддерживает repeated и comma-separated формы:
`genreIds=1&genreIds=2` и `genreIds=1,2`. Повторы значений удаляются.
Полностью пустое значение набора означает отсутствие фильтра; пустой элемент
внутри непустого CSV (`1,,2`) — ошибка. Коды регистрозависимы и не переименовываются.
Внутри одной категории — OR, между всеми настроенными категориями/диапазонами/q — AND.
Отсутствующий параметр не ограничивает выборку.

Allowlist sort: **id, title, releaseYear, priceRub, playerRating, criticRating**.
Например: `sort=priceRub,desc&sort=title,asc`. Названия полей регистрозависимы,
направление asc/desc допускает другой регистр. Повтор sort field запрещён.
Если id не указан явно, добавляется `id,asc`. Title сортируется без учёта регистра;
NULL оценок — последние и для asc, и для desc. Объектам с равными значениями
задаётся детерминированный порядок по id. При неизменных данных страницы стабильны.

Неизвестные query keys и несколько значений scalar (`page=0&page=1`) дают 400.
Неверные диапазоны, числа, коды, sort/size не исправляются молча.

## Ответ страницы

Собственный DTO, не Spring PageImpl и не JPA entity:

```json
{
  "content": [{
    "id": 1,
    "title": "Example game",
    "coverUrl": "https://example.test/cover.png",
    "releaseYear": 2024,
    "priceRub": 100.00,
    "genres": [{"id": 1, "name": "RPG", "version": 0}],
    "playerRating": 90,
    "criticRating": null,
    "platforms": ["WINDOWS"],
    "is_demo": true,
    "dataSource": "MANUAL",
    "dataUpdatedAt": "2026-01-01T00:00:00Z"
  }],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "sort": ["id,asc"]
}
```

Пример синтетический, не seed. При отсутствии совпадений content=[], totalElements=0,
totalPages=0. Страница за пределами набора — 200 с пустым content и реальным
totalElements/totalPages; last=true. genre/platform массивы отсортированы.
NULL рейтинга передаётся явно, не заменяется нулём и не удаляется из JSON.

## Подробная карточка

GameResponse переиспользует контракт ADMIN чтения, не разрешая изменения:
id/version/title/description/releaseYear/developer/publisher/coverUrl/sourceUrl,
priceRub/playerRating/criticRating/criticRatingSource/criticRatingUpdatedAt,
mainStoryHours/difficulty/diskGb/minSystemRequirements,
platforms/languages/genres/modes/ageRating,
dataSource/dataUpdatedAt/is_demo/createdAt/updatedAt.
Связанные жанры и их названия актуальны на момент чтения, не исторический snapshot.
Часы — основное прохождение, diskGb — место на диске; математического подбора нет.

## Справочники

Все маршруты уже реализованы и проверены, требуют USER/ADMIN Bearer:

| GET | Ответ и порядок |
| --- | --- |
| `/api/v1/reference/genres` | `[ {id,name,version} ]` из БД; name case-insensitive ASC, затем id |
| `/api/v1/reference/platforms` | `[ {code,name} ]`: LINUX, MACOS, WINDOWS |
| `/api/v1/reference/languages` | `[ {code,name} ]`: ISO 639-1 из JDK21, code ASC, name — английское название |
| `/api/v1/reference/modes` | `[ {code,name} ]`: COOPERATIVE, MULTIPLAYER, SINGLE_PLAYER |
| `/api/v1/reference/age-ratings` | `[ {code,name} ]`: 0+, 6+, 12+, 16+, 18+ |

Это словари допустимых значений каталога/фильтров, не текущие facets/count.
Не каждый код обязан встречаться в текущих играх; фильтр такого кода вернёт [].
Сохранение предпочтений профиля по-прежнему использует отдельное правило этапа3:
язык/платформа должны встречаться в текущем каталоге. Сценарии пока не реализованы;
на этапе6 использовать зафиксированную OR/AND семантику и модель критериев.

## Ошибки

Существующий ApiError, application/json:
`{errorCode,message,timestamp,path,fieldErrors}`. Для параметров — 400
VALIDATION_FAILED с fieldErrors; 401 без Bearer; 404 GAME_NOT_FOUND для detail.
Ни entities, ни stack trace, ни SQL не сериализуются.

## Curl

Предполагается Bearer USER/ADMIN в TOKEN, а ID жанров получены из reference API.

```sh
curl -i -G http://localhost:8080/api/v1/games \
  -H "Authorization: Bearer $TOKEN" --data-urlencode 'q=war' \
  --data-urlencode 'genreIds=1' --data-urlencode 'genreIds=2' \
  --data-urlencode 'languages=ru' --data-urlencode 'priceTo=1500' \
  --data-urlencode 'page=0' --data-urlencode 'size=10' \
  --data-urlencode 'sort=priceRub,asc'
curl -i http://localhost:8080/api/v1/games/1 -H "Authorization: Bearer $TOKEN"
curl -i http://localhost:8080/api/v1/reference/genres -H "Authorization: Bearer $TOKEN"
```

В PowerShell — curl.exe и $env:TOKEN.

## Реализация и проверка SQL

CatalogQueryParser → CatalogReadService (readOnly transaction) → GameSpecifications
+ GameRepository. EXISTS-предикаты по many-to-many/element collections сохраняют
одну строку на игру и точный COUNT без outer DISTINCT. Criteria ORDER BY не
попадает в COUNT. Пагинация относится только к корневой выборке.
Затем два projection-запроса на ID страницы получают genre/platform DTO rows,
без обхода lazy-коллекций в цикле и без collection fetch join с pageable.

На PostgreSQL 17.11, холодном persistence context и60 fixture games тестом измерено:
страницы size1/10/50 — **4 SELECT** каждая (корни, count, genres, platforms);
detail — **4 SELECT** (корень с жанрами и три коллекции). Spring Data может
не выполнять COUNT для короткой последней/пустой страницы. Hibernate statistics
сброшена после INSERT fixtures; второй уровень/результаты предыдущего чтения
не скрывают запросы. Fixtures существуют только в тесте.

Contains q может сканировать title/description; существующий prefix-индекс
не обещает ускорение `%substring%`. При значительно большем каталоге нужен
отдельный замер плана. OFFSET не гарантирует неизменные страницы при параллельной
записи между HTTP-запросами. Схема не имеет soft delete, физически удалённых игр
в выборке нет. Новых зависимостей/миграций на этапе5 нет.

## Сценарии (этап 6)

Полный контракт CRUD/copy, DTO, черновиков и подготовки целей приведён в
[scenarios-api.md](scenarios-api.md). Все операции /api/v1/scenarios требуют Bearer
и ограничены владельцем; ADMIN не обходит ownership.
