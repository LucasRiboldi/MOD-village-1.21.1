# Continuidade da 0.4.343

Índice para o agente que assume o projeto. Comece pelo [HANDOFF](../../HANDOFF.md), que diz o próximo passo. As versões
até a 0.4.293 estão no [índice anterior](continuidade-0.4.293.md).

## Histórico e provas

| Versões | Trabalho | Evidência |
| --- | --- | --- |
| 0.4.294–0.4.298 | Carvão da fornalha, terreno em patamares, vez dos lenhadores | Jogadas, menos a 0.4.296. Auditorias [0.4.295](relatorios/jogo-20261223-0115-04295-auditoria.md), [0.4.297](relatorios/jogo-20261223-1944-04297-auditoria.md) e [0.4.298](relatorios/jogo-20261224-0109-04298-auditoria.md) |
| 0.4.299–0.4.312 | Mina e sono, setores de trabalho, rede de estoque, frio, rebanho | Jogadas a 0.4.302, 0.4.304, 0.4.306, 0.4.308, 0.4.310 e 0.4.312. ADR-091 a ADR-094 |
| 0.4.313–0.4.322 | Nivelar por lado de construção, mina até o fundo, cama do filho | Jogada a [0.4.318](relatorios/jogo-20261225-1846-04318-deserto-auditoria.md). ADR-095 a ADR-098 |
| 0.4.323–0.4.332 | Lista única de itens, água da vila, chão reto no nascimento, trabalho em pedaços | Jogadas a 0.4.323, 0.4.326, 0.4.329 e [0.4.332](relatorios/jogo-20261226-1257-04332-taiga-neve-auditoria.md). ADR-099 a ADR-103 |
| 0.4.333–0.4.336 | Busca de árvore com descanso, vila em patamares, casca da mina na caverna | Jogadas a [0.4.335](relatorios/jogo-20261226-1558-04335-savana-taiga-auditoria.md) e a [0.4.336](relatorios/jogo-20261226-1902-04336-taiga-auditoria.md). ADR-104 |
| 0.4.337–0.4.340 | Guarda única da mina, terreno sem paredão, obra sem parada, vila plana | [Jogada com a 0.4.343](relatorios/jogo-20261227-0238-04343-taiga-deserto-auditoria.md). Regras 751 a 766, ADR-105 e ADR-106 |
| 0.4.341–0.4.343 | Ofício e cama, lã da ovelha, ruas sem travada, Construtor preso | [Jogada na 0.4.343](relatorios/jogo-20261227-0238-04343-taiga-deserto-auditoria.md). Regras 767 a 775, ADR-107. [Simulação](relatorios/simulacao-20261227-04342-contra-04340.md) |
| 0.4.344–0.4.347 | Os dez pontos da 0.4.343: travadas, mina, comida, moradores, lã e terreno | [Jogada na 0.4.347](relatorios/jogo-20261229-2149-04347-taiga-auditoria.md). Regras 776 a 791, ADR-108 a ADR-111. [Registro](../releases/v0.4.347.md) |
| 0.4.348–0.4.351 | Opção C do jogo da 0.4.347: arbusto, telhado, plantação, altura das casas, estoque e ofícios mais ativos | Sem jogo. Regras 792 a 804, ADR-112. [Registro](../releases/v0.4.351.md) |
| 0.4.352 | Pastor preso, lote já limpo e pergunta de caminho | Sem jogo. Regras 804 a 808, ADR-113. [Registro](../releases/v0.4.352.md) |

O detalhe de cada versão está no [CHANGELOG](../../CHANGELOG.md) e em `docs/releases/`. As rodadas do Sentinela e os
SHA-256 estão no HANDOFF.

## Notas dos jogos

Notas na régua em vigor no dia, de 0 a 100. A régua atual é a 4, e o `playtest_score.py` refaz a anterior ao comparar. Medidas em [notas-playtest.json](notas-playtest.json) (`python scripts/playtest_score.py`).

| Versão | Bioma | Nota |
| --- | --- | --- |
| 0.4.326 | savana | 73 |
| 0.4.329 | savana | 69 |
| 0.4.332 | taiga / planície nevada | 61 / 62 |
| 0.4.335 | savana / taiga | 78 / 63 |
| 0.4.336 | taiga | 67 |
| 0.4.343 | taiga / deserto | 61 / 59 |
| 0.4.347 | taiga | 66 |

Compare o próximo jogo com o último do mesmo bioma. Biomas diferentes têm notas diferentes no mesmo código.

## Como comparar duas versões sem jogar

1. Crie cópias descartáveis do repositório: `git worktree add --detach ../vc-base-a <commit>`. A simulação ocupa a pasta
   por vários minutos, e a pasta de trabalho fica livre.
2. Em cada cópia, rode `python scripts/biome_sim.py plains desert savanna fixed-taiga --days 4`. Duas cópias podem rodar
   juntas, com `VC_SIM_PORT=1` e `VC_SIM_PORT=2`. Cada bioma leva cerca de 8 minutos.
3. Compare com `python scripts/sim_compare.py <título> <pasta>...`. As pastas ficam em `run/biome-sim/reports/<bioma>`.
4. Procure quem ficou preso com `python scripts/pinned_report.py <pasta>...`.
5. Rode o mesmo código duas ou três vezes antes de culpar uma mudança. Na 0.4.342 a taiga terminou com 16, 20 e 21
   aldeões sem nenhuma diferença de código.

`docs/testing/sim-baseline.json`, usado pelo perfil `longo` do Sentinela, ainda é da 0.4.92.

Base de comparação da taiga simulada:

| Medida | 0.4.342, três rodadas | 0.4.343, duas rodadas |
| --- | --- | --- |
| Aldeões no fim | 16, 21 e 20 | 22 e 19 |
| Obras concluídas | 8, 7 e 3 | 7 e 7 |
| Construtor, tempo perdido | 34%, 30% e 64% | 33% e 34% |
| Pastor, tempo perdido | 13% a 36% | 42% e 38% |

## O que falta provar

1. **Lentidão da vila velha:** achados 1 e 2 da [auditoria de 27-12](relatorios/jogo-20261227-0238-04343-taiga-deserto-auditoria.md). As vilas simuladas de 4 dias não a mostram: ela aparece
   depois do dia 20.
2. **Resgate do Construtor:** atuou 3 vezes na taiga de 27-12. Nas quatro vilas simuladas a armadilha não se repetiu.
3. **Pontos abertos com prioridade:** no topo do [TODO](../../TODO.md).
4. **Versão 1.0:** [critérios](../audit/road-to-1.0/15-RELEASE-CRITERIA.md) e [estado](../audit/road-to-1.0/AUDIT-STATE.md).
