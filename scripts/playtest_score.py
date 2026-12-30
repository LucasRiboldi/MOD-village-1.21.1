#!/usr/bin/env python3
"""Nota de 0 a 100 de um jogo, comparada com a do jogo anterior — pedido do autor de 26-12.

    python scripts/playtest_score.py --defeitos 3 --regressoes 1 --gravar
    python scripts/playtest_score.py --log latest.log --fotos pasta --colonia 9cfab189 --saida nota.md

A régua é fixa (`RULER`): cada medida vale pontos entre um valor bom e um valor ruim, em linha reta.
Paradas e blocos surgidos são por aldeão e por hora de jogo, e obras são por dia de jogo, para uma vila maior ou
um jogo mais longo não perder ponto só por isso. O terreno vem sempre das fotos diárias, que existem em todo jogo.

`--defeitos` conta os defeitos distintos que o autor apontou nas notas e a auditoria confirmou; pedido novo não
conta. `--regressoes` conta os que a versão jogada, ou uma anterior a ela, criou ao mexer em outra coisa.
`--gravar` guarda a sessão em `docs/testing/notas-playtest.json`, de onde sai a comparação do próximo jogo.
Mudou a régua? Suba `RULER_VERSION`: as notas antigas são refeitas a partir das medidas guardadas.
"""

import argparse
from collections import namedtuple
import json
import os
from pathlib import Path
import re
import sys

if __package__ in (None, ""):
    sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from scripts import cost_ledger, supply_report, terrain_evolution, time_ledger

ROOT = Path(__file__).resolve().parent.parent
HISTORY = ROOT / "docs" / "testing" / "notas-playtest.json"
RULER_VERSION = 4
TICKS_PER_MINUTE = 1_200
MINUTES_PER_DAY = 20
RECORD = re.compile(r"VC_(?:STATE|EVENT) (\{.*\})")
STUCK = re.compile(r"\bVC_STUCK colony=")
# Uma linha por retomada da escada que parou antes do salão, e a retomada seguinte vem 600 tiques depois.
STAIR_RETRY = re.compile(r"\bMine (\w{8}) closed its stair before the hall")
RETRY_TICKS = 600
# A partir de quanto tempo perdido um ofício custa ponto. A meta da Regra 51 é outra, e a nota não muda com ela.
LOST_LIMIT = 15
# Diferença menor que esta, em relação ao valor anterior, é "igual".
SAME = 0.05


class Item(namedtuple("Item", "id group label points best worst unit", defaults=("",))):
    """Uma medida da régua: `points` em `best`, zero em `worst`."""

    def earned(self, value):
        return self.points * min(1.0, max(0.0, (self.worst - value) / (self.worst - self.best)))


RULER = (
    Item("a_pe", "Terreno", "Chão da vila a que se chega a pé", 5, 100, 80, "%"),
    Item("a_pe_perto", "Terreno", "Chão perto das casas a que se chega a pé", 5, 100, 95, "%"),
    # Nas quatro direções em que se anda: a ladeira de 1 em 1 em diagonal não é degrau.
    Item("anda_maior2", "Terreno", "Degrau maior que 2 perto das casas", 5, 0, 3, "%"),
    Item("anda_de2", "Terreno", "Degrau de 2 perto das casas", 4, 0, 5, "%"),
    # Contando a diagonal, com pouco peso: a ladeira de 1 em 1 dá 2 na diagonal, e um pouco dela é normal.
    Item("perto_maior2", "Terreno", "Degrau maior que 2, contando a diagonal", 2, 0, 6, "%"),
    Item("perto_de2", "Terreno", "Degrau de 2, contando a diagonal", 2, 5, 30, "%"),
    Item("perdido", "Aldeões", "Tempo perdido (ócio, bloqueio e falha)", 10, LOST_LIMIT, 60, "%"),
    Item("andando", "Aldeões", "Tempo andando", 5, 15, 75, "%"),
    Item("oficios_fora", "Aldeões", f"Ofícios acima de {LOST_LIMIT}% de tempo perdido", 6, 0, 100, "%"),
    Item("paradas", "Aldeões", "Paradas por aldeão e hora", 6, 0, 8),
    Item("obras_dia", "Vila", "Obras prontas por dia de jogo", 7, 3, 0),
    Item("ligadas", "Vila", "Construções ligadas ao centro", 4, 100, 80, "%"),
    Item("camas", "Vila", "Camas para cada 100 aldeões", 3, 100, 50),
    Item("ciclo_medio", "Peso no jogo", "Ciclo da vila, média", 5, 25, 150, " ms"),
    Item("ciclo_p95", "Peso no jogo", "Ciclo da vila, 95% abaixo de", 5, 50, 500, " ms"),
    Item("surgidos", "Blocos com origem", "Blocos surgidos por aldeão e hora", 4, 0, 150),
    Item("mina_parada", "Mina", "Tempo com a escada da mina parada", 8, 0, 25, "%"),
    Item("defeitos", "Notas do autor", "Defeitos confirmados nas notas", 8, 0, 6),
    Item("regressoes", "Notas do autor", "Defeitos criados por versão nossa", 6, 0, 2),
)


