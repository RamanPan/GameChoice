"""Discrete Chebyshev Goal Programming, JSON contract v1; Python standard library only.

Java supplies complete candidate values, including GENRE_MATCH, and ready scales.
This module performs no I/O on import, filtering, scale inference or explicit rounding.
"""
from dataclasses import dataclass
import json
import math
import sys


SCHEMA_VERSION = 1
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
    """Invalid contract data; messages contain paths, never rejected values."""


class CalculationError(ArithmeticError):
    """An otherwise valid request exceeds safe binary64 arithmetic."""


@dataclass(frozen=True)
class Goal:
    code: str
    goal_type: str
    weight: int
    scale: float
    target: float | None
    minimum: float | None
    maximum: float | None


def _object(value, allowed, required, path):
    if not isinstance(value, dict):
        raise RequestError(path + " must be an object")
    if not required <= value.keys() or not value.keys() <= allowed:
        raise RequestError(path + " has missing or unsupported fields")
    return value


def _integer(value, minimum, maximum, path):
    if type(value) is not int or not minimum <= value <= maximum or not math.isfinite(value):
        raise RequestError(path + " must be an integer in the supported range")
    return value


def _number(value, path):
    if type(value) not in (int, float):
        raise RequestError(path + " must be a finite number")
    try:
        if not math.isfinite(value):
            raise RequestError(path + " must be a finite number")
        return float(value)
    except OverflowError:
        raise RequestError(path + " must be a finite binary64 number") from None


def _domain_value(code, value, path, target=False):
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
    path = "criterionGoals[" + str(index) + "]"
    _object(value, {"code", "goalType", "weight", "scale", "target", "min", "max"},
            {"code", "goalType", "weight", "scale"}, path)
    code = value["code"]
    if not isinstance(code, str) or code not in GOAL_TYPES:
        raise RequestError(path + ".code is unsupported")
    if value["goalType"] != GOAL_TYPES[code]:
        raise RequestError(path + ".goalType does not match the fixed criterion direction")
    weight = _integer(value["weight"], 1, 5, path + ".weight")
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
    # Fix accumulation and explanation order independently of the incoming goals array.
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
        actual = _object(candidate["values"], GOAL_TYPES.keys(), by_code.keys(), path + ".values")
        complete = {}
        for code, value in actual.items():
            field = path + ".values." + code
            complete[code] = _domain_value(code, _number(value, field), field)
        normalized.append((game_id, complete))
    return goals, normalized, excluded


def raw_deviation(goal_type, actual, target=None, minimum=None, maximum=None):
    """Unwanted deviation only; arguments come from validated goals/candidates."""
    if goal_type == "UPPER":
        return max(0.0, actual - target)
    if goal_type == "LOWER":
        return max(0.0, target - actual)
    if goal_type == "EXACT":
        return abs(actual - target)
    if goal_type == "RANGE":
        return max(0.0, minimum - actual, actual - maximum)
    raise RequestError("Unsupported goal type")


def _weighted(raw, weight, scale):
    if not math.isfinite(raw) or raw < 0:
        raise CalculationError("Nonfinite raw deviation")
    if raw == 0:
        return 0.0
    # Bounded mantissas avoid intermediate overflow/underflow before division.
    raw_fraction, raw_exponent = math.frexp(raw)
    scale_fraction, scale_exponent = math.frexp(scale)
    try:
        value = math.ldexp(weight * raw_fraction / scale_fraction, raw_exponent - scale_exponent)
    except OverflowError:
        raise CalculationError("Weighted deviation exceeds binary64 range") from None
    if not math.isfinite(value) or value <= 0:
        raise CalculationError("Weighted deviation exceeds binary64 range")
    return value


def _response(status, excluded_count, ranking=None, error=None):
    ranking = ranking if ranking is not None else []
    return {"status": status, "selectedGameId": ranking[0]["gameId"] if ranking else None,
            "ranking": ranking, "excludedCount": excluded_count, "error": error}


def select_games(document):
    """Validate and rank a request without modifying it; raises safe typed errors."""
    goals, candidates, excluded = _request(document)
    ranking = []
    for game_id, values in candidates:
        deviations = {}
        for goal in goals:
            actual = values[goal.code]
            raw = raw_deviation(goal.goal_type, actual, goal.target, goal.minimum, goal.maximum)
            weighted = _weighted(raw, goal.weight, goal.scale)
            deviations[goal.code] = {"actual": actual, "rawDeviation": raw, "scale": goal.scale,
                                     "weight": goal.weight, "weightedDeviation": weighted}
        weighted_values = [value["weightedDeviation"] for value in deviations.values()]
        try:
            total = math.fsum(weighted_values)
        except OverflowError:
            raise CalculationError("Sum exceeds binary64 range") from None
        if not math.isfinite(total):
            raise CalculationError("Sum exceeds binary64 range")
        ranking.append({"gameId": game_id, "maxDeviation": max(weighted_values),
                        "sumDeviation": total, "deviationsByCriterion": deviations})
    ranking.sort(key=lambda row: (row["maxDeviation"], row["sumDeviation"], row["gameId"]))
    return _response("SUCCESS" if ranking else "NO_ALTERNATIVES", excluded, ranking)


def _reject_constant(_value):
    raise RequestError("JSON must not contain NaN or Infinity")


def _parse_float(token):
    value = float(token)
    mantissa = token.lower().split("e", 1)[0]
    if not math.isfinite(value) or (value == 0 and any(digit in "123456789" for digit in mantissa)):
        raise RequestError("JSON number exceeds finite binary64 range")
    return value


def _unique_object(pairs):
    value = {}
    for key, item in pairs:
        if key in value:
            raise RequestError("JSON must not contain duplicate object fields")
        value[key] = item
    return value


def _safe_excluded(document):
    value = document.get("excludedCount") if isinstance(document, dict) else None
    return value if type(value) is int and 0 <= value <= MAX_EXCLUDED_COUNT else 0


def handle_json(input_bytes):
    """Protocol boundary: one UTF-8 JSON document -> response, exit code, stderr text."""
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
    response, code, diagnostic = handle_json(sys.stdin.buffer.read())
    # Serialize completely before writing; no partial JSON on a serialization failure.
    output = json.dumps(response, ensure_ascii=False, allow_nan=False, sort_keys=True, separators=(",", ":"))
    sys.stdout.buffer.write((output + "\n").encode("utf-8"))
    sys.stdout.buffer.flush()
    if diagnostic:
        sys.stderr.write(diagnostic + "\n")
    return code


if __name__ == "__main__":
    sys.exit(main())
