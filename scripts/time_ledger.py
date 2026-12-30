#!/usr/bin/env python3
"""O tempo dos aldeões numa sessão de jogo — Regra 50 (2026-10-02).

Soma o expediente por ofício. A versão 2 mede segundos exatos por estado
(DEC-103/103a). A versão 1 preserva a régua histórica de percentuais arredondados.

Uso:
    python scripts/time_ledger.py [log ...]

Sem argumento, lê ``latest.log`` da instalação de teste
(``%APPDATA%/.minecraft/logs``). Aceita ``.log.gz``.

Na versão 2, a Regra 51 soma ócio, bloqueio produtivo e falhas sobre o tempo
com demanda. Os percentuais apresentados por estado usam o expediente inteiro.
"""

import gzip
import os
import re
import sys
from collections import defaultdict

LINE = re.compile(r"VC_TIME version=(\d+) colony=\w+ window=\d+s(.*)")
WAIT_LINE = re.compile(r"VC_TIME_WAIT version=1 colony=(\w+) window=(\d+)s(.*)")
BLOCKED_LINE = re.compile(r"VC_TIME_BLOCKED version=1 colony=(\w+) window=(\d+)s(.*)")
WAIT_ENTRY = re.compile(r"(\w+)\[s=\d+((?: [^\]=]+=\d+)*)\]")
ENTRY = re.compile(r"(\w+)\[s=(\d+)(?: ([^\]]*))?\]")
LEGACY_STATES = ("work", "walk", "wait", "blocked", "idle", "stranded")
STATES = ("work", "professional_travel", "logistics_travel", "productive_blocked", "idle",
          "navigation_failure", "behavior_failure", "no_demand")
RULE_51_STATES = ("productive_blocked", "idle", "navigation_failure", "behavior_failure")
VERSIONS = (2, 1)

FLOW_LIMIT = 40
STALL_LIMIT = 10
# O tempo perdido que cada ofício pode ter agora e na versão 1.0 (Regra 51, escolha do autor de 30-12).
RULE_51_LIMIT = 30
RULE_51_RELEASE = 20
WAIT_ALERT = 40
WORK_TARGET = 70
PROFESSIONAL_TRAVEL_LIMIT = 15


def release_goal(share):
    """O aviso de quem passa hoje, mas não passaria na 1.0."""
    return [f"META DA 1.0 ({share:.1f}%, limite {RULE_51_RELEASE}%)"] if RULE_51_RELEASE < share <= RULE_51_LIMIT else []


def verdict(profession, pct):
    """As frases da régua histórica (v1), a partir dos percentuais aproximados."""
    idle_share = pct["wait"] + pct["blocked"] + pct["idle"] + pct["stranded"]
    stall_share = pct["blocked"] + pct["stranded"]
    rule_51 = pct["idle"] + pct["blocked"] + pct["stranded"]
    said = []
    if profession != "NONE" and rule_51 > RULE_51_LIMIT:
        said.append(f"REGRA 51 ({rule_51:.0f}% ocioso+bloqueado)")
    if profession != "NONE":
        said += release_goal(rule_51)
    if profession != "NONE" and pct["wait"] > WAIT_ALERT:
        said.append(f"ESPERA ({pct['wait']:.0f}%)")
    if stall_share > STALL_LIMIT:
        said.append(f"TRAVAMENTO ({stall_share:.0f}% bloqueado+encalhado)")
    if idle_share > FLOW_LIMIT:
        said.append(f"FLUXO ({idle_share:.0f}% sem trabalhar)")
    return said


def measured_verdict(row, pct):
    """Avalia a DEC-103/103a com os segundos exatos, antes de arredondar para exibição."""
    said = []
    if row.get("no_demand", 0):
        said.append(f"SEM DEMANDA ({pct['no_demand']:.0f}%)")
    unknown = sorted(row.keys() - {"total", *STATES})
    if unknown:
        said.append("ESTADOS DESCONHECIDOS " + ", ".join(unknown))
    invalid_total = sum(seconds for state, seconds in row.items() if state != "total") != row["total"]
    if invalid_total:
        said.append("SOMA DE ESTADOS DIFERE DO TOTAL")
    if unknown or invalid_total:
        return said

    demand = row["total"] - row.get("no_demand", 0)
    if not demand:
        return said

    rule_51 = sum(row.get(state, 0) for state in RULE_51_STATES)
    work = row.get("work", 0)
    travel = row.get("professional_travel", 0)
    navigation = row.get("navigation_failure", 0)
    if 100 * rule_51 > RULE_51_LIMIT * demand:
        said.append(f"REGRA 51 ({100 * rule_51 / demand:.0f}% ócio+bloqueio+falhas)")
    said += release_goal(100 * rule_51 / demand)
    if 100 * work < WORK_TARGET * demand:
        said.append(f"TRABALHO EFETIVO ({100 * work / demand:.2f}%, meta ≥ {WORK_TARGET}%)")
    if 100 * travel > PROFESSIONAL_TRAVEL_LIMIT * demand:
        said.append(f"DESLOCAMENTO PROFISSIONAL ({100 * travel / demand:.2f}%, limite {PROFESSIONAL_TRAVEL_LIMIT}%)")
    if navigation:
        said.append(f"FALHA DE NAVEGAÇÃO ({navigation} s)")
    return said


