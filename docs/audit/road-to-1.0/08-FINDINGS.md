# 08 — Registro central de descobertas

**Atualizado nas fases 3 a 13.** A revisão independente da fase 13 está em [review/revisao-independente.md](review/revisao-independente.md): 37 descobertas conferidas no código por um revisor que não escreveu a auditoria. Commit analisado: `5c807933`. Os IDs são permanentes: um item descartado continua aqui,
marcado como falso positivo.

O registro ainda é **preliminar**. Tudo veio de leitura de código: nada foi reproduzido em jogo e nenhum teste novo foi
rodado. Os campos completos de cada achado (reprodução, correção, teste, critério, marco) são preenchidos pela fase dona.
Severidade (S0–S4) e prioridade (P0–P4) são **propostas**; a fase 13 faz a revisão independente.
As fichas de cada subsistema estão em [`modules/`](modules/). As notas da fase 3, com o que foi conferido por amostra,
estão em [evidence/2026-12-01-fase3-notas.md](evidence/2026-12-01-fase3-notas.md).

**Estado:** **C** = confirmado no código. **C\*** = confirmado pelo orquestrador no fonte, por amostra. **H** = hipótese
sobre o efeito. **D** = aguarda decisão do autor. **FP** = falso positivo.
Caminhos relativos a `src/main/java/com/villagecolony/`.

## Defeitos (BUG)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-BUG-0001 | A obra recusada depois de nivelar e de tirar velas e tochas deixa o terreno alterado sem obra. Nada desfaz a mudança; `MaeSites` avisa o jogador e `SiteOpening` não avisa (junta-se ao VC-BUG-0019: o que sobra é a recusa da base, que mede o terreno já nivelado) | S3 | P1 | C\*; H na frequência (o `LotLevel` valida antes) · revisão: confirmado parcial | `fabric/work/SiteOpening.java:262,267` antes das recusas `:280`, `:290` e do registro `:293` | 6 |
| VC-BUG-0002 | Tarefa reservada por aldeão em chunk descarregado fica presa | S3 | P2 | C\* (não há `ENTITY_UNLOAD`/`CHUNK_UNLOAD`); H no impacto · revisão: confirmado parcial | `WorkTime.java:113-125` | 7 |
| VC-BUG-0003 | `Task.release` lança exceção sobre tarefa que já não está segura | S4 | P3 | C no lançamento; **nenhum chamador lança hoje**; resta o risco de soltar duas vezes no mesmo passo em `SmelterWork` (`finish` em 9 pontos) e em `MinerHands` (`:286`, `:447`) · revisão: confirmado, só como risco | `core/task/model/Task.java:234-239`; tabela em `modules/tarefas.md` §10.1 | 6 |
| VC-BUG-0004 | A ordem das capacidades de cada profissão muda a cada execução, e a reserva pega a primeira | S3 | P1 | C\* | `Set.copyOf` em `core/worker/model/Profession.java:56`; `Set.of` em `ProfessionRegistry.java:59`; laço em `core/coordination/WorkAssignment.java:297` | 6 |
| VC-BUG-0005 | Item perdido quando o baú enche: a colheita, a tosquia e o abate só avisam e descartam | S3 | P1 | C\* · revisão: confirmado em 2 dos 4 pontos lidos | `fabric/work/FarmerChores.java:368-374`; `ShepherdWork.java:365-371`; `FlockHarvest.java:116-147`; `BenchPassives.java:207` | 6 |
| VC-BUG-0006 | A detecção roda em todo mundo com jogador, mas a colônia não guarda a dimensão | S3 | P2 | C\* no código; H no efeito (colônia "no Nether" com coordenadas do Overworld) | `fabric/event/VillageDetectionHandler.java:401-404`; `VillageAdoption.detectAround` sem guarda; `Colony` sem campo de dimensão; fila `pending` com `ChunkPos` sem mundo (`:124`) | 7 |
| VC-BUG-0007 | O construtor teleporta qualquer ser vivo que esteja no lugar do bloco, inclusive o jogador | S4 | P3 | C\* · revisão: confirmado | `fabric/work/BuilderApproach.java:84-99` | 6 |
| VC-BUG-0008 | A tarefa da ronda do fazendeiro fica fora do `TaskService`, e as guardas de liberação não a veem | S3 | P2 | C; H no efeito | `fabric/work/FarmRound.java:88`; só `FarmRound.end` (`:103`) cancela | 7 |
| VC-BUG-0009 | A fase `JUMP_OUT` do pastor não tem prazo | S2 | P1 | C (sem prazo e sem socorro: `PenEscape.java:185` pula quem conduz) · revisão: confirmado | `fabric/work/ShepherdHerding.java:302-304`; `ShepherdDelivery.java:100-106` | 7 |
| VC-BUG-0010 | Falso abandono: aldeão em chunk descarregado não conta como "ainda em casa" | S3 | P2 | H | `fabric/event/VillageAdoption.java:131,140` (`world.getEntity`) | 7 |
| VC-BUG-0011 | O abandono dispensa todos os trabalhadores, e o ofício pode mudar na volta (Regra 383) | S3 | P2 | C no dispensar; H no efeito | `fabric/event/VillagerLifecycleHandler.java:118-125`; oscilação admitida em `ColonyAbandonment.java:158-159` | 7 |
| VC-BUG-0012 | `ServerMemory.resetAll` não isola um resetter que lança, e `onBeforeSave` não tem proteção | S3 | P1 | **CONFIRMADO** por sonda (`ResetAllProbe`) | `core/type/ServerMemory.java:72`; `fabric/event/ServerLifecycleHandler.java:227-233` | 9 |
| VC-BUG-0013 | `MineRestart.restart` apaga e reabre a mina sem atomicidade | S3 | P3 | H | `MineRestart.java:100-102` | 9 |
| VC-BUG-0014 | A troca de cama do construtor pode ficar pela metade | S4 | P3 | INF | `fabric/work/BuilderHome.java:119-124` | 7 |
| VC-BUG-0015 | Possível uso de `step` nulo em `MineStepDown` (SpotBugs: o campo vira `null` em `:191` e `:348` e é lido depois de chamadas) | — | — | **FP** na fase 7: `step = null` é sempre seguido de `return` (`:191-194`, `:348-350`) e `tick` replaneja antes de ler | `fabric/work/MineStepDown.java:180-215,403` | 7 |
| VC-BUG-0016 | Areia e cacto aparecem sem teto: o limite de estoque só é lido para argila | — | — | **FP** na revisão independente (era: C\*…) | `ClayOnRequest.java:66` (`stored = clay ? storedClay : 0`); CF-ECO-22 | 7 |
| VC-BUG-0017 | Laço de teletransporte: `BedTeleport.land` não solta a tarefa e zera as tentativas, sem teto por aldeão | S3 | P3 | H | CF-IA-12 | 7 |
| VC-BUG-0018 | Obra em WAITING_RESOURCES nunca é abandonada (`giveUpIfStalled` devolve falso nesse estado), e só cabe uma obra aberta por colônia: se o "aparecer" falhar (baús cheios), a colônia para de construir | S2 | P1 | C\* (dois subagentes, separados) · revisão: confirmado parcial | `fabric/work/WaitingWork.java:150-192`; `ConstructionService.java:130-138`; `BiomeConstructionSupply.java:341-349`; `states/obra.md` | 7 |
| VC-BUG-0019 | Recusa do `SiteOpening` não é guardada; o mesmo lote pode ser escolhido de novo a cada ciclo, nivelado de novo e recusado de novo (amplia o VC-BUG-0001) | S2 | P1 | C na ausência de memória; H na repetição · revisão: confirmado parcial | `SiteOpening.java:262-291`; `RoadIndex.java:243-257`; `states/lote.md` | 7 |
| VC-BUG-0020 | Mina no fundo e sem boca nova: o mineiro fica sem alvo e não cai no trabalho lateral (`MineSideWork`, `DesertQuarry`), que só existe no ramo WAITING | S3 | P2 | C; H na frequência · revisão: confirmado | `MineDigging.java:186-212` contra `:232-244`; `states/mina.md` | 7 |
| VC-BUG-0021 | `WorkAssignment.reserveOne` só tenta a primeira tarefa da capacidade; se o portão recusa essa, a seguinte nunca é tentada (fome) | S3 | P2 | C; H no efeito · revisão: confirmado | `core/coordination/WorkAssignment.java:322-334`; `TaskService.java:126-137` | 7 |
| VC-BUG-0022 | Resgates sem saída: `ClimbOut` OUTWARD sem prazo quando o encalhe não veio de `strandBelow`, e o ramo "boxed in" sem cama nem centro não faz nada; `WaterRescue`, depois de 6 gelos ou sem margem a 8 blocos, não tem prazo nem teletransporte | S3 | P2 | C na ausência de prazo; H no alcance | `ClimbOutward.java:77-88`; `ClimbOut.java:195-211`; `WaterRescue.java:93-104,116-119` | 7 |
| VC-BUG-0023 | `BuildingRepairPlanner.EXHAUSTED` fica só em memória: o prédio inacabado ocupa o lote sem saída até reiniciar | S3 | P3 | H | `BuildingRepairPlanner.java:83-86,206-207` | 7 |
| VC-BUG-0024 | Pedido de **terra** roteado para fabricação que não existe: o carpinteiro espera `CRAFT_WOOD_MATERIAL:DIRT` por 1.426 s, o pedreiro 998 s e o fundidor 895 s; o pastor espera `CRAFT_TEXTILE_MATERIAL:COBBLESTONE` | S3 | P1 | C no log; H na causa | `time_ledger` do jogo da 0.4.155 | 7 |

