# Métricas da 0.4.287 por colônia e por aldeão

[Auditoria e notas da sessão](jogo-20261220-1945-04287-biomas-auditoria.md) e [arquivo detalhado dos cinco saves](jogo-20261220-1945-04287-cinco-saves.md).

## Limites das medidas

- `VC_TIME v2` mede segundos de jogo no expediente e agrega os aldeões do mesmo ofício. O total inclui o tempo explícito sem demanda. A Regra 51 divide ócio, bloqueio produtivo e falhas pelo tempo que teve demanda. Travamento divide bloqueio produtivo e falhas pelo expediente inteiro. Parado amplo acrescenta o tempo sem demanda ao numerador da Regra 51 e usa o expediente inteiro.
- São 123 janelas disponíveis, 120 completas e três parciais (Planície 292 s, Taiga 3 s, Deserto 9 s). A Nevada A veio do log. As demais vieram dos retratos, deduplicadas do log. Sono e tempo fora do expediente ficam fora dessas medidas.
- O diário de ações registra eventos, reatribuições e ações sobre o mesmo alvo. A taxa de devolução usa devoluções ÷ atribuições registradas no recorte. Os limites do recorte admitem tarefas de outras janelas. Duração de tarefa usa pares por aldeão e ID entre atribuição e conclusão ou devolução, sem cruzar colônias.
- Nas linhas individuais, a faixa em tiques mede do primeiro ao último evento registrado. O sono soma só trechos encerrados com duração registrada. A coluna de ações úteis soma eventos de escavação, colocação, depósito de fabricação, colheita, depósito de fundição e calçamento. Para comparar rendimento, veja os tipos discriminados por ofício e sua taxa por hora de expediente agregado.
- Em tabelas, 0 significa ausência no recorte disponível. Um travessão indica denominador ausente ou dado indisponível. Os identificadores são os prefixos gravados pelo diário.

## Comparação com a 0.4.237 e a 0.4.286

Células em **trabalho no expediente / improdutivo com demanda** e variação entre parênteses em pontos percentuais. A variação é descritiva. As sementes, as demandas, as populações e a cobertura mudaram. As duas Nevadas atuais usam a Nevada histórica como referência. A Savana atual não tem série. A 0.4.286 só fornece uma referência recente utilizável de trabalho na taiga. O deserto da 0.4.286 tem uma janela.

[Métricas da 0.4.237](jogo-20261213-144121-5-biomas-metricas.md) e [auditoria da 0.4.286](jogo-20261220-1608-04286-auditoria.md).

| Ofício | Planície .237 para .287 | Taiga .237 para .287 | Deserto .237 para .287 | Nevada A .237 para .287 | Nevada B .237 para .287 | Trabalho na Taiga .286 para .287 |
| --- | --- | --- | --- | --- | --- | --- |
| Construtor | 26,2 / 66,4 para 40,5 / 46,2 (+14,3 / -20,2) | 41,2 / 40,0 para 34,0 / 51,5 (-7,2 / +11,5) | 42,6 / 42,4 para 40,7 / 41,2 (-1,9 / -1,2) | 30,9 / 59,8 para 18,8 / 73,3 (-12,1 / +13,5) | 30,9 / 59,8 para 20,2 / 63,5 (-10,7 / +3,7) | 55,6% para 34,0% (-21,6) |
| Carpinteiro | 12,7 / 84,6 para 20,3 / 52,6 (+7,6 / -32,0) | 17,7 / 76,0 para 27,9 / 35,2 (+10,2 / -40,8) | 13,9 / 80,1 para 18,7 / 53,0 (+4,8 / -27,1) | 14,9 / 80,6 para 38,8 / 41,8 (+23,9 / -38,8) | 14,9 / 80,6 para 30,3 / 27,4 (+15,4 / -53,2) | 29,4% para 27,9% (-1,5) |
| Fazendeiro | 40,3 / 11,5 para 82,3 / 11,7 (+42,0 / +0,2) | 49,1 / 24,4 para 23,2 / 73,2 (-25,9 / +48,8) | 36,1 / 2,5 para 38,8 / 0,7 (+2,7 / -1,8) | 56,1 / 2,7 para 76,9 / 15,6 (+20,8 / +12,9) | 56,1 / 2,7 para 16,1 / 10,4 (-40,0 / +7,7) | 49,7% para 23,2% (-26,5) |
| Zelador | 7,4 / 39,9 para 20,7 / 27,0 (+13,3 / -12,9) | 3,9 / 34,2 para 21,3 / 24,5 (+17,4 / -9,7) | 2,6 / 22,3 para 21,8 / 34,4 (+19,2 / +12,1) | 1,7 / 77,3 para 21,9 / 18,5 (+20,2 / -58,8) | 1,7 / 77,3 para 11,4 / 33,6 (+9,7 / -43,7) | 18,1% para 21,3% (+3,2) |
| Lenhador | 6,0 / 17,4 para 8,6 / 15,6 (+2,6 / -1,8) | 8,9 / 39,3 para 13,4 / 35,9 (+4,5 / -3,4) | 8,5 / 25,4 para 9,0 / 21,0 (+0,5 / -4,4) | 10,4 / 34,2 para 11,1 / 28,2 (+0,7 / -6,0) | 10,4 / 34,2 para 17,5 / 45,6 (+7,1 / +11,4) | 22,3% para 13,4% (-8,9) |
| Pedreiro | 9,3 / 69,6 para 19,0 / 62,9 (+9,7 / -6,7) | 4,7 / 92,9 para 24,2 / 24,4 (+19,5 / -68,5) | 6,5 / 92,5 para 25,4 / 66,4 (+18,9 / -26,1) | 4,5 / 94,3 para 20,4 / 63,7 (+15,9 / -30,6) | 4,5 / 94,3 para 34,1 / 25,0 (+29,6 / -69,3) | 20,9% para 24,2% (+3,3) |
| Mineiro | 67,4 / 15,7 para 27,1 / 42,2 (-40,3 / +26,5) | 81,7 / 1,8 para 26,3 / 45,4 (-55,4 / +43,6) | 62,0 / 21,6 para 34,7 / 46,6 (-27,3 / +25,0) | 2,4 / 91,5 para 91,3 / 1,1 (+88,9 / -90,4) | 2,4 / 91,5 para 30,7 / 60,3 (+28,3 / -31,2) | 52,4% para 26,3% (-26,1) |
| Pastor | 21,6 / 40,4 para 23,4 / 39,7 (+1,8 / -0,7) | 5,9 / 67,3 para 22,4 / 32,5 (+16,5 / -34,8) | 19,8 / 63,8 para 20,7 / 44,7 (+0,9 / -19,1) | 8,5 / 59,2 para 8,2 / 21,6 (-0,3 / -37,6) | 8,5 / 59,2 para 18,4 / 22,8 (+9,9 / -36,4) | 16,0% para 22,4% (+6,4) |
| Fundidor | 5,7 / 92,8 para 20,5 / 66,1 (+14,8 / -26,7) | 5,1 / 92,0 para 30,0 / 20,4 (+24,9 / -71,6) | 11,7 / 82,5 para 18,7 / 61,6 (+7,0 / -20,9) | 7,1 / 92,2 para 30,0 / 57,8 (+22,9 / -34,4) | 7,1 / 92,2 para 30,8 / 43,6 (+23,7 / -48,6) | 29,0% para 30,0% (+1,0) |

## Tarefas antes e depois por ofício

Cada grupo mostra **atribuições / conclusões / devoluções**. As duas neves atuais usam a mesma referência histórica. Os pedidos e a duração mudaram. As contagens mostram o volume registrado e permitem comparar as taxas com o denominador à vista.

