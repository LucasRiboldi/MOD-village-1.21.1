# Ficha — Tarefas e coordenação

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Nome: Tarefas e coordenação (fila de tarefas, ciclo da colônia, distribuição de trabalho, travas de reserva).
Pacotes: `core/task/{model,service}`, `core/coordination`, mais criadores e liberadores em `fabric/work`.
Classes principais [FATO]: `Task` (307 linhas), `TaskState` (5 estados), `TaskTransitions`, `TaskPriority` (4 níveis),
`TaskType` (14 tipos), `TaskService` (210), `ColonyCycle` (435), `WorkAssignment` (340), `ReservationGate` (48),
`TaskLoopGuard` (138), `WorkEligibility` (41), `StandingWork` (79), `WorkRescue` (27), `WorkClock` (66);
fora do core: `ConstructionPlanner`, `CraftsmanRequest`, `Crusher`, `FurnaceFeed`, `ItemStock`, `TaskChain`,
`SmelterGathers`, `WorkerJobs`, `TaskProgressWatch`.
Total de tipos `core/task`: 10 arquivos; `core/coordination`: 40 arquivos. [FATO por `ls`.]

## 2. Objetivo e responsabilidade
Transforma faltas da colônia (obra, estoque, comida, lã) em tarefas, entrega cada uma a um trabalhador capaz, e a devolve à
fila quando ele desiste, morre ou espera demais. Garante uma tarefa por executor e que pedido sem resultado não gire em laço.
**Não é dele**: executar a tarefa (cada `XxxWork`), decidir ofício (ver `trabalhador.md`), medir tempo (`WorkTime`).

## 3. Arquitetura interna
- Modelo: `Task` é máquina de estados de 5 estados (`TaskState.java:19-31`); `TaskTransitions.moved` avisa um observador único
  (`TaskTransitions.java:23-40`; só `ActionJournal.java:86` observa).
- Serviço: `TaskService` guarda um mapa de tarefas; `availableFor`, `nextFor`, `assignedTo`, `releaseAllOf`, `purgeClosed`.
- Núcleo de decisão (`core/coordination`): `ColonyCycle.run` cancela pedidos satisfeitos, pede o que falta e distribui via
  `WorkAssignment.assign` (`ColonyCycle.java:162-194`).
- Travas: `ReservationGate.of(type)` diz qual trava vale (`ReservationGate.java:~40`); a resposta ao mundo é
  `ColonyCycleRunner.canReserveTask` (`fabric/event/ColonyCycleRunner.java:426`). `WorkEligibility.canReserve` exige não
  encalhado, sem descanso e com baú (`WorkEligibility.java:~30`). `TaskLoopGuard` segura pedido sem resultado.
- Borda: criadores de tarefa e liberadores ficam em `fabric/work` (ver 4).

