# Auditoria preliminar do jogo — 12-12-2026

Sessão 16:05–16:50, mundo Novo mundo, deserto, colônia a55f0a27. O log confirma Village Colony 0.4.231. Fontes: latest.log, diários actions, blocks e lots de 160559, retratos de terreno e snapshot-20261212-165005.txt. O relatório automático abaixo foi gerado com game_report.py. O retrato registra 30 aldeões, 19 empregados, 29 camas e um mineiro encalhado. A janela é diferente da sessão anterior, que tinha 23 janelas de tempo contra 46 nesta.

## Notas do jogador

- 16:40:55, 1296 69 311: entrada real da estrutura difere da marca no grafo. Relato para investigar no mundo e identificar a estrutura.
- 16:48:43, 1339 -11 235: impedir crianças na mina e reservar quatro camas no abrigo aos mineiros, com refúgio e fechamento da porta. Proposta de comportamento, precisa de decisão.
- 16:50:00, 1342 -11 235: outro mineiro deve procurar minérios raros livremente usando conhecimento da mina e grafo. Proposta de comportamento, precisa de decisão.

## Evidências iniciais

O log da instrumentação conta passadas, não tempo. Em smelter_advance houve 1.220 passadas sem receita elegível, 572 com tarefa atribuída e 113 com produção. Em value_goods houve 16 produções de pedreiro, 5 de carpinteiro e 32 de fundidor. Às 16:50:04, carpinteiro tinha três candidatos no teto e pedreiro dez no teto e um sem insumo. As recusas são por receita e não provam ausência de trabalho em toda a profissão.

O snapshot final informa 40 baús, 63% ocupados, e 38 de 41 destinos alcançáveis. Os três restantes são baús em 1328,69,292; 1323,64,250; 1349,71,242. Há seis tarefas abertas de coleta de pedra. O relatório de tarefas identifica cinco devoluções de coleta de pedra e duas de madeira. A causa física precisa ser reconstruída por trabalhador e alvo.

VC_COST contém 60 amostras, total médio 33,30 ms, p95 128,59 ms e máximo 156,90 ms. Isto mede custo da colônia nas amostras e não é uma medição geral de TPS. Há registros de ciclos acima de 50 ms.

A comparação com o jogo anterior mostra Regra 51 para pedreiro 82% → 96%, pastor 54% → 80%, mineiro 57% → 53% e fundidor 91% → 83%. São agregados de janelas e composições diferentes, sem atribuição causal à instrumentação. A confirmação em jogo de cada correção anterior permanece pendente.

## Limites

Esta é uma triagem preliminar. Ainda faltam o cruzamento completo dos diários e retratos, a análise por aldeão e tarefa, o balanço integral dos suprimentos e a matriz de cobertura e comparação por sistema. O relatório automático inclui alertas que precisam de validação nas fontes. Valores de suprimento não devem ser somados a retratos cumulativos.

## Relatório automático

# Relatório do jogo — 2026-12-12 17:06

## Achados, do mais grave ao menos

1. 🔴 Para corrigir — o jogador refez 1× em 1343, 71, 222 o que o sistema 'mundo' desfez
2. 🔴 Para corrigir — o jogador refez 1× em 1344, 71, 227 o que o sistema 'mundo' desfez
3. 🔴 Para corrigir — o jogador refez 1× em 1344, 72, 226 o que o sistema 'mundo' desfez
4. 🔴 Para corrigir — o jogador refez 1× em 1345, 71, 218 o que o sistema 'mundo' desfez
5. 🔴 Para corrigir — o jogador refez 1× em 1346, 70, 229 o que o sistema 'mundo' desfez
6. BUILDER: FALHA DE NAVEGAÇÃO (3 s)
7. BUILDER: REGRA 51 (53% ócio+bloqueio+falhas)
8. BUILDER: TRABALHO EFETIVO (33.53%, meta ≥ 70%)
9. CARPENTER: REGRA 51 (77% ócio+bloqueio+falhas)
10. CARPENTER: SEM DEMANDA (25%)
11. CARPENTER: TRABALHO EFETIVO (9.20%, meta ≥ 70%)
12. GROUNDSKEEPER: DESLOCAMENTO PROFISSIONAL (82.53%, limite 15%)
13. GROUNDSKEEPER: REGRA 51 (15% ócio+bloqueio+falhas)
14. GROUNDSKEEPER: SEM DEMANDA (0%)
15. GROUNDSKEEPER: TRABALHO EFETIVO (2.33%, meta ≥ 70%)
16. LUMBERJACK: DESLOCAMENTO PROFISSIONAL (69.10%, limite 15%)
17. LUMBERJACK: REGRA 51 (24% ócio+bloqueio+falhas)
18. LUMBERJACK: TRABALHO EFETIVO (7.06%, meta ≥ 70%)
19. MASON: REGRA 51 (96% ócio+bloqueio+falhas)
20. MASON: SEM DEMANDA (10%)
21. MASON: TRABALHO EFETIVO (4.40%, meta ≥ 70%)
22. MINER: DESLOCAMENTO PROFISSIONAL (23.66%, limite 15%)
23. MINER: FALHA DE NAVEGAÇÃO (187 s)
24. MINER: REGRA 51 (53% ócio+bloqueio+falhas)
25. MINER: TRABALHO EFETIVO (23.33%, meta ≥ 70%)
26. SHEPHERD: FALHA DE NAVEGAÇÃO (56 s)
27. SHEPHERD: REGRA 51 (80% ócio+bloqueio+falhas)
28. SHEPHERD: SEM DEMANDA (0%)
29. SHEPHERD: TRABALHO EFETIVO (5.08%, meta ≥ 70%)
30. SMELTER: REGRA 51 (83% ócio+bloqueio+falhas)

… e mais 85.

## Tempo por ofício

```text
VC_TIME v2 · 46 janelas
BUILDER (7630 s) work=33.5% professional_travel=13.0% logistics_travel=0.0% productive_blocked=0.6% idle=52.8% navigation_failure=0.0% behavior_failure=0.0% no_demand=0.0% | REGRA 51 (53% ócio+bloqueio+falhas); TRABALHO EFETIVO (33.53%, meta ≥ 70%); FALHA DE NAVEGAÇÃO (3 s)
CARPENTER (12481 s) work=6.9% professional_travel=10.2% logistics_travel=0.0% productive_blocked=0.0% idle=58.0% navigation_failure=0.0% behavior_failure=0.0% no_demand=24.9% | SEM DEMANDA (25%); REGRA 51 (77% ócio+bloqueio+falhas); TRABALHO EFETIVO (9.20%, meta ≥ 70%)
FARMER (13896 s) work=94.2% professional_travel=5.7% logistics_travel=0.0% productive_blocked=0.0% idle=0.0% navigation_failure=0.0% behavior_failure=0.0% no_demand=0.0% | ok
GROUNDSKEEPER (13481 s) work=2.3% professional_travel=82.4% logistics_travel=0.0% productive_blocked=0.0% idle=15.1% navigation_failure=0.0% behavior_failure=0.0% no_demand=0.2% | SEM DEMANDA (0%); REGRA 51 (15% ócio+bloqueio+falhas); TRABALHO EFETIVO (2.33%, meta ≥ 70%); DESLOCAMENTO PROFISSIONAL (82.53%, limite 15%)
LUMBERJACK (12487 s) work=7.1% professional_travel=69.1% logistics_travel=0.0% productive_blocked=0.0% idle=23.8% navigation_failure=0.0% behavior_failure=0.0% no_demand=0.0% | REGRA 51 (24% ócio+bloqueio+falhas); TRABALHO EFETIVO (7.06%, meta ≥ 70%); DESLOCAMENTO PROFISSIONAL (69.10%, limite 15%)
MASON (15319 s) work=3.9% professional_travel=0.0% logistics_travel=0.0% productive_blocked=0.0% idle=85.6% navigation_failure=0.0% behavior_failure=0.0% no_demand=10.4% | SEM DEMANDA (10%); REGRA 51 (96% ócio+bloqueio+falhas); TRABALHO EFETIVO (4.40%, meta ≥ 70%)
MINER (15228 s) work=23.3% professional_travel=23.7% logistics_travel=0.0% productive_blocked=0.0% idle=51.8% navigation_failure=1.2% behavior_failure=0.0% no_demand=0.0% | REGRA 51 (53% ócio+bloqueio+falhas); TRABALHO EFETIVO (23.33%, meta ≥ 70%); DESLOCAMENTO PROFISSIONAL (23.66%, limite 15%); FALHA DE NAVEGAÇÃO (187 s)
SHEPHERD (7647 s) work=5.1% professional_travel=14.6% logistics_travel=0.0% productive_blocked=0.0% idle=79.4% navigation_failure=0.7% behavior_failure=0.0% no_demand=0.2% | SEM DEMANDA (0%); REGRA 51 (80% ócio+bloqueio+falhas); TRABALHO EFETIVO (5.08%, meta ≥ 70%); FALHA DE NAVEGAÇÃO (56 s)
SMELTER (15321 s) work=5.0% professional_travel=0.0% logistics_travel=0.0% productive_blocked=0.0% idle=25.1% navigation_failure=0.0% behavior_failure=0.0% no_demand=70.0% | SEM DEMANDA (70%); REGRA 51 (83% ócio+bloqueio+falhas); TRABALHO EFETIVO (16.50%, meta ≥ 70%)
```

