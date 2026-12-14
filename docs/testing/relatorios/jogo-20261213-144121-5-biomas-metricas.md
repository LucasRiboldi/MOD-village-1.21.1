# Métricas dos cinco biomas no Village Colony 0.4.237

Playtest de 13/12/2026. [Auditoria e pendências](jogo-20261213-144121-5-biomas-auditoria.md). Horários de São Paulo. Contagens do diário são registros, salvo quando a coluna indica unidades. Tiques do jogo e segundos de expediente têm denominadores próprios.

## Planície (339dbcda)

Retrato snapshot-20261213-141609.txt. Diário villagecolony-actions-20261213-132315.jsonl. Lotes e blocos usam o mesmo sufixo. Expediente do retrato com 22 janelas VC_TIME v2. O log compartilhado contém 37 linhas que mencionam o ID.

Aldeões 13 a 15, empregos 10, camas 21, obras 10 e baús 18 com 49% no retrato final.

### Tempo por profissão

| Ofício | s | Trabalho % | Ida % | Logística % | Bloq. % | Ócio % | Falha nav. % | Falha comp. % | Sem demanda % | R51 % | Travamento % | Parado amplo % | Trabalho/demanda % | Ida/demanda % |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| BUILDER | 3706 | 26.2 | 7.3 | 0.0 | 1.6 | 64.8 | 0.1 | 0.0 | 0.0 | 66.4 | 1.7 | 66.4 | 26.2 | 7.3 |
| CARPENTER | 3706 | 12.7 | 0.0 | 0.0 | 0.0 | 69.4 | 0.0 | 0.0 | 18.0 | 84.6 | 0.0 | 87.3 | 15.4 | 0.0 |
| FARMER | 3706 | 40.3 | 48.1 | 0.0 | 0.0 | 8.1 | 3.5 | 0.0 | 0.0 | 11.5 | 3.5 | 11.5 | 40.3 | 48.1 |
| GROUNDSKEEPER | 5608 | 7.4 | 51.2 | 0.0 | 0.0 | 39.0 | 0.0 | 0.0 | 2.4 | 39.9 | 0.0 | 41.4 | 7.6 | 52.5 |
| LUMBERJACK | 3704 | 6.0 | 76.6 | 0.0 | 0.0 | 17.2 | 0.0 | 0.2 | 0.0 | 17.4 | 0.2 | 17.4 | 6.0 | 76.6 |
| MASON | 3706 | 9.3 | 14.4 | 0.0 | 0.0 | 54.0 | 0.0 | 0.0 | 22.4 | 69.6 | 0.0 | 76.4 | 11.9 | 18.5 |
| MINER | 3206 | 67.4 | 16.9 | 0.0 | 0.0 | 13.1 | 2.5 | 0.0 | 0.0 | 15.7 | 2.5 | 15.7 | 67.4 | 16.9 |
| SHEPHERD | 3686 | 21.6 | 37.6 | 0.0 | 0.0 | 37.0 | 3.0 | 0.1 | 0.5 | 40.4 | 3.2 | 40.7 | 21.8 | 37.8 |
| SMELTER | 3706 | 5.7 | 0.0 | 0.0 | 0.0 | 73.5 | 0.0 | 0.0 | 20.9 | 92.8 | 0.0 | 94.3 | 7.2 | 0.0 |

Ida é deslocamento profissional. Regra 51 usa expediente com demanda. Travamento soma bloqueio produtivo e falhas sobre o expediente total. Parado amplo inclui o tempo sem demanda. A espera discriminada no VC_TIME_WAIT pode se sobrepor às categorias de duração.

### Aldeões no diário de ações

A coluna de segundos soma transições com duração registrada a 20 tiques/s. Pode incluir OFF, captar tempo fora do expediente e deixar o estado final aberto. A ordem das tarefas é pegas, concluídas e soltas. Ações são os seis eventos de progresso mais frequentes.

| Aldeão | Ofício | Linhas | Tiques | Tarefas | Progresso | Estados registrados (s) | Códigos frequentes | Em aberto |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 034c3c7f | BUILDER | 1467 | 4000–157980 | 15/11/4 | PLACED 976, PICKED_UP 5, UNSTRANDED 1 | SLEEP 3543.0, IDLE 1260.0, WORK 978.0, OFF 910.0, BLOCKED 651.0, WALK 387.0, WAIT 26.0 | NO_RESOURCE 315, UNCLASSIFIED 18, NO_PATH 1 | 0 |
| fa04b6c6 | CARPENTER | 1027 | 4000–165740 | 113/113/0 | CRAFT_DEPOSIT 232, CRAFTED 114, PICKED_UP 3, UPKEEP 3 | SLEEP 3563.0, WALK 1487.0, WAIT 925.0, OFF 909.0, IDLE 883.0, WORK 380.0 | — | 0 |
| 0b246e9c | FARMER | 2319 | 4000–165920 | 18/0/10 | BONE_MEAL 1354, HARVESTED 740, CRAFTED 4, PICKED_UP 1, UNSTRANDED 1 | SLEEP 3414.0, WALK 1939.0, WORK 1346.0, OFF 1054.0, IDLE 151.0, BLOCKED 127.0, STRANDED 125.0 | UNCLASSIFIED 10, NO_PATH 10, NO_PROGRESS 5 | 1 |
| 6d4e5013 | GROUNDSKEEPER | 346 | 4000–165980 | 0/0/0 | LEVELLED 200, PAVED 85, PICKED_UP 6 | SLEEP 3465.0, WORK 2506.0, OFF 994.0, IDLE 692.0, WALK 179.0 | PROTECTED_BLOCK 9, RESOURCE_INACCESSIBLE 4 | 0 |
| ad3692f3 | GROUNDSKEEPER | 326 | 13160–165920 | 0/0/0 | PAVED 220, LEVELLED 43, PICKED_UP 2, CLEARED_LEAF 1, CLEARED 1 | SLEEP 3297.0, IDLE 1940.0, OFF 1464.0, WORK 1153.0, WALK 302.0 | RESOURCE_INACCESSIBLE 10 | 0 |
| 111f0981 | LUMBERJACK | 213 | 2713–165300 | 8/0/7 | FELLED_TREE 53, PICKED_UP 40, CLEARED_LEAVES 20, CLEARED_LEAF 11, MOVED_HOME 2, CRAFTED 1 | SLEEP 3437.0, WALK 3016.0, OFF 1015.0, IDLE 480.0, BLOCKED 50.0, WORK 44.0 | NO_PATH 6, NO_PROGRESS 1 | 1 |
| 6f20f9fd | MASON | 818 | 4000–165920 | 76/75/0 | CRAFT_DEPOSIT 156, CRAFTED 85, UPKEEP 6, PICKED_UP 5 | SLEEP 3554.0, WALK 1537.0, IDLE 1403.0, OFF 897.0, WAIT 383.0, WORK 294.0, BLOCKED 88.0 | — | 1 |
| e1a55434 | MINER | 4317 | 2713–165740 | 8/4/4 | MINED 4147, SHORED 47, SKIPPED 16, MOVED_HOME 1, PICKED_UP 1, UNSTRANDED 1 | OFF 2743.0, SLEEP 2212.0, WORK 2189.0, WALK 555.0, IDLE 191.0, BLOCKED 159.0, STRANDED 81.0, WAIT 17.0 | NO_PATH 22, NO_PROGRESS 2, RESOURCE_INACCESSIBLE 1 | 0 |
| 37323060 | SHEPHERD | 442 | 4000–163820 | 6/4/2 | PICKED_UP 63, UNSTRANDED 49, SHEARED 41, CRAFTED 23, BUTCHERED 7, CRAFT_DEPOSIT 3 | SLEEP 3375.0, WALK 2381.0, OFF 1081.0, IDLE 655.0, BLOCKED 309.0, WAIT 201.0 | NO_PATH 49, UNCLASSIFIED 2 | 0 |
| 3ff84d60 | SMELTER | 572 | 4000–162639 | 74/73/1 | SMELTED 126, SMELTED_STOCK 54, CRAFTED 51, CRAFT_DEPOSIT 23 | SLEEP 3529.0, IDLE 2875.0, OFF 942.0, WALK 193.0, WORK 138.0, WAIT 78.0 | NO_RESOURCE 1 | 0 |

### Produção, bloqueios e abastecimento

| Ofício | Códigos de ação mais frequentes | Recusas/solturas principais |
| --- | --- | --- |
| BUILDER | NO_RESOURCE 315, UNCLASSIFIED 18, NO_PATH 1 | SET_ASIDE: no material 315, SET_ASIDE: the builder walked N ticks without reaching it 14, TASK_RELEASED: worker made no useful progress 4 |
| CARPENTER | — | — |
| FARMER | UNCLASSIFIED 10, NO_PATH 10, NO_PROGRESS 5 | GAVE_UP: stationary; farmer at N, N, N 10, TASK_RELEASED: could not reach the crop 10, STRANDED: frozen twice on the same spot 5 |
| GROUNDSKEEPER | RESOURCE_INACCESSIBLE 14, PROTECTED_BLOCK 9 | SET_ASIDE: path unreachable 14, SET_ASIDE: terrain changed or protected 9 |
| LUMBERJACK | NO_PATH 6, NO_PROGRESS 1 | TASK_RELEASED: got no closer to the tree for N work ticks 6, TASK_RELEASED: has not moved a block in N work ticks 1 |
| MASON | — | — |
| MINER | NO_PATH 22, NO_PROGRESS 2, RESOURCE_INACCESSIBLE 1 | GAVE_UP: it got no closer than N blocks in N ticks of work time 3, TASK_RELEASED: it got no closer than N blocks in N ticks of work time 3, GAVE_UP: it has not moved a block in N ticks of work time 1 |
| SHEPHERD | NO_PATH 49, UNCLASSIFIED 2 | STRANDED: fenced in 49, TASK_RELEASED: worker made no useful progress 2 |
| SMELTER | NO_RESOURCE 1 | TASK_RELEASED: nothing in the whole radius 1 |

| Ação | Principais registros ou quantidade registrada por item |
| --- | --- |
| MINED | coal 2778, raw_iron 804, cobblestone 671, shell_ore 43 |
| HARVESTED | crop 2050 |
| SHEARED | white_wool 66, brown_wool 12 |
| CRAFTED | sand 120, oak_planks 99, andesite 80, oak_stairs 54, chest 32, cobblestone_stairs 26, blast_furnace 26, flower_pot 22, stonecutter 21, cobblestone_wall 18, oak_slab 17, furnace 16, smithing_table 16, torch 12 |
| SMELTED | stone 48, smooth_stone 32, brick 32, glass 14 |
| CRAFT_DEPOSIT | oak_stairs 284, oak_planks 200, andesite 160, oak_slab 120, oak_fence 57, torch 44, stone_bricks 24, oak_door 21, chest 17, furnace 16, glass_pane 16, smooth_stone_slab 12, oak_trapdoor 12, diorite_wall 12 |
| PAVED | dirt_path 286, gravel 19 |
| SET_ASIDE | oak_log 186, oak_planks 115, path_column 23, oak_fence 19, grass_block 4, oak_stairs 2, blast_furnace 1, smithing_table 1, cobblestone 1 |
| PLACED | cobblestone 246, oak_stairs 245, oak_log 163, oak_planks 138, oak_slab 53, oak_fence 52, wall_torch 19, cobblestone_stairs 14, glass_pane 11, oak_door 8, smooth_stone 8, oak_fence_gate 4, torch 4, white_bed 3 |