| Ofício | Planície .237 para .287 | Taiga .237 para .287 | Deserto .237 para .287 | Nevada A .237 para .287 | Nevada B .237 para .287 |
| --- | --- | --- | --- | --- | --- |
| Construtor | 15 / 11 / 4 para 47 / 36 / 10 | 22 / 15 / 6 para 10 / 7 / 2 | 37 / 30 / 6 para 52 / 47 / 5 | 37 / 28 / 9 para 6 / 1 / 5 | 37 / 28 / 9 para 5 / 3 / 1 |
| Carpinteiro | 113 / 113 / 0 para 505 / 505 / 0 | 108 / 106 / 1 para 373 / 373 / 0 | 141 / 139 / 1 para 470 / 470 / 0 | 137 / 137 / 0 para 326 / 326 / 0 | 137 / 137 / 0 para 275 / 275 / 0 |
| Fazendeiro | 18 / 0 / 10 para 1 / 0 / 0 | 56 / 0 / 37 para 15 / 0 / 14 | 8 / 0 / 3 para 11 / 0 / 7 | 4 / 0 / 2 para 1 / 0 / 0 | 4 / 0 / 2 para 19 / 0 / 17 |
| Zelador | 0 / 0 / 0 para 0 / 0 / 0 | 0 / 0 / 0 para 0 / 0 / 0 | 0 / 0 / 0 para 0 / 0 / 0 | 0 / 0 / 0 para 0 / 0 / 0 | 0 / 0 / 0 para 0 / 0 / 0 |
| Lenhador | 8 / 0 / 7 para 13 / 0 / 12 | 13 / 0 / 12 para 27 / 22 / 5 | 16 / 0 / 15 para 9 / 2 / 7 | 5 / 3 / 2 para 8 / 3 / 5 | 5 / 3 / 2 para 7 / 1 / 6 |
| Pedreiro | 76 / 75 / 0 para 288 / 288 / 0 | 92 / 90 / 1 para 158 / 158 / 0 | 211 / 211 / 0 para 448 / 448 / 0 | 143 / 143 / 0 para 0 / 0 / 0 | 143 / 143 / 0 para 130 / 130 / 0 |
| Mineiro | 8 / 4 / 4 para 27 / 6 / 20 | 4 / 3 / 0 para 24 / 4 / 19 | 8 / 0 / 8 para 27 / 0 / 27 | 27 / 1 / 24 para 4 / 3 / 0 | 27 / 1 / 24 para 8 / 0 / 6 |
| Pastor | 6 / 4 / 2 para 11 / 8 / 3 | 25 / 7 / 17 para 17 / 4 / 12 | 23 / 6 / 16 para 30 / 12 / 15 | 29 / 7 / 22 para 6 / 0 / 6 | 29 / 7 / 22 para 4 / 1 / 3 |
| Fundidor | 74 / 73 / 1 para 202 / 130 / 71 | 95 / 93 / 2 para 63 / 55 / 8 | 214 / 192 / 21 para 285 / 141 / 144 | 156 / 136 / 20 para 51 / 51 / 0 | 156 / 136 / 20 para 45 / 44 / 1 |

## Planície · `ac7a10d1`

30.650 eventos no diário, 44 janelas de expediente, 14 aldeões com ID no diário. As linhas por ofício podem repetir um aldeão se ele mudou de função.

### Expediente por ofício

Valores de estado em segundos, com a parcela do expediente ao lado. Falhas de navegação e de comportamento aparecem somadas. Esperas específicas constam abaixo quando o log as preservou.

| Ofício | Aldeões no diário | Total s | Trabalho | Caminhada | Bloqueio | Ócio | Falhas | Sem demanda | Regra 51 | Travamento | Parado amplo |
| --- | ---: | ---: | --- | --- | --- | --- | --- | --- | ---: | ---: | ---: |
| Construtor | 1 | 8126 | 3292 (40,5%) | 1078 (13,3%) | 100 (1,2%) | 3656 (45,0%) | 0 (0,0%) | 0 (0,0%) | 46,2% | 1,2% | 46,2% |
| Carpinteiro | 1 | 8126 | 1653 (20,3%) | 293 (3,6%) | 1484 (18,3%) | 677 (8,3%) | 0 (0,0%) | 4019 (49,5%) | 52,6% | 18,3% | 76,1% |
| Fazendeiro | 1 | 8126 | 6691 (82,3%) | 487 (6,0%) | 0 (0,0%) | 948 (11,7%) | 0 (0,0%) | 0 (0,0%) | 11,7% | 0,0% | 11,7% |
| Zelador | 3 | 12112 | 2510 (20,7%) | 6275 (51,8%) | 0 (0,0%) | 3244 (26,8%) | 11 (0,1%) | 72 (0,6%) | 27,0% | 0,1% | 27,5% |
| Lenhador | 1 | 8126 | 699 (8,6%) | 6158 (75,8%) | 0 (0,0%) | 1107 (13,6%) | 162 (2,0%) | 0 (0,0%) | 15,6% | 2,0% | 15,6% |
| Pedreiro | 1 | 8126 | 1540 (19,0%) | 419 (5,2%) | 234 (2,9%) | 3089 (38,0%) | 0 (0,0%) | 2844 (35,0%) | 62,9% | 2,9% | 75,9% |
| Mineiro | 1 | 7626 | 2063 (27,1%) | 2348 (30,8%) | 0 (0,0%) | 2592 (34,0%) | 623 (8,2%) | 0 (0,0%) | 42,2% | 8,2% | 42,2% |
| Pastor | 1 | 8122 | 1901 (23,4%) | 2994 (36,9%) | 2273 (28,0%) | 936 (11,5%) | 9 (0,1%) | 9 (0,1%) | 39,7% | 28,1% | 39,7% |
| Fundidor | 1 | 8124 | 1668 (20,5%) | 505 (6,2%) | 3615 (44,5%) | 624 (7,7%) | 0 (0,0%) | 1712 (21,1%) | 66,1% | 44,5% | 73,3% |

Maiores parcelas de perda com demanda. Fundidor 66,1% (4239/6412 s), Pedreiro 62,9% (3323/5282 s), Carpinteiro 52,6% (2161/4107 s).

### Tarefas e trabalho registrado

| Ofício | Pedidos registrados | Atribuídas | Concluídas | Devolvidas | Canceladas | Sinais de encalhe | Ações por tipo e unidades com quantidade explícita | Ações/h de expediente |
| --- | ---: | ---: | ---: | --- | ---: | ---: | --- | ---: |
| Construtor | 0 | 47 | 36 | 10 (21,3%) | 0 | 0 | 3074 colocações (3074 un. declaradas) | 1361,9 |
| Carpinteiro | 0 | 505 | 505 | 0 (0,0%) | 0 | 0 | 923 depósitos de fabricação (2873 un. declaradas) | 408,9 |
| Fazendeiro | 0 | 1 | 0 | 0 (0,0%) | 0 | 0 | 2826 colheitas (7544 un. declaradas) | 1252,0 |
| Zelador | 0 | 0 | 0 | 0 (—) | 0 | 4 | 585 calçamentos (585 un. declaradas) | 173,9 |
| Lenhador | 0 | 13 | 0 | 12 (92,3%) | 0 | 2 | — | 0,0 |
| Pedreiro | 0 | 288 | 288 | 0 (0,0%) | 0 | 2 | 441 depósitos de fabricação (1185 un. declaradas) | 195,4 |
| Mineiro | 0 | 27 | 6 | 20 (74,1%) | 0 | 4 | 3243 escavações (2570 un. declaradas) | 1530,9 |
| Pastor | 0 | 11 | 8 | 3 (27,3%) | 0 | 2 | 7 depósitos de fabricação (7 un. declaradas) | 3,1 |
| Fundidor | 0 | 202 | 130 | 71 (35,1%) | 0 | 0 | 71 depósitos de fabricação (292 un. declaradas), 266 depósitos de fundição (1084 un. declaradas) | 149,3 |
| Sem ofício | 1068 | 0 | 0 | 0 (—) | 0 | 213 | — | — |

Motivos com segundos no recorte textual de `VC_TIME_WAIT` e `VC_TIME_BLOCKED`. Os segundos podem se sobrepor ao expediente acima.

