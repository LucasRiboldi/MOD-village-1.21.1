# Ordem dos eventos no tick

Commit `5c807933`. Grupo: TICK. Caminhos relativos a `src/main/java/com/villagecolony/`. Etiquetas: [FATO] (código do mod lido,
com arquivo:linha), [INFERÊNCIA] (depende do Vanilla/Fabric não lido), [HIPÓTESE], [NÃO VERIFICADO].

## Ordem do Minecraft

[NÃO VERIFICADO] A leitura do fonte Vanilla pela ferramenta `minecraft-modding get-class-source` falhou 3 vezes
(`ERR_MAPPING_NOT_APPLIED`, só decompilação disponível). A ordem abaixo é conhecimento de Yarn 1.21.1, [INFERÊNCIA]:

1. `MinecraftServer.tick` → `tickWorlds` → para cada `ServerWorld` (Overworld, Nether, End):
   `START_WORLD_TICK` → `ServerWorld.tick` → `END_WORLD_TICK`.
2. Dentro de `ServerWorld.tick`: relógio e clima, blocos agendados, raides, chunks, e a rodada de entidades
   (`entity.tick`). Para o aldeão: `VillagerEntity.mobTick` → `Brain.tick` (sensores, início e andamento das tasks) →
   navegação (`EntityNavigation.tick`) → movimento.
3. Depois de todos os mundos: `END_SERVER_TICK`.

Consequência [INFERÊNCIA]: **o `Brain` do aldeão roda antes de todo handler do mod no mesmo tique**. Tudo que o mod escreve
em `END_WORLD_TICK` e `END_SERVER_TICK` só é lido pelo `Brain` no tique seguinte. O que o mod escreve por último no tique
(posição 22 abaixo, `tickActiveServer`) é o que o `Brain` encontra. Os handlers `END_WORLD_TICK` rodam uma vez por mundo
(a maioria filtra `OVERWORLD`: `VillagerMoves.java:60`, `EveningGathering.java:58`, `IdleRoutine.java:67`); o
`END_SERVER_TICK` roda uma vez e quase todos usam só `server.getOverworld()`.

Ordem entre listeners do mesmo evento [INFERÊNCIA]: Fabric API chama na ordem de registro (fase padrão). Nenhum registro do
mod usa fase própria [FATO: nenhum `Identifier` de fase nos 39 `ServerTickEvents.*.register` achados por `grep`].

## Ordem dos handlers do mod

Ordem de registro = ordem das linhas em `VillageColonyMod.java:191-253` (`onInitialize`). `START_*_TICK` não é usado
[FATO: `grep`]. São 39 registros de tique: 26 em `END_SERVER_TICK`, 13 em `END_WORLD_TICK`.

### END_WORLD_TICK (todo mundo; filtro OVERWORLD salvo nota)

| Pos | Evento | classe:linha | Frequência | O que escreve |
|---|---|---|---|---|
| W1 | END_WORLD | `work/VillagerMoves.java:59` | pulo todo tique (`JUMP_EVERY=1`, `:32`); água a cada `WATER_EVERY` | atributo de pulo do aldeão (`setJump`) |
| W2 | END_WORLD | `work/EveningGathering.java:57` | `%100`, só na hora de reunião | `WALK_TARGET` (`:95`, só se vazio `:94`) |
| W3 | END_WORLD | `work/TerrainReport.java:40` | `%100` e depois de `AT` | log |
| W4 | END_WORLD | `work/BlockLedger.java:65` | `%100`, uma vez por dia | log, zera contadores |
| W5 | END_WORLD | `work/KeepLedger.java:48` | `%100`, após `WORK_END` | log |
| W6 | END_WORLD | `integration/ItemFlow.java:55` | `%100`, após `WORK_END` | log |
| W7 | END_WORLD | `work/VillagerDay.java:59` | `%100`, após `WORK_END` | log |
| W8 | END_WORLD | `integration/EditLedger.java:82` | `%100` | log |
| W9 | END_WORLD | `work/IdleRoutine.java:66` | `%100` (`EVERY=100`, `:42`) | `WALK_TARGET` (`:128`, só se vazio `:90`), `StrayBlocks.sweep` |
| W10 | END_WORLD | `work/LeafPassage.java:76` | `%20` (`EVERY`, `:39`) e `PATH_EVERY` | blocos: folhas |
| W11 | END_WORLD | `work/PathSupport.java:46` | `%20` (`:34`) | blocos: apoio do caminho |
| W12 | END_WORLD | `event/PlayerWorldChangeHandler.java:66` | todo tique | `PlayerGround`, `EditLedger`, `worldChanged` (lê blocos mudados pelo jogador) |
| W13 | END_WORLD | `event/VillageDetectionHandler.java:142` (`SimulatedObserver::tickForcedChunks`) | todo tique | chunks forçados da bancada |