## Tarefas

```text
Tarefas pelo número (Regra 344): segundos desde que foi pega, mediana / p95

tipo                        qtd  feitas  soltas      começo     1ª peça         fim
-----------------------------------------------------------------------------------
CRAFT_STONE_MATERIAL        236     223       0      27/627       5/418      29/628
CRAFT_WOOD_MATERIAL         185     177       0      34/696       7/102      39/701
CRAFT_METAL_MATERIAL         87      85       0      30/713        5/21      31/714
SMELT_MATERIAL               46      45       0       17/92         1/1       17/92
BUILD                        32      29       2       0/567        5/13    311/1176
COLLECT_STONE                10       0       5         -/-       16/92  9021/16606
CRAFT_TEXTILE_MATERIAL        7       7       0        8/21        8/22       10/22
COLLECT_WOOL                  3       0       1         -/-         5/6  2175/14111
COLLECT_WOOD                  2       0       2         0/0      57/110 11606/17496
COLLECT_FOOD                  2       0       0         -/-         4/4         -/-
COLLECT_SURFACE_RESOURCE      1       0       1         -/-         4/4       31/31

Por que foram soltas (os 3 motivos mais comuns de cada tipo):
  COLLECT_WOOD                 2× got no closer to the tree for N work ticks
  COLLECT_STONE                3× it got no closer than N blocks in N ticks of work time
  COLLECT_STONE                2× it has not moved a block in N ticks of work time
  COLLECT_SURFACE_RESOURCE     1× nothing in the whole radius
  COLLECT_WOOL                 1× no sheep with wool within the radius
  BUILD                        2× the builder left the colony
```

## Linha do tempo dos aldeões

```text
Linha do tempo por aldeão (Regra 344): parte de cada estado e os trechos parados mais longos

aldeão    ofício           work     walk     wait  blocked     idle stranded      off    sleep   (% do tempo medido)
--------------------------------------------------------------------------------------------------------------------
1537c68d  BUILDER           18%       4%       0%      14%       6%       0%      11%      47%
6765bcfc  BUILDER            7%       6%       0%       6%      19%       0%      34%      27%
3abb10c4  CARPENTER          0%       2%       0%       0%      35%       0%      14%      48%
f6da31be  CARPENTER          3%      22%       5%       0%      13%       0%      10%      47%
9dc72682  FARMER            32%       1%       0%       0%       6%       0%      14%      47%
aa151bb2  FARMER            40%       1%       0%       0%       0%       0%      10%      49%
9c199808  GROUNDSKEEPER       7%       0%       0%       0%      31%       0%      13%      48%
c280d53d  GROUNDSKEEPER      12%       5%       0%       0%      25%       0%      27%      31%
3e6d0221  LUMBERJACK         0%      19%       0%       0%      19%       0%      13%      47%
e0c9f39f  LUMBERJACK         1%      33%       0%       1%       7%       0%      23%      35%
05216acc  MASON              0%       0%       7%       0%      30%       0%      20%      44%
4ed9d85d  MASON              1%       9%       5%       0%      27%       0%      11%      47%
53336ef6  MASON              0%       4%       1%       0%      33%       0%      13%      49%
002492be  MINER              7%      13%       1%       3%       7%       1%      22%      46%
a9b2e657  MINER             10%      13%       5%       2%       7%       0%      18%      45%
e737b7af  MINER              7%      14%       3%       2%       8%       0%      21%      45%
1154d063  NONE               0%       0%       0%       0%      35%       0%      15%      50%
4bdcb661  NONE               0%       0%       0%       0%       0%       0%      11%      89%
676614a0  NONE               0%       0%       0%       0%      36%       0%      38%      26%
69bb9523  NONE               0%       0%       0%       0%      35%       0%      65%       0%
71569231  NONE               0%       0%       0%       0%      41%       0%      10%      48%
74e18a0e  NONE               0%       0%       0%       0%      29%       0%      31%      40%
8f82b6c3  NONE               0%       0%       0%       0%      36%       0%      14%      49%
d091e2fa  NONE               0%       0%       0%       0%       0%       0%       6%      94%
eda9a2b7  NONE               0%       0%       0%       0%      36%       0%      14%      50%
f7a9cbb3  NONE               0%       0%       0%       0%      34%       0%      16%      50%
beea4c02  SHEPHERD           0%      11%       2%      26%       3%       0%      41%      17%
1dd61c34  SMELTER            3%       5%       4%       0%      30%       0%      11%      48%
75476ab0  SMELTER            0%       0%       0%       0%      38%       0%      14%      48%
9c938288  SMELTER            0%       0%       0%       0%      38%       0%      14%      49%

Trechos parados mais longos:
  1537c68d  BUILDER        223s BLOCKED   em 1357,70,254      BUILD:OAK_PLANKS
  1537c68d  BUILDER        204s BLOCKED   em 1319,70,350      BUILD:OAK_PLANKS
  1537c68d  BUILDER        195s BLOCKED   em 1333,72,340      BUILD:OAK_PLANKS
  6765bcfc  BUILDER        500s IDLE      em 1315,64,285      destino=1322, 68, 291
  6765bcfc  BUILDER        500s IDLE      em 1311,63,282      destino=1304, 70, 276
  6765bcfc  BUILDER        500s IDLE      em 1311,63,282
  3abb10c4  CARPENTER       70s IDLE      em 1336,71,323      DEMAND_ASSIGNED destino=1319, 71, 318
  3abb10c4  CARPENTER       47s IDLE      em 1315,69,351      DEMAND_ASSIGNED destino=1320, 70, 359
  3abb10c4  CARPENTER       46s IDLE      em 1333,72,336      DEMAND_ASSIGNED destino=1334, 71, 324
  f6da31be  CARPENTER       75s IDLE      em 1311,63,286      NO_OPEN_REQUEST destino=1314, 68, 282
  f6da31be  CARPENTER       51s IDLE      em 1301,66,292      NO_OPEN_REQUEST destino=1299, 71, 296
  f6da31be  CARPENTER       39s IDLE      em 1310,63,287      DEMAND_WAITING_FOR_WORKER destino=1306, 67, 278
  9dc72682  FARMER         500s IDLE      em 1313,63,283
  9dc72682  FARMER         500s IDLE      em 1311,63,283
  9dc72682  FARMER          93s IDLE      em 1342,69,229      destino=1337, 70, 221
  9c199808  GROUNDSKEEPER   500s IDLE      em 1311,63,282      destino=1314, 68, 282
  9c199808  GROUNDSKEEPER   500s IDLE      em 1311,63,282      destino=1309, 65, 281
  9c199808  GROUNDSKEEPER   500s IDLE      em 1320,73,331      PAVING_PENDING destino=1323, 73, 336
  c280d53d  GROUNDSKEEPER   315s IDLE      em 1331,67,289      PAVING_PENDING
  c280d53d  GROUNDSKEEPER   254s IDLE      em 1319,66,300      PAVING_PENDING destino=1336, 69, 296
  c280d53d  GROUNDSKEEPER   248s IDLE      em 1327,66,287      PAVING_PENDING destino=1341, 71, 291
  3e6d0221  LUMBERJACK     500s IDLE      em 1314,63,280      destino=1319, 69, 279
  3e6d0221  LUMBERJACK     500s IDLE      em 1314,64,286      destino=1317, 80, 290
  3e6d0221  LUMBERJACK     500s IDLE      em 1313,63,280      destino=1310, 64, 275
  e0c9f39f  LUMBERJACK     158s IDLE      em 1282,65,373      DEMAND_ASSIGNED
  e0c9f39f  LUMBERJACK     127s IDLE      em 1282,65,371      DEMAND_ASSIGNED destino=1291, 66, 358
  e0c9f39f  LUMBERJACK      61s IDLE      em 1333,67,268      DEMAND_WAITING_FOR_WORKER
  05216acc  MASON          500s IDLE      em 1289,63,266
  05216acc  MASON          500s IDLE      em 1289,63,266
  05216acc  MASON          436s IDLE      em 1289,63,266
  4ed9d85d  MASON          405s IDLE      em 1313,63,279      destino=1314, 68, 282
  4ed9d85d  MASON          400s IDLE      em 1308,63,239
  4ed9d85d  MASON          395s IDLE      em 1324,67,289      destino=1314, 68, 282
  53336ef6  MASON          500s IDLE      em 1315,64,286      destino=1324, 64, 286
  53336ef6  MASON          500s IDLE      em 1315,64,285      destino=1317, 66, 286
  53336ef6  MASON          500s IDLE      em 1313,64,285      destino=1314, 68, 282
  002492be  MINER          117s IDLE      em 1341,-11,228     destino=1342, -11, 225
  002492be  MINER          114s IDLE      em 1345,-11,231     destino=1352, 30, 239
  002492be  MINER          114s IDLE      em 1352,-8,225      destino=1343, 72, 217
  a9b2e657  MINER          113s IDLE      em 1344,37,232
  a9b2e657  MINER          113s IDLE      em 1337,13,216
  a9b2e657  MINER          112s IDLE      em 1345,-11,215     destino=1355, -6, 211
  e737b7af  MINER          500s IDLE      em 1315,64,278      destino=1314, 68, 282
  e737b7af  MINER          116s IDLE      em 1342,13,223      destino=1337, 14, 222
  e737b7af  MINER          112s IDLE      em 1342,-11,223
  1154d063  NONE           500s IDLE      em 1316,66,308      destino=1319, 71, 313
  1154d063  NONE           500s IDLE      em 1313,63,283      destino=1318, 65, 279
  1154d063  NONE           500s IDLE      em 1309,63,286      destino=1314, 68, 282
  676614a0  NONE           500s IDLE      em 1315,64,287      destino=1318, 65, 291
  676614a0  NONE           500s IDLE      em 1315,63,280      destino=1314, 68, 282
  676614a0  NONE           500s IDLE      em 1313,64,285      destino=1311, 65, 289
  69bb9523  NONE           500s IDLE      em 1348,-8,205      destino=1343, -11, 210
  69bb9523  NONE           450s IDLE      em 1351,-8,209      destino=1355, -11, 215
  71569231  NONE           500s IDLE      em 1318,64,291      destino=1319, 67, 300
  71569231  NONE           500s IDLE      em 1314,64,279      destino=1317, 64, 277
  71569231  NONE           500s IDLE      em 1311,64,282      destino=1314, 68, 282
  74e18a0e  NONE           500s IDLE      em 1311,63,282      destino=1311, 65, 289
  74e18a0e  NONE           500s IDLE      em 1311,64,282      destino=1310, 64, 280
  74e18a0e  NONE           450s IDLE      em 1317,63,282      destino=1321, 64, 284
  8f82b6c3  NONE           500s IDLE      em 1323,63,277      destino=1328, 66, 273
  8f82b6c3  NONE           500s IDLE      em 1315,63,280      destino=1320, 64, 281
  8f82b6c3  NONE           500s IDLE      em 1317,64,288      destino=1315, 67, 290
  eda9a2b7  NONE           500s IDLE      em 1331,66,271      destino=1331, 66, 269
  eda9a2b7  NONE           500s IDLE      em 1313,64,280      destino=1320, 64, 280
  eda9a2b7  NONE           500s IDLE      em 1317,63,287      destino=1314, 68, 282
  f7a9cbb3  NONE           500s IDLE      em 1314,64,285      destino=1316, 64, 288
  f7a9cbb3  NONE           500s IDLE      em 1319,63,280      destino=1314, 68, 282
  f7a9cbb3  NONE           500s IDLE      em 1308,63,287      destino=1314, 68, 282
  beea4c02  SHEPHERD       500s BLOCKED   em 1326,70,256      HERD_PHASE=LEAD destino=1342, 69, 260
  beea4c02  SHEPHERD       500s BLOCKED   em 1326,70,256      HERD_PHASE=LEAD destino=1342, 69, 260
  beea4c02  SHEPHERD       500s BLOCKED   em 1326,70,256      HERD_PHASE=LEAD
  1dd61c34  SMELTER        500s IDLE      em 1315,64,278      destino=1317, 69, 275
  1dd61c34  SMELTER        366s IDLE      em 1305,64,283      destino=1305, 65, 283
  1dd61c34  SMELTER        329s IDLE      em 1320,64,275      destino=1321, 64, 274
  75476ab0  SMELTER        500s IDLE      em 1319,66,290      destino=1319, 67, 292
  75476ab0  SMELTER        500s IDLE      em 1317,64,281      destino=1318, 64, 281
  75476ab0  SMELTER        500s IDLE      em 1316,65,285      destino=1315, 67, 288
  9c938288  SMELTER        500s IDLE      em 1322,63,277      destino=1329, 67, 278
  9c938288  SMELTER        500s IDLE      em 1319,66,290      destino=1320, 67, 293
  9c938288  SMELTER        500s IDLE      em 1316,63,280      destino=1320, 64, 274
```