## Conflitos (CONFLICT)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-CONFLICT-0001 | Calçada sobre obra aberta | — | — | **FP**: o calçador consulta `WorldPathTerrain.blocked`, que bloqueia a área da obra aberta. O resíduo foi para VC-TEST-0004 | `fabric/work/PathPaving.java:256`; `WorldPathTerrain:299-305`; `RoadPaving.java:203` | — |
| VC-CONFLICT-0002 | `HomeLeash` solta as tarefas e mantém `WorkTargets`, e o Brain reescreve o alvo antigo | S3 | P3 | C; efeito provável: atraso, não impasse | `HomeLeash.java:103-105`; `GoToWorkTargetTask.aim:111-136` | 6 |
| VC-CONFLICT-0003 | A Regra 364 diz "só o Zelador e a obra nova" mudam o terreno. Ela não cita a mina, e os escritores da mina na superfície seguem a Regra 302 | S3 | P1 | C, **D** | Regra 364 (`docs/RULES.md:411`); `MineYard`, `MineGate:205`, `MineFlooding:126,130`, `WaterMineAccess:127-138`, `MineSettling:92`, `MineStepDown:379,415` | 4 |
| VC-CONFLICT-0004 | Sem reserva de item, `ColonySupply.take` pode craftar consumindo estoque de outro ofício | S3 | P2 | H | `ChestInventoryReader:283`; `ColonySupply.craft` | 6 |
| VC-CONFLICT-0005 | A proteção "o natural nunca aparece" (ADR-028 §5, ADR-034 §9) não está ligada; o despacho faz aparecer qualquer item travado | S3 | P1 | C\* · revisão: confirmado parcial | `BiomeConstructionSupply.isNatural` só é chamado por `NaturalSupplyGameTest:28,32`; `ConstructionSupplyDispatches:184` | 4 |
| VC-CONFLICT-0006 | Itens e blocos criados sem origem física e sem ADR | S4 | P2 | C, **D** · revisão: confirmado parcial | `ClayOnRequest:31,73-76` (Regra 381 contra ADR-034 §9); `BenchYield:62-81` e `BenchPassives:207` (Regra 132); `BuildClosing.finishBySurging:58-95`; `PathSupport:102`; gelo do `WaterRescue:122`; `DesertGround:149` | 4 |
| VC-CONFLICT-0007 | Terreno escrito por quem não é Zelador nem obra nova | S3 | P2 | C, **D** | `StrayBlocks:264` por qualquer ocioso (Regra 294); `BenchUpkeep:186` (pedreiro); `FarmerTill:75`; `DesertGround:149`; `PathSupport:102` | 4 |
| VC-CONFLICT-0008 | O pastor assa carne, que é receita do fundidor (regra temporária de 02-11) | S3 | P2 | H, **D** | `FlockHarvest.java:125-148`; `ValueGoods.java:75-79` | 4 |
| VC-CONFLICT-0009 | A Regra 372 diz "ninguém é teletransportado", e há 5 caminhos de teletransporte | S4 | P2 | C, **D** (a regra vale só para a coleira?) | `BedTeleport:182`, `PenLift:62`, `RoofDescent:132`, `ClimbOutward:99`, `BuilderApproach:99` | 4 |
| VC-CONFLICT-0010 | `WALK_TARGET` escrito sem guarda de memória vazia, e o resgate na água anda sem `WalkOverride` | S3 | P2 | C no código; H no efeito | `HomeLeash:105`, `StrayBlocks:212`, `WaterRescue:99` | 6 |
| VC-CONFLICT-0011 | As regras de rua dependem do modo: a trava de 10 dias (225, 306) e o trecho verde (234) só valem em `atual`; as 388–390 só em `vizinhanca`. A etapa 4 da ADR-065 ("só `vizinhanca`") apagaria a trava | — | — | **FP** na revisão independente (era: C\*, **D**…) | `RoadGraphBuilds.java:53`; [05 §modo](05-BUSINESS-RULES.md) | 4 |
| VC-CONFLICT-0012 | A fusão passa as obras da colônia absorvida sem `register`, e a colônia fica com duas obras abertas; `openOf` vê só uma, e o save (`pending.put`) perde a outra em silêncio | S2 | P1 | **CONFIRMADO** por sonda (`MergeTwoOpenProbe`): 2 obras abertas, 1 pendente perdida · revisão: confirmado | `ColonyMerge.java:103-104`; `ConstructionService.java:95,133-136`; CF-ESP-11, CF-SAVE-01 | 6 |
| VC-CONFLICT-0013 | A fusão não migra o grafo salvo, as rotas e o `laid` (`RoadGraphStore`), as `PathProposals`, a guarda da boca da mina (`MineMouths.KNOWN`), `MineClaims`, `DemandRetries` nem `AdvanceStock`; `MineRegistry.absorb` descarta a mina da absorvida, e o log diz "kept" | S3 | P2 | C | `RoadNetwork.java:161-180`; `MineMouths.java:24,67`; `MineRegistry.java:77-87`; CF-ESP-09, 12; CF-SAVE-10 | 6 |
| VC-CONFLICT-0014 | Lote aceito sobre linha de rua planejada e ainda não calçada: a reserva só vale para calçamento já posto | S3 | P2 | C\* · revisão: confirmado | `RoadIndex.java:477-479`; `LotLevel.java:248`; CF-ESP-04 | 6 |
| VC-CONFLICT-0015 | Lote e `SiteSmoothing` não têm guarda da boca da mina (só a casa do mineiro tem), e podem selar a escada | S3 | P2 | H | `SiteSmoothing.java:30,111,147`; CF-ESP-07 | 6 |
| VC-CONFLICT-0016 | Obra pendente, logo depois de carregar o mundo, não é `isOpenSite` nem `openOf`, e fica sem proteção até `ConstructionResume.resume` | S3 | P2 | H | `ConstructionService.java:148-157`; `BlockProtection.java:156-165`; CF-ESP-06 | 6 |
| VC-CONFLICT-0017 | `ItemStock` só cede à obra em WAITING_RESOURCES; com a obra em BUILDING, a ordem de estoque do ofício come o cru da obra | S3 | P2 | C · revisão: confirmado parcial | `ItemStock.java:104-108,130,161,181-182`; `BuildReserve` só em `CraftingSteps.java:196`; CF-ECO-02 | 6 |
| VC-CONFLICT-0018 | Baús do jogador: um baú nomeado é adotado como baú de trabalhador (o nome, único jeito de excluir, não protege), e o alívio de baú cheio esvazia 10 slots de qualquer baú, inclusive do jogador | S2 | P1 | C\* (adoção) · revisão: confirmado parcial | `ChestScanner.findFreeChest:227-285`; `ProfessionChestOverflow.relieve:231-235`; CF-ECO-08, 09 | 6 |
| VC-CONFLICT-0019 | Quatro relógios soltam tarefa por critérios diferentes; só `WorkStall` pula aldeão sem tick, e `IdleWatch`/`TaskProgressWatch` soltam tarefa de aldeão congelado; o pastor, o fundidor e o plantio não chamam `progressed` | S3 | P2 | C | `WorkStall.java:89`; `IdleWatch.java:40-55`; `TaskProgressWatch.java:49-75`; CF-IA-06 | 7 |
| VC-CONFLICT-0020 | A condução do pastor ignora o expediente, mas o pastor só anda pela tarefa do Brain, que exige expediente: a condução para depois do tick 10.000 | S3 | P2 | H | `ShepherdHerding.java:306-313`; `GoToWorkTargetTask.java:55-61`; CF-IA-16 | 7 |
| VC-CONFLICT-0021 | `ClimbOut` e `HomeLeash` mexem no destino sem olhar pânico ou esconderijo (PANIC/HIDE) | S4 | P3 | C · revisão: confirmado | `ClimbOut.java:154-170`; `HomeLeash.java:80-94`; CF-IA-04 | 7 |
| VC-CONFLICT-0022 | `VanillaProfessionGuard.strip` apaga `JOB_SITE`, que `BoneMealRound` e `IdleRoutine` leem | S4 | P3 | H | `VanillaProfessionGuard.java:67-83`; CF-IA-01 | 7 |
| VC-CONFLICT-0023 | `TaskProgressWatch.supplyMissing` põe no baú, na segunda falha, o item que falta, sem origem física e fora da lista do VC-CONFLICT-0006 | S3 | P2 | C | `TaskProgressWatch.java:66,95-111` | 4 |
| VC-CONFLICT-0024 | Um pastor em `LEAD` espera sem limite enquanto outra condução está na fase de portão do mesmo portão; com o VC-BUG-0009, um pastor preso segura o outro | S3 | P2 | H | `ShepherdHerding.java:308-314,405-406`; `states/curral-pastor.md` | 7 |
| VC-CONFLICT-0025 | A Regra 51 (ócio de no máximo 15%) e a regra temporária de 02-11 (nenhum ofício ajuda outro) puxam em sentidos opostos; o ócio medido (VC-FEATURE-0007) é em parte efeito da segunda | S3 | P1 | C (revisão independente), **D** | `CLAUDE.md` §0.4; `RULES.md` topo | 4 |

