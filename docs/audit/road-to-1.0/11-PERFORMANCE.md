# 11 — Desempenho

**Fase 10 da Operação Road to 1.0.** Data: 2026-12-02. Escolha do autor: 🅲. Medido de três formas:
o log do jogo do autor, a simulação de bioma com o JFR (Java Flight Recorder) e um roteiro de Spark para o autor.
Código de produção igual ao de `5c807933`.

## 1. O jogo do autor (0.4.155)

O `latest.log` de 27-11 cobre das 3h59 às 14h07, com 89 mods carregados (Sodium, Iris, Litematica, os mapas do Xaero,
Spark…). Ferramentas do projeto: `scripts/cost_ledger.py`, `time_ledger.py` e `game_report.py`. As saídas ficaram em
`build/audit/perf/`, fora do git.

### Custo do ciclo longo da colônia (`VC_COST`, 118 amostras, 1 colônia)

| Fase | Média (ms) | p95 (ms) | Máximo (ms) |
|---|---:|---:|---:|
| `workers` (o `run` de cada profissão) | 40,2 | 118,8 | 165,4 |
| `planner` | 6,9 | 28,8 | 114,2 |
| `detect` | 4,3 | 6,4 | 10,6 |
| `population` | 2,6 | 3,1 | 98,9 |
| `assign` | 1,2 | 2,4 | 23,1 |
| **total** | **55,5** | **150,6** | **207,5** |

[FATO] O ciclo longo roda num tick só, a cada 30 s. Com média de 55 ms e p95 de 150 ms, ele **estoura sozinho o
orçamento de um tick (50 ms)** e causa um engasgo a cada 30 s. O próprio `check-tick-budget.sh` do projeto reprova acima
de 50 ms de p95.

[FATO] **O custo cresce ao longo do jogo:** a média por hora vai de 23 ms (4h) para 97 ms (10h a 14h). A fase `workers`
domina.

### Os 219 avisos de atraso do servidor

[FATO] O servidor avisou 219 vezes "Can't keep up", com atraso mediano de **3,9 s** e máximo de 5,4 s. **Todos entre
6h e 8h.** O ciclo da colônia não acompanha: entre 6h e 8h ele custou 30 a 42 ms, e entre 10h e 14h, quando custou 97 ms,
não houve nenhum aviso.

[INFERÊNCIA] A causa dos atrasos de vários segundos **não está no ciclo medido**. Pode estar nos handlers de tick fora
do `CycleCost`, na gravação do mundo, na geração de chunk ou em outro mod. Só um perfil decide: ver o
[roteiro do Spark](tests/roteiro-spark.md).

### Tempo dos aldeões (Regra 51: ocioso + bloqueado + encalhado ≤ 15%)

| Ofício | Trabalho | Ocioso + bloqueado | Veredito |
|---|---:|---:|---|
| FARMER | 75% | 9% | ok |
| BUILDER | 37% | 47% | Regra 51; 21% bloqueado |
| LUMBERJACK | 5% | 28% | Regra 51; 66% andando |
| MINER | 1% | 33% | Regra 51; 35% esperando |
| CARPENTER | 10% | 59% | Regra 51 |
| GROUNDSKEEPER | 17% | 69% | Regra 51 |
| SHEPHERD | 1% | 74% | Regra 51 |
| MASON | 3% | 83% | Regra 51 |
| SMELTER | 2% | 89% | Regra 51 |

[FATO] **8 das 9 profissões violam a Regra 51 nesse jogo.** As esperas mais longas do log mostram três problemas:

- **pedidos de terra roteados para fabricação** que não existe: `CARPENTER CRAFT_WOOD_MATERIAL:DIRT` 1.426 s,
  `MASON CRAFT_STONE_MATERIAL:DIRT` 998 s, `SMELTER CRAFT_METAL_MATERIAL:DIRT` 895 s;
- **pastor esperando pedregulho**: `CRAFT_TEXTILE_MATERIAL:COBBLESTONE`;
- **mineiro esperando** `COLLECT_STONE:COBBLESTONE` por 7.162 s.

O relatório do jogo registra também 1 construtor afogado e 12 aldeões sem cama por longos períodos (até 26.120 s).

