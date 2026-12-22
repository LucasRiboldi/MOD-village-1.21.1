"""Exporta expediente, ações, tarefas e moradores de saves de um playtest."""

import argparse
import csv
import gzip
import hashlib
import json
import re
import statistics
import uuid
from collections import Counter, defaultdict
from datetime import datetime
from pathlib import Path

from action_report import REASON_ACTIONS, TASK_EVENTS, reason_of
from save_read import parse_nbt
from time_ledger import RULE_51_STATES, STATES, collect, lines


PROFESSIONS = (
    "BUILDER", "CARPENTER", "FARMER", "GROUNDSKEEPER", "LUMBERJACK",
    "MASON", "MINER", "SHEPHERD", "SMELTER",
)
TIME_ROW = re.compile(r"VC_TIME version=2 colony=([a-f0-9]{8}) window=(\d+)s .+")
SNAPSHOT_COLONY = re.compile(r", colônia ([a-f0-9]{8})-")
LOG_EVENT = re.compile(r"(?P<event>VC_\w+) .*?\bcolony=(?P<colony>[a-f0-9]{8})\b")
ACTOR = re.compile(r"\b(?:worker|villager)=([a-f0-9]{8})(?:-[a-f0-9-]{27})?\b")
ATTRIBUTED_EVENTS = {"VC_BED_LOST", "VC_HIRED", "VC_STUCK"}
FULL_WINDOW_SECONDS = 300


def read_nbt(path):
    return parse_nbt(gzip.decompress(path.read_bytes()))


def uuid_of(words):
    return str(uuid.UUID(bytes=b"".join(word.to_bytes(4, "big", signed=True) for word in words)))


def json_rows(path):
    with path.open(encoding="utf-8") as stream:
        for number, line in enumerate(stream, 1):
            if line.strip():
                try:
                    yield number, json.loads(line)
                except json.JSONDecodeError as exc:
                    raise ValueError(f"{path}:{number}: linha JSON inválida") from exc


def write_rows(path, rows):
    if not rows:
        return
    fields = list(dict.fromkeys(field for row in rows for field in row))
    with path.open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=fields)
        writer.writeheader()
        writer.writerows(rows)


def percent(part, total):
    return round(100 * part / total, 2) if total else None


def code_counts(counts):
    return json.dumps(dict(counts.most_common()), ensure_ascii=False)


def state_ticks(rows):
    durations = Counter()
    for row in rows:
        if row["action"] == "STATE" and row.get("ticks", 0) > 0:
            detail = row.get("detail", "").split()
            if len(detail) >= 2 and detail[0] == "from":
                durations[detail[1]] += row["ticks"]
    return {state: round(ticks / 20, 2) for state, ticks in sorted(durations.items())}


def task_counts(rows):
    events = Counter(row["action"] for row in rows)
    return {name.lower(): events[name] if rows else None for name in TASK_EVENTS}


def task_durations(rows):
    opened = {}
    durations = defaultdict(list)
    for row in rows:
        action = row["action"]
        if action == "TASK_STARTED" and row.get("task") == "CRAFT_WOOD_MATERIAL" and "ticks" in row:
            durations["TASK_READY_TO_START"].append(row["ticks"] / 20)
        if action not in TASK_EVENTS or not row.get("id") or not row.get("worker"):
            continue
        key = (row["colony"], row["worker"], row["id"])
        if action == "TASK_TAKEN":
            opened[key] = row["t"]
        elif action in ("TASK_DONE", "TASK_RELEASED", "TASK_CANCELLED"):
            start = opened.pop(key, None)
            if start is not None and row["t"] >= start:
                durations[action].append((row["t"] - start) / 20)
    return {
        f"{name.lower()}_{metric}": value
        for name in ("TASK_DONE", "TASK_RELEASED", "TASK_READY_TO_START")
        for samples in [durations[name]]
        for metric, value in (("pares", len(samples) if rows else None),
                              ("mediana_s", statistics.median(samples) if samples else None))
    }


