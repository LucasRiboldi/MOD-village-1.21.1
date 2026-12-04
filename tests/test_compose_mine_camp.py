"""Regra 412 (ADR-068): o molde da boca da mina tem o arco inteiro e a casa do mineiro colada nele, no mesmo nível."""

import importlib.util
import sys
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent.parent / "scripts" / "compose_mine_camp.py"
SPEC = importlib.util.spec_from_file_location("compose_mine_camp", SCRIPT)
camp = importlib.util.module_from_spec(SPEC)
sys.modules["compose_mine_camp"] = camp
SPEC.loader.exec_module(camp)


def pieces(root):
    palette = root["palette"][1][1]
    out = {}
    for block in root["blocks"][1][1]:
        name = palette[block["state"][1]]["Name"][1]
        if name != "minecraft:air":
            out[tuple(camp.ints(block, "pos"))] = name
    return out


class ComposeMineCampTest(unittest.TestCase):

    def setUp(self):
        self.arch = camp.load(camp.ARCH)
        self.houses = sorted(camp.ROOT.glob("colony/**/miner_house.nbt"))

    def test_every_style_has_an_up_to_date_camp(self):
        """Regra 412: cada estilo tem o molde, e ele é o que o script monta das fontes de hoje."""
        self.assertGreaterEqual(len(self.houses), 6)
        self.assertEqual(0, camp.main(["--check"]), "rode python scripts/compose_mine_camp.py")

    def test_the_arch_stands_whole_one_block_above_the_floor(self):
        """Regra 412: o arco do molde é o mine_arch.nbt, peça por peça, com o chão dele no nível da casa."""
        arch = {(x, y + 1, z): name for (x, y, z), name in pieces(self.arch).items()}
        for house in self.houses:
            composed = pieces(camp.compose(self.arch, camp.load(house)))
            for at, name in arch.items():
                self.assertEqual(name, composed.get(at), "%s: peça do arco %s" % (house.parent.name, at))

    def test_the_house_is_glued_to_the_arch_on_the_side_away_from_the_chest(self):
        """Regra 412: a casa começa na coluna seguinte ao arco, do lado oposto ao baú, com o piso em y 0."""
        for house in self.houses:
            composed = camp.compose(self.arch, camp.load(house))
            house_cells = [at for at in pieces(composed) if at[0] >= camp.ARCH_WIDTH]
            self.assertEqual(camp.ARCH_WIDTH, min(x for x, _, _ in house_cells), house.parent.name)
            self.assertEqual(0, min(y for _, y, _ in house_cells), "o piso da casa saiu do nível do arco")
            chest = [at for at, name in pieces(self.arch).items() if name == "minecraft:chest"]
            self.assertTrue(all(x < camp.ARCH_WIDTH // 2 for x, _, _ in chest), "o baú do arco mudou de lado")

    def test_the_door_faces_whoever_comes_to_the_mine(self):
        """Regra 412: a porta da casa fica na fileira do arco (z 0), virada para quem chega."""
        for house in self.houses:
            composed = pieces(camp.compose(self.arch, camp.load(house)))
            doors = [at for at, name in composed.items() if name.endswith("_door")]
            self.assertTrue(doors, house.parent.name)
            self.assertTrue(all(z == 0 for _, _, z in doors), "%s: porta em %s" % (house.parent.name, doors))


if __name__ == "__main__":
    unittest.main()