def share(part, whole):
    return round(100 * part / whole, 1) if whole else None


def village_of(lines):
    """Os estados da vila, o primeiro e o último tique da sessão."""
    states, ticks = [], []
    for text in lines:
        found = RECORD.search(text)
        if not found:
            continue
        try:
            data = json.loads(found.group(1))
        except ValueError:
            continue
        if "tick" in data:
            ticks.append(data["tick"])
        if "people" in data:
            states.append(data)
    if not states:
        raise SystemExit("Sem VC_STATE no log: não dá para medir a vila.")
    return states, min(ticks), max(ticks)


def average_villagers(states, begin, end):
    """Aldeões em média, cada leitura valendo o tempo entre ela e a seguinte."""
    points = [(begin, states[0]["people"]["villagers"])] + [(s["tick"], s["people"]["villagers"]) for s in states]
    area = sum((b[0] - a[0]) * (a[1] + b[1]) / 2 for a, b in zip(points, points[1:]))
    return area / (end - begin) if end > begin else states[-1]["people"]["villagers"]


def ground_of(moment):
    """As medidas do chão num momento do registro do terreno; as duas `perto_`, com a diagonal, voltaram à nota na régua 4."""
    near = moment["near"]
    return dict(a_pe=share(moment["reached"], moment["dry"]), a_pe_perto=share(near["reached"], near["dry"]),
                anda_maior2=share(near["walk_over2"], near["dry"]), anda_de2=share(near["walk_two"], near["dry"]),
                perto_maior2=share(near["over2"], near["dry"]), perto_de2=share(near["two"], near["dry"]))


def time_of(lines):
    """(perdido, andando, ofícios acima de `LOST_LIMIT`), em % do expediente com pedido (DEC-103)."""
    seconds, windows = time_ledger.collect(lines, 2)
    if not windows:
        return None, None, None
    lost = walked = demand = out = 0
    for row in seconds.values():
        asked = row["total"] - row.get("no_demand", 0)
        wasted = sum(row.get(name, 0) for name in time_ledger.RULE_51_STATES)
        lost, walked, demand = lost + wasted, walked + row.get("professional_travel", 0), demand + asked
        out += 100 * wasted > LOST_LIMIT * asked
    return share(lost, demand), share(walked, demand), share(out, len(seconds))


def mine_stopped(lines, colony, ticks):
    """Quanto da sessão a escada da mina passou parada, em %: ela só recomeça quando não achou o que cavar."""
    retries = sum(found.group(1) == colony for text in lines if (found := STAIR_RETRY.search(text)))
    return min(100, share(retries * RETRY_TICKS, ticks) or 0)