## Produto e escopo (FEATURE)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-FEATURE-0001 | A colônia saca e guarda nos baús **do jogador** dentro da vila; o único jeito de excluir um baú é dar nome a ele na bigorna | S3 | P1 | C, **D** (Regras 45, 143, 243) | `VillageChests.java:151-193`; `VillageChestRule.java:42-68` | 15 |
| VC-FEATURE-0002 | O modo de ruas padrão é `atual`, e as Regras 388–391 (ADR-065) só valem em `vizinhanca`; a etapa 4 da ADR-065 está pendente | S3 | P1 | C\*, **D** · revisão: confirmado | `data/save/GraphModeSavedData.java:19,49`; `RoadGraphBuilds.java:129-137,153` | 15 |
| VC-FEATURE-0003 | O fundidor funde de baú para baú, sem fornalha, sem combustível e sem andar | S3 | P2 | C\*, **D** | `SmelterWork.java:306-311,459`; `SmelterAdvance.java:93-94` | 15 |
| VC-FEATURE-0004 | Qualquer aldeão vivo na caixa da vila vira trabalhador, inclusive o de um trading hall do jogador | S3 | P1 | INF, **D** | `fabric/integration/VillagerScanner.java:128-157,332` | 15 |
| VC-FEATURE-0005 | O lenhador corta tronco sem copa de até 8 blocos, mesmo que seja do jogador (limite escolhido, Regra 3) | S3 | P2 | C\*, **D** | `fabric/integration/TreeHarvester.java:133-145` | 15 |
| VC-FEATURE-0006 | **Simulação das cadeias**: 9 de 34 construções (11 no deserto) só ficam de pé pela rede genérica que faz qualquer item aparecer: celeiro e armazém `majest_` (deepslate, tufo, diorito polido), currais médios (caldeirão com água, flores, lama) e, **no deserto, a BigHouseMOD** (tijolo de pedra sem rota) | S3 | P2 | C (simulação), **D** (mudar a planta ou aceitar o aparecer) · revisão: confirmado parcial | `states/cadeias-simulacao.md`; `machine-readable/chain-simulation-fisico-depth5.json` | 15 |
| VC-FEATURE-0007 | **Regra 51 violada por 8 de 9 profissões** no jogo da 0.4.155: só o fazendeiro fica abaixo de 15% de ócio; o fundidor fica em 89% e o pedreiro em 83% | S2 | P1 | C (medido, `time_ledger`) · revisão: confirmado | [11](11-PERFORMANCE.md) §1 | 15 |

