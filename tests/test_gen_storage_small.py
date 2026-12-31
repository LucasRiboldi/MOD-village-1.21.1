import collections
import importlib.util
import pathlib
import unittest

import nbtlib

SCRIPT = pathlib.Path(__file__).resolve().parent.parent / "scripts" / "gen_storage_small.py"
SPEC = importlib.util.spec_from_file_location("gen_storage_small", SCRIPT)
gen_storage_small = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(gen_storage_small)


def names(structure):
    palette = structure["palette"]

    return collections.Counter(str(palette[int(block["state"])]["Name"]) for block in structure["blocks"])


class GenStorageSmallTest(unittest.TestCase):
    """O corredor do armazém pequeno — Regras 165, 433 e 648."""

    def test_every_style_is_a_corridor_with_two_chest_walls_and_a_door(self):
        for style in gen_storage_small.STYLES:
            with self.subTest(style=style):
                counted = names(gen_storage_small.structure(style))

                self.assertEqual([int(n) for n in gen_storage_small.structure(style)["size"]], [6, 9, 7])
                self.assertEqual(counted["minecraft:chest"], 10)
                self.assertEqual(counted[f"minecraft:{gen_storage_small.STYLES[style][4]}"], 2)

    def test_every_column_is_covered_and_the_roof_has_two_slopes(self):
        """Regra 835: cada coluna do molde aparece uma vez por altura, e o telhado sobe das bordas para o meio."""
        for style, blocks in gen_storage_small.STYLES.items():
            with self.subTest(style=style):
                placed = gen_storage_small.blocks_for(style)
                self.assertEqual(len({(x, y, z) for x, y, z, *_ in placed}), 6 * 9 * 7)
                self.assertEqual(len(placed), 6 * 9 * 7)
                tops = {(x, z): max(y for a, y, b, name, *_ in placed if (a, b) == (x, z) and name != "air")
                        for x in range(6) for z in range(7)}
                ridge = [tops[(x, 3)] for x in range(6)]
                self.assertEqual(ridge, [7, 6, 6, 6, 6, 7] if blocks[5] is None else [6, 7, 8, 8, 7, 6])

    def test_the_files_in_the_jar_are_what_the_script_makes(self):
        for style in gen_storage_small.STYLES:
            with self.subTest(style=style):
                saved = nbtlib.load(gen_storage_small.OUT / style / "storage_small.nbt")

                self.assertEqual(names(saved), names(gen_storage_small.structure(style)))


if __name__ == "__main__":
    unittest.main()
