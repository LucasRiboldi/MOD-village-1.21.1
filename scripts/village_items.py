"""Gera a lista dos itens que a vila pode criar — ADR-099, Regras 714 e 715.

Lê a versão mais nova do Minecraft (nomes e receitas) e a que o mod usa, e junta cinco origens:

* ``village``: os blocos das vilas geradas pelo jogo, sem as vilas zumbi, nas duas versões;
* ``structure``: os blocos das estruturas do mod, já com a madeira e a pedra de cada bioma, e o que o mod põe por fora;
* ``ingredient``: o que a receita de um deles pede, descendo até o que se recolhe do mundo;
* ``upkeep``: a comida, o adubo, a ferramenta do ofício e a muda do bosque, que não são peça de construção.
* ``variation``: a mesma peça em toda madeira, pedra e cor que a vila consegue fazer com o que recolhe.

``family`` diz de que variação o item é (``wood``, ``stone`` ou ``colour``), seja qual for a origem dele: é o que as oficinas
guardam além das peças do estilo da vila. O id gravado é o da versão mais nova. ``renamed`` liga o nome antigo ao novo, e ``since`` marca o que a versão do mod
ainda não tem.

Uso:
  python scripts/village_items.py <minecraft-novo.jar> <minecraft-do-mod.jar> [nomes-pt_br.json]

Grava ``src/main/resources/data/villagecolony/stock/village_items.json``, que o mod lê, e a mesma lista para ler em
``docs/technical/Itens-da-vila.md``. Os nomes em português saem do ``pt_br.json`` do jogo; sem ele, fica o id.
"""

from __future__ import annotations

import gzip
import json
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from export_vanilla_village_block_routes import NbtReader  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
MOD_STRUCTURES = ROOT / "src/main/resources/data/villagecolony/structure"
MOD_RECIPES = ROOT / "src/main/resources/data/villagecolony/recipe"
OUT = ROOT / "src/main/resources/data/villagecolony/stock/village_items.json"
DOC = ROOT / "docs/technical/Itens-da-vila.md"
VILLAGES = "data/minecraft/structure/village/"

VILLAGE, STRUCTURE, INGREDIENT, UPKEEP = "village", "structure", "ingredient", "upkeep"
VARIATION = "variation"
WOOD, STONE, COLOUR = "wood", "stone", "colour"

#: Nome que mudou entre a versão do mod e a mais nova.
RENAMED = {"minecraft:chain": "minecraft:iron_chain"}

#: A comida que a reunião da vila reparte, o adubo da plantação, a ferramenta do ofício e a muda do bosque
#: (Regras 132, 217, 271, 310, 537, 785 e 786).
UPKEEP_ITEMS = ["minecraft:bread", "minecraft:bone_meal", "minecraft:cooked_beef", "minecraft:cooked_porkchop",
                "minecraft:cooked_mutton", "minecraft:cooked_chicken", "minecraft:cooked_rabbit",
                "minecraft:iron_axe", "minecraft:iron_pickaxe", "minecraft:iron_hoe", "minecraft:iron_shovel",
                "minecraft:shears", "minecraft:oak_sapling", "minecraft:spruce_sapling", "minecraft:birch_sapling",
                "minecraft:jungle_sapling", "minecraft:acacia_sapling", "minecraft:cherry_sapling",
                "minecraft:dark_oak_sapling", "minecraft:mangrove_propagule",
                # Os pratos do Fazendeiro e o que eles pedem (Regras 785 e 786).
                "minecraft:baked_potato", "minecraft:beetroot_soup", "minecraft:mushroom_stew", "minecraft:rabbit_stew",
                "minecraft:suspicious_stew", "minecraft:cookie", "minecraft:cake", "minecraft:golden_carrot",
                "minecraft:golden_apple", "minecraft:bowl", "minecraft:sugar", "minecraft:sugar_cane", "minecraft:egg",
                "minecraft:milk_bucket", "minecraft:bucket", "minecraft:cocoa_beans", "minecraft:brown_mushroom",
                "minecraft:red_mushroom", "minecraft:gold_nugget", "minecraft:gold_ingot", "minecraft:apple", "minecraft:rabbit",
                "minecraft:dandelion"]