def lines(path):
    opener = gzip.open if path.endswith(".gz") else open
    with opener(path, "rt", encoding="utf-8", errors="replace") as handle:
        yield from handle


def collect(text_lines, version=1):
    """Segundos por profissão e estado para uma versão. Regra 270 exclui o sem ofício."""
    seconds = defaultdict(lambda: defaultdict(int))
    windows = 0

    for text in text_lines:
        match = LINE.search(text)
        if not match or int(match.group(1)) != version:
            continue
        windows += 1
        for profession, total, shares in ENTRY.findall(match.group(2)):
            if profession == "NONE":
                continue
            total = int(total)
            seconds[profession]["total"] += total
            for pair in shares.split():
                state, share = pair.split("=")
                value = int(share)
                seconds[profession][state] += total * value / 100 if version == 1 else value

    return seconds, windows


def summarize(version, seconds):
    states = LEGACY_STATES if version == 1 else STATES
    for profession, row in sorted(seconds.items()):
        total = row["total"]
        extra = sorted(row.keys() - {"total", *states})
        pct = {state: 100 * row.get(state, 0) / (total or 1) for state in (*states, *extra)}
        said = verdict(profession, pct) if version == 1 else measured_verdict(row, pct)
        yield profession, total, pct, said


def reports(text_lines):
    """Entrega uma régua por versão, em ordem decrescente."""
    text_lines = list(text_lines)
    for version in VERSIONS:
        seconds, windows = collect(text_lines, version)
        if windows:
            yield version, windows, list(summarize(version, seconds))


def format_summary(profession, total, pct, said):
    states = " ".join(f"{state}={share:.1f}%" for state, share in pct.items())
    return f"{profession} ({total:.0f} s) {states} | " + ("; ".join(said) or "ok")


def collect_waits(text_lines, pattern=WAIT_LINE):
    """Segundos por profissão e motivo: a espera (Regra 339) ou, com BLOCKED_LINE, o bloqueio produtivo (Regra 512)."""
    reasons = defaultdict(lambda: defaultdict(int))

    for text in text_lines:
        match = pattern.search(text)
        if not match:
            continue
        for profession, pairs in WAIT_ENTRY.findall(match.group(3)):
            for pair in pairs.split():
                reason, seconds = pair.rsplit("=", 1)
                reasons[profession][reason] += int(seconds)

    return reasons


def main(paths):
    text = [line for path in paths for line in lines(path)]
    time_reports = list(reports(text))

    if not time_reports:
        print("Nenhuma linha VC_TIME — o JAR é anterior à Regra 50, ou a vila não foi atendida.")
        return 1

    for version, windows, rows in time_reports:
        print(f"VC_TIME v{version} · {windows} janelas")
        for row in rows:
            print(format_summary(*row))

    for title, pattern in (("Espera por motivo (Regra 339)", WAIT_LINE), ("Bloqueio por motivo (Regra 512)", BLOCKED_LINE)):
        waits = collect_waits(text, pattern)
        if not waits:
            continue
        print(f"\n{title}, os 3 mais longos de cada ofício, em segundos:")
        for profession in sorted(waits):
            top = sorted(waits[profession].items(), key=lambda kv: (-kv[1], kv[0]))[:3]
            print(f"  {profession:<12}" + "  ".join(f"{reason}={secs}" for reason, secs in top))

    return 0


if __name__ == "__main__":
    args = sys.argv[1:] or [os.path.join(os.environ.get("APPDATA", ""), ".minecraft", "logs", "latest.log")]
    sys.exit(main(args))
