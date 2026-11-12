"""Generate per-test source-requirement links from actual Surefire XML and unittest source."""
import ast
from pathlib import Path
from xml.etree import ElementTree as ET

sections = {
    "ApplicationSmokeTest": "§7 — стек, запуск и конфигурация",
    "JwtConfigurationTest": "§1 технические / §7 — JWT, секрет, TTL, роли",
    "TransportValidationTest": "§1 технические / §7 — credentials, cookie, CSRF",
    "PasswordPolicyTest": "§1 — валидация пароля и BCrypt-вход",
    "CatalogAdminIntegrationTest": "§3 / §6 / §8 — ADMIN CRUD и целостность",
    "CatalogReadIntegrationTest": "§3 / §6 — поиск, фильтры, DTO и пагинация",
    "DockerRequirementTest": "§7 / §8 — реальный PostgreSQL/Docker gate",
    "PostgresPersistenceTest": "§3 технические / §7 — JPA, Liquibase, ограничения, история",
    "CatalogBrowserIntegrationTest": "§3 / §5 / §8 — SSR каталог/ADMIN",
    "CriterionScalePolicyTest": "§2 / §4.1 — фиксированные положительные масштабы",
    "ScenarioBrowserIntegrationTest": "§1 / §5 / §8 — цели, SSR, сравнение и ownership",
    "ScenarioIntegrationTest": "§1 / §2 / §3 — сценарии, фильтры, snapshot и права",
    "ScenarioValidatorTest": "§2 полнота / §3 — согласованность жанрового snapshot",
    "SelectionPipelineIntegrationTest": "§2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции",
    "AuthSecurityIntegrationTest": "§1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки",
    "PythonSelectionEngineTest": "§4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты",
}
python_sections = {
    "SelectionEngineTest": "§4.1–4.3 / §8 — минимакс и CLI",
    "DeviationTest": "§4.1 / §8 — четыре типа нежелательного отклонения",
    "RankingTest": "§4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId)",
    "ValidationTest": "§1 цели / §2 / §4.3 / §7 — строгий JSON и конечность",
    "ProtocolAndNumericTest": "§4.3 / §7 / §8 — протокол, безопасность и численные границы",
}
reports = sorted(Path("target/surefire-reports").glob("TEST-*.xml"))
if not reports:
    raise SystemExit("Run Maven clean verify first; no Surefire XML found")
lines = ["# Поимённая трассировка тестов к постановке", "",
         "Сгенерировано `scripts/qa/report_coverage.py` после Maven. Номера относятся",
         "к исходному DOCX из `docs/requirements/`. Детализация требований — [test-plan](../test-plan.md).", "",
         "## Java: фактически исполненные test cases", "",
         "| Suite / test case | Пункт постановки | Результат |", "| --- | --- | --- |"]
counts = {"passed": 0, "failed": 0, "errors": 0, "skipped": 0}
for path in reports:
    suite = ET.parse(path).getroot()
    for case in suite.findall("testcase"):
        name = case.attrib["classname"].rsplit(".", 1)[-1]
        if name not in sections:
            raise SystemExit("Unmapped suite: " + name)
        status = ("failed" if case.find("failure") is not None else
                  "errors" if case.find("error") is not None else
                  "skipped" if case.find("skipped") is not None else "passed")
        counts[status] += 1
        label = (name + "." + case.attrib["name"]).replace("|", "\\|").replace("`", "'")
        lines.append(f"| `{label}` | {sections[name]} | {status} |")
lines.extend(["", "Итог Java: " + ", ".join(f"{key}={value}" for key, value in counts.items()) + ".", "",
              "## Python: все определения unittest", "",
              "Список строится из AST, сам по себе не доказывает исполнение.",
              "Реальные результаты двух запусков unittest записаны в [test-plan](../test-plan.md).", "",
              "| Test method | Пункт постановки |", "| --- | --- |"])
tree = ast.parse(Path("python/tests/test_selection_engine.py").read_text(encoding="utf-8"))
python_count = 0
for cls in tree.body:
    if not isinstance(cls, ast.ClassDef):
        continue
    for method in cls.body:
        if isinstance(method, ast.FunctionDef) and method.name.startswith("test_"):
            lines.append(f"| `{cls.name}.{method.name}` | {python_sections[cls.name]} |")
            python_count += 1
destination = Path("docs/qa/test-inventory.md")
destination.parent.mkdir(parents=True, exist_ok=True)
destination.write_text("\n".join(lines) + "\n", encoding="utf-8")
print("Java:", counts, "Python definitions:", python_count)
if counts["failed"] or counts["errors"]:
    raise SystemExit(1)
