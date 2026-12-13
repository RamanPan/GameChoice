"""Ранжирование игр дискретным методом целевого программирования Чебышёва.

Java фильтрует каталог, вычисляет жанровое соответствие и задаёт масштабы.
Функция select_games принимает уже разобранный запрос и строит рейтинг
без явного округления оценок. Для обмена с Java по протоколу JSON версии 1
используется main. При импорте модуль не читает и не выводит данные.
"""
from dataclasses import dataclass
import json
import math
import sys


SCHEMA_VERSION = 1
# Для каждого критерия заранее задано, какое отклонение считать нежелательным.
# Например, цена ограничена сверху, а рейтинг игроков — снизу.
GOAL_TYPES = {
    "PRICE_RUB": "UPPER",
    "PLAYER_RATING": "LOWER",
    "CRITIC_RATING": "LOWER",
    "MAIN_STORY_HOURS": "RANGE",
    "GENRE_MATCH": "LOWER",
    "DIFFICULTY": "EXACT",
    "RELEASE_YEAR": "LOWER",
    "DISK_GB": "UPPER",
}
MAX_GAME_ID = (1 << 63) - 1
MAX_EXCLUDED_COUNT = (1 << 31) - 1


class RequestError(ValueError):
    """Ошибка входных данных. В сообщении указывается место ошибки без самого значения."""


class CalculationError(ArithmeticError):
    """Ошибка расчёта, когда результат нельзя безопасно представить в формате binary64."""


@dataclass(frozen=True)
class Goal:
    """Проверенные настройки одного активного критерия, общие для всех игр.

    code определяет характеристику игры, goal_type — способ оценки отклонения.
    Для интервала задаются minimum и maximum, для остальных целей — target.
    scale задаёт делитель для нормирования, weight — важность критерия.
    """

    code: str
    goal_type: str
    weight: int
    scale: float
    target: float | None
    minimum: float | None
    maximum: float | None


def _object(value, allowed, required, path):
    """Проверяет набор полей JSON-объекта перед обращением к ним по ключу.

    Возвращает исходный словарь, если в нём есть все поля required и нет
    полей за пределами allowed. Иначе вызывает RequestError с путём path,
    чтобы можно было найти проблемный объект во вложенном запросе.
    """
    if not isinstance(value, dict):
        raise RequestError(path + " must be an object")
    if not required <= value.keys() or not value.keys() <= allowed:
        raise RequestError(path + " has missing or unsupported fields")
    return value


def _integer(value, minimum, maximum, path):
    """Проверяет целочисленные параметры запроса, например вес или идентификатор.

    Возвращает целое число в границах от minimum до maximum включительно.
    Дробные и логические значения отклоняет с указанием пути path, даже если
    Python мог бы интерпретировать их как целые числа.
    """
    if type(value) is not int or not minimum <= value <= maximum or not math.isfinite(value):
        raise RequestError(path + " must be an integer in the supported range")
    return value


def _number(value, path):
    """Приводит числовое поле запроса к типу float для последующих вычислений.

    Принимает целые и вещественные числа. Если тип неверен или значение
    нельзя представить конечным числом, вызывает RequestError для поля path.
    """
    if type(value) not in (int, float):
        raise RequestError(path + " must be a finite number")
    try:
        if not math.isfinite(value):
            raise RequestError(path + " must be a finite number")
        return float(value)
    except OverflowError:
        raise RequestError(path + " must be a finite binary64 number") from None


def _domain_value(code, value, path, target=False):
    """Проверяет допустимость значения с учётом смысла критерия code.

    При target=True проверяет цель пользователя, иначе — характеристику игры.
    Например, бесплатная игра допустима, а бюджет должен быть положительным,
    поскольку используется как делитель. Возвращает проверенное значение
    или вызывает RequestError с указанием поля path.
    """
    if code in ("PRICE_RUB", "DISK_GB"):
        valid = value > 0 if target or code == "DISK_GB" else value >= 0
    elif code in ("PLAYER_RATING", "CRITIC_RATING", "GENRE_MATCH"):
        valid = 0 <= value <= 100
    elif code == "DIFFICULTY":
        valid = 1 <= value <= 5 and value.is_integer()
    elif code == "RELEASE_YEAR":
        # Calendar representation only; Java applies its current-year input policy.
        valid = 1950 <= value <= 9999 and value.is_integer()
    else:
        valid = value >= 0
    if not valid:
        raise RequestError(path + " is outside the criterion domain")
    return value


