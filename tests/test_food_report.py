"""O relatório de comida — Regra 787."""

import json
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "scripts"))
import food_report  # noqa: E402

LOG = [
    '[10:00:00] [Server thread/INFO]: VC_FOOD version=1 colony=a1b2c3d4 day=1 kind=HARVESTED item=carrot times=3 amount=9'
    ' ticks=0 detail="farm"',
    '[10:05:00] [Server thread/INFO]: VC_FOOD version=1 colony=a1b2c3d4 day=1 kind=COOKED item=cookie times=2 amount=16'
    ' ticks=400 detail="0f0f0f0f"',
    '[10:05:00] [Server thread/INFO]: VC_FOOD version=1 colony=a1b2c3d4 day=2 kind=MISSING item=egg times=1 amount=1'
    ' ticks=0 detail="cake: no egg from the flock"',
    'another line',
]


class FoodReportTest(unittest.TestCase):

    def test_the_log_becomes_amounts_time_and_gaps(self):
        colony = food_report.summarize(food_report.from_log(LOG))["a1b2c3d4"]
        self.assertEqual(colony["days"], {1, 2})
        self.assertEqual(colony["items"], {"carrot": {"HARVESTED": 9}, "cookie": {"COOKED": 16}})
        self.assertEqual(colony["cooking"], {"cookie": [2, 16, 400]})
        self.assertEqual(colony["missing"], {("egg", "cake: no egg from the flock"): [1, 1]})

    def test_the_text_says_the_time_and_the_reason(self):
        text = food_report.render(food_report.summarize(food_report.from_log(LOG)))
        self.assertIn("cookie: 2 preparo(s), 16 feito(s), 10.0 s cada", text)
        self.assertIn("egg: 1 vez(es), 1 ao todo — cake: no egg from the flock", text)

    def test_the_file_of_the_world_gives_the_same(self):
        with tempfile.TemporaryDirectory() as world:
            folder = os.path.join(world, "villagecolony", "food")
            os.makedirs(folder)
            fact = {"kind": "EATEN", "item": "bread", "times": 1, "amount": 4, "ticks": 0, "detail": "supper"}
            with open(os.path.join(folder, "2026-12-29.jsonl"), "w", encoding="utf-8") as handle:
                handle.write(json.dumps({"colony": "a1b2c3d4", "day": 3, "facts": [fact]}) + "\n")
            colony = food_report.summarize(food_report.read(world))["a1b2c3d4"]
        self.assertEqual(colony["items"], {"bread": {"EATEN": 4}})

    def test_without_a_record_it_says_so(self):
        self.assertIn("Sem registro", food_report.render({}))


if __name__ == "__main__":
    unittest.main()
