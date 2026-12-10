# Máquina de estados — Tarefa e Job

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Leitura de código; nada foi rodado.
Base: `modules/tarefas.md` (§10.1 lista os 18 pontos de `Task.release`). Aqui: ciclo de vida, quem solta e quem espera sem prazo.

## Dois níveis

1. **`Task`** (`core/task/model/Task.java`): fila de trabalho da colônia, em memória, **não persistida** (nada em `ColonySavedData`; só `DemandRetries` sobrevive).
   Estados `TaskState` {AVAILABLE, RESERVED, EXECUTING, COMPLETED, CANCELLED}; as transições lançam `IllegalStateException` fora da ordem
   (`Task.java:172-196,234-239,264-273,280-285`). Há um observador único (`TaskTransitions.observe`, só `ActionJournal`).
2. **`Job`** de cada `*Work`: mapa `UUID -> Job` em memória com o que o aldeão está fazendo (alvo, progresso, `stall`). Dez mapas:
   `BuilderWork:112`, `CraftingWork:112`, `FarmerWork:91`, `LumberjackWork:134`, `MinerWork:148`, `ShepherdWork:76`, `SmelterWork:69`,
   `SurfaceGatheringWork:59` (todos em `fabric/work/`), mais `BuilderPaving:78` e `ShepherdDyes:56`, que **não** têm `Task`.
   A saída de um Job é `finish`/`forget` do ofício; `WorkerJobs.dropAll` chama o `forget` de 8 (`fabric/work/WorkerJobs.java:27-39`).

## Diagrama

```mermaid
stateDiagram-v2
  [*] --> AVAILABLE: TaskService.create (ColonyCycle, ConstructionPlanner, Crusher, FurnaceFeed, ItemStock, TaskChain)
  [*] --> EXECUTING: FarmRound.start (Task.create direto, fora do registro)
  AVAILABLE --> RESERVED: reserveFor (WorkAssignment.reserveOne)
  RESERVED --> EXECUTING: start (XxxWork)
  EXECUTING --> COMPLETED: complete
  RESERVED --> AVAILABLE: release (guardas, HomeLeash, fuga)
  EXECUTING --> AVAILABLE: release
  AVAILABLE --> CANCELLED: cancel (cancelSatisfied, giveUp, EmptyFlock)
  RESERVED --> CANCELLED: cancel (cancelBuildTasks, StuckPieces)
  EXECUTING --> CANCELLED: cancel
  COMPLETED --> [*]: purgeClosed
  CANCELLED --> [*]: purgeClosed
```