#: A bancada de ofício nasce com a casa e só o jogador a fabrica; o marcador de entrada é do jogador.
NEVER_MADE = ("_bench", "_forge", "_cutter")
PLAYER_ONLY = {"villagecolony:road_marker"}

#: As árvores do mundo de cima, na versão mais nova. A mais longa vem antes: ``dark_oak`` antes de ``oak``.
TREES = ["dark_oak", "pale_oak", "oak", "spruce", "birch", "jungle", "acacia", "cherry", "mangrove", "bamboo", "poplar"]
#: O que toda árvore tem. O bambu tem ainda o mosaico, e a jangada no lugar do barco.
TREE_PIECES = ["log", "wood", "block", "planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor",
               "pressure_plate", "button", "sign", "hanging_sign", "shelf", "boat", "chest_boat", "raft", "chest_raft",
               "mosaic", "mosaic_stairs", "mosaic_slab", "leaves", "sapling"]
#: O que se tira da árvore sem receita; descascar é o machado na tora (Regra 674).
FROM_TREE = ("_log", "_leaves", "_sapling", "bamboo_block", "_wood")

#: As dezesseis cores, com ``light_blue`` e ``light_gray`` antes das curtas.
COLOURS = ["light_blue", "light_gray", "white", "orange", "magenta", "yellow", "lime", "pink", "gray", "cyan", "purple",
           "blue", "brown", "green", "red", "black"]
#: As peças que só mudam pelo corante. Fora: a caixa de shulker, que pede concha, e o concreto, que não tem receita.
COLOUR_PIECES = ["wool", "carpet", "bed", "banner", "candle", "stained_glass", "stained_glass_pane", "terracotta",
                 "glazed_terracotta", "concrete_powder", "bundle", "wool_slab", "wool_stairs", "cushion", "harness"]

#: As pedras que a vila recolhe; as do enxofre só existem na versão nova. As variações saem delas pelas receitas.
STONES = ["stone", "cobblestone", "andesite", "diorite", "granite", "deepslate", "cobbled_deepslate", "tuff", "calcite",
          "sandstone", "red_sandstone", "bricks", "packed_mud", "cinnabar", "sulfur"]
#: O que cobre a pedra de musgo.
MOSS = ["vine", "moss_block"]
#: Recolhidos que só as variações pedem: o favo da vela e a pedra das cavernas de enxofre.
GATHERED = ["honeycomb", "cinnabar", "sulfur"]
NATURAL = ROOT / "src/main/resources/data/villagecolony/stock/natural_blocks.json"

#: Sem item: marcador de estrutura, fluido e ar.
NOT_ITEMS = {"air", "cave_air", "void_air", "jigsaw", "structure_void", "structure_block", "water", "lava", "fire"}

#: O bloco que se põe com outro item.
PLACED_WITH = {
    "wall_torch": ["torch"], "water_cauldron": ["cauldron"], "farmland": ["dirt"], "dirt_path": ["dirt"],
    "wheat": ["wheat_seeds", "wheat"], "carrots": ["carrot"], "potatoes": ["potato"], "beetroots": ["beetroot_seeds"],
    "melon_stem": ["melon_seeds"], "attached_melon_stem": ["melon_seeds"],
    "pumpkin_stem": ["pumpkin_seeds"], "attached_pumpkin_stem": ["pumpkin_seeds"],
}

#: Madeiras das cinco vilas: a planta do mod sem arquivo de estilo troca a dela por uma destas (Regra 262).
VILLAGE_WOODS = ["oak", "spruce", "acacia"]
#: Na ordem de ``BiomeBlockSwap.WOODS``: ``dark_oak`` antes de ``oak``.
SWAPPED_WOODS = ["dark_oak", "oak", "spruce", "birch", "jungle", "acacia", "cherry", "mangrove"]
SWAPPED_STONES = ["cobblestone", "sandstone"]
STONE_SHAPES = ["", "_slab", "_stairs", "_wall"]
STYLES = ["plains", "desert", "savanna", "snowy", "taiga"]

