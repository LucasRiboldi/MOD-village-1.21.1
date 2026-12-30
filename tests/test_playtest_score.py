from contextlib import redirect_stdout
import io
import json
from pathlib import Path
import tempfile
import unittest

from scripts import playtest_score as score

BEST = dict(a_pe=100, a_pe_perto=100, anda_maior2=0, anda_de2=0, perto_maior2=0, perto_de2=0, perdido=10, andando=10, oficios_fora=0,
            paradas=0, obras_dia=4, ligadas=100, camas=100, ciclo_medio=10, ciclo_p95=20, surgidos=0, mina_parada=0, defeitos=0, regressoes=0)
WORST = dict(a_pe=50, a_pe_perto=50, anda_maior2=20, anda_de2=50, perto_maior2=20, perto_de2=50, perdido=100, andando=100, oficios_fora=100,
             paradas=50, obras_dia=0, ligadas=0, camas=0, ciclo_medio=900, ciclo_p95=900, surgidos=900, mina_parada=90, defeitos=9, regressoes=9)


def state(tick, villagers, beds, mod="0.4.329"):
    return "[08:00:00] [Server thread/INFO]: VC_STATE " + json.dumps(dict(
        mod=mod, tick=tick, colony="9cfab189", biome="savanna", people=dict(villagers=villagers, beds=beds)))


def terrain(over2=80, two=385):
    return dict(start=dict(dry=1000, reached=900, ways=dict(buildings=21, linked=21),
                           near=dict(dry=500, reached=490, two=400, over2=100, walk_two=50, walk_over2=25)), end=dict(dry=1000, reached=920, ways=dict(buildings=21, linked=21),
                         near=dict(dry=500, reached=495, two=two, over2=over2, walk_two=20, walk_over2=10)))


LOG = [
    state(1_200, 10, 9),
    "x VC_TIME version=2 colony=9cfab189 window=300s MINER[s=100 work=60 professional_travel=20 idle=20] "
    "SMELTER[s=100 work=20 idle=10 no_demand=70] NONE[s=100 idle=100]",
    "x VC_STUCK colony=9cfab189 villager=a profession=NONE pos=1,2,3 ticks=200",
    "x VC_STUCK colony=9cfab189 villager=a profession=NONE pos=1,2,3 ticks=200",
    'x VC_EVENT {"type":"build_finished"}',
    'x VC_EVENT {"type":"build_finished"}',
    "x Mine 9cfab189 closed its stair before the hall — it keeps its one stair under the arch and tries it again",
    "x Mine 9cfab189 closed its stair before the hall — it keeps its one stair under the arch and tries it again",
    "x Mine aaaaaaaa closed its stair before the hall — it keeps its one stair under the arch and tries it again",
    "x VC_SUPPLY version=1 exception=WAITED_TOO_LONG rule=128 colony=9cfab189 item=dirt count=30",
    state(73_200, 20, 19),
]


