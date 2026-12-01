# 08 — Registro central de descobertas

**Atualizado nas fases 3, 4 e 5.** Commit analisado: `5c807933`. Os IDs são permanentes: um item descartado continua aqui,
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
| VC-BUG-0001 | A obra recusada depois de nivelar e de tirar velas e tochas deixa o terreno alterado sem obra. Nada desfaz a mudança; `MaeSites` avisa o jogador e `SiteOpening` não avisa | S2 | P1 | C\*; H na frequência (o `LotLevel` valida antes) | `fabric/work/SiteOpening.java:262,267` antes das recusas `:280`, `:290` e do registro `:293` | 6 |
| VC-BUG-0002 | Tarefa reservada por aldeão em chunk descarregado fica presa | S2 | P1 | C\* (não há `ENTITY_UNLOAD`/`CHUNK_UNLOAD`); H no impacto | `WorkTime.java:113-125` | 7 |
| VC-BUG-0003 | `Task.release` lança exceção sobre tarefa que já não está segura | S3 | P3 | C no lançamento; **nenhum chamador lança hoje**; resta o risco de soltar duas vezes no mesmo passo em `SmelterWork` (`finish` em 9 pontos) e em `MinerHands` (`:286`, `:447`) | `core/task/model/Task.java:234-239`; tabela em `modules/tarefas.md` §10.1 | 6 |
| VC-BUG-0004 | A ordem das capacidades de cada profissão muda a cada execução, e a reserva pega a primeira | S3 | P1 | C\* | `Set.copyOf` em `core/worker/model/Profession.java:56`; `Set.of` em `ProfessionRegistry.java:59`; laço em `core/coordination/WorkAssignment.java:297` | 6 |
| VC-BUG-0005 | Item perdido quando o baú enche: a colheita, a tosquia e o abate só avisam e descartam | S3 | P1 | C\* | `fabric/work/FarmerChores.java:368-374`; `ShepherdWork.java:365-371`; `FlockHarvest.java:116-147`; `BenchPassives.java:207` | 6 |
| VC-BUG-0006 | A detecção roda em todo mundo com jogador, mas a colônia não guarda a dimensão | S3 | P2 | C\* no código; H no efeito (colônia "no Nether" com coordenadas do Overworld) | `fabric/event/VillageDetectionHandler.java:401-404`; `VillageAdoption.detectAround` sem guarda; `Colony` sem campo de dimensão; fila `pending` com `ChunkPos` sem mundo (`:124`) | 7 |
| VC-BUG-0007 | O construtor teleporta qualquer ser vivo que esteja no lugar do bloco, inclusive o jogador | S3 | P2 | C\* | `fabric/work/BuilderApproach.java:84-99` | 6 |
| VC-BUG-0008 | A tarefa da ronda do fazendeiro fica fora do `TaskService`, e as guardas de liberação não a veem | S3 | P2 | C; H no efeito | `fabric/work/FarmRound.java:88`; só `FarmRound.end` (`:103`) cancela | 7 |
| VC-BUG-0009 | A fase `JUMP_OUT` do pastor não tem prazo | S3 | P2 | H | `fabric/work/ShepherdHerding.java:302-304`; `ShepherdDelivery.java:100-106` | 7 |
| VC-BUG-0010 | Falso abandono: aldeão em chunk descarregado não conta como "ainda em casa" | S3 | P2 | H | `fabric/event/VillageAdoption.java:131,140` (`world.getEntity`) | 7 |
| VC-BUG-0011 | O abandono dispensa todos os trabalhadores, e o ofício pode mudar na volta (Regra 383) | S3 | P2 | C no dispensar; H no efeito | `fabric/event/VillagerLifecycleHandler.java:118-125`; oscilação admitida em `ColonyAbandonment.java:158-159` | 7 |
| VC-BUG-0012 | `ServerMemory.resetAll` não isola um resetter que lança, e `onBeforeSave` não tem proteção | S3 | P2 | C na ausência; H no efeito | `core/type/ServerMemory.java:72`; `fabric/event/ServerLifecycleHandler.java:227-233` | 9 |
| VC-BUG-0013 | `MineRestart.restart` apaga e reabre a mina sem atomicidade | S3 | P3 | H | `MineRestart.java:100-102` | 9 |
| VC-BUG-0014 | A troca de cama do construtor pode ficar pela metade | S4 | P3 | INF | `fabric/work/BuilderHome.java:119-124` | 7 |
| VC-BUG-0015 | Possível uso de `step` nulo em `MineStepDown` (SpotBugs: o campo vira `null` em `:191` e `:348` e é lido depois de chamadas) | S3 | P2 | H | `fabric/work/MineStepDown.java:180-215,403` | 7 |