### END_SERVER_TICK (overworld; frequência pelo relógio do mundo salvo nota)

| Pos | Evento | classe:linha | Frequência | O que escreve |
|---|---|---|---|---|
| S1 | END_SERVER | `overlay/OverlaySync.java:23` | a cada 20 chamadas (`:16`, contador próprio) | pacote ao cliente |
| S2 | END_SERVER | `overlay/RoadMapSync.java:70` | `getTicks()%40`, se há observador | pacote ao cliente |
| S3 | END_SERVER | `work/ActionJournal.java:79` | todo tique (`now`), flush `%200` | arquivo de diário |
| S4 | END_SERVER | `work/ReachMap.java:103` | `%20` | cache `RESULTS` de alcance |
| S5 | END_SERVER | `work/BuilderPaving.java:91` | `%10` | `WorkTargets` do construtor (`:182`, `:129`, `:167`, `:177`, `:195`), blocos (`clear` de planta) |
| S6 | END_SERVER | `work/PathPaving.java:82` | `%10` | blocos do caminho |
| S7 | END_SERVER | `work/BenchPassives.java:70` | `%20` | blocos/itens de bancada |
| S8 | END_SERVER | `work/BenchUpkeep.java:65` | todo tique; cache de fornalhas a cada 200 | tempo de cozimento das fornalhas |
| S9 | END_SERVER | `work/ValueGoods.java:95` | `%1200==300` | itens |
| S10 | END_SERVER | `work/BoxBeds.java:32` | `%600==150` (`EVERY=600`, `:26`) | contagem de camas na colônia |
| S11 | END_SERVER | `work/VillageDiary.java:62` | `getTicks()%200==77` | diário |
| S12 | END_SERVER | `work/VillageHelpers.java:48` | `BuildingUpkeep.tick` `%40` (`:40`); ajudantes `%1200==900` | `WALK_TARGET` (`BuildingUpkeep.java:95,114`), reserva de tarefas |
| S13 | END_SERVER | `work/GroundKeeper.java:56` | `%200==100` | blocos do chão |
| S14 | END_SERVER | `work/HomeLeash.java:44` | `%200==50` | `Task.release` (`:101`), `WALK_TARGET` (`:105`) |
| S15 | END_SERVER | `work/BuilderHome.java:45` | `%600==200` | casa do construtor |
| S16 | END_SERVER | `work/TemporarySteps.java:44` | `%200==40` | blocos: remove degraus |
| S17 | END_SERVER | `work/ProfessionWatch.java:39` | `%600==100` | leitura de ofício |
| S18 | END_SERVER | `integration/BlockJournal.java:53` | `%200==0` | arquivo |
| S19 | END_SERVER | `work/AnalyticsLog.java:38` | `getTicks()%6000==3000` | arquivo |
| S20 | END_SERVER | `work/IdleHelps.java:66` | `%10==5` | `WorkTargets` do lenhador (`:132`, `:149`) |
| S21 | END_SERVER | `work/RoadGraphRefresh.java:104` | todo tique (varredura incremental; refaz a cada 6000, `:58`) | plano do grafo, pedidos de rua |
| **S22** | END_SERVER | `event/VillageDetectionHandler.java:141` (`onServerTick :320`) | todo tique, **só se `SimulatedObserver.anyone`** (`:322`) | **o motor**: abaixo |
| S23 | END_SERVER | `command/BiomeCheck.java:56` | `getTicks()%6000` | log |
| S24 | END_SERVER | `command/SnapshotCommand.java:84` | todo tique | arquivo (fila) |
| S25 | END_SERVER | `integration/MaeSites.java:53` | todo tique (`MaeClearing.takeDue`), `%100` regiões antigas (`:466`) | obras MAE |