```mermaid
stateDiagram-v2
  [*] --> AVAILABLE: TaskService.create
  AVAILABLE --> RESERVED: reserveFor (WorkAssignment:336)
  RESERVED --> EXECUTING: start
  EXECUTING --> COMPLETED: complete
  RESERVED --> AVAILABLE: release
  EXECUTING --> AVAILABLE: release
  AVAILABLE --> CANCELLED: cancel
  RESERVED --> CANCELLED: cancel
  EXECUTING --> CANCELLED: cancel
```

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `Task.reserveFor` (`core/task/model/Task.java:172`) | `WorkAssignment.reserveOne:336`, `SmelterGathers:109`, `FarmRound:90` | AVAILABLE -> RESERVED; lança se não AVAILABLE | grava executor |
| `Task.start/complete` (`:183`, `:191`) | cada `XxxWork` | RESERVED -> EXECUTING -> COMPLETED; lançam se estado errado | — |
| `Task.isHeld` (`:213`) | ver 10 | RESERVED ou EXECUTING | — |
| `Task.release(String)` (`:234`) | 18 pontos (ver 10.1) | Volta a AVAILABLE; **lança** `IllegalStateException` se `!isHeld` | zera executor, grava motivo |
| `Task.cancel` (`:264`) | `ColonyCycle.cancelSatisfied`, `EmptyFlock:39`, `FarmRound:104` | Tudo menos COMPLETED vira CANCELLED | — |
| `TaskService.releaseAllOf` (`core/task/service/TaskService.java:164`) | `WorkerJobs:28`, `VillagerLifecycleHandler:143`, `VillagerRegistration:285` | Solta o que `assignedTo` achar | muda N tarefas |
| `TaskService.assignedTo` (`:141`) | ~dezenas | `isOpen && executor == worker` | — |
| `ColonyCycle.run` (`core/coordination/ColonyCycle.java:162`) | `ColonyCycleRunner` (~`:327`) | Meta - estoque = falta; cria pedidos; distribui | cria/cancela tarefas |
| `ColonyCycle.requestMissing` (`:272`, cria em `:333`) | `run` | Abre tarefa só se há mão capaz e baú | `tasks.create` |
| `WorkAssignment.takeOneTask` (`:279`) | `assign:166` | Para cada capacidade do ofício (ordem de `Set`), tenta reservar | `reserveFor` |
| `WorkAssignment.reserveOne` (`:313`) | `takeOneTask` | `nextFor` sem pedido em espera + elegibilidade + trava | `reserveFor:336` |
| `TaskLoopGuard.fruitless/fruitful/isHeld` (`:64`, `:82`, `:87`) | `TaskOutcome`, `SmelterFallback.letGo`, `WorkAssignment:322` | 3 falhas -> espera de 2 ciclos, dobrando até 60 | só memória (`STATES`) |
| `WorkerJobs.dropAll` (`fabric/work/WorkerJobs.java:27`) | `IdleWatch:63`, `TaskProgressWatch:67`, `StrandedWorkers:260` | `releaseAllOf` + `forget` de 8 ofícios | — |
| `ConstructionPlanner.ensureTask` (`fabric/work/ConstructionPlanner.java:207`; cria `:235`) | `:332,:362,:369`, `LampPostWork:68`, `SiteOpening:320` | Uma BUILD aberta por vez, só em `BUILDING` | `TASKS.create` |
| `CraftsmanRequest` (`fabric/work/CraftsmanRequest.java:143`) | planejador de obra | Pede peça de obra se há mão e ingrediente | `TASKS.create` |
| `Crusher` (`:77`), `FurnaceFeed` (`:64`), `ItemStock` (`:136`), `TaskChain.next` (`:56`) | ciclo / `finish` | Pedidos de britar, fundir, estocar e encadear | `TASKS.create` |
| `FarmRound.start` (`fabric/work/FarmRound.java:88`) | tick | `Task.create` **direto**, sem passar por `TaskService` | tarefa fora do registro |

## 5. Estados
- `AVAILABLE`, `RESERVED`, `EXECUTING`, `COMPLETED`, `CANCELLED` (`TaskState.java:19-31`). `isOpen` = não COMPLETED nem
  CANCELLED (`:34`).
- Transições legais: ver diagrama. `reserveFor` exige AVAILABLE (`Task.java:172`), `start` RESERVED, `complete` EXECUTING,
  `release` RESERVED ou EXECUTING, `cancel` tudo menos COMPLETED.
- Em memória: toda a fila (`TaskService`), `TaskLoopGuard.STATES/CYCLES`, `TaskProgressWatch.STALLED`.
  Persistido: [INFERÊNCIA] nada da fila; `Task.java` comenta que tarefas "não são persistidas" (`TaskService` javadoc
  `purgeClosed`). `TaskProgressWatch.retries` sim (`DemandRetries`).