## Conflitos (CONFLICT)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-CONFLICT-0001 | Calçada sobre obra aberta | — | — | **FP**: o calçador consulta `WorldPathTerrain.blocked`, que bloqueia a área da obra aberta. O resíduo foi para VC-TEST-0004 | `fabric/work/PathPaving.java:256`; `WorldPathTerrain:299-305`; `RoadPaving.java:203` | — |
| VC-CONFLICT-0002 | `HomeLeash` solta as tarefas e mantém `WorkTargets`, e o Brain reescreve o alvo antigo | S3 | P3 | C; efeito provável: atraso, não impasse | `HomeLeash.java:103-105`; `GoToWorkTargetTask.aim:111-136` | 6 |
| VC-CONFLICT-0003 | A Regra 364 diz "só o Zelador e a obra nova" mudam o terreno. Ela não cita a mina, e os escritores da mina na superfície seguem a Regra 302 | S3 | P1 | C, **D** | Regra 364 (`docs/RULES.md:411`); `MineYard`, `MineGate:205`, `MineFlooding:126,130`, `WaterMineAccess:127-138`, `MineSettling:92`, `MineStepDown:379,415` | 4 |
| VC-CONFLICT-0004 | Sem reserva de item, `ColonySupply.take` pode craftar consumindo estoque de outro ofício | S3 | P2 | H | `ChestInventoryReader:283`; `ColonySupply.craft` | 6 |
| VC-CONFLICT-0005 | A proteção "o natural nunca aparece" (ADR-028 §5, ADR-034 §9) não está ligada; o despacho faz aparecer qualquer item travado | S2 | P1 | C\* | `BiomeConstructionSupply.isNatural` só é chamado por `NaturalSupplyGameTest:28,32`; `ConstructionSupplyDispatches:184` | 4 |
| VC-CONFLICT-0006 | Itens e blocos criados sem origem física e sem ADR | S3 | P1 | C, **D** | `ClayOnRequest:31,73-76` (Regra 381 contra ADR-034 §9); `BenchYield:62-81` e `BenchPassives:207` (Regra 132); `BuildClosing.finishBySurging:58-95`; `PathSupport:102`; gelo do `WaterRescue:122`; `DesertGround:149` | 4 |
| VC-CONFLICT-0007 | Terreno escrito por quem não é Zelador nem obra nova | S3 | P2 | C, **D** | `StrayBlocks:264` por qualquer ocioso (Regra 294); `BenchUpkeep:186` (pedreiro); `FarmerTill:75`; `DesertGround:149`; `PathSupport:102` | 4 |
| VC-CONFLICT-0008 | O pastor assa carne, que é receita do fundidor (regra temporária de 02-11) | S3 | P2 | H, **D** | `FlockHarvest.java:125-148`; `ValueGoods.java:75-79` | 4 |
| VC-CONFLICT-0009 | A Regra 372 diz "ninguém é teletransportado", e há 5 caminhos de teletransporte | S4 | P2 | C, **D** (a regra vale só para a coleira?) | `BedTeleport:182`, `PenLift:62`, `RoofDescent:132`, `ClimbOutward:99`, `BuilderApproach:99` | 4 |
| VC-CONFLICT-0010 | `WALK_TARGET` escrito sem guarda de memória vazia, e o resgate na água anda sem `WalkOverride` | S3 | P2 | C no código; H no efeito | `HomeLeash:105`, `StrayBlocks:212`, `WaterRescue:99` | 6 |
| VC-CONFLICT-0011 | As regras de rua dependem do modo: a trava de 10 dias (225, 306) e o trecho verde (234) só valem em `atual`; as 388–390 só em `vizinhanca`. A etapa 4 da ADR-065 ("só `vizinhanca`") apagaria a trava | S2 | P1 | C\*, **D** | `RoadGraphBuilds.java:53`; [05 §modo](05-BUSINESS-RULES.md) | 4 |