## Persistência (SAVE)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-SAVE-0001 | Cinco `PersistentState` não têm versão de esquema nem teste de migração: `WorkMarks`, `WorkMemory`, `DemandRetry`, `ProfessionPolicy` e `GraphMode`. Têm versão: `ColonySavedData` (1), `VillageBoundsSave` (3), `RoadGraphSave`, `MaeWorkStore` e `MineSave`. O `MineSave` **zera só os cortes**, não descarta a mina | S3 | P1 | **CONFIRMADO** por sonda (`UnversionedStatesProbe`): chave desconhecida some ao regravar e tipo errado vira padrão, sem aviso | `MineSave.java:203-207`; `VillageBoundsSave.java:31` | 9 |
| VC-SAVE-0002 | `onServerStopping` sem `try/finally`: uma exceção pula a limpeza. O efeito é atenuado porque `onServerStarted` limpa de novo | S4 | P3 | C | `ServerLifecycleHandler.java:242-275`, `:69-80` | 9 |
| VC-SAVE-0003 | A fusão não move `ACTIVITY_TRACES`, nem os mapas por colônia de `VillageExpansion` e `WorkerHousingNeeds` | S4 | P3 | C | `core/coordination/ColonyMerge.java:81-125`; `VillageExpansion.java:73-88` | 9 |
| VC-SAVE-0004 | `writeNbt` sempre grava `saveVersion = 1`: abrir com um JAR mais velho apaga o selo e os campos de versão futura, ao contrário do que o javadoc da `SaveMigration` diz | S3 | P2 | **CONFIRMADO** por sonda (`SaveVersionProbe`): a versão volta 1 e o campo desconhecido some | `ColonySavedData.java:476`; `SaveMigration.java:55-61`; CF-SAVE-11 | 9 |
| VC-SAVE-0005 | `ConstructionResume` descarta a pendente (`:246`, `:289`) sem remover o prédio inacabado, e o reparo pode reabrir a casa sobre algo já construído | S3 | P2 | H | `ConstructionResume.java:217-221,238,246,289`; `BuildingRepairPlanner.java:128-131`; CF-SAVE-02 | 9 |
| VC-SAVE-0006 | Limites que viram "por sessão" porque não vão para o save: `deferrals` da obra (5 falhas, 3 voltas), `helicesTried` e `turnsWithoutAPickaxe` da mina | S4 | P3 | C na ausência | `ConstructionProject.java:68,172-200`; `states/mina.md` | 9 |