| Motivo de suprimento excepcional | Item | Registros | Soma de unidades registradas |
| --- | --- | --- | --- |
| STALLED | oak_log | 9 | 173 |
| STALLED | oak_fence | 1 | 10 |
| STALLED | blast_furnace | 1 | 1 |
| STALLED | smithing_table | 1 | 1 |
| STALLED | oak_planks | 1 | 12 |

A soma de unidades por registro pode incluir repetição do mesmo pedido.

**Peças inacessíveis**. 0 registros, 0 com placed=true. —.

**Auditorias periódicas**. 7 microauditorias, 0 ocorrências em problems, 0 peças já presentes encontradas entre pendências.

**Lotes**. TOO_CLOSE 9758, NOT_NATURAL_GROUND 8319, ROAD 4466, OFF_ROAD_LEVEL 2643, PROTECTED 614, OCCUPIED 575, NO_GROUND 304, ACCEPTED 13, BED 11. Até 32 blocos do centro: NOT_NATURAL_GROUND 5231, TOO_CLOSE 4562, ROAD 3057, OFF_ROAD_LEVEL 1523, PROTECTED 429, OCCUPIED 358, NO_GROUND 163, BED 10, ACCEPTED 4. Uma busca pode testar muitos candidatos para uma construção.

**Quem alterou blocos no diário**. mod:obra 1299, mod:entorno_obra 519, mod:plano_alturas 379, mod:calcada 340, mod:mina 148, mod:nivelamento 141, player 137, mod:solo_do_bioma 126, mod:capim_curral 68, mod:limpeza 39, mod:degrau_de_fuga 13, mod:porta 4, mod:piso_mina 2.

**Eventos persistidos**. teleport 9, build_planned 7, build_finished 7, box_grew 5, beds 4, mine_level 1.

## Taiga (9a78359c)

Retrato snapshot-20261213-142120.txt. Diário villagecolony-actions-20261213-132327.jsonl. Lotes e blocos usam o mesmo sufixo. Expediente do retrato com 25 janelas VC_TIME v2. O log compartilhado contém 0 linhas que mencionam o ID.

Aldeões 12 a 18, empregos 12, camas 23, obras 17 e baús 33 com 55% no retrato final.

### Tempo por profissão

| Ofício | s | Trabalho % | Ida % | Logística % | Bloq. % | Ócio % | Falha nav. % | Falha comp. % | Sem demanda % | R51 % | Travamento % | Parado amplo % | Trabalho/demanda % | Ida/demanda % |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| BUILDER | 3993 | 41.2 | 18.8 | 0.0 | 0.6 | 39.4 | 0.0 | 0.0 | 0.0 | 40.0 | 0.6 | 40.0 | 41.2 | 18.8 |
| CARPENTER | 3993 | 17.7 | 0.0 | 0.0 | 0.0 | 56.0 | 0.1 | 0.0 | 26.2 | 76.0 | 0.1 | 82.3 | 24.0 | 0.0 |
| FARMER | 5599 | 49.1 | 26.5 | 0.0 | 0.0 | 19.2 | 5.1 | 0.1 | 0.0 | 24.4 | 5.2 | 24.4 | 49.1 | 26.5 |
| GROUNDSKEEPER | 6059 | 3.9 | 62.0 | 0.0 | 0.0 | 23.6 | 10.6 | 0.0 | 0.0 | 34.2 | 10.6 | 34.2 | 3.9 | 62.0 |
| LUMBERJACK | 4599 | 8.9 | 51.7 | 0.0 | 0.0 | 38.9 | 0.4 | 0.1 | 0.0 | 39.3 | 0.5 | 39.3 | 8.9 | 51.7 |
| MASON | 3965 | 4.7 | 0.0 | 0.0 | 0.0 | 61.5 | 0.0 | 0.0 | 33.8 | 92.9 | 0.0 | 95.3 | 7.1 | 0.0 |
| MINER | 3491 | 81.7 | 16.5 | 0.0 | 0.0 | 1.8 | 0.0 | 0.0 | 0.0 | 1.8 | 0.0 | 1.8 | 81.7 | 16.5 |
| SHEPHERD | 3991 | 5.9 | 26.7 | 0.0 | 0.0 | 66.3 | 0.9 | 0.0 | 0.2 | 67.3 | 0.9 | 67.4 | 6.0 | 26.7 |
| SMELTER | 3993 | 5.1 | 0.0 | 0.0 | 0.0 | 58.2 | 0.0 | 0.0 | 36.7 | 92.0 | 0.0 | 94.9 | 8.0 | 0.0 |

Ida é deslocamento profissional. Regra 51 usa expediente com demanda. Travamento soma bloqueio produtivo e falhas sobre o expediente total. Parado amplo inclui o tempo sem demanda. A espera discriminada no VC_TIME_WAIT pode se sobrepor às categorias de duração.

### Aldeões no diário de ações

A coluna de segundos soma transições com duração registrada a 20 tiques/s. Pode incluir OFF, captar tempo fora do expediente e deixar o estado final aberto. A ordem das tarefas é pegas, concluídas e soltas. Ações são os seis eventos de progresso mais frequentes.

| Aldeão | Ofício | Linhas | Tiques | Tarefas | Progresso | Estados registrados (s) | Códigos frequentes | Em aberto |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 17258779 | BUILDER | 1969 | 2259–194191 | 22/15/6 | PLACED 1654, CLEARED_LEAF 9, PICKED_UP 9, CLEARED_LEAVES 7 | SLEEP 4203.0, WORK 1591.0, OFF 1458.0, BLOCKED 1220.0, WALK 778.0, IDLE 378.0, WAIT 13.0 | UNCLASSIFIED 113, NO_RESOURCE 2 | 1 |
| 1f20c1a4 | CARPENTER | 1054 | 2380–194040 | 108/106/1 | CRAFT_DEPOSIT 236, CRAFTED 111, CLEARED_LEAF 24, CLEARED_LEAVES 8, PICKED_UP 6, UNSTRANDED 1 | SLEEP 3900.0, OFF 1768.0, WALK 1447.0, IDLE 1204.0, WAIT 676.0, WORK 641.0 | NO_PATH 1, UNCLASSIFIED 1 | 1 |
| cf26a9f3 | FARMER | 1454 | 1487–194180 | 10/0/6 | BONE_MEAL 644, HARVESTED 626, CLEARED_LEAF 68, CLEARED_LEAVES 13, PICKED_UP 12 | SLEEP 4647.0, IDLE 2080.0, OFF 1404.0, WORK 827.0, WALK 692.0 | UNCLASSIFIED 6, NO_PATH 6 | 1 |
| eb2ea8c9 | FARMER | 3196 | 2380–193300 | 46/0/31 | BONE_MEAL 1980, HARVESTED 859, PICKED_UP 29, CRAFTED 4 | SLEEP 4202.0, WORK 2059.0, OFF 1460.0, WALK 885.0, IDLE 338.0, BLOCKED 311.0, STRANDED 285.0 | UNCLASSIFIED 31, NO_PATH 31, NO_PROGRESS 10 | 1 |
| 1f7f76dc | GROUNDSKEEPER | 225 | 1823–193860 | 0/0/0 | PAVED 64, CLEARED_LEAF 45, LEVELLED 15, CLEARED_LEAVES 12, HAULED 11, UNSTRANDED 7 | SLEEP 3857.0, IDLE 2694.0, OFF 2188.0, WORK 625.0, BLOCKED 95.0, WALK 94.0, STRANDED 57.0 | NO_PATH 9, RESOURCE_INACCESSIBLE 5 | 0 |
| e4494e8e | GROUNDSKEEPER | 381 | 2300–192700 | 0/0/0 | LEVELLED 116, PAVED 112, CLEARED_LEAF 21, UNSTRANDED 13, CLEARED_LEAVES 4, PICKED_UP 4 | SLEEP 4569.0, WORK 2131.0, IDLE 1165.0, OFF 1096.0, STRANDED 519.0, WALK 89.0 | NO_PATH 19, PROTECTED_BLOCK 17, RESOURCE_INACCESSIBLE 7 | 0 |
| 10e71bb2 | LUMBERJACK | 69 | 60460–194120 | 2/0/1 | CLEARED_LEAF 22, PICKED_UP 7, CLEARED_LEAVES 5, FELLED_TREE 4 | SLEEP 3466.0, IDLE 1857.0, OFF 1162.0, WALK 219.0, BLOCKED 26.0 | NO_PROGRESS 1 | 1 |
| 7e38477a | LUMBERJACK | 371 | 2380–193860 | 11/0/11 | FELLED_TREE 65, CLEARED_LEAF 60, PICKED_UP 34, CLEARED_LEAVES 33, CRAFTED 1, MOVED_HOME 1 | SLEEP 4431.0, WALK 2336.0, IDLE 1230.0, OFF 1226.0, WORK 257.0, BLOCKED 128.0, STRANDED 19.0 | NO_PATH 6, NO_PROGRESS 5, UNCLASSIFIED 1 | 0 |
| 235dd31e | MASON | 123 | 60220–194180 | 16/15/0 | CRAFTED 16, CLEARED_LEAF 3, CRAFT_DEPOSIT 3, CLEARED_LEAVES 2, PICKED_UP 1 | OFF 2350.0, SLEEP 2284.0, IDLE 1780.0, WALK 192.0, WAIT 88.0, WORK 39.0 | — | 1 |
| 994dec08 | MASON | 501 | 2380–171665 | 76/75/1 | CRAFTED 85, CRAFT_DEPOSIT 10, PICKED_UP 10, CLEARED_LEAF 9, CLEARED_LEAVES 5, UPKEEP 3 | SLEEP 3343.0, IDLE 2824.0, OFF 1622.0, WALK 341.0, WAIT 293.0, WORK 89.0 | UNCLASSIFIED 1 | 0 |
| 2926f4b1 | MINER | 5762 | 1099–194204 | 4/3/0 | MINED 5572, SHORED 84, PICKED_UP 5, CLEARED_LEAF 3, CLEARED_LEAVES 2, MOVED_HOME 1 | SLEEP 4389.0, WORK 2839.0, OFF 1777.0, WALK 556.0, BLOCKED 44.0, WAIT 9.0, IDLE 7.0 | — | 1 |
| 567d2588 | SHEPHERD | 254 | 1420–192080 | 25/7/17 | SHEARED 17, CLEARED_LEAF 16, PICKED_UP 12, CRAFTED 9, CLEARED_LEAVES 8, CRAFT_DEPOSIT 7 | OFF 3439.0, SLEEP 2222.0, BLOCKED 1846.0, WALK 1381.0, IDLE 534.0, WAIT 85.0, STRANDED 31.0 | UNCLASSIFIED 17, NO_PATH 14, NO_PROGRESS 1 | 1 |
| 3c58755c | SMELTER | 655 | 2380–193857 | 95/93/2 | SMELTED 99, CRAFTED 83, SMELTED_STOCK 16, CRAFT_DEPOSIT 16, CLEARED_LEAF 13, PICKED_UP 10 | SLEEP 3652.0, IDLE 3497.0, OFF 2020.0, WALK 170.0, WORK 119.0, WAIT 81.0 | NO_RESOURCE 1, UNCLASSIFIED 1 | 0 |