## Produto e escopo (FEATURE)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-FEATURE-0001 | A colônia saca e guarda nos baús **do jogador** dentro da vila; o único jeito de excluir um baú é dar nome a ele na bigorna | S3 | P1 | C, **D** (Regras 45, 143, 243) | `VillageChests.java:151-193`; `VillageChestRule.java:42-68` | 15 |
| VC-FEATURE-0002 | O modo de ruas padrão é `atual`, e as Regras 388–391 (ADR-065) só valem em `vizinhanca`; a etapa 4 da ADR-065 está pendente | S2 | P1 | C\*, **D** | `data/save/GraphModeSavedData.java:19,49`; `RoadGraphBuilds.java:129-137,153` | 15 |
| VC-FEATURE-0003 | O fundidor funde de baú para baú, sem fornalha, sem combustível e sem andar | S3 | P2 | C\*, **D** | `SmelterWork.java:306-311,459`; `SmelterAdvance.java:93-94` | 15 |
| VC-FEATURE-0004 | Qualquer aldeão vivo na caixa da vila vira trabalhador, inclusive o de um trading hall do jogador | S3 | P1 | INF, **D** | `fabric/integration/VillagerScanner.java:128-157,332` | 15 |
| VC-FEATURE-0005 | O lenhador corta tronco sem copa de até 8 blocos, mesmo que seja do jogador (limite escolhido, Regra 3) | S3 | P2 | C\*, **D** | `fabric/integration/TreeHarvester.java:133-145` | 15 |

## Persistência (SAVE)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-SAVE-0001 | Cinco `PersistentState` não têm versão de esquema nem teste de migração: `WorkMarks`, `WorkMemory`, `DemandRetry`, `ProfessionPolicy` e `GraphMode`. Têm versão: `ColonySavedData` (1), `VillageBoundsSave` (3), `RoadGraphSave`, `MaeWorkStore` e `MineSave`. O `MineSave` **zera só os cortes**, não descarta a mina | S3 | P1 | C\* (texto corrigido na fase 3) | `MineSave.java:203-207`; `VillageBoundsSave.java:31` | 9 |
| VC-SAVE-0002 | `onServerStopping` sem `try/finally`: uma exceção pula a limpeza. O efeito é atenuado porque `onServerStarted` limpa de novo | S4 | P3 | C | `ServerLifecycleHandler.java:242-275`, `:69-80` | 9 |
| VC-SAVE-0003 | A fusão não move `ACTIVITY_TRACES`, nem os mapas por colônia de `VillageExpansion` e `WorkerHousingNeeds` | S4 | P3 | C | `core/coordination/ColonyMerge.java:81-125`; `VillageExpansion.java:73-88` | 9 |

## Desempenho (PERF)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-PERF-0001 | Mais de 30 handlers de tick rodam fora do `CycleCost`, sem medição | S3 | P1 | H | `evidence/2026-12-01-fase2-entrada.md` | 10 |
| VC-PERF-0002 | `WorldChunkBlockChangeMixin` roda em todo `setBlockState`; `MoveToTargetTaskMixin` envolve a busca de caminho de todo mob | S3 | P2 | H no custo | `fabric/mixin/WorldChunkBlockChangeMixin.java:23`; `MoveToTargetTaskMixin.java:28-34` | 10 |
| VC-PERF-0003 | Trabalho por tick que cresce com a população: `WaterRescue` copia `WORKERS.all()`, `VillagerMoves` percorre todos, `CropPatch` lê tudo a cada passada | S3 | P2 | H | `WaterRescue.java:54`; `VillagerMoves` `JUMP_EVERY=1`; `CropPatch.java:63,70` | 10 |

## Compatibilidade (COMPAT)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-COMPAT-0001 | `MoveToTargetTaskMixin` muda o destino de mob que não é da colônia | — | — | **FP** quanto ao destino: `legToward` devolve o alvo original. O custo foi para VC-PERF-0002 | `fabric/integration/ColonyPathing.java:174-176` (conferido) | — |
| VC-COMPAT-0002 | `HostileSpawnMixin` muda o spawn global de monstros | S3 | P2 | C | `fabric/mixin/HostileSpawnMixin.java:28-33` | 11 |
| VC-COMPAT-0003 | O mod é obrigatório no cliente: registra blocos, itens, BlockEntity e POIs. O cliente Vanilla não foi testado | S3 | P1 | INF | `fabric/content/ModContent.java:113-191`; `fabric.mod.json` `environment "*"` | 11 |