## 6. Entradas e saídas
Lê: estoque (`ResourceTally`), metas (`ColonyGoals`), trabalhadores, baús, mundo (via predicados). Escreve: tarefas,
descansos do `Worker` (`rest`), `ActionJournal` (observador), logs `VC_TASK_PROGRESS`, `Supplies.record`.

## 7. Dependências
Depende de: `core/worker` (`Worker`, `ProfessionRegistry`), `core/type` (`Capability`, `ResourceType`), `core/storage`.
Dependem dele: todos os `XxxWork`, `ColonyCycleRunner`, `HomeLeash`, `RoofDescent`, `IdleWatch`, `StrandedWorkers`,
`VillagerLifecycleHandler`.

## 8. Regras
| Regra | Resumo | Onde o código cita |
|---|---|---|
| 02-11 | Nenhuma profissão faz atividade de outra | `WorkAssignment.takeOneTask:279` filtra pelas capacidades do ofício |
| 14 | Vaga do ajudante não é a tarefa da obra | `ConstructionPlanner.java:206-207` |
| 128 | 300 s sem progresso solta a tarefa | `IdleWatch`, `TaskProgressWatch` (ver `trabalhador.md`) |
| 191 | 3 fechamentos sem peça seguram o pedido | `TaskLoopGuard.java:23-31`, `WorkAssignment.java:322` |
| 190 | Fundidor larga cru preso na reserva | `SmelterGathers.java:70-78` |
| 339 | Fundidor solta pedido impossível | `SmelterFallback.java:70-81` |
| 372 | Coleira da cama solta tarefas | `HomeLeash.java:104` |
| 362 | Descida em laço solta a tarefa | `RoofDescent.java:93` |
| 333 | Ronda da roça não pune o fazendeiro | `FarmerWork.java:422`, `FarmRound` |
| 308 | Fundição para na quantidade pedida | `SmelterWork.java:~265` (`SmeltDone`) |
| 48 | Recolher item caído | fora desta ficha |

Nenhuma dada como implementada só pela citação.

## 9. Testes
Unitários: `TaskTest` (`:85,:135,:184` verificam que `release` fora de RESERVED/EXECUTING lança), `TaskTransitionsTest`,
`TaskPriorityTest`, `TaskServiceTest`, `ColonyCycleTest`, `WorkAssignmentTest`, `WorkAssignmentBetweenCyclesTest`,
`ReservationGateTest`, `TaskLoopGuardTest`, `WorkRescueTest`, `StandingWorkTest`, `ProfessionResponsibilityTest`,
`FarmerChainTest`, `fabric/work/TaskChainTest`, `ConstructionPlannerReachTest`, `SmelterFallbackTest`.
GameTests: `FarmRoundGameTest`, `CrusherGameTest`, `FurnaceFeedGameTest`, `ItemStockGameTest`, `SmelterGathersGameTest`,
`SmelterFallbackGameTest`, `HomeLeashGameTest`, `RoofDescentGameTest`, `IdleWatchGameTest`.
Não coberto [FATO por busca]: nenhum teste leva `Builder/Crafting/Lumberjack/Miner/Shepherd/SmelterWork` a um segundo
`release` na mesma tarefa; só o `TaskTest` prova que o núcleo lança. `TaskProgressWatch` e `WorkerJobs` não têm teste
com o próprio nome [NÃO VERIFICADO além do nome].

## 10. Riscos, problemas e conflitos

