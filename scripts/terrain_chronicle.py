"""Histórico e simulação de terreno da vila, em modo somente leitura (ADR-090)."""

import argparse
from bisect import bisect_left, bisect_right
from collections import defaultdict, deque
from dataclasses import dataclass
import gzip
import heapq
import json
from pathlib import Path


UNIT = 16
CARDINAL = ((1, 0), (0, 1), (-1, 0), (0, -1))
PAIRS = ((1, 0), (0, 1), (1, 1), (1, -1))
MAX_SEARCH = 100_000


@dataclass(frozen=True)
class Floor:
    x: int
    z: int
    y: int
    rise: int
    axis: str = ""


def frames(folder, stop=None):
    """Reconstrói bases e deltas, recusando saltos na cadeia."""
    previous = 0
    identity = None
    columns = []
    for file in sorted(folder.glob("*.json.gz")):
        with gzip.open(file, "rt", encoding="utf-8") as stream:
            frame = json.load(stream)
        revision = frame["revision"]
        if stop is not None and revision > stop:
            return
        if frame["version"] != 1 or revision <= previous:
            raise ValueError(f"Formato ou ordem inválida em {file.name}")
        current_identity = frame["colony"], frame["dimension"]
        if identity is not None and current_identity != identity:
            raise ValueError(f"Colônia ou dimensão mudou em {file.name}")
        identity = current_identity
        bounds = frame["layout"]["bounds"]
        count = (bounds["maxX"] - bounds["minX"] + 1) * (bounds["maxZ"] - bounds["minZ"] + 1)
        before = columns if previous and len(columns) == count and bounds == previous_bounds else [None] * count
        if not frame["previous"]:
            columns = [None] * count
        elif frame["previous"] != previous or len(columns) != count or bounds != previous_bounds:
            raise ValueError(f"Base ausente ou limites incompatíveis em {file.name}")
        changed = set()
        for column in frame.pop("changes"):
            index = column["index"]
            if index in changed or not 0 <= index < count:
                raise ValueError(f"Índice de coluna inválido em {file.name}")
            changed.add(index)
            # A marca da vila vive na memória do jogo e some ao reabrir o save: aqui ela soma (Regra 701).
            column["by"] = column.get("by", 0) | (before[index] or {}).get("by", 0)
            columns[index] = column
        if not frame["previous"] and len(changed) != count:
            raise ValueError(f"Fotografia inicial incompleta em {file.name}")
        previous = revision
        previous_bounds = bounds
        yield frame, tuple(columns), changed


def location(bounds, index):
    depth = bounds["maxZ"] - bounds["minZ"] + 1
    return bounds["minX"] + index // depth, bounds["minZ"] + index % depth


def raw_floors(x, z, column):
    return tuple(Floor(x, z, item["y16"], item["rise16"], item["axis"]) for item in column["floors"])


def can_cross(a, b):
    """Passo cardeal nos dois sentidos, com folga no lado baixo."""
    dx, dz = abs(a.x - b.x), abs(a.z - b.z)
    if dx + dz != 1:
        return False
    axis = "x" if dx else "z"
    if a.axis not in ("", axis) or b.axis not in ("", axis):
        return False
    low, high = (a, b) if a.y <= b.y else (b, a)
    return high.y - low.y <= min(UNIT, low.rise)


def walk(floors, origin):
    seen = set()
    queue = deque([origin] if origin else [])
    while queue:
        here = queue.popleft()
        if here in seen:
            continue
        seen.add(here)
        for dx, dz in CARDINAL:
            queue.extend(other for other in floors.get((here.x + dx, here.z + dz), ())
                         if other not in seen and can_cross(here, other))
    return seen


def closest(candidates, x, z, y, radius, vertical=UNIT):
    nearby = (item for dx in range(-radius, radius + 1) for dz in range(-radius, radius + 1)
              for item in candidates.get((x + dx, z + dz), ())
              if abs(dx) + abs(dz) <= radius and abs(item.y - y) <= vertical)
    return min(nearby, key=lambda item: (abs(item.x - x) + abs(item.z - z), abs(item.y - y)),
               default=None)


def grade_alerts(ground):
    marked = set()
    total = 0
    for (x, z), y in ground.items():
        for dx, dz in PAIRS:
            other = x + dx, z + dz
            if other in ground and abs(ground[other] - y) >= 2:
                marked.update(((x, z), other))
                total += 1
    return marked, total


