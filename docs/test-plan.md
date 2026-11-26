# План интеграционной проверки — этап14

Финальная release-приёмка, demo-каталог27 существующих игр, Docker runtime
и дополнительные5 Java tests: [acceptance-report.md](acceptance-report.md).
Результаты ниже сохранены как исторический отчёт этапа14.

Источник: DOCX из `docs/requirements/` (разделы ниже — номера исходной
постановки), уточнения ADR0002–0009 и контракты docs. Проверяется фактическая
реализация, без изменения метода, API и применённых миграций.

## Порядок выполнения

- [x] Инвентаризировать Python unittest, все Java test classes, docs, исходную
  постановку и текущий код; учесть untracked-файлы в проверке репозитория.
- [x] Добавить недостающие проверки rollback, 5s timeout/PID, cookie-only
  API mutations и отсутствия credentials/JWT в логах.
- [x] Сохранить browser smoke в `scripts/qa/`, выполнить реальный flow.
- [x] Измерить реальный SelectionService + Python + сохранение на 200 играх.
- [x] Запустить clean verify, Python unittest и проверки репозитория;
  записать фактические passed/failed/skipped и остаточные ограничения.

## Матрица требований и автоматических доказательств

Имена Java-классов ниже находятся в `src/test/java/ru/coursework/gameselector/`;
имена Python — в `python/tests/test_selection_engine.py`. Параметризованные
кейсы учитываются Maven отдельно. Полный список имён тестов доступен в
`target/surefire-reports/TEST-*.xml`; отсутствие пропуска проверяется отдельно.

