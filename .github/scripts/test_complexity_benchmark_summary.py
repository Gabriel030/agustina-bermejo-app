import importlib.util
import os
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
SPEC = importlib.util.spec_from_file_location("complexity_benchmark_summary", os.path.join(HERE, "complexity-benchmark-summary.py"))
summary = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(summary)

LINEAR_LINES = {
    "B1": "BENCH B1 distinct class dates | n=40: 0.033 ms | n=400: 0.127 ms (x3.8) | n=4000: 1.347 ms (x10.6)",
    "B1b": "BENCH B1b distinct class dates | n=20: 0.024 ms | n=200: 0.102 ms (x4.2) | n=2000: 0.701 ms (x6.8)",
    "B2": "BENCH B2 curriculum entries (all approved) | n=40: 3.781 ms | n=400: 31.931 ms (x8.4) | n=4000: 312.280 ms (x9.8)",
    "B3": "BENCH B3 curriculum entries (all coursed) | n=40: 4.454 ms | n=400: 35.285 ms (x7.9) | n=4000: 315.730 ms (x8.9)",
    "B5": "BENCH B5 slots per section (no overlap) | n=3: 0.009 ms | n=30: 0.063 ms (x6.8) | n=300: 1.008 ms (x16.0)",
    "B6": "BENCH B6 invoices settled by one receipt | n=100: 0.008 ms | n=1000: 0.066 ms (x8.4) | n=10000: 0.652 ms (x9.8)",
    "B7": "BENCH B7 persons per segment (retainAll + removeAll on HashSet) | n=700: 0.134 ms | n=7000: 1.312 ms (x9.8) | n=70000: 14.646 ms (x11.2)",
    "B8": "BENCH B8 students in section (x40 class dates, group+sort) | n=100: 0.807 ms | n=1000: 7.302 ms (x9.0) | n=10000: 58.367 ms (x8.0)",
    "B9": "BENCH B9 prerequisite rows in one chain | n=50: 0.412 ms | n=500: 2.377 ms (x5.8) | n=5000: 26.988 ms (x11.4)",
    "B10": "BENCH B10 debtors and active students | n=700: 0.571 ms | n=7000: 1.344 ms (x2.4) | n=70000: 10.125 ms (x7.5)",
}
CALLS_LINE = "BENCH B2 repository calls at last size=1"
QUADRATIC_B9 = "BENCH B9 prerequisite rows in one chain | n=50: 0.900 ms | n=500: 30.000 ms (x33.3) | n=5000: 3253.000 ms (x108.4)"
SLOWER_MACHINE = "BENCH B8 students in section (x40 class dates, group+sort) | n=100: 8.070 ms | n=1000: 73.020 ms (x9.0) | n=10000: 583.670 ms (x8.0)"


def log_with(overrides=None):
    lines = dict(LINEAR_LINES)
    lines.update(overrides or {})
    return "\n".join(["[INFO] Running", CALLS_LINE] + list(lines.values()) + ["[INFO] BUILD SUCCESS"])


def run(log_text, **options):
    with tempfile.TemporaryDirectory() as directory:
        log_path = os.path.join(directory, "bench.log")
        out_path = os.path.join(directory, "summary.md")
        with open(log_path, "w") as handle:
            handle.write(log_text)
        argv = [log_path, "--summary-out", out_path]
        for key, value in options.items():
            argv += ["--" + key.replace("_", "-"), value]
        code = summary.main(argv)
        with open(out_path) as handle:
            return code, handle.read()


