# Python CLI: JSON contract v1

Статус: самостоятельный движок этапа7. Реализация — python/selection_engine.py;
Java-интеграция и ProcessBuilder добавляются только на этапе8.
Основание — исходный DOCX, раздел4, [decision-model.md](decision-model.md).
Математика и масштабы не изменены.

## Транспорт

Python3.10+ (синтаксис type hints), только stdlib; проверено на Python3.14.4.
UTF-8 без BOM; ровно один JSON-объект из stdin, затем EOF. Пробелы вокруг
документа допустимы; пустой ввод, второй документ, повторные ключи и неверная
кодировка — ERROR. Никаких аргументов с JSON, HTTP, файлов каталога или сети.
Stdout — ровно один JSON + newline; stderr пуст при успехе, безопасная диагностика
при ошибке без rejected values/traceback. Сериализация allow_nan=False,
sort_keys=True. Порядок входных кандидатов/целей не меняет байты ответа.

| Exit code | status | Значение |
| --- | --- | --- |
|0|SUCCESS|Рейтинг непуст, selectedGameId — первая строка|
|0|NO_ALTERNATIVES|Валидный вход, candidates=[], ranking=[], selectedGameId=null|
|2|ERROR|Некорректный JSON, структура, значения или версия|
|3|ERROR|Вычисление не представимо безопасно в binary64|
|1|ERROR|Непредвиденная внутренняя ошибка с безопасным сообщением|

ERROR всегда содержит selectedGameId=null, ranking=[] и строку error.
Не возвращается частичный рейтинг. Валидный excludedCount сохраняется при ошибке
других полей; если JSON не разобран или счётчик некорректен —0.
При успехе error=null. Число исключений поступает от Java и не пересчитывается.

## Входные поля

Все пять корневых полей обязательны; неизвестные поля запрещены.

| Поле | Контракт |
| --- | --- |
|schemaVersion|Только integer1, не true/1.0|
|scenarioId|UUID-строка стандартного формата36 символов|
|criterionGoals|Массив6–8 уникальных активных целей|
|candidates|Массив0..N полных допустимых альтернатив|
|excludedCount|integer0..2147483647, соответствует PostgreSQL integer/Java int|

Каждая цель: code, goalType, weight, scale, а также target либо min/max.
code — один из восьми кодов [модели](decision-model.md). Направление фиксировано:
PRICE/DISK→UPPER; PLAYER/CRITIC/GENRE/YEAR→LOWER; HOURS→RANGE; DIFFICULTY→EXACT.
Принимаются полные имена PRICE_RUB и т.д.; RAM и старые UPPER_BOUND/LOWER_BOUND
недопустимы. weight — integer1..5; scale — конечное число>0.
Scalar требует target без значений min/max, RANGE — min и max без target.
Неиспользуемые target/min/max можно опустить либо передать null. Другие null,
булевы значения и числовые строки не принимаются вместо чисел.

Budget/disk target>0; rating/genre target0..100; часы0≤min≤max; difficulty
целое1..5; год — целое1950..9999. Это проверка календарного представления;
Java дополнительно применяет своё ограничение текущий UTC год+1 и точность ввода.
Python не зависит от текущей даты и не воспроизводит CriterionScalePolicy:
**любой конечный положительный входной scale используется как получен**.
Java обязана передать scale именно из CriterionScalePolicy. Тест с другим
scale специально подтверждает отсутствие второй формулы нормализации в Python.

Кандидат содержит только gameId и values. gameId — integer1..9223372036854775807,
уникальный в запросе; хранится и сортируется как int, никогда как float.
values — объект code→number, содержащий все активные критерии. Неактивные
известные коды можно опустить; если переданы, их значения тоже проверяются.
Неизвестные коды/отсутствующие активные/null/bool/NaN/Infinity запрещены.
Цена actual≥0; рейтинги/GENRE0..100; часы≥0; difficulty целое1..5;
year целое1950..9999; disk>0. Жанры, источники, названия и фильтры не передаются.
GENRE_MATCH — уже вычисленный Java процент, не список жанров.