## Diário de ações

```text
Diário de ações: 297.9 min de jogo

profissão   aldeões  pegas fechadas soltas cancel. fechadas %  mediana  ações por minuto
--------------------------------------------------------------------------------------------------------------
BUILDER           2     43       29     13       0        67%     135s  PLACED 8.7, PICKED_UP 0.0, MOVED_HOME 0.0, UNSTRANDED 0.0
CARPENTER         2    177      177      0       0       100%      39s  CRAFT_DEPOSIT 2.1, CRAFTED 2.4, UPKEEP 0.2, PICKED_UP 0.0
FARMER            2      2        0      0       0         0%        -  BONE_MEAL 42.6, HARVESTED 59.8, MOVED_HOME 0.0
GROUNDSKEEPER       2      0        0      0       0          -        -  PAVED 1.2, LEVELLED 1.7, PICKED_UP 0.0, MOVED_HOME 0.0
LUMBERJACK        2     16        0     15       0         0%        -  PICKED_UP 1.0, FELLED_TREE 3.9, CLEARED_LEAF 0.5, CLEARED_LEAVES 0.4
MASON             3    223      223      0       0       100%      29s  CRAFT_DEPOSIT 4.1, CRAFTED 1.4, UPKEEP 0.2, PICKED_UP 0.0
MINER             3     36        0     35       0         0%        -  MINED 19.5, SHORED 0.2, PICKED_UP 0.1, CLEARED_LEAF 0.0
SHEPHERD          1     33        7     24       2        21%      10s  SHEARED 0.6, CRAFTED 0.2, PICKED_UP 0.1, UNSTRANDED 0.1
SMELTER           3    131      130      1       0        99%      28s  SMELTED 4.3, SMELTED_STOCK 3.0, CRAFT_DEPOSIT 0.4, CRAFTED 0.5

Por aldeão (mais tarefas soltas primeiro):
  beea4c02 SHEPHERD   fechadas   7, soltas  24  STATE 174, SHEARED 78, CRAFTED 46  | soltou: COLLECT_WOOL white_wool ×24
    tempo observado: BLOCKED HERD_PHASE=LEAD 4624.0s, WALK HERD_PHASE=FETCH 306.0s, WALK HERD_PHASE=LEAD 284.0s
  a9b2e657 MINER      fechadas   0, soltas  14  MINED 2821, STATE 225, SHORED 18  | soltou: COLLECT_STONE coal ×9, COLLECT_STONE raw_iron ×4
  e737b7af MINER      fechadas   0, soltas  12  MINED 1824, STATE 168, TASK_TRAVEL_STARTED 13  | soltou: COLLECT_STONE coal ×11, COLLECT_STONE raw_iron ×1  | aberta: COLLECT_STONE coal: 1009s, sem progresso 1009s
  e0c9f39f LUMBERJACK fechadas   0, soltas   9  PICKED_UP 188, STATE 164, FELLED_TREE 134  | soltou: COLLECT_WOOD oak_log ×9  | aberta: COLLECT_WOOD oak_log: 372s, sem progresso 46s
    tempo observado: IDLE DEMAND_ASSIGNED 882.0s, IDLE DEMAND_WAITING_FOR_WORKER 422.0s
  002492be MINER      fechadas   0, soltas   9  MINED 947, STATE 113, SHORED 29  | soltou: COLLECT_STONE coal ×9
  6765bcfc BUILDER    fechadas  16, soltas   8  PLACED 1237, SET_ASIDE 149, STATE 117  | soltou: BUILD oak_planks ×8  | aberta: BUILD oak_planks: 229s, sem progresso 0s
  3e6d0221 LUMBERJACK fechadas   0, soltas   6  STATE 93, PICKED_UP 63, FELLED_TREE 59  | soltou: COLLECT_WOOD oak_log ×6
    tempo observado: IDLE DEMAND_ASSIGNED 1115.0s, IDLE DEMAND_WAITING_FOR_WORKER 260.0s
  1537c68d BUILDER    fechadas  13, soltas   5  PLACED 1353, STATE 79, SET_ASIDE 49  | soltou: BUILD oak_planks ×5
  1dd61c34 SMELTER    fechadas 108, soltas   1  SMELTED 703, STATE 219, SMELTED_STOCK 112  | soltou: COLLECT_SURFACE_RESOURCE sand ×1
  aa151bb2 FARMER     fechadas   0, soltas   0  BONE_MEAL 7548, HARVESTED 3123, STATE 62  | aberta: COLLECT_FOOD wheat: 17869s, sem progresso 0s
  f6da31be CARPENTER  fechadas 162, soltas   0  STATE 507, CRAFT_DEPOSIT 332, CRAFTED 165
    tempo observado: IDLE NO_OPEN_REQUEST 1763.0s, IDLE DEMAND_WAITING_FOR_WORKER 449.0s, IDLE DEMAND_ASSIGNED 26.0s
  4ed9d85d MASON      fechadas 135, soltas   0  CRAFT_DEPOSIT 219, STATE 186, CRAFTED 148
  c280d53d GROUNDSKEEPER fechadas   0, soltas   0  PAVED 347, STATE 150, LEVELLED 78
    tempo observado: IDLE PAVING_PENDING 4456.0s, IDLE NO_ACTIVE_PATH_PLAN 91.0s
  9dc72682 FARMER     fechadas   0, soltas   0  BONE_MEAL 5145, HARVESTED 3423, STATE 44  | aberta: COLLECT_FOOD wheat: 14359s, sem progresso 0s
  9c199808 GROUNDSKEEPER fechadas   0, soltas   0  STATE 77, LEVELLED 41, PAVED 8
    tempo observado: IDLE PAVING_PENDING 4421.0s, IDLE NO_ACTIVE_PATH_PLAN 45.0s
  53336ef6 MASON      fechadas  56, soltas   0  STATE 82, CRAFTED 58, CRAFT_STATUS 56
  3abb10c4 CARPENTER  fechadas  15, soltas   0  STATE 265, CRAFT_DEPOSIT 20, CRAFTED 17
    tempo observado: IDLE DEMAND_ASSIGNED 2924.0s, IDLE NO_OPEN_REQUEST 1361.0s, IDLE DEMAND_WAITING_FOR_WORKER 98.0s
  9c938288 SMELTER    fechadas  15, soltas   0  SMELTED 468, STATE 33, SMELTED_STOCK 25
  75476ab0 SMELTER    fechadas   7, soltas   0  SMELTED 99, STATE 20, SMELTED_STOCK 8
  05216acc MASON      fechadas  32, soltas   0  CRAFT_DEPOSIT 39, STATE 36, CRAFTED 33

Motivos de recusa, desistência e cancelamento (os mais frequentes por profissão):
  BUILDER     189× SET_ASIDE: the builder walked N ticks without reaching it
  BUILDER       9× TASK_RELEASED: worker made no useful progress
  BUILDER       5× SET_ASIDE: no material
  BUILDER       2× SET_ASIDE: someone kept standing where it goes
  BUILDER       2× SET_ASIDE: no place to stand within reach can be walked to
  GROUNDSKEEPER   19× SET_ASIDE: terrain changed or protected
  GROUNDSKEEPER   12× SET_ASIDE: path unreachable
  LUMBERJACK   15× TASK_RELEASED: got no closer to the tree for N work ticks
  MINER        22× GAVE_UP: it got no closer than N blocks in N ticks of work time
  MINER        22× TASK_RELEASED: it got no closer than N blocks in N ticks of work time
  MINER         6× STRANDED: frozen twice on the same spot
  MINER         5× TASK_RELEASED: worker stranded
  MINER         5× GAVE_UP: it has not moved a block in N ticks of work time
  SHEPHERD     20× STRANDED: fenced in
  SHEPHERD     10× TASK_RELEASED: worker waited without working
  SHEPHERD      9× TASK_RELEASED: no sheep with wool within the radius
  SHEPHERD      4× TASK_RELEASED: worker made no useful progress
  SHEPHERD      1× TASK_RELEASED: worker stranded
  SMELTER       1× TASK_RELEASED: nothing in the whole radius

Por código de bloqueio (Regra 112):
  BUILDER     206× UNCLASSIFIED
  BUILDER       5× NO_RESOURCE
  BUILDER       1× NO_PATH
  GROUNDSKEEPER   19× PROTECTED_BLOCK
  GROUNDSKEEPER   12× RESOURCE_INACCESSIBLE
  LUMBERJACK   15× NO_PATH
  MINER        45× NO_PATH
  MINER        22× NO_PROGRESS
  MINER         7× UNCLASSIFIED
  MINER         3× RESOURCE_INACCESSIBLE
  SHEPHERD     20× NO_PATH
  SHEPHERD     15× UNCLASSIFIED
  SHEPHERD      9× NO_RESOURCE
  SMELTER       1× NO_RESOURCE

Tempo observado por fase ou motivo:
  CARPENTER      IDLE     3124.0s  NO_OPEN_REQUEST
  CARPENTER      IDLE     2950.0s  DEMAND_ASSIGNED
  CARPENTER      IDLE      547.0s  DEMAND_WAITING_FOR_WORKER
  GROUNDSKEEPER  IDLE     8877.0s  PAVING_PENDING
  GROUNDSKEEPER  IDLE      136.0s  NO_ACTIVE_PATH_PLAN
  LUMBERJACK     IDLE     1997.0s  DEMAND_ASSIGNED
  LUMBERJACK     IDLE      682.0s  DEMAND_WAITING_FOR_WORKER
  SHEPHERD       BLOCKED  4624.0s  HERD_PHASE=LEAD
  SHEPHERD       WALK      306.0s  HERD_PHASE=FETCH
  SHEPHERD       WALK      284.0s  HERD_PHASE=LEAD
  SHEPHERD       WAIT      178.0s  HERD_PHASE=ENTER
  SHEPHERD       WALK       37.0s  HERD_PHASE=ENTER
  SHEPHERD       WALK       33.0s  HERD_PHASE=ALIGN
  SHEPHERD       WALK       20.0s  HERD_PHASE=JUMP_OUT
  SHEPHERD       WALK       10.0s  HERD_PHASE=JUMP_IN
  SHEPHERD       WAIT        5.0s  HERD_PHASE=ALIGN
Por item (Regra 344): produção, depósitos da bancada e desfechos:
  smooth_sandstone             produção  1262, depositadas     —
      1262× SMELTED: -
        26× SET_ASIDE: the builder walked N ticks without reaching it
         1× SET_ASIDE: someone kept standing where it goes
  sandstone_slab               produção    54, depositadas   420  | GOAL_MET ×33
        33× CRAFTED: stock reached the requested amount
  cut_sandstone                produção    73, depositadas   380  | GOAL_MET ×25, INPUT_MISSING ×1
        37× SET_ASIDE: the builder walked N ticks without reaching it
        25× CRAFTED: stock reached the requested amount
         1× CRAFTED: could not make the requested item
  smooth_sandstone_slab        produção    29, depositadas   210  | GOAL_MET ×23
        23× CRAFTED: stock reached the requested amount
         4× SET_ASIDE: the builder walked N ticks without reaching it
  stone_bricks                 produção    25, depositadas   108  | GOAL_MET ×23
        23× CRAFTED: stock reached the requested amount
         6× SET_ASIDE: the builder walked N ticks without reaching it
         1× CRAFTED: value goods
  sandstone                    produção     0, depositadas     —
        95× SET_ASIDE: the builder walked N ticks without reaching it
         2× SET_ASIDE: no place to stand within reach can be walked to
  torch                        produção    30, depositadas    92  | GOAL_MET ×17, BLOCKED ×4
        17× CRAFTED: stock reached the requested amount
         4× CRAFTED: no logs left in the colony chests
         3× SET_ASIDE: no material
  flower_pot                   produção     0, depositadas     0  | INPUT_MISSING ×91
        91× CRAFTED: could not make the requested item
  oak_fence                    produção     6, depositadas    72  | BLOCKED ×5, GOAL_MET ×3
         5× CRAFTED: no logs left in the colony chests
         3× CRAFTED: stock reached the requested amount
         1× SET_ASIDE: the builder walked N ticks without reaching it
  oak_slab                     produção    22, depositadas    60  | GOAL_MET ×10
        10× CRAFTED: stock reached the requested amount
         1× CRAFTED: value goods
  smooth_sandstone_stairs      produção    53, depositadas    57  | GOAL_MET ×12
        12× CRAFTED: stock reached the requested amount
         2× SET_ASIDE: the builder walked N ticks without reaching it
  chest                        produção    57, depositadas    49  | GOAL_MET ×18
        18× CRAFTED: stock reached the requested amount
  furnace                      produção    32, depositadas    32  | GOAL_MET ×5
         4× CRAFTED: stock reached the requested amount
         1× CRAFTED: stocked N of furnace
  coarse_dirt                  produção     8, depositadas    32  | INPUT_MISSING ×2
         2× CRAFTED: could not make coarse_dirt for the stock
  path_column                  produção     0, depositadas     —
        19× SET_ASIDE: terrain changed or protected
        12× SET_ASIDE: path unreachable
```

