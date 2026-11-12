# Python selection engine — implementation plan

**Goal:** самостоятельный Python3 CLI для точного перебора дискретных альтернатив
Chebyshev GP; без Java запуска/изменений, БД, HTTP, фильтрации и сторонних библиотек.

**Architecture:** чистые функции проверки и ранжирования в python/selection_engine.py,
тонкий UTF-8 stdin/stdout CLI; неизменные код→направление, входные Java scales.
JSON contract v1 отдельно от PreparedScenario; описан в docs/python-contract.md.
**Spec:** исходный DOCX раздел4, docs/decision-model.md, запрос этапа7.
**Tech stack:** stdlib Python (runtime json/math/sys/dataclasses), unittest.

## Decisions and manual example

8 goals, weight1, scales1000/100/100/10/100/4/10/100.
Targets1000/80/80/[10,20]/80/3/2020/100.
Game101 weighted deviations [.5,.5,0,0,0,0,0,0]: z=.5,S=1.
Game102 [0,0,.625,0,0,0,0,0]: z=.625,S=.625.
Game103 [.5,.25,0,0,0,0,0,0]: z=.5,S=.75.
Ranking103,101,102; minimax chooses103, whereas sum would choose102.
Increasing PRICE weight to2 makes102 winner. IDs remain integers.

## Steps

- [x] Pin manual fixture and focused failing tests for minimax/shape/CLI.
- [x] Implement fixed code/type validation, finite binary64 numeric checks, domain bounds,
  six to eight active goals and complete unique candidates. No bool→number/null→zero.
- [x] Implement four deviations, positive caller scales, max and math.fsum,
  numeric tuple tie order, deterministic goal order; reject nonfinite computed values.
- [x] Implement one UTF-8 JSON request/response, safe ERROR and stderr, exit0/2/3/1.
- [x] Expand unittest: every deviation/boundary, weights/ties/permutations/duplicates,
  malformed JSON/UTF-8, wrong types/fields, missing values, extremes and safe CLI.
- [x] Run unittest and real redirected CLI, independently verify fixture ranking,
  inspect stdlib imports and git diff --check; update math/architecture/README.

## Review focus

- Floating overflow/underflow must fail safely without false zero or Infinity JSON.
- BIGINT IDs are exact integer tie keys, never converted to float.
- Goals array order and candidate order must not affect output.
- Empty candidates still require a valid six-goal request.
- Error output must not expose rejected input or tracebacks.
