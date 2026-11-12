# Java ↔ Python integration (этап8)

Порт selection.application.SelectionEngine.calculate(EngineRequest) реализован
selection.infrastructure.PythonSelectionEngine, Spring singleton/AutoCloseable.
Бизнес-фильтрации, сохранения истории и HTTP endpoint запуска здесь нет.
Основание: [JSON v1](python-contract.md), [математика](decision-model.md).

## DTO и проверки

EngineRequest: schemaVersion=1, scenarioId UUID, criterionGoals[] с code,
goalType,target/min/max,weight,scale; candidates[]{gameId,values}; excludedCount.
Порт принимает уже проверенные цели/положительные scales и допустимые игры.
Пример: [selection_request.json](../python/examples/selection_request.json).
EngineResult: status SUCCESS/NO_ALTERNATIVES/ERROR, selectedGameId, ranking[],
excludedCount,error. Item: gameId,maxDeviation(z),sumDeviation(S),
deviationsByCriterion{code:{actual,rawDeviation,scale,weight,weightedDeviation}}.

SUCCESS обязателен для непустого набора; NO_ALTERNATIVES только для пустого.
ERROR и любой ненулевой exit дают SelectionEngineException, не пустой рейтинг.
Проверяются обязательные поля, неизвестные поля, повторные JSON keys,
trailing documents, UTF-8, null/нечисловые значения, finite/nonnegative scores,
полный уникальный набор ID, победитель=первая строка, строгий числовой порядок
(z,S,gameId), исходные actual/weight/scale, набор кодов и агрегаты z/S.
Проверка суммы допускает погрешность суммирования нескольких ULP; сортировка
не использует epsilon. Формулы отклонений на Java не воспроизводятся.
ObjectMapper адаптера отдельный: FAIL_ON_UNKNOWN_PROPERTIES,
FAIL_ON_TRAILING_TOKENS, запрет coercion и дробных integer IDs.
NO_ALTERNATIVES с ошибкой/победителем/непустым рейтингом отвергается.

## Потоки и ограничения

ProcessBuilder(executable,script) без shell и аргументов из JSON пользователя.
Один ограниченный executor: 3×maxProcesses threads и очередь3×maxProcesses.
Semaphore немедленно возвращает BUSY, если лимит процессов исчерпан.
На процесс одновременно выделяются writer stdin, reader stdout и reader stderr.
JSON кодируется UTF-8 в ограниченный буфер ещё до запуска, stdin закрывается
после отправки. Выходные потоки читаются независимо, каждый с отдельным лимитом.
Превышение лимита прекращает вызов; stderr не смешивается со stdout.

Общий monotonic deadline включает сериализацию и обмен; timeout≤5s.
При ошибке/timeout уничтожаются процесс и наблюдаемые descendants, закрываются
все pipes, отменяются workers. Ожидание завершения процесса имеет cleanup grace
до500ms сверх рабочего deadline. На shutdown уничтожаются активные процессы,
executor shutdownNow/awaitTermination до1s. Скрипт доверенный и не создаёт
дочерних процессов; это не sandbox для произвольных программ. Наблюдённые
descendants запоминаются во время ожидания и уничтожаются при cleanup.
ProcessBuilder не обеспечивает переносимое владение OS process group/job:
произвольный сторонний скрипт с мгновенным fork-and-exit может оставить
ненаблюдённого потомка. Такой скрипт не поддерживается; для него требуется
OS-specific Job/process-group supervisor, которого в этом этапе нет.
Лимиты одновременно допускают максимум8 процессов/24 pipe threads.

SelectionEngineException.reason: INPUT, BUSY, TIMEOUT, PROCESS, OUTPUT, CLOSED.
Клиентский текст не содержит данных запроса, stderr или exception details.
Server logs содержат категорию сбоя, тип исключения, exit/размер stderr.
Содержимое child stderr намеренно не логируется: даже fake script может
перепечатать приватный stdin. Не логируются JSON, пароли или токены.

## Конфигурация

Сохранён существующий namespace app.python вместо параллельного selection.python.
@ConfigurationProperties PythonProperties проверяет непустой executable,
существующий regular script, timeout и численные лимиты.
Интерпретатор должен быть установлен и доступен через PATH либо абсолютный путь;
его фактическая доступность проверяется ProcessBuilder при вызове.

| YAML app.python | Env | Default |
| --- | --- | --- |
|executable|PYTHON_EXECUTABLE|python3|
|script|PYTHON_SCRIPT|python/selection_engine.py|
|timeout|PYTHON_TIMEOUT|5s, максимум5s|
|max-stdin-bytes|PYTHON_MAX_STDIN_BYTES|1048576|
|max-stdout-bytes|PYTHON_MAX_STDOUT_BYTES|4194304|
|max-stderr-bytes|PYTHON_MAX_STDERR_BYTES|8192|
|max-processes|PYTHON_MAX_PROCESSES|2|

stdin/stdout лимиты1..16777216 bytes, stderr1..65536, processes1..8.
Relative script разрешается от cwd приложения; для deployment задавать absolute.
Windows: PYTHON_EXECUTABLE=python или полный путь python.exe.
Секретов настройки Python не содержат.

## Проверка

```powershell
$env:PYTHON_EXECUTABLE='python'
.\mvnw.cmd -B test
.\mvnw.cmd -B '-Dtest=PythonSelectionEngineTest' test
cmd /c "py -3 python/selection_engine.py < python/examples/selection_request.json"
```

Настоящий ProcessBuilder тест использует sample этапа7: порядок103,101,102,
у победителя z=.5,S=.75, excludedCount=2. Fake scripts из @TempDir покрывают
sleep10s, exit2/stderr, malformed/несогласованный JSON, большие stdout/stderr,
предел stdin, admission и shutdown активного процесса. При отсутствии Python
JUnit явно отмечает tests skipped (Assumptions); PostgreSQL не подменяется H2.

Следующий этап вызывает порт из application orchestration, подготавливает
фильтры/GENRE_MATCH/snapshot и сохраняет историю; контроллер не запускает Python.