def export(args):
    args.out.mkdir(parents=True, exist_ok=False)
    sources, saved_journals = {}, {}
    saves, colonies, final_workers, biomes, snapshots, analytics = {}, {}, {}, {}, {}, []

    def register(path):
        path = path.resolve()
        label = path.relative_to(args.instance).as_posix() if path.is_relative_to(args.instance) else str(path)
        if label not in sources:
            with path.open("rb") as stream:
                sources[label] = hashlib.file_digest(stream, "sha256").hexdigest()
        return label

    def associate(colony, save):
        if colonies.setdefault(colony, save) != save:
            raise ValueError(f"ID de colônia ambíguo: {colony}")

    for name in args.save:
        world = args.instance / "saves" / name
        level_path = world / "level.dat"
        colony_path = world / "data/villagecolony_colonies.dat"
        level = read_nbt(level_path)["Data"]
        source = register(colony_path) if colony_path.is_file() else None
        data = read_nbt(colony_path).get("data", {}) if source else {}
        saved_colonies = [uuid_of(row["id"]) for row in data.get("colonies", [])]
        saves[name] = {
            "save": name, "nome_interno": level["LevelName"],
            "ultima_gravacao": datetime.fromtimestamp(level["LastPlayed"] / 1000).astimezone().isoformat(),
            "tique_save": level["Time"], "colonias_no_save": len(saved_colonies) if source else None,
            "aldeoes_no_save": len(data.get("workers", [])) if source else None,
            "fonte_level": register(level_path), "fonte_colonia": source,
        }
        for colony in saved_colonies:
            associate(colony[:8], name)
        for worker in data.get("workers", []):
            colony = uuid_of(worker["colonyId"])[:8]
            identity = uuid_of(worker["villagerId"])
            key = (colony, identity[:8], worker.get("profession", "NONE") or "NONE")
            if key in final_workers:
                raise ValueError(f"ID de aldeão ambíguo: {key}")
            final_workers[key] = identity

        diary = world / "villagecolony/actions"
        for path in sorted(diary.glob(f"villagecolony-actions-{args.date.replace('-', '')}-*.jsonl")):
            saved_journals[path.resolve()] = name

        folder = world / "villagecolony/analytics"
        history = folder / f"{args.date}.jsonl"
        if history.is_file():
            source = register(history)
            for number, row in json_rows(history):
                associate(row["colony"], name)
                if row.get("biome"):
                    biomes[row["colony"]] = row["biome"]
                if row.get("villager"):
                    analytics.append((source, number, row))
        for path in sorted(folder.glob(f"snapshot-{args.date.replace('-', '')}-*.txt")):
            with path.open(encoding="utf-8") as stream:
                next(stream)
                colony = SNAPSHOT_COLONY.search(next(stream))[1]
            associate(colony, name)
            snapshots[colony] = path

    # O save identifica a origem mesmo quando a colônia já saiu do cadastro atual.
    for path, name in saved_journals.items():
        for _, row in json_rows(path):
            if colony := row.get("colony"):
                associate(colony, name)

    windows = defaultdict(list)
    log_markers = []
    for path in args.log:
        source = register(path)
        for number, line in enumerate(lines(str(path)), 1):
            time = TIME_ROW.search(line)
            if time and time[1] in colonies:
                windows[time[1]].append((source, number, time[0].strip(), int(time[2])))
            match = LOG_EVENT.search(line)
            if match and match["colony"] in colonies and match["event"] in ATTRIBUTED_EVENTS:
                if actor := ACTOR.search(line):
                    log_markers.append((match["colony"], actor[1], number, line.rstrip(), source))
    for colony, path in snapshots.items():
        source = register(path)
        log_copies = Counter(window[2] for window in windows[colony])
        snapshot_rows = []
        for number, line in enumerate(lines(str(path)), 1):
            time = TIME_ROW.match(line)
            if time and time[1] == colony:
                snapshot_rows.append((source, number, time[0].strip(), int(time[2])))
        snapshot_copies = Counter(window[2] for window in snapshot_rows)
        extra = log_copies - snapshot_copies
        windows[colony] = snapshot_rows + [
            row for row in windows[colony] if take_copy(extra, row[2])
        ]

    by_identity, by_profession = defaultdict(list), defaultdict(list)
    coverage = Counter()
    with gzip.open(args.out / "acoes.jsonl.gz", "wt", encoding="utf-8") as stream:
        def emit(kind, colony, source, number, record):
            json.dump({"tipo_fonte": kind, "save": colonies[colony], "colonia": colony,
                       "bioma": biomes.get(colony), "fonte": source, "linha": number,
                       "registro": record}, stream, ensure_ascii=False, separators=(",", ":"))
            stream.write("\n")
            coverage[kind] += 1

        journal_digests = set()
        save_sessions = {path.name for path in saved_journals}
        for path in [*saved_journals, *args.journal]:
            source = register(path)
            if sources[source] in journal_digests or (
                path.resolve() not in saved_journals and path.name in save_sessions
            ):
                coverage["diario_espelho_ignorado"] += 1
                continue
            journal_digests.add(sources[source])
            for number, row in json_rows(path):
                colony = row.get("colony", "")
                if colony not in colonies:
                    coverage["diario_fora_dos_saves"] += 1
                    continue
                emit("diario", colony, source, number, row)
                profession = row.get("prof") or "NONE"
                if worker := row.get("worker"):
                    by_identity[colony, worker, profession].append(row)
                else:
                    coverage["diario_sem_aldeao"] += 1
                by_profession[colony, profession].append(row)
        for source, number, row in analytics:
            emit("analise_do_save", row["colony"], source, number, row)
        for colony, worker, number, line, source in log_markers:
            emit("log", colony, source, number, {"worker": worker, "texto": line})

    save_rows = []
    profession_rows = []
    for name, save in saves.items():
        ids = sorted(colony for colony, owner in colonies.items() if owner == name)
        roster_available = save["aldeoes_no_save"] is not None
        save_rows.append({**save, "colonias_na_auditoria": " ".join(ids),
                          "biomas_registrados": " ".join(sorted({biomes[c] for c in ids if c in biomes}))})
        profession_rows.extend(profession_table(
            name, "save", ids, windows, by_profession, final_workers, roster_available))
        if len(ids) > 1:
            for colony in ids:
                profession_rows.extend(profession_table(
                    name, "colonia", [colony], windows, by_profession, final_workers, roster_available))

    worker_rows, item_rows = [], []
    for colony, worker, profession in sorted(by_identity.keys() | final_workers.keys()):
        key = (colony, worker, profession)
        rows = by_identity[key]
        common = {"save": colonies[colony], "colonia": colony, "aldeao": worker, "oficio": profession}
        counts = Counter(row["action"] for row in rows)
        reasons = Counter(row.get("code") or reason_of(row["detail"]) for row in rows
                          if row["action"] in (*REASON_ACTIONS, "TASK_RELEASED") and row.get("detail"))
        worker_rows.append({
            **common, "uuid_confirmado_no_save": final_workers.get(key), "eventos_diario": len(rows) if rows else None,
            "uuids_observados_no_diario": " ".join(sorted({row["workerId"] for row in rows if row.get("workerId")})),
            "primeiro_tique": min((row["t"] for row in rows), default=None),
            "ultimo_tique": max((row["t"] for row in rows), default=None),
            **task_counts(rows), **task_durations(rows),
            "transicoes_s_por_estado_anterior": json.dumps(state_ticks(rows)),
            "eventos_por_tipo": code_counts(counts), "motivos_de_recusa_ou_falha": code_counts(reasons),
        })
        item_rows.extend(item_totals(common, rows))
    write_rows(args.out / "saves.csv", save_rows)
    write_rows(args.out / "profissoes.csv", profession_rows)
    write_rows(args.out / "aldeoes.csv", worker_rows)
    write_rows(args.out / "acoes-por-item.csv", item_rows)
    write_rows(args.out / "janelas.csv", [
        {"save": colonies[colony], "colonia": colony, "fonte": source, "linha": number, "janela_s": seconds}
        for colony, rows in sorted(windows.items()) for source, number, _, seconds in rows
    ])
    manifest = {"cobertura": coverage, "fontes_sha256": sources}
    (args.out / "manifesto.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
                                            encoding="utf-8")


