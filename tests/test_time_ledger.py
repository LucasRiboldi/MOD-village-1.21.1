import importlib.util
import pathlib
import unittest

SCRIPT = pathlib.Path(__file__).resolve().parent.parent / "scripts" / "time_ledger.py"
SPEC = importlib.util.spec_from_file_location("time_ledger", SCRIPT)
time_ledger = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(time_ledger)

V2 = ("VC_TIME version=2 colony=ab12cd34 window=300s MASON[s=100 work=14 professional_travel=3 "
      "logistics_travel=0 productive_blocked=1 idle=1 navigation_failure=1 behavior_failure=0 no_demand=80]")


def summary(line):
    _, _, rows = next(time_ledger.reports([line]))
    return rows[0]


class VersionTwoTest(unittest.TestCase):
    def test_counts_are_exact_and_history_stays_separate(self):
        old = "VC_TIME version=1 colony=ab12cd34 window=300s MASON[s=300 walk=100]"
        new, windows = time_ledger.collect([old, V2], version=2)
        self.assertEqual(1, windows)
        self.assertEqual(100, new["MASON"]["total"])
        self.assertEqual(14, new["MASON"]["work"])
        historical, _ = time_ledger.collect([old, V2])
        self.assertEqual(300, historical["MASON"]["walk"])

    def test_rule_51_excludes_no_demand_from_its_denominator(self):
        _, _, pct, said = summary(V2)
        self.assertEqual(80, pct["no_demand"])
        self.assertIn("SEM DEMANDA (80%)", said)
        self.assertFalse(any(s.startswith("REGRA 51") for s in said), said)
        self.assertFalse(any(s.startswith(("TRABALHO EFETIVO", "DESLOCAMENTO PROFISSIONAL")) for s in said), said)
        over_limit = V2.replace("work=14", "work=9").replace("behavior_failure=0", "behavior_failure=5")
        _, _, _, said = summary(over_limit)
        self.assertTrue(any(s.startswith("REGRA 51 (40%") for s in said), said)

    def test_between_the_two_limits_only_the_goal_of_the_release_is_missed(self):
        for work, failure, missed in ((13, 1, False), (12, 2, True)):
            with self.subTest(failure=failure):
                line = V2.replace("work=14", f"work={work}").replace("behavior_failure=0", f"behavior_failure={failure}")
                _, _, _, said = summary(line)
                self.assertFalse(any(s.startswith("REGRA 51") for s in said), said)
                self.assertEqual(missed, "META DA 1.0 (25.0%, limite 20%)" in said, said)

    def test_empty_or_all_no_demand_does_not_raise_alerts(self):
        for total in (0, 9):
            with self.subTest(total=total):
                line = f"VC_TIME version=2 colony=ab12cd34 window=300s MASON[s={total} no_demand={total}]"
                _, _, _, said = summary(line)
                self.assertEqual(["SEM DEMANDA (100%)"] if total else [], said)

    def test_unknown_state_is_reported(self):
        line = "VC_TIME version=2 colony=ab12cd34 window=300s MASON[s=2 unknown_state=2]"
        _, _, pct, said = summary(line)
        self.assertEqual(100, pct["unknown_state"])
        self.assertTrue(any("unknown_state" in s for s in said), said)


def shares(work=0, walk=0, wait=0, blocked=0, idle=0, stranded=0):
    return {"work": work, "walk": walk, "wait": wait, "blocked": blocked, "idle": idle, "stranded": stranded}


class Rule51Test(unittest.TestCase):
    """Regra 51 (meta de 30-12): ocioso + bloqueado + encalhado acima de 30% reprova."""

    def test_idle_plus_blocked_above_thirty_fails(self):
        said = time_ledger.verdict("LUMBERJACK", shares(work=10, walk=44, idle=15, blocked=31))
        self.assertTrue(any(s.startswith("REGRA 51 (46%") for s in said), said)

    def test_thirty_exactly_passes(self):
        said = time_ledger.verdict("MASON", shares(work=40, walk=30, idle=20, blocked=10))
        self.assertFalse(any(s.startswith("REGRA 51") for s in said), said)
        self.assertIn("META DA 1.0 (30.0%, limite 20%)", said)

    def test_just_above_thirty_fails(self):
        said = time_ledger.verdict("MASON", shares(work=40, walk=29, idle=21, blocked=10))
        self.assertTrue(any(s.startswith("REGRA 51 (31%") for s in said), said)

    def test_waiting_is_an_alert_not_rule_51(self):
        said = time_ledger.verdict("CARPENTER", shares(work=11, walk=28, wait=52, idle=8, blocked=1))
        self.assertIn("ESPERA (52%)", said)
        self.assertFalse(any(s.startswith("REGRA 51") for s in said), said)

    def test_the_unemployed_are_left_out_of_the_account(self):
        seconds, windows = time_ledger.collect([
            "VC_TIME version=1 colony=6d54a0b5 window=300s MINER[s=300 work=50 idle=50] NONE[s=300 idle=100]"])

        self.assertEqual(1, windows)
        self.assertIn("MINER", seconds)
        self.assertNotIn("NONE", seconds, "Regra 270: o sem ofício entrou na conta")

    def test_the_unemployed_are_outside_the_rule(self):
        said = time_ledger.verdict("NONE", shares(idle=100))
        self.assertFalse(any(s.startswith("REGRA 51") for s in said), said)


if __name__ == "__main__":
    unittest.main()


class WaitReasonTest(unittest.TestCase):
    """Regra 339: a linha VC_TIME_WAIT diz em que pedido cada ofício esperou."""

    def test_wait_reasons_are_summed_by_profession(self):
        log = [
            "VC_TIME_WAIT version=1 colony=ab12cd34 window=300s SMELTER[s=90 SMELT_MATERIAL:IRON_INGOT=80 HELP=10]",
            "VC_TIME_WAIT version=1 colony=ab12cd34 window=300s SMELTER[s=20 SMELT_MATERIAL:IRON_INGOT=20]",
        ]
        reasons = time_ledger.collect_waits(log)
        self.assertEqual(100, reasons["SMELTER"]["SMELT_MATERIAL:IRON_INGOT"])
        self.assertEqual(10, reasons["SMELTER"]["HELP"])

    def test_blocked_reasons_have_their_own_line(self):
        """Regra 512: o bloqueio diz o pedido que esperava e a trava que o segurava."""
        log = [
            "VC_TIME_BLOCKED version=1 colony=ab12cd34 window=300s MASON[s=30 CRAFT_STONE_MATERIAL:SANDSTONE_WALL:HELD=30]",
        ]
        self.assertEqual({}, dict(time_ledger.collect_waits(log)))
        reasons = time_ledger.collect_waits(log, time_ledger.BLOCKED_LINE)
        self.assertEqual(30, reasons["MASON"]["CRAFT_STONE_MATERIAL:SANDSTONE_WALL:HELD"])
