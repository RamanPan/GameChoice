"""Contract and mathematical regression tests, stdlib only."""
import copy
import json
from pathlib import Path
import subprocess
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "python"))
import selection_engine as engine


def example():
    return json.loads((ROOT / "python/examples/selection_request.json").read_text(encoding="utf-8"))


def cli(payload):
    return subprocess.run([sys.executable, str(ROOT / "python/selection_engine.py")],
                          input=payload, capture_output=True, timeout=5)


class SelectionEngineTest(unittest.TestCase):
    def test_manual_minimax_is_not_weighted_sum_and_ties_use_sum(self):
        result = engine.select_games(example())
        self.assertEqual(result["status"], "SUCCESS")
        self.assertEqual(result["selectedGameId"], 103)
        self.assertEqual([(row["gameId"], row["maxDeviation"], row["sumDeviation"])
                          for row in result["ranking"]], [(103, .5, .75), (101, .5, 1.0), (102, .625, .625)])
        self.assertEqual(result["excludedCount"], 2)
        self.assertIsNone(result["error"])

    def test_weight_changes_winner(self):
        request = example()
        request["criterionGoals"][0]["weight"] = 2
        self.assertEqual(engine.select_games(request)["selectedGameId"], 102)

    def test_candidate_permutation_does_not_change_result_or_mutate_input(self):
        request = example()
        snapshot = copy.deepcopy(request)
        first = engine.select_games(request)
        request["candidates"].reverse()
        self.assertEqual(engine.select_games(request), first)
        request["candidates"].reverse()
        self.assertEqual(request, snapshot)

    def test_one_json_stdout_and_exit_zero(self):
        result = cli(json.dumps(example()).encode("utf-8"))
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stderr, b"")
        self.assertEqual(json.loads(result.stdout)["selectedGameId"], 103)
        self.assertEqual(len(result.stdout.splitlines()), 1)

    def test_bad_json_is_safe_error_not_empty_result(self):
        result = cli(b'{"privateInput":"do-not-echo",')
        self.assertEqual(result.returncode, 2)
        body = json.loads(result.stdout)
        self.assertEqual(body["status"], "ERROR")
        self.assertEqual(body["ranking"], [])
        self.assertIsNone(body["selectedGameId"])
        self.assertTrue(result.stderr)
        self.assertNotIn(b"do-not-echo", result.stdout + result.stderr)
        self.assertNotIn(b"Traceback", result.stderr)

    def test_nonzero_json_number_cannot_silently_underflow_to_zero(self):
        request = json.dumps(example()).replace('"PRICE_RUB": 1500', '"PRICE_RUB": 1e-9999')
        result = cli(request.encode("utf-8"))
        self.assertEqual(result.returncode, 2)
        self.assertEqual(json.loads(result.stdout)["status"], "ERROR")



class DeviationTest(unittest.TestCase):
    def test_upper_below_equal_above(self):
        for actual, expected in [(80, 0), (100, 0), (120, 20)]:
            with self.subTest(actual=actual):
                self.assertEqual(engine.raw_deviation("UPPER", actual, target=100), expected)

    def test_lower_below_equal_above(self):
        for actual, expected in [(70, 10), (80, 0), (95, 0)]:
            with self.subTest(actual=actual):
                self.assertEqual(engine.raw_deviation("LOWER", actual, target=80), expected)

    def test_exact_below_equal_above(self):
        for actual, expected in [(1, 2), (3, 0), (5, 2)]:
            with self.subTest(actual=actual):
                self.assertEqual(engine.raw_deviation("EXACT", actual, target=3), expected)

    def test_range_inside_both_boundaries_below_above(self):
        for actual, expected in [(8, 2), (10, 0), (15, 0), (20, 0), (25, 5)]:
            with self.subTest(actual=actual):
                self.assertEqual(engine.raw_deviation("RANGE", actual, minimum=10, maximum=20), expected)

    def test_degenerate_range_is_exact(self):
        for actual, expected in [(5, 5), (10, 0), (15, 5)]:
            with self.subTest(actual=actual):
                self.assertEqual(engine.raw_deviation("RANGE", actual, minimum=10, maximum=10), expected)

    def test_unknown_goal_type_is_not_silently_treated_as_range(self):
        with self.assertRaises(engine.RequestError):
            engine.raw_deviation("TOPSIS", 2, target=1)


