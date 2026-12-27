import importlib.util
import pathlib
import sys
import unittest
import unittest.mock

SCRIPTS = pathlib.Path(__file__).resolve().parent.parent / "scripts"
sys.path.insert(0, str(SCRIPTS))
SPEC = importlib.util.spec_from_file_location("game_report", SCRIPTS / "game_report.py")
game_report = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(game_report)

LOG = [
    "VC_TIME version=1 colony=ab12cd34 window=300s SMELTER[s=300 work=20 walk=10 wait=10 blocked=10 idle=50 stranded=0]",
    "VC_VILLAGER_DEATH version=1 colony=ab12cd34 worker=aa11bb22 prof=MINER cause=fall at=10, 40, 5",
    "VC_VILLAGER_DAY version=1 colony=ab12cd34 day=3 villagers=1 aa11bb22=MINER,9000,0,100,300,12",
    "VC_FLOW version=1 day=3 items=1 oak_planks=10,3,0,40,52,5",
    "VC_VANILLA_JOB version=1 action=stripped worker=cc33dd44 trade=farmer",
    "VC_PLAYER_INSIST version=1 system=obra block=air target=construcao count=1 gap=400 at=10, 64, 5",
    "VC_GRADE version=1 colony=ab12cd34 day=3 columns=900 anchors=120 doors=4 out=200 path=60 steps=75 pending=310 "
    "conflicts=2 ms=14",
]


class GameReportTest(unittest.TestCase):
    """Regra 344, telemetria T6: os achados mais graves primeiro, num relatório só."""

    def test_the_findings_come_in_order_of_weight(self):
        found = [text for _rank, text in game_report.findings(LOG, [])]
        self.assertTrue(found[0].startswith("⚠ Para corrigir — o jogador refez 1× em 10, 64, 5"), found)
        self.assertTrue(all(text.startswith("SMELTER: ") for text in found[1:3]), found)
        self.assertTrue(any(text.startswith("SMELTER: REGRA 51") for text in found), found)
        self.assertTrue(any("morreu: fall" in text for text in found), found)
        self.assertTrue(any("300 s sem cama" in text for text in found), found)
        self.assertTrue(any("oak_planks: +5 por fora" in text for text in found), found)
        self.assertEqual("ofício Vanilla farmer stripped 1×", found[-1])

    def test_version_two_findings_match_the_ledger(self):
        row = ("VC_TIME version=2 colony=ab12cd34 window=300s SMELTER[s=100 work=20 "
               "productive_blocked=30 no_demand=50]")
        found = game_report.findings([row], [])
        self.assertTrue(any("SEM DEMANDA (50%)" in text for _, text in found), found)
        _, _, rows = next(game_report.time_ledger.reports([row]))
        _, _, _, said = rows[0]
        self.assertCountEqual([(1, f"SMELTER: {phrase}") for phrase in said], found)

    def test_the_report_has_the_findings_and_every_section(self):
        report = game_report.build(LOG, [], "2026-11-20 20:00")
        self.assertIn("## Achados, do mais grave ao menos", report)
        for title in ("Tempo por ofício", "Tarefas", "Linha do tempo dos aldeões", "Balanço dos itens",
                      "Blocos e travas", "Interferência do jogador", "Plano de alturas"):
            self.assertIn("## " + title, report)

    def test_no_line_ends_in_a_blank(self):
        records = [{"t": 0, "worker": "aa11bb22", "prof": "FARMER", "action": "STATE", "what": "IDLE"}]
        with unittest.mock.patch.object(game_report.villager_timeline, "render", lambda _: "  em 1,2,3      "):
            report = game_report.build(LOG, records, "2026-12-18 20:00")
        self.assertEqual([], [line for line in report.split("\n") if line != line.rstrip()])

    def test_the_grade_plan_shows_one_row_per_day(self):
        report = game_report.build(LOG, [], "2026-11-25 20:00")
        section = report.split("## Plano de alturas", 1)[1]
        self.assertIn("ab12cd34", section)
        self.assertRegex(section, r"ab12cd34\s+3\s+900\s+120\s+4\s+200\s+60\s+75\s+310\s+2\s+14")

    def test_the_doors_without_a_way_of_the_last_day_are_a_finding(self):
        """Regra 617: a linha diz quantas portas não têm caminho a pé e onde estão as primeiras."""
        lines = LOG + [
            "VC_GRADE version=1 colony=ab12cd34 day=4 columns=900 anchors=120 doors=4 out=200 path=60 steps=70 "
            "pending=300 conflicts=2 ms=15 blocked=0 walls=1 rings=3/12/0/0/285 closed=2 at=[-3018,3388;10,20]",
        ]
        found = [text for _rank, text in game_report.findings(lines, [])]
        self.assertIn("colônia ab12cd34: 2 porta(s) sem caminho a pé no dia 4, em -3018,3388;10,20", found)
        section = game_report.build(lines, [], "2026-12-24 20:00").split("## Plano de alturas", 1)[1]
        self.assertRegex(section, r"ab12cd34\s+4\s+900(\s+\d+){8}\s+0\s+1\s+2\s+3/12/0/0/285")

    def test_the_walls_only_the_plan_makes_are_a_finding(self):
        """Regra 759: o degrau de 3 ou mais que só o plano cria sai na linha; o do último dia é achado."""
        lines = LOG + [
            "VC_GRADE version=1 colony=ab12cd34 day=5 columns=900 anchors=120 doors=4 out=200 path=60 steps=70 "
            "pending=300 conflicts=2 ms=15 blocked=0 walls=1 rings=3/12/0/0/285 closed=0 at=[] new_walls=7",
        ]
        found = [text for _rank, text in game_report.findings(lines, [])]
        self.assertIn("colônia ab12cd34: o plano de alturas cria 7 paredão(ões) de 3 ou mais no dia 5", found)

    def test_the_blocked_doors_of_the_last_day_are_a_finding(self):
        """Regra 528: a linha nova traz as portas tapadas; a antiga, sem o campo, mostra um traço."""
        lines = LOG + [
            "VC_GRADE version=1 colony=ab12cd34 day=4 columns=900 anchors=120 doors=4 out=200 path=60 steps=70 "
            "pending=300 conflicts=2 ms=15 blocked=2 walls=4321 rings=3/12/0/0/285",
        ]
        section = game_report.build(lines, [], "2026-12-18 20:00").split("## Plano de alturas", 1)[1]
        self.assertRegex(section, r"ab12cd34\s+3\s+900(\s+\d+){8}\s+-")
        self.assertRegex(section, r"ab12cd34\s+4\s+900(\s+\d+){8}\s+2\s+4321\s+-\s+3/12/0/0/285")
        found = [text for _rank, text in game_report.findings(lines, [])]
        self.assertIn("colônia ab12cd34: 2 porta(s) tapada(s) no dia 4", found)
