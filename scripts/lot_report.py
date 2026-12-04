"""O diário dos lotes (Regra 407, ADR-067): cada lote que uma busca testou, por que foi recusado e a lista de problemas.

Responde a três perguntas do autor: por que os lotes perto da vila foram recusados (local, tamanho, bloco, motivo),
de onde cada busca partiu, e quais problemas corrigir primeiro.

Uso: python scripts/lot_report.py [arquivo .jsonl] [--log latest.log]
     (sem argumento, o diário mais novo de %APPDATA%/.minecraft/logs)
"""
import argparse
import collections
import glob
import json
import math
import os
import re
import sys

LOGS = os.path.join(os.environ.get("APPDATA", ""), ".minecraft", "logs")

# Faixas de distância do lote ao centro da vila, em blocos.
BANDS = ((0, 16), (16, 32), (32, 64), (64, 10_000))

# Até onde um lote conta como "perto do centro" na lista de problemas.
NEAR = 32

# Quantas recusas perto do centro, por motivo, viram um problema da lista.
PROBLEM_MIN = 5

STATE = re.compile(r'VC_STATE (\{.*\})')


def latest(folder=LOGS):
    files = glob.glob(os.path.join(folder, "villagecolony-lots-*.jsonl"))
    return max(files, key=os.path.getmtime) if files else None


def load(path):
    with open(path, encoding="utf-8") as handle:
        return [row for row in (json.loads(line) for line in handle if line.strip()) if "outcome" in row]


def centers(log_lines):
    """O centro de cada colônia pela linha VC_STATE do log: {colônia de 8 letras: (x, z)}."""
    found = {}
    for line in log_lines:
        match = STATE.search(line)
        if not match:
            continue
        try:
            state = json.loads(match.group(1))
        except ValueError:
            continue
        found[state.get("colony", "")[:8]] = (state["x"], state["z"])
    return found


def middle(row):
    return row["lot"][0] + row["size"][0] / 2, row["lot"][1] + row["size"][2] / 2


def distance(row, center):
    x, z = middle(row)
    return math.hypot(x - center[0], z - center[1])


def band_of(dist):
    for low, high in BANDS:
        if low <= dist < high:
            return f"{low}-{high if high < 10_000 else '+'}"
    return "?"


def summarize(rows, known_centers):
    """Contas por desfecho, busca, faixa e bloco; as recusas mais perto do centro; os problemas."""
    for row in rows:
        center = known_centers.get(row["colony"])
        if center is None:
            # Sem VC_STATE: a partida da busca da vila é o centro.
            center = next((tuple(r["from"]) for r in rows
                           if r["colony"] == row["colony"] and r["search"].startswith("VILLAGE")), tuple(row["from"]))
            known_centers[row["colony"]] = center
        row["dist"] = distance(row, center)

    refused = [row for row in rows if row["outcome"] != "ACCEPTED"]
    accepted = [row for row in rows if row["outcome"] == "ACCEPTED"]
    by_reason_band = collections.defaultdict(collections.Counter)
    blocks = collections.defaultdict(collections.Counter)
    details = collections.defaultdict(collections.Counter)
    for row in refused:
        by_reason_band[row["outcome"]][band_of(row["dist"])] += 1
        blocks[row["outcome"]][row["block"]] += 1
        details[row["outcome"]][re.sub(r"-?\d+", "N", row.get("detail", ""))] += 1

    searches = collections.defaultdict(lambda: {"tested": 0, "accepted": 0, "from": collections.Counter()})
    for row in rows:
        entry = searches[row["search"]]
        entry["tested"] += 1
        entry["accepted"] += row["outcome"] == "ACCEPTED"
        entry["from"][tuple(row["from"])] += 1

    near = sorted((row for row in refused if row["dist"] < NEAR), key=lambda row: row["dist"])
    problems = []
    for reason, count in collections.Counter(row["outcome"] for row in near).most_common():
        if count < PROBLEM_MIN:
            continue
        block = blocks[reason].most_common(1)[0][0]
        detail = details[reason].most_common(1)[0][0]
        problems.append(f"{count} lotes a até {NEAR} blocos do centro recusados por {reason}; "
                        f"bloco mais comum {block}" + (f"; detalhe mais comum \"{detail}\"" if detail else ""))
    if rows and not accepted:
        problems.append(f"nenhum lote aceito em {len(rows)} testados")

    return {
        "total": len(rows),
        "accepted": sorted(accepted, key=lambda row: row["dist"]),
        "outcomes": collections.Counter(row["outcome"] for row in rows),
        "by_reason_band": by_reason_band,
        "blocks": blocks,
        "searches": dict(searches),
        "near": near,
        "problems": problems,
    }


def row_text(row):
    detail = row.get("detail", "")
    return (f"{row['dist']:5.0f}  lote {row['lot'][0]},{row['lot'][1]}  {row['size'][0]}x{row['size'][2]}  "
            f"{row['search']:<15} {row['outcome']:<18} coluna {row['at'][0]},{row['at'][1]},{row['at'][2]}  "
            f"{row['block'].replace('minecraft:', '')}" + (f"  ({detail})" if detail else ""))


def lines(summary, limit=20):
    out = [f"Lotes testados (Regra 407): {summary['total']}, aceitos {len(summary['accepted'])}", ""]
    out.append("Problemas, do mais grave ao menos:")
    out += [f"  {n}. {text}" for n, text in enumerate(summary["problems"], start=1)] or ["  nenhum"]
    out.append("")
    out.append("De onde cada busca partiu:")
    for search, entry in sorted(summary["searches"].items(), key=lambda item: -item[1]["tested"]):
        origins = ", ".join(f"{x},{z}" for (x, z), _ in entry["from"].most_common(3))
        out.append(f"  {search:<15} testados {entry['tested']:6d}  aceitos {entry['accepted']:4d}  partida {origins}")
    out.append("")
    bands = [f"{low}-{high if high < 10_000 else '+'}" for low, high in BANDS]
    out.append("Recusas por motivo e distância do centro:")
    out.append(f"  {'motivo':<20}" + "".join(f"{band:>8}" for band in bands) + "   blocos mais comuns")
    for reason, counter in sorted(summary["by_reason_band"].items(), key=lambda item: -sum(item[1].values())):
        common = ", ".join(f"{block.replace('minecraft:', '')} {count}"
                           for block, count in summary["blocks"][reason].most_common(3))
        out.append(f"  {reason:<20}" + "".join(f"{counter.get(band, 0):>8}" for band in bands) + f"   {common}")
    out.append("")
    out.append(f"Recusas mais perto do centro (dist, lote, tamanho, busca, motivo, coluna, bloco):")
    out += ["  " + row_text(row) for row in summary["near"][:limit]] or ["  nenhuma"]
    out.append("")
    out.append("Aceitos mais perto do centro:")
    out += ["  " + row_text(row) for row in summary["accepted"][:5]] or ["  nenhum"]
    return out


def report(path, log_lines):
    return lines(summarize(load(path), centers(log_lines)))


def main(argv):
    parser = argparse.ArgumentParser(description="O diário dos lotes (Regra 407).")
    parser.add_argument("journal", nargs="?", default=None)
    parser.add_argument("--log", default=os.path.join(LOGS, "latest.log"))
    args = parser.parse_args(argv[1:])
    path = args.journal or latest()
    if not path:
        print("nenhum diário de lotes achado (villagecolony-lots-*.jsonl)")
        return 0
    log_lines = []
    if os.path.exists(args.log):
        with open(args.log, encoding="utf-8", errors="replace") as handle:
            log_lines = handle.readlines()
    print("\n".join(report(path, log_lines)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