### Produção, bloqueios e abastecimento

| Ofício | Códigos de ação mais frequentes | Recusas/solturas principais |
| --- | --- | --- |
| BUILDER | UNCLASSIFIED 113, NO_RESOURCE 2 | SET_ASIDE: the builder walked N ticks without reaching it 107, TASK_RELEASED: worker made no useful progress 5, SET_ASIDE: no material 2 |
| CARPENTER | NO_PATH 1, UNCLASSIFIED 1 | STRANDED: fenced in 1, TASK_RELEASED: worker stranded 1 |
| FARMER | UNCLASSIFIED 37, NO_PATH 37, NO_PROGRESS 10 | TASK_RELEASED: could not reach the crop 37, GAVE_UP: stationary; farmer at N, N, N 23, GAVE_UP: approach timeout; farmer at N, N, N 14 |
| GROUNDSKEEPER | NO_PATH 28, PROTECTED_BLOCK 17, RESOURCE_INACCESSIBLE 12, UNCLASSIFIED 1 | STRANDED: fenced in 28, SET_ASIDE: terrain changed or protected 17, SET_ASIDE: path unreachable 12 |
| LUMBERJACK | NO_PATH 6, NO_PROGRESS 6, UNCLASSIFIED 1 | TASK_RELEASED: got no closer to the tree for N work ticks 6, TASK_RELEASED: has not moved a block in N work ticks 5, STRANDED: frozen twice on the same spot 1 |
| MASON | UNCLASSIFIED 1 | — |
| MINER | — | — |
| SHEPHERD | UNCLASSIFIED 17, NO_PATH 14, NO_PROGRESS 1 | TASK_RELEASED: could not reach the sheep 12, GAVE_UP: approach timeout; shepherd at N, N, N 8, GAVE_UP: stationary; shepherd at N, N, N 4 |
| SMELTER | NO_RESOURCE 1, UNCLASSIFIED 1 | TASK_RELEASED: nothing in the whole radius 1, TASK_RELEASED: none of N colony chests had minecraft:deepslate_iron_ore or minecraft:iron_ore or minecraf 1 |

| Ação | Principais registros ou quantidade registrada por item |
| --- | --- |
| MINED | coal 4376, raw_iron 830, cobblestone 463, shell_ore 172 |
| HARVESTED | crop 4046 |
| SHEARED | white_wool 27, gray_wool 1, light_gray_wool 1 |
| CRAFTED | smithing_table 148, oak_planks 105, sand 88, flower_pot 59, blast_furnace 56, spruce_slab 51, chest 44, stonecutter 21, cobblestone_wall 18, cobblestone_stairs 16, spruce_stairs 14, torch 13, furnace 13, spruce_planks 12 |
| SMELTED | stone 48, smooth_stone 36, glass 14, iron_ingot 1 |
| CRAFT_DEPOSIT | spruce_slab 372, spruce_fence 72, torch 56, chest 38, spruce_trapdoor 32, glass_pane 32, smooth_stone_slab 24, spruce_door 18, furnace 13, cobblestone_slab 12, stone_bricks 12, ladder 12, barrel 12, spruce_wood 12 |
| PAVED | dirt_path 176 |
| SET_ASIDE | cobblestone 79, path_column 30, spruce_log 8, spruce_planks 7, dirt 4, grass_block 3, spruce_fence 3, fern 3, smithing_table 1, white_bed 1 |
| PLACED | spruce_log 496, cobblestone 460, spruce_planks 301, spruce_slab 199, spruce_fence 52, spruce_trapdoor 26, dirt 20, chest 15, glass_pane 14, wall_torch 14, torch 12, spruce_door 12, white_bed 9, cobblestone_wall 7 |

| Motivo de suprimento excepcional | Item | Registros | Soma de unidades registradas |
| --- | --- | --- | --- |
| STALLED | smithing_table | 1 | 1 |

A soma de unidades por registro pode incluir repetição do mesmo pedido.

**Peças inacessíveis**. 1 registros, 0 com placed=true. minecraft:cobblestone 1.

**Auditorias periódicas**. 8 microauditorias, 1 ocorrências em problems, 3 peças já presentes encontradas entre pendências.

**Lotes**. TOO_CLOSE 2678, NOT_NATURAL_GROUND 2011, NO_GROUND 1900, OFF_ROAD_LEVEL 1636, ROAD 900, OCCUPIED 334, PROTECTED 114, ACCEPTED 50, BED 4. Até 32 blocos do centro: NOT_NATURAL_GROUND 1493, NO_GROUND 1272, OFF_ROAD_LEVEL 1043, ROAD 699, TOO_CLOSE 363, PROTECTED 82, OCCUPIED 12, BED 4, ACCEPTED 2. Uma busca pode testar muitos candidatos para uma construção.

**Quem alterou blocos no diário**. mod:entorno_obra 11434, mod:obra 2263, mod:nivelamento 1871, mod:mina 909, mod:solo_do_bioma 224, mod:calcada 176, player 117, mod:capim_curral 38, mod:limpeza 27, mod:mod?outro 22, mod:degrau_de_fuga 20, mod:porta 17, mod:vao_casas 8, mod:plano_alturas 8, mod:piso_mina 1, mod:mod?natural 1.

**Eventos persistidos**. teleport 33, build_planned 15, build_finished 14, box_grew 11, beds 10, mine_level 1.

## Savana (8b3775e9)

Retrato snapshot-20261213-143321.txt. Diário villagecolony-actions-20261213-132408.jsonl. Lotes e blocos usam o mesmo sufixo. Expediente do retrato com 33 janelas VC_TIME v2. O log compartilhado contém 324 linhas que mencionam o ID.

Aldeões 12 a 19, empregos 14, camas 24, obras 20 e baús 36 com 31% no retrato final.

### Tempo por profissão

| Ofício | s | Trabalho % | Ida % | Logística % | Bloq. % | Ócio % | Falha nav. % | Falha comp. % | Sem demanda % | R51 % | Travamento % | Parado amplo % | Trabalho/demanda % | Ida/demanda % |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| BUILDER | 5434 | 37.7 | 11.5 | 0.0 | 1.4 | 49.4 | 0.0 | 0.0 | 0.0 | 50.8 | 1.4 | 50.8 | 37.7 | 11.5 |
| CARPENTER | 8505 | 10.7 | 9.2 | 0.0 | 0.0 | 69.1 | 0.0 | 0.0 | 10.9 | 77.6 | 0.0 | 80.0 | 12.0 | 10.4 |
| FARMER | 8507 | 16.4 | 75.0 | 0.0 | 0.0 | 6.6 | 2.0 | 0.0 | 0.0 | 8.6 | 2.0 | 8.6 | 16.4 | 75.0 |
| GROUNDSKEEPER | 9001 | 5.2 | 52.0 | 0.0 | 0.0 | 41.6 | 1.1 | 0.0 | 0.1 | 42.7 | 1.1 | 42.8 | 5.2 | 52.1 |
| LUMBERJACK | 6507 | 8.5 | 74.4 | 0.0 | 0.0 | 17.1 | 0.0 | 0.0 | 0.0 | 17.1 | 0.0 | 17.1 | 8.5 | 74.4 |
| MASON | 5436 | 5.1 | 0.0 | 0.0 | 0.0 | 69.3 | 0.1 | 0.0 | 25.5 | 93.2 | 0.1 | 94.9 | 6.8 | 0.0 |
| MINER | 7732 | 6.8 | 38.5 | 0.0 | 0.0 | 43.8 | 10.9 | 0.0 | 0.0 | 54.7 | 10.9 | 54.7 | 6.8 | 38.5 |
| SHEPHERD | 5432 | 13.6 | 49.5 | 0.0 | 0.0 | 35.3 | 1.1 | 0.0 | 0.3 | 36.6 | 1.2 | 36.8 | 13.7 | 49.7 |
| SMELTER | 5436 | 8.7 | 0.0 | 0.0 | 0.1 | 67.6 | 0.1 | 0.0 | 23.7 | 88.7 | 0.1 | 91.3 | 11.3 | 0.0 |

Ida é deslocamento profissional. Regra 51 usa expediente com demanda. Travamento soma bloqueio produtivo e falhas sobre o expediente total. Parado amplo inclui o tempo sem demanda. A espera discriminada no VC_TIME_WAIT pode se sobrepor às categorias de duração.

### Aldeões no diário de ações

A coluna de segundos soma transições com duração registrada a 20 tiques/s. Pode incluir OFF, captar tempo fora do expediente e deixar o estado final aberto. A ordem das tarefas é pegas, concluídas e soltas. Ações são os seis eventos de progresso mais frequentes.

