"""Simulação estática das cadeias produtivas (fase 7 da auditoria Road to 1.0).

Pergunta: com só o que os ofícios conseguem obter e fabricar, a vila consegue os materiais de cada construção do mod,
em cada bioma? Não roda o jogo. Lê:

- `machine-readable/chain-sources.json`: de onde vem cada item cru (por ofício e bioma), que receitas cada ofício
  pode fazer e onde o mod faz item aparecer sem origem física. Extraído do código do mod por leitura (fase 7);
- receitas e tags de item do Minecraft 1.21.1, direto do jar `minecraft-merged` do cache do Loom;
- receitas do próprio mod em `src/main/resources/data/villagecolony/recipe`;
- as estruturas `.nbt` em `src/main/resources/data/villagecolony/structure/` (pasta de bioma = só aquele bioma).

Saída: `machine-readable/chain-simulation-depth<N>.json`, e um resumo no terminal.

Limites (repetidos no relatório): profundidade de rota como no `SupplyRoutes` (`max_route_depth`); a troca de
madeira e pedra do `BiomeBlockSwap` é aplicada às estruturas genéricas, mas a do `ConstructionPalette` (terracota,
material de pé no lugar) não; quantidade não é simulada, só a possibilidade; receita é aceita se o ofício pode fazê-la pelos padrões do JSON.

Uso: python -I scripts/audit/chain_sim.py [caminho-do-jar|-] [profundidade] [fisico|aparecer]
(`-` acha o jar no cache do Loom; a profundidade padrão é a do JSON. Rode 5, a do planejador, e 2, a da
execução em `ColonySupply.RECIPE_DEPTH`.)
"""
from __future__ import annotations

import fnmatch
import gzip
import io
import json
import struct
import sys
import zipfile
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'docs' / 'audit' / 'road-to-1.0' / 'machine-readable'
STRUCTURES = ROOT / 'src' / 'main' / 'resources' / 'data' / 'villagecolony' / 'structure'
MOD_RECIPES = ROOT / 'src' / 'main' / 'resources' / 'data' / 'villagecolony' / 'recipe'
JAR_GLOB = '.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.21.1*/*.jar'

IGNORED_BLOCKS = {
    'air', 'cave_air', 'void_air', 'structure_void', 'jigsaw', 'structure_block', 'water', 'lava', 'fire',
    'soul_fire', 'light', 'barrier', 'bubble_column', 'moving_piston', 'piston_head',
}
# Blocos que não se obtêm como item comum; contam como "natural do lugar", não como material da obra.
NATURAL_DECOR = {
    'grass_block', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'dirt_path', 'farmland', 'snow',
    'mycelium', 'podzol', 'dead_bush', 'seagrass', 'tall_seagrass', 'kelp', 'kelp_plant', 'vine',
}
BLOCK_TO_ITEM = {
    'wheat': 'wheat_seeds', 'carrots': 'carrot', 'potatoes': 'potato', 'beetroots': 'beetroot_seeds',
    'melon_stem': 'melon_seeds', 'pumpkin_stem': 'pumpkin_seeds', 'attached_melon_stem': 'melon_seeds',
    'attached_pumpkin_stem': 'pumpkin_seeds', 'redstone_wire': 'redstone', 'tripwire': 'string',
    'cocoa': 'cocoa_beans', 'sweet_berry_bush': 'sweet_berries', 'torchflower_crop': 'torchflower_seeds',
    'bamboo_sapling': 'bamboo', 'cave_vines': 'glow_berries', 'cave_vines_plant': 'glow_berries',
    'wall_torch': 'torch', 'soul_wall_torch': 'soul_torch', 'redstone_wall_torch': 'redstone_torch',
    'villagecolony:colony_wall_torch': 'villagecolony:colony_torch',
}


# ---------------------------------------------------------------- NBT
def _read_nbt(stream):
    def rd(n):
        return stream.read(n)

    def string():
        (n,) = struct.unpack('>H', rd(2))
        return rd(n).decode('utf-8', 'replace')

    def payload(tag):
        if tag == 1:
            return struct.unpack('>b', rd(1))[0]
        if tag == 2:
            return struct.unpack('>h', rd(2))[0]
        if tag == 3:
            return struct.unpack('>i', rd(4))[0]
        if tag == 4:
            return struct.unpack('>q', rd(8))[0]
        if tag == 5:
            return struct.unpack('>f', rd(4))[0]
        if tag == 6:
            return struct.unpack('>d', rd(8))[0]
        if tag == 7:
            (n,) = struct.unpack('>i', rd(4))
            return rd(n)
        if tag == 8:
            return string()
        if tag == 9:
            (inner,) = struct.unpack('>b', rd(1))
            (n,) = struct.unpack('>i', rd(4))
            return [payload(inner) for _ in range(n)]
        if tag == 10:
            out = {}
            while True:
                (t,) = struct.unpack('>b', rd(1))
                if t == 0:
                    return out
                name = string()
                out[name] = payload(t)
        if tag == 11:
            (n,) = struct.unpack('>i', rd(4))
            return list(struct.unpack(f'>{n}i', rd(4 * n)))
        if tag == 12:
            (n,) = struct.unpack('>i', rd(4))
            return list(struct.unpack(f'>{n}q', rd(8 * n)))
        raise ValueError(f'tag NBT desconhecida {tag}')

    (tag,) = struct.unpack('>b', rd(1))
    string()
    return payload(tag)


