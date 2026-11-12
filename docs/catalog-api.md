# ADMIN каталог: HTTP-контракт этапа 4

Решения: [ADR 0005](adr/0005-admin-catalog.md). Существующие миграции не менялись.
Все маршруты требуют Bearer. Изменение каталога — только ADMIN на HTTP-уровне
и в GameAdminService/GenreAdminService через @PreAuthorize.
Доступ USER к POST/PUT/DELETE = 403; без Bearer = 401. Cookie API не авторизует.

## Маршруты

| Метод / путь | Доступ | Результат |
| --- | --- | --- |
| POST /api/v1/admin/games | ADMIN | 201 GameResponse, Location /api/v1/admin/games/{id} |
| GET /api/v1/admin/games/{id} | ADMIN | 200 полная запись для редактирования |
| PUT /api/v1/admin/games/{id} | ADMIN | 200 GameResponse с актуальной version |
| DELETE /api/v1/admin/games/{id} | ADMIN | 204, удаляются игра и её собственные join rows |
| POST /api/v1/admin/genres | ADMIN | 201 GenreResponse + Location |
| GET /api/v1/admin/genres/{id} | ADMIN | 200 GenreResponse |
| PUT /api/v1/admin/genres/{id} | ADMIN | 200 GenreResponse |
| DELETE /api/v1/admin/genres/{id} | ADMIN | 204, либо 409 при наличии ссылок |
| GET /api/v1/reference/genres | USER/ADMIN | Жанры из БД, name case-insensitive ASC, затем id |
| GET /api/v1/reference/languages | USER/ADMIN | ISO 639-1 коды из JDK, по code |
| GET /api/v1/reference/platforms | USER/ADMIN | LINUX, MACOS, WINDOWS |
| GET /api/v1/reference/modes | USER/ADMIN | COOPERATIVE, MULTIPLAYER, SINGLE_PLAYER |
| GET /api/v1/reference/age-ratings | USER/ADMIN | 0+, 6+, 12+, 16+, 18+ |

Жанр: {id, name, version}. Остальные словари: массив {code, name}.
Это допустимый словарь **записи каталога**. Профиль сохраняет политику этапа 3:
выбранный язык/платформа должен уже встречаться у игры текущего каталога.
Политика auth/profile этим этапом не изменяется. Дополнительных админ-аккаунтов,
назначения ролей через регистрацию и анонимного доступа к reference нет.

## Создание и полная замена игры

GameCreateRequest и GameUpdateRequest наследуют поля GameWriteRequest.
JSON плоский; PUT имеет тот же полный состав плюс обязательную version.
Отсутствующее optional поле при PUT становится NULL, отсутствующий обязательный
набор — ошибка, [] очищает его. Наборы не добавляются поверх старых.

```json
{
  "title": "Example game",
  "description": "Demonstration only",
  "releaseYear": 2024,
  "developer": "Example developer",
  "publisher": "Example publisher",
  "coverUrl": "https://example.test/cover.png",
  "sourceUrl": "https://example.test/game",
  "priceRub": 999.00,
  "playerRating": 90,
  "criticRating": null,
  "criticRatingSource": null,
  "criticRatingUpdatedAt": null,
  "mainStoryHours": 20.5,
  "difficulty": 3,
  "diskGb": 30.125,
  "minSystemRequirements": "Example PC requirements",
  "platforms": ["WINDOWS"],
  "languages": ["ru", "en"],
  "genreIds": [],
  "modes": ["SINGLE_PLAYER"],
  "ageRating": "12+",
  "dataSource": "MANUAL",
  "dataUpdatedAt": "2026-01-01T00:00:00Z",
  "is_demo": true
}
```

Пример синтетический; приложение не добавляет эту игру автоматически.
Требуются title, releaseYear, priceRub, diskGb, dataSource, dataUpdatedAt,
is_demo, platforms/languages/genreIds/modes (могут быть пустыми).
GameResponse содержит id, version, все скалярные поля, createdAt/updatedAt,
отсортированные коды и genres как список GenreResponse вместо входного genreIds.
JPA entities не сериализуются. Поле метки демонстрации называется именно is_demo.