| Aldeão | Ofício | Linhas | Tiques | Tarefas | Progresso | Estados registrados (s) | Códigos frequentes | Em aberto |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| f67e352b | BUILDER | 3532 | 2780–246245 | 47/42/4 | PLACED 2060, PICKED_UP 13 | SLEEP 4048.0, OFF 2782.0, WORK 2041.0, BLOCKED 1327.0, IDLE 1158.0, WALK 746.0, WAIT 74.0 | UNCLASSIFIED 828, NO_RESOURCE 269 | 1 |
| 488c0c00 | CARPENTER | 512 | 39340–246100 | 55/54/0 | CRAFT_DEPOSIT 106, CRAFTED 59, PICKED_UP 6, UPKEEP 1 | SLEEP 3497.0, OFF 2993.0, IDLE 2980.0, WAIT 552.0, WALK 310.0, WORK 177.0 | — | 1 |
| 59b0b425 | CARPENTER | 1338 | 2780–246245 | 132/131/0 | CRAFT_DEPOSIT 266, CRAFTED 136, PICKED_UP 17, CLEARED_LEAF 1 | SLEEP 5455.0, IDLE 2249.0, WALK 2093.0, OFF 1369.0, WORK 612.0, WAIT 450.0 | — | 1 |
| 65fc24fb | FARMER | 1020 | 12140–246246 | 1/0/0 | HARVESTED 735, BONE_MEAL 210, PICKED_UP 11 | SLEEP 5421.0, WALK 2654.0, IDLE 2000.0, OFF 1748.0, WORK 355.0 | — | 1 |
| d649ba94 | FARMER | 1161 | 2780–246248 | 39/10/17 | HARVESTED 549, BONE_MEAL 298, PICKED_UP 37, CRAFTED 8, UNSTRANDED 2, MOVED_HOME 1 | WALK 4312.0, OFF 3449.0, SLEEP 3387.0, WORK 335.0, BLOCKED 279.0, IDLE 211.0, STRANDED 166.0 | UNCLASSIFIED 17, NO_PATH 17, NO_PROGRESS 6 | 1 |
| 4546807d | GROUNDSKEEPER | 270 | 4340–246100 | 0/0/0 | LEVELLED 169, PICKED_UP 18, UNSTRANDED 14, CLEARED_LEAVES 2 | SLEEP 4783.0, WORK 2656.0, OFF 2384.0, IDLE 2378.0 | NO_PATH 14 | 0 |
| d0c3c294 | GROUNDSKEEPER | 433 | 2700–246180 | 0/0/0 | LEVELLED 300, UNSTRANDED 18, PICKED_UP 17, CLEARED_LEAVES 4, LEAPT 3, CLEARED_LEAF 2 | SLEEP 5278.0, WORK 4429.0, OFF 1524.0, IDLE 987.0, STRANDED 12.0 | NO_PATH 18 | 0 |
| 93c166d3 | LUMBERJACK | 410 | 2780–246240 | 12/0/11 | FELLED_TREE 116, PICKED_UP 65, CLEARED_LEAVES 46, CLEARED_LEAF 29, MOVED_HOME 1, CRAFTED 1 | SLEEP 4733.0, WALK 4412.0, OFF 2074.0, IDLE 767.0, WORK 135.0, BLOCKED 112.0 | NO_PATH 10, NO_PROGRESS 1 | 1 |
| f64941e1 | LUMBERJACK | 90 | 181040–245680 | 2/0/2 | FELLED_TREE 23, PICKED_UP 23, CLEARED_LEAVES 6, CLEARED_LEAF 4, MOVED_HOME 2 | OFF 1318.0, SLEEP 952.0, WALK 863.0, IDLE 147.0, WORK 27.0 | NO_PATH 2 | 0 |
| c7ac2851 | MASON | 747 | 2780–246065 | 112/112/0 | CRAFTED 124, CRAFT_DEPOSIT 19, PICKED_UP 4, UNSTRANDED 1 | SLEEP 4806.0, IDLE 3655.0, OFF 2019.0, WALK 910.0, WAIT 496.0, WORK 231.0 | NO_PATH 1 | 0 |
| 36a1fa2f | MINER | 258 | 84340–246160 | 10/0/9 | MINED 103, SKIPPED 42, UNSTRANDED 6 | SLEEP 3362.0, OFF 2908.0, WALK 1296.0, IDLE 1064.0, STRANDED 431.0, WAIT 104.0, WORK 100.0, BLOCKED 66.0 | RESOURCE_INACCESSIBLE 45, NO_PATH 11, NO_PROGRESS 9 | 1 |
| 40d29e34 | MINER | 209 | 205245–235882 | 3/0/3 | MINED 89, SKIPPED 35, LEAPT 6, LET_DOWN 2, PICKED_UP 2, UNSTRANDED 1 | OFF 1959.0, WALK 228.0, IDLE 150.0, WAIT 95.0, WORK 91.0, SLEEP 72.0, STRANDED 46.0, BLOCKED 29.0 | SITE_BLOCKED 39, RESOURCE_INACCESSIBLE 28, NO_PATH 11 | 0 |
| 6bf35db6 | MINER | 682 | 2780–176743 | 15/1/14 | MINED 530, UNSTRANDED 4, SHORED 1 | OFF 4385.0, WALK 1391.0, SLEEP 1080.0, IDLE 924.0, STRANDED 370.0, WORK 297.0, BLOCKED 182.0, WAIT 70.0 | NO_PATH 21, NO_PROGRESS 15, SITE_BLOCKED 3 | 0 |
| db95d588 | MINER | 110 | 37640–246000 | 5/0/4 | MINED 10, CLEARED_LEAF 3, PICKED_UP 3 | SLEEP 4597.0, IDLE 3441.0, OFF 1878.0, WALK 461.0, WAIT 86.0, BLOCKED 53.0, WORK 7.0 | SITE_BLOCKED 30, NO_PATH 6, UNCLASSIFIED 2 | 1 |
| d0c80c3d | SHEPHERD | 604 | 2780–243960 | 22/11/10 | SHEARED 143, CRAFTED 61, PICKED_UP 41, CRAFT_DEPOSIT 37, UNSTRANDED 22, BUTCHERED 7 | SLEEP 4648.0, WALK 3572.0, OFF 2171.0, IDLE 894.0, BLOCKED 494.0, WAIT 285.0, WORK 37.0, STRANDED 18.0 | NO_PATH 25, UNCLASSIFIED 10 | 1 |
| c1671240 | SMELTER | 793 | 2780–246065 | 113/104/9 | SMELTED 101, CRAFTED 88, SMELTED_STOCK 69, CRAFT_DEPOSIT 9, CLEARED_LEAF 9, PICKED_UP 5 | SLEEP 5266.0, IDLE 4447.0, OFF 1557.0, WALK 573.0, WAIT 178.0, WORK 96.0 | NO_RESOURCE 5, UNCLASSIFIED 4, NO_PATH 1 | 0 |

### Produção, bloqueios e abastecimento

| Ofício | Códigos de ação mais frequentes | Recusas/solturas principais |
| --- | --- | --- |
| BUILDER | UNCLASSIFIED 828, NO_RESOURCE 269 | SET_ASIDE: no place to stand within reach can be walked to 741, SET_ASIDE: no material 269, SET_ASIDE: the builder walked N ticks without reaching it 82 |
| CARPENTER | — | — |
| FARMER | UNCLASSIFIED 17, NO_PATH 17, NO_PROGRESS 6 | GAVE_UP: stationary; farmer at N, N, N 17, TASK_RELEASED: could not reach the crop 17, TASK_CANCELLED: replaced by a queued farm request 7 |
| GROUNDSKEEPER | NO_PATH 32 | STRANDED: fenced in 32 |
| LUMBERJACK | NO_PATH 12, NO_PROGRESS 1 | TASK_RELEASED: got no closer to the tree for N work ticks 12, TASK_RELEASED: has not moved a block in N work ticks 1 |
| MASON | NO_PATH 1 | STRANDED: fenced in 1 |
| MINER | RESOURCE_INACCESSIBLE 73, SITE_BLOCKED 72, NO_PATH 49, NO_PROGRESS 27, UNCLASSIFIED 9 | TARGET_REJECTED: NO_STANDING_POSITION 72, GAVE_UP: it got no closer than N blocks in N ticks of work time 14, TASK_RELEASED: it got no closer than N blocks in N ticks of work time 14 |
| SHEPHERD | NO_PATH 25, UNCLASSIFIED 10 | STRANDED: fenced in 22, TASK_RELEASED: worker made no useful progress 5, GAVE_UP: approach timeout; shepherd at N, N, N 3 |
| SMELTER | NO_RESOURCE 5, UNCLASSIFIED 4, NO_PATH 1 | TASK_RELEASED: nothing in the whole radius 5, TASK_RELEASED: none of N colony chests had minecraft:sandstone to smelt — the order waits for it, the sme 2, STRANDED: fenced in 1 |

| Ação | Principais registros ou quantidade registrada por item |
| --- | --- |
| MINED | cobblestone 388, coal 294, raw_iron 73 |
| HARVESTED | crop 3480 |
| SHEARED | white_wool 164, light_gray_wool 81, black_wool 31, gray_wool 14, brown_wool 11 |
| CLEARED_STRAY | block 6 |
| CRAFTED | acacia_stairs 210, cobblestone 164, sand 157, blast_furnace 81, flower_pot 74, chest 61, acacia_slab 53, acacia_fence 44, oak_slab 42, oak_planks 37, oak_stairs 24, torch 17, cobblestone_stairs 12, cobblestone_wall 12 |
| SMELTED | stone 56, smooth_stone 24, smooth_sandstone 9, glass 8, charcoal 4 |
| CRAFT_DEPOSIT | acacia_planks 504, acacia_stairs 348, acacia_slab 300, acacia_fence 84, torch 52, stone_bricks 52, chest 32, white_banner 28, cobblestone_slab 18, smooth_stone_slab 18, acacia_door 18, acacia_wood 18, glass_pane 16, barrel 12 |
| SET_ASIDE | dirt 207, acacia_log 201, acacia_stairs 141, acacia_planks 117, acacia_wood 107, cobblestone 90, acacia_fence 61, acacia_slab 60, water 50, short_grass 20, mine_access 9, dirt_path 9, barrel 9, wall_torch 9 |
| PLACED | acacia_planks 504, acacia_log 407, acacia_stairs 292, acacia_slab 264, cobblestone 200, acacia_fence 106, acacia_wood 88, stone_bricks 36, white_wall_banner 33, dirt 24, wall_torch 21, acacia_door 18, chest 17, glass_pane 15 |

| Motivo de suprimento excepcional | Item | Registros | Soma de unidades registradas |
| --- | --- | --- | --- |
| NO_TASK | acacia_wood | 12 | 134 |
| NO_TASK | acacia_log | 6 | 123 |
| STALLED | cobblestone | 2 | 61 |

A soma de unidades por registro pode incluir repetição do mesmo pedido.

**Peças inacessíveis**. 247 registros, 103 com placed=true. minecraft:dirt 63, minecraft:acacia_stairs 45, minecraft:acacia_planks 31, minecraft:acacia_log 27, minecraft:acacia_fence 20, minecraft:acacia_slab 20, minecraft:water 15, minecraft:acacia_wood 12, minecraft:short_grass 6, minecraft:barrel 3, minecraft:wall_torch 3, minecraft:glass_pane 1.

**Auditorias periódicas**. 10 microauditorias, 2 ocorrências em problems, 12 peças já presentes encontradas entre pendências.

**Lotes**. TOO_CLOSE 39047, ROAD 18451, NOT_NATURAL_GROUND 14350, PROTECTED 2908, OCCUPIED 2511, OFF_ROAD_LEVEL 935, NO_GROUND 98, ACCEPTED 55. Até 32 blocos do centro: TOO_CLOSE 22334, NOT_NATURAL_GROUND 10060, ROAD 9866, PROTECTED 2490, OCCUPIED 1216, OFF_ROAD_LEVEL 166, NO_GROUND 64, ACCEPTED 8. Uma busca pode testar muitos candidatos para uma construção.

**Quem alterou blocos no diário**. mod:obra 2662, player 1678, mod:entorno_obra 887, mod:plano_alturas 883, mod:solo_do_bioma 384, mod:piso_mina 199, mod:degrau_de_fuga 120, mod:nivelamento 98, mod:capim_curral 60, mod:limpeza 21, mod:mundo 21, mod:vao_casas 10, mod:porta 7, mod:mod?outro 2, mod:mod?natural 1.

**Eventos persistidos**. build_planned 18, build_finished 17, teleport 14, beds 10, box_grew 8, mine_level 3.

## Deserto (2401f961)

Retrato snapshot-20261213-143736.txt. Diário villagecolony-actions-20261213-132707.jsonl. Lotes e blocos usam o mesmo sufixo. Expediente do retrato com 33 janelas VC_TIME v2. O log compartilhado contém 11467 linhas que mencionam o ID.

Aldeões 11 a 25, empregos 19, camas 26, obras 23 e baús 37 com 45% no retrato final.

### Tempo por profissão