class RankingTest(unittest.TestCase):
    def test_different_units_and_scale_are_explained(self):
        request = example()
        request["candidates"] = [request["candidates"][0]]
        request["candidates"][0]["values"] = {
            "PRICE_RUB": 1250, "PLAYER_RATING": 70, "CRITIC_RATING": 60, "MAIN_STORY_HOURS": 25,
            "GENRE_MATCH": 50, "DIFFICULTY": 5, "RELEASE_YEAR": 2015, "DISK_GB": 125}
        row = engine.select_games(request)["ranking"][0]
        expected = {"PRICE_RUB": (250, .25), "PLAYER_RATING": (10, .1), "CRITIC_RATING": (20, .2),
                    "MAIN_STORY_HOURS": (5, .5), "GENRE_MATCH": (30, .3), "DIFFICULTY": (2, .5),
                    "RELEASE_YEAR": (5, .5), "DISK_GB": (25, .25)}
        for code, (raw, weighted) in expected.items():
            with self.subTest(code=code):
                detail = row["deviationsByCriterion"][code]
                self.assertEqual(detail["actual"], request["candidates"][0]["values"][code])
                self.assertEqual(detail["rawDeviation"], raw)
                self.assertEqual(detail["weightedDeviation"], weighted)
                self.assertEqual(detail["weight"], 1)
        self.assertEqual(row["maxDeviation"], .5)
        self.assertAlmostEqual(row["sumDeviation"], 2.6)

    def test_scales_are_used_verbatim_not_recomputed(self):
        request = example()
        request["criterionGoals"][0]["scale"] = 2000
        row = next(row for row in engine.select_games(request)["ranking"] if row["gameId"] == 103)
        self.assertEqual(row["deviationsByCriterion"]["PRICE_RUB"]["scale"], 2000)
        self.assertEqual(row["deviationsByCriterion"]["PRICE_RUB"]["weightedDeviation"], .25)

    def test_z_precedes_sum_even_when_sum_is_smaller(self):
        request = example()
        request["candidates"] = request["candidates"][:2]
        ranking = engine.select_games(request)["ranking"]
        self.assertEqual([row["gameId"] for row in ranking], [101, 102])
        self.assertGreater(ranking[0]["sumDeviation"], ranking[1]["sumDeviation"])

    def test_numeric_game_id_breaks_full_tie(self):
        request = example()
        base = request["candidates"][0]
        request["candidates"] = [dict(gameId=value, values=copy.deepcopy(base["values"])) for value in (10, 2, 101)]
        self.assertEqual([row["gameId"] for row in engine.select_games(request)["ranking"]], [2, 10, 101])

    def test_bigint_ids_are_not_rounded_to_float_for_comparison(self):
        request = example()
        base = request["candidates"][0]
        ids = [9223372036854775807, 9223372036854775806]
        request["candidates"] = [dict(gameId=value, values=base["values"]) for value in ids]
        self.assertEqual([row["gameId"] for row in engine.select_games(request)["ranking"]], sorted(ids))

    def test_nearby_distinct_scores_are_not_rounded_or_epsilon_tied(self):
        request = example()
        request["criterionGoals"][0]["scale"] = 1000
        base = request["candidates"][2]
        base["values"]["PLAYER_RATING"] = 80
        low = copy.deepcopy(base)
        high = copy.deepcopy(base)
        low["gameId"], high["gameId"] = 10, 1
        high["values"]["PRICE_RUB"] += 1e-9
        request["candidates"] = [high, low]
        self.assertEqual([row["gameId"] for row in engine.select_games(request)["ranking"]], [10, 1])

    def test_all_candidate_and_goal_permutations_are_identical(self):
        import itertools
        request = example()
        expected = json.dumps(engine.select_games(request), sort_keys=True)
        for permutation in itertools.permutations(request["candidates"]):
            request["candidates"] = list(permutation)
            request["criterionGoals"].reverse()
            self.assertEqual(json.dumps(engine.select_games(request), sort_keys=True), expected)

    def test_identical_request_repeated_is_reproducible(self):
        request = example()
        expected = engine.handle_json(json.dumps(request).encode())
        for _ in range(10):
            self.assertEqual(engine.handle_json(json.dumps(request).encode()), expected)

    def test_six_seven_and_eight_goals_work_with_extra_known_values(self):
        for count in (6, 7, 8):
            with self.subTest(count=count):
                request = example()
                request["criterionGoals"] = request["criterionGoals"][:count]
                ranking = engine.select_games(request)["ranking"]
                self.assertEqual(len(ranking), 3)
                self.assertEqual(len(ranking[0]["deviationsByCriterion"]), count)

    def test_fully_satisfied_goals_have_zero_z_and_sum(self):
        request = example()
        candidate = request["candidates"][0]
        candidate["values"].update(PRICE_RUB=0, PLAYER_RATING=100, CRITIC_RATING=100,
                                    MAIN_STORY_HOURS=10, GENRE_MATCH=100, DIFFICULTY=3,
                                    RELEASE_YEAR=2027, DISK_GB=1)
        request["candidates"] = [candidate]
        row = engine.select_games(request)["ranking"][0]
        self.assertEqual(row["maxDeviation"], 0)
        self.assertEqual(row["sumDeviation"], 0)

    def test_empty_is_no_alternatives_with_exclusion_count(self):
        request = example()
        request["candidates"] = []
        result = engine.select_games(request)
        self.assertEqual(result, {"status": "NO_ALTERNATIVES", "selectedGameId": None,
                                  "ranking": [], "excludedCount": 2, "error": None})
        result, code, diagnostic = engine.handle_json(json.dumps(request).encode())
        self.assertEqual(code, 0)
        self.assertEqual(diagnostic, "")
        self.assertEqual(result["status"], "NO_ALTERNATIVES")

    def test_zero_width_hours_uses_supplied_scale_one(self):
        request = example()
        goal = request["criterionGoals"][3]
        goal.update(min=15, max=15, scale=1)
        request["candidates"][0]["values"]["MAIN_STORY_HOURS"] = 13
        row = next(row for row in engine.select_games(request)["ranking"] if row["gameId"] == 101)
        self.assertEqual(row["deviationsByCriterion"]["MAIN_STORY_HOURS"]["weightedDeviation"], 2)

    def test_exact_fraction_reference_for_many_integer_candidates(self):
        from fractions import Fraction
        request = example()
        request["candidates"] = [
            {"gameId": index + 1,
             "values": {"PRICE_RUB": 1000 + (index * 17) % 501, "PLAYER_RATING": 30 + index % 71,
                        "CRITIC_RATING": 50 + index % 51, "MAIN_STORY_HOURS": 5 + index % 21,
                        "GENRE_MATCH": index % 101, "DIFFICULTY": 1 + index % 5,
                        "RELEASE_YEAR": 2000 + index % 27, "DISK_GB": 75 + index % 51}}
            for index in range(200)]
        exact = []
        for candidate in request["candidates"]:
            values = candidate["values"]
            terms = [Fraction(max(0, values["PRICE_RUB"] - 1000), 1000),
                     Fraction(max(0, 80 - values["PLAYER_RATING"]), 100),
                     Fraction(max(0, 80 - values["CRITIC_RATING"]), 100),
                     Fraction(max(0, 10 - values["MAIN_STORY_HOURS"], values["MAIN_STORY_HOURS"] - 20), 10),
                     Fraction(max(0, 80 - values["GENRE_MATCH"]), 100),
                     Fraction(abs(values["DIFFICULTY"] - 3), 4),
                     Fraction(max(0, 2020 - values["RELEASE_YEAR"]), 10),
                     Fraction(max(0, values["DISK_GB"] - 100), 100)]
            exact.append((max(terms), sum(terms), candidate["gameId"]))
        result = engine.select_games(request)
        self.assertEqual([row["gameId"] for row in result["ranking"]], [row[2] for row in sorted(exact)])