def _goal(value, index):
    """Преобразует элемент массива criterionGoals в объект Goal.

    Проверяет, что тип цели соответствует критерию, вес лежит в диапазоне
    от 1 до 5, а масштаб положителен. Для RANGE требует обе границы,
    для остальных типов — одно целевое значение. Индекс index помогает
    указать в сообщении об ошибке конкретную цель из запроса.
    """
    path = "criterionGoals[" + str(index) + "]"
    _object(value, {"code", "goalType", "weight", "scale", "target", "min", "max"},
            {"code", "goalType", "weight", "scale"}, path)
    code = value["code"]
    if not isinstance(code, str) or code not in GOAL_TYPES:
        raise RequestError(path + ".code is unsupported")
    if value["goalType"] != GOAL_TYPES[code]:
        raise RequestError(path + ".goalType does not match the fixed criterion direction")
    weight = _integer(value["weight"], 1, 5, path + ".weight")
    # Java передаёт единый масштаб для всех игр по данному критерию.
    # Он служит делителем при нормировании, поэтому должен быть строго положительным.
    scale = _number(value["scale"], path + ".scale")
    if scale <= 0:
        raise RequestError(path + ".scale must be positive")
    target = minimum = maximum = None
    if GOAL_TYPES[code] == "RANGE":
        if value.get("target") is not None:
            raise RequestError(path + " requires min/max without target")
        minimum = _number(value.get("min"), path + ".min")
        maximum = _number(value.get("max"), path + ".max")
        if minimum < 0 or minimum > maximum:
            raise RequestError(path + " requires 0 <= min <= max")
    else:
        if value.get("min") is not None or value.get("max") is not None:
            raise RequestError(path + " requires target without min/max")
        target = _domain_value(code, _number(value.get("target"), path + ".target"), path + ".target", target=True)
    return Goal(code, GOAL_TYPES[code], weight, scale, target, minimum, maximum)


def _request(document):
    """Проверяет запрос целиком и готовит данные для сравнения игр.

    Проверяет версию протокола, идентификатор сценария, наличие от шести
    до восьми уникальных целей и полноту данных каждой игры. Повтор кода
    критерия или идентификатора игры приводит к RequestError.

    Возвращает тройку из упорядоченных целей, списка пар (gameId, значения)
    и числа игр, исключённых на стороне Java. Исходный документ не меняет.
    """
    fields = {"schemaVersion", "scenarioId", "criterionGoals", "candidates", "excludedCount"}
    _object(document, fields, fields, "request")
    if type(document["schemaVersion"]) is not int or document["schemaVersion"] != SCHEMA_VERSION:
        raise RequestError("schemaVersion must be 1")
    scenario = document["scenarioId"]
    hex_positions = [i for i in range(36) if i not in (8, 13, 18, 23)]
    if (not isinstance(scenario, str) or len(scenario) != 36
            or any(scenario[i] != "-" for i in (8, 13, 18, 23))
            or any(scenario[i] not in "0123456789abcdefABCDEF" for i in hex_positions)):
        raise RequestError("scenarioId must be a UUID string")
    excluded = _integer(document["excludedCount"], 0, MAX_EXCLUDED_COUNT, "excludedCount")
    values = document["criterionGoals"]
    if not isinstance(values, list) or not 6 <= len(values) <= 8:
        raise RequestError("criterionGoals must contain six to eight active goals")
    by_code = {}
    for index, value in enumerate(values):
        goal = _goal(value, index)
        if goal.code in by_code:
            raise RequestError("criterionGoals contains duplicate codes")
        by_code[goal.code] = goal
    # Обходим только активные цели в порядке GOAL_TYPES, чтобы порядок вычислений
    # и пояснений по критериям не зависел от расположения целей в запросе.
    goals = tuple(by_code[code] for code in GOAL_TYPES if code in by_code)
    candidates = document["candidates"]
    if not isinstance(candidates, list):
        raise RequestError("candidates must be an array")
    normalized = []
    seen = set()
    for index, candidate in enumerate(candidates):
        path = "candidates[" + str(index) + "]"
        _object(candidate, {"gameId", "values"}, {"gameId", "values"}, path)
        game_id = _integer(candidate["gameId"], 1, MAX_GAME_ID, path + ".gameId")
        if game_id in seen:
            raise RequestError("candidates contains duplicate gameId")
        seen.add(game_id)
        # Все игры сравниваем по одному набору целей. Пропущенное значение
        # активного критерия нельзя считать нулевым отклонением от цели.
        actual = _object(candidate["values"], GOAL_TYPES.keys(), by_code.keys(), path + ".values")
        complete = {}
        for code, value in actual.items():
            field = path + ".values." + code
            complete[code] = _domain_value(code, _number(value, field), field)
        normalized.append((game_id, complete))
    return goals, normalized, excluded