class PlaytestScoreTest(unittest.TestCase):

    def test_the_ruler_sums_one_hundred_and_ends_at_zero(self):
        self.assertEqual(100, sum(item.points for item in score.RULER))
        self.assertEqual(100, score.grade(BEST)["nota"])
        self.assertEqual(0, score.grade(WORST)["nota"])

    def test_the_points_fall_in_a_straight_line_between_the_two_limits(self):
        item = score.Item("x", "x", "x", 10, best=20, worst=60)

        self.assertEqual(10, item.earned(5))
        self.assertEqual(5, item.earned(40))
        self.assertEqual(0, item.earned(70))

    def test_the_session_is_measured_per_villager_and_per_day(self):
        found = score.measure(LOG, terrain())

        self.assertEqual("0.4.329", found["versao"])
        self.assertEqual("savanna", found["bioma"])
        self.assertEqual(60, found["minutos"])
        self.assertEqual(15, found["aldeoes"])
        values = found["medidas"]
        # Uma hora com 15 aldeões: 2 paradas e 30 blocos surgidos.
        self.assertEqual(0.13, values["paradas"])
        self.assertEqual(2, values["surgidos"])
        # Três dias de jogo de 20 minutos, 2 obras.
        self.assertEqual(0.67, values["obras_dia"])
        self.assertEqual(95, values["camas"])
        self.assertEqual(92, values["a_pe"])
        self.assertEqual(99, values["a_pe_perto"])
        self.assertEqual(16, values["perto_maior2"])
        self.assertEqual((2, 4), (values["anda_maior2"], values["anda_de2"]))

    def test_each_barren_retry_of_the_stair_counts_half_a_minute_of_a_stopped_mine(self):
        # Duas retomadas desta vila, de 600 tiques cada, em 72.000; a da vila vizinha não conta.
        self.assertEqual(1.7, score.measure(LOG, terrain())["medidas"]["mina_parada"])

        stopped = score.measure(LOG + ["x Mine 9cfab189 closed its stair before the hall"] * 200, terrain())
        self.assertEqual(100, stopped["medidas"]["mina_parada"])
        self.assertEqual([0, 8], score.finish(stopped)["grupos"]["Mina"])

    def test_a_slope_that_is_only_steep_on_the_diagonal_costs_little(self):
        self.assertEqual(100, score.grade(dict(BEST, perto_de2=5))["nota"])
        self.assertEqual(96, score.grade(dict(BEST, perto_de2=50, perto_maior2=20))["nota"])

    def test_the_ground_keeps_how_it_was_born(self):
        found = score.measure(LOG, terrain())

        self.assertEqual(dict(a_pe=90, a_pe_perto=98, anda_maior2=5, anda_de2=10, perto_maior2=20, perto_de2=80), found["nasceu"])
        text = score.markdown(score.finish(found), None)
        self.assertIn("| Chão da vila a que se chega a pé | 90% | 92% |", text)

    def test_lost_time_ignores_the_hours_without_an_order(self):
        values = score.measure(LOG, terrain())["medidas"]

        # 30 s perdidos em 130 s com pedido; o fundidor perde 10 de 30 e o mineiro, 20 de 100. A nota conta
        # a partir de 15%, mesmo com a meta em 30%: a régua não muda com ela, e os jogos antigos continuam comparáveis.
        self.assertEqual(23.1, values["perdido"])
        self.assertEqual(15.4, values["andando"])
        self.assertEqual(100, values["oficios_fora"])

    def test_every_number_says_whether_it_got_better_or_worse(self):
        before = dict(medidas=dict(BEST, perdido=30, obras_dia=1, camas=100))
        now = dict(medidas=dict(BEST, perdido=45, obras_dia=2, camas=99))
        verdicts = {row["id"]: row["leitura"] for row in score.compare(before, now)}

        self.assertEqual("piorou", verdicts["perdido"])
        self.assertEqual("melhorou", verdicts["obras_dia"])
        self.assertEqual("igual", verdicts["camas"])

    def test_the_report_lists_what_got_worse_even_when_the_score_rises(self):
        before = score.finish(dict(versao="0.4.326", bioma="savanna", minutos=104, aldeoes=17, medidas=dict(BEST, perdido=60)))
        now = score.finish(dict(versao="0.4.329", bioma="savanna", minutos=153, aldeoes=32, medidas=dict(BEST, ciclo_p95=300)))
        text = score.markdown(now, before)

        self.assertIn("0.4.326", text)
        worse = text.split("## O que piorou", 1)[1].split("##", 1)[0]
        self.assertIn("Ciclo da vila, 95% abaixo de", worse)
        self.assertNotIn("Tempo perdido", worse)

    def test_a_session_with_no_previous_one_has_no_comparison(self):
        now = score.finish(dict(versao="0.4.329", bioma="savanna", minutos=153, aldeoes=32, medidas=dict(BEST)))

        self.assertIn("Sem avaliação anterior", score.markdown(now, None))

    def test_the_history_replaces_the_same_session_and_keeps_the_others(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder, "notas.json")
            first = dict(versao="0.4.326", vila="ea383dd2", nota=50)
            score.record(path, first)
            score.record(path, dict(versao="0.4.329", vila="9cfab189", nota=60))
            score.record(path, dict(versao="0.4.329", vila="9cfab189", nota=61))
            history = score.history(path)

            self.assertEqual([50, 61], [entry["nota"] for entry in history])
            self.assertEqual(first, score.previous(history, history[-1]))
            self.assertIsNone(score.previous(history, first))

    def test_recording_requires_the_defects_of_the_notes(self):
        with tempfile.TemporaryDirectory() as folder:
            log = Path(folder, "latest.log")
            log.write_text("\n".join(LOG), encoding="utf-8")
            with redirect_stdout(io.StringIO()), self.assertRaises(SystemExit):
                score.main(["--log", str(log), "--fotos", folder, "--historico", str(Path(folder, "n.json")), "--gravar"])


if __name__ == "__main__":
    unittest.main()