#: O que o mod põe fora de planta: moldura do baú, baú e mesa da casa, cama, porta e tocha do bunker, caminho da mina.
PLACED_BY_CODE = ["minecraft:item_frame", "minecraft:chest", "minecraft:crafting_table", "minecraft:torch",
                  "minecraft:white_bed", "minecraft:oak_door", "minecraft:spruce_door", "minecraft:acacia_door",
                  "minecraft:bell", "minecraft:cobblestone", "minecraft:stone", "minecraft:stone_bricks",
                  "minecraft:red_sandstone", "minecraft:sandstone", "minecraft:gravel", "minecraft:rooted_dirt"]

#: Do Nether, do End ou do mar: a receita que tem outra opção não usa estes.
FOREIGN = ("crimson_", "warped_", "blackstone", "polished_blackstone", "nether", "end_", "purpur", "prismarine",
           "soul_", "basalt", "quartz")


def is_automatic(name: str) -> bool:
    """O ingrediente que surge ou se colhe (Regra 41): a receita dele não interessa."""
    return name.endswith("_dye") or name in {
        "string", "leather", "bone_meal", "feather", "ink_sac", "blaze_rod", "slime_ball", "honeycomb", "coal"}


def nbt(data: bytes) -> dict:
    return NbtReader(gzip.decompress(data) if data.startswith(b"\x1f\x8b") else data).root()


def blocks_of(root: dict) -> set[str]:
    """Os blocos da planta, com o que o encaixe vira; ``Name`` até a 1.21, ``id`` na 26."""
    palette = (root.get("palettes") or [root.get("palette", [])])[0]
    found = {state.get("Name") or state.get("id") for state in palette}
    for block in root.get("blocks", []):
        final = (block.get("nbt") or {}).get("final_state")
        if final:
            found.add(final.split("[")[0])
    for entity in root.get("entities", []):
        kind = (entity.get("nbt") or {}).get("id")
        if kind == "minecraft:item_frame":
            found.add(kind)
    return {name for name in found if name}


def items_of(block: str) -> list[str]:
    """Os itens com que se põe este bloco."""
    space, name = block.split(":", 1)
    if name in NOT_ITEMS:
        return []
    if name.startswith("potted_"):
        return [f"{space}:flower_pot", f"{space}:{name[len('potted_'):]}"]
    if name in PLACED_WITH:
        return [f"{space}:{item}" for item in PLACED_WITH[name]]
    for wall in ("_wall_hanging_sign", "_wall_banner", "_wall_sign"):
        if name.endswith(wall):
            return [f"{space}:{name[:-len(wall)]}{wall.replace('_wall', '')}"]
    return [block]


def swaps(block: str) -> set[str]:
    """O bloco vestido com cada vila (``BiomeBlockSwap``)."""
    name = block.split(":", 1)[1]
    for stone in SWAPPED_STONES:
        for shape in STONE_SHAPES:
            if name == stone + shape:
                return {f"minecraft:{other}{shape}" for other in SWAPPED_STONES}
    stripped = "stripped_" if name.startswith("stripped_") else ""
    rest = name[len(stripped):]
    for wood in SWAPPED_WOODS:
        if rest.startswith(wood + "_"):
            return {f"minecraft:{stripped}{other}{rest[len(wood):]}" for other in VILLAGE_WOODS}
    return {block}


def whitened(items: set[str]) -> set[str]:
    """Cama, lã, tapete e estandarte de cor entram na obra brancos (``WhitePieces``, Regra 126)."""
    return {f"minecraft:white{kind}" for item in items for kind in ("_bed", "_wool", "_carpet", "_banner")
            if item.endswith(kind)}