Não há `END_*_TICK` em `ServerLifecycleHandler`, `VillageChests`, `VillagerLifecycleHandler`, `OldChunkReceipt`, `ModContent`
[FATO: `grep`].

### S22 por dentro (`VillageDetectionHandler.java:320-339`, `:353-445`)

Ordem [FATO]:

1. `VillageFocus.attend` se `getTicks()%20==0` (`:329-331`) — atualiza quem está "atendido".
2. `tickActiveServer` (`:353`):
   1. `drainOnePending` (`:356`);
   2. `MinerWork`, `SmelterWork`, `SurfaceGatheringWork`, `ShepherdWork`, `FarmerWork`, `LumberjackWork`, `CraftingWork`,
      `BuilderWork` `.tick` (`:363-370`), **todo tique**;
   3. `StrandedEscape.tick` (`:374`): `PenEscape.tick`, `WaterRescue.tick`, `StrandedWorkers.dropMarkedJobs`,
      `ClimbOut.tick` todo tique (`StrandedEscape.java:75-84`); depois, a cada 20 (`PASS_EVERY`, `:63`): `MineReturn.record`,
      `WorkTime.sample`, `GroundPickup`, `LeafPaths`, `SweepCadence`, `HomeMove`, `BedChoice`, `pass` de cada encalhado
      (`RoofDescent.check`, `PenEscape.check`...), `NightHome`, `EscapeBackfill`, `FencedIn`;
   4. `VillageMeals.tick`, `SiteMarker.tick`, `VillageMarker.tick` (`:378-383`);
   5. contador `tickCounter` (`:385`) — **a cada 600 chamadas** (`VillageDetector.CYCLE_TICKS=600`,
      `core/colony/service/VillageDetector.java:60`) roda o ciclo longo: detecção, `updateLifecycles`, fusão e
      `ColonyCycleRunner.runColonyCycles` (`:401-436`), onde as profissões reservam tarefas e `runOngoingWork` solta quem saiu do
      expediente (`ColonyCycleRunner.java:381-392`).
3. `IdleHands.assignNow` se `getTicks()%20==0` (`:336`).

Fase do ciclo: o contador `tickCounter` só anda com jogador ou observador (`:322`); logo a fase dele **não** é alinhada a
`world.getTime()%600`, ao contrário de `BoxBeds` (`%600==150`), `ProfessionWatch` (`%600==100`) e `BuilderHome` (`%600==200`).
O alinhamento relativo entre ciclo e esses handlers muda a cada pausa [INFERÊNCIA].

## Quem sobrescreve quem

Referência: o `Brain` do tique N+1 lê o que sobrou ao fim do tique N.

