"""Relatório do diário de ações (logs/villagecolony-actions-*.jsonl) — pedido do autor, 2026-10-08.

Uso:
    python scripts/action_report.py                     # o diário mais novo em %APPDATA%/.minecraft/logs
    python scripts/action_report.py caminho.jsonl [...]

Por profissão: tarefas pegas, terminadas, soltas e canceladas; taxa de conclusão; duração mediana de
uma tarefa terminada; ações concretas (bloco posto, pedra, árvore, peça, colheita, tosquia) por
minuto de jogo; encalhes. Por aldeão: o mesmo, e o que mais o fez soltar a tarefa. E os motivos
de recusa e desistência (TARGET_REJECTED, GAVE_UP, SET_ASIDE, STRANDED), que dizem por que uma
profissão não está trabalhando — M1, a peça central do diagnóstico (2026-10-08).
"""
from __future__ import annotations

import glob
import json
import os
import statistics
import sys
from collections import Counter, defaultdict

TASK_EVENTS = ("TASK_TAKEN", "TASK_STARTED", "TASK_DONE", "TASK_RELEASED", "TASK_CANCELLED")
TASK_STATES = ("AVAILABLE", "RESERVED", "EXECUTING", "COMPLETED", "CANCELLED")
TICKS_PER_MINUTE = 1200
REASON_ACTIONS = ("TARGET_REJECTED", "GAVE_UP", "SET_ASIDE", "STRANDED")
ITEM_ACTIONS = ("CRAFTED", "SMELTED", "SET_ASIDE", "GAVE_UP", "CRAFT_STATUS", "CRAFT_DEPOSIT")
NON_PROGRESS_ACTIONS = {"STATE", "TASK_TRAVEL_STARTED", "CRAFT_STATUS", *REASON_ACTIONS}
TIMED_REASONS = {"NO_OPEN_REQUEST", "DEMAND_WAITING_FOR_WORKER", "DEMAND_ASSIGNED",
                 "PAVING_PENDING", "NO_ACTIVE_PATH_PLAN"}


def newest_journal():
    folder = os.path.join(os.environ.get("APPDATA", ""), ".minecraft", "logs")
    found = sorted(glob.glob(os.path.join(folder, "villagecolony-actions-*.jsonl")))
    return found[-1:] if found else []


def parse(text_lines):
    """As linhas JSON válidas; linha quebrada (servidor caiu no meio) é ignorada."""
    records = []
    for line in text_lines:
        line = line.strip()
        if not line:
            continue
        try:
            records.append(json.loads(line))
        except json.JSONDecodeError:
            continue
    return records


def reason_of(detail):
    """O motivo sem os números que mudam a cada linha (distâncias, tiques)."""
    words = []
    for word in detail.split():
        stripped = word.strip(",.()")
        if stripped and stripped.replace(".", "").replace(",", "").replace("-", "").isdigit():
            word = word.replace(stripped, "N")
        words.append(word)
    return " ".join(words)[:90] or "-"