| Требование | Пункт постановки | Автоматическая проверка |
| --- | --- | --- |
| BCrypt, USER при регистрации, duplicate email без учёта регистра, безопасный login | §1 функциональные/технические, §8 | security/AuthSecurityIntegrationTest; auth/web/PasswordPolicyTest |
| JWT подпись/TTL/issuer/audience/роли, fail-fast секрет | §1 технические, §7 | AuthSecurityIntegrationTest.malformedExpiredAndForgedJwtReceiveGeneric401; auth/infrastructure/JwtConfigurationTest |
| Bearer-only API; browser cookie, CSRF, cookie logout, честный Bearer logout | §1 технические, §7 безопасность, §8 | AuthSecurityIntegrationTest.cookieSessionAndQueryTokenNeverAuthenticateApiAndBadBearerDoesNotFallBack; browserLoginCookieFlagsCsrfSessionIsolationAndLogoutAreEnforced; apiLogoutDoesNotClaimRevocation; cookieOnlyMutationsAndCredentialsAreNotLogged |
| ADMIN mutation; ownership профиля, сценариев и результатов | §1 роли, §3 целостность, §6 запреты, §8 | catalog/CatalogAdminIntegrationTest; scenario/ScenarioIntegrationTest.evenAdminCannotAccessAnyForeignOperation; SelectionPipelineIntegrationTest.realPipelineHistoryOwnershipAndRecalculation; ScenarioBrowserIntegrationTest |
| Профиль и справочные значения | §1 профиль | AuthSecurityIntegrationTest.profilePatchUsesOnlyPrincipalAndValidCatalogReferences |
| 8 фиксированных критериев, веса1–5, минимум6, жанровый snapshot | §1 цели, §2 критерии и жанры | scenario/ScenarioIntegrationTest; CriterionScalePolicyTest; ScenarioValidatorTest; Python ValidationTest |
| OR внутри / AND между 5 фильтрами, отсутствующие значения не0 | §2 ограничения/полнота, §4.2 | SelectionPipelineIntegrationTest.filterOrWithinAndBetweenAndMultipleReasons; unknownAgeIsExcludedAndModeCategoryIsAnded; disabledCriteriaAreFrozenButNotComputed |
| Четыре функции отклонений:0 и >0, границы RANGE и min=max | §4.1, §8 | Python DeviationTest и RankingTest.test_zero_width_hours_uses_supplied_scale_one |
| Фиксированные положительные scales, разные единицы, порядок не влияет | §4.1 нормализация, §8 | CriterionScalePolicyTest; Python test_different_units_and_scale_are_explained; test_scales_are_used_verbatim_not_recomputed; test_all_candidate_and_goal_permutations_are_identical |
| Именно min(max), tie z→S→числовой gameId; изменение веса | §4.1–4.2, §8 | Python test_manual_minimax_is_not_weighted_sum_and_ties_use_sum; test_weight_changes_winner; test_numeric_game_id_breaks_full_tie; test_exact_fraction_reference_for_many_integer_candidates; SelectionPipelineIntegrationTest.manualMinimaxScoresMatchPythonExample |
| JSON strict, duplicate keys/codes/IDs, bool/null/NaN/Infinity и overflow | §4.3 контракт, §7 конечность, §8 | Python ValidationTest/ProtocolAndNumericTest; selection/PythonSelectionEngineTest.rejectsInconsistentResultsFromOtherwiseRealEngine |
| PostgreSQL, Liquibase повторный startup, JPA validate, FK/unique/check | §3 технические, §7, §8 | persistence/PostgresPersistenceTest; DockerRequirementTest с -DrequireDocker=true |
| Каталог CRUD, null critic, поиск/диапазоны/пагинация без дублей и N+1 | §3, §6, §8 | CatalogAdminIntegrationTest; CatalogReadIntegrationTest; scenario/CatalogBrowserIntegrationTest |
| Scenario CRUD/copy/version/draft/readiness и snapshots | §1 сценарии, §3 хранение, §8 | ScenarioIntegrationTest; ScenarioBrowserIntegrationTest |
| Сохранение вне Python-транзакции, короткий атомарный write, DB failure rollback | §3 история, §6 сервис, §7 транзакции | SelectionPipelineIntegrationTest.snapshotRemainsConsistentDuringConcurrentCatalogCommit; realPipelineHistoryOwnershipAndRecalculation; databaseFailureRollsBackResultAndEveryItem |
| Immutable история после edit/delete игры/сценария | §3 snapshot, §5 история, §8 воспроизводимость | PostgresPersistenceTest.resultSnapshotsAndRankingSurviveEditingAndDeletionOfGameAndScenario; SelectionPipelineIntegrationTest.deletionDuringEngineDoesNotDestroyInputSnapshotOrOriginalIds; ScenarioBrowserIntegrationTest.resultsCompareThreeHistoryAndFrozenFacts |
| stdin/stdout UTF-8, stderr отдельно; timeout≤5s и kill; pipe limits | §4.3, §7, §8 | PythonSelectionEngineTest: realPythonMatchesManualExample, timeoutAtFiveSecondsTerminatesPid, oversizedOutputCannotDeadlock, oversizedStderrCannotDeadlock, admissionIsBoundedAndCloseKillsActiveChild |
| NO_ALTERNATIVES отдельно от engine ERROR, без ложной истории | §4.2–4.3, §5, §8 | SelectionPipelineIntegrationTest.emptyAndEngineFailureAreDistinctAndNoFailureRowIsStored; ScenarioBrowserIntegrationTest.noAlternativesAndTechnicalFailureAreDifferentStates |
| SSR forms/CSRF, responsive, результат/все ограничители, compare≥3 | §5, §8 | AuthSecurityIntegrationTest; CatalogBrowserIntegrationTest; ScenarioBrowserIntegrationTest; scripts/qa browser smoke |
| 200 кандидатов/8 целей: ориентир3s, Python timeout5s | §7 производительность | SelectionPipelineIntegrationTest.syntheticTwoHundredCandidatesPerformance; target/selection-performance.json; docs/performance.md |
| Секреты/credentials/JWT не в репозитории и проверяемых логах | §1, §7 | scripts/qa/check_repository.py; OutputCapture security tests; браузерный smoke проверяет свои секреты в server logs |

## Метод и ограничения