class ValidationTest(unittest.TestCase):
    def invalid(self, request):
        with self.assertRaises(engine.RequestError):
            engine.select_games(request)
        result, code, diagnostic = engine.handle_json(json.dumps(request).encode("utf-8"))
        self.assertEqual(code, 2)
        self.assertEqual(result["status"], "ERROR")
        self.assertEqual(result["ranking"], [])
        self.assertTrue(diagnostic)

    def test_top_level_types_required_fields_and_unknown_fields(self):
        for value in (None, [], "", True, 1):
            with self.subTest(value=value):
                self.invalid(value)
        for key in example():
            with self.subTest(missing=key):
                request = example()
                del request[key]
                self.invalid(request)
        request = example()
        request["filters"] = {}
        self.invalid(request)

    def test_schema_version_is_exact_integer_one(self):
        for value in (0, 2, True, 1.0, "1", None):
            with self.subTest(value=value):
                request = example()
                request["schemaVersion"] = value
                self.invalid(request)

    def test_scenario_id_is_uuid_string(self):
        for value in (None, 1, "", "owner-private-data", "z" * 36, "0" * 36):
            with self.subTest(value=value):
                request = example()
                request["scenarioId"] = value
                self.invalid(request)

    def test_goal_count_six_to_eight_even_with_empty_candidates(self):
        for count in (0, 5, 9):
            for empty in (False, True):
                with self.subTest(count=count, empty=empty):
                    request = example()
                    request["criterionGoals"] = (request["criterionGoals"] * 2)[:count]
                    if empty:
                        request["candidates"] = []
                    self.invalid(request)
        for goals in (None, {}, "goals"):
            request = example()
            request["criterionGoals"] = goals
            self.invalid(request)

    def test_duplicate_and_unknown_criterion_codes(self):
        request = example()
        request["criterionGoals"][1] = copy.deepcopy(request["criterionGoals"][0])
        self.invalid(request)
        for value in ("RAM", "price_rub", None, [], True):
            request = example()
            request["criterionGoals"][0]["code"] = value
            self.invalid(request)

    def test_each_code_requires_its_fixed_direction(self):
        for index, original in enumerate(example()["criterionGoals"]):
            with self.subTest(code=original["code"]):
                request = example()
                request["criterionGoals"][index]["goalType"] = "LOWER" if original["goalType"] != "LOWER" else "UPPER"
                self.invalid(request)
        request = example()
        request["criterionGoals"][0]["goalType"] = "UPPER_BOUND"
        self.invalid(request)

    def test_weight_integer_one_to_five_and_no_bool(self):
        for value in (0, 6, -1, True, 1.0, 2.5, "2", None):
            request = example()
            request["criterionGoals"][0]["weight"] = value
            self.invalid(request)

    def test_positive_finite_scale_no_null_bool_nan_infinity(self):
        for value in (0, -1, True, None, "100", float("nan"), float("inf"), -float("inf")):
            request = example()
            request["criterionGoals"][0]["scale"] = value
            self.invalid(request)

    def test_scalar_requires_target_without_range(self):
        for name, value in (("target", None), ("target", True), ("target", "100"),
                            ("min", 0), ("max", 1)):
            request = example()
            request["criterionGoals"][0][name] = value
            self.invalid(request)
        request = example()
        del request["criterionGoals"][0]["target"]
        self.invalid(request)

    def test_unused_target_fields_may_be_null(self):
        request = example()
        request["criterionGoals"][0].update(min=None, max=None)
        request["criterionGoals"][3]["target"] = None
        self.assertEqual(engine.select_games(request), engine.select_games(example()))

    def test_range_requires_both_bounds_without_target(self):
        for updates in ({"min": 21}, {"min": -1}, {"min": None}, {"max": None},
                        {"target": 15}, {"min": True}, {"max": "20"}):
            request = example()
            request["criterionGoals"][3].update(updates)
            self.invalid(request)

    def test_goal_domains(self):
        for index, value in ((0, 0), (0, -1), (1, -1), (1, 101), (2, 101), (4, 101),
                             (5, 0), (5, 6), (5, 2.5), (6, 1949), (6, 10000), (6, 2020.5), (7, 0)):
            request = example()
            request["criterionGoals"][index]["target"] = value
            self.invalid(request)

    def test_goal_required_fields_and_no_enabled_flag(self):
        for key in ("code", "goalType", "scale", "weight"):
            request = example()
            del request["criterionGoals"][0][key]
            self.invalid(request)
        request = example()
        request["criterionGoals"][0]["enabled"] = True
        self.invalid(request)
        request = example()
        request["criterionGoals"][0] = None
        self.invalid(request)

    def test_candidates_shape_unknown_fields_and_missing_values(self):
        for value in (None, {}, "", True):
            request = example()
            request["candidates"] = value
            self.invalid(request)
        for value in (None, {}, {"gameId": 1}, {"values": {}}, {"gameId": 1, "values": {}, "title": "ignored?"}):
            request = example()
            request["candidates"] = [value]
            self.invalid(request)
        for value in (None, {}, [], True):
            request = example()
            request["candidates"][0]["values"] = value
            self.invalid(request)

    def test_missing_each_active_value_is_error_not_implicit_zero(self):
        for code in engine.GOAL_TYPES:
            request = example()
            del request["candidates"][0]["values"][code]
            self.invalid(request)

    def test_null_bool_strings_and_nonfinite_candidate_values(self):
        for value in (None, True, "0", float("nan"), float("inf"), -float("inf")):
            request = example()
            request["candidates"][0]["values"]["PRICE_RUB"] = value
            self.invalid(request)
        request = example()
        request["candidates"][0]["values"]["RAM"] = 16
        self.invalid(request)

    def test_candidate_domain_ranges(self):
        for code, value in (("PRICE_RUB", -1), ("PLAYER_RATING", 101), ("CRITIC_RATING", -1),
                            ("GENRE_MATCH", 101), ("MAIN_STORY_HOURS", -1), ("DIFFICULTY", 2.5),
                            ("RELEASE_YEAR", 2020.5), ("DISK_GB", 0)):
            request = example()
            request["candidates"][0]["values"][code] = value
            self.invalid(request)

    def test_duplicate_game_ids_and_id_type_bounds(self):
        request = example()
        request["candidates"][1]["gameId"] = request["candidates"][0]["gameId"]
        self.invalid(request)
        for value in (0, -1, True, 1.0, "1", 1 << 63, None):
            request = example()
            request["candidates"][0]["gameId"] = value
            self.invalid(request)

    def test_excluded_count_nonnegative_java_integer(self):
        for value in (-1, True, 1.0, "2", None, 1 << 31):
            request = example()
            request["excludedCount"] = value
            self.invalid(request)

    def test_extremely_large_integer_is_rejected_without_overflow(self):
        request = example()
        request["criterionGoals"][0]["target"] = 10 ** 400
        self.invalid(request)


