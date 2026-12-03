"""Regra 407: o relatório do diário dos lotes acha os problemas perto do centro e diz de onde cada busca partiu."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "scripts"))

import lot_report  # noqa: E402


def row(lot, outcome, search="VILLAGE_ROADS", block="minecraft:grass_block", detail="offset 3 from street y=71"):
    return {"t": 1, "colony": "1c3218f1", "search": search, "from": [0, 0], "lot": list(lot), "size": [7, 9, 7],
            "outcome": outcome, "at": [lot[0], 72, lot[1]], "block": block, "detail": detail}


STATE = 'VC_STATE {"schema":1,"colony":"1c3218f1","x":0,"z":0}'


class LotReportTest(unittest.TestCase):

    def test_near_refusals_become_a_problem_with_block_and_detail(self):
        rows = [row((5 + i, 5), "OFF_ROAD_LEVEL") for i in range(6)] + [row((80, 80), "ACCEPTED", detail="")]
        summary = lot_report.summarize(rows, lot_report.centers([STATE]))

        self.assertEqual(1, len(summary["accepted"]))
        self.assertTrue(summary["problems"][0].startswith("6 lotes a até 32 blocos do centro recusados por "
                                                          "OFF_ROAD_LEVEL; bloco mais comum minecraft:grass_block"),
                        summary["problems"])
        self.assertIn("detalhe mais comum \"offset N from street y=N\"", summary["problems"][0])
        self.assertEqual(6, summary["by_reason_band"]["OFF_ROAD_LEVEL"]["0-16"])

    def test_the_report_says_where_each_search_started_and_flags_no_lot(self):
        rows = [row((10, 10), "NO_GROUND", search="LUMBERJACK_HOME")]
        rows[0]["from"] = [-232, 748]
        text = "\n".join(lot_report.lines(lot_report.summarize(rows, {})))

        self.assertIn("LUMBERJACK_HOME", text)
        self.assertIn("-232,748", text)
        self.assertIn("nenhum lote aceito em 1 testados", text)

    def test_center_comes_from_vc_state(self):
        self.assertEqual({"1c3218f1": (-189, 695)},
                         lot_report.centers(['[x] VC_STATE {"colony":"1c3218f1","x":-189,"z":695}']))


if __name__ == "__main__":
    unittest.main()