| Поля | Ограничения |
| --- | --- |
| title | Непустое, до255, внешние пробелы убираются |
| description / minSystemRequirements | До20000 / до5000 символов |
| developer / publisher | До255 |
| coverUrl / sourceUrl | NULL либо HTTP(S) абсолютный URL до2000, без userinfo; сервер не скачивает содержимое |
| releaseYear | Целое 1950..текущий UTC год+1 |
| priceRub | ≥0, до12 целых и2 дробных цифр |
| playerRating / criticRating | Целое 0..100 либо NULL |
| criticRatingSource / criticRatingUpdatedAt | При известной оценке обязательны; source до500; при NULL оценке оба NULL |
| mainStoryHours | NULL либо >0, до11 целых и3 дробных цифр |
| difficulty | NULL либо целое 1..5 |
| diskGb | Обязательное >0, до11 целых и3 дробных цифр (сохраняет DB NOT NULL) |
| dataSource / dataUpdatedAt | Непустой источник до100 и дата происхождения характеристик |
| все даты источников | Не из будущего; technical updatedAt не заменяет дату источника |
| platforms / languages / genres / modes | Максимум20 / 200 / 50 / 3; элементы уникальны, известны словарю/БД |
| ageRating | NULL либо допустимый код справочника |

NaN/Infinity, дробные значения рейтингов/года/сложности/ID/version, числовые
переполнения и лишние JSON поля отклоняются. Неизвестный genreId — 400 с
fieldErrors.genreIds; несуществующая игра/жанр в URL — 404. Коды регистрозависимы.
Значения unknown не становятся нулём и не заменяются заглушками.

Жанры: POST {"name":"RPG"}; PUT {"name":"Role Playing","version":0}.
Имя непустое, до100; уникальность без учёта регистра, trim перед сравнением.
Попытка удаления используемого жанра и stale version дают 409. При параллельной
записи окончательную целостность проверяют JPA @Version/DB FK/UNIQUE.
Первичная проверка всех ссылок и правил выполняется до изменения агрегата;
транзакция включает все четыре набора связей. Mapper формирует DTO до её закрытия.

## Примеры curl

Предполагается JWT уже существующей учётной записи ADMIN в переменной TOKEN;
самостоятельная регистрация по-прежнему даёт только USER. Не коммитьте token/files.
Полный пример выше сохраните в ignored `.tools/game-create.json`.

```sh
curl -i -X POST http://localhost:8080/api/v1/admin/games \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  --data-binary @.tools/game-create.json
curl -i http://localhost:8080/api/v1/admin/games/1 -H "Authorization: Bearer $TOKEN"
# Скопируйте полный write payload, добавьте актуальную version в game-update.json.
curl -i -X PUT http://localhost:8080/api/v1/admin/games/1 \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  --data-binary @.tools/game-update.json
curl -i -X DELETE http://localhost:8080/api/v1/admin/games/1 -H "Authorization: Bearer $TOKEN"
```

В PowerShell использовать curl.exe и $env:TOKEN вместо $TOKEN.
Общие ошибки — существующий ApiError {errorCode,message,timestamp,path,fieldErrors}.
400 — валидация/неизвестные ссылки/некорректные ID; 404 GAME_NOT_FOUND/GENRE_NOT_FOUND;
409 CONFLICT — версия, дубликат жанра или используемый жанр. SQL/stack trace не выдаются.

## Удаление, запросы и проверки

Физическое удаление игры не каскадирует на Genre/SelectionResult/ResultItem.
DB обнуляет только live FK, сохраняя исходные ID, JSONB, ранжирование/отклонения.
Это проверено через DELETE API с последующим чтением результата JPA.

ADMIN GET читает одну игру с жанрами EntityGraph и остальными коллекциями LAZY
внутри транзакции. Пагинации с collection fetch join нет. Существующие индексы
lower(title) text_pattern_ops, price, year и reverse genre/language/platform/mode
сохранены для будущего поиска. В этом этапе поиска, произвольного sort API,
каталожных HTML, импорта и CatalogGameUpdated без подписчиков нет.

CatalogAdminIntegrationTest использует настоящую PostgreSQL/Testcontainers,
Liquibase и JWT. Проверяет CRUD, связи, NULL critics, invalid values/refs,
401/403, @PreAuthorize вне HTTP, version/FK conflicts и сохранность истории.
Fixture entities отсоединяются перед отдельными DELETE-запросами, моделируя
реальные границы persistence context между HTTP-запросами.