def raw_deviation(goal_type, actual, target=None, minimum=None, maximum=None):
    """Вычисляет, насколько характеристика игры нарушает одну цель пользователя.

    Вызывается для каждой пары «игра — активный критерий» после проверки данных.
    actual — фактическое значение. Для UPPER, LOWER и EXACT оно сравнивается
    с target, для RANGE — с границами minimum и maximum включительно.

    Возвращает ноль при выполнении цели или величину нарушения в исходных
    единицах до применения веса и масштаба. Неизвестный тип вызывает RequestError.
    """
    # Здесь отклонение ещё измеряется в исходных единицах критерия (рубли, часы и т. д.).
    # Выполненная цель даёт ноль. Перевыполнение одной цели не компенсирует
    # нарушение другой, поскольку отрицательных отклонений нет.
    if goal_type == "UPPER":
        # Учитываем только превышение лимита. При бюджете 1500 ₽ игра
        # за 1800 ₽ даёт отклонение 300 ₽, а игра за 1200 ₽ — ноль.
        return max(0.0, actual - target)
    if goal_type == "LOWER":
        # Учитываем только недобор до минимума, например 5 баллов при рейтинге 75 из требуемых 80.
        return max(0.0, target - actual)
    if goal_type == "EXACT":
        # Для сложности одинаково нежелательны отклонения в обе стороны.
        return abs(actual - target)
    if goal_type == "RANGE":
        # Внутри интервала длительности, включая границы, обе разности неположительны.
        # За пределами интервала положительна только разность с ближайшей границей.
        return max(0.0, minimum - actual, actual - maximum)
    raise RequestError("Unsupported goal type")


def _weighted(raw, weight, scale):
    """Переводит нарушение цели в безразмерную оценку для сравнения критериев.

    Принимает исходное отклонение raw, вес критерия weight и положительный
    масштаб scale. Возвращает взвешенное отклонение, которое участвует
    в поиске максимума и вычислении суммы для одной игры.

    Вызывает CalculationError, если результат выходит за допустимые пределы
    float или положительное отклонение теряется при округлении до нуля.
    """
    # Взвешенное отклонение = weight * raw / scale. Деление на масштаб
    # делает отклонения в разных единицах сопоставимыми, а вес задаёт важность цели.
    # Например, при превышении бюджета на 300 ₽, масштабе 1500 ₽ и весе 4
    # получаем 4 * 300 / 1500 = 0.8. Это значение может быть и больше единицы.
    if not math.isfinite(raw) or raw < 0:
        raise CalculationError("Nonfinite raw deviation")
    if raw == 0:
        return 0.0
    # Прямое умножение weight * raw может вызвать переполнение даже тогда,
    # когда результат после деления на scale помещается в float.
    # frexp раскладывает число на мантиссу и степень двойки (x = m * 2**e).
    # Делим мантиссы, вычитаем показатели степеней и собираем результат через ldexp.
    raw_fraction, raw_exponent = math.frexp(raw)
    scale_fraction, scale_exponent = math.frexp(scale)
    try:
        value = math.ldexp(weight * raw_fraction / scale_fraction, raw_exponent - scale_exponent)
    except OverflowError:
        raise CalculationError("Weighted deviation exceeds binary64 range") from None
    # Нулевое отклонение обработано выше. Если положительный результат округлился
    # до нуля, игра ошибочно получила бы отметку о полном выполнении цели.
    if not math.isfinite(value) or value <= 0:
        raise CalculationError("Weighted deviation exceeds binary64 range")
    return value


