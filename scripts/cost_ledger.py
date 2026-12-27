#!/usr/bin/env python3
"""O custo do ciclo da colônia por fase — ADR-035 §5 (2026-10-06).

Lê as linhas ``VC_COST`` do log (``CycleCost.sample``, uma a cada 10 ciclos) e
diz, por faixa de número de colônias, a média, o p95 e o máximo de cada fase
em milissegundos. É a medida que precede qualquer otimização: a fase com o
maior p95 é por onde começar, e a diferença entre as faixas diz o que cresce
com as colônias.

O grafo de ruas roda fora do ciclo e tem a linha própria, ``VC_COST_ROADS``
(uma por montagem, Regra 517): tempo da montagem, ligações traçadas e a vez
que a montagem tinha. Desde a Regra 772 a montagem sai em pedaços: ``worst_ms``
é o maior deles, que é o que o jogador sente.

O que o mod faz a cada tique, fora do ciclo, sai na ``VC_COST_TICK`` (Regra
740, ``WorkCost``, uma a cada 6.000 tiques): por trabalho, o tempo total, a vez
mais cara e quantas vezes rodou. Aqui vira milissegundos por tique,
microssegundos por aldeão e o pico, que é a travadinha. As partes de um
trabalho (``StrandedEscape_lots``) saem abaixo e não somam de novo.

Uso:
    python scripts/cost_ledger.py [log ...]

Sem argumento, lê ``latest.log`` da instalação de teste
(``%APPDATA%/.minecraft/logs``). Aceita ``.log.gz``.
"""

import gzip
import os
import re
import sys
from collections import defaultdict

LINE = re.compile(r"VC_COST version=1 colonies=(\d+)((?: \w+_us=\d+)+)")
FIELD = re.compile(r"(\w+)_us=(\d+)")
PHASES = ("detect", "lifecycle", "population", "chests", "planner", "assign", "workers", "other", "total")
ROADS = re.compile(r"VC_COST_ROADS version=1 colony=\S+ build_us=(\d+) routed=(\d+) budget=(\d+) queued=(\d+)"
                   r"(?:.*? slices=(\d+) worst_us=(\d+))?")
TICKS = re.compile(r"VC_COST_TICK version=1 ticks=(\d+) workers=(\d+)((?: \w+=\d+:\d+:\d+)*)")
WORK = re.compile(r"(\w+)=(\d+):(\d+):(\d+)")
MOST_WORKS = 15
BANDS = ((1, 1, "1 colônia"), (2, 3, "2-3 colônias"), (4, 10**9, "4+ colônias"))


def lines(path):
    opener = gzip.open if path.endswith(".gz") else open
    with opener(path, "rt", encoding="utf-8", errors="replace") as handle:
        yield from handle


def parse(text_lines):
    """Cada amostra vira (colônias, {fase: microssegundos})."""
    samples = []
    for text in text_lines:
        match = LINE.search(text)
        if match:
            phases = {name: int(value) for name, value in FIELD.findall(match.group(2))}
            samples.append((int(match.group(1)), phases))
    return samples


def parse_roads(text_lines):
    """Cada montagem do grafo vira {build_ms, routed, budget, queued, slices, worst_ms}; a de antes da Regra 772 é um pedaço só."""
    builds = []
    for text in text_lines:
        match = ROADS.search(text)
        if match:
            build_us, routed, budget, queued = (int(value) for value in match.groups()[:4])
            slices, worst_us = (int(value) for value in match.groups()[4:]) if match.group(5) else (1, build_us)
            builds.append({"build_ms": build_us / 1000, "routed": routed, "budget": budget, "queued": queued,
                           "slices": slices, "worst_ms": worst_us / 1000})
    return builds


def summarize_roads(builds):
    """{campo: (média, p95, máximo)} das montagens do grafo."""
    return {
        field: (sum(b[field] for b in builds) / len(builds), percentile([b[field] for b in builds], 0.95),
                max(b[field] for b in builds))
        for field in ("build_ms", "worst_ms", "slices", "routed", "budget", "queued")
    }


def parse_ticks(text_lines):
    """Cada janela vira (tiques, aldeões, {trabalho: (total, maior, vezes)}), em microssegundos."""
    windows = []
    for text in text_lines:
        match = TICKS.search(text)
        if match:
            works = {name: (int(total), int(most), int(times)) for name, total, most, times in WORK.findall(match.group(3))}
            windows.append((int(match.group(1)), int(match.group(2)), works))
    return windows