## Desempenho (PERF)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-PERF-0001 | Mais de 30 handlers de tick rodam fora do `CycleCost`, sem medição | S3 | P1 | C (medido por JFR): `RoadGraphRefresh` pesa 4% a 5% do servidor fora do `CycleCost`; os outros somam pouco | `evidence/2026-12-01-fase2-entrada.md` | 10 |
| VC-PERF-0002 | `WorldChunkBlockChangeMixin` roda em todo `setBlockState`; `MoveToTargetTaskMixin` envolve a busca de caminho de todo mob | S4 | P3 | custo **FP** (medido: o mixin não aparece no JFR); resta só a nota de compatibilidade | `fabric/mixin/WorldChunkBlockChangeMixin.java:23`; `MoveToTargetTaskMixin.java:28-34` | 10 |
| VC-PERF-0003 | Trabalho por tick que cresce com a população: `WaterRescue` copia `WORKERS.all()`, `VillagerMoves` percorre todos, `CropPatch` lê tudo a cada passada | S3 | P2 | H | `WaterRescue.java:54`; `VillagerMoves` `JUMP_EVERY=1`; `CropPatch.java:63,70` | 10 |
| VC-PERF-0004 | O ciclo longo estoura o orçamento de um tick: média 55 ms, p95 150 ms, máximo 207 ms (fase `workers` domina), e cresce durante o jogo, de 23 ms para 97 ms de média por hora | S2 | P1 | C (medido no jogo da 0.4.155) · revisão: confirmado | `build/audit/perf/cost_ledger.txt`; [11](11-PERFORMANCE.md) | 10 |
| VC-PERF-0005 | 219 avisos "Can't keep up" (atraso mediano de 3,9 s) entre 6h e 8h, sem relação com o custo do ciclo medido; a causa não aparece nos números do mod | S3 | P1 | H (causa); depende do Spark do autor · revisão: confirmado parcial | [11](11-PERFORMANCE.md); [tests/roteiro-spark.md](tests/roteiro-spark.md) | 10 |

## Compatibilidade (COMPAT)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-COMPAT-0001 | `MoveToTargetTaskMixin` muda o destino de mob que não é da colônia | — | — | **FP** quanto ao destino: `legToward` devolve o alvo original. O custo foi para VC-PERF-0002 | `fabric/integration/ColonyPathing.java:174-176` (conferido) | — |
| VC-COMPAT-0002 | `HostileSpawnMixin` muda o spawn global de monstros | S3 | P2 | C | `fabric/mixin/HostileSpawnMixin.java:28-33` | 11 |
| VC-COMPAT-0003 | O mod é obrigatório no cliente: registra blocos, itens, BlockEntity e POIs. O cliente Vanilla não foi testado | S3 | P1 | INF | `fabric/content/ModContent.java:113-191`; `fabric.mod.json` `environment "*"` | 11 |
| VC-COMPAT-0004 | Os mixins são `required` com `defaultRequire: 1`: um mod que remova um alvo impede o jogo de abrir; riscos de conflito com Lithium (caminho), C2ME e ModernFix (chunk), mods de aldeão (MCA) e mods de spawn, nenhum testado; `method_47116` é lambda sintético e muda entre versões do Minecraft | S3 | P2 | C (alvos conferidos), H (conflitos) · revisão: confirmado | [evidence/2026-12-02-mixins-1211.md](evidence/2026-12-02-mixins-1211.md) | 11 |
| VC-COMPAT-0005 | `fabric.mod.json` aceita `"minecraft": "~1.21.1"` (qualquer 1.21.x), e um mixin mira o lambda sintético `method_47116`, que muda de número entre versões | S3 | P1 | C (revisão independente) | `fabric.mod.json:39`; `MeetVillagerTaskMixin.java:21` | 11 |