class ComplexityBenchmarkSummaryTest(unittest.TestCase):
    def test_linear_benchmarks_pass_when_enforced(self):
        code, text = run(log_with(), enforce_from="2026-01-01", today="2026-12-30")
        self.assertEqual(0, code)
        self.assertIn("| B9 |", text)
        self.assertIn("LINEAL", text)

    def test_quadratic_benchmark_fails_when_enforced_and_is_named(self):
        code, text = run(log_with({"B9": QUADRATIC_B9}), enforce_from="2026-12-23", today="2026-12-30")
        self.assertEqual(1, code)
        self.assertIn("SOBRE EL UMBRAL", text)

    def test_quadratic_benchmark_only_informs_before_the_enforcement_date(self):
        code, text = run(log_with({"B9": QUADRATIC_B9}), enforce_from="2026-12-23", today="2026-12-22")
        self.assertEqual(0, code)
        self.assertIn("solo informa", text)

    def test_enforcement_starts_on_the_configured_day(self):
        code, _ = run(log_with({"B9": QUADRATIC_B9}), enforce_from="2026-12-23", today="2026-12-23")
        self.assertEqual(1, code)

    def test_a_slower_machine_does_not_fail_by_absolute_time(self):
        code, _ = run(log_with({"B8": SLOWER_MACHINE}), enforce_from="2026-01-01", today="2026-12-30")
        self.assertEqual(0, code)

    def test_factor_exactly_at_the_threshold_passes(self):
        line = "BENCH B9 prerequisite rows in one chain | n=50: 1.000 ms | n=500: 25.000 ms (x25.0) | n=5000: 250.000 ms (x10.0)"
        code, _ = run(log_with({"B9": line}), enforce_from="2026-01-01", today="2026-12-30")
        self.assertEqual(0, code)

    def test_factor_just_over_the_threshold_fails(self):
        line = "BENCH B9 prerequisite rows in one chain | n=50: 1.000 ms | n=500: 25.100 ms (x25.1) | n=5000: 250.000 ms (x10.0)"
        code, _ = run(log_with({"B9": line}), enforce_from="2026-01-01", today="2026-12-30")
        self.assertEqual(1, code)

    def test_a_jump_from_a_base_below_the_noise_floor_is_not_evaluated(self):
        line = "BENCH B6 invoices settled by one receipt | n=100: 0.004 ms | n=1000: 0.200 ms (x50.0) | n=10000: 0.650 ms (x3.3)"
        code, text = run(log_with({"B6": line}), enforce_from="2026-01-01", today="2026-12-30")
        self.assertEqual(0, code)
        self.assertIn("| - / x3.2 |", text)

    def test_the_quadratic_by_design_benchmark_never_fails(self):
        line = "BENCH B5 slots per section (no overlap) | n=3: 1.000 ms | n=30: 100.000 ms (x100.0) | n=300: 10000.000 ms (x100.0)"
        code, text = run(log_with({"B5": line}), enforce_from="2026-01-01", today="2026-12-30")
        self.assertEqual(0, code)
        self.assertIn("INFORMA", text)

    def test_a_benchmark_that_did_not_run_fails_even_before_enforcement(self):
        partial = {key: value for key, value in LINEAR_LINES.items() if key != "B10"}
        text = "\n".join(partial.values())
        code, summary_text = run(text, enforce_from="2099-01-01", today="2026-12-30")
        self.assertEqual(1, code)
        self.assertIn("NO CORRIÓ", summary_text)

    def test_an_empty_log_fails(self):
        code, _ = run("[INFO] BUILD SUCCESS", today="2026-12-30")
        self.assertEqual(1, code)

    def test_repository_calls_line_is_ignored(self):
        self.assertNotIn("B2", [k for k in summary.parse_benchmarks(CALLS_LINE)])

    def test_print_enforced_follows_the_single_enforcement_date(self):
        import contextlib
        import io

        def printed(today):
            buffer = io.StringIO()
            with contextlib.redirect_stdout(buffer):
                code = summary.main(["--print-enforced", "--today", today])
            self.assertEqual(0, code)
            return buffer.getvalue().strip()

        self.assertEqual("false", printed(summary.ENFORCE_FROM.replace("-23", "-22")))
        self.assertEqual("true", printed(summary.ENFORCE_FROM))

    def test_the_nightly_record_job_only_requires_the_gate_once_enforced(self):
        workflow = os.path.join(HERE, "..", "workflows", "nightly-tests.yml")
        with open(workflow, encoding="utf-8") as handle:
            text = handle.read()
        self.assertIn(
            "(needs.complexity-benchmarks.outputs.enforced != 'true' || needs.complexity-benchmarks.result == 'success')", text)
        self.assertIn("enforced: ${{ steps.mode.outputs.enforced }}", text)
        self.assertNotIn("COMPLEXITY_ENFORCE_FROM", text)
        self.assertNotIn("2026-12-23", text)


if __name__ == "__main__":
    unittest.main()
