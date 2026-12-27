import copy
import gzip
import json
from pathlib import Path
import tempfile
import unittest

from scripts import terrain_chronicle as terrain


def column(index, height, *, edits=(), fluids=(), floors=None, doors=()):
    if floors is None:
        floors = [dict(y16=(height + 1) * 16, rise16=16, axis="")]
    return dict(index=index, known=True, ground=height, top=height, floors=floors,
                edits=list(edits), entrances=list(doors), fluids=list(fluids), low=height,
                runs=[dict(length=1, state="Block{minecraft:stone}")])


def frame(columns, *, depth=1, road=(), structures=(), stable=True, road_published=True,
          revision=1, previous=0, width=None):
    return dict(version=1, colony="village-test", dimension="minecraft:overworld",
                revision=revision, previous=previous, stable=stable, firstTick=10, lastTick=20,
                recordedAt="2026-12-20T00:00:00Z", changes=columns,
                layout=dict(bounds=dict(minX=0, maxX=(width or len(columns) // depth) - 1, minZ=0, maxZ=depth - 1),
                            center=dict(x=0, y=65, z=0), structures=list(structures),
                            roadPublished=road_published, road=list(road)))


def write(folder, snapshot):
    with gzip.open(folder / f'{snapshot["revision"]:016}.json.gz', "wt", encoding="utf-8") as stream:
        json.dump(snapshot, stream)


class TerrainChronicleTest(unittest.TestCase):
    def test_two_block_step_is_marked_and_minimum_fill_is_virtual(self):
        columns = [column(0, 64), column(1, 64, edits=(1,)), column(2, 66)]
        first = copy.deepcopy(columns)
        snapshot = frame(columns)
        read = terrain.analyze(snapshot, columns)
        self.assertEqual("com bloqueios", read["status"])
        self.assertEqual({(1, 0), (2, 0)}, read["steep"])
        self.assertEqual((2, 3), (len(read["reached"]), read["total"]))
        forecast = terrain.simulate(snapshot, columns, read, (2, 67, 0))
        self.assertEqual("ligação prevista", forecast["status"])
        self.assertEqual((0, 1, 3, 0), tuple(forecast[k] for k in ("cut", "fill", "reached", "remaining_grade")))
        self.assertEqual([[1, 0, 66, 1]], forecast["edits"])
        self.assertEqual(first, columns)

    def test_safe_cut_and_no_changes_on_an_existing_road(self):
        columns = [column(0, 64), column(1, 66, edits=(-1,)), column(2, 66)]
        snapshot = frame(columns)
        forecast = terrain.simulate(snapshot, columns, terrain.analyze(snapshot, columns), (2, 67, 0))
        self.assertEqual(1, forecast["cut"])
        road = frame(columns, road=(dict(x=1, y=66, z=0),))
        self.assertEqual("sem ligação no cenário medido",
                         terrain.simulate(road, columns, terrain.analyze(road, columns), (2, 67, 0))["status"])

    def test_bridge_is_walkable_and_fluid_at_the_neighbor_protects_an_edit(self):
        water = dict(y=62, type="water")
        columns = [column(0, 64), column(1, 62, fluids=(water,),
                   floors=[dict(y16=65 * 16, rise16=16, axis="")]), column(2, 64)]
        self.assertEqual(3, len(terrain.analyze(frame(columns), columns)["reached"]))
        wet = [column(0, 64), column(1, 62, floors=[], fluids=(water,)),
               column(2, 64, edits=(1,)), column(3, 62, floors=[], fluids=(water,)),
               column(4, 66), column(5, 62, floors=[], fluids=(water,))]
        snapshot = frame(wet, depth=2)
        self.assertEqual("sem ligação no cenário medido",
                         terrain.simulate(snapshot, wet, terrain.analyze(snapshot, wet))["status"])

    def test_diagonals_low_ceilings_and_door_axis(self):
        start = terrain.Floor(0, 0, 65 * 16, 0)
        self.assertFalse(terrain.can_cross(start, terrain.Floor(1, 0, 66 * 16, 16)))
        self.assertFalse(terrain.can_cross(start, terrain.Floor(1, 1, 65 * 16, 16)))
        door = terrain.Floor(1, 0, 65 * 16, 16, "z")
        self.assertFalse(terrain.can_cross(start, door))
        self.assertTrue(terrain.can_cross(door, terrain.Floor(1, 1, 65 * 16, 16)))
        columns = [column(0, 64), column(1, 64, floors=[]), column(2, 64, floors=[]), column(3, 66)]
        read = terrain.analyze(frame(columns, depth=2), columns)
        self.assertEqual({(1, 1), (0, 0), (0, 1), (1, 0)}, read["steep"])
        self.assertEqual(1, len(read["reached"]))

    def test_unknown_unpublished_or_unstable_remains_pending(self):
        columns = [column(0, 64), dict(index=1, known=False)]
        exact = [column(0, 64), column(1, 64)]
        for snapshot, cells in ((frame(columns), columns), (frame(exact, stable=False), exact),
                                (frame(exact, road_published=False), exact)):
            self.assertEqual("pendente", terrain.analyze(snapshot, cells)["status"])
        self.assertEqual("conforme no modelo", terrain.analyze(frame(exact), exact)["status"])

    def test_unreachable_entrance_and_road_stay_visible(self):
        columns = [column(0, 64), column(1, 64, floors=[]),
                   column(2, 64, doors=(dict(y=65, facing="east", structure="house"),))]
        house = dict(id="house", type="house", finished=True, min=dict(x=2, y=65, z=0), max=dict(x=2, y=67, z=0))
        road = [dict(x=2, y=64, z=0)]
        read = terrain.analyze(frame(columns, structures=(house,), road=road), columns)
        self.assertEqual([(2, 65, 0, "house")], read["missing_doors"])
        self.assertEqual([(2, 64, 0)], read["missing_road"])
        self.assertEqual(["house"], read["missing_structures"])

    def test_levels_a_whole_area_or_points_to_fixed_conflict(self):
        columns = [column(0, 64), column(1, 64, edits=(1,)), column(2, 66),
                   column(3, 68, edits=(-1,)), column(4, 68)]
        snapshot = frame(columns)
        read = terrain.analyze(snapshot, columns)
        plan = terrain.simulate_area(snapshot, columns, read)
        self.assertEqual("conforme no modelo", plan["status"])
        self.assertEqual((1, 1, 5, 0), tuple(plan[k] for k in ("cut", "fill", "reached", "remaining_grade")))
        self.assertEqual([64, 64, 66, 68, 68], [point["ground"] for point in columns])
        fixed = [column(0, 64), column(1, 66)]
        snapshot = frame(fixed)
        rejected = terrain.simulate_area(snapshot, fixed, terrain.analyze(snapshot, fixed))
        self.assertEqual(((0, 0), (1, 0)), rejected["conflict"])

    def test_reconstructs_history_and_cli_embeds_both_maps(self):
        columns = [column(0, 64), column(1, 64, edits=(1,)), column(2, 66)]
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            write(folder, frame(columns))
            write(folder, frame([column(1, 65)], revision=2, previous=1, width=3))
            first, second = terrain.frames(folder)
            self.assertEqual((64, 65), (first[1][1]["ground"], second[1][1]["ground"]))
            self.assertEqual({1}, second[2])
            output = folder / "map.html"
            terrain.main([str(folder), "--saida", str(output)])
            html = output.read_text(encoding="utf-8")
            maps = json.loads(html.split('id="data" type="application/json">', 1)[1].split("</script>", 1)[0])
            self.assertEqual(["com bloqueios", "conforme no modelo"], [row["status"] for row in maps])
            self.assertIn(r'.join("\n")', html)
            write(folder, frame([column(1, 65)], revision=3, previous=1, width=3))
            with self.assertRaisesRegex(ValueError, "Base ausente"):
                list(terrain.frames(folder))

    def test_who_changed_the_ground_survives_a_reopened_save(self):
        """Regra 701: a marca de quem mexeu soma entre quadros, mesmo com a foto inteira de um save reaberto."""
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            mine, village = column(1, 66), column(2, 64)
            mine["by"], village["by"] = 1, 2
            write(folder, frame([column(0, 64), mine, village]))
            write(folder, frame([column(0, 64), column(1, 66), column(2, 64)], revision=2))
            *_, last = terrain.frames(folder)
            self.assertEqual([0, 1, 2], [item["by"] for item in last[1]])
            view = terrain.view_data(*last, None)
            self.assertEqual((1, 1), (view["player"], view["village"]))
            self.assertEqual(1, view["playerSteps"])
            self.assertEqual([0, 64, 128], [cell[2] & 192 for cell in view["cells"]])
            output = folder / "map.html"
            terrain.main([str(folder), "--saida", str(output)])
            self.assertIn("Quem mexeu no solo", output.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