Docker/PostgreSQL не заменяются H2. По умолчанию интеграционные классы честно
skip без Docker; `-DrequireDocker=true` превращает недоступность Docker в failed
gate. Python adapter tests явно skip без интерпретатора; skip не считается pass.
`test` — только архитектурный smoke без БД; интеграции используют `postgres-test`
с настоящими Liquibase и `ddl-auto=validate`. Fake scripts нужны только для
негативных случаев; happy path и pipeline вызывают настоящий production CLI.

Seed данные deterministic, без игровых API/облака. UUID/PID/временные имена
могут меняться; ожидаемые математические значения от них не зависят.
Performance не имеет хрупкого CI time assertion; проверяются размер рейтинга,
восстановимость и отсутствие изменения результата, записываются времена.

## Ручные сценарии

1. Зарегистрировать USER → войти → профиль → каталог: поиск, multiselect,
   диапазоны, paging → карточка с отсутствующей оценкой и fallback обложки.
2. Создать сценарий со всеми8 целями и предпочтительными жанрами; сохранить,
   запустить → проверить z/S, все limiting criteria и расшифровку.
3. Выбрать3 игры → compare. Подставить посторонний gameId/resultId:
   ожидаются400/404 без деталей SQL. История второго аккаунта пуста.
4. Изменить вес и сохранить сценарий → новый run → два разных результата
   в истории. Старый результат продолжает показывать прежние значения.
5. ADMIN: создать/изменить/удалить игру и жанр; USER прямой `/admin/games`403.
6. Оставить5 целей → сервер не запускает Python; пустые preferredGenres при
   GENRE_MATCH и неверный RANGE показывают ошибки полей с сохранением ввода.
7. Выбрать несовместимые фильтры → NO_ALTERNATIVES с причинами. Недоступный
   Python →503, без фиктивного победителя и новой успешной записи.
8. Keyboard-only, ширина390px, масштаб200%, screen reader: labels, focus,
   таблицы/ограничители понятны без цвета. Assistive-tech оценка остаётся ручной.

## Воспроизведение

Требуются Java21, Python3.10+, Maven Wrapper и работающий Docker. Сначала
подготовить `.env` по `.env.example` с собственным локальным DB password.
Никакие реальные секреты/учётные записи не нужны в тестовом коде.

```powershell
$env:JAVA_HOME='C:\path\to\jdk-21'
$env:PYTHON_EXECUTABLE='C:\path\to\python.exe'
docker compose up -d db
.\mvnw.cmd -B -DrequireDocker=true clean verify
py -3 -m unittest discover -s python/tests -v
& $env:PYTHON_EXECUTABLE -m unittest discover -s python/tests -v
& scripts/qa/browser-smoke.ps1 -PythonExecutable $env:PYTHON_EXECUTABLE
py -3 scripts/qa/report_coverage.py
py -3 scripts/qa/check_repository.py
git diff --check
```

Linux/macOS: `./mvnw`, `python3 -m unittest ...` для основного suite;
browser runner сейчас имеет Windows PowerShell lifecycle. Для Chromium
на другой ОС можно передать CDP endpoint Python-runner вручную, но такой
запуск здесь не проверялся. На Windows доступен `-BrowserPath` для Edge/Chrome.
Browser smoke не входит в Surefire: его passed/failed/skipped считаются отдельно.
Результаты/скриншоты/логи пишутся в `target/qa/`, JSON performance — в `target/`.
`clean` удаляет эти артефакты; сохранённые контрольные отчёты — `docs/qa/`.

Browser wrapper создаёт отдельную `qa_browser_<GUID>` БД, генерирует временный
JWT key и аккаунты. SQL-bootstrap ADMIN применяется только к этой тестовой БД;
все последующие операции идут через реальные API/формы. После прогона процессы
останавливаются, БД удаляется, переменные окружения восстанавливаются.
Текущий пользовательский каталог не используется и не изменяется.

## Фактические результаты — 13.11.2026

Окружение подробно: [performance.md](performance.md). Runtime интеграций и
браузерного прогона — Python3.14.4; `py -3` выбирает установленный Python3.15.1.