- `BUILDER     BUILD:OAK_PLANKS=6`
- `GROUNDSKEEPERHELP=2`
- `LUMBERJACK  COLLECT_WOOD:OAK_LOG=10`
- `MASON       HELP=11`
- `MINER       COLLECT_STONE:COAL=79`
- `SHEPHERD    HELP=22`
- `SMELTER     SMELT_MATERIAL:GLASS=3  SMELT_MATERIAL:SMOOTH_SANDSTONE=1`
- `BUILDER     BUILD:OAK_PLANKS=1`
- `CARPENTER   CRAFT_WOOD_MATERIAL:CHEST:CRAFT_INPUT=303  CRAFT_WOOD_MATERIAL:OAK_FENCE:CRAFT_INPUT=149  CRAFT_WOOD_MATERIAL:SMOKER:CRAFT_INPUT=101`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL:WOOL_ON_A_SHEEP=374`
- `SMELTER     CRAFT_METAL_MATERIAL:BLAST_FURNACE:CRAFT_INPUT=840  SMELT_MATERIAL:SMOOTH_SANDSTONE:SMELT_INPUT=263  SMELT_MATERIAL:GLASS:SMELT_INPUT=104`

### Aldeões identificados

| ID | Ofício | Primeiro a último tique | Atribuídas / concluídas / devolvidas | Encalhes | Ações úteis | Sono fechado (s de jogo) | Destino ou motivo recorrente de devolução | Mediana de conclusão / devolução (s) |
| --- | --- | --- | --- | ---: | ---: | ---: | --- | --- |
| `24074d3c` | Construtor | 2320 a 334800 | 47 / 36 / 10 | 0 | 3074 | 4663,0 | `BUILD · oak_planks · worker made no useful progress` ×9 | 36,5 / 682,1 |
| `26da4ffe` | Carpinteiro | 2320 a 334460 | 505 / 505 / 0 | 0 | 923 | 6193,0 | `302, 67, -455` | 2,0 / — |
| `478e8034` | Fazendeiro | 2320 a 334220 | 1 / 0 / 0 | 0 | 2826 | 6776,0 | `298, 71, -449` | — / — |
| `579fbcc9` | Zelador | 142600 a 334880 | 0 / 0 / 0 | 0 | 0 | 4652,0 | `301, 67, -466` | — / — |
| `6024b43f` | Zelador | 55220 a 335300 | 0 / 0 / 0 | 4 | 465 | 6413,0 | `250, 69, -445 / para OFF destino=257, 69, -457` | — / — |
| `d3dca83c` | Zelador | 2300 a 54900 | 0 / 0 / 0 | 0 | 120 | 373,0 | `328, 65, -455` | — / — |
| `92e15d60` | Lenhador | 1063 a 334540 | 13 / 0 / 12 | 2 | 0 | 6368,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×11 | — / 1122,8 |
| `137e3235` | Pedreiro | 2320 a 334300 | 288 / 288 / 0 | 2 | 441 | 3342,0 | `333, 64, -388` | 2,0 / — |
| `eee526f1` | Mineiro | 2320 a 335300 | 27 / 6 / 20 | 4 | 3243 | 5872,0 | `COLLECT_STONE · cobblestone · it has not moved a block in 300 ticks of work time` ×7 | 116,4 / 474,9 |
| `29088764` | Sem ofício | 310960 a 334420 | 0 / 0 / 0 | 0 | 0 | 557,0 | `274, 67, -464` | — / — |
| `579fbcc9` | Sem ofício | 12780 a 140080 | 0 / 0 / 0 | 1 | 0 | 1975,0 | `341, 64, -459 / para OFF destino=350, 63, -462` | — / — |
| `6024b43f` | Sem ofício | 3160 a 51300 | 0 / 0 / 0 | 0 | 0 | — | `323, 66, -454 / para IDLE destino=358, 63, -459` | — / — |
| `8f232179` | Sem ofício | 215160 a 334920 | 0 / 0 / 0 | 0 | 0 | 1658,0 | `326, 66, -399` | — / — |
| `f83a96f8` | Sem ofício | 106100 a 334520 | 0 / 0 / 0 | 212 | 0 | 1737,0 | `300, 66, -478` | — / — |
| `04f84c32` | Pastor | 2320 a 334880 | 11 / 8 / 3 | 2 | 7 | 6148,0 | `COLLECT_WOOL · white_wool · worker made no useful progress` ×2 | 2,0 / 299,2 |
| `a671479b` | Fundidor | 2320 a 334380 | 202 / 130 / 71 | 0 | 337 | 4119,0 | `SMELT_MATERIAL · stone · none of 27 colony chests had minecraft:cobblestone to smelt — the order waits for it, the ` ×26 | 2,0 / 3,0 |

## Taiga · `8a0e5a1a`

15.812 eventos no diário, 26 janelas de expediente, 19 aldeões com ID no diário. As linhas por ofício podem repetir um aldeão se ele mudou de função.

### Expediente por ofício

Valores de estado em segundos, com a parcela do expediente ao lado. Falhas de navegação e de comportamento aparecem somadas. Esperas específicas constam abaixo quando o log as preservou.

| Ofício | Aldeões no diário | Total s | Trabalho | Caminhada | Bloqueio | Ócio | Falhas | Sem demanda | Regra 51 | Travamento | Parado amplo |
| --- | ---: | ---: | --- | --- | --- | --- | --- | --- | ---: | ---: | ---: |
| Construtor | 1 | 5626 | 1912 (34,0%) | 817 (14,5%) | 5 (0,1%) | 2885 (51,3%) | 7 (0,1%) | 0 (0,0%) | 51,5% | 0,2% | 51,5% |
| Carpinteiro | 1 | 5624 | 1567 (27,9%) | 326 (5,8%) | 82 (1,5%) | 943 (16,8%) | 3 (0,1%) | 2703 (48,1%) | 35,2% | 1,5% | 66,3% |
| Fazendeiro | 1 | 5626 | 1308 (23,2%) | 197 (3,5%) | 0 (0,0%) | 4118 (73,2%) | 3 (0,1%) | 0 (0,0%) | 73,2% | 0,1% | 73,2% |
| Zelador | 2 | 7372 | 1570 (21,3%) | 3985 (54,1%) | 0 (0,0%) | 1806 (24,5%) | 1 (0,0%) | 10 (0,1%) | 24,5% | 0,0% | 24,6% |
| Lenhador | 2 | 6380 | 853 (13,4%) | 3239 (50,8%) | 0 (0,0%) | 2284 (35,8%) | 4 (0,1%) | 0 (0,0%) | 35,9% | 0,1% | 35,9% |
| Pedreiro | 1 | 5622 | 1360 (24,2%) | 274 (4,9%) | 33 (0,6%) | 485 (8,6%) | 8 (0,1%) | 3462 (61,6%) | 24,4% | 0,7% | 70,9% |
| Mineiro | 2 | 5880 | 1547 (26,3%) | 1665 (28,3%) | 0 (0,0%) | 2347 (39,9%) | 321 (5,5%) | 0 (0,0%) | 45,4% | 5,5% | 45,4% |
| Pastor | 1 | 5626 | 1260 (22,4%) | 2520 (44,8%) | 1037 (18,4%) | 752 (13,4%) | 34 (0,6%) | 23 (0,4%) | 32,5% | 19,0% | 32,8% |
| Fundidor | 1 | 5626 | 1690 (30,0%) | 711 (12,6%) | 317 (5,6%) | 297 (5,3%) | 0 (0,0%) | 2611 (46,4%) | 20,4% | 5,6% | 57,3% |

Maiores parcelas de perda com demanda. Fazendeiro 73,2% (4121/5626 s), Construtor 51,5% (2897/5626 s), Mineiro 45,4% (2668/5880 s).

### Tarefas e trabalho registrado

| Ofício | Pedidos registrados | Atribuídas | Concluídas | Devolvidas | Canceladas | Sinais de encalhe | Ações por tipo e unidades com quantidade explícita | Ações/h de expediente |
| --- | ---: | ---: | ---: | --- | ---: | ---: | --- | ---: |
| Construtor | 0 | 10 | 7 | 2 (20,0%) | 0 | 2 | 855 colocações (855 un. declaradas) | 547,1 |
| Carpinteiro | 0 | 373 | 373 | 0 (0,0%) | 0 | 1 | 496 depósitos de fabricação (1207 un. declaradas) | 317,5 |
| Fazendeiro | 0 | 15 | 0 | 14 (93,3%) | 0 | 1 | 602 colheitas (1644 un. declaradas) | 385,2 |
| Zelador | 0 | 0 | 0 | 0 (—) | 0 | 0 | 379 calçamentos (379 un. declaradas) | 185,1 |
| Lenhador | 0 | 27 | 22 | 5 (18,5%) | 0 | 1 | — | 0,0 |
| Pedreiro | 0 | 158 | 158 | 0 (0,0%) | 0 | 2 | 297 depósitos de fabricação (668 un. declaradas) | 190,2 |
| Mineiro | 0 | 24 | 4 | 19 (79,2%) | 0 | 5 | 2939 escavações (2062 un. declaradas) | 1799,4 |
| Pastor | 0 | 17 | 4 | 12 (70,6%) | 1 | 1 | 4 depósitos de fabricação (4 un. declaradas) | 2,6 |
| Fundidor | 0 | 63 | 55 | 8 (12,7%) | 0 | 0 | 47 depósitos de fabricação (156 un. declaradas), 103 depósitos de fundição (386 un. declaradas) | 96,0 |
| Sem ofício | 661 | 0 | 0 | 0 (—) | 0 | 12 | — | — |

Motivos com segundos no recorte textual de `VC_TIME_WAIT` e `VC_TIME_BLOCKED`. Os segundos podem se sobrepor ao expediente acima.

- `CARPENTER   HELP=2`
- `FARMER      COLLECT_FOOD:WHEAT=573  HELP=2`
- `MINER       COLLECT_STONE:COBBLESTONE=11`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL=53`
- `SMELTER     SMELT_MATERIAL:STONE=3`
- `MASON       CRAFT_STONE_MATERIAL:STONE_BRICKS:CRAFT_INPUT=16  CRAFT_STONE_MATERIAL:COBBLESTONE_SLAB:CRAFT_INPUT=15`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL:WOOL_ON_A_SHEEP=6`
- `SMELTER     COLLECT_SURFACE_RESOURCE:SAND:EMPTY_SWEEP=172  CRAFT_METAL_MATERIAL:BLAST_FURNACE:CRAFT_INPUT=24  CRAFT_METAL_MATERIAL:STONECUTTER:CRAFT_INPUT=17`

### Aldeões identificados

| ID | Ofício | Primeiro a último tique | Atribuídas / concluídas / devolvidas | Encalhes | Ações úteis | Sono fechado (s de jogo) | Destino ou motivo recorrente de devolução | Mediana de conclusão / devolução (s) |
| --- | --- | --- | --- | ---: | ---: | ---: | --- | --- |
| `87320caa` | Construtor | 979 a 258368 | 10 / 7 / 2 | 2 | 855 | 5175,0 | `BUILD · oak_planks · worker made no useful progress` ×2 | 550,0 / 382,9 |
| `c1149858` | Carpinteiro | 1640 a 257807 | 373 / 373 / 0 | 1 | 496 | 5454,0 | `326, 111, 24` | 2,0 / — |
| `b3e6b8f2` | Fazendeiro | 1640 a 258470 | 15 / 0 / 14 | 1 | 602 | 4530,0 | `COLLECT_FOOD · wheat · worker made no useful progress` ×14 | — / 751,0 |
| `1de2bf20` | Zelador | 169940 a 258100 | 0 / 0 / 0 | 0 | 155 | 2238,0 | `361, 96, -15 / para WORK destino=353, 99, -13` | — / — |
| `99626a52` | Zelador | 719 a 258360 | 0 / 0 / 0 | 0 | 224 | 5155,0 | `294, 132, 43` | — / — |
| `4491bd05` | Lenhador | 659 a 257560 | 27 / 22 / 5 | 1 | 0 | 5854,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×4 | 0,1 / 1197,0 |
| `bdc514f2` | Lenhador | 217640 a 257720 | 0 / 0 / 0 | 0 | 0 | 1120,0 | `363, 94, 33 / para BLOCKED HELP destino=373, 101, ` | — / — |
| `b8ad331c` | Pedreiro | 1359 a 256840 | 158 / 158 / 0 | 2 | 297 | 4713,0 | `287, 133, -26` | 2,0 / — |
| `877b28cd` | Mineiro | 1380 a 258488 | 22 / 4 / 17 | 4 | 2270 | 5112,0 | `COLLECT_STONE · coal · it has not moved a block in 300 ticks of work time` ×6 | 113,7 / 804,1 |
| `ddce2c24` | Mineiro | 217226 a 258260 | 2 / 0 / 2 | 1 | 669 | 1072,0 | `COLLECT_STONE · raw_iron · worker stranded` ×1 | — / 1001,0 |
| `1de2bf20` | Sem ofício | 651 a 167120 | 0 / 0 / 0 | 3 | 0 | 1185,0 | `340, 105, -18 / para OFF destino=342, 107, -21` | — / — |
| `4b99a1b8` | Sem ofício | 241320 a 253140 | 0 / 0 / 0 | 0 | 0 | — | `338, 100, 9` | — / — |
| `5bb7d715` | Sem ofício | 217940 a 257807 | 0 / 0 / 0 | 0 | 0 | 1132,0 | `360, 101, -22` | — / — |
| `64a9ec21` | Sem ofício | 98180 a 258460 | 0 / 0 / 0 | 0 | 0 | 1729,0 | `354, 97, -9` | — / — |
| `8543860d` | Sem ofício | 37400 a 257767 | 0 / 0 / 0 | 0 | 0 | 3436,0 | `348, 98, -4` | — / — |
| `bb858886` | Sem ofício | 1683 a 257700 | 0 / 0 / 0 | 1 | 0 | 4747,0 | `332, 109, -20` | — / — |
| `bdc514f2` | Sem ofício | 144923 a 215120 | 0 / 0 / 0 | 0 | 0 | 1078,0 | `320, 121, -43 / para OFF destino=329, 123, -55` | — / — |
| `cb7caa23` | Sem ofício | 193480 a 257107 | 0 / 0 / 0 | 0 | 0 | 591,0 | `337, 100, 2` | — / — |
| `ddce2c24` | Sem ofício | 5295 a 215120 | 0 / 0 / 0 | 6 | 0 | 3443,0 | `287, 136, -4` | — / — |
| `ff3330c1` | Sem ofício | 6615 a 254839 | 0 / 0 / 0 | 2 | 0 | 1734,0 | `350, 111, -39` | — / — |
| `87b83d55` | Pastor | 1160 a 257080 | 17 / 4 / 12 | 1 | 4 | 5125,0 | `COLLECT_WOOL · white_wool · worker made no useful progress` ×5 | 2,0 / 262,6 |
| `974af688` | Fundidor | 1640 a 255660 | 63 / 55 / 8 | 0 | 150 | 4658,0 | `COLLECT_SURFACE_RESOURCE · sand · nothing in the whole radius` ×6 | 3,0 / 0,3 |

## Deserto · `fb64e6cc`

34.094 eventos no diário, 36 janelas de expediente, 27 aldeões com ID no diário. As linhas por ofício podem repetir um aldeão se ele mudou de função.

### Expediente por ofício

Valores de estado em segundos, com a parcela do expediente ao lado. Falhas de navegação e de comportamento aparecem somadas. Esperas específicas constam abaixo quando o log as preservou.

| Ofício | Aldeões no diário | Total s | Trabalho | Caminhada | Bloqueio | Ócio | Falhas | Sem demanda | Regra 51 | Travamento | Parado amplo |
| --- | ---: | ---: | --- | --- | --- | --- | --- | --- | ---: | ---: | ---: |
| Construtor | 1 | 6583 | 2677 (40,7%) | 1191 (18,1%) | 51 (0,8%) | 2655 (40,3%) | 9 (0,1%) | 0 (0,0%) | 41,2% | 0,9% | 41,2% |
| Carpinteiro | 3 | 10858 | 2031 (18,7%) | 1012 (9,3%) | 725 (6,7%) | 2706 (24,9%) | 0 (0,0%) | 4384 (40,4%) | 53,0% | 6,7% | 72,0% |
| Fazendeiro | 3 | 12679 | 4917 (38,8%) | 7675 (60,5%) | 0 (0,0%) | 87 (0,7%) | 0 (0,0%) | 0 (0,0%) | 0,7% | 0,0% | 0,7% |
| Zelador | 2 | 7687 | 1672 (21,8%) | 3365 (43,8%) | 0 (0,0%) | 2636 (34,3%) | 0 (0,0%) | 14 (0,2%) | 34,4% | 0,0% | 34,5% |
| Lenhador | 2 | 11916 | 1073 (9,0%) | 8342 (70,0%) | 0 (0,0%) | 2499 (21,0%) | 2 (0,0%) | 0 (0,0%) | 21,0% | 0,0% | 21,0% |
| Pedreiro | 3 | 14132 | 3590 (25,4%) | 1151 (8,1%) | 7317 (51,8%) | 2053 (14,5%) | 0 (0,0%) | 21 (0,1%) | 66,4% | 51,8% | 66,5% |
| Mineiro | 2 | 11469 | 3977 (34,7%) | 2144 (18,7%) | 0 (0,0%) | 3689 (32,2%) | 1659 (14,5%) | 0 (0,0%) | 46,6% | 14,5% | 46,6% |
| Pastor | 2 | 9297 | 1925 (20,7%) | 3188 (34,3%) | 1936 (20,8%) | 2182 (23,5%) | 10 (0,1%) | 56 (0,6%) | 44,7% | 20,9% | 45,0% |
| Fundidor | 3 | 16247 | 3032 (18,7%) | 1494 (9,2%) | 3936 (24,2%) | 3334 (20,5%) | 0 (0,0%) | 4451 (27,4%) | 61,6% | 24,2% | 72,1% |

Maiores parcelas de perda com demanda. Pedreiro 66,4% (9370/14111 s), Fundidor 61,6% (7270/11796 s), Carpinteiro 53,0% (3431/6474 s).

### Tarefas e trabalho registrado

| Ofício | Pedidos registrados | Atribuídas | Concluídas | Devolvidas | Canceladas | Sinais de encalhe | Ações por tipo e unidades com quantidade explícita | Ações/h de expediente |
| --- | ---: | ---: | ---: | --- | ---: | ---: | --- | ---: |
| Construtor | 0 | 52 | 47 | 5 (9,6%) | 0 | 2 | 2694 colocações (2694 un. declaradas) | 1473,2 |
| Carpinteiro | 0 | 470 | 470 | 0 (0,0%) | 0 | 0 | 725 depósitos de fabricação (1819 un. declaradas) | 240,4 |
| Fazendeiro | 0 | 11 | 0 | 7 (63,6%) | 1 | 0 | 2175 colheitas (5882 un. declaradas) | 617,6 |
| Zelador | 0 | 0 | 0 | 0 (—) | 0 | 0 | 368 calçamentos (368 un. declaradas) | 172,3 |
| Lenhador | 0 | 9 | 2 | 7 (77,8%) | 0 | 0 | — | 0,0 |
| Pedreiro | 0 | 448 | 448 | 0 (0,0%) | 0 | 0 | 889 depósitos de fabricação (2802 un. declaradas) | 226,5 |
| Mineiro | 0 | 27 | 0 | 27 (100,0%) | 0 | 15 | 7468 escavações (3231 un. declaradas) | 2344,1 |
| Pastor | 0 | 30 | 12 | 15 (50,0%) | 3 | 2 | 12 depósitos de fabricação (12 un. declaradas) | 4,6 |
| Fundidor | 0 | 285 | 141 | 144 (50,5%) | 0 | 0 | 96 depósitos de fabricação (162 un. declaradas), 373 depósitos de fundição (1582 un. declaradas) | 103,9 |
| Sem ofício | 1211 | 0 | 0 | 0 (—) | 0 | 0 | — | — |

Motivos com segundos no recorte textual de `VC_TIME_WAIT` e `VC_TIME_BLOCKED`. Os segundos podem se sobrepor ao expediente acima.

- `BUILDER     BUILD:OAK_PLANKS=7`
- `MINER       COLLECT_STONE:COAL=433  COLLECT_STONE:RAW_IRON=99`
- `SHEPHERD    HELP=372  COLLECT_WOOL:WHITE_WOOL=157`
- `SMELTER     SMELT_MATERIAL:SMOOTH_SANDSTONE=15`
- `BUILDER     BUILD:OAK_PLANKS=4`
- `MASON       CRAFT_STONE_MATERIAL:FLOWER_POT:CRAFT_INPUT=4391`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL:WOOL_ON_A_SHEEP=1220`
- `SMELTER     SMELT_MATERIAL:SMOOTH_SANDSTONE:SMELT_INPUT=1998  SMELT_MATERIAL:SMOOTH_SANDSTONE=31`