| Estado | Escritores em ordem (dentro do tique) | Quem vence | Efeito |
|---|---|---|---|
| `WALK_TARGET` (remember) | `EveningGathering` W2 (guarda vazio) → `IdleRoutine` W9 (guarda vazio) → `HomeLeash` S14 (sem guarda; só profissão não-livre, `HomeLeash.java:60-65`) → `BuildingUpkeep` S12 (guarda `:113`) → [Brain N+1] `GoToWorkTargetTask.aim` (`GoToWorkTargetTask.java:126`, reescreve se difere do `WorkTargets`, `:114`) | Para quem tem `WorkTargets`: o `Brain` N+1, que apaga o destino de `HomeLeash`/`EveningGathering` ao recolocar o do trabalho. Para quem não tem: o último handler | Escritor sem guarda perde para a task de trabalho no tique seguinte |
| `WALK_TARGET` (forget) | `GoToWorkTargetTask.finishRunning` (`:99`, no `Brain`) ; `ClimbOut.tick` (`ClimbOut.java:167`, todo tique, S22) ; `PenEscape`/`RoofDescent`/`BedTeleport`/`WorkRest.release` (S22 e ciclo) | `ClimbOut` apaga depois dos escritores de S5-S21, mas o `Brain` N+1 refaz (`aim` vê o destino ausente) | Cabo de guerra por tique com quem escala se o `WorkTargets` não foi limpo (CF-TICK-02) |
| `WorkTargets` | `BuilderPaving` S5 (`%10`) → `IdleHelps` S20 (`%10==5`) → profissões em `tickActiveServer` (todo tique; ex. `MinerSteps.java:316`, `BuilderWork.java:315,367`) → `GroundPickup` (a cada 20, `GroundPickup.java:190,213`) → `GradeWork` → ciclo `ColonyCycleRunner.java:391` (limpa fora do expediente) | O último da fila: as `*Work.tick` e `StrandedEscape` (posição S22) sobrescrevem S5 e S20 no mesmo tique; `GroundPickup` vem depois das profissões | Ajudas ociosas e calçamento disputam o mesmo mapa com a tarefa real (CF-TICK-04) |
| Navegação (`startMovingTo`/`stop`) | `WaterRescue.java:99` (S22, `startMovingTo`) ; `ClimbOut.java:168`, `WorkRest.java:16`, `RoofDescent.java:86`, `BedTeleport.java:181`, `DetourWalker.java:227` (`stop`) ; Brain N+1 `MoveToTargetTask` (`ColonyPathing.legToward` via mixin) | O `Brain` N+1, se houver `WALK_TARGET`; senão o último `startMovingTo`/`stop` do S22 | Resgate de água pode ser trocado pelo caminho Vanilla (CF-TICK-03) |
| Posição (`requestTeleport`) | `DetourWalker.java:334` (em `Miner/Lumberjack/MineAccess` `.tick`) → `BuilderApproach.java:99` (`BuilderWork.tick`, move OUTROS aldeões) → `RoofDescent.java:132`, `BedTeleport.java:182`, `ClimbOutward.java:99`, `PenLift.java:62` (`StrandedEscape`) | O último a rodar; todos síncronos e relêem `getBlockPos()` ao agir | Sem corrida de dados; ver CF-TICK-05 |
| Tarefas (`Task.release/reserve`) | ciclo (reserva, a cada 600 chamadas) ; `HomeLeash.java:101` (S14, `release`) ; `*Work.tick` (`dropClosedJobs`, `JOBS.remove`) ; `StrandedWorkers.dropMarkedJobs` (`releaseAllOf`, `WorkerJobs.java:28`) ; `LumberjackWork.java:279` (sem baú) | O último a escrever no tique; mas o estado `JOBS` de cada `*Work` só limpa no tique seguinte | A tarefa solta por `HomeLeash` ainda tem `Job` vivo até o próximo `dropClosedJobs` (CF-TICK-01) |
| Blocos (`setBlockState`) | profissões em S22 (todo tique) ; `LeafPassage`/`PathSupport` (W10/W11 `%20`) ; `PathPaving`/`BuilderPaving` (S5/S6 `%10`) ; `TemporarySteps` S16 ; `GroundKeeper` S13 ; jogador (via `PlayerWorldChangeHandler` W12) | O último que escreve a posição; o mundo é a fonte da verdade | Disputa só se dois alvos coincidem; não achado caso concreto [NÃO VERIFICADO] |

### Leituras de estado desatualizado

