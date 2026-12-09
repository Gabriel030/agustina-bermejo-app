#!/usr/bin/env python3
import argparse
import datetime
import re
import sys

EXPECTED_BENCHMARKS = ("B1", "B1b", "B2", "B3", "B5", "B6", "B7", "B8", "B9", "B10")
INFORMATIVE_ONLY = {"B5": "cuadrático por diseño: franjas por sección acotadas a ~5"}
DEFAULT_THRESHOLD = 25.0
ENFORCE_FROM = "2026-12-23"
NOISE_FLOOR_MS = 0.05

LINE = re.compile(r"^BENCH (\S+) (.+?) \| (n=\d+: .+)$")
STEP = re.compile(r"n=(\d+): ([0-9.,]+) ms(?: \(x([0-9.,]+)\))?")


def number(text):
    return float(text.replace(",", "."))


def parse_benchmarks(text):
    benchmarks = {}
    for raw in text.splitlines():
        match = LINE.match(raw.strip())
        if not match:
            continue
        steps = [(int(size), number(ms)) for size, ms, _ in STEP.findall(match.group(3))]
        if len(steps) >= 2:
            benchmarks[match.group(1)] = {"variable": match.group(2), "steps": steps}
    return benchmarks


def evaluate(benchmark_id, benchmark, threshold):
    steps = benchmark["steps"]
    factors = []
    violations = []
    for (_, previous_ms), (size, current_ms) in zip(steps, steps[1:]):
        if previous_ms < NOISE_FLOOR_MS:
            factors.append((size, None))
            continue
        factor = current_ms / previous_ms
        factors.append((size, factor))
        if factor > threshold and benchmark_id not in INFORMATIVE_ONLY:
            violations.append((size, factor))
    return factors, violations


def verdict(benchmark_id, factors, violations):
    if violations:
        return "SOBRE EL UMBRAL"
    if benchmark_id in INFORMATIVE_ONLY:
        return "INFORMA"
    if all(factor is None for _, factor in factors):
        return "RUIDO"
    return "LINEAL"


def render(benchmarks, threshold, enforced):
    lines = [
        "## Benchmarks de complejidad (E32-H)",
        "",
        "Falla por factor, no por tiempo: cada salto de x10 en el tamaño no debe pasar de x%s en lo que debe ser lineal. "
        "Saltos con base menor a %s ms se informan como ruido. %s" % (
            format(threshold, "g"), format(NOISE_FLOOR_MS, "g"),
            "Modo: **falla**." if enforced else "Modo: **solo informa** (todavía no falla el job)."),
        "",
        "| Benchmark | Variable | Tiempos (ms) | Factores | Veredicto |",
        "|---|---|---|---|---|",
    ]
    violations_by_id = {}
    for benchmark_id in EXPECTED_BENCHMARKS:
        benchmark = benchmarks.get(benchmark_id)
        if benchmark is None:
            lines.append("| %s | - | - | - | NO CORRIÓ |" % benchmark_id)
            continue
        factors, violations = evaluate(benchmark_id, benchmark, threshold)
        if violations:
            violations_by_id[benchmark_id] = violations
        times = " / ".join("%s: %.3f" % (size, ms) for size, ms in benchmark["steps"])
        shown = " / ".join("-" if factor is None else "x%.1f" % factor for _, factor in factors)
        label = verdict(benchmark_id, factors, violations)
        if benchmark_id in INFORMATIVE_ONLY:
            label += " (%s)" % INFORMATIVE_ONLY[benchmark_id]
        lines.append("| %s | %s | %s | %s | %s |" % (benchmark_id, benchmark["variable"], times, shown, label))
    return "\n".join(lines) + "\n", violations_by_id


def is_enforced(enforce_from, today):
    return today >= datetime.date.fromisoformat(enforce_from)


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("log", nargs="?")
    parser.add_argument("--summary-out")
    parser.add_argument("--threshold", type=float, default=DEFAULT_THRESHOLD)
    parser.add_argument("--enforce-from", default=ENFORCE_FROM)
    parser.add_argument("--print-enforced", action="store_true")
    parser.add_argument("--today", default=None)
    args = parser.parse_args(argv)

    today = datetime.date.fromisoformat(args.today) if args.today else datetime.date.today()
    enforced = is_enforced(args.enforce_from, today)
    if args.print_enforced:
        print("true" if enforced else "false")
        return 0
    if not args.log:
        parser.error("log is required")

    with open(args.log, encoding="utf-8", errors="replace") as handle:
        benchmarks = parse_benchmarks(handle.read())
    summary, violations = render(benchmarks, args.threshold, enforced)
    print(summary)
    if args.summary_out:
        with open(args.summary_out, "w", encoding="utf-8") as handle:
            handle.write(summary)

    missing = [benchmark_id for benchmark_id in EXPECTED_BENCHMARKS if benchmark_id not in benchmarks]
    if missing:
        print("::error::Benchmarks que no corrieron: " + ", ".join(missing))
        return 1
    for benchmark_id, found in violations.items():
        worst = max(factor for _, factor in found)
        level = "error" if enforced else "warning"
        print("::%s::Benchmark %s con factor x%.1f (umbral x%s)" % (level, benchmark_id, worst, format(args.threshold, "g")))
    if violations and enforced:
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