## Balanço dos itens

```text
Balanço dos itens (Regra 344): recusados e mudanças por fora primeiro

item                         dias  entrou    saiu  recusado  por fora  estoque
------------------------------------------------------------------------------
sandstone                      12    4124    2184      3640         0     1940
oak_log                        15    1252     569       346       -72      611
sand                           13    1561      20       352        -4     1537
cobblestone                    15    2002    1017         2      -192      793
stone                           6     433     157        64       -20      256
oak_sapling                    15     226      15        36         0      211
lapis_lazuli                    6     133      36         0       -33       64
diorite                         8     444       8         1       -21      415
egg                            14      70       0         2       -20       50
dirt                            6      38      16         0       -16        6
raw_copper                     10     132     118         0       -14        0
stick                          15     209     153         8         0       57
birch_sapling                   1       2       0         6         0        2
polished_andesite               2       8       0         0        -4        4
polished_diorite                2       8       0         0        -4        4
polished_granite                2       8       0         0        -4        4
andesite                        8     411       8         0        -3      400
smooth_stone                    4      27      12         0        -3       12
gravel                          8      49      48         0        -1        0
apple                          11      23       0         1         0       23
charcoal                        4      10       5         0        -1        4
flint                           4       5       2         0        -1        2
light_blue_wool                 2       3       0         0        -1        2
wheat                          15    3099    2650         0         0      469
wheat_seeds                    15    5277       2         0         0     5275
carrot                         12    3018     251         0         0     2767
potato                         12    2981       0         0         0     2981
oak_planks                     14    1400    1048         0         0      352
smooth_sandstone               11    1194    1008         0         0      186
cobbled_deepslate               7    1940     260         0         0     1680
bread                          15     881     685         0         0      209
beetroot_seeds                 15    1433       0         0         0     1433
beetroot                       15     848      34         0         0      814
cut_sandstone                  11     371     314         0         0       57
sandstone_slab                  9     378     303         0         0       75
smooth_sandstone_slab           5     150     130         0         0       20
granite                         6     249      23         0         0      226
deepslate                       2     256       0         0         0      256
oak_slab                        5     132     120         0         0       12
white_wool                     15     146      80         0         0       66
prismarine_shard                5     112     112         0         0        0
honeycomb                       8     109     109         0         0        0
copper_ingot                    8     109     108         0         0        1
tuff                            5     179       0         0         0      179
string                          6      82      82         0         0        0
stone_bricks                    7     109      47         0         0       62
torch                          11      96      59         0         0       37
iron_ingot                     11      66      70         0         0        0
candle                          4      68      64         0         0        4
oak_fence                       4      72      54         0         0       18
iron_nugget                     5      63      56         0         0        7
smooth_sandstone_stairs         7      57      41         0         0       16
acacia_planks                   3      48      48         0         0        0
raw_iron                       10      48      48         0         0        0
coal                            9      49      37         0         0       12
chest                          10      49      24         0         0       25
gray_wool                       7      55       4         0         0       51
light_gray_wool                 6      51       4         0         0       47
redstone                        3      27      27         0         0        0
gunpowder                       1      20      20         0         0        0
prismarine_crystals             1      20      20         0         0        0
furnace                         3      32       5         0         0       27
coarse_dirt                     2      32       0         0         0       32
magma_cream                     1      16      16         0         0        0
oak_door                        7      21      10         0         0       11
oak_button                      2      13      12         0         0        1
acacia_log                      6      12      12         0         0        0
black_dye                       5      12      12         0         0        0
sandstone_wall                  1      24       0         0         0       24
orange_dye                      7      11      10         0         0        1
raw_gold                        4      10      10         0         0        0
gold_ingot                      4      10       9         0         0        1
copper_block                    2       9       9         0         0        0
poisonous_potato               11      18       0         0         0       18
smooth_stone_slab               1      18       0         0         0       18
yellow_dye                      6       9       8         0         0        1
rabbit                          4      12       4         0         0        8
shulker_shell                   1       8       8         0         0        0
light_blue_dye                  7       8       7         0         0        1
magenta_dye                     7       8       7         0         0        1
beef                            2      10       4         0         0        6
lime_dye                        5       7       6         0         0        1
white_bed                       7       7       6         0         0        1
acacia_fence                    1      12       0         0         0       12
acacia_slab                     1      12       0         0         0       12
barrel                          1      12       0         0         0       12
cobblestone_stairs              1      12       0         0         0       12
cobblestone_wall                1      12       0         0         0       12
composter                       2      12       0         0         0       12
cut_copper                      2       8       4         0         0        4
dark_prismarine                 4       8       4         0         0        4
ladder                          2      12       0         0         0       12
oak_stairs                      1      12       0         0         0       12
oak_trapdoor                    2      12       0         0         0       12
pink_dye                        4       6       6         0         0        0
prismarine                      3       8       4         0         0        4
white_carpet                    3      12       0         0         0       12
copper_door                     1       6       4         0         0        2
waxed_copper_block              3       5       5         0         0        0
green_dye                       2       4       5         0         0        0
oak_fence_gate                  3       5       4         0         0        1
redstone_torch                  1       5       4         0         0        1
white_dye                       2       5       4         0         0        1
blue_dye                        1       4       4         0         0        0
bow                             1       4       4         0         0        0
brown_dye                       1       4       4         0         0        0
copper_trapdoor                 1       4       4         0         0        0
cut_copper_slab                 1       8       0         0         0        8
cyan_dye                        1       4       4         0         0        0
granite_wall                    1       6       2         0         0        4
gray_dye                        2       4       4         0         0        0
light_gray_dye                  1       4       4         0         0        0
orange_wool                     5       6       2         0         0        4
purple_dye                      1       4       4         0         0        0
rabbit_hide                     4       8       0         0         0        8
red_dye                         1       4       4         0         0        0
sugar_cane                      2       4       3         0         0        1
waxed_cut_copper                1       4       3         0         0        1
blaze_rod                       3       3       3         0         0        0
cobblestone_slab                1       6       0         0         0        6
crafting_table                  3       4       2         0         0        2
diamond                         4       4       2         0         0        2
gray_carpet                     2       6       0         0         0        6
lantern                         3       6       0         0         0        6
light_gray_carpet               2       6       0         0         0        6
mutton                          1       3       3         0         0        0
oak_sign                        1       6       0         0         0        6
oak_wood                        1       6       0         0         0        6
stone_button                    1       3       3         0         0        0
waxed_cut_copper_slab           1       6       0         0         0        6
yellow_wool                     5       4       2         0         0        2
acacia_sapling                  2       5       0         0         0        5
brewing_stand                   5       3       2         0         0        1
lead                            2       5       0         0         0        5
leather                         2       5       0         0         0        5
magenta_wool                    4       3       2         0         0        1
paper                           1       3       2         0         0        1
stonecutter                     2       4       1         0         0        3
acacia_button                   1       4       0         0         0        4
acacia_stairs                   1       4       0         0         0        4
acacia_trapdoor                 1       4       0         0         0        4
beehive                         1       4       0         0         0        4
black_candle                    1       4       0         0         0        4
blue_candle                     1       4       0         0         0        4
brown_candle                    1       4       0         0         0        4
chain                           2       4       0         0         0        4
chiseled_bookshelf              1       4       0         0         0        4
chiseled_copper                 1       4       0         0         0        4
chiseled_stone_bricks           1       4       0         0         0        4
coal_block                      3       2       2         0         0        0
cooked_beef                     1       4       0         0         0        4
cooked_rabbit                   1       4       0         0         0        4
cracked_stone_bricks            1       4       0         0         0        4
cut_copper_stairs               1       4       0         0         0        4
cyan_candle                     1       4       0         0         0        4
dark_prismarine_stairs          1       4       0         0         0        4
dispenser                       1       4       0         0         0        4
dropper                         1       4       0         0         0        4
glass                           1       4       0         0         0        4
granite_stairs                  1       2       2         0         0        0
gray_candle                     1       4       0         0         0        4
green_candle                    1       4       0         0         0        4
honeycomb_block                 1       4       0         0         0        4
hopper                          1       4       0         0         0        4
iron_block                      2       2       2         0         0        0
lapis_block                     1       4       0         0         0        4
lever                           1       4       0         0         0        4
light_blue_candle               1       4       0         0         0        4
light_gray_candle               1       4       0         0         0        4
lime_candle                     1       4       0         0         0        4
lime_wool                       3       2       2         0         0        0
magenta_candle                  1       4       0         0         0        4
magma_block                     1       4       0         0         0        4
orange_candle                   1       4       0         0         0        4
pink_candle                     1       4       0         0         0        4
polished_deepslate              1       4       0         0         0        4
porkchop                        1       2       2         0         0        0
prismarine_stairs               1       4       0         0         0        4
purple_candle                   1       4       0         0         0        4
red_candle                      1       4       0         0         0        4
sandstone_stairs                1       4       0         0         0        4
sea_lantern                     1       4       0         0         0        4
shulker_box                     1       4       0         0         0        4
smithing_table                  2       3       1         0         0        2
smoker                          1       4       0         0         0        4
tnt                             1       4       0         0         0        4
villagecolony:colony_torch      1       4       0         0         0        4
waxed_chiseled_copper           1       4       0         0         0        4
waxed_copper_door               1       4       0         0         0        4
waxed_copper_trapdoor           1       4       0         0         0        4
waxed_cut_copper_stairs         1       4       0         0         0        4
white_candle                    1       4       0         0         0        4
yellow_candle                   1       4       0         0         0        4
blast_furnace                   2       2       1         0         0        1
cooked_mutton                   1       3       0         0         0        3
lime_carpet                     1       3       0         0         0        3
magenta_carpet                  1       3       0         0         0        3
note_block                      1       3       0         0         0        3
orange_carpet                   1       3       0         0         0        3
raw_copper_block                1       3       0         0         0        3
yellow_carpet                   1       3       0         0         0        3
cooked_porkchop                 1       2       0         0         0        2
light_weighted_pressure_plate    1       2       0         0         0        2
pink_wool                       2       2       0         0         0        2
redstone_block                  1       1       1         0         0        0
repeater                        1       2       0         0         0        2
acacia_pressure_plate           1       1       0         0         0        1
campfire                        1       1       0         0         0        1
cartography_table               1       1       0         0         0        1
chiseled_sandstone              1       1       0         0         0        1
fletching_table                 1       1       0         0         0        1
green_wool                      1       1       0         0         0        1
heavy_weighted_pressure_plate    1       1       0         0         0        1
iron_trapdoor                   1       1       0         0         0        1
jukebox                         1       1       0         0         0        1
lightning_rod                   1       1       0         0         0        1
loom                            1       1       0         0         0        1
oak_pressure_plate              1       1       0         0         0        1
rooted_dirt                     1       1       0         0         0        1
villagecolony:mason_cutter      1       1       0         0         0        1
```