| Ofício | s | Trabalho % | Ida % | Logística % | Bloq. % | Ócio % | Falha nav. % | Falha comp. % | Sem demanda % | R51 % | Travamento % | Parado amplo % | Trabalho/demanda % | Ida/demanda % |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| BUILDER | 5405 | 42.6 | 15.0 | 0.0 | 0.1 | 42.1 | 0.0 | 0.1 | 0.0 | 42.4 | 0.2 | 42.4 | 42.6 | 15.0 |
| CARPENTER | 7467 | 13.9 | 0.4 | 0.0 | 0.0 | 57.4 | 0.0 | 0.0 | 28.4 | 80.1 | 0.0 | 85.8 | 19.4 | 0.5 |
| FARMER | 8088 | 36.1 | 61.3 | 0.0 | 0.0 | 2.5 | 0.0 | 0.0 | 0.0 | 2.5 | 0.0 | 2.5 | 36.1 | 61.3 |
| GROUNDSKEEPER | 9088 | 2.6 | 74.8 | 0.0 | 0.0 | 22.2 | 0.0 | 0.1 | 0.3 | 22.3 | 0.1 | 22.6 | 2.6 | 75.1 |
| LUMBERJACK | 8086 | 8.5 | 66.1 | 0.0 | 0.0 | 25.4 | 0.0 | 0.0 | 0.0 | 25.4 | 0.0 | 25.4 | 8.5 | 66.1 |
| MASON | 9225 | 6.5 | 0.0 | 0.0 | 0.0 | 79.8 | 0.0 | 0.0 | 13.8 | 92.5 | 0.0 | 93.5 | 7.5 | 0.0 |
| MINER | 4905 | 62.0 | 16.4 | 0.0 | 0.0 | 21.2 | 0.5 | 0.0 | 0.0 | 21.6 | 0.5 | 21.6 | 62.0 | 16.4 |
| SHEPHERD | 6582 | 19.8 | 15.5 | 0.0 | 0.0 | 61.7 | 0.6 | 0.0 | 2.5 | 63.8 | 0.6 | 64.7 | 20.3 | 15.9 |
| SMELTER | 9679 | 11.7 | 0.0 | 0.0 | 0.3 | 54.7 | 0.0 | 0.0 | 33.2 | 82.5 | 0.4 | 88.3 | 17.5 | 0.0 |

Ida é deslocamento profissional. Regra 51 usa expediente com demanda. Travamento soma bloqueio produtivo e falhas sobre o expediente total. Parado amplo inclui o tempo sem demanda. A espera discriminada no VC_TIME_WAIT pode se sobrepor às categorias de duração.

### Aldeões no diário de ações

A coluna de segundos soma transições com duração registrada a 20 tiques/s. Pode incluir OFF, captar tempo fora do expediente e deixar o estado final aberto. A ordem das tarefas é pegas, concluídas e soltas. Ações são os seis eventos de progresso mais frequentes.

| Aldeão | Ofício | Linhas | Tiques | Tarefas | Progresso | Estados registrados (s) | Códigos frequentes | Em aberto |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 141159ff | BUILDER | 2781 | 5640–247000 | 37/30/6 | PLACED 2321, PICKED_UP 15 | SLEEP 5483.0, WORK 2180.0, BLOCKED 1549.0, OFF 1252.0, WALK 987.0, IDLE 671.0, WAIT 6.0 | NO_RESOURCE 78, UNCLASSIFIED 58 | 1 |
| 06fd7759 | CARPENTER | 84 | 180320–246660 | 4/4/0 | CRAFT_DEPOSIT 16, CRAFTED 4 | SLEEP 1412.0, IDLE 1040.0, OFF 753.0, WORK 81.0, WALK 39.0, WAIT 6.0 | — | 0 |
| 10ed39c1 | CARPENTER | 90 | 181120–246660 | 5/5/0 | CRAFT_DEPOSIT 8, CRAFTED 6 | SLEEP 1123.0, OFF 1072.0, IDLE 1007.0, WAIT 86.0, WORK 73.0 | — | 0 |
| 3a675733 | CARPENTER | 1207 | 5640–246740 | 132/130/1 | CRAFT_DEPOSIT 215, CRAFTED 136, PICKED_UP 9, CLEARED_LEAF 1, UPKEEP 1 | SLEEP 5468.0, IDLE 1793.0, WALK 1762.0, OFF 1279.0, WAIT 1011.0, WORK 802.0 | UNCLASSIFIED 1 | 1 |
| ab7e68e7 | FARMER | 2435 | 5640–246587 | 5/0/2 | BONE_MEAL 1621, HARVESTED 608, PICKED_UP 3, CRAFTED 3, MOVED_HOME 1 | OFF 3756.0, WALK 3551.0, SLEEP 2978.0, WORK 1622.0, BLOCKED 53.0, IDLE 43.0 | UNCLASSIFIED 2, NO_PATH 2 | 1 |
| c11e8ed3 | FARMER | 1918 | 6320–245798 | 3/0/1 | BONE_MEAL 1013, HARVESTED 816, HAULED 5, PICKED_UP 2, CRAFTED 1 | SLEEP 4667.0, IDLE 2430.0, OFF 2364.0, WALK 1348.0, WORK 1224.0, BLOCKED 32.0 | UNCLASSIFIED 1, NO_PATH 1 | 1 |
| 0695b8b9 | GROUNDSKEEPER | 191 | 5640–233420 | 0/0/0 | LEVELLED 68, PAVED 52, PICKED_UP 1 | SLEEP 5372.0, IDLE 3038.0, WORK 1632.0, OFF 1356.0, WALK 51.0 | RESOURCE_INACCESSIBLE 5 | 0 |
| 843555d9 | GROUNDSKEEPER | 359 | 12420–246780 | 0/0/0 | PAVED 218, LEVELLED 12, HAULED 10, PICKED_UP 7 | SLEEP 5524.0, IDLE 3613.0, OFF 1507.0, WALK 786.0, WORK 641.0, BLOCKED 46.0 | RESOURCE_INACCESSIBLE 12, PROTECTED_BLOCK 4 | 0 |
| 0bd28331 | LUMBERJACK | 326 | 60860–246800 | 5/0/5 | PICKED_UP 118, FELLED_TREE 71, CLEARED_LEAVES 34, CLEARED_LEAF 21 | SLEEP 4344.0, WALK 2070.0, IDLE 1451.0, OFF 1323.0, WORK 95.0, BLOCKED 51.0 | NO_PATH 5 | 0 |
| e5f14359 | LUMBERJACK | 499 | 5640–246693 | 11/0/10 | PICKED_UP 151, FELLED_TREE 92, CLEARED_LEAVES 51, CLEARED_LEAF 41, MOVED_HOME 1 | SLEEP 5037.0, WALK 3787.0, OFF 1692.0, IDLE 1330.0, BLOCKED 122.0, WORK 84.0 | NO_PATH 9, NO_PROGRESS 1 | 1 |
| 7345deb1 | MASON | 360 | 109140–242455 | 48/48/0 | CRAFT_DEPOSIT 57, CRAFTED 48 | SLEEP 3158.0, IDLE 1673.0, OFF 1155.0, WALK 464.0, WAIT 190.0, WORK 52.0 | — | 0 |
| 91f91d22 | MASON | 183 | 156300–242455 | 25/25/0 | CRAFTED 25, CRAFT_DEPOSIT 16, PICKED_UP 4 | SLEEP 1994.0, IDLE 1048.0, OFF 906.0, WALK 221.0, WAIT 93.0, WORK 30.0 | — | 0 |
| e0bca55f | MASON | 1158 | 5640–242455 | 138/138/0 | CRAFT_DEPOSIT 266, CRAFTED 154, PICKED_UP 10 | SLEEP 5478.0, IDLE 2139.0, WALK 1926.0, OFF 1286.0, WAIT 740.0, WORK 276.0 | — | 0 |
| a74fe17a | MINER | 5673 | 5640–245720 | 8/0/8 | MINED 5484, SHORED 46, SKIPPED 4, PICKED_UP 3, UNSTRANDED 1 | SLEEP 5166.0, WORK 3071.0, OFF 2069.0, WALK 783.0, IDLE 637.0, BLOCKED 316.0, STRANDED 22.0 | NO_PATH 18, NO_PROGRESS 1, UNCLASSIFIED 1 | 0 |
| 32ed777c | SHEPHERD | 301 | 5640–246880 | 21/6/14 | CRAFTED 39, SHEARED 22, PICKED_UP 17, UNSTRANDED 14, CRAFT_DEPOSIT 5, BUTCHERED 5 | OFF 4447.0, WALK 2872.0, SLEEP 2283.0, BLOCKED 1965.0, IDLE 521.0, WAIT 38.0 | NO_PATH 16, UNCLASSIFIED 11, NO_RESOURCE 3 | 0 |
| c6410734 | SHEPHERD | 71 | 182800–243900 | 2/0/2 | SHEARED 11, CRAFTED 11, PICKED_UP 3, FED 1 | SLEEP 1281.0, OFF 884.0, WALK 391.0, BLOCKED 252.0, IDLE 134.0, WAIT 132.0 | NO_RESOURCE 1, UNCLASSIFIED 1 | 0 |
| 0febfe18 | SMELTER | 523 | 84960–245440 | 50/44/6 | SMELTED 242, SMELTED_STOCK 40, CRAFTED 19, PICKED_UP 7, CRAFT_DEPOSIT 5 | SLEEP 3755.0, IDLE 2666.0, OFF 1214.0, WORK 209.0, WALK 85.0, WAIT 8.0 | UNCLASSIFIED 6 | 0 |
| 3d150dea | SMELTER | 274 | 62640–245440 | 27/22/5 | SMELTED 122, SMELTED_STOCK 33, CRAFT_DEPOSIT 3, CRAFTED 3, PICKED_UP 3, UNSTRANDED 1 | SLEEP 4216.0, IDLE 3368.0, OFF 1484.0, WORK 70.0, WALK 23.0, WAIT 6.0 | UNCLASSIFIED 5, NO_PATH 1 | 0 |
| 6f9a85ac | SMELTER | 1459 | 5640–246940 | 137/126/10 | SMELTED 499, CRAFTED 98, SMELTED_STOCK 96, CRAFT_DEPOSIT 91, PICKED_UP 7 | SLEEP 5488.0, IDLE 3496.0, OFF 1277.0, WALK 922.0, WORK 556.0, WAIT 386.0 | UNCLASSIFIED 10 | 1 |

### Produção, bloqueios e abastecimento

| Ofício | Códigos de ação mais frequentes | Recusas/solturas principais |
| --- | --- | --- |
| BUILDER | NO_RESOURCE 78, UNCLASSIFIED 58 | SET_ASIDE: no material 78, SET_ASIDE: the builder walked N ticks without reaching it 49, TASK_RELEASED: worker made no useful progress 6 |
| CARPENTER | UNCLASSIFIED 1 | TASK_RELEASED: worker made no useful progress 1 |
| FARMER | UNCLASSIFIED 3, NO_PATH 3 | TASK_RELEASED: could not reach the crop 3, TASK_CANCELLED: replaced by a queued farm request 3, GAVE_UP: approach timeout; farmer at N, N, N 2 |
| GROUNDSKEEPER | RESOURCE_INACCESSIBLE 17, PROTECTED_BLOCK 4 | SET_ASIDE: path unreachable 17, SET_ASIDE: terrain changed or protected 4 |
| LUMBERJACK | NO_PATH 14, NO_PROGRESS 1 | TASK_RELEASED: got no closer to the tree for N work ticks 14, TASK_RELEASED: has not moved a block in N work ticks 1 |
| MASON | — | — |
| MINER | NO_PATH 18, NO_PROGRESS 1, UNCLASSIFIED 1 | GAVE_UP: it got no closer than N blocks in N ticks of work time 7, TASK_RELEASED: it got no closer than N blocks in N ticks of work time 7, STRANDED: frozen twice on the same spot 1 |
| SHEPHERD | NO_PATH 16, UNCLASSIFIED 12, NO_RESOURCE 4 | STRANDED: fenced in 14, TASK_RELEASED: worker made no useful progress 9, TASK_RELEASED: no sheep with wool within the radius 4 |
| SMELTER | UNCLASSIFIED 21, NO_PATH 1 | TASK_RELEASED: no free raw for the furnace — its supply order is open 21, STRANDED: fenced in 1 |