class ProtocolAndNumericTest(unittest.TestCase):
    def assert_error(self, payload, exit_code=2):
        result = cli(payload)
        self.assertEqual(result.returncode, exit_code, result.stderr)
        body = json.loads(result.stdout)
        self.assertEqual(set(body), {"status", "selectedGameId", "ranking", "excludedCount", "error"})
        self.assertEqual(body["status"], "ERROR")
        self.assertEqual(body["ranking"], [])
        self.assertIsNone(body["selectedGameId"])
        self.assertEqual(len(result.stdout.splitlines()), 1)
        self.assertTrue(result.stderr)
        self.assertNotIn(b"Traceback", result.stderr)
        return body

    def test_empty_malformed_trailing_documents_and_invalid_utf8(self):
        for payload in (b"", b"{", b"{} {}", b"\xff", b"\xef\xbb\xbf{}"):
            with self.subTest(payload=payload):
                self.assert_error(payload)

    def test_duplicate_object_keys_are_rejected(self):
        payload = json.dumps(example()).replace('"schemaVersion": 1', '"schemaVersion": 1, "schemaVersion": 1')
        self.assert_error(payload.encode())

    def test_json_nan_infinity_and_numeric_exponent_overflow(self):
        payload = json.dumps(example())
        for token in ("NaN", "Infinity", "-Infinity", "1e9999"):
            with self.subTest(token=token):
                self.assert_error(payload.replace('"scale": 1000', '"scale": ' + token).encode())

    def test_nonfinite_values_in_unused_fields_are_not_ignored(self):
        request = example()
        request["criterionGoals"] = request["criterionGoals"][:6]
        request["candidates"][0]["values"]["DISK_GB"] = float("nan")
        self.assert_error(json.dumps(request).encode())

    def test_valid_excluded_count_survives_other_validation_error(self):
        request = example()
        request["criterionGoals"][0]["scale"] = 0
        body = self.assert_error(json.dumps(request).encode())
        self.assertEqual(body["excludedCount"], 2)

    def test_invalid_excluded_count_is_zero_in_error(self):
        request = example()
        request["excludedCount"] = True
        body = self.assert_error(json.dumps(request).encode())
        self.assertEqual(body["excludedCount"], 0)

    def test_intermediate_multiplication_overflow_is_avoided(self):
        request = example()
        request["criterionGoals"][0].update(weight=5, scale=1e308)
        request["candidates"] = [request["candidates"][0]]
        request["candidates"][0]["values"]["PRICE_RUB"] = 1e308
        row = engine.select_games(request)["ranking"][0]
        self.assertEqual(row["deviationsByCriterion"]["PRICE_RUB"]["weightedDeviation"], 5.0)

    def test_representable_subnormal_weighted_deviation_is_not_lost(self):
        request = example()
        request["criterionGoals"][0].update(target=5e-324, weight=5, scale=2)
        request["candidates"] = [request["candidates"][0]]
        request["candidates"][0]["values"]["PRICE_RUB"] = 1e-323
        row = engine.select_games(request)["ranking"][0]
        self.assertEqual(row["deviationsByCriterion"]["PRICE_RUB"]["weightedDeviation"], 1e-323)

    def test_unrepresentable_weighted_overflow_is_safe_error(self):
        request = example()
        request["criterionGoals"][0]["scale"] = 5e-324
        self.assert_error(json.dumps(request).encode(), exit_code=3)

    def test_unrepresentable_positive_weighted_underflow_is_safe_error(self):
        request = example()
        request["criterionGoals"][0].update(target=5e-324, scale=1e308)
        request["candidates"][0]["values"]["PRICE_RUB"] = 1e-323
        self.assert_error(json.dumps(request).encode(), exit_code=3)

    def test_finite_terms_with_overflowing_sum_are_safe_error(self):
        request = example()
        request["candidates"] = [request["candidates"][0]]
        request["criterionGoals"][0]["scale"] = 5e-306  # 500 / scale = 1e308
        request["criterionGoals"][1]["scale"] = 5e-307  # 50 / scale = 1e308
        self.assert_error(json.dumps(request).encode(), exit_code=3)

    def test_no_alternatives_cli_exit_zero_stderr_empty(self):
        request = example()
        request["candidates"] = []
        result = cli(json.dumps(request).encode())
        self.assertEqual(result.returncode, 0)
        self.assertEqual(result.stderr, b"")
        self.assertEqual(json.loads(result.stdout)["status"], "NO_ALTERNATIVES")

    def test_cli_candidate_and_goal_order_produces_identical_bytes(self):
        request = example()
        first = cli(json.dumps(request).encode())
        request["candidates"].reverse()
        request["criterionGoals"].reverse()
        second = cli(json.dumps(request).encode())
        self.assertEqual(first.stdout, second.stdout)
        self.assertEqual(first.returncode, second.returncode)

    def test_json_whitespace_and_signed_zero_are_supported(self):
        request = example()
        request["candidates"][0]["values"]["PRICE_RUB"] = -0.0
        result = cli((" \n" + json.dumps(request) + "\n\t ").encode())
        self.assertEqual(result.returncode, 0)
        self.assertEqual(json.loads(result.stdout)["status"], "SUCCESS")

    def test_deeply_nested_json_is_safe_error(self):
        self.assert_error(("[" * 2000 + "]" * 2000).encode())

    def test_unexpected_internal_exception_has_safe_error_and_exit_one(self):
        from unittest.mock import patch
        with patch.object(engine, "select_games", side_effect=RuntimeError("private exception detail")):
            response, code, diagnostic = engine.handle_json(json.dumps(example()).encode())
        self.assertEqual(code, 1)
        self.assertEqual(response["status"], "ERROR")
        self.assertEqual(response["ranking"], [])
        self.assertNotIn("private", json.dumps(response) + diagnostic)

if __name__ == "__main__":
    unittest.main()