## Blocos e travas

```text
Blocos (Regra 342): os que pedem mudança primeiro

bloco                       classe      reserva     estoque  posto esperou surgiu   sugestão
--------------------------------------------------------------------------------------------
bone_meal                   FABRICADO         4         0-0      0       0  12688   SUBIR
farmland                    CRU             256         0-0      0       0    588   FALTA CRU (coleta)
crop                        FABRICADO         4         0-0      0       0    576   SUBIR
grass_block                 CRU             256         0-0      0       0    212   FALTA CRU (coleta)
white_wool                  VILA             12       18-66      0       0     64   DESCER
potted_cactus               FABRICADO         4         0-0      0       0     20   SUBIR
water                       FABRICADO         4         0-0      0       0     13   SUBIR
path_column                 FABRICADO         4         0-0      0      12      0   SUBIR
wheat                       CRU             256         0-0      0       0     12   FALTA CRU (coleta)
oak_sapling                 CRU             256       2-211      0       0      9   FALTA CRU (coleta)
torch                       VILA             12        8-41     10       3      5   SUBIR
orange_dye                  FABRICADO         4         0-0      0       0      8   SUBIR
yellow_dye                  FABRICADO         4         0-0      0       0      6   SUBIR
light_blue_dye              FABRICADO         4         0-0      0       0      5   SUBIR
magenta_dye                 FABRICADO         4         0-0      0       0      5   SUBIR
lime_dye                    FABRICADO         4         0-0      0       0      4   SUBIR
oak_log                     CRU             256       3-628    180       1      2   FALTA CRU (coleta)
blast_furnace               ESPECIAL          1         0-1      1       1      1   SUBIR
pink_dye                    FABRICADO         4         0-0      0       0      2   SUBIR
white_dye                   FABRICADO         4         0-0      0       0      2   SUBIR
chest                       VILA             12        2-31     16       0      1   SUBIR
birch_sapling               CRU             256         0-2      0       0      1   FALTA CRU (coleta)
gray_dye                    FABRICADO         4         0-0      0       0      1   SUBIR
mangrove_propagule          CRU             256         0-0      0       0      1   FALTA CRU (coleta)
cobblestone_slab            ESPECIAL          1         6-6      0       0      0   DESCER
cut_copper_slab             FABRICADO         4         8-8      0       0      0   DESCER
furnace                     VILA             12       27-32      0       0      0   DESCER
light_gray_wool             ESPECIAL          1        2-47      0       0      0   DESCER
lime_carpet                 ESPECIAL          1         3-3      0       0      0   DESCER
oak_sign                    FABRICADO         4         6-6      0       0      0   DESCER
oak_wood                    FABRICADO         4         6-6      0       0      0   DESCER
orange_carpet               ESPECIAL          1         3-3      0       0      0   DESCER
sandstone_stairs            ESPECIAL          1         4-4      0       0      0   DESCER
sandstone_wall              VILA             12       24-24      0       0      0   DESCER
smoker                      ESPECIAL          1         4-4      0       0      0   DESCER
smooth_stone_slab           VILA             12       18-18      0       0      0   DESCER
stonecutter                 ESPECIAL          1         3-4      0       0      0   DESCER
waxed_cut_copper_slab       FABRICADO         4         6-6      0       0      0   DESCER
yellow_carpet               ESPECIAL          1         3-3      0       0      0   DESCER
cut_sandstone               VILA             12      12-146    314       0      2   ok
stone_bricks                ESPECIAL          1        5-67     39       0      1   ok
smooth_sandstone            VILA             12      12-435    876       0      0   ok
sandstone                   CRU             256     81-1940    393       0      0   ok
sandstone_slab              VILA             12       6-177    303       0      0   ok
smooth_sandstone_slab       VILA             12       18-58    130       0      0   ok
oak_fence                   VILA             12        2-18     52       0      0   ok
smooth_sandstone_stairs     VILA             12        4-24     41       0      0   ok
wall_torch                  FABRICADO         4         0-0     39       0      0   ok
jungle_button               VILA             12         0-0     12       0      0   ok
granite                     CRU             256      63-230      7       0      0   ok
white_bed                   VILA             12         0-1      6       0      0   ok
jungle_door                 VILA             12         0-0      5       0      0   ok
oak_door                    VILA             12        0-13      5       0      0   ok
oak_fence_gate              ESPECIAL          1         0-4      4       0      0   ok
stone_button                ESPECIAL          1         0-0      3       0      0   ok
brewing_stand               ESPECIAL          1         0-1      2       0      0   ok
crafting_table              ESPECIAL          1         2-4      2       0      0   ok
granite_stairs              ESPECIAL          1         0-0      2       0      0   ok
granite_wall                ESPECIAL          1         4-4      2       0      0   ok
jungle_fence                ESPECIAL          1         0-0      2       0      0   ok
smithing_table              ESPECIAL          1         2-3      1       0      0   ok
acacia_button               FABRICADO         4         4-4      0       0      0   ok
acacia_fence                VILA             12       12-12      0       0      0   ok
acacia_log                  CRU             256         3-8      0       0      0   ok
acacia_planks               VILA             12         2-2      0       0      0   ok
acacia_pressure_plate       ESPECIAL          1         1-1      0       0      0   ok
acacia_sapling              CRU             256         1-5      0       0      0   ok
acacia_slab                 VILA             12       12-12      0       0      0   ok
acacia_stairs               VILA             12         4-4      0       0      0   ok
acacia_trapdoor             FABRICADO         4         4-4      0       0      0   ok
andesite                    CRU             256      31-406      0       0      0   ok
barrel                      VILA             12       12-12      0       0      0   ok
beehive                     FABRICADO         4         4-4      0       0      0   ok
beetroot_seeds              CRU             256     18-1433      0       0      0   ok
black_candle                FABRICADO         4         4-4      0       0      0   ok
blue_candle                 FABRICADO         4         4-4      0       0      0   ok
brown_candle                FABRICADO         4         4-4      0       0      0   ok
cactus                      CRU             256       15-15      0       0      0   ok
campfire                    ESPECIAL          1         1-1      0       0      0   ok
candle                      FABRICADO         4         4-4      0       0      0   ok
carrot                      CRU             256    224-2767      0       0      0   ok
cartography_table           ESPECIAL          1         1-1      0       0      0   ok
chain                       FABRICADO         4         3-4      0       0      0   ok
chiseled_bookshelf          FABRICADO         4         4-4      0       0      0   ok
chiseled_copper             FABRICADO         4         4-4      0       0      0   ok
chiseled_sandstone          ESPECIAL          1         1-1      0       0      0   ok
chiseled_stone_bricks       FABRICADO         4         4-4      0       0      0   ok
coal_block                  FABRICADO         4         1-2      0       0      0   ok
coarse_dirt                 CRU             256       20-32      0       0      0   ok
cobbled_deepslate           CRU             256     23-1680      0       0      0   ok
cobblestone                 CRU             256     25-1037      0       0      0   ok
cobblestone_stairs          VILA             12       12-12      0       0      0   ok
cobblestone_wall            VILA             12       12-12      0       0      0   ok
composter                   VILA             12        6-12      0       0      0   ok
copper_door                 FABRICADO         4         2-2      0       0      0   ok
cracked_stone_bricks        FABRICADO         4         4-4      0       0      0   ok
cut_copper                  FABRICADO         4         4-4      0       0      0   ok
cut_copper_stairs           FABRICADO         4         4-4      0       0      0   ok
cyan_candle                 FABRICADO         4         4-4      0       0      0   ok
dark_prismarine             FABRICADO         4         1-4      0       0      0   ok
dark_prismarine_stairs      FABRICADO         4         4-4      0       0      0   ok
dead_bush                   CRU             256         4-4      0       0      0   ok
deepslate                   CRU             256     202-256      0       0      0   ok
diorite                     CRU             256      60-419      0       0      0   ok
dirt                        CRU             256        6-35      0       0      0   ok
dispenser                   FABRICADO         4         4-4      0       0      0   ok
dropper                     FABRICADO         4         4-4      0       0      0   ok
fletching_table             ESPECIAL          1         1-1      0       0      0   ok
glass                       FABRICADO         4         4-4      0       0      0   ok
gravel                      CRU             256        4-11      0       0      0   ok
gray_candle                 FABRICADO         4         4-4      0       0      0   ok
gray_carpet                 FABRICADO         4         3-6      0       0      0   ok
gray_wool                   FABRICADO         4        2-51      0       0      0   ok
green_candle                FABRICADO         4         4-4      0       0      0   ok
green_wool                  FABRICADO         4         1-1      0       0      0   ok
heavy_weighted_pressure_plateFABRICADO         4         1-1      0       0      0   ok
honeycomb_block             FABRICADO         4         4-4      0       0      0   ok
hopper                      FABRICADO         4         4-4      0       0      0   ok
iron_block                  FABRICADO         4         1-1      0       0      0   ok
iron_trapdoor               FABRICADO         4         1-1      0       0      0   ok
jukebox                     FABRICADO         4         1-1      0       0      0   ok
ladder                      VILA             12        6-12      0       0      0   ok
lantern                     VILA             12         1-6      0       0      0   ok
lapis_block                 FABRICADO         4         4-4      0       0      0   ok
lever                       FABRICADO         4         4-4      0       0      0   ok
light_blue_candle           FABRICADO         4         4-4      0       0      0   ok
light_blue_wool             FABRICADO         4         1-2      0       0      0   ok
light_gray_candle           FABRICADO         4         4-4      0       0      0   ok
light_gray_carpet           FABRICADO         4         3-6      0       0      0   ok
light_weighted_pressure_plateFABRICADO         4         2-2      0       0      0   ok
lightning_rod               FABRICADO         4         1-1      0       0      0   ok
lime_candle                 FABRICADO         4         4-4      0       0      0   ok
lime_wool                   FABRICADO         4         1-2      0       0      0   ok
loom                        ESPECIAL          1         1-1      0       0      0   ok
magenta_candle              FABRICADO         4         4-4      0       0      0   ok
magenta_carpet              FABRICADO         4         3-3      0       0      0   ok
magenta_wool                FABRICADO         4         1-2      0       0      0   ok
magma_block                 FABRICADO         4         4-4      0       0      0   ok
note_block                  FABRICADO         4         3-3      0       0      0   ok
oak_button                  FABRICADO         4         1-4      0       0      0   ok
oak_planks                  VILA             12      10-536      0       0      0   ok
oak_pressure_plate          ESPECIAL          1         1-1      0       0      0   ok
oak_slab                    VILA             12       12-30      0       0      0   ok
oak_stairs                  VILA             12       12-12      0       0      0   ok
oak_trapdoor                VILA             12       10-12      0       0      0   ok
orange_candle               FABRICADO         4         4-4      0       0      0   ok
orange_wool                 FABRICADO         4         1-4      0       0      0   ok
pink_candle                 FABRICADO         4         4-4      0       0      0   ok
pink_wool                   FABRICADO         4         1-2      0       0      0   ok
polished_andesite           FABRICADO         4         4-4      0       0      0   ok
polished_deepslate          FABRICADO         4         4-4      0       0      0   ok
polished_diorite            FABRICADO         4         4-4      0       0      0   ok
polished_granite            FABRICADO         4         4-4      0       0      0   ok
potato                      CRU             256    236-2981      0       0      0   ok
prismarine                  FABRICADO         4         1-4      0       0      0   ok
prismarine_stairs           FABRICADO         4         4-4      0       0      0   ok
purple_candle               FABRICADO         4         4-4      0       0      0   ok
raw_copper_block            FABRICADO         4         3-3      0       0      0   ok
red_candle                  FABRICADO         4         4-4      0       0      0   ok
redstone                    FABRICADO         4        3-18      0       0      0   ok
redstone_torch              FABRICADO         4         1-1      0       0      0   ok
repeater                    FABRICADO         4         2-2      0       0      0   ok
rooted_dirt                 CRU             256         1-1      0       0      0   ok
sand                        CRU             256    272-1537      0       0      0   ok
sea_lantern                 FABRICADO         4         4-4      0       0      0   ok
shulker_box                 FABRICADO         4         4-4      0       0      0   ok
smooth_stone                VILA             12        3-12      0       0      0   ok
stone                       CRU             256     120-256      0       0      0   ok
sugar_cane                  CRU             256         1-4      0       0      0   ok
tnt                         FABRICADO         4         4-4      0       0      0   ok
tuff                        CRU             256      90-179      0       0      0   ok
villagecolony:colony_torch  FABRICADO         4         4-4      0       0      0   ok
villagecolony:mason_cutter  FABRICADO         4         1-1      0       0      0   ok
waxed_chiseled_copper       FABRICADO         4         4-4      0       0      0   ok
waxed_copper_block          FABRICADO         4         4-4      0       0      0   ok
waxed_copper_door           FABRICADO         4         4-4      0       0      0   ok
waxed_copper_trapdoor       FABRICADO         4         4-4      0       0      0   ok
waxed_cut_copper            FABRICADO         4         1-1      0       0      0   ok
waxed_cut_copper_stairs     FABRICADO         4         4-4      0       0      0   ok
wheat_seeds                 CRU             256    185-5275      0       0      0   ok
white_candle                FABRICADO         4         4-4      0       0      0   ok
white_carpet                VILA             12        3-12      0       0      0   ok
yellow_candle               FABRICADO         4         4-4      0       0      0   ok
yellow_wool                 VILA             12         1-3      0       0      0   ok

Travas de cru (Regra 343)

trava          limite  consultas  barradas  menor   sugestão
------------------------------------------------------------
bone_meal           4      12682     12682      0   SEGURA DEMAIS (descer)
mine_fill          16        407       318      0   SEGURA DEMAIS (descer)
smelter_raw         4      34300     34272      0   SEGURA DEMAIS (descer)
upkeep             36        112         2     13   ok
value_raw          11       4952      2086      0   ok
wheat               8       6154      1065      0   ok
wool               16       1023         0     18   NÃO AGE (pode sair)
```

