# API сценариев (этап 6)

Bearer API, роли USER/ADMIN. Администратор также видит только свои сценарии.
Owner берётся из JWT subject, не принимается в JSON. Для чужого и отсутствующего
UUID одинаковый404 во всех detail/PATCH/DELETE/copy и prepareForCalculation.
Ошибки имеют общий ApiError;400 — входные данные,401 — нет Bearer,
403 — недостаточная роль,404 — сценарий не найден,409 — конфликт version/FK.

| Метод | URL | Успех |
| --- | --- | --- |
| POST | /api/v1/scenarios |201, Location + detail |
| GET | /api/v1/scenarios?page=0&size=20 |200, страница только owner |
| GET | /api/v1/scenarios/{id} |200, detail |
| PATCH | /api/v1/scenarios/{id} |200, detail с новой version |
| DELETE | /api/v1/scenarios/{id} |204 |
| POST | /api/v1/scenarios/{id}/copy |201, новый ID, Location + detail |

Список: page≥0, size1..50, default20; ограниченный32-битным integer offset.
Порядок createdAt DESC, id ASC стабилен. Ответ content[] содержит
id/name/version/createdAt/updatedAt, затем page/size/totalElements/totalPages.
Коллекции целей для списка не загружаются.

## Создание

name — обязательная непустая строка≤200 UTF-16 code units, strip по краям.
criteria —0..8 записей уникальных code (по умолчанию[]); отсутствие кода означает
ненастроенный критерий. preferredGenreIds — множество положительных BIGINT
из /api/v1/reference/genres, default[]. filters — объект ниже, default пустой.
Неизвестные поля запрещены. Дубликаты элементов множеств удаляются;
регистр кодов не меняется скрыто: WINDOWS и ru — канонические значения.

Пример восьми активных целей (заменить42 действующим genre ID):

```json
{
  "name": "Вечерняя игра",
  "criteria": [
    {"code":"PRICE_RUB","goalType":"UPPER","enabled":true,"weight":5,"target":2500},
    {"code":"PLAYER_RATING","goalType":"LOWER","enabled":true,"weight":4,"target":80},
    {"code":"CRITIC_RATING","goalType":"LOWER","enabled":true,"weight":3,"target":75},
    {"code":"MAIN_STORY_HOURS","goalType":"RANGE","enabled":true,"weight":2,"min":10,"max":30},
    {"code":"GENRE_MATCH","goalType":"LOWER","enabled":true,"weight":4,"target":80},
    {"code":"DIFFICULTY","goalType":"EXACT","enabled":true,"weight":2,"target":3},
    {"code":"RELEASE_YEAR","goalType":"LOWER","enabled":true,"weight":1,"target":2020},
    {"code":"DISK_GB","goalType":"UPPER","enabled":true,"weight":3,"target":120}
  ],
  "preferredGenreIds": [42],
  "filters": {
    "allowedPlatforms": ["WINDOWS"],
    "allowedLanguages": ["ru","en"],
    "allowedModes": ["SINGLE_PLAYER"],
    "allowedAgeRatings": ["12+","16+"],
    "excludedGenreIds": []
  }
}
```

Для каждой записи code/goalType/enabled/weight обязательны; weight — целое1..5.
Только target для UPPER/LOWER/EXACT; только min и max для RANGE.
Неиспользуемые числовые поля можно опустить или передать null.
B и H>0; пороги оценок/жанров0..100; часы0≤min≤max;
difficulty — целое1..5, releaseYear — целое1950..текущий UTC год+1.
Числа конечные, максимум12 целых/6 дробных значащих разрядов.
Ненулевая точность не округляется. Веса и IDs принимаются целыми JSON numbers.
goalType не выбирается произвольно: соответствие выше фиксировано кодом.

filters хранит только явные значения. Все списки необязательные/пустые —
категория выключена. Коды проверяются по тем же словарям, что каталог:
WINDOWS/LINUX/MACOS; ISO639-1 языки; SINGLE_PLAYER/COOPERATIVE/MULTIPLAYER;
0+/6+/12+/16+/18+. Жанры проверяются по справочнику.
OR внутри разрешающего списка, AND между категориями; запрещённый жанр
исключает по любому пересечению. Пересечение предпочитаемых/запрещённых
жанров допускается: мягкая цель и жёсткий запрет сохраняются как введены.
Противоречивый RANGE или несовместимые поля target/min/max возвращают400.

## Detail, изменение и копирование

Detail: id/name/version/createdAt/updatedAt, criteria[], preferredGenres[],
filters, readiness. Каждый criteria[] содержит goal (все семь полей
CriterionGoal: code/goalType/enabled/weight/target/min/max) и вычисленный scale.
preferredGenres[] — id/name, снимок имени на момент явного сохранения.
В старой записи с невалидной целью scale=null, readiness=false с fieldErrors;
новое сохранение таких целей запрещено, подготовка к расчёту их не пропускает.
readiness: ready, activeCount, minimumActive=6, fieldErrors.
Черновик с пятью активными возвращается с ready=false и ошибкой criteria,
а не с ложным обещанием возможности расчёта.

PATCH требует version≥0 из последнего detail. Отсутствующее поле сохраняется;
null для name/criteria/preferredGenreIds/filters запрещён. Переданные criteria
и preferredGenreIds заменяют набор, filters заменяет объект целиком.
Только version без изменений допустима и не повышает версию.
Любое явно переданное изменяемое поле повышает version и updatedAt, включая
изменение только веса. Несовпадение версии —409, транзакция атомарна.

```json
{"version":0,"name":"Новое название"}
```

Для смены веса отправить criteria целиком с нужным weight. Правила валидны
также для disabled. При enabled GENRE_MATCH preferredGenreIds не может быть[].
Изменения профиля и переименование жанров не меняют старый снимок;
явный PATCH preferredGenreIds снимает актуальные имена из справочника.

Copy принимает необязательное тело {"name":"Копия для выходных"}.
Без имени — «Копия: » + исходное название с ограничением длины200.
Создаются новый UUID, version0, audit и новые строки критериев; фильтры
и снимок имён копируются независимо. Изменение копии не изменяет оригинал.

## Граница следующего этапа

ScenarioService.prepareForCalculation(owner,id) — application операция, без HTTP
endpoint запуска. Проверяет owner, текущую корректность ссылок/целей и≥6 enabled,
возвращает immutable PreparedScenario: id/version/name, активные goals со scale,
preferredGenres и filters. На пяти активных — ApiException400.
Disabled отсутствуют в подготовленных целях. Шаг7 обязан использовать эту
операцию перед формированием immutable снимка кандидатов и вызовом движка.
Наличие ready=true в ранее полученном HTTP ответе не заменяет повторную проверку.

Масштабы считает только CriterionScalePolicy: B/100/100/max(1,max-min)/100/4/10/H.
Все положительны, не зависят от игр. Полная модель и формула жанров:
[decision-model.md](decision-model.md). Решения хранения/версий:
[ADR0007](adr/0007-scenario-contract.md). Согласованный агрегат для copy/prepare
читается одним SQL с обеими ограниченными коллекциями Set. При удалении
сценария история сохраняет originalScenarioId и полный immutable snapshot;
live scenario_id становитсяNULL по существующему FK.