def summarize(records):
    """{profissão: {...}} e {aldeão: {...}} com as contagens e medianas."""
    by_prof = defaultdict(lambda: {"events": Counter(), "actions": Counter(), "amount": Counter(),
                                   "done_ticks": [], "workers": set(), "reasons": Counter(),
                                   "codes": Counter(), "reason_ticks": Counter()})
    by_worker = defaultdict(lambda: {"prof": "", "events": Counter(), "actions": Counter(),
                                     "released_tasks": Counter(), "open_tasks": {}, "reason_ticks": Counter()})
    first = min((r.get("t", 0) for r in records), default=0)
    last = max((r.get("t", 0) for r in records), default=0)

    for r in records:
        prof, worker, action = r.get("prof", "NONE"), r.get("worker", "?"), r.get("action", "?")
        # Sem ofício do mod fica fora do relatório de profissões (Regra 270).
        if prof in ("NONE", ""):
            continue
        p, w = by_prof[prof], by_worker[worker]
        p["workers"].add(worker)
        # O código único de bloqueio (Regra 112), gravado pelo diário desde a 0.3.93.
        if r.get("code"):
            p["codes"][r["code"]] += 1
        w["prof"] = prof
        if action in TASK_EVENTS:
            p["events"][action] += 1
            w["events"][action] += 1
            if action == "TASK_DONE" and "ticks" in r:
                p["done_ticks"].append(r["ticks"])
            if action == "TASK_RELEASED":
                w["released_tasks"][r.get("task", "?") + " " + r.get("what", "")] += 1
            if action in ("TASK_RELEASED", "TASK_CANCELLED"):
                # Desde a 0.3.24 a soltura traz o motivo; nome de estado é o
                # formato antigo e não diz por quê (AUD-25).
                detail = r.get("detail", "")
                if detail and detail not in TASK_STATES:
                    p["reasons"][action + ": " + reason_of(detail)] += 1
            task_key = (r.get("task", "?"), r.get("what", ""))
            identity = r.get("id") or task_key
            if action in ("TASK_TAKEN", "TASK_STARTED"):
                opened = w["open_tasks"].setdefault(identity, {"task": task_key, "opened": r.get("t", 0),
                                                                "progress": r.get("t", 0)})
                opened["progress"] = r.get("t", 0)
            elif action in ("TASK_DONE", "TASK_RELEASED", "TASK_CANCELLED"):
                w["open_tasks"].pop(identity, None)
        else:
            p["actions"][action] += 1
            p["amount"][action] += r.get("n", 1)
            if action in REASON_ACTIONS:
                p["reasons"][action + ": " + reason_of(r.get("detail", ""))] += 1
            w["actions"][action] += 1
            if action == "STATE":
                fields = r.get("detail", "").split(maxsplit=3)
                if len(fields) >= 3 and fields[0] == "from":
                    state, reason = fields[1:3]
                    if reason in TIMED_REASONS or reason.startswith("HERD_PHASE="):
                        ticks = r.get("ticks", 0)
                        p["reason_ticks"][(state, reason)] += ticks
                        w["reason_ticks"][(state, reason)] += ticks
            zero_craft = action == "CRAFTED" and not r.get("n")
            if action not in NON_PROGRESS_ACTIONS and not zero_craft:
                for identity, opened in w["open_tasks"].items():
                    if not r.get("id") or r["id"] == identity:
                        opened["progress"] = r.get("t", 0)

    for worker in by_worker.values():
        worker["open_tasks"] = [
            {"task": opened["task"], "elapsed": max(0, last - opened["opened"]),
             "without_progress": max(0, last - opened["progress"])}
            for opened in worker["open_tasks"].values()
        ]

    minutes = max(1e-9, (last - first) / TICKS_PER_MINUTE)
    return by_prof, by_worker, minutes