## Interferência do jogador

```text
Interferência do jogador (Regra 345)

Para corrigir — o jogador insistiu:
  🔴 o jogador refez 1× em 1346, 70, 229 o que o sistema 'mundo' desfez
  🔴 o jogador refez 1× em 1344, 72, 226 o que o sistema 'mundo' desfez
  🔴 o jogador refez 1× em 1344, 71, 227 o que o sistema 'mundo' desfez
  🔴 o jogador refez 1× em 1343, 71, 222 o que o sistema 'mundo' desfez
  🔴 o jogador refez 1× em 1345, 71, 218 o que o sistema 'mundo' desfez

O jogador desfez o mod (sistema, alvo):
     1× mod?rua em outro

O mod desfez o jogador (sistema, de → para):
     6× mundo: air→sand
     1× mod?rua: air→villagecolony:sand_path

Edições do jogador por alvo:
   167× broke em natural
    54× broke em rua
    42× placed em outro
     4× placed em vanilla
     4× broke em construcao
     3× broke em vanilla
     3× broke em outro
     1× placed em construcao
```

## Lotes (Regra 407)

```text
Lotes testados (Regra 407): 100000, aceitos 85

Problemas, do mais grave ao menos:
  1. 24820 lotes a até 32 blocos do centro recusados por NOT_NATURAL_GROUND; bloco mais comum villagecolony:sand_path
  2. 14371 lotes a até 32 blocos do centro recusados por TOO_CLOSE; bloco mais comum minecraft:air; detalhe mais comum "spacing"
  3. 10914 lotes a até 32 blocos do centro recusados por ROAD; bloco mais comum villagecolony:sand_path
  4. 4299 lotes a até 32 blocos do centro recusados por OCCUPIED; bloco mais comum minecraft:air; detalhe mais comum "village piece"
  5. 1333 lotes a até 32 blocos do centro recusados por PROTECTED; bloco mais comum minecraft:smooth_sandstone_slab
  6. 1152 lotes a até 32 blocos do centro recusados por OFF_ROAD_LEVEL; bloco mais comum minecraft:sand; detalhe mais comum "offset N from street y=N"
  7. 682 lotes a até 32 blocos do centro recusados por NO_GROUND; bloco mais comum minecraft:sand; detalhe mais comum "no ground near y=N"
  8. 30 lotes a até 32 blocos do centro recusados por CUT_OFF_BY_WATER; bloco mais comum minecraft:air; detalhe mais comum "ring N band N spread N"

De onde cada busca partiu:
  VILLAGE_ROADS   testados  91303  aceitos   40  partida 1314,282
  BIG_HOUSE       testados   7469  aceitos    0  partida 1313,282, 833,19
  FARMER_HOME     testados    561  aceitos    1  partida 1326,356
  FREE_MAP        testados    418  aceitos    0  partida 1314,282
  FREE_MAP_FAR    testados    175  aceitos    1  partida 1314,282
  STRIP           testados     41  aceitos   40  partida 1409,297
  ROAD_GROWTH     testados     31  aceitos    1  partida 1314,282
  LUMBERJACK_HOME testados      2  aceitos    2  partida 1321,349

Recusas por motivo e distância do centro:
  motivo                  0-16   16-32   32-64    64-+   blocos mais comuns
  TOO_CLOSE               4714    9657   20478    5296   air 12286, sand 11844, sandstone 7258
  NOT_NATURAL_GROUND      9247   15573    7274      15   villagecolony:sand_path 16440, smooth_sandstone_slab 6157, sandstone_slab 3065
  ROAD                    3942    6972    2829       7   villagecolony:sand_path 13550, terracotta 200
  OCCUPIED                2178    2121     859       4   air 3736, sand 1228, sandstone 110
  CUT_OFF_BY_WATER           0      30    1538    1961   air 3228, sand 289, dead_bush 12
  OFF_ROAD_LEVEL           198     954    1388      16   sand 1825, villagecolony:sand_path 315, water 221
  PROTECTED                515     818     460       0   smooth_sandstone_slab 988, hay_block 737, white_glazed_terracotta 68
  NO_GROUND                515     167     178      11   sand 410, smooth_sandstone 187, water 134

Recusas mais perto do centro (dist, lote, tamanho, busca, motivo, coluna, bloco):
      0  lote 1306,274  16x16  VILLAGE_ROADS   TOO_CLOSE          coluna 1306,62,274  sandstone  (spacing)
      0  lote 1306,274  16x16  VILLAGE_ROADS   TOO_CLOSE          coluna 1306,62,274  sandstone  (spacing)
      0  lote 1309,276  10x12  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1309,64,276  villagecolony:sand_path
      0  lote 1308,277  12x10  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1308,64,277  villagecolony:sand_path
      0  lote 1310,278  8x8  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1310,63,278  villagecolony:sand_path
      0  lote 1308,279  12x6  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1308,64,279  villagecolony:sand_path
      0  lote 1311,276  6x12  VILLAGE_ROADS   ROAD               coluna 1311,63,286  villagecolony:sand_path
      0  lote 1310,278  8x8  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1310,63,278  villagecolony:sand_path
      0  lote 1308,279  12x6  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1308,64,279  villagecolony:sand_path
      0  lote 1311,276  6x12  VILLAGE_ROADS   TOO_CLOSE          coluna 1311,63,276  cut_sandstone  (spacing)
      0  lote 1308,278  11x8  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1308,64,278  villagecolony:sand_path
      0  lote 1309,278  11x8  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1309,64,278  villagecolony:sand_path
      0  lote 1310,277  8x11  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1310,63,277  villagecolony:sand_path
      0  lote 1310,276  8x11  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1310,63,276  villagecolony:sand_path
      0  lote 1310,278  8x7  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1310,63,278  villagecolony:sand_path
      0  lote 1310,279  8x7  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1310,63,279  villagecolony:sand_path
      0  lote 1311,278  6x7  VILLAGE_ROADS   PROTECTED          coluna 1312,64,279  hay_block
      0  lote 1311,279  6x7  VILLAGE_ROADS   PROTECTED          coluna 1312,64,279  hay_block
      0  lote 1309,278  10x7  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1309,64,278  villagecolony:sand_path
      0  lote 1309,279  10x7  VILLAGE_ROADS   NOT_NATURAL_GROUND coluna 1309,64,279  villagecolony:sand_path

Aceitos mais perto do centro:
      9  lote 1309,274  1x1  VILLAGE_ROADS   ACCEPTED           coluna 1309,64,274  sand
      9  lote 1311,290  1x1  VILLAGE_ROADS   ACCEPTED           coluna 1311,64,290  sand
     10  lote 1311,291  1x1  VILLAGE_ROADS   ACCEPTED           coluna 1311,64,291  sand
     11  lote 1311,292  1x1  VILLAGE_ROADS   ACCEPTED           coluna 1311,64,292  sand
     12  lote 1311,293  1x1  VILLAGE_ROADS   ACCEPTED           coluna 1311,64,293  sand
```

