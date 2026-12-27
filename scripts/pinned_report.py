"""Quem ficou preso no mesmo canto (até 2 blocos), querendo andar, por 2.000 tiques ou mais.

Lê o diário de ações (``villagecolony-actions-*.jsonl``) de cada pasta de relatório da simulação ou de um jogo.

    python scripts/pinned_report.py run/biome-sim/reports/fixed-taiga run/biome-sim/reports/savanna
"""

import collections
import glob
import json
import os
import sys

WALKING = ("walk", "blocked", "stranded")
SAME_SPOT = 2
LONG = 2000


def load(folder):
    """As mudanças de estado com posição, por trabalhador, em ordem de tempo."""
    workers = collections.defaultdict(list)
    for name in glob.glob(os.path.join(folder, "villagecolony-actions-*.jsonl")):
        with open(name, encoding="utf-8") as lines:
            for line in lines:
                if '"STATE"' in line:
                    row = json.loads(line)
                    if row.get("x") is not None:
                        workers[row.get("workerId") or row["worker"]].append(row)
    for rows in workers.values():
        rows.sort(key=lambda row: row["t"])
    return workers


def episodes(rows):
    """``(tiques, ofício, posição, início)`` de cada vez que ele quis andar e ficou no mesmo canto."""
    found, i = [], 0
    while i < len(rows):
        start, j = rows[i], i
        if start["what"] in WALKING:
            while (j + 1 < len(rows) and rows[j + 1]["what"] in WALKING
                   and max(abs(rows[j + 1][k] - start[k]) for k in "xyz") <= SAME_SPOT):
                j += 1
            end = rows[min(j + 1, len(rows) - 1)]["t"]
            if j > i and end - start["t"] >= LONG:
                found.append((end - start["t"], start["prof"], (start["x"], start["y"], start["z"]), start["t"]))
        i = j + 1
    return found


def main(folders):
    if not folders:
        print(__doc__)
        return 2
    for folder in folders:
        found = sorted((e for rows in load(folder).values() for e in episodes(rows)), reverse=True)
        print(f"{folder}: {len(found)} episódios, {sum(e[0] for e in found)} tiques")
        for ticks, prof, at, start in found[:6]:
            print(f"  {ticks:6} tiques  {prof:14} em {at}, desde o tique {start}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
