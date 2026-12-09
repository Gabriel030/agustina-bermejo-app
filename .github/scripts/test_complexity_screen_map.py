import json
import os
import re
import unittest

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
BUDGET = os.path.join(ROOT, "perf", "budget.json")
SCREEN_MAP = os.path.join(ROOT, "perf", "complexity-screen-map.md")
STATES = {"MEDIDO", "ESTIMADO", "MIXTO"}
COLUMNS = 7


def budget_keys():
    with open(BUDGET, encoding="utf-8") as handle:
        keys = json.load(handle)
    result = set()
    for key in keys:
        if key.startswith("pool:"):
            continue
        result.add(key[len("screen:"):] if key.startswith("screen:") else key)
    return result


def map_rows(text):
    rows = {}
    for line in text.splitlines():
        if not line.startswith("| `"):
            continue
        cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
        match = re.fullmatch(r"`([^`]+)`", cells[0])
        if match:
            rows[match.group(1)] = cells
    return rows


def read_map():
    with open(SCREEN_MAP, encoding="utf-8") as handle:
        return map_rows(handle.read())


def problems_in(rows, expected_keys):
    problems = []
    for key in sorted(expected_keys - set(rows)):
        problems.append("falta la fila de " + key)
    for key in sorted(set(rows) - expected_keys):
        problems.append("la fila " + key + " no está en perf/budget.json")
    for key, cells in rows.items():
        if len(cells) != COLUMNS:
            problems.append(key + ": se esperaban " + str(COLUMNS) + " columnas")
            continue
        state, evidence = cells[5], cells[6]
        if state.split(":")[0].split()[0] not in STATES:
            problems.append(key + ": el estado debe empezar con MEDIDO, ESTIMADO o MIXTO")
        if "ESTIMADO" in state and "Falta:" not in evidence:
            problems.append(key + ": una fila estimada debe decir qué benchmark falta")
        if not cells[4]:
            problems.append(key + ": falta la complejidad")
    return problems


class ComplexityScreenMapTest(unittest.TestCase):
    def test_every_budget_screen_and_endpoint_has_a_valid_row(self):
        self.assertEqual([], problems_in(read_map(), budget_keys()))

    def test_detects_a_budget_key_without_a_row(self):
        rows = read_map()
        rows.pop("/students")
        self.assertIn("falta la fila de /students", problems_in(rows, budget_keys()))

    def test_detects_an_estimated_row_without_the_missing_benchmark(self):
        rows = read_map()
        cells = list(rows["/students"])
        cells[6] = "sin dato"
        rows["/students"] = cells
        self.assertTrue(any("qué benchmark falta" in p for p in problems_in(rows, budget_keys())))

    def test_detects_an_unknown_state(self):
        rows = read_map()
        cells = list(rows["/staff"])
        cells[5] = "PENDIENTE"
        rows["/staff"] = cells
        self.assertTrue(any("el estado debe empezar" in p for p in problems_in(rows, budget_keys())))


if __name__ == "__main__":
    unittest.main()