## Arquitetura e dívida (ARCH, DEBT)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-ARCH-0001 | Um ciclo de 10 pacotes, com a raiz e `fabric.*`, sustentado por 8 registros estáticos | S4 | P3 | C | [04](04-DEPENDENCY-MAP.md) | 5 |
| VC-ARCH-0002 | `LandPathNodeMakerMixin` tem lógica própria, e a regra diz que mixin só delega | S4 | P3 | C\* | `fabric/mixin/LandPathNodeMakerMixin.java:77-85` | 5 |
| VC-ARCH-0003 | `ColonyState.PRODUCTION` e `EXPANSION` estão mortos em produção: `judge` só devolve STABLE e ABANDONED | S4 | P3 | C\* | `core/colony/service/ColonyAbandonment.java:93,110`; só o leitor do save os usa (`ColonySaveReader:355-361`) | 5 |
| VC-DEBT-0001 | 386 campos estáticos mutáveis, limpos pelo `ServerMemory` | S3 | P2 | C na contagem | inventário §3 | 5, 9 |
| VC-DEBT-0002 | Código morto que ainda tem comentário ativo: `Worker.giveUpProfession` e `unassign`, `VacancyEnforcer` sem efeito, laço vazio em `dismissExtraWorkers`, `VillageGrowth.byStrip`, `RoadGraphMigration.inspect` (só usado em teste), a guarda de imobilidade do artesão e `ClientOverlayState.clear` | S4 | P3 | C\* (`VacancyEnforcer:83-85`, `CraftingWork:303-304`) | fichas trabalhador, colônia, ruas, artesãos, cliente | 5 |
| VC-DEBT-0003 | Seis classes estão no limite de 500 linhas; qualquer acréscimo quebra o `FileSizeRuleTest` | S4 | P3 | C | `StrandedEscape`, `SmelterWork`, `SurfaceGatheringWork` com 500; `LumberjackWork`, `MinerHands` com 498; `MinerWork` com 494 | 5 |
| VC-DEBT-0004 | O `EditLedger` cobre cerca de 12 dos 85 escritores de bloco, então o `block_report.py` conta menos alterações do mod do que houve | S3 | P2 | C | `modules/terreno-zelador.md` §6 | 8 |
| VC-DEBT-0005 | Os diários não têm teto de arquivo, e uma falha de escrita desliga o diário sem aviso | S4 | P3 | C | `ActionJournal.java:53,257-258`; `BlockJournal.java:35` | 10 |
| VC-DEBT-0006 | NullAway só checa os 23 pacotes `@NullMarked`, todos do `core`; `fabric`, `data` e `client` (577 tipos) ficam sem checagem de nulo, e é lá que o SpotBugs acha os caminhos nulos | S3 | P2 | C | `build.gradle:369-374` (`OnlyNullMarked`); [09](09-TECHNICAL-DEBT.md) | 5 |
| VC-DEBT-0007 | 870 imports sem uso, e nenhuma ferramenta do build reprova isso | S4 | P3 | C\* (`ConstructionReach.java:5-6`) | Checkstyle `UnusedImports`, [09](09-TECHNICAL-DEBT.md) | 5 |
| VC-DEBT-0008 | Pontos quentes: as classes do pastor (`ShepherdHerding`, cognitiva 65; `ShepherdWork`; `ShepherdPens`; `ShepherdFlock`), do mineiro (`MinerWork` + `MineDigging`: 142 commits, 67 de correção) e o `SurfaceGatheringWork` (3º no ranking, citado por 2 testes) concentram mudança e complexidade; 45% dos commits de produção são de correção | S3 | P1 | C (medido) | `machine-readable/hotspots.csv` | 5 |
| VC-DEBT-0009 | Duplicação baixa (13 blocos, 255 linhas), concentrada na família `*Patch` e em `DetourWalker` ↔ `MineStepDown` (30 linhas) | S4 | P3 | C | CPD, [09](09-TECHNICAL-DEBT.md) | 5 |