def measure(lines, terrain, defects=0, regressions=0):
    """As medidas de uma sessão, a partir das linhas do log e do resultado de `terrain_evolution`."""
    lines = list(lines)
    states, begin, end = village_of(lines)
    minutes = (end - begin) / TICKS_PER_MINUTE
    villagers = average_villagers(states, begin, end)
    hours = villagers * minutes / 60 or 1
    last, ways = states[-1], terrain["end"]["ways"]
    lost, walked, out = time_of(lines)
    cycles = [phases["total"] / 1000 for _, phases in cost_ledger.parse(lines) if "total" in phases]
    surged = sum(row[4] for row in supply_report.parse(lines))
    values = dict(
        **ground_of(terrain["end"]), perdido=lost, andando=walked, oficios_fora=out,
        paradas=round(sum(bool(STUCK.search(text)) for text in lines) / hours, 2),
        obras_dia=round(sum('"type":"build_finished"' in text for text in lines) / (minutes / MINUTES_PER_DAY or 1), 2),
        ligadas=share(ways["linked"], ways["buildings"]),
        camas=share(last["people"]["beds"], last["people"]["villagers"]),
        ciclo_medio=round(sum(cycles) / len(cycles), 1) if cycles else None,
        ciclo_p95=round(cost_ledger.percentile(cycles, 0.95), 1) if cycles else None,
        surgidos=round(surged / hours, 1), mina_parada=mine_stopped(lines, last["colony"][:8], end - begin),
        defeitos=defects, regressoes=regressions)
    return dict(versao=last["mod"], vila=last["colony"][:8], bioma=last["biome"], minutos=round(minutes),
                aldeoes=round(villagers), nasceu=ground_of(terrain["start"]), medidas=values)


def grade(values):
    """A nota e os pontos por grupo. Medida sem dado sai da conta, e o resto vale proporcionalmente."""
    groups, earned, available = {}, 0, 0
    for item in RULER:
        value = values.get(item.id)
        if value is None:
            continue
        got = item.earned(value)
        before = groups.get(item.group, (0, 0))
        groups[item.group] = (before[0] + got, before[1] + item.points)
        earned, available = earned + got, available + item.points
    return dict(nota=round(100 * earned / available) if available else 0,
                grupos={name: [round(got, 1), points] for name, (got, points) in groups.items()})


def finish(session):
    return {**session, "regua": RULER_VERSION, **grade(session["medidas"])}


def compare(before, now):
    """Uma linha por medida, com `melhorou`, `igual`, `piorou` ou `sem dado`."""
    rows = []
    for item in RULER:
        old, new = before["medidas"].get(item.id), now["medidas"].get(item.id)
        if old is None or new is None:
            said = "sem dado"
        elif abs(new - old) <= SAME * abs(old):
            said = "igual"
        else:
            said = "melhorou" if (new > old) == (item.best > item.worst) else "piorou"
        rows.append(dict(id=item.id, item=item, antes=old, agora=new, leitura=said))
    return rows


def shown(item, value):
    return "sem dado" if value is None else f"{value:g}".replace(".", ",") + item.unit


def table(rows):
    out = ["| Medida | Antes | Agora | Pontos | Leitura |", "|---|---:|---:|---:|---|"]
    for row in rows:
        item, points = row["item"], []
        for value in (row["antes"], row["agora"]):
            points.append("-" if value is None else f"{item.earned(value):.1f}".replace(".", ","))
        mark = {"piorou": "**piorou**"}.get(row["leitura"], row["leitura"])
        out.append(f"| {item.label} | {shown(item, row['antes'])} | {shown(item, row['agora'])} "
                   f"| {points[0]} → {points[1]} de {item.points} | {mark} |")
    return out


def ground_table(session):
    """Como o chão nasceu e como ficou: a parte do terreno que é do lugar, e não da vila."""
    born = session.get("nasceu")
    if not born:
        return []
    out = ["", f"## O chão na {session['versao']}, do começo ao fim do jogo", "", "| Medida | Nasceu | Ficou |", "|---|---:|---:|"]
    return out + [f"| {item.label} | {shown(item, born[item.id])} | {shown(item, session['medidas'][item.id])} |"
                  for item in RULER if item.id in born]


