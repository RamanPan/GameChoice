# SSR сценарии — этап12

Маршруты: GET /scenarios?page=0&size=20, GET /scenarios/new,
POST /scenarios, GET /scenarios/{id}/edit, POST /scenarios/{id},
POST /scenarios/{id}/copy, POST /scenarios/{id}/delete,
POST /scenarios/{id}/run. Везде USER/ADMIN cookie JWT и ownership.
Все POST — серверные CSRF forms. Owner/роль/code/goalType не принимаются из формы.

ScenarioForm — mutable SSR DTO, не JPA entity. В нём восемь фиксированных
строк по enum CriterionCode: enabled,weight,target либо min/max. Тип задаётся
CriterionCode.goalType(), не браузером. Имя≤200, версия для изменения обязательна.
Вес1..5 проверяется Bean Validation, форма вызывает существующие
ScenarioService.create/patch/get/list/copy/delete и SelectionService.create.
Доменная валидация, масштабы и минимум6 перед расчётом остаются в backend.
Пустая выключенная строка не создаёт ненастроенный критерий; заполненная
выключенная цель сохраняется и также должна быть валидна. Изменённый вес
без значений цели требует заполнить цель. Нули не подставляются вместо null.

Предпочитаемые жанры отдельно от пяти групп hard filters:
allowedPlatforms,allowedLanguages,allowedModes,allowedAgeRatings,excludedGenreIds.
OR внутри разрешающей группы, AND между группами; пустая группа выключена.
Запрещённые жанры исключают по пересечению, не являются предпочтениями.
Снимок предпочтений не читается из Profile. При изменении только веса и
неизменных IDs patch не обновляет предпочитаемые жанры: сохранённые имена
не меняются после переименования справочника. Недоступные выбранные IDs
остаются видимыми на форме ошибки, чтобы пользователь явно снял выбор.

Форма сохраняет введённые значения и исходную version при ошибке.
Sparse criteria-index из backend переводится обратно в фиксированный индекс
строки. Поля code/type/owner запрещены binding allowlist; служебные CSRF и
checkbox markers разрешены. HTTP headers не считаются form parameters.
BigDecimal editor печатает scientific-safe toString без разворачивания
экстремального exponent в гигантскую строку.

JS только помогает вводу: счётчик включённых целей, предупреждение<6,
min≤max, обязательные жанры для GENRE_MATCH. Ни z, ни S, ни масштабы в JS
не рассчитываются. Поля выключенных целей не disabled и не теряются при POST.
Без JS форма работает; сервер повторяет проверки. Объяснение весов и
пример3000/2000 RUB с отклонением1000, нормализацией0.5 и весом3→1.5
приведены непосредственно на странице. Это штраф, не процент полезности.

Список получает Summary и активные counts через ScenarioService.listForBrowser:
одна read-only REPEATABLE_READ транзакция, page/count и один aggregate запрос
на все IDs страницы. Нет N+1 по критериям; REST Summary не менялся.

## Запуск и граница этапа13

Run использует сохранённый сценарий; перед запуском нужно сохранить изменения.
При5 active сервер возвращает400 и форму с ошибками, не запускает Python.
Успех перенаправляет на GET /selections/{resultId}. Подробный рейтинг,
сравнение трёх–пяти игр и история реализованы на этапе13: [results-ui.md](results-ui.md).
503 движка — самостоятельный технический экран с CSRF POST retry.
Не превращается в «нет альтернатив» и не создаёт ложную успешную историю.

Проверки: ScenarioBrowserIntegrationTest с PostgreSQL и mock engine покрывает
восемь кодов/все фильтры,5/6/8 active,copy/delete,ownership всех операций,
CSRF,range/genre errors,изменение веса/снимок названий,staleversion,
успешный redirect,NO_ALTERNATIVES и503.
Настоящий Edge smoke в отдельной временной PostgreSQL БД прошёл:
8целей→save→weight5→настоящий Python→receipt и сохранённый результат.
Проверены клиентский warning5 и все5 filters,viewport390 без overflow.
БД теста удаляется после остановки приложения; основная local БД не меняется.
Реальный screenshot: .tools/scenario-form-mobile.png (ignored).
