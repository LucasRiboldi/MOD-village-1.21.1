"""Evolução do terreno da vila: como o chão começou, o que mudou e se ficou mais fácil de andar (ADR-064 e ADR-090).

Lê os quadros de `/vc terreno_historico` no save (Regra 583) e, sem eles, as fotos diárias da pasta de logs (Regra 361).
Compara sempre a mesma área: as colunas de fora das construções de hoje. O começo de cada coluna é a primeira leitura dela,
porque a vila cresce durante o jogo. A saída é um resumo em Markdown, para ser lido pelo agente ou pelo autor.

Uso:
    python scripts/terrain_evolution.py                              # o registro mais recente dos saves do TLauncher
    python scripts/terrain_evolution.py --mundo "Novo mundo" --colonia 282a7e96 --saida evolucao.md
    python scripts/terrain_evolution.py --pasta <terrain-chronicle/id> --desde 40 --ate 200
    python scripts/terrain_evolution.py --fotos                      # as fotos diárias, mesmo com histórico ligado
"""

import argparse
from collections import Counter, deque, namedtuple
from datetime import datetime
import json
import os
from pathlib import Path
import re
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts import terrain_chronicle as chronicle, terrain_report as photos  # noqa: E402

UNIT = chronicle.UNIT
TICKS_PER_MINUTE = 1_200
# Até onde a vila nivela a partir de uma construção (ADR-095).
NEAR = 16
# Mudança menor que isto, em proporção, conta como igual.
SAME = 0.02
AROUND = tuple((dx, dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1) if dx or dz)
# A foto guarda o topo da coluna, e estes topos não são chão.
NOT_GROUND = re.compile(r"(_log|_wood|_stem|_fence|_wall|bamboo|cactus)$")
WHO = {0: "sem marca", 1: "jogador", 2: "vila", 3: "jogador e vila"}

Cell = namedtuple("Cell", "height water block floors")
Moment = namedtuple("Moment", "revision tick clock doors cells")


class Record:
    """A história lida: a primeira leitura de cada coluna, os momentos escolhidos e as alturas por que ela passou."""

    def __init__(self, source, name, colony):
        self.source, self.name, self.colony = source, name, colony
        self.first, self.current, self.heights = {}, {}, {}
        self.moments, self.marks = [], Counter()
        self.structures, self.finished_at_start, self.center = [], 0, None
        self.frames = self.stable = self.pending = self.longest_gap = 0
        self.enabled = None

    def see(self, key, cell, who=0):
        self.first.setdefault(key, cell)
        self.current[key] = cell
        if who:
            self.marks[key] |= who
        if cell.height is not None:
            passed = self.heights.setdefault(key, [cell.height])
            if passed[-1] != cell.height:
                passed.append(cell.height)

    def layout(self, structures, center):
        if self.center is None:
            self.finished_at_start = sum(box[5] for box in structures)
        self.structures, self.center = structures, center

    def keep(self, revision, tick, clock, doors):
        self.moments.append(Moment(revision, tick, clock, doors, dict(self.current)))


def block_name(state):
    found = re.search(r"(?:^|\{)[\w.-]+:(\w+)", state)
    return found.group(1) if found else state


def cell_of(x, z, column):
    """O piso de baixo, como no resumo do jogo (Regra 653): o de cima pode ser o beiral de uma casa."""
    floors = chronicle.raw_floors(x, z, column)
    water = any(fluid["type"] == "water" for fluid in column["fluids"])
    if not floors:
        return Cell(None, water, "", ())
    height = (floors[0].y - 1) // UNIT
    y, name = column["low"], ""
    for run in column["runs"]:
        y += run["length"]
        if height < y:
            name = block_name(run["state"])
            break
    return Cell(height, False, name, floors)


def chosen(total, wanted):
    """Os índices dos momentos: o primeiro, o último e os do meio em passos iguais."""
    if total <= wanted:
        return set(range(total))
    return {round(i * (total - 1) / (wanted - 1)) for i in range(wanted)}