class Game:
    """Os itens, as etiquetas e as receitas de uma versão."""

    def __init__(self, jar_path: Path):
        self.jar = zipfile.ZipFile(jar_path)
        self.names = self.jar.namelist()
        self.version = json.loads(self.jar.read("version.json"))["id"]
        self.recipes: dict[str, list[list[list[str]]]] = {}
        self.smelted: dict[str, list[list[list[str]]]] = {}
        for name in self.names:
            if name.startswith("data/minecraft/recipe/") and name.endswith(".json"):
                self.add_recipe(json.loads(self.jar.read(name)))
        for path in sorted(MOD_RECIPES.glob("*.json")):
            self.add_recipe(json.loads(path.read_text(encoding="utf-8")))
        # A fornalha só é rota do que a bancada não faz: a pepita sai do lingote, e não da armadura fundida. O lingote
        # sai do minério cru, que é o que a mina dá.
        for made, ways in self.smelted.items():
            raw = [slots for slots in ways if all(":raw_" in item for slot in slots for item in slot)]
            ways = raw or ways
            if all(is_storage(self, made, slots) for slots in self.recipes.get(made, [])):
                self.recipes.setdefault(made, []).extend(ways)

    def items(self) -> set[str]:
        """Os itens da versão: a pasta de itens, que existe na 26, ou os nomes traduzidos, na 1.21.1."""
        folder = "assets/minecraft/items/"
        found = {"minecraft:" + name[len(folder):-5] for name in self.names
                 if name.startswith(folder) and name.endswith(".json")}
        if found:
            return found
        lang = json.loads(self.jar.read("assets/minecraft/lang/en_us.json"))
        return {"minecraft:" + key.split(".")[2] for key in lang
                if key.startswith(("item.minecraft.", "block.minecraft.")) and key.count(".") == 2}

    def tag(self, tag: str) -> list[str]:
        name = f"data/minecraft/tags/item/{tag.split(':')[-1]}.json"
        found: list[str] = []
        if name not in self.names:
            return found
        for value in json.loads(self.jar.read(name))["values"]:
            value = value if isinstance(value, str) else value["id"]
            found += self.tag(value[1:]) if value.startswith("#") else [value]
        return found

    def options(self, slot) -> list[str]:
        """Os itens que uma casa da receita aceita, nas duas formas de escrever."""
        if isinstance(slot, list):
            return [item for one in slot for item in self.options(one)]
        if isinstance(slot, dict):
            slot = slot.get("item") or "#" + slot["tag"]
        return self.tag(slot[1:]) if slot.startswith("#") else [slot]

    def add_recipe(self, recipe: dict) -> None:
        kind = recipe.get("type", "").split(":")[-1]
        if kind == "crafting_transmute":
            recipe = {**recipe, "ingredients": [recipe["input"], recipe["material"]]}
            kind = "crafting_shapeless"
        if kind not in {"crafting_shaped", "crafting_shapeless", "smelting", "stonecutting"}:
            return
        result = recipe["result"]
        made = result if isinstance(result, str) else result.get("id") or result.get("item")
        if made is None:  # só muda o item que entra, sem fazer outro
            return
        raw = recipe.get("ingredients") or list(recipe.get("key", {}).values()) or [recipe.get("ingredient")]
        slots = [self.options(slot) for slot in raw]
        if all(slots):
            (self.smelted if kind == "smelting" else self.recipes).setdefault(made, []).append(slots)


def is_foreign(item: str) -> bool:
    return item.split(":", 1)[1].startswith(FOREIGN)


def is_storage(game: Game, made: str, slots: list[list[str]]) -> bool:
    """Desfazer a forma guardada (bloco em lingote) ou tingir de novo não é rota de produção."""
    if made.endswith("_nugget"):
        return False
    if all(len(slot) == 1 for slot in slots) and len({slot[0] for slot in slots}) == 1:
        source = slots[0][0]
        for back in game.recipes.get(source, []):
            if all(made in slot for slot in back):
                return True
    name = made.split(":", 1)[1]
    recolors = [slot for slot in slots if len(slot) > 8 and any(other.split(":")[1].split("_")[-1]
                == name.split("_")[-1] for other in slot) and not name.endswith("planks")]
    return bool(recolors) and any(len(slot) == 1 and slot[0].endswith("_dye") for slot in slots) \
        and not name.endswith("_wool")