def markdown(now, before):
    title = f"# Nota do jogo da {now['versao']}: {now['nota']} de 100"
    about = f"{now['bioma']}, {now['minutos']} minutos de jogo, {now['aldeoes']} aldeões em média."
    if before is None:
        lines = [title, "", about, "", "Sem avaliação anterior para comparar.", "", "| Medida | Valor | Pontos |", "|---|---:|---:|"]
        for item in RULER:
            value = now["medidas"].get(item.id)
            points = "-" if value is None else f"{item.earned(value):.1f}".replace(".", ",")
            lines.append(f"| {item.label} | {shown(item, value)} | {points} de {item.points} |")
        return "\n".join(lines + ground_table(now)) + "\n"
    step = now["nota"] - before["nota"]
    rows = compare(before, now)
    lines = [title, "", about, "",
             f"Antes, na {before['versao']} ({before['bioma']}, {before['minutos']} minutos, {before['aldeoes']} aldeões): "
             f"**{before['nota']}**. Diferença: **{step:+d}**.", ""]
    if before["bioma"] != now["bioma"]:
        lines += ["Os biomas são diferentes: parte da diferença do terreno vem do lugar.", ""]
    lines += ["| Parte | Antes | Agora |", "|---|---:|---:|"]
    for name, (got, points) in now["grupos"].items():
        old = before["grupos"].get(name)
        lines.append(f"| {name} | {old[0] if old else '-'} | {got} de {points} |".replace(".", ","))
    lines += ["", *table(rows)]
    for said, heading in (("piorou", "## O que piorou"), ("melhorou", "## O que melhorou")):
        found = [f"- {row['item'].label}: {shown(row['item'], row['antes'])} → {shown(row['item'], row['agora'])}"
                 for row in rows if row["leitura"] == said]
        lines += ["", heading, "", *(found or ["- Nada."])]
    return "\n".join(lines + ground_table(before) + ground_table(now)) + "\n"


def history(path):
    if not Path(path).exists():
        return []
    return json.loads(Path(path).read_text(encoding="utf-8"))


def key_of(session):
    return session["versao"], session["vila"]


def record(path, session):
    """Guarda a sessão no fim do histórico; a mesma versão na mesma vila é trocada no lugar dela."""
    found = history(path)
    keys = [key_of(entry) for entry in found]
    if key_of(session) in keys:
        found[keys.index(key_of(session))] = session
    else:
        found.append(session)
    Path(path).write_text(json.dumps(found, ensure_ascii=False, indent=1) + "\n", encoding="utf-8", newline="\n")


def previous(found, session):
    """A avaliação imediatamente anterior a esta no histórico."""
    keys = [key_of(entry) for entry in found]
    place = keys.index(key_of(session)) if key_of(session) in keys else len(found)
    return found[place - 1] if place else None


def main(argv=None):
    logs = Path(os.environ.get("APPDATA", "."), ".minecraft", "logs")
    parser = argparse.ArgumentParser(description="Nota de 0 a 100 do jogo, comparada com a anterior.")
    parser.add_argument("--log", action="append", help="Log da sessão, .log ou .log.gz; repita se o jogo foi reaberto")
    parser.add_argument("--fotos", type=Path, default=logs, help="Pasta com as fotos diárias do terreno")
    parser.add_argument("--colonia", help="Começo do id da vila; sem ele, a das fotos mais novas")
    parser.add_argument("--defeitos", type=int, help="Defeitos distintos confirmados nas notas do autor")
    parser.add_argument("--regressoes", type=int, help="Quantos deles uma versão nossa criou")
    parser.add_argument("--historico", type=Path, default=HISTORY)
    parser.add_argument("--gravar", action="store_true", help="Guarda a sessão no histórico")
    parser.add_argument("--saida", type=Path, help="Grava o Markdown neste arquivo")
    args = parser.parse_args(argv)
    if args.gravar and (args.defeitos is None or args.regressoes is None):
        raise SystemExit("Para gravar, diga --defeitos e --regressoes: a nota sem as notas do autor sairia alta demais.")
    folder, colony = terrain_evolution.newest_photos(args.fotos.parent, args.colonia) if args.fotos == logs else (args.fotos, args.colonia)
    if colony is None:
        raise SystemExit("Sem fotos do terreno. Diga --fotos e --colonia.")
    lines = [text for path in args.log or [str(logs / "latest.log")] for text in time_ledger.lines(path)]
    terrain = terrain_evolution.evaluate(terrain_evolution.read_photos(folder, colony))
    session = finish(measure(lines, terrain, args.defeitos, args.regressoes))
    if args.gravar:
        record(args.historico, session)
    before = previous(history(args.historico), session)
    text = markdown(session, finish(before) if before else None)
    if args.saida:
        args.saida.write_text(text, encoding="utf-8", newline="\n")
    sys.stdout.reconfigure(encoding="utf-8") if hasattr(sys.stdout, "reconfigure") else None
    print(text)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