def read_chronicle(folder, samples=8, since=None, until=None):
    folder = Path(folder)
    revisions = [int(path.name[:16]) for path in sorted(folder.glob("*.json.gz"))]
    wanted = [r for r in revisions if (since is None or r >= since) and (until is None or r <= until)]
    if not wanted:
        raise SystemExit("Nenhum quadro nesse intervalo em " + str(folder))
    keep = {wanted[i] for i in chosen(len(wanted), max(2, samples))}
    world = folder.parents[2].name if len(folder.parents) > 2 else ""
    record = Record("histórico", world, folder.name)
    record.enabled = (folder / "enabled").exists()
    before = None
    for frame, columns, changed in chronicle.frames(folder, until):
        if frame["revision"] < wanted[0]:
            continue
        bounds = frame["layout"]["bounds"]
        for index in changed if record.frames else range(len(columns)):
            column = columns[index]
            if column and column["known"]:
                key = chronicle.location(bounds, index)
                record.see(key, cell_of(*key, column), column.get("by", 0) & 3)
        center = frame["layout"]["center"]
        record.layout([(box["min"]["x"], box["min"]["z"], box["max"]["x"], box["max"]["z"],
                        box["type"].rsplit("/", 1)[-1], box["finished"] and box["type"] != "village")
                       for box in frame["layout"]["structures"]], (center["x"], center["y"], center["z"]))
        summary = frame.get("summary") or {}
        record.frames += 1
        record.stable += frame["stable"]
        record.pending = max(record.pending, summary.get("pending", 0))
        record.longest_gap = max(record.longest_gap, frame["firstTick"] - before if before is not None else 0)
        before = frame["lastTick"]
        if frame["revision"] in keep:
            clock = datetime.fromisoformat(frame["recordedAt"][:19] + "+00:00").astimezone()
            record.keep(frame["revision"], frame["lastTick"], clock.strftime("%d/%m %H:%M"), summary.get("closedDoors"))
    return record


def read_photos(logs, colony, samples=8):
    snaps = sorted((photos.load(path) for path in photos.find(logs, colony)[colony].values()), key=lambda s: s.data["tick"])
    keep = chosen(len(snaps), max(2, samples))
    record = Record("fotos", "", snaps[0].data["colony"])
    for number, snap in enumerate(snaps):
        for i, y in enumerate(snap.y):
            if y == photos.NO_HEIGHT:
                continue
            x, z = snap.min_x + i // snap.depth, snap.min_z + i % snap.depth
            name = block_name(snap.data["palette"][snap.data["block"][i]])
            dry = snap.kind[i] in (photos.KIND_NATURAL, photos.KIND_PATH, photos.KIND_OTHER) and not NOT_GROUND.search(name)
            floors = (chronicle.Floor(x, z, (y + 1) * UNIT, UNIT),) if dry else ()
            record.see((x, z), Cell(y if dry else None, snap.kind[i] == photos.KIND_WATER, name, floors), snap.edit[i] & 3)
        record.layout([(s["min"][0], s["min"][2], s["max"][0], s["max"][2], s["blueprint"].rsplit("/", 1)[-1],
                        s["finished"] and s["source"] == "colony") for s in snap.structures], tuple(snap.center))
        record.frames += 1
        record.stable += 1
        if number in keep:
            record.keep(snap.label, snap.data["tick"], "", None)
    return record


def cover(boxes, margin):
    return {(x, z) for box in boxes for x in range(box[0] - margin, box[2] + margin + 1)
            for z in range(box[1] - margin, box[3] + margin + 1)}


def drops_of(ground, sides=AROUND):
    """O maior desnível de cada coluna para as oito em volta, ou só para as de `sides`."""
    found = {}
    for (x, z), y in ground.items():
        around = [abs(ground[x + dx, z + dz] - y) for dx, dz in sides if (x + dx, z + dz) in ground]
        found[x, z] = max(around, default=0)
    return found


def steps_from(floors, origin):
    """Quantos passos do centro até cada piso, com até 1 bloco de degrau por passo."""
    steps = {origin: 0} if origin else {}
    queue = deque(steps)
    while queue:
        here = queue.popleft()
        for dx, dz in chronicle.CARDINAL:
            for other in floors.get((here.x + dx, here.z + dz), ()):
                if other not in steps and chronicle.can_cross(here, other):
                    steps[other] = steps[here] + 1
                    queue.append(other)
    return steps


def steps_from_center(floors, center, ground):
    """Os passos desde o centro. O sino pode ficar num piso solto, como o telhado do poço: vale o chão mais largo a até 8 blocos."""
    x, z, y = center[0], center[2], center[1] * UNIT
    left = {floor for dx in range(-8, 9) for dz in range(-8, 9) if abs(dx) + abs(dz) <= 8
            for floor in floors.get((x + dx, z + dz), ()) if abs(floor.y - y) <= 4 * UNIT}
    best, widest = {}, -1
    while left:
        origin = min(left, key=lambda f: (abs(f.x - x) + abs(f.z - z), abs(f.y - y), f.x, f.z))
        steps = steps_from(floors, origin)
        left -= steps.keys()
        wide = len({(floor.x, floor.z) for floor in steps} & ground.keys())
        if wide > widest:
            best, widest = steps, wide
    return best