def read_structure(path: Path) -> Counter:
    raw = path.read_bytes()
    data = gzip.decompress(raw) if raw[:2] == b'\x1f\x8b' else raw
    nbt = _read_nbt(io.BytesIO(data))
    palette = nbt.get('palette') or (nbt.get('palettes') or [[]])[0]
    counts: Counter = Counter()
    for block in nbt.get('blocks', []):
        entry = palette[block['state']]
        name = entry['Name']
        props = entry.get('Properties', {})
        if props.get('half') == 'upper' or props.get('part') == 'head':
            continue  # porta, planta alta e cama contam uma vez
        amount = 2 if props.get('type') == 'double' and name.endswith('_slab') else 1
        counts[name] += amount
    return counts


def block_to_item(block: str) -> tuple[str | None, str]:
    ns, _, path = block.partition(':')
    if ns == 'minecraft' and path in IGNORED_BLOCKS:
        return None, 'ignorado'
    if ns == 'minecraft' and path in NATURAL_DECOR:
        return None, 'natural'
    if block in BLOCK_TO_ITEM:
        return BLOCK_TO_ITEM[block], 'item'
    if ns == 'minecraft' and path in BLOCK_TO_ITEM:
        return 'minecraft:' + BLOCK_TO_ITEM[path], 'item'
    if path.startswith('potted_'):
        return 'minecraft:flower_pot', 'item'
    for wall, item in (('_wall_hanging_sign', '_hanging_sign'), ('_wall_sign', '_sign'), ('_wall_banner', '_banner'),
                       ('_wall_fan', '_fan')):
        if path.endswith(wall):
            return f'{ns}:{path[:-len(wall)]}{item}', 'item'
    return block, 'item'


# A troca de bioma (core/construction/model/BiomeBlockSwap.java): toda madeira vira a da vila e o pedregulho troca com
# o arenito, nas formas "", _slab, _stairs e _wall. Vale para estrutura fora das pastas de bioma (BiomeBlueprints.applies).
WOODS = ('dark_oak', 'oak', 'spruce', 'birch', 'jungle', 'acacia', 'mangrove', 'cherry')
STONES = ('cobblestone', 'sandstone')
STONE_SHAPES = ('', '_slab', '_stairs', '_wall')


def swap(block: str, wood: str, stone: str) -> str:
    ns, _, path = block.partition(':')
    if ns != 'minecraft':
        return block
    for s in STONES:
        for shape in STONE_SHAPES:
            if path == s + shape:
                return f'minecraft:{stone}{shape}'
    for w in WOODS:
        for lead in ('stripped_', ''):
            if path.startswith(lead + w + '_'):
                return f'minecraft:{lead}{wood}_{path[len(lead + w) + 1:]}'
    return block


def village_palette(biome: str, sources) -> tuple[str, str]:
    logs = [d['item'] for d in sources['direct'] if d['profession'] == 'LUMBERJACK' and biome in d['biomes']]
    wood = logs[0].split(':')[1].removesuffix('_log') if logs else 'oak'
    return wood, 'sandstone' if biome == 'desert' else 'cobblestone'


# ---------------------------------------------------------------- receitas
def load_vanilla(jar: Path):
    recipes, tags = [], {}
    with zipfile.ZipFile(jar) as z:
        for name in z.namelist():
            if name.startswith('data/minecraft/recipe/') and name.endswith('.json'):
                recipes.append(json.loads(z.read(name)))
            elif name.startswith('data/minecraft/tags/item/') and name.endswith('.json'):
                tag = 'minecraft:' + name[len('data/minecraft/tags/item/'):-5]
                tags[tag] = json.loads(z.read(name)).get('values', [])
    return recipes, tags


def expand_tag(tag: str, tags: dict, seen=None) -> set[str]:
    seen = seen or set()
    if tag in seen:
        return set()
    seen.add(tag)
    out = set()
    for v in tags.get(tag, []):
        v = v['id'] if isinstance(v, dict) else v
        if v.startswith('#'):
            out |= expand_tag(v[1:], tags, seen)
        else:
            out.add(v)
    return out