def ingredients(game: Game, base: set[str]) -> set[str]:
    """O que as receitas de ``base`` pedem, até o que se recolhe do mundo."""
    known = set(base)
    todo = sorted(base)
    while todo:
        made = todo.pop()
        if is_automatic(made.split(":", 1)[1]) or made.endswith(NEVER_MADE):
            continue
        for slots in game.recipes.get(made, []):
            if is_storage(game, made, slots):
                continue
            native = [[item for item in slot if not is_foreign(item)] for slot in slots]
            if not all(native):
                continue
            for slot in native:
                planks = all(item.endswith("_planks") for item in slot)
                kept = [item for item in slot if item in known]
                logs = [item for item in slot if item.endswith("_log")]
                for item in (slot if planks else kept or logs or slot):
                    if item not in known:
                        known.add(item)
                        todo.append(item)
    return known - base


def village_items(game: Game) -> set[str]:
    found: set[str] = set()
    for name in game.names:
        if name.startswith(VILLAGES) and name.endswith(".nbt") and "/zombie/" not in name:
            for block in blocks_of(nbt(game.jar.read(name))):
                found.update(items_of(block))
    return found


def structure_items() -> set[str]:
    found: set[str] = {item for item in PLACED_BY_CODE}
    for path in MOD_STRUCTURES.rglob("*.nbt"):
        styled = path.parent.name in STYLES
        for block in blocks_of(nbt(path.read_bytes())):
            for dressed in ({block} if styled else {block} | swaps(block)):
                found.update(items_of(dressed))
    models = ROOT / "src/main/resources/assets/villagecolony/models/item"
    found.update("villagecolony:" + path.stem for path in models.glob("*.json"))
    return found - PLAYER_ONLY


def coloured(item: str) -> bool:
    return any(item.split(":", 1)[1] == f"{colour}_{piece}" for colour in COLOURS for piece in COLOUR_PIECES)


def wooden(item: str) -> bool:
    name = item.split(":", 1)[1].removeprefix("stripped_")
    return any(name == f"{tree}_{piece}" for tree in TREES for piece in TREE_PIECES) \
        or name.endswith(tuple(f"_{tree}_leaves" for tree in TREES))


def makeable(game: Game, wanted, known: set[str]) -> set[str]:
    """Os itens que ``wanted`` aceita e que uma receita faz de ``known`` e deles mesmos, sem ponto de partida que não há."""
    found: set[str] = set()
    grew = True
    while grew:
        grew = False
        for made, ways in game.recipes.items():
            if made not in found and wanted(made) and any(
                    slots and all(any(item in known or item in found for item in slot) for slot in slots) for slots in ways):
                found.add(made)
                grew = True
    return found


def variations(game: Game, known: set[str]) -> dict[str, str]:
    """Toda madeira, pedra e cor das peças que a vila faz com o que recolhe — Regra 715. Item e família."""
    items = game.items()
    trees = {item for item in items if wooden(item) and item.endswith(FROM_TREE)} - {"minecraft:bamboo_sapling"}
    gathered = {f"minecraft:{name}" for name in GATHERED} & items
    dyes = {f"minecraft:{colour}_dye" for colour in COLOURS}
    have = known | trees | gathered | dyes
    wood = trees | makeable(game, wooden, have)
    stones = {f"minecraft:{name}" for name in STONES} & items
    moss = {f"minecraft:{name}" for name in MOSS}
    stone = makeable(game, lambda item: item not in stones and not item.endswith(("furnace", "potent_sulfur")), stones)
    stone |= makeable(game, lambda item: "mossy" in item, stones | stone | moss)
    colour = dyes | makeable(game, coloured, have | wood)
    plain = {f"minecraft:{name}" for name in ("candle", "bundle")}
    colour |= makeable(game, lambda item: item in plain, have) & items
    colour |= makeable(game, coloured, have | wood | colour)
    natural = set(json.loads(NATURAL.read_text(encoding="utf-8")))
    found = {item: "" for item in gathered}
    for family, group in ((WOOD, wood), (STONE, stone), (COLOUR, colour)):
        found.update({item: "" if item in natural else family for item in group})
    return found