| Leitor | Lê | Atualizado | Defasagem |
|---|---|---|---|
| S5, S7, S8, S13, S14, S15 (`colony.isAttended(now)`) | `Colony.attend` | S22 `VillageFocus.attend` a cada 20 (`VillageDetectionHandler.java:329`) | até 20 tiques; e eles rodam **antes** de S22 no mesmo tique, logo leem o do tique anterior |
| W2, W9, W3-W8 (`VillageFocus.isWorking`) | idem | idem | idem |
| profissões (`VillageChests`) | cache de baús | `VillageChests.CACHE_TICKS=20` (`integration/VillageChests.java:96,204`) | 20 tiques: baú novo ou cheio só aparece depois |
| `BenchPresence` | presença na bancada | `CACHE_TICKS=600` (`integration/BenchPresence.java:33`) | 600 tiques |
| `ColonyTorches` | tochas | `CACHE_TICKS=200` (`integration/ColonyTorches.java:41`) | 200 |
| `BenchUpkeep` S8 | `FURNACES` | recalculado a cada 200 (`BenchUpkeep.java:72`) | 200; fornalha nova fica sem aceleração |
| ciclo longo | `ReachMap.RESULTS` | S4 a cada 20 | até 20, mas o ciclo é a cada 600: leitura boa |
| `HomeLeash` S14 | `Brain` `HOME` (lido no tique atual, escrito pelo Vanilla no `Brain` já passado) | Brain | 1 tique, aceitável |
| ciclo vs `%600` (BoxBeds S10, ProfessionWatch S17, BuilderHome S15) | `Colony.observedBeds`, ofício | ciclo | fase relativa instável (contador próprio, `:385`) |
| `RoadGraphRefresh` S21 vs `PathSupport` W11 / `PathPaving` S6 | grafo de ruas | S21 todo tique, plano refeito a cada 6000 | W11 e S6 leem o plano do tique anterior; W11 roda antes de S21 |

## Conflitos

### CF-TICK-01 — `HomeLeash` manda para a cama, e o trabalho do mesmo tique apaga a ordem

- **Sistemas:** `HomeLeash` (Regra 372) × `GoToWorkTargetTask`/`*Work.tick`
- **Estado compartilhado:** `WALK_TARGET`, `WorkTargets`, `Task`
- **Condições:** aldeão de profissão não-livre (`HomeLeash.java:60-65`) a mais de `RANGE` da cama, no tique `%200==50`.
- **Fluxo:** S14 solta as tarefas (`HomeLeash.java:101`) e grava `WALK_TARGET`=cama (`:105`). Em S22 o `*Work.tick` do
  mesmo tique ainda não vê a tarefa fechada em todos os caminhos; no tique seguinte o `dropClosedJobs` chama
  `WorkTargets.clear` (ex. `LumberjackWork.java:440`, `FarmerWork.java:457`, `MinerWork.java:454`). Com `WorkTargets` vazio
  `GoToWorkTargetTask.shouldKeepRunning` falha (`GoToWorkTargetTask.java:84-90`) e `finishRunning` faz `forget(WALK_TARGET)`
  (`:98-100`).
- **Evidência:** [FATO] ordem S14 → S22 e as linhas acima. [INFERÊNCIA] se `finishRunning` roda antes ou depois de o
  `MoveToTargetTask` começar o caminho no `Brain` N+1 (Vanilla não lido; 3 tentativas falharam) — [NÃO VERIFICADO].
- **Impacto:** a volta à cama pode ser cancelada na hora; aldeão fica onde estava até o próximo `%200`.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: fazendeiro a 60 blocos da cama, avançar até `%200==50`, 3 tiques, conferir `WALK_TARGET`.
- **Invariante violado:** quem recebe ordem de volta (Regra 372) chega à cama.
- **Quem decide:** código.
- **Correção proposta:** `HomeLeash` limpar `WorkTargets` do aldeão junto com o `release`, antes de gravar `WALK_TARGET`.
- **Teste necessário:** GameTest acima; falharia se `WALK_TARGET` vazio após 3 tiques.
- **Já registrado:** novo

### CF-TICK-02 — `ClimbOut` apaga `WALK_TARGET` todo tique e a task de trabalho o repõe

- **Sistemas:** `ClimbOut`/`StrandedEscape` × `GoToWorkTargetTask`
- **Estado compartilhado:** `WALK_TARGET`, navegação, `WorkTargets`
- **Condições:** aldeão em `CLIMBS` com `WorkTargets` ainda presente (o `dropMarkedJobs` solta tarefas em `StrandedEscape.java:76`, mas
  o `WorkTargets` só sai no `dropClosedJobs` do tique seguinte).