### Aldeões identificados

| ID | Ofício | Primeiro a último tique | Atribuídas / concluídas / devolvidas | Encalhes | Ações úteis | Sono fechado (s de jogo) | Destino ou motivo recorrente de devolução | Mediana de conclusão / devolução (s) |
| --- | --- | --- | --- | ---: | ---: | ---: | --- | --- |
| `7bfefff6` | Construtor | 5080 a 282101 | 52 / 47 / 5 | 2 | 2694 | 5032,0 | `BUILD · oak_planks · worker made no useful progress` ×5 | 100,7 / 403,1 |
| `3b901856` | Carpinteiro | 119780 a 281000 | 43 / 43 / 0 | 0 | 85 | 3492,0 | `-261, 75, -364 / para WORK destino=-269, 75, -366` | 4,3 / — |
| `a7b7dae2` | Carpinteiro | 270020 a 281480 | 29 / 29 / 0 | 0 | 27 | 103,0 | `-213, 84, -394 / para WORK destino=-247, 79, -397` | 2,3 / — |
| `e622608c` | Carpinteiro | 5080 a 280960 | 398 / 398 / 0 | 0 | 613 | 4727,0 | `-243, 78, -350 / para IDLE NO_OPEN_REQUEST destino` | 2,0 / — |
| `12353d03` | Fazendeiro | 5080 a 282312 | 1 / 0 / 0 | 0 | 984 | 5299,0 | `-238, 74, -414 / para WORK destino=-237, 75, -416` | — / — |
| `17a7c0d0` | Fazendeiro | 249619 a 282367 | 9 / 0 / 7 | 0 | 381 | 590,0 | `COLLECT_SOIL · sugar_cane · nothing in the whole radius` ×6 | — / 2,4 |
| `a5b62521` | Fazendeiro | 60019 a 282306 | 1 / 0 / 0 | 0 | 810 | 4796,0 | `-238, 74, -414 / para WORK destino=-237, 75, -416` | — / — |
| `35e5fc44` | Zelador | 5080 a 281940 | 0 / 0 / 0 | 0 | 254 | 5779,0 | `-272, 76, -392 / para WORK destino=-262, 76, -388` | — / — |
| `402bdcf0` | Zelador | 241820 a 282340 | 0 / 0 / 0 | 0 | 114 | 664,0 | `-281, 72, -404` | — / — |
| `5a404ca4` | Lenhador | 60619 a 277380 | 3 / 1 / 2 | 0 | 0 | 4726,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×2 | 68,2 / 3264,1 |
| `d37a6494` | Lenhador | 5080 a 281885 | 6 / 1 / 5 | 0 | 0 | 5685,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×5 | 50,9 / 958,8 |
| `0a474c37` | Pedreiro | 155419 a 280620 | 3 / 3 / 0 | 0 | 3 | 2955,0 | `-247, 80, -397` | 3,0 / — |
| `18f51b48` | Pedreiro | 5080 a 281040 | 326 / 326 / 0 | 0 | 728 | 1728,0 | `-250, 71, -424` | 3,0 / — |
| `c515ae69` | Pedreiro | 84620 a 280180 | 119 / 119 / 0 | 0 | 158 | 2935,0 | `-300, 73, -387 / para IDLE destino=-300, 73, -387` | 2,0 / — |
| `446b3303` | Mineiro | 5080 a 263800 | 14 / 0 / 14 | 6 | 3794 | 5019,0 | `COLLECT_STONE · coal · no progress along the mine route in 400 ticks of work time` ×4 | — / 592,9 |
| `f7433434` | Mineiro | 60019 a 279840 | 13 / 0 / 13 | 9 | 3674 | 4582,0 | `COLLECT_STONE · coal · mine access at -311, 69, -444: it has not moved a block in 300 ticks of work time` ×10 | — / 205,4 |
| `068ebe66` | Sem ofício | 36940 a 82080 | 0 / 0 / 0 | 0 | 0 | 1148,0 | `-245, 79, -391 / para OFF destino=-250, 77, -392` | — / — |
| `07665dad` | Sem ofício | 5080 a 281700 | 0 / 0 / 0 | 0 | 0 | — | `-212, 76, -412` | — / — |
| `093dbc44` | Sem ofício | 205320 a 281440 | 0 / 0 / 0 | 0 | 0 | 1610,0 | `-221, 86, -387` | — / — |
| `0a474c37` | Sem ofício | 84640 a 154500 | 0 / 0 / 0 | 0 | 0 | 1152,0 | `-229, 77, -408` | — / — |
| `17a7c0d0` | Sem ofício | 120320 a 248720 | 0 / 0 / 0 | 0 | 0 | 2286,0 | `-242, 78, -399 / para OFF destino=-242, 78, -399` | — / — |
| `3b901856` | Sem ofício | 60580 a 117160 | 0 / 0 / 0 | 0 | 0 | — | `-250, 79, -404` | — / — |
| `402bdcf0` | Sem ofício | 12540 a 240900 | 0 / 0 / 0 | 0 | 0 | 2922,0 | `-206, 86, -357` | — / — |
| `5a404ca4` | Sem ofício | 12760 a 60440 | 0 / 0 / 0 | 0 | 0 | 1154,0 | `-247, 79, -378` | — / — |
| `5c05522a` | Sem ofício | 251960 a 277040 | 0 / 0 / 0 | 0 | 0 | 539,0 | `-255, 78, -364` | — / — |
| `708ee072` | Sem ofício | 205460 a 277040 | 0 / 0 / 0 | 0 | 0 | 531,0 | `-249, 78, -396` | — / — |
| `8851f21f` | Sem ofício | 119840 a 277040 | 0 / 0 / 0 | 0 | 0 | 2354,0 | `-220, 84, -392` | — / — |
| `a5b62521` | Sem ofício | 5000 a 58080 | 0 / 0 / 0 | 0 | 0 | 83,0 | `-243, 78, -405` | — / — |
| `a7b7dae2` | Sem ofício | 157680 a 262720 | 0 / 0 / 0 | 0 | 0 | 2221,0 | `-247, 79, -397` | — / — |
| `a85c66ac` | Sem ofício | 36500 a 277040 | 0 / 0 / 0 | 0 | 0 | 3474,0 | `-173, 83, -406` | — / — |
| `c515ae69` | Sem ofício | 60780 a 72100 | 0 / 0 / 0 | 0 | 0 | — | `-236, 78, -405` | — / — |
| `e32e19be` | Sem ofício | 119520 a 154500 | 0 / 0 / 0 | 0 | 0 | — | `-250, 79, -404` | — / — |
| `f4ceb3e7` | Sem ofício | 12440 a 82080 | 0 / 0 / 0 | 0 | 0 | 571,0 | `-255, 78, -372` | — / — |
| `f7433434` | Sem ofício | 12720 a 58080 | 0 / 0 / 0 | 0 | 0 | 569,0 | `-247, 79, -397 / para OFF destino=-243, 79, -393` | — / — |
| `858c3e6c` | Pastor | 5080 a 282100 | 27 / 12 / 12 | 1 | 12 | 5491,0 | `COLLECT_WOOL · white_wool · no sheep with wool within the radius` ×9 | 2,0 / 290,6 |
| `e32e19be` | Pastor | 157540 a 282260 | 3 / 0 / 3 | 1 | 0 | 2844,0 | `COLLECT_WOOL · white_wool · no sheep with wool within the radius` ×2 | — / 229,8 |
| `068ebe66` | Fundidor | 84619 a 279920 | 56 / 29 / 27 | 0 | 24 | 3490,0 | `SMELT_MATERIAL · smooth_sandstone · no free raw for the furnace — its supply order is open` ×15 | 3,0 / 2,0 |
| `344c7931` | Fundidor | 5080 a 282019 | 133 / 77 / 56 | 0 | 404 | 4645,0 | `SMELT_MATERIAL · smooth_sandstone · no free raw for the furnace — its supply order is open` ×29 | 3,0 / 1,0 |
| `f4ceb3e7` | Fundidor | 84619 a 279940 | 96 / 35 / 61 | 0 | 41 | 2243,0 | `SMELT_MATERIAL · smooth_sandstone · none of 40 colony chests had minecraft:sandstone to smelt — the order waits for` ×36 | 2,0 / 3,0 |