## Plano de alturas (ADR-063)

```text
colônia    dia  colunas  âncoras portas   fora  caminho  degraus  a mexer conflitos    ms
a55f0a27     0    17473      441     18   3931     1180      378      681        10    72
a55f0a27     1    18685      571     18   4586     1368      295      690        15    50
a55f0a27     2    22015      587     19   6759     1394      289      696        15    56
a55f0a27     3    22015      635     21   7027     1344      253      752        31    66
a55f0a27     4    22015      656     22   7032     1373      242      788        33    52
a55f0a27     5    25715      710     23   7287     1461      742     1789        55    76
a55f0a27     6    25715      754     25   7402     1428      728     1813        70    55
a55f0a27     7    25715      797     25   7513     1457      720     1825        76    67
a55f0a27     8    25715      821     25   7537     1480      715     1836        76    68
a55f0a27     9    25715      807     25   7527     1501      715     1862        76    58
a55f0a27    10    28305      843     25  10039     1511      718     1880        76    83
a55f0a27    11    28305      817     25  10084     1528      701     1864        76    53
a55f0a27    12    28305      842     25  10228     1547      703     1866        85    55
a55f0a27    13    31671      865     27  11542     1590      773     2077        86    59
a55f0a27     0    31671      925     27  11828     1694      752     2031        98    84
```