def inside(x, z, structure):
    return (structure["min"]["x"] <= x <= structure["max"]["x"]
            and structure["min"]["z"] <= z <= structure["max"]["z"])


def analyze(frame, columns, planned=None):
    """Certifica a janela medida no modelo conservador, com pendências explícitas."""
    layout = frame["layout"]
    bounds = layout["bounds"]
    floors, ground, outdoor = {}, {}, {}
    lots = defaultdict(list)
    entrances = []
    outdoor_gaps = []
    known = 0
    for index, column in enumerate(columns):
        if not column or not column["known"]:
            continue
        known += 1
        x, z = location(bounds, index)
        available = raw_floors(x, z, column)
        y = column.get("ground")
        if planned and (x, z) in planned:
            new = planned[x, z]
            y = new.y // UNIT - 1
            available = (new,)
        floors[x, z] = available
        if y is not None:
            ground[x, z] = y
        outdoor_dry = not column["fluids"] and not any(inside(x, z, box) for box in layout["structures"])
        if outdoor_dry:
            if y is not None:
                outdoor[x, z] = y
            if not available:
                outdoor_gaps.append((x, y, z))
        for door in column["entrances"]:
            entrances.append(((x, door["y"], z, door["structure"]), available))
    center = layout["center"]
    origin = closest(floors, center["x"], center["z"], center["y"] * UNIT, 4, 4 * UNIT)
    reached = walk(floors, origin)
    doors = [(*door, any(floor in reached and floor.y // UNIT == door[1] for floor in candidates))
             for door, candidates in entrances]
    missing_doors = [door[:4] for door in doors if not door[-1]]
    missing_road = [(tile["x"], tile["y"], tile["z"]) for tile in layout["road"]
                    if not any(floor in reached and 0 < floor.y - tile["y"] * UNIT <= UNIT
                               for floor in floors.get((tile["x"], tile["z"]), ()))]
    for floor in reached:
        lots[floor.x, floor.z].append(floor)
    missing_structures = [box["id"] for box in layout["structures"] if box["finished"] and box["type"] != "village"
                          and not any(box["min"]["y"] * UNIT <= floor.y <= (box["max"]["y"] + 1) * UNIT
                                      for x in range(max(bounds["minX"], box["min"]["x"]),
                                                     min(bounds["maxX"], box["max"]["x"]) + 1)
                                      for z in range(max(bounds["minZ"], box["min"]["z"]),
                                                     min(bounds["maxZ"], box["max"]["z"]) + 1)
                                      for floor in lots.get((x, z), ()))]
    total = sum(len(items) for items in floors.values())
    steep, pairs = grade_alerts(ground)
    _, circulation_pairs = grade_alerts(outdoor)
    unknown = len(columns) - known
    if not frame["stable"] or unknown or not layout["roadPublished"]:
        status = "pendente"
    elif (not origin or len(reached) != total or missing_doors or missing_road
          or missing_structures or circulation_pairs or outdoor_gaps):
        status = "com bloqueios"
    else:
        status = "conforme no modelo"
    return dict(status=status, unknown=unknown, ground=ground, floors=floors, origin=origin, reached=reached,
                total=total, steep=steep, pairs=pairs, circulation_pairs=circulation_pairs, doors=doors,
                outdoor_gaps=outdoor_gaps, outdoor=outdoor,
                missing_doors=missing_doors, missing_road=missing_road, missing_structures=missing_structures)


def editable_columns(frame, columns):
    bounds = frame["layout"]["bounds"]
    protected = {(tile["x"], tile["z"]) for tile in frame["layout"]["road"]}
    for index, column in enumerate(columns):
        if not column or not column["known"] or column["fluids"]:
            x, z = location(bounds, index)
            protected.add((x, z))
            protected.update((x + dx, z + dz) for dx, dz in CARDINAL)
    return {location(bounds, index): column["edits"] for index, column in enumerate(columns)
            if column and column["known"] and column["edits"] and location(bounds, index) not in protected}


def simulate(frame, columns, measured, target=None):
    """Procura uma ligação de menor volume no conjunto limitado de alturas candidatas."""
    if not frame["stable"]:
        return {"status": "quadro mudou durante a medição"}
    origin = measured["origin"]
    if origin is None:
        return {"status": "sem ponto de partida verificado"}
    floors = measured["floors"]
    reached = measured["reached"]
    if target is None:
        missing = [item for group in floors.values() for item in group if item not in reached]
        if not missing:
            return {"status": "sem piso isolado para simular"}
        entrances = {(x, z, y) for x, y, z, _ in measured["missing_doors"]}
        destination = min(missing, key=lambda item: ((item.x, item.z, item.y // UNIT) not in entrances,
                                                     abs(item.x - origin.x) + abs(item.z - origin.z),
                                                     item.x, item.z, item.y))
    else:
        x, y, z = target
        destination = closest(floors, x, z, y * UNIT, 0, UNIT - 1)
        if destination is None:
            return {"status": "destino sem piso verificado"}
    goal = [destination.x, destination.y / UNIT, destination.z]
    if destination in reached:
        return {"status": "destino já alcançado", "target": goal}
    minimum = (abs(destination.y - origin.y) + UNIT - 1) // UNIT
    options = {point: tuple((floor, 0) for floor in items) for point, items in floors.items()}
    for point, changes in editable_columns(frame, columns).items():
        floor = floors[point][0]
        if floor in (origin, destination):
            continue
        options[point] += tuple((Floor(floor.x, floor.z, floor.y + change * UNIT, UNIT), change)
                                for change in changes)
    parents = {origin: (None, 0)}
    best = {origin: (0, 0)}
    order = 0
    queue = [(0, 0, order, origin)]
    while queue and len(best) <= MAX_SEARCH:
        volume, steps, _, here = heapq.heappop(queue)
        if (volume, steps) != best[here]:
            continue
        if here == destination:
            route = {}
            while here is not None:
                parent, change = parents[here]
                point = here.x, here.z
                if point in route:
                    return {"status": "rota precisa de duas alturas na mesma coluna", "target": goal}
                route[point] = here, change
                here = parent
            edits = {point: floor for point, (floor, change) in route.items() if change}
            forecast = analyze(frame, columns, edits)
            if destination not in forecast["reached"]:
                return {"status": "a ligação não passou na conferência da previsão", "target": goal}
            return dict(status="ligação prevista", target=goal, minimum=minimum, steps=steps,
                        cut=sum(-change for _, change in route.values() if change < 0),
                        fill=sum(change for _, change in route.values() if change > 0),
                        edits=[[x, z, floor.y / UNIT, change] for (x, z), (floor, change) in route.items() if change],
                        reached=len(forecast["reached"]), remaining_grade=forecast["circulation_pairs"])
        for dx, dz in CARDINAL:
            for other, change in options.get((here.x + dx, here.z + dz), ()):
                if not can_cross(here, other):
                    continue
                cost = volume + abs(change), steps + 1
                if other not in best or cost < best[other]:
                    order += 1
                    best[other], parents[other] = cost, (here, change)
                    heapq.heappush(queue, (*cost, order, other))
    return {"status": "limite da busca atingido" if queue else "sem ligação no cenário medido",
            "target": goal, "minimum": minimum}


def constrain_heights(values, choices, ceiling):
    """Propaga limites pela vizinhança de oito colunas, com alturas discretas."""
    direction = 1 if ceiling else -1
    queue = [(direction * height, point) for point, height in values.items()]
    heapq.heapify(queue)
    while queue:
        priority, point = heapq.heappop(queue)
        height = direction * priority
        if height != values[point]:
            continue
        x, z = point
        for dx, dz in PAIRS:
            for sign in (-1, 1):
                other = x + sign * dx, z + sign * dz
                if other not in values or direction * (values[other] - height) <= 1:
                    continue
                allowed = choices[other]
                if ceiling:
                    index = bisect_right(allowed, height + 1) - 1
                    if index < 0:
                        return point, other
                else:
                    index = bisect_left(allowed, height - 1)
                values[other] = allowed[index]
                heapq.heappush(queue, (direction * values[other], other))
    return None


def simulate_area(frame, columns, measured):
    """Propõe alturas compatíveis da área seca e confere todos os acessos no cenário resultante."""
    if not frame["stable"] or measured["unknown"]:
        return {"status": "aguardando uma medição completa e estável"}
    outdoor = measured["outdoor"]
    editable = editable_columns(frame, columns)
    choices = {point: sorted({height, *(height + change for change in editable.get(point, ()))})
               for point, height in outdoor.items()}
    ceiling = {point: levels[-1] for point, levels in choices.items()}
    conflict = constrain_heights(ceiling, choices, ceiling=True)
    if conflict:
        return dict(status="limites de corte e aterro impedem nivelar toda a área seca", conflict=conflict)
    allowed = {point: levels[:bisect_right(levels, ceiling[point])] for point, levels in choices.items()}
    heights = {point: min(height, ceiling[point]) for point, height in outdoor.items()}
    constrain_heights(heights, allowed, ceiling=False)
    difference = {point: height - outdoor[point] for point, height in heights.items() if height != outdoor[point]}
    edits = {point: Floor(*point, (heights[point] + 1) * UNIT, UNIT) for point in difference}
    forecast = analyze(frame, columns, edits)
    return dict(status=forecast["status"], cut=sum(-change for change in difference.values() if change < 0),
                fill=sum(change for change in difference.values() if change > 0),
                edits=[[x, z, floor.y / UNIT, difference[x, z]] for (x, z), floor in edits.items()],
                reached=len(forecast["reached"]), remaining_grade=forecast["circulation_pairs"],
                missing=forecast["missing_doors"], missingRoad=forecast["missing_road"],
                missingStructures=forecast["missing_structures"], gaps=len(forecast["outdoor_gaps"]))


def view_data(frame, columns, changed, target):
    result = analyze(frame, columns)
    plan = simulate(frame, columns, result, target)
    reasons = []
    if not frame["stable"]:
        reasons.append("a superfície ou o grafo mudou entre leituras")
    if not frame["layout"]["roadPublished"]:
        reasons.append("grafo de ruas ainda sem publicação")
    gaps = {(x, z) for x, _, z in result["outdoor_gaps"]}
    bounds = frame["layout"]["bounds"]
    cells = []
    for index, column in enumerate(columns):
        x, z = location(bounds, index)
        point = x, z
        if not column or not column["known"]:
            cells.append(None)
            continue
        levels = [[floor.y / UNIT, floor in result["reached"]] for floor in result["floors"][point]]
        flags = int(any(linked for _, linked in levels)) | (2 if point in result["steep"] else 0)
        flags |= 4 if any(fluid["type"] == "water" for fluid in column["fluids"]) else 0
        flags |= 8 if any(fluid["type"] == "lava" for fluid in column["fluids"]) else 0
        flags |= 16 if index in changed else 0
        flags |= 32 if point in gaps else 0
        flags |= 64 if column.get("by", 0) & 1 else 0
        flags |= 128 if column.get("by", 0) & 2 else 0
        cells.append([column.get("ground"), column.get("top"), flags,
                      levels,
                      [column["low"], column["runs"]]])
    return dict(player=sum(bool(cell and cell[2] & 64) for cell in cells),
                village=sum(bool(cell and cell[2] & 128) for cell in cells),
                playerSteps=sum(bool(cell and cell[2] & 64 and cell[2] & 2) for cell in cells),
                revision=frame["revision"], time=frame["recordedAt"], ticks=[frame["firstTick"], frame["lastTick"]],
                bounds=bounds, cells=cells, structures=frame["layout"]["structures"], status=result["status"],
                unknown=result["unknown"], pending=reasons, reached=len(result["reached"]), total=result["total"],
                steep=result["pairs"], circulation=result["circulation_pairs"], doors=result["doors"],
                missing=result["missing_doors"], gaps=len(gaps), missingRoad=result["missing_road"],
                missingStructures=result["missing_structures"], plan=plan, area=simulate_area(frame, columns, result))


PAGE = r"""<!doctype html>
<html lang="pt-BR">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width">
<title>Terreno da vila</title>
<style>
body{font:16px system-ui;color:#1d2f27;background:#f4f4e9;margin:2rem auto;padding:0 1rem;max-width:76rem}
label{display:inline-block;margin:0 1rem 0.5rem 0}select{font:inherit}canvas{display:block;image-rendering:pixelated;
width:min(100%,66rem);height:auto;background:#cdd1c9;border:1px solid #536451;cursor:crosshair}
summary{cursor:pointer}pre{white-space:pre-wrap}#position{min-height:1.4rem}
</style>
<h1>Terreno da vila</h1>
<label>Quadro <select id="revision"></select></label>
<label>Mostrar <select id="layer"><option value="soil">Altura do solo</option><option value="top">Topo dos blocos</option>
<option value="walk">Alcance a pé</option><option value="change">Mudanças do quadro</option>
<option value="who">Quem mexeu no solo</option>
<option value="plan">Previsão de uma rota</option>
<option value="area">Previsão da área toda</option></select></label>
<p id="status"></p>
<canvas id="map" aria-label="Mapa da vila. Norte no topo."></canvas>
<p id="position" aria-live="polite">Aponte para o mapa para ver a coluna.</p>
<p>Azul: água · Vermelho: degrau de 2 ou mais · Laranja: lava · Cinza: sem leitura · Contorno: estrutura.
No alcance, verde indica piso ligado ao centro. Na previsão, laranja claro indica corte e lilás indica aterro.
Em quem mexeu, roxo indica o jogador e marrom indica a vila. Uma ponte pode ter piso acima da água.</p>
<details><summary>Entradas, ruas e previsão</summary><pre id="details"></pre></details>
<details><summary>Blocos da coluna selecionada</summary><pre id="blocks">Clique em uma coluna no mapa.</pre></details>
<script id="data" type="application/json">__DATA__</script>
<script>
const reviews = JSON.parse(document.getElementById("data").textContent);
const selector = document.getElementById("revision"), layer = document.getElementById("layer");
const canvas = document.getElementById("map"), ctx = canvas.getContext("2d");
const status = document.getElementById("status"), details = document.getElementById("details");
for (const [i, row] of reviews.entries()) selector.add(new Option(row.revision + " · " + row.time, i));
selector.value = reviews.length - 1;
let current, depth, width, preview;
const cell = (x,z) => current.cells[x * depth + z];
function draw(){
  current = reviews[Number(selector.value)];
  document.getElementById("blocks").textContent="Clique em uma coluna no mapa.";
  const b = current.bounds, mode = layer.value;
  width = b.maxX - b.minX + 1; depth = b.maxZ - b.minZ + 1;
  canvas.width = width; canvas.height = depth;
  const plan = mode === "area" ? current.area : current.plan;
  preview = new Map((plan.edits || []).map(([x,z,y,d]) => [(x-b.minX)*depth+z-b.minZ,[y,d]]));
  let min = Infinity, max = -Infinity;
  const height = c => c?.[mode === "top" ? 1 : 0];
  for (const c of current.cells) {const y = height(c); if (y != null) {min=Math.min(min,y);max=Math.max(max,y);}}
  for(let x=0;x<width;x++) for(let z=0;z<depth;z++){
    const c=cell(x,z), y=height(c), f=c?.[2]||0, edit=preview.get(x*depth+z);
    const hue=110-52*(y-min)/Math.max(1,max-min);
    let color=y==null?"#9fa49f":`hsl(${hue} 34% 55%)`;
    if(mode==="walk" && c) color=(f&1)?"#61945a":(c[3].length || f&32)?"#b34e45":"#ddd9cb";
    if(mode==="change" && c) color=(f&16)?"#be8355":"#deddd3";
    if(mode==="who" && c) color=(f&64)?"#7a4fa3":(f&128)?"#a9855a":"#deddd3";
    const plain=mode==="change" || mode==="who";
    if(mode!=="walk" && !plain && (f&2)) color="#b34e45";
    if(!plain && f&4 && !(mode==="walk" && f&1)) color="#477db0";
    if(!plain && f&8) color="#d36b29";
    if((mode==="plan" || mode==="area") && edit) color=edit[1]<0?"#e8a354":"#9e6ac0";
    ctx.fillStyle=color; ctx.fillRect(x,z,1,1);
  }
  ctx.strokeStyle="#272f2a"; ctx.lineWidth=0.4;
  for(const box of current.structures) ctx.strokeRect(box.min.x-b.minX,box.min.z-b.minZ,
      box.max.x-box.min.x+1,box.max.z-box.min.z+1);
  const coords = rows => rows.length ? rows.map(row => row.slice(0,3).join(", ")).join("\n") : "nenhuma";
  ctx.fillStyle="#4b1935";
  for(const [x,,z,,reachable] of current.doors) {
    ctx.fillStyle=reachable?"#254935":"#4b1935";
    ctx.fillRect(x-b.minX,z-b.minZ,1,1);
  }
  status.textContent=`${current.status} · ${current.reached}/${current.total} pisos ligados · ${current.gaps} colunas secas sem piso · ${current.unknown} colunas pendentes · ${current.circulation} degraus no solo de circulação · tiques ${current.ticks.join(" a ")}.`;
  details.textContent=`Colunas mexidas pelo jogador: ${current.player}, ${current.playerSteps} delas com degrau de 2 ou mais · Mexidas pela vila: ${current.village}\nEntradas medidas: ${current.doors.length}\nEntradas sem acesso:\n${coords(current.missing)}\n\nRuas sem acesso:\n${coords(current.missingRoad)}\n\nEstruturas sem piso ligado: ${current.missingStructures.join(", ")||"nenhuma"}\n\nPrevisão: ${plan.status}`;
  if(current.pending.length) details.textContent+="\nMedição pendente. "+current.pending.join(" · ");
  if(plan.target) details.textContent+="\nDestino: "+plan.target.join(", ");
  if(plan.conflict) details.textContent+="\nPrimeiro conflito de altura em X, Z: "+coords(plan.conflict);
  if(mode==="area" && plan.missing) details.textContent+="\nEntradas que seguem sem acesso:\n"+coords(plan.missing)
    +"\nRuas que seguem sem acesso:\n"+coords(plan.missingRoad)
    +"\nEstruturas ainda isoladas: "+(plan.missingStructures.join(", ")||"nenhuma")
    +"\nColunas secas ainda sem piso: "+plan.gaps;
  if(plan.cut!=null) details.textContent+=`\nCorte: ${plan.cut} blocos · Aterro: ${plan.fill} blocos · Pisos ligados na previsão: ${plan.reached} · Degraus de circulação restantes: ${plan.remaining_grade}`;
}
function pointAt(event) {
  const rect=canvas.getBoundingClientRect(), x=Math.floor((event.clientX-rect.left)*width/rect.width),
        z=Math.floor((event.clientY-rect.top)*depth/rect.height);
  return x>=0 && x<width && z>=0 && z<depth ? [x,z] : null;
}
canvas.onpointermove = event => {
  const point=pointAt(event);
  if(!point) return;
  const [x,z]=point;
  const b=current.bounds,c=cell(x,z), edit=preview.get(x*depth+z);
  document.getElementById("position").textContent=`X ${b.minX+x}, Z ${b.minZ+z} · `+
    (c?`Solo ${c[0]??"sem leitura de solo"} · Topo ${c[1]??"sem bloco"} · Pisos ${c[3].map(([y,linked])=>y+(linked?" ligado":" isolado")).join(", ")||"nenhum"}`:"sem leitura")+
    (c?.[2]&64?" · Mexido pelo jogador":"")+(c?.[2]&128?" · Mexido pela vila":"")+(edit?` · Piso previsto ${edit[0]}`:"");
};
canvas.onclick = event => {
  const point=pointAt(event);
  if(!point) return;
  const [x,z]=point, c=cell(x,z), b=current.bounds;
  const title="X "+(b.minX+x)+", Z "+(b.minZ+z)+"\n";
  const blockList=document.getElementById("blocks");
  blockList.closest("details").open=true;
  if(!c) {
    blockList.textContent=title+"Sem leitura.";
    return;
  }
  let [y,runs]=c[4];
  const lines=runs.map(run=>{
    const from=y;
    y+=run.length;
    return "Y "+(y-1===from ? from : from+" a "+(y-1))+" · "+run.state;
  });
  blockList.textContent=title+lines.join("\n");
};
selector.onchange=layer.onchange=draw; draw();
</script>
</html>
"""


def main(argv=None):
    parser = argparse.ArgumentParser(description="Abre o histórico do terreno de uma vila fora do jogo.")
    parser.add_argument("pasta", type=Path, help="Pasta da colônia dentro de terrain-chronicle")
    parser.add_argument("--saida", type=Path, default=Path("terreno-historico.html"))
    parser.add_argument("--ultimos", type=int, default=5, help="Número de quadros no relatório")
    parser.add_argument("--revisao", type=int, help="Encerra o relatório neste número de quadro")
    parser.add_argument("--destino", type=int, nargs=3, metavar="COORD", help="Destino da previsão na ordem X Y Z")
    args = parser.parse_args(argv)
    if args.ultimos < 1 or not args.pasta.is_dir():
        parser.error("Informe uma pasta válida e ao menos um quadro.")
    selected = deque(maxlen=args.ultimos)
    try:
        selected.extend(frames(args.pasta, args.revisao))
        if not selected or (args.revisao is not None and selected[-1][0]["revision"] != args.revisao):
            parser.error("Nenhum quadro correspondente na pasta. Aguarde o fim da primeira medição.")
        rows = [view_data(*item, args.destino) for item in selected]
        data = json.dumps(rows, ensure_ascii=False, separators=(",", ":")).replace("<", "\\u003c")
        args.saida.write_text(PAGE.replace("__DATA__", data), encoding="utf-8")
    except (OSError, ValueError, KeyError, TypeError) as failure:
        parser.error(str(failure))
    print(args.saida.resolve())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