## Arquitetura e dívida (ARCH, DEBT)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-ARCH-0001 | Um ciclo de 10 pacotes, com a raiz e `fabric.*`, sustentado por 8 registros estáticos | S4 | P3 | C | [04](04-DEPENDENCY-MAP.md) | 5 |
| VC-ARCH-0002 | `LandPathNodeMakerMixin` tem lógica própria, e a regra diz que mixin só delega | S4 | P3 | C\* | `fabric/mixin/LandPathNodeMakerMixin.java:77-85` | 5 |
| VC-ARCH-0003 | `ColonyState.PRODUCTION` e `EXPANSION` estão mortos em produção: `judge` só devolve STABLE e ABANDONED | S4 | P3 | C\* | `core/colony/service/ColonyAbandonment.java:93,110`; só o leitor do save os usa (`ColonySaveReader:355-361`) | 5 |
| VC-DEBT-0001 | 386 campos estáticos mutáveis, limpos pelo `ServerMemory` | S3 | P2 | C na contagem | inventário §3 | 5, 9 |
| VC-DEBT-0002 | Código morto que ainda tem comentário ativo: `Worker.giveUpProfession` e `unassign`, `VacancyEnforcer` sem efeito, laço vazio em `dismissExtraWorkers`, `VillageGrowth.byStrip`, `RoadGraphMigration.inspect` (só usado em teste), a guarda de imobilidade do artesão e `ClientOverlayState.clear` | S4 | P3 | C\* (`VacancyEnforcer:83-85`, `CraftingWork:303-304`) | fichas trabalhador, colônia, ruas, artesãos, cliente | 5 |
| VC-DEBT-0003 | Seis classes estão no limite de 500 linhas; qualquer acréscimo quebra o `FileSizeRuleTest` | S4 | P3 | C | `StrandedEscape`, `SmelterWork`, `SurfaceGatheringWork` com 500; `LumberjackWork`, `MinerHands` com 498; `MinerWork` com 494 | 5 |
| VC-DEBT-0004 | O `EditLedger` cobre cerca de 12 dos 85 escritores de bloco, então o `block_report.py` conta menos alterações do mod do que houve | S3 | P2 | C · revisão: confirmado | `modules/terreno-zelador.md` §6 | 8 |
| VC-DEBT-0005 | Os diários não têm teto de arquivo, e uma falha de escrita desliga o diário sem aviso | S4 | P3 | C | `ActionJournal.java:53,257-258`; `BlockJournal.java:35` | 10 |
| VC-DEBT-0006 | NullAway só checa os 23 pacotes `@NullMarked`, todos do `core`; `fabric`, `data` e `client` (577 tipos) ficam sem checagem de nulo, e é lá que o SpotBugs acha os caminhos nulos | S4 | P2 | C · revisão: confirmado | `build.gradle:369-374` (`OnlyNullMarked`); [09](09-TECHNICAL-DEBT.md) | 5 |
| VC-DEBT-0007 | 870 imports sem uso, e nenhuma ferramenta do build reprova isso | S4 | P3 | C\* (`ConstructionReach.java:5-6`) | Checkstyle `UnusedImports`, [09](09-TECHNICAL-DEBT.md) | 5 |
| VC-DEBT-0008 | Pontos quentes: as classes do pastor (`ShepherdHerding`, cognitiva 65; `ShepherdWork`; `ShepherdPens`; `ShepherdFlock`), do mineiro (`MinerWork` + `MineDigging`: 142 commits, 67 de correção) e o `SurfaceGatheringWork` (3º no ranking, citado por 2 testes) concentram mudança e complexidade; 45% dos commits de produção são de correção | S4 | P2 | C (medido) · revisão: confirmado parcial | `machine-readable/hotspots.csv` | 5 |
| VC-DEBT-0009 | Duplicação baixa (13 blocos, 255 linhas), concentrada na família `*Patch` e em `DetourWalker` ↔ `MineStepDown` (30 linhas) | S4 | P3 | C | CPD, [09](09-TECHNICAL-DEBT.md) | 5 |
| VC-DEBT-0010 | `TaskPriority.SURVIVAL` nunca é usado; a promoção de prioridade da rota é desfeita antes da atribuição | S4 | P3 | C (SURVIVAL) / H (promoção) | `ColonyCycleRunner.java:306`; `ColonyCycle.java:192-195,361-363`; CF-ECO-11, 12 | 5 |
| VC-DEBT-0011 | Planos de caminho sem fim: `PathLinks.drop` não tem chamador; `PathTrim.offer` zera o `GAVE_UP` (laço de 1.200 ticks); no modo `atual`, uma aresta que alterna traçado nunca junta 3 leituras e nunca é calçada | S3 | P2 | C\* (`drop` sem chamador) / H · revisão: confirmado parcial | `PathLinks.java:42-56`; `PathTrim.java:133,175-181`; `RoadStability.java:48`; `states/caminho.md` | 7 |

## Testes (TEST)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-TEST-0001 | GameTest instável KF-012 (`PenAccessGameTest…FourGates`). Quatro hipóteses: a vaca está com IA ligada; `FencedIn.OPENED` é global e é limpo pelos testes vizinhos; `walkThrough` não reemite a rota; chunk sem tick | S3 | P1 | C (4,0% das baterias inteiras; **0 de 20 rodadas isoladas**, o que combina com interferência mas não prova); causa em H | `modules/prof-pastor.md` §10 | 8 |
| VC-TEST-0002 | Nenhum teste cita as 12 classes de mixin pelo nome | S3 | P2 | C | evidência da fase 2 | 8 |
| VC-TEST-0003 | O modo de ruas `regioes` não tem GameTest, `vizinhanca` tem um só, e nenhum teste compara os três modos | S4 | P3 | C · revisão: confirmado parcial | `modules/ruas.md` §9 | 8 |
| VC-TEST-0004 | Faltam GameTests para: calçador fora da obra aberta, recusa depois de nivelar, ramos de abandono do `ShepherdHerding.step` (complexidade 48) e `BuilderHome.freeBedNear` | S3 | P2 | C · revisão: confirmado | fichas de construção, ruas, pastor e construtor | 8 |
| VC-TEST-0005 | A Sentinela não repete o CI: não roda `build` (Error Prone, PMD), `python -m unittest` nem `git diff --check` | S4 | P2 | C | `scripts/test_lab.py:36-56` | 8 |
| VC-TEST-0006 | Regras com código e sem asserção do comportamento: 20 sem teste, 17 com teste de parte, 34 validadas com ressalva | S3 | P2 | C (leitura) | [05](05-BUSINESS-RULES.md), coluna `reservation` da matriz | 8 |
| VC-TEST-0007 | O PIT passa no limite exato: 84,68%, arredondado para o limiar de 85; o CI já caiu com 84 e 83. Os sobreviventes se concentram em `GradePlan`, `VillageBlend`, `RoadLines` e `CityStreets` | S3 | P1 | C (medido) | Sentinela `20261202T021923Z`; [10](10-TEST-COVERAGE.md) | 8 |
| VC-TEST-0008 | Cobertura da bateria de jogo: o cliente tem 0%, `data/save` tem 58,6% das linhas e 36,9% dos ramos, e `command`, `network` e `overlay` ficam entre 46% e 54% | S3 | P2 | C (medido) | JaCoCo da Sentinela `20261202T021923Z` | 8 |
| VC-TEST-0009 | Testes que passam sem provar a regra: 5 podem passar sem executar o cenário (`MineLooseGameTest:53`, `FarmerGameTest:597`, `ShepherdGameTest:202`…), 9 com asserção fraca, 5 que dependem de ordem ou ambiente | S3 | P2 | C (leitura) | [tests/qualidade-assercoes.md](tests/qualidade-assercoes.md) | 8 |
| VC-TEST-0010 | Só 77% das baterias inteiras saem limpas (116 de 151), quase tudo de pastor, curral e animal; `ShepherdRoundGameTest...StrayHeCannotReach` (7,2%) não está na tabela de instáveis do `STATE.md` | S3 | P1 | C (medido) · revisão: confirmado parcial | [tests/infraestrutura-e-instabilidade.md](tests/infraestrutura-e-instabilidade.md) | 8 |