| Ação | Principais registros ou quantidade registrada por item |
| --- | --- |
| MINED | sandstone 3824, coal 1742, shell_ore 246 |
| HARVESTED | crop 3924 |
| SHEARED | white_wool 65, black_wool 1 |
| CRAFTED | oak_planks 260, smithing_table 78, cut_sandstone 71, flower_pot 66, smooth_sandstone_stairs 59, blast_furnace 58, torch 57, chest 57, sandstone 56, sandstone_slab 42, oak_fence 36, oak_slab 33, furnace 29, smooth_sandstone_slab 23 |
| SMELTED | smooth_sandstone 826, stone 27, charcoal 10 |
| CRAFT_DEPOSIT | cut_sandstone 292, sandstone_slab 258, smooth_sandstone_slab 204, oak_fence 180, stone_bricks 96, sandstone 84, smooth_sandstone_stairs 56, torch 52, wheat 45, chest 42, sandstone_wall 36, smooth_stone_slab 36, furnace 29, oak_slab 18 |
| PAVED | sand_path 270 |
| SET_ASIDE | oak_log 62, smooth_sandstone 25, sandstone 23, path_column 21, grass_block 11, cut_sandstone 3, smooth_sandstone_stairs 2, smithing_table 1, sea_pickle 1, potted_cactus 1, cartography_table 1 |
| PLACED | smooth_sandstone 581, sandstone 519, cut_sandstone 300, sandstone_slab 211, oak_log 180, smooth_sandstone_slab 165, oak_fence 104, stone_bricks 62, smooth_sandstone_stairs 41, wall_torch 25, sandstone_wall 24, chest 17, torch 12, jungle_button 12 |

| Motivo de suprimento excepcional | Item | Registros | Soma de unidades registradas |
| --- | --- | --- | --- |
| NO_ROUTE | oak_log | 3 | 98 |
| NO_ROUTE | torch | 1 | 1 |
| NOT_FOUND | white_wool | 1 | 47 |
| NO_ROUTE | smithing_table | 1 | 1 |
| STALLED | smooth_sandstone | 1 | 26 |
| NO_ROUTE | sea_pickle | 1 | 1 |
| NO_TASK | smooth_sandstone | 1 | 7 |
| NO_ROUTE | cartography_table | 1 | 1 |

A soma de unidades por registro pode incluir repetição do mesmo pedido.

**Peças inacessíveis**. 0 registros, 0 com placed=true. —.

**Auditorias periódicas**. 11 microauditorias, 0 ocorrências em problems, 0 peças já presentes encontradas entre pendências.

**Lotes**. TOO_CLOSE 9147, NOT_NATURAL_GROUND 2052, ROAD 1678, OFF_ROAD_LEVEL 587, NO_GROUND 247, OCCUPIED 162, ACCEPTED 44, PROTECTED 20, BED 1. Até 32 blocos do centro: TOO_CLOSE 6179, NOT_NATURAL_GROUND 1488, ROAD 1336, OFF_ROAD_LEVEL 420, NO_GROUND 161, OCCUPIED 45, PROTECTED 20, ACCEPTED 11, BED 1. Uma busca pode testar muitos candidatos para uma construção.

**Quem alterou blocos no diário**. mod:obra 3389, mod:entorno_obra 3125, mod:nivelamento 649, mod:calcada 271, player 171, mod:capim_curral 90, mod:plano_alturas 79, mod:solo_do_bioma 43, mod:limpeza 15, mod:mina 9, mod:porta 8, mod:piso_mina 1.

**Eventos persistidos**. build_planned 21, build_finished 20, teleport 19, beds 12, box_grew 8, mine_level 2.

## Nevada (9e7f1fd1)

Retrato snapshot-20261213-144121.txt. Diário villagecolony-actions-20261213-134916.jsonl. Lotes e blocos usam o mesmo sufixo. Expediente do retrato com 35 janelas VC_TIME v2. O log compartilhado contém 7623 linhas que mencionam o ID.

Aldeões 13 a 20, empregos 14, camas 30, obras 19 e baús 30 com 32% no retrato final.

### Tempo por profissão

| Ofício | s | Trabalho % | Ida % | Logística % | Bloq. % | Ócio % | Falha nav. % | Falha comp. % | Sem demanda % | R51 % | Travamento % | Parado amplo % | Trabalho/demanda % | Ida/demanda % |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| BUILDER | 5823 | 30.9 | 9.4 | 0.0 | 1.3 | 58.5 | 0.0 | 0.0 | 0.0 | 59.8 | 1.3 | 59.8 | 30.9 | 9.4 |
| CARPENTER | 5826 | 14.9 | 0.0 | 0.0 | 0.0 | 62.0 | 0.0 | 0.0 | 23.1 | 80.6 | 0.0 | 85.1 | 19.4 | 0.0 |
| FARMER | 5826 | 56.1 | 41.1 | 0.0 | 0.0 | 2.0 | 0.7 | 0.0 | 0.0 | 2.7 | 0.7 | 2.7 | 56.1 | 41.1 |
| GROUNDSKEEPER | 9727 | 1.7 | 20.9 | 0.0 | 0.0 | 76.8 | 0.0 | 0.3 | 0.3 | 77.3 | 0.3 | 77.4 | 1.7 | 21.0 |
| LUMBERJACK | 6218 | 10.4 | 55.4 | 0.0 | 0.0 | 34.2 | 0.0 | 0.0 | 0.0 | 34.2 | 0.0 | 34.2 | 10.4 | 55.4 |
| MASON | 6218 | 4.5 | 0.0 | 0.0 | 0.0 | 74.0 | 0.0 | 0.0 | 21.6 | 94.3 | 0.0 | 95.5 | 5.7 | 0.0 |
| MINER | 8483 | 2.4 | 6.2 | 0.0 | 0.0 | 79.0 | 12.2 | 0.3 | 0.0 | 91.5 | 12.5 | 91.5 | 2.4 | 6.2 |
| SHEPHERD | 5826 | 8.5 | 32.3 | 0.0 | 0.0 | 57.3 | 1.9 | 0.0 | 0.0 | 59.2 | 1.9 | 59.2 | 8.5 | 32.3 |
| SMELTER | 5824 | 7.1 | 0.0 | 0.0 | 0.3 | 83.3 | 0.1 | 0.0 | 9.3 | 92.2 | 0.4 | 92.9 | 7.8 | 0.0 |

Ida é deslocamento profissional. Regra 51 usa expediente com demanda. Travamento soma bloqueio produtivo e falhas sobre o expediente total. Parado amplo inclui o tempo sem demanda. A espera discriminada no VC_TIME_WAIT pode se sobrepor às categorias de duração.

### Aldeões no diário de ações

A coluna de segundos soma transições com duração registrada a 20 tiques/s. Pode incluir OFF, captar tempo fora do expediente e deixar o estado final aberto. A ordem das tarefas é pegas, concluídas e soltas. Ações são os seis eventos de progresso mais frequentes.

| Aldeão | Ofício | Linhas | Tiques | Tarefas | Progresso | Estados registrados (s) | Códigos frequentes | Em aberto |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| afb689d9 | BUILDER | 2362 | 1580–270820 | 37/28/9 | PLACED 1806, MOVED_HOME 2, PICKED_UP 1 | SLEEP 6096.0, BLOCKED 2367.0, WORK 1786.0, OFF 1606.0, IDLE 942.0, WALK 658.0, WAIT 67.0 | UNCLASSIFIED 202, NO_RESOURCE 69 | 0 |
| c82e696b | CARPENTER | 1086 | 1580–270660 | 137/137/0 | CRAFT_DEPOSIT 169, CRAFTED 141, PICKED_UP 12, UPKEEP 3, UNSTRANDED 1 | SLEEP 5976.0, IDLE 3085.0, OFF 1733.0, WALK 1050.0, WORK 854.0, WAIT 820.0 | NO_PATH 1 | 0 |
| 085d6007 | FARMER | 4829 | 1580–270817 | 4/0/2 | BONE_MEAL 3234, HARVESTED 1365, PICKED_UP 6, CRAFTED 4, UNSTRANDED 3, MOVED_HOME 1 | SLEEP 6447.0, WORK 3189.0, WALK 2490.0, OFF 1266.0, BLOCKED 55.0, IDLE 33.0, STRANDED 33.0 | NO_PATH 5, UNCLASSIFIED 2, NO_PROGRESS 1 | 1 |
| 06959505 | GROUNDSKEEPER | 340 | 1500–270810 | 0/0/0 | LEVELLED 75, PAVED 58, CLEARED_LEAF 4, PICKED_UP 1, MOVED_HOME 1 | SLEEP 6421.0, BLOCKED 3072.0, WORK 1600.0, OFF 1302.0, IDLE 736.0, WALK 67.0 | RESOURCE_INACCESSIBLE 132 | 0 |
| b10b5e1b | GROUNDSKEEPER | 130 | 1580–270180 | 0/0/0 | LEVELLED 52, PAVED 8, HAULED 6, PICKED_UP 1, UNSTRANDED 1 | SLEEP 5982.0, IDLE 4422.0, OFF 1714.0, WORK 1350.0, WALK 22.0 | NO_PATH 1, RESOURCE_INACCESSIBLE 1 | 0 |
| acbad65c | LUMBERJACK | 50 | 156520–270800 | 1/1/0 | PICKED_UP 14, FELLED_TREE 8, CLEARED_LEAVES 5, CLEARED_LEAF 2, UNSTRANDED 1 | SLEEP 2815.0, IDLE 1509.0, OFF 1046.0, WALK 369.0 | NO_PATH 1 | 0 |
| af4590dd | LUMBERJACK | 391 | 281–270600 | 4/2/2 | FELLED_TREE 70, PICKED_UP 70, CLEARED_LEAVES 42, CLEARED_LEAF 24, MOVED_HOME 1 | SLEEP 5956.0, WALK 3266.0, IDLE 2117.0, OFF 1737.0, WORK 435.0 | NO_PATH 2 | 0 |
| 50e97041 | MASON | 108 | 84480–269442 | 11/11/0 | CRAFTED 11, CRAFT_DEPOSIT 6, PICKED_UP 4, UNSTRANDED 3 | SLEEP 4540.0, IDLE 3070.0, OFF 1421.0, WALK 131.0, WAIT 71.0, WORK 8.0 | NO_PATH 3 | 0 |
| aad96ab8 | MASON | 891 | 1580–270280 | 132/132/0 | CRAFTED 133, CRAFT_DEPOSIT 47, PICKED_UP 9 | SLEEP 6023.0, IDLE 3888.0, OFF 1710.0, WALK 1075.0, WAIT 638.0, WORK 161.0 | — | 0 |
| 2742484a | MINER | 57 | 1580–79133 | 3/0/3 | SKIPPED 22, MINED 6, MOVED_HOME 1 | SLEEP 1141.0, IDLE 1029.0, OFF 1002.0, WAIT 687.0, WALK 40.0, BLOCKED 17.0 | NO_PATH 25, UNCLASSIFIED 2 | 0 |
| 28527e34 | MINER | 335 | 281–34377 | 4/0/4 | MINED 220, SKIPPED 69, MOVED_HOME 1, REROUTED 1 | OFF 765.0, IDLE 329.0, WALK 300.0, WAIT 176.0, WORK 102.0, BLOCKED 13.0 | NO_PATH 75, NO_PROGRESS 2, UNCLASSIFIED 1 | 0 |
| 36359993 | MINER | 140 | 36480–270600 | 9/0/8 | SKIPPED 24, MINED 10 | SLEEP 5038.0, OFF 2327.0, IDLE 2242.0, WAIT 1195.0, STRANDED 465.0, WALK 383.0, BLOCKED 104.0 | NO_PATH 31, NO_PROGRESS 14, UNCLASSIFIED 1 | 1 |
| d3b0f5ae | MINER | 449 | 36320–270600 | 10/1/8 | SKIPPED 184, MINED 140, PICKED_UP 2, MOVED_HOME 1, UNSTRANDED 1, SHORED 1 | OFF 6069.0, WAIT 1831.0, SLEEP 1802.0, IDLE 875.0, STRANDED 587.0, WALK 401.0, BLOCKED 115.0, WORK 74.0 | NO_PATH 198, NO_PROGRESS 7, RESOURCE_INACCESSIBLE 1 | 1 |
| dc72b250 | MINER | 65 | 48120–269380 | 1/0/1 | UNSTRANDED 5, PICKED_UP 1, MOVED_HOME 1 | SLEEP 5610.0, IDLE 4012.0, OFF 1691.0, WALK 201.0, WAIT 107.0, BLOCKED 12.0 | NO_PATH 5, NO_PROGRESS 3 | 0 |
| cd4cf57e | SHEPHERD | 552 | 1580–270800 | 29/7/22 | SHEARED 70, CRAFTED 42, PICKED_UP 41, UNSTRANDED 16, BUTCHERED 8, CRAFT_DEPOSIT 7 | SLEEP 4447.0, OFF 3252.0, WALK 2556.0, BLOCKED 1913.0, IDLE 664.0, WAIT 585.0, STRANDED 102.0 | NO_PATH 33, UNCLASSIFIED 22, NO_PROGRESS 2 | 0 |
| f391f555 | SMELTER | 1102 | 1580–270240 | 156/136/20 | SMELTED 275, CRAFTED 111, CRAFT_DEPOSIT 34, SMELTED_STOCK 17, PICKED_UP 6, UNSTRANDED 2 | SLEEP 6057.0, IDLE 5145.0, OFF 1685.0, WORK 293.0, WALK 242.0, WAIT 71.0 | UNCLASSIFIED 19, NO_PATH 2, NO_RESOURCE 1 | 0 |

