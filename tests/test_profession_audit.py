"""Verifica a descoberta do diário pelo save e a medição da oficina."""

import gzip
import json
import sys
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import profession_audit
sys.path.pop(0)


class SaveActionJournalTest(unittest.TestCase):

    def test_save_discovers_its_journal_and_does_not_count_the_mirror_twice(self):
        with tempfile.TemporaryDirectory() as directory:
            instance = Path(directory)
            world = instance / "saves" / "Taiga"
            diary = world / "villagecolony" / "actions"
            diary.mkdir(parents=True)
            (world / "level.dat").write_bytes(b"fixture")
            session = "villagecolony-actions-20261220-123000-f6d47295-a48a-40a1-a249-cd39abc65e69.jsonl"
            row = {
                "t": 31, "colony": "81f07ae9", "worker": "5ade1421",
                "workerId": "5ade1421-e19a-44d4-8a50-04452bae6cfe",
                "prof": "CARPENTER", "action": "TASK_STARTED", "task": "CRAFT_WOOD_MATERIAL",
                "id": "1fd533dd", "ticks": 10,
            }
            (diary / session).write_text(json.dumps(row) + "\n", encoding="utf-8")
            mirror = instance / "logs" / session
            mirror.parent.mkdir()
            mirror.write_text(json.dumps(row, indent=None) + "\n\n", encoding="utf-8")
            args = SimpleNamespace(instance=instance, date="2026-12-20", save=["Taiga"],
                                   log=[], journal=[mirror], out=instance / "export")
            level = {"Data": {"LevelName": "Taiga", "LastPlayed": 1797768000000, "Time": 31}}
            with patch.object(profession_audit, "read_nbt", return_value=level):
                profession_audit.export(args)

            with gzip.open(args.out / "acoes.jsonl.gz", "rt", encoding="utf-8") as stream:
                rows = [json.loads(line) for line in stream]
            self.assertEqual(1, len(rows))
            self.assertEqual("Taiga", rows[0]["save"])
            self.assertEqual(row, rows[0]["registro"])
            self.assertEqual(f"saves/Taiga/villagecolony/actions/{session}", rows[0]["fonte"])
            workers = (args.out / "aldeoes.csv").read_text(encoding="utf-8")
            self.assertIn(row["workerId"], workers)
            self.assertEqual(0.5, profession_audit.task_durations([row])["task_ready_to_start_mediana_s"])

    def test_old_diary_does_not_claim_time_between_readiness_and_start(self):
        row = {"t": 31, "colony": "81f07ae9", "worker": "5ade1421",
               "action": "TASK_STARTED", "task": "CRAFT_WOOD_MATERIAL", "id": "1fd533dd"}
        measures = profession_audit.task_durations([row])
        self.assertEqual(0, measures["task_ready_to_start_pares"])
        self.assertIsNone(measures["task_ready_to_start_mediana_s"])