## Segurança (SEC)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-SEC-0001 | `/vc salvar`, `blocos`, `log`, `bioma` e `dados` não exigem permissão. A Regra 346 diz que o `/vc salvar` é comando de jogador; num servidor público, qualquer um grava arquivo sem limite de frequência | S3 | P2 | C, **D** (confirmado na fase 11: 5 subcomandos sem permissão nem limite; a fila do `/vc salvar` não tem teto) | `SnapshotCommand.java:88-89`; `BlockCommand.java:37-38`; `BiomeCheck.java:63-69` | 11 |
| VC-SEC-0002 | `/vc salvar` roda comandos de operador com nível 2 em nome de qualquer jogador; hoje são só leituras | S4 | P3 | C (hoje só lê; vira escalada se um comando que grava entrar na lista) | `SnapshotCommand.java:64,147-148` | 11 |
| VC-SEC-0003 | `release.yml` aceita disparo manual em qualquer ref | S4 | P3 | C (`release.yml:8-9`); ver VC-REL-0001 | `.github/workflows/release.yml` | 11 |
| VC-SEC-0004 | Disco: a fila do `/vc salvar` não tem teto nem limite por jogador; o `ActionJournal` e o `AnalyticsLog` não têm teto total num servidor 24 horas (absorve o VC-DEBT-0005) | S3 | P2 | C · revisão: confirmado parcial | `SnapshotCommand.java:94-113`; `ActionJournal.java:93-95,254`; `AnalyticsLog.java:32,84-86` | 11 |
| VC-SEC-0005 | Supply chain: o `gradle-wrapper.jar` não é validado, o plugin foojay baixa o JDK sem conferir hash, os JARs da Fabric API entram sem hash (exceção documentada), não há Dependabot nem CODEOWNERS | S3 | P2 | C | `settings.gradle:15-17`; `verification-metadata.xml:5-8`; [16](16-SECURITY.md) | 11 |
| VC-REL-0001 | **A `v0.4.155-alpha` não saiu pelo `release.yml`.** Foi criada à mão em 27-11 às 04:35 no commit `582baa45`, e o CI desse commit falhou no PIT 5 s depois; não há rodada do `release.yml` desde 23-11 | S3 | P1 | C\* (`gh release view`, `gh run list`) · revisão: confirmado parcial | [16](16-SECURITY.md) | 11 |
| VC-REL-0002 | A release recompila o JAR em vez de publicar o do CI; sem `.sha256` anexado, sem assinatura, sem atestado; a trava aceita qualquer CI verde do SHA, mesmo de PR ou de disparo manual, e não há regra de tag | S3 | P1 | C · revisão: confirmado | `release.yml:43,53-54,68-79`; `ci.yml:107-113` | 11 |
| VC-REL-0003 | O jogo do autor roda o Fabric Loader 0.17.2, e o projeto só testa no 0.19.3; o `fabric.mod.json` aceita `>=0.16.0`; o sufixo `-alpha` não vai para a versão do JAR | S3 | P2 | C · revisão: confirmado | `fabric.mod.json`; `latest.log` | 11 |
| VC-REL-0004 | Nada preparado para Modrinth e CurseForge: sem metadados, sem declaração de uso de IA, sem licença de assets | S3 | P1 | C, **D** | [16](16-SECURITY.md) §6 | 15 |
| VC-LIC-0001 | Origem e licença das 67 texturas PNG e do ícone não estão documentadas; a autoria das estruturas `majest_` não está registrada (só um rastro em `docs/archive/structures/README.md:5`); `small_house.nbt` é da Mojang, igual byte a byte, e vai dentro do JAR | S3 | P1 | C, **D** · revisão: confirmado parcial | `NOTICE`; `colony/LEIAME.md:3`; [16](16-SECURITY.md) §4 | 11 |