def ways(steps, ground, boxes):
    """Quantas construções da vila têm chão ligado ao centro em volta, e a distância média em passos."""
    nearest = {}
    for floor, count in steps.items():
        if (floor.x, floor.z) in ground:
            nearest[floor.x, floor.z] = min(count, nearest.get((floor.x, floor.z), count))
    built = [box for box in boxes if box[5]]
    found = [min((nearest[key] for key in cover([box], 1) if key in nearest), default=None) for box in built]
    linked = [count for count in found if count is not None]
    return dict(buildings=len(built), linked=len(linked), steps=round(sum(linked) / len(linked)) if linked else None)


def measure(cells, area, near, center, boxes, doors=None):
    """Os números de um momento, só nas colunas da área."""
    ground = {key: cells[key].height for key in area if key in cells and cells[key].height is not None}
    drops = drops_of(ground)
    walked = drops_of(ground, chronicle.CARDINAL)
    floors = {key: cell.floors for key, cell in cells.items()}
    steps = steps_from_center(floors, center, ground)
    reached = {(floor.x, floor.z) for floor in steps} & ground.keys()
    beside = ground.keys() & near
    return dict(dry=len(ground), water=sum(key in cells and cells[key].water for key in area),
                two=sum(drop == 2 for drop in drops.values()), over2=sum(drop > 2 for drop in drops.values()),
                worst=max(drops.values(), default=0), reached=len(reached), doors=doors,
                ways=ways(steps, ground, boxes),
                near=dict(dry=len(beside), two=sum(drops[key] == 2 for key in beside),
                          over2=sum(drops[key] > 2 for key in beside), walk_two=sum(walked[key] == 2 for key in beside),
                          walk_over2=sum(walked[key] > 2 for key in beside), reached=len(reached & beside))), drops


def groups(keys):
    """Junta colunas vizinhas num lugar só."""
    left = set(keys)
    while left:
        queue, place = deque([left.pop()]), []
        while queue:
            x, z = queue.popleft()
            place.append((x, z))
            for dx, dz in AROUND:
                if (x + dx, z + dz) in left:
                    left.remove((x + dx, z + dz))
                    queue.append((x + dx, z + dz))
        yield place


def who_changed(record, keys):
    return Counter(WHO[record.marks[key] & 3] for key in keys)


def describe(place, record, drops, moved, cells):
    """Um lugar em uma linha: onde, tamanho, desnível, construção mais perto e quem mexeu."""
    top = max(place, key=lambda key: (drops[key], key))
    apart = [(max(box[0] - top[0], top[0] - box[2], box[1] - top[1], top[1] - box[3], 0), box[4]) for box in record.structures]
    distance, near = min(apart, default=(None, None))
    marks = 0
    for key in place:
        marks |= record.marks[key] & 3 if key in moved else 0
    return dict(x=top[0], y=cells[top].height, z=top[1], columns=len(place), drop=drops[top], near=near, distance=distance,
                who=WHO[marks] if marks or any(key in moved for key in place) else "ninguém")


def judge(start, end):
    """Melhor, pior ou igual em cada medida que decide se dá para andar, e o veredito do conjunto."""
    signs = []
    for name, up in (("two", False), ("over2", False), ("reached", True)):
        before, after = start[name] / max(1, start["dry"]), end[name] / max(1, end["dry"])
        change = (after - before) / before if before else float(after > 0)
        signs.append(0 if abs(change) < SAME else 1 if (change > 0) == up else -1)
    if start["doors"] is not None and end["doors"] is not None and start["doors"] != end["doors"]:
        signs.append(1 if end["doors"] < start["doors"] else -1)
    if 1 in signs and -1 in signs:
        return "misto"
    return "melhorou" if 1 in signs else "piorou" if -1 in signs else "sem mudança que conte"


