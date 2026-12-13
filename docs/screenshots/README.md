# Экраны для демонстрационного пакета

Реальные кадры сняты headless Edge 13.11.2026 на работающем финальном
Docker-приложении, с исходным каталогом27 существующих игр. Это PNG браузера,
не макеты. На пользовательских кадрах отдельный временный USER без личных данных.

| Файл | Содержание |
| --- | --- |
| [catalog.png](catalog.png) | Каталог, найдено27 игр, знакомые названия |
| [hollow-knight.png](hollow-knight.png) | Характеристики и явное предупреждение о demo-числах |
| [eight-goals.png](eight-goals.png) | Форма сценария с8 настроенными критериями (верх страницы) |
| [balanced-result.png](balanced-result.png) | Hollow Knight, z0.5/S1.05, одно исключение |
| [budget-result.png](budget-result.png) | Terraria после увеличения веса цены |
| [compare-three.png](compare-three.png) | Hollow Knight, Celeste, Tomb Raider: actual и z/S |
| [history.png](history.png) | Два сохранённых запуска |

Кадры показывают viewport, а не всю длинную страницу. Каталог/detail и
balanced/compare дополнительно просмотрены при приёмке. Отдельный QA browser
smoke создал `target/qa/result-mobile.png` и `compare-mobile.png` на своих
изолированных тестовых данных: они не подменяют демонстрационные кадры выше.

Ниже список кадров/фрагментов для расширенной презентации; наличие строки
в списке не означает, что отдельная картинка уже создана:

1. Compose ps: app/db healthy, без config/env с секретами.
2. Login и каталог с существующими названиями и demo-маркерами.
3. Hollow Knight detail: источник, характеристики; отдельно fallback обложки.
4. Firewatch detail: отсутствующая оценка критиков.
5. Форма Demo balanced:8 целей, веса1, Adventure, пять фильтров.
6. Balanced result: Hollow Knight, z0.5/S1.05, цена ограничивает.
7. Compare3: Hollow Knight, Celeste, Tomb Raider и их отклонения.
8. Форма с весом цены5 и budget result: Terraria, z0.9/S0.9.
9. История двух запусков и старый snapshot с весом1.
10. ADMIN edit и сохранённая карточка; USER403.
11. NO_ALTERNATIVES с причинами исключения.

Для конечных PNG используйте браузерный screenshot и подпишите номер/смысл
рисунка. Не включайте пароли, JWT, `.env`, user email или персональные данные.
