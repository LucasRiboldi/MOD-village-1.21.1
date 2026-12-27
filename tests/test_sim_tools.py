"""Os dois medidores da simulação: pinned_report.py e sim_compare.py."""

import json
import pathlib
import sys
import tempfile
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "scripts"))

import pinned_report  # noqa: E402
import sim_compare  # noqa: E402


def state(t, x, what="walk"):
    return {"t": t, "worker": "a", "prof": "BUILDER", "action": "STATE", "what": what, "x": x, "y": 64, "z": 0}


class PinnedReportTest(unittest.TestCase):
    def test_back_and_forth_in_the_same_corner_is_one_episode(self):
        rows = [state(t, 10 + (t // 200) % 2) for t in range(0, 2600, 200)]
        self.assertEqual([(2400, "BUILDER", (10, 64, 0), 0)], pinned_report.episodes(rows))

    def test_who_walks_away_or_works_is_not_pinned(self):
        self.assertEqual([], pinned_report.episodes([state(t, t // 100) for t in range(0, 2600, 200)]))
        self.assertEqual([], pinned_report.episodes([state(t, 10, "work") for t in range(0, 2600, 200)]))


class SimCompareTest(unittest.TestCase):
    def test_reads_one_report_folder(self):
        with tempfile.TemporaryDirectory() as folder:
            root = pathlib.Path(folder)
            (root / "time_ledger.txt").write_text(
                "BUILDER (100 s) work=50.0% professional_travel=20.0% productive_blocked=10.0% idle=5.0% "
                "navigation_failure=5.0% behavior_failure=0.0% no_demand=10.0%\n", encoding="utf-8")
            (root / "signals.txt").write_text("obra concluída: 7\n", encoding="utf-8")
            (root / "latest.log").write_text(
                "VC_KEEPER version=1 day=1 keepers=2 toPave=9\nVC_COST_TICK version=1 ColonyCycle=2000000:89000:3\n"
                "VC_SUPPLY version=1 exception=X item=minecraft:white_wool count=4\n", encoding="utf-8")
            (root / "villagecolony-actions-1.jsonl").write_text(
                json.dumps({"action": "HARVESTED", "n": 3}) + "\n", encoding="utf-8")
            run = sim_compare.load(folder)
        self.assertEqual("50/20/20/10", run["BUILDER"])
        self.assertEqual(("7", "2", "9", "4", "3"), (run["obra concluída"], run["  keepers"], run["  toPave"],
                                                     run["lã branca surgida"], run["colhido"]))
        self.assertEqual("89 (soma 2.0s)", run["pico ms ColonyCycle"])


if __name__ == "__main__":
    unittest.main()