## Documentação (DOC)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-DOC-0001 | O `SYSTEM-MAP.md` está desatualizado em 9 pontos; "oito profissões" (o enum tem 9); comentários de "5 minutos" de atenção para uma constante que não existe | S4 | P2 | C | [03 §10](03-ARCHITECTURE-MAP.md) | 14 |
| VC-DOC-0002 | O javadoc de `STORAGES` diz "não é persistido", mas é | S4 | P2 | C\* | `VillageColonyMod.java:90-94` | 9 |
| VC-DOC-0003 | `RULES.md` não tem a Regra 387 | S4 | P2 | C | inventário §5 | 4 |
| VC-DOC-0004 | Comentários e regras que dizem uma coisa e o código faz outra: `ClimbPolicy:16-17`; `WorkStall:77`; Regra 151 (custo 48) contra `WATER_COST=256`; `MineLease:21` (2.400) contra `WorkRescue.LIMIT=1200`; `WorkHours:32` e Regra 18 contra `WorkClock:25`; o ID "Regra 51" usado para duas regras; ADR-034 diz "3ª tentativa" e o código usa 4; `BuilderMaterials` (4) contra 2; `BuilderPaving:32`; `FlockHarvest:25` ("três") contra 6; `FarmPlans:63` cita a Regra 52, substituída | S4 | P2 | C | fichas | 4 |
| VC-DOC-0005 | **O texto das regras ficou para trás do código** (padrão sistêmico): 5 emendas implícitas lidas como contradição (18, 59, 125, 151, 156), 9 obsoletas (13, 39, 42, 49, 54, 78, 149, 155, 164), substituídas que continuam em "Regras ativas" (323, 187 e outras), 1 duplicada (175). Absorve parte do VC-DOC-0004 | S3 | P1 | C\* | [05](05-BUSINESS-RULES.md) | 4 |
| VC-DOC-0006 | A ficha `modules/ia-brain.md` cita linhas e uma regra desatualizadas (expediente "o dia inteiro", `WorkHours.java:235`) | S4 | P3 | C | CF-IA, achado de método | 14 |
| VC-DOC-0007 | O 03 §8 desenhava `WAITING_RESOURCES --> giveUp`, saída que não existe (corrigido); `SupplyGapLedger.report` troca `reason` e `why` no aviso `VC_SUPPLY_ERROR` | S4 | P3 | C | `SupplyGapLedger.java:61-62` | 14 |

## Grupos de causa comum (fase 13)

Proposta da revisão independente, que bate com o agrupamento do orquestrador em 10 dos 11 grupos (a diferença é o G11,
que o orquestrador tratava dentro do G3). A correção única de cada grupo está em
[review/revisao-independente.md](review/revisao-independente.md).

| Grupo | Causa raiz | Descobertas |
|---|---|---|
| G1 | A fusão de colônias move só parte do estado | CONFLICT-0012, 0013; SAVE-0003 |
| G2 | Vários escritores do destino do aldeão, sem árbitro | CONFLICT-0002, 0009, 0010, 0019, 0020, 0021, 0022; BUG-0007, 0017 |
| G3 | Máquinas de estado sem prazo e sem memória de fracasso | BUG-0001, 0009, 0017, 0018, 0019, 0020, 0022, 0023; CONFLICT-0024; DEBT-0011; SAVE-0006 |
| G4 | Item que aparece sem origem física, por portas espalhadas | CONFLICT-0005, 0006, 0023; FEATURE-0003, 0006; BUG-0018, 0024 |
| G5 | Texto de regra e ADR atrasado em relação ao código | DOC-0001 a 0007; CONFLICT-0003, 0005, 0006, 0007, 0008, 0009; FEATURE-0002 |
| G6 | Terreno escrito fora do dono e fora do diário | CONFLICT-0003, 0007, 0014, 0015; DEBT-0004; BUG-0001 |
| G7 | Baú e item sem dono nem reserva | FEATURE-0001; CONFLICT-0004, 0017, 0018; BUG-0005 |
| G8 | Estado só em memória e save sem versão | SAVE-0001, 0002, 0004, 0005, 0006; BUG-0012, 0023; CONFLICT-0016; DEBT-0001 |
| G9 | Reserva de tarefa sem prazo e sem caminho único de soltura | BUG-0002, 0003, 0004, 0008, 0021; CONFLICT-0019 |
| G10 | Publicação sem trava | REL-0001 a 0004; SEC-0003, 0005; LIC-0001; COMPAT-0004, 0005; TEST-0007 |
| G11 | Ócio das profissões, efeito dos outros grupos e da regra de 02-11 | FEATURE-0007; BUG-0020, 0024; FEATURE-0003; CONFLICT-0025 |

## Falsos positivos e itens já conhecidos

| Suspeita | Por que saiu |
|---|---|
| VC-CONFLICT-0001 (calçada sobre obra aberta) | A guarda existe em `WorldPathTerrain.blocked` |
| VC-COMPAT-0001 (destino de qualquer mob) | `legToward` devolve o alvo original para mob que não é trabalhador |
| Trabalhador fantasma | Já é medido de propósito por `fabric/event/PhantomWorkerLog.java` |
| `ChestTransfer` perde item | Os itens voltam aos mesmos baús de onde saíram. Fica [INFERÊNCIA] de risco baixo |
| Transições de ofício (3 desistências, vagas sobrando) | Não ocorrem em produção (VC-DEBT-0002). O 03 §6 foi corrigido |

## Contagem

Contada por script sobre as tabelas acima.

| | Total |
|---|---:|
| Descobertas abertas | 108 |
| Falsos positivos | 5, mais 3 itens explicados e 19 da fase 6 (ver o 07) |
| Confirmadas (código, sonda ou medida) | 90 |
| Só hipótese ou inferência | 18 |
| Aguardam decisão do autor (D) | 15 |
| S0 / S1 / S2 / S3 / S4 | 0 / 0 / 7 / 69 / 32 |
| P1 / P2 / P3 (proposta) | 31 / 50 / 27 |
| Conferidas pela revisão independente | 37 (18 confirmadas, 17 em parte, 2 falso positivo) |