def ingredient_options(ing, tags) -> set[str]:
    if isinstance(ing, list):
        out = set()
        for i in ing:
            out |= ingredient_options(i, tags)
        return out
    if isinstance(ing, str):
        return expand_tag(ing[1:], tags) if ing.startswith('#') else {ing}
    if 'item' in ing:
        return {ing['item']}
    if 'tag' in ing:
        return expand_tag(ing['tag'], tags)
    return set()


def normalize(recipe: dict, tags: dict):
    kind = recipe.get('type', '').replace('minecraft:', '')
    result = recipe.get('result')
    if isinstance(result, dict):
        out = result.get('id') or result.get('item')
    else:
        out = result
    if not out:
        return None
    if kind == 'crafting_shaped':
        key = {k: ingredient_options(v, tags) for k, v in recipe.get('key', {}).items()}
        chars = {c for row in recipe.get('pattern', []) for c in row if c != ' '}
        slots = [key[c] for c in chars if c in key]
    elif kind == 'crafting_shapeless':
        slots = [ingredient_options(i, tags) for i in recipe.get('ingredients', [])]
    elif kind in ('smelting', 'stonecutting', 'blasting', 'smoking', 'campfire_cooking'):
        slots = [ingredient_options(recipe.get('ingredient'), tags)]
    else:
        return None
    if any(not s for s in slots):
        return None
    return {'type': kind, 'result': out, 'slots': slots}


def matches(item: str, patterns: list[str]) -> bool:
    short = item.split(':', 1)[-1]
    return any(fnmatch.fnmatch(item, p) or fnmatch.fnmatch(short, p) for p in patterns)


# ---------------------------------------------------------------- simulação
def simulate(biome, sources, recipes, seeded=()):
    depth = {i: 0 for i in seeded}
    for d in sources['direct']:
        if '*' in d['biomes'] or biome in d['biomes']:
            depth[d['item']] = 0
    strip = sources.get('strip_log', {}).get('allowed')
    limit = sources.get('max_route_depth', 5)
    stations = sources['crafting']
    by = {}
    changed = True
    while changed:
        changed = False
        for r in recipes:
            res = r['result']
            if res in depth:
                continue
            maker = next((name for name, s in stations.items()
                          if r['type'] in s.get('allow_types', [])
                          and matches(res, s.get('allow_result_patterns', ['*']))
                          and not matches(res, s.get('deny_result_patterns', []))), None)
            if maker is None:
                continue
            ds = []
            for slot in r['slots']:
                got = [depth[i] for i in slot if i in depth]
                if not got:
                    break
                ds.append(min(got))
            else:
                d = 1 + max(ds, default=0)
                if d <= limit:
                    depth[res] = d
                    by[res] = maker
                    changed = True
        if strip:
            for item in list(depth):
                short = item.split(':', 1)[-1]
                if short.endswith(('_log', '_wood', '_stem', '_hyphae')) and not short.startswith('stripped_'):
                    s = f'minecraft:stripped_{short}'
                    if s not in depth:
                        depth[s] = depth[item] + 1
                        by[s] = 'STRIP'
                        changed = True
    return depth, by


def appear_patterns(raw: str) -> list[str]:
    """`minecraft:a|b|<texto livre>|*_dye` -> ['minecraft:a', 'minecraft:b', '*_dye'] (o texto entre <> é descartado)."""
    out = []
    for part in raw.split('|'):
        part = part.strip()
        if not part or part.startswith('<'):
            continue
        out.append(part if ':' in part or part.startswith('*') else 'minecraft:' + part)
    return out


def appears(item: str, biome: str, sources) -> list[str]:
    """Mecanismos ESPECÍFICOS que fazem o item aparecer. A rede genérica (padrão "*") fica de fora: ela cobre tudo."""
    return [a['mechanism'] for a in sources.get('appear', [])
            if a['item_pattern'].strip() != '*'
            and ('*' in a.get('biomes', ['*']) or biome in a.get('biomes', []))
            and matches(item, appear_patterns(a['item_pattern']))]


def generic_net(sources) -> list[str]:
    return [a['mechanism'] for a in sources.get('appear', []) if a['item_pattern'].strip() == '*']


