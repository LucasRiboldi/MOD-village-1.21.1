#!/usr/bin/env python3
"""O registro de comida da vila — Regra 787 (ADR-110).

Lê as linhas ``VC_FOOD`` do log ou os arquivos ``villagecolony/food/*.jsonl`` do mundo e diz, por item, quanto foi colhido,
cozinhado, comido, trazido e quanto apareceu; o tempo que o Fazendeiro leva em cada prato; e o que faltou, para qual prato e
por quê, do mais frequente ao menos.

Uso:
    python scripts/food_report.py [log ou pasta do mundo ...]

Sem argumento, lê ``latest.log`` da instalação de teste (``%APPDATA%/.minecraft/logs``). Aceita ``.log.gz``.
"""

import glob
import gzip
import json
import os
import re
import sys

LINE = re.compile(r'VC_FOOD version=1 colony=(\w+) day=(-?\d+) kind=(\w+) item=(\S+) times=(\d+) amount=(\d+) ticks=(\d+)'
                  r' detail="([^"]*)"')
KINDS = ["HARVESTED", "COOKED", "EATEN", "ARRIVED", "APPEARED"]
TITLES = ["colhido", "feito", "comido", "chegou", "apareceu"]
#: Um segundo do jogo tem vinte tiques.
SECOND = 20


def from_log(text_lines):
    """Os fatos das linhas do log."""
    for match in filter(None, map(LINE.search, text_lines)):
        colony, day, kind, item, times, amount, ticks, detail = match.groups()
        yield {"colony": colony, "day": int(day), "kind": kind, "item": item, "times": int(times), "amount": int(amount),
               "ticks": int(ticks), "detail": detail}


def from_world(world):
    """Os fatos gravados no mundo, na ordem dos dias."""
    for path in sorted(glob.glob(os.path.join(world, "villagecolony", "food", "*.jsonl"))):
        with open(path, encoding="utf-8") as handle:
            for text in filter(str.strip, handle):
                record = json.loads(text)
                for fact in record["facts"]:
                    yield {"colony": record["colony"], "day": record["day"], **fact}


def summarize(facts):
    """Por colônia: os dias, a soma de cada item por fato, o tempo dos pratos e o que faltou."""
    colonies = {}
    for fact in facts:
        colony = colonies.setdefault(fact["colony"], {"days": set(), "items": {}, "cooking": {}, "missing": {}})
        colony["days"].add(fact["day"])
        if fact["kind"] == "MISSING":
            row = colony["missing"].setdefault((fact["item"], fact["detail"]), [0, 0])
            row[0] += fact["times"]
            row[1] += fact["amount"]
            continue
        amounts = colony["items"].setdefault(fact["item"], {})
        amounts[fact["kind"]] = amounts.get(fact["kind"], 0) + fact["amount"]
        if fact["kind"] == "COOKED" and fact["ticks"]:
            row = colony["cooking"].setdefault(fact["item"], [0, 0, 0])
            row[0] += fact["times"]
            row[1] += fact["amount"]
            row[2] += fact["ticks"]
    return colonies


def render(colonies):
    """O texto do relatório."""
    if not colonies:
        return "Sem registro de comida (VC_FOOD, a partir da 0.4.346)."
    out = []
    for name, colony in sorted(colonies.items()):
        out.append(f"Colônia {name} · {len(colony['days'])} dia(s) com registro")
        out.append(f"  {'item':<18}" + "".join(f"{title:>10}" for title in TITLES))
        for item, amounts in sorted(colony["items"].items(), key=lambda entry: -sum(entry[1].values())):
            out.append(f"  {item:<18}" + "".join(f"{amounts.get(kind, 0):>10}" for kind in KINDS))
        total = sum(row[2] for row in colony["cooking"].values())
        if total:
            out.append(f"  Tempo na cozinha: {total / SECOND:.0f} s")
            for item, (times, amount, ticks) in sorted(colony["cooking"].items(), key=lambda entry: -entry[1][2]):
                out.append(f"    {item}: {times} preparo(s), {amount} feito(s), {ticks / SECOND / times:.1f} s cada")
        if colony["missing"]:
            out.append("  O que faltou:")
            for (item, detail), (times, amount) in sorted(colony["missing"].items(), key=lambda entry: -entry[1][0]):
                out.append(f"    {item}: {times} vez(es), {amount} ao todo — {detail}")
    return "\n".join(out)


def read(path):
    if os.path.isdir(path):
        yield from from_world(path)
        return
    opener = gzip.open if path.endswith(".gz") else open
    with opener(path, "rt", encoding="utf-8", errors="replace") as handle:
        yield from from_log(handle)


def main(argv):
    paths = argv[1:] or [os.path.join(os.environ.get("APPDATA", ""), ".minecraft", "logs", "latest.log")]
    print(render(summarize(fact for path in paths for fact in read(path))))
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main(sys.argv))