- **Fluxo:** `Brain` N: `aim` repõe `WALK_TARGET` (`GoToWorkTargetTask.java:111-127`, porque `isAlreadyAimedAt` falha após o
  forget). S22: `ClimbOut.tick` faz `forget(WALK_TARGET)` e `navigation.stop()` (`ClimbOut.java:167-168`). Repete.
- **Evidência:** [FATO] linhas. [HIPÓTESE] custo de um A* por tique no `MoveToTargetTask` (o comentário de `:106-110` diz que
  a comparação existe para evitar isso).
- **Impacto:** custo por tique de um aldeão que sobe; durante 1-2 tiques até `dropClosedJobs`.
- **Severidade proposta:** S4
- **Como reproduzir:** aldeão encalhado com `WorkTargets` ativo; medir caminhos/tique.
- **Invariante violado:** um dono por aldeão por tique (comentário `ClimbOut.java:163-165`).
- **Quem decide:** código.
- **Correção proposta:** `ClimbOut` marcar o aldeão em `WalkOverride.hold` enquanto escala.
- **Teste necessário:** GameTest que conta chamadas de `remember(WALK_TARGET)` por tique.
- **Já registrado:** novo

### CF-TICK-03 — Resgate de água por `startMovingTo` perde para o `MoveToTarget` do `Brain`

- **Sistemas:** `WaterRescue` × `MoveToTargetTask`/`GoToWorkTargetTask`
- **Estado compartilhado:** navegação
- **Condições:** aldeão na água com `WALK_TARGET` ativo.
- **Fluxo:** S22 `WaterRescue.java:99` inicia a navegação para a margem sem tocar em `WALK_TARGET`; o `Brain` N+1 reinicia o
  caminho do `WALK_TARGET` (por `ColonyPathing.legToward`).
- **Evidência:** [FATO] `WaterRescue.java:99` não esquece `WALK_TARGET`; [INFERÊNCIA] `MoveToTargetTask` substitui o caminho.
- **Impacto:** resgate pode demorar (sem dano relatado nos 3 grupos já registrados) [NÃO VERIFICADO].
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: aldeão em lago com `WorkTargets`.
- **Invariante violado:** resgate tem prioridade (Regra 285).
- **Quem decide:** código.
- **Correção proposta:** esquecer `WALK_TARGET` e parar a navegação antes do `startMovingTo`, como `ClimbOut`.
- **Teste necessário:** GameTest acima.
- **Já registrado:** novo

### CF-TICK-04 — Ajudas ociosas e calçamento limpam o `WorkTargets` da tarefa real

- **Sistemas:** `BuilderPaving`/`IdleHelps` × `BuilderWork`/`LumberjackWork`
- **Estado compartilhado:** `WorkTargets`
- **Condições:** ciclo (a cada 600 chamadas) reserva tarefa para quem tem `JOB`/`GROVE` ativo.
- **Fluxo:** S5 (`%10`) guarda `assignedTo.isEmpty()` (`BuilderPaving.java:123`); se falha, `JOBS.remove` e
  `WorkTargets.clear(id)` (`:128-130`) — apaga o destino que `BuilderWork` acabou de pôr (`BuilderWork.java:315`). `IdleHelps`
  `stopGrove` faz `WorkTargets.clear(help.worker)` (`IdleHelps.java:149`) mesmo se o lenhador tem tarefa.
- **Evidência:** [FATO] linhas; [HIPÓTESE] `BuilderWork` repõe todo tique (menos de 10 tiques de perda); no lenhador, o
  `stopGrove` não verifica tarefa [NÃO VERIFICADO].
- **Impacto:** até 10 tiques de parada ou uma viagem refeita.
- **Severidade proposta:** S4
- **Como reproduzir:** cenário com construtor pavimentando e tarefa reservada.
- **Invariante violado:** `WorkTargets` tem um dono.
- **Quem decide:** código.
- **Correção proposta:** limpar só se `WorkTargets.of(id)` ainda é o destino da ajuda.
- **Teste necessário:** GameTest com tarefa reservada durante `JOBS`.
- **Já registrado:** novo