def main(argv):
    jar = Path(argv[0]) if argv and argv[0] != '-' else next(Path.home().glob(JAR_GLOB), None)
    if jar is None or not jar.exists():
        print('jar do Minecraft não encontrado; passe o caminho')
        return 2
    sources = json.loads((OUT / 'chain-sources.json').read_text(encoding='utf-8'))
    vanilla, tags = load_vanilla(jar)
    mod = [json.loads(p.read_text(encoding='utf-8')) for p in MOD_RECIPES.glob('*.json')]
    recipes = [r for r in (normalize(x, tags) for x in vanilla + mod) if r]
    # Ofício que também fabrica por bancada uma família (o fundidor faz vidro e metal: CraftFamily).
    for name, station in list(sources['crafting'].items()):
        if isinstance(station.get('also_crafts'), dict):
            sources['crafting'][name + '_CRAFT'] = station['also_crafts']
    # Receitas do próprio mod que não são receita do jogo (britador do pedreiro, ValueGoods, lã do pastor…): entram
    # como receita de um ingrediente, feitas pelo ofício que o JSON nomeia.
    for m in sources.get('mod_recipes', []):
        src, dst = m['in'].split(' x')[0].strip(), m['out'].split(' x')[0].strip()
        if '<' in src or '<' in dst:
            continue
        # Estação própria: os padrões de nome do ofício servem às receitas do jogo, não às do mod.
        sources['crafting'].setdefault('MOD_' + m['profession'], {'allow_types': ['mod_' + m['profession']],
                                                                  'allow_result_patterns': ['*']})
        recipes.append({'type': 'mod_' + m['profession'], 'result': 'minecraft:' + dst.removeprefix('minecraft:'),
                        'slots': [{'minecraft:' + src.removeprefix('minecraft:')}]})

    structures = {}
    for path in sorted(STRUCTURES.rglob('*.nbt')):
        rel = path.relative_to(STRUCTURES).as_posix()
        parts = rel.split('/')
        biome = parts[1] if len(parts) == 3 and parts[1] in sources['biomes'] else '*'
        structures[rel] = (biome, read_structure(path))

    limit = int(argv[1]) if len(argv) > 1 else sources.get('max_route_depth', 5)
    # fisico: só fonte física e receita; aparecer: também os itens que um mecanismo ESPECÍFICO faz aparecer.
    mode = argv[2] if len(argv) > 2 else 'fisico'
    sources['max_route_depth'] = limit
    report = {'commit': sources.get('commit'), 'jar': jar.name, 'recipes': len(recipes), 'route_depth': limit, 'mode': mode,
              'generic_net': generic_net(sources), 'biomes': {}}
    specific = sorted({p for a in sources.get('appear', []) if a['item_pattern'].strip() != '*'
                       for p in appear_patterns(a['item_pattern']) if '*' not in p})
    for biome in sources['biomes']:
        depth, by = simulate(biome, sources, recipes, seeded=specific if mode == 'aparecer' else ())
        rows = []
        for rel, (only, counts) in structures.items():
            if only not in ('*', biome):
                continue
            if only == '*':
                wood, stone = village_palette(biome, sources)
                swapped = Counter()
                for block, n in counts.items():
                    swapped[swap(block, wood, stone)] += n
                counts = swapped
            missing, natural = {}, 0
            for block, n in counts.items():
                item, kind = block_to_item(block)
                if kind == 'natural':
                    natural += n
                if item is None or item in depth:
                    continue
                missing[item] = missing.get(item, 0) + n
            rows.append({
                'structure': rel, 'blocks': sum(counts.values()), 'natural_blocks': natural,
                'missing': [{'item': i, 'blocks': n, 'appears_by': appears(i, biome, sources)}
                            for i, n in sorted(missing.items(), key=lambda kv: -kv[1])],
            })
        no_route = Counter()
        for row in rows:
            for m in row['missing']:
                if not m['appears_by']:
                    no_route[m['item']] += m['blocks']
        report['biomes'][biome] = {
            'producible_items': len(depth),
            'structures': len(rows),
            'structures_buildable_without_appear': sum(1 for r in rows if not r['missing']),
            'structures_needing_appear_only': sum(1 for r in rows if r['missing']
                                                  and all(m['appears_by'] for m in r['missing'])),
            'structures_with_item_without_any_route': sum(1 for r in rows
                                                          if any(not m['appears_by'] for m in r['missing'])),
            'items_without_any_route': dict(no_route.most_common()),
            'rows': rows,
        }
        b = report['biomes'][biome]
        print(f"{biome:8} produzíveis={b['producible_items']:4} estruturas={b['structures']:3} "
              f"sozinhas={b['structures_buildable_without_appear']:3} só_com_aparecer={b['structures_needing_appear_only']:3} "
              f"sem_rota={b['structures_with_item_without_any_route']:3}")
    (OUT / f'chain-simulation-{mode}-depth{limit}.json').write_text(json.dumps(report, indent=1, ensure_ascii=False), encoding='utf-8')
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