## Testes (TEST)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-TEST-0001 | GameTest instável KF-012 (`PenAccessGameTest…FourGates`). Quatro hipóteses: a vaca está com IA ligada; `FencedIn.OPENED` é global e é limpo pelos testes vizinhos; `walkThrough` não reemite a rota; chunk sem tick | S3 | P1 | C (falhou em 15 de 218 rodadas e na baseline); causa em H | `modules/prof-pastor.md` §10 | 8 |
| VC-TEST-0002 | Nenhum teste cita as 12 classes de mixin pelo nome | S3 | P2 | C | evidência da fase 2 | 8 |
| VC-TEST-0003 | O modo de ruas `regioes` não tem GameTest, `vizinhanca` tem um só, e nenhum teste compara os três modos | S3 | P2 | C | `modules/ruas.md` §9 | 8 |
| VC-TEST-0004 | Faltam GameTests para: calçador fora da obra aberta, recusa depois de nivelar, ramos de abandono do `ShepherdHerding.step` (complexidade 48) e `BuilderHome.freeBedNear` | S3 | P2 | C | fichas de construção, ruas, pastor e construtor | 8 |
| VC-TEST-0005 | A Sentinela não repete o CI: não roda `build` (Error Prone, PMD), `python -m unittest` nem `git diff --check` | S4 | P2 | C | `scripts/test_lab.py:36-56` | 8 |
| VC-TEST-0006 | Regras com código e sem asserção do comportamento: 20 sem teste, 17 com teste de parte, 34 validadas com ressalva | S3 | P2 | C (leitura) | [05](05-BUSINESS-RULES.md), coluna `reservation` da matriz | 8 |

## Segurança (SEC)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-SEC-0001 | `/vc salvar`, `blocos`, `log`, `bioma` e `dados` não exigem permissão. A Regra 346 diz que o `/vc salvar` é comando de jogador; num servidor público, qualquer um grava arquivo sem limite de frequência | S3 | P2 | C, **D** | `SnapshotCommand.java:88-89`; `BlockCommand.java:37-38`; `BiomeCheck.java:63-69` | 11 |
| VC-SEC-0002 | `/vc salvar` roda comandos de operador com nível 2 em nome de qualquer jogador; hoje são só leituras | S4 | P3 | C\* | `SnapshotCommand.java:64,147-148` | 11 |
| VC-SEC-0003 | `release.yml` aceita disparo manual em qualquer ref | S4 | P3 | H | `.github/workflows/release.yml` | 11 |

## Documentação (DOC)

| ID | Título | S | P | Estado | Evidência | Fase |
|---|---|---|---|---|---|---|
| VC-DOC-0001 | O `SYSTEM-MAP.md` está desatualizado em 9 pontos; "oito profissões" (o enum tem 9); comentários de "5 minutos" de atenção para uma constante que não existe | S4 | P2 | C | [03 §10](03-ARCHITECTURE-MAP.md) | 14 |
| VC-DOC-0002 | O javadoc de `STORAGES` diz "não é persistido", mas é | S4 | P2 | C\* | `VillageColonyMod.java:90-94` | 9 |
| VC-DOC-0003 | `RULES.md` não tem a Regra 387 | S4 | P2 | C | inventário §5 | 4 |
| VC-DOC-0004 | Comentários e regras que dizem uma coisa e o código faz outra: `ClimbPolicy:16-17`; `WorkStall:77`; Regra 151 (custo 48) contra `WATER_COST=256`; `MineLease:21` (2.400) contra `WorkRescue.LIMIT=1200`; `WorkHours:32` e Regra 18 contra `WorkClock:25`; o ID "Regra 51" usado para duas regras; ADR-034 diz "3ª tentativa" e o código usa 4; `BuilderMaterials` (4) contra 2; `BuilderPaving:32`; `FlockHarvest:25` ("três") contra 6; `FarmPlans:63` cita a Regra 52, substituída | S4 | P2 | C | fichas | 4 |
| VC-DOC-0005 | **O texto das regras ficou para trás do código** (padrão sistêmico): 5 emendas implícitas lidas como contradição (18, 59, 125, 151, 156), 9 obsoletas (13, 39, 42, 49, 54, 78, 149, 155, 164), substituídas que continuam em "Regras ativas" (323, 187 e outras), 1 duplicada (175). Absorve parte do VC-DOC-0004 | S3 | P1 | C\* | [05](05-BUSINESS-RULES.md) | 4 |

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
| Descobertas abertas | 64 |
| Falsos positivos | 2, mais 3 itens já conhecidos ou explicados |
| Confirmadas no código (C ou C\*) | 51 |
| Só hipótese ou inferência | 13 |
| Aguardam decisão do autor (D) | 12 |
| S0 / S1 / S2 / S3 / S4 | 0 / 0 / 5 / 40 / 19 |
| P1 / P2 / P3 (proposta) | 17 / 31 / 16 |
