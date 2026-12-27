import importlib.util
import pathlib
import unittest

SCRIPT = pathlib.Path(__file__).resolve().parent.parent / "scripts" / "cost_ledger.py"
SPEC = importlib.util.spec_from_file_location("cost_ledger", SCRIPT)
cost_ledger = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(cost_ledger)

ONE = ("[12:00:00] [Server thread/INFO] (villagecolony) VC_COST version=1 colonies=1 detect_us=1000"
       " lifecycle_us=0 population_us=500 chests_us=2000 planner_us=8000 assign_us=300"
       " workers_us=700 other_us=500 total_us=13000")
FOUR = ONE.replace("colonies=1", "colonies=4").replace("planner_us=8000", "planner_us=20000")


class CostLedgerTest(unittest.TestCase):

    def test_reads_the_line_written_by_cycle_cost(self):
        samples = cost_ledger.parse([ONE, "linha qualquer", FOUR])

        self.assertEqual(2, len(samples))
        self.assertEqual(1, samples[0][0])
        self.assertEqual(8000, samples[0][1]["planner"])
        self.assertEqual(13000, samples[0][1]["total"])

    def test_groups_by_number_of_colonies_in_milliseconds(self):
        result, counts = cost_ledger.summarize(cost_ledger.parse([ONE, ONE, FOUR]))

        self.assertEqual(2, counts["1 colônia"])
        self.assertEqual(1, counts["4+ colônias"])
        self.assertAlmostEqual(8.0, result["1 colônia"]["planner"][0])
        self.assertAlmostEqual(20.0, result["4+ colônias"]["planner"][2])

    def test_a_log_without_samples_is_reported_not_silent(self):
        self.assertEqual([], cost_ledger.parse(["[12:00:00] nada aqui"]))

    def test_reads_the_road_graph_cost_line(self):
        line = ("[12:00:00] [Server thread/INFO] (villagecolony) VC_COST_ROADS version=1 colony=6cd10dfe build_us=4200"
                " routed=16 budget=32 queued=3 links=40")
        builds = cost_ledger.parse_roads([line, "linha qualquer", line.replace("build_us=4200", "build_us=800")])
        summary = cost_ledger.summarize_roads(builds)

        self.assertEqual(2, len(builds))
        self.assertEqual(32, builds[0]["budget"])
        self.assertAlmostEqual(4.2, summary["build_ms"][2])
        self.assertAlmostEqual(2.5, summary["build_ms"][0])

    def test_reads_what_each_work_costs_in_the_tick(self):
        line = ("[12:00:00] [Server thread/INFO] (villagecolony) VC_COST_TICK version=1 ticks=6000 workers=14"
                " FarmerWork=600000:3000:200 GradeReading=120000:24000:40 rule=740")
        windows = cost_ledger.parse_ticks([line, "linha qualquer", line.replace("FarmerWork=600000:3000:200", "FarmerWork=0:0:1")])
        rows, workers = cost_ledger.summarize_ticks(windows)

        self.assertEqual(2, len(windows))
        self.assertEqual(14, workers)
        self.assertEqual("FarmerWork", rows[0]["work"])
        # 600 ms em 12.000 tiques: 0,05 ms por tique; 14 aldeões: 3,6 µs cada um por tique.
        self.assertAlmostEqual(0.05, rows[0]["ms_per_tick"])
        self.assertAlmostEqual(50 / 14, rows[0]["us_per_worker"])
        self.assertAlmostEqual(24.0, rows[1]["peak_ms"])

    def test_a_part_of_a_work_is_not_counted_twice(self):
        line = ("[12:00:00] [Server thread/INFO] (villagecolony) VC_COST_TICK version=1 ticks=1000 workers=10"
                " StrandedEscape=500000:9000:1000 StrandedEscape_lots=300000:8000:50 FarmerWork=100000:200:1000")
        rows, _ = cost_ledger.summarize_ticks(cost_ledger.parse_ticks([line]))

        self.assertEqual(["StrandedEscape", "FarmerWork"], [row["work"] for row in cost_ledger.whole_works(rows)])
        self.assertEqual({"StrandedEscape": ["StrandedEscape_lots"]},
                         {work: [row["work"] for row in parts] for work, parts in cost_ledger.parts_of(rows).items()})

    def test_reads_the_worst_slice_of_a_road_graph_build(self):
        line = ("[12:00:00] [Server thread/INFO] (villagecolony) VC_COST_ROADS version=1 colony=6cd10dfe build_us=42000"
                " routed=16 budget=32 queued=3 links=40 slices=17 worst_us=5100")
        old = line[:line.index(" slices=")]
        summary = cost_ledger.summarize_roads(cost_ledger.parse_roads([line]))

        self.assertAlmostEqual(17, summary["slices"][2])
        self.assertAlmostEqual(5.1, summary["worst_ms"][2])
        self.assertAlmostEqual(42.0, cost_ledger.summarize_roads(cost_ledger.parse_roads([old]))["worst_ms"][2])


if __name__ == "__main__":
    unittest.main()