def render(by_prof, by_worker, minutes):
    out = [f"Diário de ações: {minutes:.1f} min de jogo", ""]
    out.append(f"{'profissão':<11} {'aldeões':>7} {'pegas':>6} {'fechadas':>8} {'soltas':>6} "
               f"{'cancel.':>7} {'fechadas %':>10} {'mediana':>8}  ações por minuto")
    out.append("-" * 110)
    for prof in sorted(by_prof):
        p = by_prof[prof]
        taken = p["events"]["TASK_TAKEN"]
        done = p["events"]["TASK_DONE"]
        rate = f"{100 * done / taken:.0f}%" if taken else "-"
        median = f"{statistics.median(p['done_ticks']) / 20:.0f}s" if p["done_ticks"] else "-"
        actions = Counter({key: count for key, count in p["actions"].items() if key not in NON_PROGRESS_ACTIONS})
        acts = ", ".join(f"{a} {p['amount'][a] / minutes:.1f}" for a, _ in actions.most_common(4))
        out.append(f"{prof:<11} {len(p['workers']):>7} {taken:>6} {done:>8} "
                   f"{p['events']['TASK_RELEASED']:>6} {p['events']['TASK_CANCELLED']:>7} "
                   f"{rate:>10} {median:>8}  {acts}")
    out.append("")
    out.append("Por aldeão (mais tarefas soltas primeiro):")
    ranked = sorted(by_worker.items(), key=lambda kv: -kv[1]["events"]["TASK_RELEASED"])
    for worker, w in ranked:
        why = ", ".join(f"{k} ×{v}" for k, v in w["released_tasks"].most_common(2))
        acts = ", ".join(f"{k} {v}" for k, v in w["actions"].most_common(3))
        opened = ", ".join(
            f"{task['task'][0]} {task['task'][1]}: {task['elapsed'] / 20:.0f}s, sem progresso "
            f"{task['without_progress'] / 20:.0f}s" for task in w["open_tasks"])
        out.append(f"  {worker} {w['prof']:<10} fechadas {w['events']['TASK_DONE']:>3}, "
                   f"soltas {w['events']['TASK_RELEASED']:>3}  {acts}{'  | soltou: ' + why if why else ''}"
                   f"{'  | aberta: ' + opened if opened else ''}")
        if w["reason_ticks"]:
            timing = ", ".join(f"{state} {reason} {ticks / 20:.1f}s"
                               for (state, reason), ticks in w["reason_ticks"].most_common(3))
            out.append(f"    tempo observado: {timing}")
    reasons = [(prof, r, n) for prof in sorted(by_prof) for r, n in by_prof[prof]["reasons"].most_common(5)]
    if reasons:
        out.append("")
        out.append("Motivos de recusa, desistência e cancelamento (os mais frequentes por profissão):")
        for prof, reason, n in reasons:
            out.append(f"  {prof:<10} {n:>4}× {reason}")
    codes = [(prof, code, n) for prof in sorted(by_prof) for code, n in by_prof[prof]["codes"].most_common()]
    if codes:
        out.append("")
        out.append("Por código de bloqueio (Regra 112):")
        for prof, code, n in codes:
            out.append(f"  {prof:<10} {n:>4}× {code}")
    durations = [(prof, state, reason, ticks) for prof in sorted(by_prof)
                 for (state, reason), ticks in by_prof[prof]["reason_ticks"].most_common()]
    if durations:
        out.extend(("", "Tempo observado por fase ou motivo:"))
        for prof, state, reason, ticks in durations:
            out.append(f"  {prof:<14} {state:<8} {ticks / 20:>6.1f}s  {reason}")
    return "\n".join(out)


def by_item(records):
    """Regra 344, telemetria T4: por item, quanto saiu da bancada e da fornalha, e cada desfecho com o motivo."""
    items = defaultdict(lambda: {"made": 0, "delivered": 0, "outcomes": Counter(), "statuses": Counter()})
    for record in records:
        action = record.get("action")
        if action not in ITEM_ACTIONS:
            continue
        row = items[(record.get("what") or "?").lower()]
        if action == "CRAFT_DEPOSIT":
            row["delivered"] += record.get("n", 0) or 0
            continue
        if action == "CRAFT_STATUS":
            row["statuses"][record.get("detail", "").partition(" ")[0] or "?"] += 1
            continue
        if action in ("CRAFTED", "SMELTED"):
            row["made"] += record.get("n", 0) or 0
        row["outcomes"][action + ": " + reason_of(record.get("detail", ""))] += 1
    return items


def render_items(items, limit=15):
    """Os itens com mais desfechos, e os 3 motivos de cada um."""
    if not items:
        return ""
    out = ["", "Por item (Regra 344): produção, depósitos da bancada e desfechos:"]
    ordered = sorted(items.items(), key=lambda kv: -max(kv[1]["delivered"], sum(kv[1]["outcomes"].values()),
                                                        sum(kv[1]["statuses"].values())))
    for item, row in ordered[:limit]:
        statuses = ", ".join(f"{status} ×{n}" for status, n in row["statuses"].most_common())
        delivered = str(row["delivered"]) if row["delivered"] or row["statuses"] else "—"
        out.append(f"  {item:<28} produção {row['made']:>5}, depositadas {delivered:>5}"
                   f"{'  | ' + statuses if statuses else ''}")
        for outcome, n in row["outcomes"].most_common(3):
            out.append(f"      {n:>4}× {outcome}")
    return chr(10).join(out)


def main(argv):
    paths = argv[1:] or newest_journal()
    if not paths:
        print("Nenhum diário encontrado (logs/villagecolony-actions-*.jsonl).")
        return 1
    records = []
    for path in paths:
        with open(path, encoding="utf-8") as handle:
            records.extend(parse(handle))
    print(render(*summarize(records)))
    print(render_items(by_item(records)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