## Вычисления и числовой профиль

Полный перебор точно решает дискретную минимаксную постановку одной альтернативы.
Численная реализация — Python float IEEE754 binary64: входные JSON numbers
представляются в этой точности; произвольная десятичная арифметика не обещается.
Явного округления, epsilon-сравнения или нормирования весов нет.
Четыре d и a=weight*d/scale соответствуют decision-model.md; z=max(a),
S=math.fsum(a). Критерии всегда обходятся в фиксированном порядке кодов,
рейтинг сортируется числовым ключом (z,S,gameId).

Для умножения/деления используются frexp/ldexp с ограниченными мантиссами,
чтобы не потерять представимое значение на промежуточном overflow/underflow.
Конечность проверяется на входе и для d/a/S. Ненулевой JSON number,
который при разборе стал бы0, отклоняется с exit2. Непредставимое положительное
a или переполнение S — exit3, без ложного нуля/Infinity/рекомендации.
Эта защита не изменяет scale и не добавляет clipping значений.
Для долговременного повторения Java сохраняет исходный снимок и идентификатор
версии алгоритма/числового профиля вместе с результатом, как предусмотрено схемой.

## Выходные поля

status, selectedGameId, ranking, excludedCount, error присутствуют всегда.
Каждая строка ranking: gameId, maxDeviation (=z), sumDeviation (=S),
deviationsByCriterion. Последний объект содержит только активные коды,
каждому соответствуют actual, rawDeviation, scale, weight, weightedDeviation.
z безразмерен, может быть>1 и не является процентом соответствия.

## Сопоставление фактических DTO Java на этапе8

PreparedScenario.criteria[] сейчас имеет структуру
{goal:{code,goalType,enabled,weight,target,min,max},scale}.
Это application DTO, не готовый stdin контракт.
Адаптер следующего этапа:

1. Вызывает prepareForCalculation(owner,id), повторяя readiness/ownership.
2. Отображает id→scenarioId, добавляет schemaVersion=1.
3. Разворачивает criterion.goal, убирает enabled, копирует scale без пересчёта.
4. Применяет жёсткие фильтры и полноту активных значений на Java; считает
   excludedCount/причины, вычисляет GENRE_MATCH относительно snapshot предпочтений.
5. Передаёт только gameId/числовые values; не включает null неактивных критериев.
6. Читает ограниченный stdout/stderr, проверяет exit/status и весь ответ,
   не считает ERROR пустой выборкой. Тайм-аут5с и лимиты потоков — ответственность
   будущего ProcessBuilder-адаптера; во время процесса нет открытой DB-транзакции.
7. Сохраняет полный immutable snapshot, включая полученные scale и кандидатов.

Java DTO, JPA, HTTP API и зарезервированная конфигурация не менялись на этапе7.
Существующий резерв PYTHON_SCRIPT=python/chebyshev.py ещё не используется;
на этапе8 необходимо явно указать python/selection_engine.py.

## Воспроизведение

Пример с3 играми и8 целями: [selection_request.json](../python/examples/selection_request.json).
Ручной расчёт — [decision-model.md](decision-model.md#ручной-пример-этапа-7).

POSIX:

```sh
python3 -m unittest discover -s python/tests -v
python3 python/selection_engine.py < python/examples/selection_request.json
```

Windows PowerShell не поддерживает оператор < для такого перенаправления;
использовать cmd с существующим launcher:

```powershell
py -3 -m unittest discover -s python/tests -v
cmd /c "py -3 python/selection_engine.py < python/examples/selection_request.json"
```

Ожидаемые (gameId,z,S): (103,.5,.75), (101,.5,1), (102,.625,.625).
Exit0, error=null, excludedCount=2, stderr пуст.

Проверено2026-11-12 на Python3.14.4:61 unittest прошёл, включая независимый
Fraction-эталон для200 кандидатов. Реальный запуск через перенаправление stdin
вернул указанный порядок, один JSON stdout, пустой stderr и exit0.
Java, Maven и PostgreSQL в проверках этого этапа не запускались.
