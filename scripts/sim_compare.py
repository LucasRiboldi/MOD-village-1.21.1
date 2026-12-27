"""Compara lado a lado as simulações de ``biome_sim.py``: ofícios, ruas, obras, colheita e picos por tique.

    python scripts/sim_compare.py <título> <pasta do relatório>...

Cada pasta é a de um alvo, com ``time_ledger.txt``, ``signals.txt``, ``latest.log`` e o diário de ações.
Uma rodada só não prova piora: o sorteio muda muito. Rode o mesmo código duas ou três vezes antes de concluir.
"""

import collections
import glob
import json
import os
import re
import sys

COST = ("RoadGraphRefresh", "ColonyCycle", "StrandedEscape", "GradeWork", "PathTrim", "GroundKeeper")
SIGNALS = ("aldeões", "obra planejada", "obra concluída", "encalhado", "teleporte pela cama",
           "peça surgida (G2)", "obra travada (G2)")


def read(folder, name):
    with open(os.path.join(folder, name), encoding="utf-8", errors="replace") as text:
        return text.read()


def trades(folder, out):
    """trabalho/andando/perdido/sem pedido, em % do expediente."""
    for m in re.finditer(r"^([A-Z]+) \((\d+) s\) (.*)$", read(folder, "time_ledger.txt"), re.M):
        v = {k: float(x) for k, x in re.findall(r"(\w+)=([\d.]+)%", m.group(3))}
        if "work" in v:
            lost = v["productive_blocked"] + v["idle"] + v["navigation_failure"] + v["behavior_failure"]
            out[m.group(1)] = "%.0f/%.0f/%.0f/%.0f" % (v["work"], v["professional_travel"], lost, v["no_demand"])


def journal(folder):
    done = collections.Counter()
    for name in glob.glob(os.path.join(folder, "villagecolony-actions-*.jsonl")):
        with open(name, encoding="utf-8") as lines:
            for line in lines:
                if line.strip():
                    row = json.loads(line)
                    done[row["action"]] += row.get("n") or 1
    return done


def costs(log, out):
    peak, total = collections.defaultdict(float), collections.Counter()
    for m in re.finditer(r"VC_COST_TICK version=1 (.*)$", log, re.M):
        for name, spent, worst, _ in re.findall(r"(\w+)=(\d+):(\d+):(\d+)", m.group(1)):
            peak[name] = max(peak[name], int(worst) / 1000)
            total[name] += int(spent)
    for name in COST:
        out["pico ms " + name] = "%.0f (soma %.1fs)" % (peak[name], total[name] / 1e6)
    out["outros picos >30"] = " ".join("%s=%.0f" % (n, v) for n, v in sorted(peak.items(), key=lambda z: -z[1])
                                       if v > 30 and n not in COST)


def load(folder):
    out, log = {}, read(folder, "latest.log")
    trades(folder, out)
    for key in ("keepers", "toPave", "offLine", "paved", "trimmed", "levelled"):
        out["  " + key] = " ".join(re.findall(r"VC_KEEPER version=1 .*?\b" + key + r"=(\d+)", log))
    signals = read(folder, "signals.txt")
    for key in SIGNALS:
        m = re.search("^" + re.escape(key) + r": (.*)$", signals, re.M)
        out[key] = m.group(1) if m else "-"
    out["contratados"] = str(log.count("VC_HIRED "))
    out["cama perdida"] = str(log.count("VC_BED_LOST "))
    out["lã branca surgida"] = str(sum(int(n) for item, n in re.findall(
        r"VC_SUPPLY version=1 exception=\S+ .*?item=(.*?) count=(\d+)", log) if "white_wool" in item.lower()))
    done = journal(folder)
    out["lã tosquiada"], out["colhido"] = str(done["SHEARED"]), str(done["HARVESTED"])
    costs(log, out)
    return out


def main(args):
    if len(args) < 2:
        print(__doc__)
        return 2
    runs = [load(folder) for folder in args[1:]]
    print("==", args[0], "(trabalho/andando/perdido/sem pedido)")
    for key in dict.fromkeys(k for run in runs for k in run):
        print("%-24s" % key, " | ".join("%-30s" % run.get(key, "-") for run in runs))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
