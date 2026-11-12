# Измерение SelectionService на 200 кандидатах

Основание: исходная постановка §7, ориентир ≤3s для200 допустимых игр и8 целей
без первоначальной загрузки UI. Это контрольный синтетический замер, не SLA.
Hard threshold в CI не установлен: проверяется корректность, времена записываются.

## Воспроизводимый fixture

`scenario/SelectionPipelineIntegrationTest.syntheticTwoHundredCandidatesPerformance`
создаёт в отдельной Testcontainers PostgreSQL БД200 игр с i=0..199:

| Поле | Значение |
| --- | --- |
| title | Synthetic 000..Synthetic 199 |
| year / genre / platforms / languages / modes / age | 2020 / RPG / WINDOWS / ru / SINGLE_PLAYER /12+ |
| priceRub | 500+37*i |
| playerRating / criticRating | 50+(i mod51) |
| mainStoryHours | 5+(i mod76) |
| difficulty | 1+(i mod5) |
| diskGb | 10+(i mod151) |
| source / updatedAt | TEST /2026-01-01T00:00:00Z |

Сценарий: все8 критериев включены, веса3; бюджет2500, player/critic/genre80,
hours[10,30], difficulty3, year2020, disk120; preferredGenres={RPG}.
Жёсткие группы пустые. GENRE_MATCH всех200 игр равен100. Это тестовые записи,
не демонстрационный каталог этапа15 и не утверждения о реальных играх.

После прогона сохраняются:

- `target/selection-performance.json`: пять времён, параметры окружения,
  число JDBC prepared statements.
- `target/selection-performance-request.json`: фактический типизированный
  JSON v1 с200 кандидатами,8 готовыми goals/scales; пригоден для прямого CLI.

UUID сценария и последовательные gameId генерирует БД; критерии и характеристики
фиксированы, от времени и случайного seed не зависят. Проверяется равенство
полного рейтинга прогревочного и всех пяти повторных запусков.

## Метод

Вызов настоящего `SelectionService.create` под USER principal без внешней
транзакции; реальный PythonSelectionEngine/ProcessBuilder и production CLI.
`System.nanoTime` измеряет snapshot/catalog queries, фильтрацию, сериализацию,
startup Python, stdin/stdout, валидацию ответа, короткую транзакцию и commit
result+200items, создание response DTO. Время fixture/setup, startup Spring,
Testcontainers/Liquibase, HTTP/Thymeleaf/render/browser и чтение истории исключены.
Один полный прогрев, затем5 измеряемых запусков в уже запущенном JVM.
Каждый run создаёт новый immutable результат, всего6 результатов и1200items.

Hibernate Statistics включаются только на время измерений; preparedStatements
считают чтение и запись, а не только SELECT. Snapshot загружается четырьмя
пакетными запросами коллекций;200 INSERT items нужны для200 строк истории.
Не следует трактовать общее число statements как число запросов N+1.

## Окружение контрольного запуска

- Windows11 Pro10.0.26200, amd64.
- AMD Ryzen7 7800X3D,8 физических/16 логических ядер.
- RAM67,706,474,496bytes (около63,1GiB доступной физической памяти по Windows).
- Docker Desktop Engine29.2.1,16 CPU,33,154,064,384bytes RAM для Linux VM.
- Java21.0.10 JetBrains JBR; Maven Wrapper3.9.16; Spring Boot3.5.16.
- PostgreSQL17.11-bookworm в Testcontainers, host↔container TCP.
- Python3.14.4 (`PYTHON_EXECUTABLE=C:\Python314\python.exe`), стандартная библиотека.
- Машина мощнее типичного учебного ноутбука; результат нельзя переносить
  на другую машину без повторного измерения. Нагрузочного concurrent теста нет.

## Команды

```powershell
$env:JAVA_HOME='C:\path\to\jdk-21'
$env:PYTHON_EXECUTABLE='C:\path\to\python.exe'
.\mvnw.cmd -B -DrequireDocker=true '-Dtest=SelectionPipelineIntegrationTest#syntheticTwoHundredCandidatesPerformance' test
Get-Content target/selection-performance.json
```

Fixture также исполняется обычным `clean verify`. Для отдельной сверки CLI:

```powershell
cmd /c "python python/selection_engine.py < target/selection-performance-request.json"
```

Этот CLI-запуск не заменяет замер полного SelectionService. `clean` удаляет
предыдущие target-артефакты; воспроизводимые определения остаются в тестовом коде.

## Результат — 13.11.2026

Итоговый полный `clean verify`:227 passed,0 failed/errors/skipped.
Сохранённый отчёт: [qa/performance-run.json](qa/performance-run.json).

| Run | SelectionService + Python + commit, ms | Prepared statements |
| --- | ---: | ---: |
|1|632,4925|211|
|2|635,6767|211|
|3|1075,5675|211|
|4|718,8847|211|
|5|522,8629|211|

Медиана635,6767ms, среднее717,0969ms, максимум1075,5675ms.
**Ориентир ≤3000ms выполнен на этой машине во всех пяти запусках.**
Все рейтинги совпали с прогревочным; сохранено6 результатов/1200items.
Прямой production CLI на экспортированном запросе200 вернул SUCCESS,
ranking200, exit0 и пустой stderr.

Для каталогового списка существующий SQL-count тест подтвердил4 SELECT при
page size1/10/50 и4 SELECT для detail. В selection211 statements включают
201 INSERT (root+200items) и10 операций чтения; роста SELECT на каждую игру нет.
Очевидного N+1/pipe bottleneck в измеренном потоке не выявлено; production
оптимизация и изменение архитектуры для достижения ориентира не потребовались.