## Terreno (ADR-064)

```text
07e212d1: a pé 95% → 98%; degraus >1 998 → 1796; estruturas com menos de 2 lados 0 de 36; colunas do jogador 0
11e90ed2: a pé 97% → 97%; degraus >1 2638 → 4023; estruturas com menos de 2 lados 0 de 17; colunas do jogador 0
1425c560: a pé 0% → 0%; degraus >1 5066 → 10933; estruturas com menos de 2 lados 12 de 12; colunas do jogador 0
1577f7f0: a pé 97% → 90%; degraus >1 169 → 461; estruturas com menos de 2 lados 0 de 19; colunas do jogador 0
18cd007a: a pé 99% → 98%; degraus >1 1401 → 3205; estruturas com menos de 2 lados 0 de 25; colunas do jogador 0
1c3218f1: a pé 99% → 95%; degraus >1 476 → 1027; estruturas com menos de 2 lados 0 de 15; colunas do jogador 0
1c5165c2: a pé 99% → 99%; degraus >1 1053 → 1853; estruturas com menos de 2 lados 0 de 22; colunas do jogador 0
25f22fa3: a pé 94% → 88%; degraus >1 202 → 597; estruturas com menos de 2 lados 0 de 48; colunas do jogador 0
266cae52: a pé 96% → 96%; degraus >1 61 → 61; estruturas com menos de 2 lados 0 de 17; colunas do jogador 0
31942c37: a pé 0% → 0%; degraus >1 513 → 3076; estruturas com menos de 2 lados 51 de 51; colunas do jogador 0
33323cdf: a pé 99% → 99%; degraus >1 241 → 241; estruturas com menos de 2 lados 0 de 19; colunas do jogador 0
33439c4e: a pé 100% → 99%; degraus >1 748 → 1101; estruturas com menos de 2 lados 0 de 20; colunas do jogador 0
364fc303: a pé 100% → 98%; degraus >1 907 → 4836; estruturas com menos de 2 lados 0 de 44; colunas do jogador 0
3afd6653: a pé 99% → 100%; degraus >1 977 → 3391; estruturas com menos de 2 lados 0 de 41; colunas do jogador 0
3ed759f7: a pé 99% → 97%; degraus >1 1004 → 2629; estruturas com menos de 2 lados 0 de 15; colunas do jogador 0
4376e3b5: a pé 0% → 0%; degraus >1 1265 → 1265; estruturas com menos de 2 lados 8 de 8; colunas do jogador 0
46a48a51: a pé 0% → 0%; degraus >1 689 → 4180; estruturas com menos de 2 lados 36 de 36; colunas do jogador 0
4b013b57: a pé 99% → 96%; degraus >1 211 → 861; estruturas com menos de 2 lados 0 de 19; colunas do jogador 0
4eeebbe7: a pé 97% → 97%; degraus >1 3221 → 4949; estruturas com menos de 2 lados 0 de 25; colunas do jogador 0
5a84da4d: a pé 0% → 0%; degraus >1 1373 → 2424; estruturas com menos de 2 lados 30 de 30; colunas do jogador 0
6493f64e: a pé 93% → 93%; degraus >1 977 → 977; estruturas com menos de 2 lados 0 de 18; colunas do jogador 0
71c806f3: a pé 99% → 97%; degraus >1 374 → 1436; estruturas com menos de 2 lados 0 de 47; colunas do jogador 0
744f7f5c: a pé 99% → 98%; degraus >1 793 → 4308; estruturas com menos de 2 lados 0 de 41; colunas do jogador 0
7754fecb: a pé 0% → 0%; degraus >1 446 → 1263; estruturas com menos de 2 lados 16 de 16; colunas do jogador 0
7e6bb4cf: a pé 97% → 96%; degraus >1 1855 → 6147; estruturas com menos de 2 lados 0 de 21; colunas do jogador 0
87e909e0: a pé 99% → 98%; degraus >1 235 → 1232; estruturas com menos de 2 lados 0 de 38; colunas do jogador 0
8b34ba8f: a pé 0% → 0%; degraus >1 522 → 828; estruturas com menos de 2 lados 22 de 22; colunas do jogador 0
8ba3a947: a pé 0% → 0%; degraus >1 555 → 555; estruturas com menos de 2 lados 19 de 19; colunas do jogador 0
a55f0a27: a pé 0% → 0%; degraus >1 369 → 1831; estruturas com menos de 2 lados 40 de 40; colunas do jogador 215
aa14d3de: a pé 0% → 0%; degraus >1 1149 → 2672; estruturas com menos de 2 lados 25 de 25; colunas do jogador 0
abd7bc85: a pé 0% → 0%; degraus >1 2298 → 6025; estruturas com menos de 2 lados 31 de 31; colunas do jogador 0
b35e465e: a pé 100% → 100%; degraus >1 422 → 422; estruturas com menos de 2 lados 0 de 9; colunas do jogador 0
b4614d9d: a pé 0% → 0%; degraus >1 644 → 2152; estruturas com menos de 2 lados 21 de 21; colunas do jogador 0
c759851b: a pé 97% → 96%; degraus >1 3282 → 6283; estruturas com menos de 2 lados 1 de 31; colunas do jogador 0
d2326019: a pé 0% → 0%; degraus >1 1503 → 2939; estruturas com menos de 2 lados 30 de 30; colunas do jogador 0
d850c415: a pé 0% → 0%; degraus >1 488 → 5044; estruturas com menos de 2 lados 30 de 30; colunas do jogador 0
df5db219: a pé 96% → 95%; degraus >1 1069 → 693; estruturas com menos de 2 lados 0 de 28; colunas do jogador 0
e432154e: a pé 100% → 99%; degraus >1 353 → 1599; estruturas com menos de 2 lados 0 de 20; colunas do jogador 0
f0823b3b: a pé 99% → 98%; degraus >1 582 → 1373; estruturas com menos de 2 lados 0 de 11; colunas do jogador 46
f0f9a449: a pé 100% → 100%; degraus >1 98 → 98; estruturas com menos de 2 lados 0 de 12; colunas do jogador 0
f6183ffd: a pé 99% → 99%; degraus >1 1107 → 1602; estruturas com menos de 2 lados 0 de 11; colunas do jogador 0
f996847e: a pé 0% → 0%; degraus >1 316 → 1522; estruturas com menos de 2 lados 31 de 31; colunas do jogador 0
```