### CF-TICK-05 — `BuilderApproach` teletransporta outros aldeões no meio da escalada deles

- **Sistemas:** `BuilderWork` × `ClimbOut`/`DetourWalker`
- **Estado compartilhado:** posição, `Climb.moveTo`
- **Condições:** aldeão ocupando o alvo da obra (`BuilderApproach.java:92-99`).
- **Fluxo:** `BuilderWork.tick` (S22, antes de `StrandedEscape.tick`) chama `requestTeleport` e depois `ClimbOut.tick` ou
  `DetourWalker` do mesmo tique age sobre um passo calculado com a posição antiga.
- **Evidência:** [FATO] ordem `tickActiveServer :363-374`; [HIPÓTESE] `step(villager, climb, now)` não reconfere a posição.
- **Impacto:** passo descartado; sem perda persistente.
- **Severidade proposta:** S4
- **Como reproduzir:** GameTest com dois aldeões.
- **Invariante violado:** só o dono move o aldeão.
- **Quem decide:** código.
- **Correção proposta:** `BuilderApproach` pular quem está em `ClimbOut`/`StrandedWorkers`.
- **Teste necessário:** GameTest.
- **Já registrado:** novo

### CF-TICK-06 — Handlers antes de `VillageFocus.attend` leem a atenção do tique anterior; fase do ciclo solta

- **Sistemas:** S5-S20 × `VillageFocus` (S22); ciclo × `%600`
- **Estado compartilhado:** `Colony.attend`, `tickCounter`
- **Condições:** sempre.
- **Fluxo:** S14 `colony.isAttended(now)` (`HomeLeash.java:51-ish`) roda antes de `attend` (`VillageDetectionHandler.java:329`).
  `BoxBeds`/`ProfessionWatch`/`BuilderHome` usam `world.getTime()%600` e o ciclo usa `tickCounter` (`:385`).
- **Evidência:** [FATO] ordem e linhas.
- **Impacto:** 1 tique (a cada 20) de atraso na atenção; fase relativa instável: sem dano observado.
- **Severidade proposta:** S4
- **Como reproduzir:** n/a (leitura).
- **Invariante violado:** nenhum declarado.
- **Quem decide:** código.
- **Correção proposta:** documentar, ou mover `attend` para o começo (`START_SERVER_TICK`).
- **Teste necessário:** nenhum.
- **Já registrado:** novo

### Cenários sem conflito

- Teleportes (`RoofDescent`, `BedTeleport`, `PenLift`, `ClimbOutward`, `DetourWalker`): todos síncronos em S22, leem
  `getBlockPos()` ao agir; ficam em CF-TICK-05 só para o caso de `BuilderApproach`.
- `IdleRoutine` e `EveningGathering` gravam `WALK_TARGET` só se vazio (`IdleRoutine.java:90`, `EveningGathering.java:94`):
  protegidos contra sobrescrever o trabalho.

## Resumo

| ID | Sistemas | Status | Severidade | Já registrado |
|---|---|---|---|---|
| CF-TICK-01 | HomeLeash × GoToWorkTargetTask/Work.tick | [INFERÊNCIA] (Vanilla não lido) | S3 | novo |
| CF-TICK-02 | ClimbOut × GoToWorkTargetTask | [FATO] ordem, [HIPÓTESE] custo | S4 | novo |
| CF-TICK-03 | WaterRescue × MoveToTargetTask | [INFERÊNCIA] | S3 | novo |
| CF-TICK-04 | BuilderPaving/IdleHelps × BuilderWork/LumberjackWork | [HIPÓTESE] | S4 | novo |
| CF-TICK-05 | BuilderApproach × ClimbOut/DetourWalker | [HIPÓTESE] | S4 | novo |
| CF-TICK-06 | atenção e fase do ciclo | [FATO] | S4 | novo |