def evaluate(record, places=6):
    """Compara o começo com o fim na mesma área e diz onde melhorou, onde piorou e o que falta."""
    area = record.current.keys() - cover(record.structures, 0)
    near = cover([box for box in record.structures if box[5]] or record.structures, NEAR)
    timeline, drops = [], {}
    for number, moment in enumerate(record.moments):
        # Antes de a coluna entrar no registro vale a primeira leitura dela: a área fica igual em todos os momentos.
        cells = {**record.first, **moment.cells} if number else record.first
        numbers, drops[number] = measure(cells, area, near, record.center, record.structures, moment.doors)
        timeline.append(dict(revision=moment.revision, minute=moment.tick // TICKS_PER_MINUTE, clock=moment.clock, **numbers))
    begin, finish = drops[0], drops[len(record.moments) - 1]
    last = {**record.first, **record.moments[-1].cells}
    both = begin.keys() & finish.keys()
    change = {key: last[key].height - record.first[key].height for key in both}
    moved = {key for key, value in change.items() if value}
    solved = [key for key in both if begin[key] >= 2 > finish[key]]
    created = [key for key in finish if finish[key] >= 2 and begin.get(key, 0) < 2]
    kept = [key for key in both if begin[key] >= 2 and finish[key] >= 2]

    def listed(keys, levels, cells):
        found = [describe(place, record, levels, moved, cells) for place in groups(keys)]
        return sorted(found, key=lambda place: (-place["columns"] * place["drop"], place["x"], place["z"]))[:places]

    undone = sum(any((b - a) * (c - b) < 0 for a, b, c in zip(passed, passed[1:], passed[2:]))
                 for key, passed in record.heights.items() if key in area)
    surface = Counter((record.first[key].block, last[key].block) for key in both
                      if record.first[key].block != last[key].block and record.first[key].block and last[key].block)
    side = {name: dict(columns=sum(sign * value > 0 for value in change.values()),
                       blocks=sum(sign * value for value in change.values() if sign * value > 0))
            for name, sign in (("raised", 1), ("lowered", -1))}
    return dict(source=record.source, world=record.name, colony=record.colony, center=record.center,
                start=timeline[0], end=timeline[-1], timeline=timeline, verdict=judge(timeline[0], timeline[-1]),
                **side, solved=len(solved), created=len(created), kept=len(kept), undone=undone,
                who=dict(who_changed(record, moved)), marked=bool(record.marks),
                surface=[(a, b, n) for (a, b), n in surface.most_common(6)],
                structures=(record.finished_at_start, sum(box[5] for box in record.structures)),
                places=dict(created=listed(created, finish, last), kept=listed([k for k in kept if k in near], finish, last),
                            solved=listed(solved, begin, record.first)),
                quality=dict(frames=record.frames, stable=record.stable, pending=record.pending,
                             longestGap=record.longest_gap // TICKS_PER_MINUTE, enabled=record.enabled))


def number(value):
    return "-" if value is None else f"{value:,}".replace(",", ".")


def share(part, whole):
    return f"{100 * part / whole:.1f}%".replace(".", ",") if whole else "-"


def compared(name, before, after, total_before, total_after, up=False):
    old, new = before / max(1, total_before), after / max(1, total_after)
    change = (new - old) / old if old else float(new > 0)
    word = "igual" if abs(change) < SAME else "melhor" if (change > 0) == up else "pior"
    return (f"| {name} | {number(before)} ({share(before, total_before)}) | {number(after)} ({share(after, total_after)}) "
            f"| {after - before:+d} | {word} |")


def table(start, end):
    """Desnível e alcance de um recorte, com a proporção sobre o chão seco dele."""
    a, b = start["dry"], end["dry"]
    return [compared("Colunas com desnível de 2 para uma vizinha", start["two"], end["two"], a, b),
            compared("Colunas com desnível maior que 2", start["over2"], end["over2"], a, b),
            compared("Chão a que se chega a pé do centro", start["reached"], end["reached"], a, b, up=True)]


def place_lines(title, found, empty):
    lines = ["", f"### {title}", ""]
    if not found:
        return lines + [empty]
    lines += ["| X, Y, Z | Colunas | Maior desnível | Construção mais perto | Quem mexeu |", "|---|---:|---:|---|---|"]
    for place in found:
        near = f"`{place['near']}`, a {place['distance']}" if place["near"] else "nenhuma"
        lines.append(f"| {place['x']}, {place['y']}, {place['z']} | {place['columns']} | {place['drop']} | {near} | {place['who']} |")
    return lines


def markdown(result):
    start, end, quality = result["start"], result["end"], result["quality"]
    head = ["| Medida | Começo | Fim | Mudança | Leitura |", "|---|---:|---:|---:|---|"]
    lines = [f"# Evolução do terreno — vila `{result['colony'][:8]}`" + (f", mundo {result['world']}" if result["world"] else ""),
             "", f"**Veredito: {result['verdict']}.** Do minuto {number(start['minute'])} ao {number(end['minute'])} de jogo, "
             f"{quality['frames']} registros de `{result['source']}`. Construções da vila prontas: "
             f"{result['structures'][0]} no começo, {result['structures'][1]} no fim.", "",
             f"Área comparada: {number(start['dry'])} colunas de chão seco no começo e {number(end['dry'])} no fim, fora das "
             "construções de hoje. Aldeão sobe e desce 1 bloco por passo; desnível de 2 já fecha a passagem.",
             "", "## Começo e fim", "", *head, *table(start, end)]
    if start["doors"] is not None and end["doors"] is not None:
        word = "igual" if start["doors"] == end["doors"] else "melhor" if end["doors"] < start["doors"] else "pior"
        lines.append(f"| Portas sem caminho a pé | {start['doors']} | {end['doors']} | {end['doors'] - start['doors']:+d} | {word} |")
    before, after = start["ways"], end["ways"]
    lines += [f"| Construções de hoje com chão ligado ao centro | {before['linked']} de {before['buildings']} "
              f"| {after['linked']} de {after['buildings']} | {after['linked'] - before['linked']:+d} | |",
              f"| Passos do centro até a construção, em média | {number(before['steps'])} | {number(after['steps'])} | | |"]
    lines.append(f"| Maior desnível entre vizinhas | {start['worst']} | {end['worst']} | {end['worst'] - start['worst']:+d} | |")
    lines += ["", f"Só até {NEAR} blocos das construções, onde a vila nivela:", "", *head, *table(start["near"], end["near"]),
              *(compared(f"{name} numa das quatro direções em que se anda", start["near"][key], end["near"][key],
                         start["near"]["dry"], end["near"]["dry"])
                for name, key in (("Desnível de 2", "walk_two"), ("Desnível maior que 2", "walk_over2"))),
              "", "A ladeira de 1 em 1 em diagonal conta desnível de 2 na primeira linha e nenhum nas duas últimas.",
              "", "## Linha do tempo", "", "| Registro | Minuto | Hora | Desnível 2 | Maior que 2 | A pé do centro | Portas sem caminho |",
              "|---|---:|---|---:|---:|---:|---:|"]
    lines += [f"| {row['revision']} | {number(row['minute'])} | {row['clock'] or '-'} | {number(row['two'])} | {number(row['over2'])} "
              f"| {share(row['reached'], row['dry'])} | {number(row['doors'])} |" for row in result["timeline"]]
    up, down = result["raised"], result["lowered"]
    lines += ["", "## O que mudou", "",
              f"- Subiram {number(up['columns'])} colunas ({number(up['blocks'])} blocos) e desceram {number(down['columns'])} "
              f"({number(down['blocks'])} blocos).",
              f"- Desníveis de 2 ou mais: {number(result['solved'])} colunas resolvidas, {number(result['created'])} novas e "
              f"{number(result['kept'])} que já existiam e continuam.",
              f"- Terra que subiu e desceu, ou o contrário: {number(result['undone'])} colunas."]
    if result["solved"]:
        lines.append(f"- Custo: {number(round((up['blocks'] + down['blocks']) / result['solved']))} blocos mexidos por coluna resolvida.")
    if result["marked"]:
        lines.append("- Quem mexeu nas colunas que mudaram de altura: "
                     + ", ".join(f"{who} {number(n)}" for who, n in sorted(result["who"].items(), key=lambda i: -i[1])) + ".")
    if result["surface"]:
        lines.append("- Trocas de superfície mais comuns: "
                     + "; ".join(f"`{a}` por `{b}` {number(n)}" for a, b, n in result["surface"]) + ".")
    places = result["places"]
    lines += ["", "## Onde olhar"]
    lines += place_lines("Desníveis novos", places["created"], "Nenhum.")
    lines += place_lines(f"Desníveis antigos que continuam, até {NEAR} blocos das construções", places["kept"], "Nenhum.")
    lines += place_lines("Desníveis resolvidos", places["solved"], "Nenhum.")
    lines += ["", "## Qualidade do registro", ""]
    if result["source"] == "histórico":
        lines += [f"- {quality['stable']} de {quality['frames']} quadros sem mudança entre as duas leituras. Os outros valem: "
                  "a vila trabalhava enquanto eram lidos.",
                  f"- Maior intervalo sem quadro: {quality['longestGap']} minutos. Colunas sem leitura no pior quadro: {quality['pending']}.",
                  f"- Histórico {'ligado' if quality['enabled'] else 'parado'} neste save."]
    else:
        lines.append("- Uma foto por dia, com a altura do topo de cada coluna, sem os troncos. Para portas e pisos, ligue `/vc terreno_historico ligar`.")
    lines.append("- O chão embaixo das construções de hoje fica fora da conta. O registro não prova que um aldeão andou por ali.")
    return "\n".join(lines) + "\n"


def newest_chronicle(game, world=None, colony=None):
    """A pasta da vila com o quadro mais recente entre os saves; `world` é o nome do save ou a pasta dele."""
    away = world is not None and Path(world).is_dir() and Path(world).is_absolute()
    saves = [Path(world)] if away else [save for save in Path(game, "saves").glob("*") if world is None or save.name == world]
    found = [folder for save in saves for folder in save.glob("villagecolony/terrain-chronicle/*")
             if (colony is None or folder.name.startswith(colony))
             and any(folder.glob("*.json.gz"))]
    return max(found, key=lambda folder: max(path.stat().st_mtime for path in folder.glob("*.json.gz")), default=None)


def newest_photos(game, colony=None):
    logs = Path(game, "logs")
    found = photos.find(logs, colony[:8] if colony else None) if logs.is_dir() else {}
    return logs, max(found, key=lambda name: max(os.path.getmtime(path) for path in found[name].values()), default=None)


def add_marks(record, logs, colony):
    """Quem mexeu em cada coluna vem das fotos quando o quadro não o traz (Regra 361)."""
    for path in (photos.find(logs, colony).get(colony) or {}).values() if logs.is_dir() else ():
        snap = photos.load(path)
        for i, who in enumerate(snap.edit):
            if who & 3:
                record.marks[snap.min_x + i // snap.depth, snap.min_z + i % snap.depth] |= who & 3


def main(argv=None):
    parser = argparse.ArgumentParser(description="Avalia como o terreno da vila evoluiu.")
    parser.add_argument("--jogo", type=Path, default=Path(os.environ.get("APPDATA", "."), ".minecraft"), help="Pasta do Minecraft")
    parser.add_argument("--mundo", help="Nome da pasta do save, ou o caminho dela")
    parser.add_argument("--colonia", help="Começo do id da vila")
    parser.add_argument("--pasta", type=Path, help="Pasta da vila dentro de terrain-chronicle")
    parser.add_argument("--fotos", action="store_true", help="Usa as fotos diárias da pasta de logs")
    parser.add_argument("--momentos", type=int, default=8, help="Linhas da linha do tempo")
    parser.add_argument("--desde", type=int, help="Primeiro quadro da comparação")
    parser.add_argument("--ate", type=int, help="Último quadro da comparação")
    parser.add_argument("--saida", type=Path, help="Grava o Markdown neste arquivo")
    parser.add_argument("--json", type=Path, help="Grava os números neste arquivo")
    args = parser.parse_args(argv)
    folder = None if args.fotos else args.pasta or newest_chronicle(args.jogo, args.mundo, args.colonia)
    if folder:
        record = read_chronicle(folder, args.momentos, args.desde, args.ate)
        if not record.marks:
            add_marks(record, args.jogo / "logs", folder.name[:8])
    else:
        if not args.fotos:
            print(f"Sem histórico do terreno em {args.mundo or args.jogo / 'saves'}: a conta usa as fotos diárias.", file=sys.stderr)
        logs, colony = newest_photos(args.jogo, args.colonia)
        if colony is None:
            raise SystemExit("Sem registro do terreno. No jogo, dentro da vila, use /vc terreno_historico ligar.")
        record = read_photos(logs, colony, args.momentos)
    result = evaluate(record)
    text = markdown(result)
    if args.saida:
        args.saida.write_text(text, encoding="utf-8", newline="\n")
    if args.json:
        args.json.write_text(json.dumps(result, ensure_ascii=False, indent=1), encoding="utf-8", newline="\n")
    sys.stdout.reconfigure(encoding="utf-8") if hasattr(sys.stdout, "reconfigure") else None
    print(text)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