def _response(status, excluded_count, ranking=None, error=None):
    """Собирает единый словарь ответа для успешного расчёта и ошибок.

    Считает первую игру уже отсортированного рейтинга победителем. Если
    рейтинг пуст, оставляет selectedGameId равным None. Передаёт статус,
    количество исключённых игр и сообщение об ошибке в одном формате.
    """
    ranking = ranking if ranking is not None else []
    return {"status": status, "selectedGameId": ranking[0]["gameId"] if ranking else None,
            "ranking": ranking, "excludedCount": excluded_count, "error": error}


def select_games(document):
    """Выбирает игру с наименьшим максимальным отклонением от целей пользователя.

    Это основная функция подбора. Для каждой игры она оценивает нарушения
    активных целей, нормирует их и учитывает веса. Наибольшее взвешенное
    отклонение показывает, насколько плохо игра соответствует самой проблемной
    для неё цели. Чем меньше этот максимум, тем выше место игры в рейтинге.
    При равенстве максимумов предпочтение получает меньшая сумма отклонений,
    затем меньший идентификатор игры.

    Аргументы:
        document: разобранный JSON-запрос с целями и кандидатами после
            фильтрации в Java. Функция не изменяет исходные данные.

    Возвращает:
        Словарь со статусом SUCCESS, идентификатором победителя, полным
        рейтингом и детализацией оценок. Если кандидатов нет, возвращает
        статус NO_ALTERNATIVES, пустой рейтинг и selectedGameId, равный None.

    Исключения:
        RequestError: запрос нарушает правила протокола или критериев.
        CalculationError: отклонение или сумма выходит за пределы представления.
    """
    # Дискретный метод Чебышёва. Перебираем все игры, прошедшие фильтрацию в Java,
    # и выбираем ту, у которой наибольшее взвешенное отклонение минимально.
    goals, candidates, excluded = _request(document)
    ranking = []
    for game_id, values in candidates:
        deviations = {}
        for goal in goals:
            actual = values[goal.code]
            raw = raw_deviation(goal.goal_type, actual, goal.target, goal.minimum, goal.maximum)
            weighted = _weighted(raw, goal.weight, goal.scale)
            # Сохраняем промежуточные значения, чтобы в ответе можно было
            # проследить расчёт и увидеть, какая цель определила максимум.
            deviations[goal.code] = {"actual": actual, "rawDeviation": raw, "scale": goal.scale,
                                     "weight": goal.weight, "weightedDeviation": weighted}
        weighted_values = [value["weightedDeviation"] for value in deviations.values()]
        # Сумма нужна для сравнения игр с одинаковым максимумом. fsum уменьшает
        # погрешность при сложении отклонений, сильно различающихся по величине.
        try:
            total = math.fsum(weighted_values)
        except OverflowError:
            raise CalculationError("Sum exceeds binary64 range") from None
        if not math.isfinite(total):
            raise CalculationError("Sum exceeds binary64 range")
        # maxDeviation — норма Чебышёва вектора взвешенных отклонений.
        # Все компоненты уже неотрицательны, поэтому достаточно взять максимум.
        ranking.append({"gameId": game_id, "maxDeviation": max(weighted_values),
                        "sumDeviation": total, "deviationsByCriterion": deviations})
    # Сравниваем кортежи слева направо. Игра с максимумом 0.4 и суммой 1.2
    # опередит игру с максимумом 0.5 и суммой 0.7. При равных максимумах выигрывает
    # меньшая сумма, а при равенстве обеих оценок — меньший gameId.
    ranking.sort(key=lambda row: (row["maxDeviation"], row["sumDeviation"], row["gameId"]))
    # _response берёт идентификатор победителя из первой строки рейтинга.
    # Если после фильтрации игр не осталось, selectedGameId будет равен None.
    return _response("SUCCESS" if ranking else "NO_ALTERNATIVES", excluded, ranking)