## Nevada A · `cf0070f3`

10.556 eventos no diário, 12 janelas de expediente, 12 aldeões com ID no diário. As linhas por ofício podem repetir um aldeão se ele mudou de função.

### Expediente por ofício

Valores de estado em segundos, com a parcela do expediente ao lado. Falhas de navegação e de comportamento aparecem somadas. Esperas específicas constam abaixo quando o log as preservou.

| Ofício | Aldeões no diário | Total s | Trabalho | Caminhada | Bloqueio | Ócio | Falhas | Sem demanda | Regra 51 | Travamento | Parado amplo |
| --- | ---: | ---: | --- | --- | --- | --- | --- | --- | ---: | ---: | ---: |
| Construtor | 1 | 2133 | 402 (18,8%) | 167 (7,8%) | 0 (0,0%) | 1564 (73,3%) | 0 (0,0%) | 0 (0,0%) | 73,3% | 0,0% | 73,3% |
| Carpinteiro | 1 | 2133 | 827 (38,8%) | 127 (6,0%) | 143 (6,7%) | 532 (24,9%) | 9 (0,4%) | 495 (23,2%) | 41,8% | 7,1% | 55,3% |
| Fazendeiro | 1 | 2133 | 1641 (76,9%) | 160 (7,5%) | 0 (0,0%) | 332 (15,6%) | 0 (0,0%) | 0 (0,0%) | 15,6% | 0,0% | 15,6% |
| Zelador | 1 | 2133 | 468 (21,9%) | 1246 (58,4%) | 0 (0,0%) | 390 (18,3%) | 0 (0,0%) | 29 (1,4%) | 18,5% | 0,0% | 19,6% |
| Lenhador | 1 | 2133 | 236 (11,1%) | 1296 (60,8%) | 0 (0,0%) | 600 (28,1%) | 1 (0,0%) | 0 (0,0%) | 28,2% | 0,0% | 28,2% |
| Pedreiro | 1 | 2133 | 435 (20,4%) | 332 (15,6%) | 0 (0,0%) | 1344 (63,0%) | 2 (0,1%) | 20 (0,9%) | 63,7% | 0,1% | 64,0% |
| Mineiro | 1 | 2133 | 1947 (91,3%) | 163 (7,6%) | 0 (0,0%) | 23 (1,1%) | 0 (0,0%) | 0 (0,0%) | 1,1% | 0,0% | 1,1% |
| Pastor | 1 | 2129 | 174 (8,2%) | 1479 (69,5%) | 200 (9,4%) | 245 (11,5%) | 11 (0,5%) | 20 (0,9%) | 21,6% | 9,9% | 22,4% |
| Fundidor | 1 | 2133 | 639 (30,0%) | 253 (11,9%) | 904 (42,4%) | 317 (14,9%) | 0 (0,0%) | 20 (0,9%) | 57,8% | 42,4% | 58,2% |