def summarize_ticks(windows):
    """(linhas por trabalho, do mais caro ao mais barato; aldeões na média das janelas)."""
    ticks = sum(window[0] for window in windows)
    workers = sum(window[1] for window in windows) / len(windows) if windows else 0
    totals = defaultdict(lambda: [0, 0, 0])
    for _, _, works in windows:
        for name, (total, most, times) in works.items():
            totals[name][0] += total
            totals[name][1] = max(totals[name][1], most)
            totals[name][2] += times
    rows = [{"work": name, "ms_per_tick": total / ticks / 1000, "us_per_worker": total / ticks / workers if workers else 0,
             "peak_ms": most / 1000, "times": times} for name, (total, most, times) in totals.items() if ticks]
    return sorted(rows, key=lambda row: -row["ms_per_tick"]), workers


def whole_works(rows):
    """Só os trabalhos inteiros: a parte (``Trabalho_parte``, Regra 772) já está na conta do trabalho dela."""
    return [row for row in rows if "_" not in row["work"]]


def parts_of(rows):
    """{trabalho: [partes dele, da mais cara à mais barata]}."""
    parts = defaultdict(list)
    for row in rows:
        if "_" in row["work"]:
            parts[row["work"].split("_")[0]].append(row)
    return dict(parts)


def print_ticks(windows):
    every, workers = summarize_ticks(windows)
    rows = whole_works(every)
    total = sum(row["ms_per_tick"] for row in rows)
    print(f"\nTrabalho do mod a cada tique — {len(windows)} janelas, {workers:.0f} aldeões, {total:.2f} ms por tique (o tique tem 50)")
    print(f"  {'trabalho':<26} {'ms/tique':>9} {'µs/aldeão':>10} {'pico ms':>9} {'vezes':>8}")
    for row in rows[:MOST_WORKS]:
        print(f"  {row['work']:<26} {row['ms_per_tick']:9.3f} {row['us_per_worker']:10.1f} {row['peak_ms']:9.1f} {row['times']:8d}")
    peaks = sorted(rows, key=lambda row: -row["peak_ms"])[:5]
    for work, parts in parts_of(every).items():
        print(f"  partes de {work}: " + ", ".join(
            f"{row['work'].split('_', 1)[1]} {row['ms_per_tick']:.3f} (pico {row['peak_ms']:.0f} ms)" for row in parts[:4]))
    print("  maiores picos: " + ", ".join(f"{row['work']} {row['peak_ms']:.0f} ms" for row in peaks))


def band_of(colonies):
    for low, high, label in BANDS:
        if low <= colonies <= high:
            return label
    return None


def percentile(values, fraction):
    ordered = sorted(values)
    index = min(len(ordered) - 1, max(0, round(fraction * (len(ordered) - 1))))
    return ordered[index]


def summarize(samples):
    """{faixa: {fase: (média, p95, máximo)}} em milissegundos, mais a contagem."""
    grouped = defaultdict(lambda: defaultdict(list))
    counts = defaultdict(int)
    for colonies, phases in samples:
        band = band_of(colonies)
        if band is None:
            continue
        counts[band] += 1
        for phase in PHASES:
            grouped[band][phase].append(phases.get(phase, 0) / 1000)
    result = {}
    for band, phases in grouped.items():
        result[band] = {
            phase: (sum(values) / len(values), percentile(values, 0.95), max(values))
            for phase, values in phases.items()
        }
    return result, counts


def main(paths):
    samples = []
    builds = []
    windows = []
    for path in paths:
        text = list(lines(path))
        samples.extend(parse(text))
        builds.extend(parse_roads(text))
        windows.extend(parse_ticks(text))

    if windows:
        print_ticks(windows)

    if builds:
        print(f"\nGrafo de ruas — {len(builds)} montagens (média / p95 / máximo)")
        for field, (mean, p95, peak) in summarize_roads(builds).items():
            print(f"  {field:<11} {mean:8.2f} {p95:8.2f} {peak:8.2f}")

    if not samples:
        print("Nenhuma linha VC_COST — o JAR é anterior à ADR-035, ou nenhum ciclo rodou 10 vezes.")
        return 1

    result, counts = summarize(samples)
    for _, _, band in BANDS:
        if band not in result:
            continue
        print(f"\n{band} — {counts[band]} amostras (ms: média / p95 / máximo)")
        ranked = sorted((p for p in PHASES if p != "total"), key=lambda p: -result[band][p][1])
        for phase in ranked + ["total"]:
            mean, p95, peak = result[band][phase]
            print(f"  {phase:<11} {mean:8.2f} {p95:8.2f} {peak:8.2f}")
    return 0


if __name__ == "__main__":
    default = os.path.join(os.environ.get("APPDATA", ""), ".minecraft", "logs", "latest.log")
    sys.exit(main(sys.argv[1:] or [default]))