def _reject_constant(_value):
    """Запрещает NaN и бесконечности при чтении JSON через json.loads.

    Всегда вызывает RequestError, чтобы такие значения не участвовали
    в сравнении отклонений и сортировке рейтинга.
    """
    raise RequestError("JSON must not contain NaN or Infinity")


def _parse_float(token):
    """Преобразует текст вещественного числа из JSON в конечный float.

    Проверяет исходную запись token, чтобы отличить настоящий ноль от
    слишком малого ненулевого числа, например 1e-500. Потеря значения
    до нуля и переполнение приводят к RequestError.
    """
    value = float(token)
    mantissa = token.lower().split("e", 1)[0]
    if not math.isfinite(value) or (value == 0 and any(digit in "123456789" for digit in mantissa)):
        raise RequestError("JSON number exceeds finite binary64 range")
    return value


def _unique_object(pairs):
    """Собирает словарь из последовательности пар ключей и значений JSON.

    Вызывается декодером для каждого объекта, включая вложенные. При повторе
    ключа вызывает RequestError, чтобы второе значение не заменило первое.
    """
    value = {}
    for key, item in pairs:
        if key in value:
            raise RequestError("JSON must not contain duplicate object fields")
        value[key] = item
    return value


def _safe_excluded(document):
    """Извлекает число исключённых игр для ответа об ошибке.

    На этом этапе запрос мог остаться неразобранным или не пройти проверку.
    Возвращает ноль, если корректное значение excludedCount недоступно.
    """
    value = document.get("excludedCount") if isinstance(document, dict) else None
    return value if type(value) is int and 0 <= value <= MAX_EXCLUDED_COUNT else 0


def handle_json(input_bytes):
    """Принимает запрос Java в виде байтов UTF-8 и организует полный цикл расчёта.

    Разбирает один JSON-документ, передаёт его в select_games и преобразует
    исключения в ответы протокола. Разделяет сообщение для клиента и диагностику
    процесса, чтобы служебный текст не попал в JSON.

    Возвращает тройку из словаря ответа, кода завершения и текста для stderr.
    Код 0 означает штатный результат, включая отсутствие кандидатов, 2 — ошибку
    запроса, 3 — ошибку вычислений, 1 — непредвиденную внутреннюю ошибку.
    """
    document = None
    try:
        try:
            document = json.loads(input_bytes.decode("utf-8"), parse_constant=_reject_constant,
                                  parse_float=_parse_float, object_pairs_hook=_unique_object)
        except (UnicodeError, json.JSONDecodeError, RecursionError, ValueError) as error:
            if isinstance(error, RequestError):
                raise
            raise RequestError("Expected one UTF-8 JSON document") from None
        return select_games(document), 0, ""
    except RequestError as error:
        return _response("ERROR", _safe_excluded(document), error="Invalid selection request"), 2, str(error)
    except CalculationError as error:
        return _response("ERROR", _safe_excluded(document), error="Calculation cannot be represented safely"), 3, str(error)
    except Exception:
        return _response("ERROR", _safe_excluded(document), error="Internal calculation error"), 1, "Internal calculation error"


def main():
    """Обеспечивает обмен данными с Java при запуске скрипта отдельным процессом.

    Читает запрос из stdin, передаёт его в handle_json и записывает один
    JSON-ответ в stdout в кодировке UTF-8. Диагностику направляет в stderr.
    Возвращает код завершения для передачи операционной системе через sys.exit.
    """
    response, code, diagnostic = handle_json(sys.stdin.buffer.read())
    # Сначала формируем ответ целиком, чтобы при ошибке не вывести обрывок JSON.
    output = json.dumps(response, ensure_ascii=False, allow_nan=False, sort_keys=True, separators=(",", ":"))
    sys.stdout.buffer.write((output + "\n").encode("utf-8"))
    sys.stdout.buffer.flush()
    if diagnostic:
        sys.stderr.write(diagnostic + "\n")
    return code


if __name__ == "__main__":
    sys.exit(main())