def build(new: Game, old: Game) -> dict:
    """A lista pronta: cada item com a origem mais forte e a versão em que aparece."""
    def current(items: set[str]) -> set[str]:
        return {RENAMED.get(item, item) for item in items}

    village = current(village_items(new) | village_items(old))
    structure = current(structure_items())
    structure = (structure | whitened(village | structure)) - village
    base = village | structure
    needed = current(ingredients(new, base) | ingredients(old, base | set(RENAMED))) - base
    in_old, in_new = current(old.items()), new.items()
    upkeep = set(UPKEEP_ITEMS) - base - needed
    known = base | needed | upkeep
    family = {**{RENAMED.get(item, item): kind for item, kind in variations(old, known | set(RENAMED)).items()},
              **variations(new, known)}
    items = {}
    for use, group in ((VILLAGE, village), (STRUCTURE, structure), (INGREDIENT, needed), (UPKEEP, upkeep),
                       (VARIATION, set(family) - known)):
        for item in group:
            if item.startswith("minecraft:") and item not in in_new:
                raise SystemExit(f"{item} não existe na {new.version}")
            items[item] = {"use": use}
            if family.get(item):
                items[item]["family"] = family[item]
            if item.startswith("minecraft:") and item not in in_old:
                items[item]["since"] = new.version
    return {"minecraft": new.version, "runs_on": old.version, "renamed": RENAMED,
            "items": dict(sorted(items.items()))}


TITLES = {VILLAGE: "Blocos das vilas do jogo", STRUCTURE: "Peças das estruturas do mod",
          INGREDIENT: "Ingredientes das receitas", UPKEEP: "Comida, adubo, ferramentas e mudas",
          VARIATION: "Variações de madeira, pedra e cor"}


def to_json(data: dict) -> str:
    """Uma linha por item, para o diff mostrar o que entrou e saiu."""
    lines = [f"  {json.dumps(item)}: {json.dumps(entry)}" for item, entry in data["items"].items()]
    head = json.dumps({key: value for key, value in data.items() if key != "items"}, indent=1)
    return head[:-2] + ',\n "items": {\n' + ",\n".join(lines) + "\n }\n}\n"


def to_doc(data: dict, names: dict[str, str]) -> str:
    """A mesma lista, para ler."""
    def label(item: str) -> str:
        space, name = item.split(":", 1)
        return names.get(f"block.{space}.{name}") or names.get(f"item.{space}.{name}") or name

    old_names = {new: old for old, new in data["renamed"].items()}
    count = len(data["items"])
    lines = ["# Itens que a vila pode criar", "",
             "> Arquivo gerado por `scripts/village_items.py`. Não editar à mão.", "",
             f"São {count} itens, com os nomes do Minecraft {data['minecraft']}. O mod roda na {data['runs_on']}: o item",
             "marcado como novo ainda não existe nela e fica pronto para a atualização. O que não está aqui a vila não",
             "fabrica, não funde, não tinge e não faz surgir. Ela ainda pode recolher do mundo e guardar.",
             "Regras 714 e 715, [ADR-099](../decisions/ADR-099-a-vila-cria-so-o-que-usa.md).", ""]
    for use, title in TITLES.items():
        group = sorted((label(item), item) for item, entry in data["items"].items() if entry["use"] == use)
        lines += [f"## {title} ({len(group)})", "", "| Item | Id | Observação |", "|---|---|---|"]
        for name, item in group:
            notes = []
            if "since" in data["items"][item]:
                notes.append(f"novo, só na {data['minecraft']}")
            if item in old_names:
                notes.append(f"na {data['runs_on']} chama-se `{old_names[item]}`")
            lines.append(f"| {name} | `{item}` | {'; '.join(notes)} |")
        lines.append("")
    return "\n".join(lines)


def main(argv: list[str]) -> int:
    if len(argv) < 3:
        print(__doc__)
        return 2
    data = build(Game(Path(argv[1])), Game(Path(argv[2])))
    names = json.loads(Path(argv[3]).read_text(encoding="utf-8")) if len(argv) > 3 else {}
    ours = ROOT / "src/main/resources/assets/villagecolony/lang/pt_br.json"
    if ours.exists():
        names.update(json.loads(ours.read_text(encoding="utf-8")))
    OUT.write_text(to_json(data), encoding="utf-8", newline="\n")
    DOC.write_text(to_doc(data, names), encoding="utf-8", newline="\n")
    print(f"{len(data['items'])} itens em {OUT} e {DOC}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