| Команда / проверка | Passed | Failed / errors | Skipped |
| --- | ---: | ---: | ---: |
| `mvnw.cmd -B -DrequireDocker=true clean verify` (итоговый прогон) |227|0 /0|0|
| `py -3 -m unittest discover -s python/tests -v` (Python3.15.1) |61|0|0|
| `C:\Python314\python.exe -m unittest discover -s python/tests -v` |61|0|0|
| `scripts/qa/browser-smoke.ps1 -PythonExecutable C:\Python314\python.exe` (Edge) |7 групп|0|0|
| Direct production CLI на сохранённом fixture200 |SUCCESS, ranking200, exit0|0|0|

`docker compose up -d db`: db healthy; Testcontainers создают собственные чистые
PostgreSQL БД, где Liquibase стартует с нуля и JPA валидирует схему.
Повторный запуск Liquibase отдельно проверен PostgresPersistenceTest.
`git diff --check` и `scripts/qa/check_repository.py` завершились exit0;
проверены также untracked неигнорируемые файлы, XML внутри DOCX и отсутствие
фактических локальных DB/JWT secret values в Git candidate files.
После browser smoke число временных qa_browser БД равно0.

Полная поимённая таблица каждого Java test case и61 Python test method
с пунктами постановки: [qa/test-inventory.md](qa/test-inventory.md).
Сводки: [qa/browser-run.json](qa/browser-run.json),
[qa/performance-run.json](qa/performance-run.json).

Добавлены6 Java-тестов: конкурентный snapshot, атомарный rollback при ошибке
второго ResultItem, fixture200/performance, настоящий5s timeout/PID/reuse,
непопадание child stderr в логи, cookie-only API writes/credentials logging.
Расширены негативные mutations ответа Python (Infinity и duplicate gameId).

Первый полный прогон был НЕУСПЕШНЫМ:227 cases,226 passed,1 error,0 skipped.
Причина — `callRealMethod()` на абстрактном методе интерфейса Spring Data proxy
в новом тесте, а не production DB regression. Исправлено сохранением исходного
delegating Answer spy; изолированный тест и итоговый полный прогон прошли.
Backend-код, API, schema/migrations и математические формулы не изменялись.
При визуальной проверке обнаружена отсутствующая ссылка истории в общем
авторизованном меню. Добавлен assertion в существующий browser security test:
он воспроизвёл дефект (1 failed,0 errors/skipped в отдельном red-прогоне).
Исправлен только layout fragment: ссылка `/selections` видна USER/ADMIN.
E2E использует клик по этой ссылке вместо прямой навигации для проверки регрессии.

В QA runner устранён риск ложного успеха при `python -O`/PYTHONOPTIMIZE:
ранний fail-fast до I/O, explicit guard имени временной БД. Отрицательная
проверка `py -3 -O scripts/qa/browser_smoke.py` завершилась ожидаемым exit1;
assertions не могут быть молча выключены с последующим отчётом passed.

## Остаточные ограничения и граница этапа15

- Проверка тестов и threat review не заменяет полный pentest/DAST или CVE scan;
  свежая vulnerability database в этом этапе не загружалась.
- ProcessBuilder управляет доверенным CLI и наблюдёнными descendants; переносимой
  OS job/process-group гарантии для произвольного fork-and-exit нет
  ([integration-python.md](integration-python.md)). Production CLI детей не создаёт.
- Browser smoke проверен на Edge/Windows, local HTTP и390px. Secure cookie на HTTPS
  покрыта MockMvc/unit; реальный TLS termination, screen reader, keyboard-only
  и200% zoom требуют отдельной ручной проверки и не объявляются пройденными.
- Performance — один прогретый JVM и мощная машина, без concurrent нагрузки;
  ориентир выполнен здесь, нужна повторная оценка на учебном ноутбуке.
- На момент QA Git отслеживал только2 файла; основная работа была untracked. Проверка
  охватила их. При последующей подготовке коммитов исходники/тесты/scripts/docs
  включены в version control; QA-этап сам коммита не создавал.
- ≥25 демонстрационных игр,2 демонстрационных сценария и финальная упаковка
  Dockerfile/приёмка относятся к этапу15 и сейчас не выполнялись.