### 10.1 Chamadores de `Task.release(...)` (VC-BUG-0003)
`Task.release` lança se `!isHeld()` (`Task.java:234-239`). `isHeld` = RESERVED ou EXECUTING (`:213`). Todo `isOngoing`
local é igual a `isHeld` (RESERVED ou EXECUTING) em Crafting `:463`, Farmer `:446`, Lumberjack `:426`, Miner `:443`,
Shepherd `:457`, Smelter `:487`, Surface `:427`; **só o do construtor difere** (`BuilderWork.java:494`: "não COMPLETED nem
CANCELLED", aceita AVAILABLE) e por isso ele usa `isHeld` explícito.

| # | Chamador (arquivo:linha) | Quando | Confere isHeld: sim/não | Guarda que o protege |
|---|---|---|---|---|
| 1 | `core/task/service/TaskService.java:168` (`releaseAllOf`) | worker some / `dropAll` | **sim (implícito)** | `assignedTo` filtra `isOpen` e executor; AVAILABLE tem executor nulo |
| 2 | `fabric/work/BuilderWork.java:468` (`finish`) | obra parou | **sim** | `isHeld` em `:467` |
| 3 | `BuilderWork.java:485` (`forget`) | construtor saiu | **sim** | `isHeld` em `:484` |
| 4 | `FarmerWork.java:437` (`giveUp`) | não chega à lavoura | **sim** | `isHeld` em `:436` |
| 5 | `SurfaceGatheringWork.java:420` (`finish`) | coleta parou | **sim (equivalente)** | `isOngoing` em `:419` (= isHeld) |
| 6 | `HomeLeash.java:104` (`bringBack`) | longe da cama, Regra 372 | **sim (implícito)** | itera `assignedTo` |
| 7 | `RoofDescent.java:93` | 3a volta ao mesmo telhado | **sim (implícito)** | itera `assignedTo` |
| 8 | `CraftingWork.java:276` (`step`) | sem baú | não | guarda no início do `step` `:269` (`isOngoing`) |
| 9 | `CraftingWork.java:454` (`forget`) | artesão saiu | não, mas **mais estrito** | exige `state()==EXECUTING` `:453`; deixa RESERVED sem soltar |
| 10 | `LumberjackWork.java:333` (`step`) | sem baú | não | guarda `:283` |
| 11 | `TreeChoice.java:341` (`giveUp`) | desiste da árvore | não | guarda `LumberjackWork:283`; chamado de `:385,:389,:395` |
| 12 | `MinerHands.java:286` (`waitForStorage`) | baú cheio | não | guarda `MinerWork:323` [INFERÊNCIA: chamado de `MinerHands:219`] |
| 13 | `MinerHands.java:447` (`giveUp`) | não alcança a pedra | não | guarda `MinerWork:323`; chamado de `MinerSteps:367` |
| 14 | `ShepherdWork.java:451` (`giveUp`) | não alcança a ovelha | não | guarda `:217`; chamado de `:275` |
| 15 | `EmptyFlock.java:41` (`endSearch`) | busca vazia | não | guarda `ShepherdWork:217`; chamado de `:439` |
| 16 | `SmelterWork.java:484` (`finish`) | fundição para | não | guarda `:154`; 9 chamadas internas `:188-464` |
| 17 | `SmelterFallback.java:80` (`letGo`) | cru ausente, Regra 339 | não | guarda `SmelterWork:154`; chamado de `:275` |
| 18 | `SmelterGathers.java:50,76,85,108` (`handOff`) | larga fornalha | não | guarda `SmelterWork:154`; chamado de `:269` |

**Veredito sobre VC-BUG-0003** [FATO sobre o código; HIPÓTESE sobre o efeito em jogo]: o `release` lança sem proteção
local em 11 pontos de chamada (linhas 8-18 da tabela, todos "não"). O que os protege é uma guarda no início do `step` do ofício
(`isOngoing` = `isHeld`), válida **enquanto não houver segunda liberação no mesmo `step`**. Caminhos de risco restantes:
(a) `SmelterWork.finish` é chamado em 9 pontos (`SmelterWork.java:188-464`) e `handOff`/`letGo` soltam a mesma tarefa;
um `finish` seguido de outro caminho no mesmo tique lançaria [NÃO VERIFICADO: não li o corpo inteiro do `step`];
(b) `MinerHands.waitForStorage` e `MinerHands.giveUp` têm cada um seu `release` e podem encadear num `step` [NÃO
VERIFICADO]; (c) tarefa de ronda da roça (`FarmRound.java:88`) nasce fora de `TaskService`, então `releaseAllOf`,
`HomeLeash` e `RoofDescent` nunca a veem [FATO]; `FarmerWork.giveUp` guarda por `isHeld`, o que a protege. O comentário
`FarmerWork.java:249` registra o crash real de 2026-09-05 e `BuilderWork.java:450-461` o de 2026-08-25; os dois ficaram
protegidos por `isHeld`, os outros ofícios por `isOngoing`.
Lançadores reais hoje: **nenhum confirmado**. Reduziria o risco trocar o guarda por `if (task.isHeld())` dentro de uma
única função de liberação (hipótese de correção, sem decisão).

### 10.2 Outros achados
1. [FATO] Capacidades iteradas em `Set` (`WorkAssignment.java:297` sobre `Profession.capabilities`, `Profession.java:56`):
   ordem não determinística entre execuções, afeta fundidor, pastor, fazendeiro. S3. (também em `trabalhador.md`)
2. [FATO] `FarmRound` cria `Task` fora do registro (`FarmRound.java:88`) e a cancela em `end` (`:103-105`). Por isso
   `WorkerJobs.dropAll`, `IdleWatch.letGo`, `HomeLeash` não soltam a ronda. [HIPÓTESE] ronda presa até `FarmRound.end`. S3.
3. [FATO] `CraftingWork.forget` (`:453`) só solta EXECUTING; `BuilderWork.forget` solta qualquer `isHeld`. Em `dropAll`
   a ordem `releaseAllOf` antes de `forget` esconde a diferença. S4.
4. [FATO] `TaskProgressWatch.sample` mede só `tasks.getFirst()` (`:56`) e `dropAll` solta todas. S4.
5. [FATO] `TaskTransitions` guarda **um** observador (`TaskTransitions.java:25`, `observe` troca o anterior); só
   `ActionJournal` registra hoje. Segundo observador apagaria o primeiro. S4.
6. [FATO] Já em `../08-FINDINGS.md`: **VC-BUG-0003** (release lança), VC-CONFLICT-0002 (`HomeLeash` mantém `WorkTargets`),
   VC-CONFLICT-0004 (sem reserva de item entre ofícios), VC-PERF-0001.
7. [INFERÊNCIA] `SmelterGathers` pega `gather.reserveFor` direto (`:109`), sem passar por `WorkEligibility.canReserve`
   (descanso, baú). A capacidade é do fundidor (`ProfessionRegistry.java:44-45`), logo não viola a regra de 02-11, mas
   ignora o descanso de `COLLECT_SURFACE_RESOURCE`. S4.

## 11. Limitações desta ficha
Não li o corpo de `ColonyCycle.requestMissing`, `cancelSatisfied`, `ItemStock`, `Crusher`, `FurnaceFeed`,
`ColonyCycleRunner.canReserveTask`, `TaskOutcome`, `DemandRetries`, nem `SmelterWork.step` por inteiro. Ordem de
prioridade de `availableFor` não confirmada. Não rodei testes.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Teste automatizado que chame a liberação duas vezes na mesma tarefa por ofício (mineiro, fundidor, lenhador, pastor,
   artesão) e termine sem exceção; ou prova de que a segunda é inatingível.
2. `grep "task.release("` em `fabric/work` só em uma função única que confere `isHeld` (ou todos os 11 "não" com guarda
   documentada).
3. Playtest de 3 dias sem `Cannot release a task that is` no `latest.log`.
4. Ordem de capacidades por ofício fixa e coberta por teste.
5. `FarmRound` ou entra em `TaskService` ou tem teste de que `dropAll` encerra a ronda.
6. `scripts/test_lab.py` verde com o Sentinela; `python scripts/rule_coverage.py` sem regra 191/339/372 sem teste.