## Tabela de transições

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| (nada) | `ColonyCycle.requestMissing`: meta menos estoque | AVAILABLE | há mão capaz e baú; `TaskLoopGuard` não segura | `tasks.create` | `core/coordination/ColonyCycle.java:162-194,272,333` | não |
| (nada) | `ConstructionPlanner.ensureTask` | AVAILABLE (BUILD) | obra em BUILDING, sem outra BUILD aberta, `nextBlock` presente | `TASKS.create` | `fabric/work/ConstructionPlanner.java:207-245` | não |
| (nada) | `CraftsmanRequest`, `Crusher`, `FurnaceFeed`, `ItemStock`, `TaskChain.next` | AVAILABLE | cada um com a sua | `TASKS.create` | `fabric/work/CraftsmanRequest.java:143`, `Crusher.java:77`, `FurnaceFeed.java:64`, `ItemStock.java:136`, `TaskChain.java:56` | não |
| (nada) | `FarmRound.start` | EXECUTING direto | fazendeiro livre, sem tarefa | `Task.create` + `reserveFor` + `start` fora do `TaskService` | `fabric/work/FarmRound.java:80-92` | não |
| AVAILABLE | `takeOneTask`: 1ª capacidade do ofício com tarefa elegível | RESERVED | `!TaskLoopGuard.isHeld`; `canReserve`; `canReserveTask` (gate) | grava executor | `core/coordination/WorkAssignment.java:279-339`; `ColonyCycleRunner.java:426-441` | não |
| AVAILABLE | `SmelterGathers` | RESERVED | sem `WorkEligibility` | `reserveFor` direto | `fabric/work/SmelterGathers.java:109` | não |
| RESERVED | `XxxWork` começa | EXECUTING | estado certo ou lança | `start` | `Task.java:183-188` | não |
| EXECUTING | `XxxWork.finish` ok | COMPLETED | estado certo ou lança | `complete`; `TaskLoopGuard.fruitful` | `Task.java:191-196`; `core/coordination/TaskLoopGuard.java:82` | não |
| EXECUTING/RESERVED | trabalho sem resultado | AVAILABLE | `isHeld` ou lança (VC-BUG-0003) | `release(why)`; `TaskLoopGuard.fruitless` (3 falhas: espera de 2 ciclos, dobra até 60) | `Task.java:234-246`; `TaskLoopGuard.java:64-79` | não |
| RESERVED/EXECUTING | `WorkStall` 300 tiques parado | AVAILABLE + encalhe | 2º congelamento no mesmo ponto; `DROP_JOBS` no tique seguinte | `WorkerJobs.dropAll` | `fabric/work/WorkStall.java:54-110`; `StrandedWorkers.java:216,254-270` | não |
| RESERVED/EXECUTING | `*Work` estoura `STALL_LIMIT`=1200 tiques de expediente | AVAILABLE | contador do `Job`; `WorkRescue.LIMIT` | `WorkerStrikes.gaveUp` + `rest` + `finish` | `core/coordination/WorkRescue.java`; `BuilderWork.java:321-337`; `FarmerWork.java:339`; `ShepherdWork.java:274` | não |
| RESERVED/EXECUTING | `IdleWatch`: 300 amostras sem WORK/WALK | AVAILABLE | `assignedTo` não vazio; pula WALK | `rest` por tarefa + `dropAll` | `fabric/work/IdleWatch.java:40-70` | não |
| RESERVED/EXECUTING | `TaskProgressWatch`: 300 s com a mesma 1ª tarefa | AVAILABLE | só olha `tasks.getFirst()`; `progressed()` zera | `DemandRetries.recordFailure`; 2ª falha deposita o item no baú; `dropAll` | `fabric/work/TaskProgressWatch.java:49-80` | retries sim |
| RESERVED/EXECUTING | `HomeLeash`: > 48 blocos da cama | AVAILABLE | ofício não livre | `task.release` de todas, mantém `WorkTargets` | `fabric/work/HomeLeash.java:100-109` | não |
| RESERVED/EXECUTING | morte, conversão, abandono | AVAILABLE | `forget` | `releaseAllOf` | `fabric/event/VillagerLifecycleHandler.java:134-166`; `VillagerRegistration.java:285` | não |
| RESERVED/EXECUTING | `RoofDescent`: 3 voltas ao mesmo telhado | AVAILABLE | `loops >= 3` | `task.release` | `fabric/work/RoofDescent.java:89-97` | não |
| AVAILABLE | `cancelSatisfied`: falta já suprida | CANCELLED | só pedido de recurso, não peça de obra | `Task.cancel` | `core/coordination/ColonyCycle.java:207-228` | não |
| qualquer aberta | obra fechada ou largada | CANCELLED | `type == BUILD` | `BuilderWork.forget` + `WorkTargets.clear` + `cancel` | `fabric/work/WaitingWork.java:418-428`; `StuckPieces.java:62-76`; `UnsupportedClosing.java:25-60`; `fabric/event/ConstructionCancellation.java:131` | não |
| qualquer aberta | `EmptyFlock`, `SurfaceGatheringWork`, `FarmRound.end` | CANCELLED | por ofício | `cancel` | `fabric/work/EmptyFlock.java:39`; `SurfaceGatheringWork.java:314`; `FarmRound.java:103-105` | não |
| COMPLETED/CANCELLED | fim do ciclo de todas as colônias | removida | `!isOpen` | `purgeClosed` | `ColonyCycleRunner.java:157-160`; `core/task/service/TaskService.java:185-191` | — |
| qualquer | carga do save | (inexistente) | — | a fila nasce vazia; o ciclo recria os pedidos | `ColonySavedData` não guarda tarefa | — |
| colônias fundidas | `ColonyMerge` | mesma tarefa, outra colônia | — | `task.joinColony` | `core/coordination/ColonyMerge.java:102` | — |

## Guardas de tempo (quem solta e quando)