def take_copy(copies, key):
    if copies[key] > 0:
        copies[key] -= 1
        return True
    return False


def profession_table(save, scope, colonies, windows, by_profession, final_workers, roster_available):
    windows_in_scope = [row for colony in colonies for row in windows[colony]]
    totals, window_count = collect((row[2] for row in windows_in_scope), version=2)
    partial_count = sum(row[3] < FULL_WINDOW_SECONDS for row in windows_in_scope)
    for profession in PROFESSIONS:
        rows = [row for colony in colonies for row in by_profession[colony, profession]]
        seconds = totals.get(profession)
        total = seconds["total"] if seconds else None
        demand = total - seconds["no_demand"] if total else None
        losses = sum(seconds[state] for state in RULE_51_STATES) if seconds else None
        yield {
            "save": save, "escopo": scope, "colonias": " ".join(colonies), "oficio": profession,
            "aldeoes_no_save": sum(1 for colony, _, role in final_workers
                                  if colony in colonies and role == profession) if roster_available else None,
            "aldeoes_com_evento": len({row["worker"] for row in rows if row.get("worker")}) if rows else None,
            "janelas_periodo": window_count if window_count else None,
            "janelas_parciais_periodo": partial_count if window_count else None,
            "expediente_s": total, **{f"{state}_s": seconds.get(state, 0) if seconds else None for state in STATES},
            "expediente_com_demanda_s": demand, "trabalho_pct": percent(seconds["work"], total) if seconds else None,
            "perda_com_demanda_pct": percent(losses, demand), **task_counts(rows), **task_durations(rows),
            "eventos_diario": len(rows) if rows else None,
        }


def item_totals(common, rows):
    occurrences, quantities, with_amount = Counter(), Counter(), Counter()
    for row in rows:
        if row["action"] == "STATE" or row["action"].startswith("TASK_"):
            continue
        key = (row["action"], row.get("task", ""), row.get("what", ""))
        occurrences[key] += 1
        if "n" in row:
            quantities[key] += row["n"]
            with_amount[key] += 1
    for action, task, item in sorted(occurrences):
        key = (action, task, item)
        yield {**common, "acao": action, "tipo_pedido": task, "alvo_ou_item": item,
               "ocorrencias": occurrences[key], "ocorrencias_com_quantidade": with_amount[key],
               "quantidade_registrada": quantities[key] if with_amount[key] else None}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance", type=lambda value: Path(value).resolve(), required=True)
    parser.add_argument("--date", required=True, help="data do jogo no formato YYYY-MM-DD")
    parser.add_argument("--save", action="append", required=True, help="nome da pasta do save; repetível")
    parser.add_argument("--log", type=Path, action="append", default=[], help="log da sessão; repetível")
    parser.add_argument("--journal", type=Path, action="append", default=[],
                        help="diário adicional ou antigo; repetível. Os diários do save são encontrados automaticamente")
    parser.add_argument("--out", type=Path, required=True, help="diretório novo para os resultados")
    export(parser.parse_args())


if __name__ == "__main__":
    main()