Maiores parcelas de perda com demanda. Construtor 73,3% (1564/2133 s), Pedreiro 63,7% (1346/2113 s), Fundidor 57,8% (1221/2113 s).

### Tarefas e trabalho registrado

| Ofício | Pedidos registrados | Atribuídas | Concluídas | Devolvidas | Canceladas | Sinais de encalhe | Ações por tipo e unidades com quantidade explícita | Ações/h de expediente |
| --- | ---: | ---: | ---: | --- | ---: | ---: | --- | ---: |
| Construtor | 0 | 6 | 1 | 5 (83,3%) | 0 | 0 | 200 colocações (200 un. declaradas) | 337,6 |
| Carpinteiro | 0 | 326 | 326 | 0 (0,0%) | 0 | 4 | 397 depósitos de fabricação (978 un. declaradas) | 670,0 |
| Fazendeiro | 0 | 1 | 0 | 0 (0,0%) | 0 | 0 | 692 colheitas (1858 un. declaradas) | 1167,9 |
| Zelador | 0 | 0 | 0 | 0 (—) | 0 | 0 | 135 calçamentos (135 un. declaradas) | 227,8 |
| Lenhador | 0 | 8 | 3 | 5 (62,5%) | 0 | 1 | — | 0,0 |
| Pedreiro | 0 | 0 | 0 | 0 (—) | 0 | 2 | — | 0,0 |
| Mineiro | 0 | 4 | 3 | 0 (0,0%) | 0 | 0 | 3742 escavações (1583 un. declaradas) | 6315,6 |
| Pastor | 0 | 6 | 0 | 6 (100,0%) | 0 | 0 | — | 0,0 |
| Fundidor | 0 | 51 | 51 | 0 (0,0%) | 0 | 0 | 75 depósitos de fabricação (133 un. declaradas), 74 depósitos de fundição (357 un. declaradas) | 251,5 |
| Sem ofício | 421 | 0 | 0 | 0 (—) | 0 | 1 | — | — |