### Produção, bloqueios e abastecimento

| Ofício | Códigos de ação mais frequentes | Recusas/solturas principais |
| --- | --- | --- |
| BUILDER | UNCLASSIFIED 202, NO_RESOURCE 69 | SET_ASIDE: the builder walked N ticks without reaching it 183, SET_ASIDE: no material 69, SET_ASIDE: no place to stand within reach can be walked to 10 |
| CARPENTER | NO_PATH 1 | STRANDED: fenced in 1 |
| FARMER | NO_PATH 5, UNCLASSIFIED 2, NO_PROGRESS 1 | STRANDED: fenced in 3, GAVE_UP: stationary; farmer at N, N, N 2, TASK_RELEASED: could not reach the crop 2 |
| GROUNDSKEEPER | RESOURCE_INACCESSIBLE 133 | SET_ASIDE: path unreachable 133 |
| LUMBERJACK | NO_PATH 2 | TASK_RELEASED: got no closer to the tree for N work ticks 2 |
| MASON | — | — |
| MINER | NO_PATH 329, NO_PROGRESS 26, UNCLASSIFIED 4, RESOURCE_INACCESSIBLE 1 | GAVE_UP: it got no closer than N blocks in N ticks of work time 8, TASK_RELEASED: it got no closer than N blocks in N ticks of work time 8, TARGET_REJECTED: NO_PATH 7 |
| SHEPHERD | NO_PATH 33, UNCLASSIFIED 22, NO_PROGRESS 2 | TASK_RELEASED: could not reach the sheep 17, STRANDED: fenced in 16, GAVE_UP: stationary; shepherd at N, N, N 9 |
| SMELTER | UNCLASSIFIED 19, NO_PATH 2, NO_RESOURCE 1 | TASK_RELEASED: none of N colony chests had minecraft:cobblestone to smelt — the order waits for it, the s 19, STRANDED: fenced in 2, TASK_RELEASED: nothing in the whole radius 1 |

| Ação | Principais registros ou quantidade registrada por item |
| --- | --- |
| MINED | cobblestone 244, coal 115, raw_iron 14, shell_ore 3 |
| HARVESTED | crop 3705 |
| SHEARED | white_wool 124, light_gray_wool 18 |
| CRAFTED | smithing_table 283, sand 96, flower_pot 67, oak_planks 55, blast_furnace 55, stone_bricks 44, torch 41, chest 41, spruce_slab 33, stripped_spruce_log 33, stonecutter 32, furnace 31, spruce_fence 18, spruce_stairs 18 |
| SMELTED | stone 208, smooth_stone 54, glass 8, charcoal 4, iron_nugget 1 |
| CRAFT_DEPOSIT | spruce_slab 270, stone_bricks 152, spruce_fence 108, snow 108, spruce_planks 56, smooth_stone_slab 48, chest 42, torch 28, spruce_stairs 24, stripped_spruce_wood 18, glass_pane 16, spruce_door 15, furnace 14, white_bed 6 |
| PAVED | dirt_path 55, smooth_sandstone 11 |
| SET_ASIDE | stone_bricks 182, path_column 133, snow 19, stripped_spruce_wood 15, spruce_planks 12, spruce_log 9, spruce_stairs 7, mine_access 6, lantern 5, stripped_spruce_log 4, grass_block 3, wall_torch 3, smithing_table 1, fletching_table 1 |
| PLACED | spruce_planks 593, spruce_slab 259, spruce_log 184, stripped_spruce_log 183, stone_bricks 181, snow 103, stripped_spruce_wood 69, spruce_fence 68, snow_block 30, spruce_stairs 21, chest 16, blue_ice 14, spruce_door 13, diorite 13 |

| Motivo de suprimento excepcional | Item | Registros | Soma de unidades registradas |
| --- | --- | --- | --- |
| STALLED | stone_bricks | 4 | 29 |
| STALLED | smithing_table | 1 | 1 |
| STALLED | lantern | 1 | 1 |
| NO_ROUTE | fletching_table | 1 | 1 |
| STALLED | blast_furnace | 1 | 1 |
| NO_TASK | stripped_spruce_wood | 1 | 51 |

A soma de unidades por registro pode incluir repetição do mesmo pedido.

**Peças inacessíveis**. 7 registros, 3 com placed=true. minecraft:snow 4, minecraft:lantern 2, minecraft:wall_torch 1.

**Auditorias periódicas**. 11 microauditorias, 1 ocorrências em problems, 2 peças já presentes encontradas entre pendências.

**Lotes**. TOO_CLOSE 8437, NOT_NATURAL_GROUND 6366, ROAD 2828, PROTECTED 1428, OCCUPIED 694, OFF_ROAD_LEVEL 475, NO_GROUND 103, ACCEPTED 47. Até 32 blocos do centro: TOO_CLOSE 5205, NOT_NATURAL_GROUND 4516, ROAD 1986, PROTECTED 883, OCCUPIED 455, OFF_ROAD_LEVEL 401, NO_GROUND 97, ACCEPTED 6. Uma busca pode testar muitos candidatos para uma construção.

**Quem alterou blocos no diário**. mod:obra 2304, mod:entorno_obra 783, mod:solo_do_bioma 463, mod:nivelamento 254, player 100, mod:capim_curral 87, mod:calcada 81, mod:limpeza 44, mod:porta 27, mod:vao_casas 4, mod:degrau_de_fuga 3, mod:piso_mina 1.

**Eventos persistidos**. teleport 28, build_planned 17, build_finished 14, box_grew 8, beds 8.


## Espera por motivo (VC_TIME_WAIT)

Recorte parcial do log compartilhado. Os segundos somam as linhas presentes por ID, podem se sobrepor às categorias de tempo e não representam toda a sessão. Os retratos recuperam o agregado VC_TIME, sem esta série detalhada.

### Planície (0 linhas)

Sem janela atribuível nesse recorte.

### Taiga (0 linhas)

Sem janela atribuível nesse recorte.

### Savana (1 linhas)

- BUILDER. BUILD:OAK_PLANKS 26 s.
- CARPENTER. CRAFT_WOOD_MATERIAL:ACACIA_SLAB 20 s, CRAFT_WOOD_MATERIAL:ACACIA_STAIRS 19 s, CRAFT_WOOD_MATERIAL:COBBLESTONE 9 s.
- MINER. COLLECT_STONE:COAL 81 s, COLLECT_STONE:COBBLESTONE 76 s.

### Deserto (22 linhas)

- BUILDER. BUILD:OAK_PLANKS 27 s.
- CARPENTER. CRAFT_WOOD_MATERIAL:DIRT 371 s, CRAFT_WOOD_MATERIAL:TORCH 218 s, CRAFT_WOOD_MATERIAL:CHEST 128 s, CRAFT_WOOD_MATERIAL:SMITHING_TABLE 121 s, CRAFT_WOOD_MATERIAL:OAK_PLANKS 102 s, CRAFT_WOOD_MATERIAL:OAK_FENCE 98 s, CRAFT_WOOD_MATERIAL:OAK_SLAB 44 s, CRAFT_WOOD_MATERIAL:SMOKER 43 s, CRAFT_WOOD_MATERIAL:CRAFTING_TABLE 42 s.
- MASON. CRAFT_STONE_MATERIAL:CUT_SANDSTONE 284 s, CRAFT_STONE_MATERIAL:FLOWER_POT 247 s, CRAFT_STONE_MATERIAL:SANDSTONE_SLAB 156 s, CRAFT_STONE_MATERIAL:SMOOTH_SANDSTONE_STAIRS 135 s, CRAFT_STONE_MATERIAL:SMOOTH_SANDSTONE_SLAB 111 s, CRAFT_STONE_MATERIAL:STONE_BRICKS 91 s, CRAFT_STONE_MATERIAL:SANDSTONE_WALL 63 s, CRAFT_STONE_MATERIAL:SANDSTONE_STAIRS 50 s, CRAFT_STONE_MATERIAL:SMOOTH_STONE_SLAB 25 s, CRAFT_STONE_MATERIAL:SANDSTONE 23 s, CRAFT_STONE_MATERIAL:CHISELED_SANDSTONE 14 s.
- SHEPHERD. COLLECT_WOOL:WHITE_WOOL 176 s, HELP 25 s, CRAFT_TEXTILE_MATERIAL:COBBLESTONE 1 s.
- SMELTER. CRAFT_METAL_MATERIAL:DIRT 369 s, CRAFT_METAL_MATERIAL:BLAST_FURNACE 96 s, CRAFT_METAL_MATERIAL:FURNACE 82 s, CRAFT_METAL_MATERIAL:STONECUTTER 31 s, SMELT_MATERIAL:SMOOTH_SANDSTONE 19 s.

### Nevada (15 linhas)