| guarda | prazo | mede | contador | arquivo:linha |
|---|---|---|---|---|
| `WorkStall` | 300 tiques | mesmo bloco, só em expediente e com chunk com tique | por `Job` | `fabric/work/WorkStall.java:41-110` |
| `WorkRescue` / `STALL_LIMIT` | 1200 tiques | sem bloco novo, árvore nova ou passo; só tiques de expediente | por `Job` | `core/coordination/WorkRescue.java`; usado em 6 `*Work` e `TreeChoice:65` |
| `IdleWatch` | 300 amostras (1/s) | estado ≠ WORK e ≠ WALK com tarefa | `WAITING` por aldeão | `fabric/work/IdleWatch.java:32-55` |
| `TaskProgressWatch` | 300 s [LIMIT_SECONDS] | 1ª tarefa sem `progressed` | `STALLED` | `fabric/work/TaskProgressWatch.java:44-62` |
| `TaskLoopGuard` | 3 falhas, depois 2 ciclos dobrando até 60 | pedido sem resultado por (colônia, tipo, alvo) | `STATES`, `CYCLES` | `core/coordination/TaskLoopGuard.java:31-91` |
| `StrandedWorkers.CLIMB_DEADLINE` | 2400 tiques | subida sem ganhar altura (só `strandBelow`) | `SINCE` | `StrandedWorkers.java:171-180` |

## Riscos de progresso

| tipo | descrição | arquivo:linha | fato/hipótese | ID do 08 |
|---|---|---|---|---|
| sem validação | `Task.release` lança se a tarefa já não está presa; soltar duas vezes no mesmo passo (`SmelterWork.finish` em 9 pontos, `MinerHands:286,447`) derrubaria o laço | `Task.java:234-239` | [FATO] lança; [HIPÓTESE] reincidência | VC-BUG-0003 |
| espera sem prazo | tarefa reservada por aldeão em chunk descarregado fica presa | `WorkTime.java:113-125` | [FATO] ausência | VC-BUG-0002 |
| espera sem prazo | `FarmRound` fica fora do `TaskService`; as guardas não a veem | `FarmRound.java:88,103` | [FATO] | VC-BUG-0008 |
| oscilação | quatro relógios com critérios diferentes; só `WorkStall` pula aldeão sem tique | `WorkStall.java:89`; `IdleWatch.java:40-55`; `TaskProgressWatch.java:60-75` | [FATO] | VC-CONFLICT-0019 |
| inalcançável | `TaskPriority.SURVIVAL` nunca é usado | `ColonyCycleRunner.java:306` | [FATO] | VC-DEBT-0010 |
| fome | a reserva escolhe só a **primeira** tarefa elegível por capacidade (`nextFor` filtra só por `TaskLoopGuard`), e depois aplica `canReserve` e o gate. Se o gate recusa a cabeça (`EmptySweeps.isWaiting`, `crusherCovers`, `SmeltInput.inChests`, `WoolGate`, `IronRest`, `HelperReach.mayStart`), a função devolve false e **não tenta a tarefa seguinte da mesma capacidade**. Ex.: `COLLECT_SURFACE_RESOURCE` de areia coberta pelo britador na frente de uma de argila; `SMELT_MATERIAL` sem insumo na frente de outra com insumo | `core/coordination/WorkAssignment.java:322-334`; `core/task/service/TaskService.java:126-137`; `ColonyCycleRunner.java:426-441` | [FATO] no código; [HIPÓTESE] no efeito em jogo | novo |
| sem validação | `TaskProgressWatch.supplyMissing` deposita no baú o item que falta (sem origem física) na 2ª falha | `TaskProgressWatch.java:66,95-111` | [FATO] | novo (relaciona-se com VC-CONFLICT-0006) |
| oscilação | `TaskLoopGuard` guarda a chave (colônia, tipo, alvo): uma chave com espera de 60 ciclos segura o pedido para todos os aldeões, e só `fruitful` ou a chegada de cru (`reviewStock`) a libera | `TaskLoopGuard.java:64-117` | [FATO] | — (comportamento projetado) |
| sem validação | `TaskProgressWatch.sample` mede só a 1ª tarefa e `dropAll` solta todas | `TaskProgressWatch.java:56,67` | [FATO] | VC-DOC (§10.2 de `modules/tarefas.md`) |
| sem validação | `CraftingWork.forget` solta só EXECUTING; `BuilderWork.forget` solta qualquer `isHeld` | `CraftingWork.java:450` | [FATO] | — (S4) |
| laço | dois `Job` (`BuilderPaving`, `ShepherdDyes`) vivem sem `Task` e fora de `WorkerJobs.dropAll`: encalhe, `IdleWatch` e morte não os limpam | `WorkerJobs.java:27-39`; `BuilderPaving.java:78`; `ShepherdDyes.java:56` | [FATO] ausência; [HIPÓTESE] efeito | novo (S4) |