Motivos com segundos no recorte textual de `VC_TIME_WAIT` e `VC_TIME_BLOCKED`. Os segundos podem se sobrepor ao expediente acima.

- `BUILDER     BUILD:OAK_PLANKS=30  HELP=1`
- `CARPENTER   HELP=3`
- `LUMBERJACK  COLLECT_WOOD:OAK_LOG=4`
- `MASON       HELP=3`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL=20  HELP=2`
- `CARPENTER   CRAFT_WOOD_MATERIAL:CHEST:CRAFT_INPUT=123  CRAFT_WOOD_MATERIAL:SMOKER:CRAFT_INPUT=20`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL:WOOL_ON_A_SHEEP=200`
- `SMELTER     CRAFT_METAL_MATERIAL:BLAST_FURNACE:CRAFT_INPUT=809  CRAFT_METAL_MATERIAL:FURNACE:CRAFT_INPUT=53  CRAFT_METAL_MATERIAL:STONECUTTER:CRAFT_INPUT=42`

### Aldeões identificados

| ID | Ofício | Primeiro a último tique | Atribuídas / concluídas / devolvidas | Encalhes | Ações úteis | Sono fechado (s de jogo) | Destino ou motivo recorrente de devolução | Mediana de conclusão / devolução (s) |
| --- | --- | --- | --- | ---: | ---: | ---: | --- | --- |
| `5a28bec9` | Construtor | 4540 a 92740 | 6 / 1 / 5 | 0 | 200 | 1811,0 | `BUILD · oak_planks · worker made no useful progress` ×2 | 367,7 / 300,0 |
| `dfa4fb4f` | Carpinteiro | 4540 a 91260 | 326 / 326 / 0 | 4 | 397 | 1334,0 | `1335, 64, -753` | 2,0 / — |
| `c73dd1dd` | Fazendeiro | 4540 a 93631 | 1 / 0 / 0 | 0 | 692 | 1542,0 | `1300, 64, -766` | — / — |
| `7df1c4d2` | Zelador | 4500 a 93500 | 0 / 0 / 0 | 0 | 135 | 1774,0 | `1335, 64, -753` | — / — |
| `cc85326c` | Lenhador | 4540 a 93560 | 8 / 3 / 5 | 1 | 0 | 1595,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×4 | 19,7 / 807,4 |
| `34316820` | Pedreiro | 4540 a 92780 | 0 / 0 / 0 | 2 | 0 | 1846,0 | `1395, 77, -703 / para IDLE destino=1385, 76, -706` | — / — |
| `9a5e58f5` | Mineiro | 4540 a 93636 | 4 / 3 / 0 | 0 | 3742 | 1870,0 | `1383, 26, -688 / para WORK destino=1385, 26, -686` | 146,2 / — |
| `292d9263` | Sem ofício | 4540 a 85620 | 0 / 0 / 0 | 0 | 0 | 1272,0 | `1331, 66, -718` | — / — |
| `5546a469` | Sem ofício | 4540 a 92100 | 0 / 0 / 0 | 1 | 0 | 1265,0 | `1360, 63, -749` | — / — |
| `f180cfe5` | Sem ofício | 12780 a 85620 | 0 / 0 / 0 | 0 | 0 | 1232,0 | `1351, 63, -757` | — / — |
| `9a448eb8` | Pastor | 4540 a 93600 | 6 / 0 / 6 | 0 | 0 | 1719,0 | `COLLECT_WOOL · white_wool · could not reach the sheep` ×5 | — / 346,2 |
| `a42454d6` | Fundidor | 4540 a 88220 | 51 / 51 / 0 | 0 | 149 | 688,0 | `1389, 64, -736 / para WORK destino=1385, 65, -739` | 2,0 / — |

## Nevada B · `763e7900`

7.263 eventos no diário, 5 janelas de expediente, 35 aldeões com ID no diário. As linhas por ofício podem repetir um aldeão se ele mudou de função.

### Expediente por ofício

Valores de estado em segundos, com a parcela do expediente ao lado. Falhas de navegação e de comportamento aparecem somadas. Esperas específicas constam abaixo quando o log as preservou.

| Ofício | Aldeões no diário | Total s | Trabalho | Caminhada | Bloqueio | Ócio | Falhas | Sem demanda | Regra 51 | Travamento | Parado amplo |
| --- | ---: | ---: | --- | --- | --- | --- | --- | --- | ---: | ---: | ---: |
| Construtor | 2 | 2002 | 404 (20,2%) | 327 (16,3%) | 2 (0,1%) | 1265 (63,2%) | 4 (0,2%) | 0 (0,0%) | 63,5% | 0,3% | 63,5% |
| Carpinteiro | 2 | 2002 | 606 (30,3%) | 182 (9,1%) | 0 (0,0%) | 295 (14,7%) | 3 (0,1%) | 916 (45,8%) | 27,4% | 0,1% | 60,6% |
| Fazendeiro | 2 | 2002 | 322 (16,1%) | 1472 (73,5%) | 0 (0,0%) | 208 (10,4%) | 0 (0,0%) | 0 (0,0%) | 10,4% | 0,0% | 10,4% |
| Zelador | 2 | 2002 | 228 (11,4%) | 1101 (55,0%) | 0 (0,0%) | 671 (33,5%) | 2 (0,1%) | 0 (0,0%) | 33,6% | 0,1% | 33,6% |
| Lenhador | 2 | 2002 | 351 (17,5%) | 739 (36,9%) | 0 (0,0%) | 912 (45,6%) | 0 (0,0%) | 0 (0,0%) | 45,6% | 0,0% | 45,6% |
| Pedreiro | 2 | 2002 | 683 (34,1%) | 267 (13,3%) | 0 (0,0%) | 316 (15,8%) | 0 (0,0%) | 736 (36,8%) | 25,0% | 0,0% | 52,5% |
| Mineiro | 3 | 3003 | 921 (30,7%) | 270 (9,0%) | 0 (0,0%) | 1812 (60,3%) | 0 (0,0%) | 0 (0,0%) | 60,3% | 0,0% | 60,3% |
| Pastor | 2 | 1998 | 367 (18,4%) | 1175 (58,8%) | 185 (9,3%) | 266 (13,3%) | 5 (0,3%) | 0 (0,0%) | 22,8% | 9,5% | 22,8% |
| Fundidor | 2 | 2002 | 616 (30,8%) | 229 (11,4%) | 226 (11,3%) | 427 (21,3%) | 0 (0,0%) | 504 (25,2%) | 43,6% | 11,3% | 57,8% |

Maiores parcelas de perda com demanda. Construtor 63,5% (1271/2002 s), Mineiro 60,3% (1812/3003 s), Lenhador 45,6% (912/2002 s).

### Tarefas e trabalho registrado

| Ofício | Pedidos registrados | Atribuídas | Concluídas | Devolvidas | Canceladas | Sinais de encalhe | Ações por tipo e unidades com quantidade explícita | Ações/h de expediente |
| --- | ---: | ---: | ---: | --- | ---: | ---: | --- | ---: |
| Construtor | 0 | 5 | 3 | 1 (20,0%) | 0 | 1 | 203 colocações (203 un. declaradas) | 365,0 |
| Carpinteiro | 0 | 275 | 275 | 0 (0,0%) | 0 | 2 | 252 depósitos de fabricação (784 un. declaradas) | 453,1 |
| Fazendeiro | 0 | 19 | 0 | 17 (89,5%) | 3 | 0 | 141 colheitas (389 un. declaradas) | 253,5 |
| Zelador | 0 | 0 | 0 | 0 (—) | 0 | 0 | 92 calçamentos (92 un. declaradas) | 165,4 |
| Lenhador | 0 | 7 | 1 | 6 (85,7%) | 0 | 0 | — | 0,0 |
| Pedreiro | 0 | 130 | 130 | 0 (0,0%) | 0 | 0 | 181 depósitos de fabricação (621 un. declaradas) | 325,5 |
| Mineiro | 0 | 8 | 0 | 6 (75,0%) | 0 | 0 | 1839 escavações (448 un. declaradas) | 2204,6 |
| Pastor | 0 | 4 | 1 | 3 (75,0%) | 0 | 0 | — | 0,0 |
| Fundidor | 0 | 45 | 44 | 1 (2,2%) | 0 | 2 | 27 depósitos de fabricação (42 un. declaradas), 68 depósitos de fundição (182 un. declaradas) | 170,8 |
| Sem ofício | 496 | 0 | 0 | 0 (—) | 0 | 53 | — | — |