- BUILDER. BUILD:OAK_PLANKS 30 s.
- CARPENTER. CRAFT_WOOD_MATERIAL:SMITHING_TABLE 380 s, CRAFT_WOOD_MATERIAL:STRIPPED_SPRUCE_LOG 22 s, CRAFT_WOOD_MATERIAL:CHEST 19 s, CRAFT_WOOD_MATERIAL:COBBLESTONE 4 s.
- MASON. CRAFT_STONE_MATERIAL:FLOWER_POT 158 s, CRAFT_STONE_MATERIAL:STONE_BRICKS 105 s, CRAFT_STONE_MATERIAL:SAND 101 s, CRAFT_STONE_MATERIAL:SMOOTH_STONE_SLAB 60 s, CRAFT_STONE_MATERIAL:SANDSTONE_WALL 55 s, CRAFT_STONE_MATERIAL:COBBLESTONE 21 s.
- MINER. COLLECT_STONE:COBBLESTONE 1267 s, COLLECT_STONE:COAL 1208 s, COLLECT_STONE:RAW_IRON 246 s, HELP 1 s.
- SHEPHERD. HELP 193 s, COLLECT_WOOL:WHITE_WOOL 13 s.
- SMELTER. CRAFT_METAL_MATERIAL:BLAST_FURNACE 14 s, SMELT_MATERIAL:STONE 7 s, SMELT_MATERIAL:SMOOTH_STONE 2 s.

## Comparação do expediente por ofício

Cada par mostra **trabalho no expediente total / tempo improdutivo com demanda**, ambos em %. A diferença entre versões está em pontos percentuais. Na mesma versão, use as cinco colunas para comparar biomas. Os mundos anteriores têm outras sementes, populações e demandas. As diferenças são descritivas.

Referências. [Tabela histórica da Savana 0.4.234 e do Deserto 0.4.233](jogo-20261213-1126-metricas.md). O expediente histórico do Deserto tem 62 janelas e o da Savana 29. A 0.4.237 teve 33 janelas nos dois mundos.

| Ofício | Planície 237 | Taiga 237 | Savana 234 | Savana 237 | Δ Savana | Deserto 233 | Deserto 237 | Δ Deserto | Nevada 237 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Construtor | 26,2 / 66,4 | 41,2 / 40,0 | 34,8 / 56,0 | 37,7 / 50,8 | +2,9 / -5,2 | 34,3 / 53,0 | 42,6 / 42,4 | +8,3 / -10,6 | 30,9 / 59,8 |
| Carpinteiro | 12,7 / 84,6 | 17,7 / 76,0 | 16,8 / 77,0 | 10,7 / 77,6 | -6,1 / +0,6 | 10,2 / 80,0 | 13,9 / 80,1 | +3,7 / +0,1 | 14,9 / 80,6 |
| Fazendeiro | 40,3 / 11,5 | 49,1 / 24,4 | 55,7 / 2,0 | 16,4 / 8,6 | -39,3 / +6,6 | 57,5 / 4,0 | 36,1 / 2,5 | -21,4 / -1,5 | 56,1 / 2,7 |
| Zelador | 7,4 / 39,9 | 3,9 / 34,2 | 5,9 / 22,0 | 5,2 / 42,7 | -0,7 / +20,7 | 4,7 / 40,0 | 2,6 / 22,3 | -2,1 / -17,7 | 1,7 / 77,3 |
| Lenhador | 6,0 / 17,4 | 8,9 / 39,3 | 8,2 / 19,0 | 8,5 / 17,1 | +0,3 / -1,9 | 5,7 / 37,0 | 8,5 / 25,4 | +2,8 / -11,6 | 10,4 / 34,2 |
| Pedreiro | 9,3 / 69,6 | 4,7 / 92,9 | 3,6 / 95,0 | 5,1 / 93,2 | +1,5 / -1,8 | 7,0 / 85,0 | 6,5 / 92,5 | -0,5 / +7,5 | 4,5 / 94,3 |
| Mineiro | 67,4 / 15,7 | 81,7 / 1,8 | 24,7 / 53,0 | 6,8 / 54,7 | -17,9 / +1,7 | 39,3 / 34,0 | 62,0 / 21,6 | +22,7 / -12,4 | 2,4 / 91,5 |
| Pastor | 21,6 / 40,4 | 5,9 / 67,3 | 9,5 / 51,0 | 13,6 / 36,6 | +4,1 / -14,4 | 7,8 / 76,0 | 19,8 / 63,8 | +12,0 / -12,2 | 8,5 / 59,2 |
| Fundidor | 5,7 / 92,8 | 5,1 / 92,0 | 6,2 / 92,0 | 8,7 / 88,7 | +2,5 / -3,3 | 9,2 / 81,0 | 11,7 / 82,5 | +2,5 / +1,5 | 7,1 / 92,2 |

## Volume por mundo e amostras de desempenho

| Bioma | Ações | Blocos | Lotes | Análise persistida | Terrenos | Trabalhadores com ações | MSPT n / mediana / P95 / máx. |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Planície | 12295 | 3215 | 26703 | 78 | 9 | 10 | 35 / 14,0 / 23,2 / 26,7 |
| Taiga | 16590 | 17136 | 9627 | 136 | 10 | 13 | 41 / 12,2 / 27,6 / 29,1 |
| Savana | 12839 | 7033 | 78355 | 141 | 12 | 16 | 53 / 12,7 / 24,2 / 30,3 |
| Deserto | 20661 | 7850 | 13938 | 148 | 12 | 19 | 52 / 13,0 / 24,6 / 27,7 |
| Nevada | 13906 | 4151 | 20378 | 148 | 12 | 16 | 57 / 9,1 / 18,4 / 19,8 |

MSPT vem dos retratos analíticos efetivamente persistidos. As janelas de duração do expediente usam tempo lógico de jogo. Os indicadores parciais de espera por motivo usam apenas o log compartilhado.

## Tarefas pegas, concluídas e soltas por ofício

A ordem em cada célula é pega / concluída / solta. Contagens de eventos incluem reservas repetidas. Um evento de coleta pode produzir itens sem fechar a tarefa, conforme a fase em que o progresso foi registrado.

| Ofício | Planície | Taiga | Savana | Deserto | Nevada |
| --- | --- | --- | --- | --- | --- |
| Construtor | 15 / 11 / 4 | 22 / 15 / 6 | 47 / 42 / 4 | 37 / 30 / 6 | 37 / 28 / 9 |
| Carpinteiro | 113 / 113 / 0 | 108 / 106 / 1 | 187 / 185 / 0 | 141 / 139 / 1 | 137 / 137 / 0 |
| Fazendeiro | 18 / 0 / 10 | 56 / 0 / 37 | 40 / 10 / 17 | 8 / 0 / 3 | 4 / 0 / 2 |
| Zelador | 0 / 0 / 0 | 0 / 0 / 0 | 0 / 0 / 0 | 0 / 0 / 0 | 0 / 0 / 0 |
| Lenhador | 8 / 0 / 7 | 13 / 0 / 12 | 14 / 0 / 13 | 16 / 0 / 15 | 5 / 3 / 2 |
| Pedreiro | 76 / 75 / 0 | 92 / 90 / 1 | 112 / 112 / 0 | 211 / 211 / 0 | 143 / 143 / 0 |
| Mineiro | 8 / 4 / 4 | 4 / 3 / 0 | 33 / 1 / 30 | 8 / 0 / 8 | 27 / 1 / 24 |
| Pastor | 6 / 4 / 2 | 25 / 7 / 17 | 22 / 11 / 10 | 23 / 6 / 16 | 29 / 7 / 22 |
| Fundidor | 74 / 73 / 1 | 95 / 93 / 2 | 113 / 104 / 9 | 214 / 192 / 21 | 156 / 136 / 20 |

## Limiares usados

- Regra 51. Até 15% improdutivo com demanda. O indicador soma ócio, bloqueio produtivo e falhas com o denominador sem o tempo explícito sem demanda.
- Travamento. Acima de 10% do expediente em bloqueio produtivo e falhas pede investigação.
- Parado amplo. Acima de 40% pede investigação. O quadro por ofício inclui o período sem demanda. A espera por motivo é apresentada à parte porque pode se sobrepor ao agregado.
- Rendimento. As metas de referência são pelo menos 70% de trabalho e até 15% de deslocamento profissional no tempo com demanda. Viagem necessária pede avaliação junto com entregas e duração do ciclo.

## Estoque, reservas e origem excepcional

`stock_report.py` processou 1 / 1 / 1 / 11 / 6 linhas `VC_BLOCKS` por mundo, na ordem do relatório. As três primeiras séries são retratos finais isolados. Deserto e Nevada têm também linhas do log compartilhado. Regra 342 registra uma amostra de estoque, o uso e as ocorrências do período. A coluna de sugestão do script usa a duração disponível. Uma única amostra ou uma peça moldada pela planta tem cobertura insuficiente para justificar alteração de reserva.

| Mundo | Bloco acompanhado | Estoque observado mín.–máx. | Posto / esperado / surgiu |
| --- | --- | --- | --- |
| Savana | Tora de acácia | 0–0 | 0 / 0 / 27 |
| Savana | Escada de acácia | 67–67 | 0 / 0 / 36 |
| Deserto | Tora de carvalho | 4–518 | 180 / 57 / 98 |
| Deserto | Arenito liso | 8–142 | 581 / 18 / 33 |
| Nevada | Coluna de caminho | 0–0 | 0 / 82 / 0 |

As origens abaixo são de `VC_SUPPLY` com ID no log compartilhado. O símbolo `—` indica ausência de linhas atribuíveis nesse recorte. Use `supply-gaps.jsonl` para a contagem integral das exceções de abastecimento da obra (Regra 51). Use `unreachable-pieces.jsonl` para as colocações inacessíveis (Regra 86). Esses registros podem descrever a mesma ocorrência e não devem ser somados entre si.

| Origem declarada | Savana | Deserto | Nevada |
| --- | ---: | ---: | ---: |
| Regra 69, solo e cultivo moldados no local | — | 1.571 | 1 |
| Regra 86, peça inacessível | 103 | — | 2 |
| Regra 96, baú de ofício | — | — | 1 |
| Regra 128, lã após pedidos largados | — | 235 | — |
| Regra 271, muda do bosque | — | 11 | — |
| Regra 272, corante | — | 37 | 17 |
| Regra 310, farinha de osso da fazenda | — | 2.640 | 1.408 |
| Regra 354, farinha de osso do bosque | — | 608 | 128 |

Planície e Taiga não têm linhas detalhadas de `VC_SUPPLY` atribuíveis no log compartilhado. As amostras `VC_BLOCKS` dos seus retratos registram, respectivamente, 80 e 128 unidades de farinha de osso em `surgiu`, sem separar fazenda e bosque. O Deserto teve 600 unidades de terra arada, 503 cultivos e 424 blocos de grama moldados sob a Regra 69 entre as 1.571 unidades da tabela. Na Nevada, o diário tem três colocações com `placed=true`, duas delas no `VC_SUPPLY` retido.

As travas `VC_KEEP` da Regra 343 não trazem ID de colônia. A soma do log compartilhado mostra farinha de osso 4.221/4.221 consultas barradas, matéria-prima de fundição 14.935/15.274, enchimento de mina 534/613, material de valor 1.621/2.971, trigo 659/1.759, lã 94/1.333 e manutenção 6/15. São consultas, com possíveis repetições. A matéria-prima de fundição teve mínimo reportado de −46. Esse mínimo precisa ser conferido na diferença entre saldo livre e reservas antes de ajustar limites ou interpretar como estoque físico. As travas centrais devem ser atribuídas por fluxo antes de inferir seu efeito na espera de um aldeão.
