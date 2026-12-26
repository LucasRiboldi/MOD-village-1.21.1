from contextlib import redirect_stderr, redirect_stdout
import gzip
import io
import json
from pathlib import Path
import tempfile
import unittest

from scripts import terrain_evolution as evolution

COLONY = "282a7e96-03e3-49ee-b70b-d1df490db3ba"


def column(index, height, *, water=False, by=None):
    floors = [] if water else [dict(y16=(height + 1) * 16, rise16=16, axis="")]
    found = dict(index=index, known=True, low=height, ground=height, top=height, floors=floors, edits=[], entrances=[],
                 fluids=[dict(y=height, type="water")] if water else [],
                 runs=[dict(length=1, state="Block{minecraft:water}[level=0]" if water else "Block{minecraft:grass_block}[snowy=false]")])
    if by is not None:
        found["by"] = by
    return found


def frame(revision, previous, min_x, heights, *, structures=(), doors=0, changes=None, tick=None):
    """Uma fileira de colunas ao longo de x; `changes` traz só as colunas do quadro parcial."""
    tick = revision * 1_200 if tick is None else tick
    return dict(version=1, colony=COLONY, dimension="minecraft:overworld", revision=revision, previous=previous,
                stable=revision % 2 == 0, firstTick=tick - 600, lastTick=tick, recordedAt=f"2026-12-20T00:{revision:02}:00Z",
                changes=[column(i, h) for i, h in enumerate(heights)] if changes is None else changes,
                layout=dict(bounds=dict(minX=min_x, maxX=min_x + len(heights) - 1, minY=60, maxY=80, minZ=0, maxZ=0),
                            center=dict(x=0, y=65, z=0), structures=list(structures), roadPublished=True, road=[]),
                summary=dict(steps=0, closedDoors=doors, water=0, pending=0))


def box(name, x, finished=True):
    return dict(id=name, type="houses/" + name, min=dict(x=x, y=64, z=0), max=dict(x=x, y=70, z=0), finished=finished)


def write(folder, *snapshots):
    folder.mkdir(parents=True, exist_ok=True)
    for item in snapshots:
        with gzip.open(folder / f'{item["revision"]:016}.json.gz', "wt", encoding="utf-8") as stream:
            json.dump(item, stream)
    return folder


def photo(folder, label, tick, heights, *, edits=None, blocks=None):
    data = dict(version=1, mod="0.4.312", colony=COLONY, label=label, day=0, tick=tick, center=[0, 65, 0],
                minX=0, minZ=0, width=len(heights), depth=1, y=heights, kind=[1] * len(heights), block=blocks or [0] * len(heights),
                edit=edits or [0] * len(heights), palette=["minecraft:grass_block", "minecraft:acacia_log"], structures=[], doors=[])
    with gzip.open(folder / f"villagecolony-terrain-{COLONY[:8]}-{label}.json.gz", "wt", encoding="utf-8") as stream:
        json.dump(data, stream)


class TerrainEvolutionTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)

    def test_a_levelled_wall_is_counted_as_better(self):
        """O paredão de 3 vira escada: some o desnível maior que 2, e o alto passa a ter caminho."""
        folder = write(self.root / COLONY, frame(1, 0, 0, [64, 64, 64, 67, 67, 67], doors=1),
                       frame(2, 1, 0, [0] * 6, changes=[column(2, 65), column(3, 66)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        start, end = result["start"], result["end"]
        self.assertEqual((2, 0), (start["over2"], end["over2"]))
        self.assertEqual((3, 6), (start["reached"], end["reached"]))
        self.assertEqual((1, 0), (start["doors"], end["doors"]))
        self.assertEqual("melhorou", result["verdict"])
        self.assertEqual((1, 1), (result["raised"]["columns"], result["lowered"]["columns"]))
        self.assertEqual((2, 0, 0), (result["solved"], result["created"], result["kept"]))

    def test_a_diagonal_slope_is_a_drop_only_across_the_corner(self):
        """A ladeira de 1 em 1 em diagonal: 2 blocos de quina, 1 em cada passo do aldeão."""
        ground = {(x, z): 64 + x + z for x in range(4) for z in range(4)}

        self.assertEqual(2, max(evolution.drops_of(ground).values()))
        self.assertEqual(1, max(evolution.drops_of(ground, evolution.chronicle.CARDINAL).values()))

    def test_the_drops_on_the_way_are_counted_near_the_buildings(self):
        folder = write(self.root / COLONY, frame(1, 0, 0, [64, 64, 64, 67, 67, 69], structures=[box("small_house", 0)]),
                       frame(2, 1, 0, [0] * 6, changes=[column(3, 65)], structures=[box("small_house", 0)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        start, end = result["start"]["near"], result["end"]["near"]

        self.assertEqual((2, 2), (start["walk_two"], start["walk_over2"]))
        self.assertEqual((3, 0), (end["walk_two"], end["walk_over2"]))
        self.assertIn("quatro direções em que se anda", evolution.markdown(result))

    def test_a_new_hole_is_worse_and_its_place_is_named(self):
        folder = write(self.root / COLONY, frame(1, 0, 0, [64] * 8, structures=[box("smelter", 7)]),
                       frame(2, 1, 0, [0] * 8, structures=[box("smelter", 7)], changes=[column(4, 61, by=2)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        self.assertEqual("piorou", result["verdict"])
        place = result["places"]["created"][0]
        self.assertEqual((3, 3, "smelter"), (place["columns"], place["drop"], place["near"]))
        self.assertEqual("vila", place["who"])
        text = evolution.markdown(result)
        self.assertIn("**Veredito: piorou.**", text)
        self.assertIn("smelter", text)

    def test_ground_that_entered_later_starts_from_its_first_reading(self):
        """A vila cresce: a coluna nova compara com a primeira leitura dela, e a casa de hoje sai da conta."""
        folder = write(self.root / COLONY, frame(1, 0, 0, [64, 64, 64]),
                       frame(2, 0, -2, [70, 70, 64, 64, 64], structures=[box("house", 2, finished=False)]),
                       frame(3, 2, -2, [0] * 5, structures=[box("house", 2)], changes=[column(1, 65), column(0, 65)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        self.assertEqual((4, 4), (result["start"]["dry"], result["end"]["dry"]))
        self.assertEqual((2, 0), (result["start"]["over2"], result["end"]["over2"]))
        self.assertEqual((10, 2), (result["lowered"]["blocks"], result["lowered"]["columns"]))
        self.assertEqual((0, 1), result["structures"])

    def test_ground_moved_back_and_forth_is_listed(self):
        folder = write(self.root / COLONY, frame(1, 0, 0, [64] * 4), frame(2, 1, 0, [0] * 4, changes=[column(1, 65)]),
                       frame(3, 2, 0, [0] * 4, changes=[column(1, 64)]), frame(4, 3, 0, [0] * 4, changes=[column(1, 65)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        self.assertEqual(1, result["undone"])
        self.assertEqual([1, 2, 3, 4], [row["revision"] for row in result["timeline"]])

    def test_the_way_to_each_building_is_measured(self):
        """A casa atrás do paredão não tinha caminho; com a escada ela fica a 5 passos do centro."""
        folder = write(self.root / COLONY, frame(1, 0, 0, [64, 64, 64, 67, 67, 67, 67], structures=[box("house", 6)]),
                       frame(2, 1, 0, [0] * 7, structures=[box("house", 6)], changes=[column(2, 65), column(3, 66)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        self.assertEqual((1, 0, None), tuple(result["start"]["ways"][k] for k in ("buildings", "linked", "steps")))
        self.assertEqual((1, 1, 5), tuple(result["end"]["ways"][k] for k in ("buildings", "linked", "steps")))
        self.assertIn("Passos do centro até a construção", evolution.markdown(result))

    def test_the_way_starts_on_the_widest_ground_near_the_centre(self):
        """O sino fica no telhado do poço, um piso solto: a conta parte do chão em volta dele."""
        folder = write(self.root / COLONY, frame(1, 0, 0, [68, 64, 64, 64, 64, 64], structures=[box("smelter", 5)]))
        start = evolution.evaluate(evolution.read_chronicle(folder))["start"]
        self.assertEqual(4, start["reached"])
        self.assertEqual((1, 1), (start["ways"]["buildings"], start["ways"]["linked"]))

    def test_the_block_of_the_mod_loses_its_wrapper(self):
        self.assertEqual("sand_path", evolution.block_name("Block{villagecolony:sand_path}"))
        self.assertEqual("grass_block", evolution.block_name("minecraft:grass_block"))

    def test_the_world_can_be_given_by_its_folder(self):
        folder = write(self.root / "outro" / "Novo mundo" / "villagecolony" / "terrain-chronicle" / COLONY, frame(1, 0, 0, [64, 64]))
        world = str(folder.parents[2])
        self.assertEqual(folder, evolution.newest_chronicle(self.root, world))
        self.assertIsNone(evolution.newest_chronicle(self.root, "Novo mundo"))

    def test_a_world_without_history_is_said_before_the_photos(self):
        logs = self.root / "logs"
        logs.mkdir()
        photo(logs, "day0", 1_200, [64, 64])
        photo(logs, "last", 24_000, [64, 65])
        said, shown = io.StringIO(), io.StringIO()
        with redirect_stderr(said), redirect_stdout(shown):
            evolution.main(["--jogo", str(self.root), "--mundo", "Novo mundo"])
        self.assertIn("Novo mundo", said.getvalue())
        self.assertIn("fotos", said.getvalue())

    def test_who_changed_a_place_is_said_once(self):
        folder = write(self.root / COLONY, frame(1, 0, 0, [64] * 5),
                       frame(2, 1, 0, [0] * 5, changes=[column(2, 61, by=3), column(3, 61, by=2)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        self.assertEqual(["jogador e vila"], [place["who"] for place in result["places"]["created"]])

    def test_water_is_not_walkable_ground(self):
        folder = write(self.root / COLONY, frame(1, 0, 0, [64] * 4), frame(2, 1, 0, [0] * 4, changes=[column(3, 60, water=True)]))
        result = evolution.evaluate(evolution.read_chronicle(folder))
        self.assertEqual((4, 3, 1), (result["start"]["dry"], result["end"]["dry"], result["end"]["water"]))
        self.assertEqual(0, result["end"]["over2"])

    def test_the_daily_photos_work_without_the_chronicle(self):
        photo(self.root, "start", 100, [64, 64, 67, 67])
        photo(self.root, "last", 24_100, [64, 65, 66, 67], edits=[0, 1, 2, 0])
        result = evolution.evaluate(evolution.read_photos(self.root, COLONY[:8]))
        self.assertEqual(("fotos", "melhorou"), (result["source"], result["verdict"]))
        self.assertEqual({"jogador": 1, "vila": 1}, result["who"])

    def test_a_tree_in_the_photo_is_not_a_wall(self):
        """A foto guarda o topo da coluna: o tronco não é chão, e cortar a árvore não é nivelar."""
        photo(self.root, "start", 100, [64, 64, 64, 70], blocks=[0, 0, 0, 1])
        photo(self.root, "last", 24_100, [64, 64, 64, 64])
        result = evolution.evaluate(evolution.read_photos(self.root, COLONY[:8]))
        self.assertEqual((0, 3), (result["start"]["over2"], result["start"]["dry"]))
        self.assertEqual("sem mudança que conte", result["verdict"])

    def test_the_command_line_finds_the_newest_record_and_joins_the_photos(self):
        save = self.root / "saves" / "Mundo A" / "villagecolony" / "terrain-chronicle" / COLONY
        write(save, frame(1, 0, 0, [64, 64, 64, 67]), frame(2, 1, 0, [0] * 4, changes=[column(2, 65), column(3, 66)]))
        logs = self.root / "logs"
        logs.mkdir()
        photo(logs, "last", 24_100, [64, 64, 65, 66], edits=[0, 0, 1, 0])
        out, data = self.root / "evolucao.md", self.root / "evolucao.json"
        evolution.main(["--jogo", str(self.root), "--saida", str(out), "--json", str(data)])
        text = out.read_text(encoding="utf-8")
        self.assertIn("Mundo A", text)
        self.assertIn("**Veredito: melhorou.**", text)
        self.assertEqual({"jogador": 1, "sem marca": 1}, json.loads(data.read_text(encoding="utf-8"))["who"])

    def test_an_empty_game_folder_says_how_to_start(self):
        with self.assertRaisesRegex(SystemExit, "terreno_historico ligar"):
            evolution.main(["--jogo", str(self.root)])


if __name__ == "__main__":
    unittest.main()
