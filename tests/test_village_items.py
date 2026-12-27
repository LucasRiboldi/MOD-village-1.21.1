"""O gerador da lista dos itens da vila (Regras 714 e 715) e o arquivo que ele gravou."""

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
import village_items as items  # noqa: E402


class VillageItemsTest(unittest.TestCase):

    def test_block_becomes_the_item_that_places_it(self):
        self.assertEqual(["minecraft:flower_pot", "minecraft:poppy"], items.items_of("minecraft:potted_poppy"))
        self.assertEqual(["minecraft:oak_hanging_sign"], items.items_of("minecraft:oak_wall_hanging_sign"))
        self.assertEqual(["minecraft:brown_banner"], items.items_of("minecraft:brown_wall_banner"))
        self.assertEqual(["minecraft:dirt"], items.items_of("minecraft:farmland"))
        self.assertEqual([], items.items_of("minecraft:jigsaw"))

    def test_mod_block_follows_the_wood_and_the_stone_of_each_village(self):
        self.assertEqual({"minecraft:oak_stairs", "minecraft:spruce_stairs", "minecraft:acacia_stairs"},
                         items.swaps("minecraft:dark_oak_stairs"))
        self.assertEqual({"minecraft:cobblestone_wall", "minecraft:sandstone_wall"},
                         items.swaps("minecraft:sandstone_wall"))
        self.assertEqual({"minecraft:barrel"}, items.swaps("minecraft:barrel"))

    def test_the_saved_list_uses_the_newest_names(self):
        data = json.loads(items.OUT.read_text(encoding="utf-8"))
        self.assertEqual("26.3", data["minecraft"])
        self.assertEqual("1.21.1", data["runs_on"])
        self.assertIn("minecraft:iron_chain", data["items"])
        self.assertNotIn("minecraft:chain", data["items"])
        for name in ("minecraft:prismarine", "minecraft:copper_ingot", "minecraft:magenta_shulker_box"):
            self.assertNotIn(name, data["items"])

    def test_the_variations_carry_their_family(self):
        saved = json.loads(items.OUT.read_text(encoding="utf-8"))["items"]

        self.assertEqual("wood", saved["minecraft:cherry_door"]["family"])
        self.assertEqual("stone", saved["minecraft:red_sandstone_slab"]["family"])
        self.assertEqual("colour", saved["minecraft:magenta_bed"]["family"])
        self.assertNotIn("family", saved["minecraft:sandstone"])
        for name in ("minecraft:magenta_concrete", "minecraft:potent_sulfur", "minecraft:crimson_door"):
            self.assertNotIn(name, saved)

    def test_the_document_has_every_item_of_the_list(self):
        data = json.loads(items.OUT.read_text(encoding="utf-8"))
        rows = [line.split("`")[1] for line in items.DOC.read_text(encoding="utf-8").splitlines()
                if line.startswith("| ") and "`" in line]
        self.assertEqual(sorted(data["items"]), sorted(rows))


if __name__ == "__main__":
    unittest.main()