## 2. Simulação com JFR

`python scripts/biome_sim.py plains desert --days 2`, com o servidor rodando sob o JFR (perfil `profile`) e
`JAVA_TOOL_OPTIONS=-XX:StartFlightRecording=...`. O código não foi alterado. A análise usa
`python -I scripts/audit/jfr_hotspots.py <arquivo.jfr>`, novo nesta fase: ele conta as amostras da thread do servidor
com o mod na pilha e agrupa pelo ponto de entrada.

As vilas da simulação são pequenas: 9 para 14 aldeões na planície e 7 para 12 no deserto, em 2 dias de jogo.

| | Planície | Deserto |
|---|---:|---:|
| Amostras da thread do servidor | 12.700 | 8.456 |
| Com o mod na pilha | 23,4% | 26,9% |
| `SimulatedObserver.tickForcedChunks` (**só na simulação**) | 11,3% | 10,5% |
| **Mod de verdade** (o resto) | **≈ 12%** | **≈ 16%** |
| ↳ `VillageDetectionHandler.onServerTick` (ciclo e ticks das profissões) | 5,3% | 9,2% |
| ↳ `RoadGraphRefresh` (tick próprio, **fora do `CycleCost`**) | 3,8% | 4,8% |
| ↳ `ColonyPathing` (mixins de caminho) | ≈ 1,3% | ≈ 0,7% |
| ↳ demais handlers (`BuilderPaving`, `GroundKeeper`, `VillagerMoves`, `TerrainReport`, `ReachMap`…) | cada um ≤ 0,3% | cada um ≤ 0,3% |
| Ciclo longo (`VC_COST`) média / p95 | 10 / 32 ms | 28 / 40 ms |

[FATO] O `SimulatedObserver.tickForcedChunks` só roda com a simulação ligada e sem jogador (`SimulatedObserver.java:65`).
Ele faz no lugar do jogador o tick de chunk que o Vanilla faria, então não é custo do mod em jogo.

Leitura:

- **`RoadGraphRefresh` é o handler mais caro fora da medição do mod**: 4% a 5% do servidor, todo tick
  (VC-PERF-0001 confirmado em parte). Os outros mais de 30 handlers fora do `CycleCost` somam pouco.
- **`WorldChunkBlockChangeMixin` não aparece entre os pontos de entrada.** O custo dele, que roda em todo bloco
  mudado, é desprezível nessa medida (a parte de custo do VC-PERF-0002 vira falso positivo).
- O custo próprio do mod fica espalhado: `VillageRoad.isStreetPlank`, `BuilderApproach.standable`,
  `BlockProtection.isVillageOriginal`, `CraftingLookup.billFor`, cada um de 0,4% a 1,1%. O resto é o Minecraft que o
  mod chama, como colisão de blocos e leitura de chunk.

## 3. Spark (para o autor)

Roteiro em [tests/roteiro-spark.md](tests/roteiro-spark.md). Ele responde o que nem o log nem a simulação respondem:
de onde vêm os atrasos de vários segundos entre 6h e 8h, e quanto do tick é do Village Colony diante dos outros 88 mods.
**Pendente: depende do autor jogar.**

## 4. Orçamento proposto para a 1.0

| Medida | Meta | Hoje | Situação |
|---|---|---|---|
| Ciclo longo, p95, 1 colônia de cerca de 20 aldeões | ≤ 50 ms | 150 ms (jogo) / 32–40 ms (simulação pequena) | **reprova no jogo** |
| Ciclo longo, máximo | ≤ 100 ms | 207 ms | reprova |
| Parte do mod na thread do servidor | ≤ 10% | 12% a 16% (simulação pequena) | perto do limite |
| Avisos "Can't keep up" atribuídos ao mod | 0 | desconhecido | depende do Spark |
| Regra 51 por ofício | ≤ 15% | 8 de 9 violam | reprova |

**Não medido** (limite desta fase): escala de 10, 25, 50 e 100 aldeões e várias colônias. A simulação só cria vilas de
7 a 14 aldeões. Sem esse número, o orçamento acima vale para uma colônia pequena.