Motivos com segundos no recorte textual de `VC_TIME_WAIT` e `VC_TIME_BLOCKED`. Os segundos podem se sobrepor ao expediente acima.

- `BUILDER     BUILD:OAK_PLANKS=8`
- `LUMBERJACK  HELP=107`
- `MINER       COLLECT_STONE:RAW_IRON=467  COLLECT_STONE:COAL=393  COLLECT_STONE:COBBLESTONE=39`
- `SHEPHERD    HELP=74  COLLECT_WOOL:WHITE_WOOL=48`
- `BUILDER     BUILD:OAK_PLANKS=2`
- `SHEPHERD    COLLECT_WOOL:WHITE_WOOL:WOOL_ON_A_SHEEP=185`
- `SMELTER     CRAFT_METAL_MATERIAL:BLAST_FURNACE:CRAFT_INPUT=226`

### Aldeões identificados

| ID | Ofício | Primeiro a último tique | Atribuídas / concluídas / devolvidas | Encalhes | Ações úteis | Sono fechado (s de jogo) | Destino ou motivo recorrente de devolução | Mediana de conclusão / devolução (s) |
| --- | --- | --- | --- | ---: | ---: | ---: | --- | --- |
| `5a28bec9` | Construtor | 93740 a 133640 | 3 / 2 / 0 | 0 | 118 | 448,0 | `1397, 64, -595` | 453,1 / — |
| `88dd86eb` | Construtor | 74020 a 132860 | 2 / 1 / 1 | 1 | 85 | — | `BUILD · oak_planks · worker made no useful progress` ×1 | 1244,2 / 300,0 |
| `0cb8f77d` | Carpinteiro | 73860 a 133280 | 129 / 129 / 0 | 0 | 138 | 1167,0 | `1353, 68, -531` | 2,0 / — |
| `dfa4fb4f` | Carpinteiro | 93740 a 132920 | 146 / 146 / 0 | 2 | 114 | 592,0 | `1335, 64, -753` | 2,0 / — |
| `2811239d` | Fazendeiro | 73842 a 134240 | 9 / 0 / 7 | 0 | 58 | 1153,0 | `COLLECT_FOOD · wheat · could not reach the crop` ×7 | — / 129,7 |
| `c73dd1dd` | Fazendeiro | 93740 a 133200 | 10 / 0 / 10 | 0 | 83 | 564,0 | `COLLECT_FOOD · wheat · could not reach the crop` ×9 | — / 64,2 |
| `0a10f01b` | Zelador | 75080 a 133060 | 0 / 0 / 0 | 0 | 0 | 579,0 | `1386, 65, -499` | — / — |
| `7df1c4d2` | Zelador | 93740 a 132820 | 0 / 0 / 0 | 0 | 92 | 565,0 | `1335, 64, -753` | — / — |
| `770c9233` | Lenhador | 73842 a 133200 | 5 / 1 / 4 | 0 | 0 | 1148,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×4 | 0,1 / 380,2 |
| `cc85326c` | Lenhador | 93740 a 135480 | 2 / 0 / 2 | 0 | 0 | 510,0 | `COLLECT_WOOD · oak_log · got no closer to the tree for 601 work ticks` ×2 | — / 598,4 |
| `34316820` | Pedreiro | 93740 a 134860 | 0 / 0 / 0 | 0 | 0 | 464,0 | `1353, 64, -531` | — / — |
| `71bbe460` | Pedreiro | 73091 a 133240 | 130 / 130 / 0 | 0 | 181 | 1249,0 | `1356, 68, -525` | 2,0 / — |
| `3cfdf4e7` | Mineiro | 73842 a 132700 | 4 / 0 / 3 | 0 | 5 | 1127,0 | `COLLECT_STONE · cobblestone · no progress along the mine route in 400 ticks of work time` ×1 | — / 960,9 |
| `9a5e58f5` | Mineiro | 93740 a 133680 | 0 / 0 / 0 | 0 | 1721 | 540,0 | `1387, 43, -709` | — / — |
| `f647a19b` | Mineiro | 73660 a 130460 | 4 / 0 / 3 | 0 | 113 | — | `COLLECT_STONE · cobblestone · no progress along the mine route in 400 ticks of work time` ×1 | — / 946,8 |
| `1b530056` | Sem ofício | 73800 a 132660 | 0 / 0 / 0 | 0 | 0 | 593,0 | `1386, 64, -527` | — / — |
| `1e2b24b8` | Sem ofício | 73740 a 132660 | 0 / 0 / 0 | 0 | 0 | — | `1447, 64, -545` | — / — |
| `1fbf1ed1` | Sem ofício | 74840 a 133080 | 0 / 0 / 0 | 0 | 0 | 569,0 | `1370, 65, -530` | — / — |
| `292d9263` | Sem ofício | 93740 a 132700 | 0 / 0 / 0 | 0 | 0 | — | `1339, 65, -735` | — / — |
| `31e01d90` | Sem ofício | 74840 a 134280 | 0 / 0 / 0 | 0 | 0 | 1079,0 | `1413, 63, -541 / para OFF destino=1413, 63, -541` | — / — |
| `32577060` | Sem ofício | 74120 a 133680 | 0 / 0 / 0 | 0 | 0 | 576,0 | `1427, 65, -544` | — / — |
| `5546a469` | Sem ofício | 93740 a 132760 | 0 / 0 / 0 | 0 | 0 | — | `1353, 68, -759` | — / — |
| `6f5df3dc` | Sem ofício | 108700 a 120480 | 0 / 0 / 0 | 0 | 0 | — | — | — / — |
| `7e1d8da6` | Sem ofício | 94600 a 130460 | 0 / 0 / 0 | 0 | 0 | — | — | — / — |
| `8f6e1659` | Sem ofício | 94600 a 130460 | 0 / 0 / 0 | 0 | 0 | — | — | — / — |
| `b89c4c69` | Sem ofício | 74160 a 132760 | 0 / 0 / 0 | 0 | 0 | 1160,0 | `1413, 63, -541` | — / — |
| `c10b4d34` | Sem ofício | 108820 a 132820 | 0 / 0 / 0 | 0 | 0 | 583,0 | `1337, 64, -523` | — / — |
| `ced3de06` | Sem ofício | 108820 a 132780 | 0 / 0 / 0 | 0 | 0 | — | `1353, 64, -525` | — / — |
| `cf10b4be` | Sem ofício | 74300 a 134520 | 0 / 0 / 0 | 53 | 0 | 654,0 | `1358, 68, -729` | — / — |
| `f180cfe5` | Sem ofício | 93740 a 133180 | 0 / 0 / 0 | 0 | 0 | 566,0 | `1357, 64, -753` | — / — |
| `fe8bd6e2` | Sem ofício | 73880 a 132680 | 0 / 0 / 0 | 0 | 0 | 578,0 | `1386, 64, -529` | — / — |
| `9a448eb8` | Pastor | 93740 a 132980 | 1 / 0 / 1 | 0 | 0 | — | `COLLECT_WOOL · white_wool · worker made no useful progress` ×1 | — / 1002,0 |
| `ed6a5775` | Pastor | 73842 a 130460 | 3 / 1 / 2 | 0 | 0 | 1159,0 | `COLLECT_WOOL · white_wool · could not reach the sheep` ×1 | 1,0 / 1211,6 |
| `781a2de2` | Fundidor | 73760 a 133160 | 42 / 41 / 1 | 0 | 23 | 588,0 | `COLLECT_SURFACE_RESOURCE · sand · nothing in the whole radius` ×1 | 6,0 / 0,3 |
| `a42454d6` | Fundidor | 93740 a 133300 | 3 / 3 / 0 | 2 | 72 | 573,0 | `1353, 64, -759` | 2,0 / — |
