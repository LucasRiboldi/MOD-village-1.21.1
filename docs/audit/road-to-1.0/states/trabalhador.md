# Máquina de estados — Trabalhador

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Leitura de código; nada foi rodado.
Reaproveita `conflicts/ia-navegacao.md` ("Máquina de estados do trabalhador com resgates") e `modules/trabalhador.md`, com correções.

## Eixos (o aldeão tem vários estados ao mesmo tempo)

1. **Registro:** inexistente, registrado sem ofício, com ofício. `Worker.assign` só vai de nulo a ofício (`core/worker/model/Worker.java:230-236`).
   `unassign` (`:239`) e `giveUpProfession` (`:264`) não têm chamador de produção (VC-DEBT-0002). O ofício volta do save (`ColonySaveReader:312` [INFERÊNCIA]).
2. **Relógio:** expediente `floorMod(t,24000) < 10000` (`core/coordination/WorkClock.java:48`), reunião 10000-11000
   (`fabric/work/EveningGathering.java:57-59`), noite/cama. `WorkHours.isWorkTime` ainda exclui criança, PANIC e HIDE (`fabric/brain/WorkHours.java:52-62`).
3. **Medição** (`WorkTime.State`, só amostra, não comanda): WORK, WALK, WAIT, BLOCKED, IDLE, STRANDED e OFF (`fabric/work/WorkTime.java:103-126,197-231`).
4. **Encalhe:** `Worker.stranded` (booleano em memória, `Worker.java:380-392`) + mapas em `StrandedWorkers` (`fabric/work/StrandedWorkers.java`).
5. **Descanso por capacidade:** `Worker.rest` (`Worker.java:342-350`), `isResting`, impede reserva (`core/coordination/WorkEligibility.java:37-39`).
6. **Tarefa e Job:** ver `tarefa.md`.

Nada disto, exceto o ofício, é persistido: após a carga o trabalhador volta livre, sem descanso, sem encalhe.

## Diagrama (eixo de resgate, o que importa para progresso)

```mermaid
stateDiagram-v2
  [*] --> Registrado: VillagerScanner (colônia não ABANDONED)
  Registrado --> SemOficio: sem vaga
  Registrado --> Livre: ProfessionAssigner.assign
  SemOficio --> Livre: vaga aparece
  Livre --> Trabalhando: reserveFor + GoToWorkTargetTask
  Trabalhando --> Livre: complete / release / IdleWatch / TaskProgressWatch / HomeLeash
  Trabalhando --> Congelado: WorkStall 300 tiques parado
  Congelado --> Encalhado: 2º congelamento a até 2 blocos (frozeAt)
  Trabalhando --> Encalhado: mineiro abaixo do caminho (strandBelow)
  Livre --> NoCurral: PenEscape.check
  Trabalhando --> NoCurral: PenEscape.check, exceto pastor conduzindo
  NoCurral --> Encalhado: strandKeepingWork / strandNow
  Encalhado --> Subindo: ClimbOut.pass (MineReturn, STAIRS, TUNNEL, OUTWARD)
  Encalhado --> NoTelhado: RoofDescent.check
  NoTelhado --> Encalhado: pulo/descida feito
  Subindo --> Livre: isOut + mayLeaveAt / climbGaveUp
  Subindo --> Teleportado: 5 tentativas / sem degrau natural / boxed in
  Teleportado --> Livre: BedTeleport.land (release)
  Livre --> NaAgua: WaterRescue 200 tiques
  NaAgua --> Livre: pousou
  Livre --> VoltandoACama: HomeLeash 200 tiques, > 48 blocos
  Livre --> VoltandoACama: NightHome, sem caminho
  Trabalhando --> ForaDoExpediente: tique 10000, PANIC, HIDE
  ForaDoExpediente --> Reuniao: 10000-11000
  Reuniao --> Dormindo
  Dormindo --> Livre: amanhecer
  Livre --> [*]: morte, conversão, colônia ABANDONED (forget)
  Encalhado --> [*]: worker removido (StrandedWorkers.forget)
```

## Tabela de transições

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| inexistente | `VillagerScanner.scan` | registrado | colônia não ABANDONED; aldeão vivo na caixa | cria `Worker`, baú | `fabric/event/VillagerRegistration.java:113-130`; `fabric/integration/VillagerScanner.java:128-157` | ofício sim |
| sem ofício | `ProfessionAssigner.assignPass` | com ofício | vaga por fundação/crescimento; `!isBetweenTrades` | `Worker.assign` | `core/worker/service/ProfessionAssigner.java:174-188,428` | sim |
| com ofício | morte ou conversão | removido | evento | `releaseAllOf`, `WorkTargets.clear`, 8 `forget`, libera baú | `fabric/event/VillagerLifecycleHandler.java:49-59,98,134-166` | sim (some) |
| com ofício | colônia vira ABANDONED | removido | `was != ABANDONED` | idem para toda a colônia | `VillagerLifecycleHandler.java:102-125` | sim |
| livre | `takeOneTask` reserva | trabalhando | `canReserve`: não encalhado, sem descanso, com baú | `Task.reserveFor` | `core/coordination/WorkAssignment.java:279-339`; `WorkEligibility.java:37-39` | não |
| trabalhando | alvo fora do alcance | andando (WALK) | `GoToWorkTargetTask.aim` | escreve `WALK_TARGET` | `fabric/brain/GoToWorkTargetTask.java:111-136` | não |
| qualquer em expediente | parado 300 tiques no mesmo bloco, `shouldTickEntity` | congelado | `WorkHours.isWorkTime`; chunk com tique | `StrandedWorkers.frozeAt` | `fabric/work/WorkStall.java:54-110` | não |
| congelado | 2º congelamento a ≤2 blocos | encalhado | `!STRANDED.containsKey` | `Worker.strand`, `DROP_JOBS`, `PINNED`, traço `WAITING` | `StrandedWorkers.java:103,216` | não |
| trabalhando (mineiro) | abaixo do caminho | encalhado | `RESTING` não vigente | `WAYS`, `STARTS`, `SINCE` | `fabric/work/MinerSteps.java:380`; `StrandedWorkers.java:151` | não |
| qualquer | curral fechado | no curral (ESCAPES) | `PenEscape.check`: não conduz rebanho, cerca perto, sem graça do pastor | `WalkOverride.hold`; com portão `strandKeepingWork`, sem portão `strandNow` | `fabric/work/PenEscape.java:182-258` | não |
| no curral | `isOut` | livre | de pé, fora do alcance e da cerca | `finish`, fecha portões | `PenEscape.java:279-291,395-403,445-457` | não |
| no curral | todas as saídas falham | recomeça | `PenLift.failedRound` ≥ ROUNDS levanta por cima; senão nova rodada | teleporte | `PenEscape.java:405-423`; `fabric/work/PenLift.java:44-75` | não |
| encalhado | `pass` a cada tique do laço | subindo | `VillageFocus.isWorking`; entidade viva | `ClimbOut.pass`, `MineReturn.pass` primeiro | `fabric/work/StrandedEscape.java:121-190`; `ClimbOut.java:179-221` | não |
| subindo | `climbGaveUp` (2400 tiques sem ganhar altura, só se `SINCE` existe) | livre | `now - since ≥ CLIMB_DEADLINE`; `RESTING` 6000 | `letGo` | `StrandedEscape.java:156-159`; `StrandedWorkers.java:171` | não |
| subindo | `isOut` e `mayLeaveAt` | livre | altura do caminho alcançada; fora de `PINNED` | `release`, `ClimbOut.finish`, `EscapeBackfill.begin` | `StrandedEscape.java:165-173,195-215` | não |
| subindo | 5 tentativas no mesmo lugar | teleportado à cama ou à vila | `BedTeleport.tooManyAttempts` (não mineiro); mineiro vai a OUTWARD | `requestTeleport`, `release`, `ClimbOut.finish` | `ClimbOut.java:195-201`; `BedTeleport.java:81-92,176-202` | não |
| subindo | sem degrau natural, não-mineiro | teleportado, ou solto se sem cama | `ClimbPolicy.giveUp` | `toSafety`; senão `release` | `fabric/work/ClimbPolicy.java:42-66` | não |
| subindo (OUTWARD) | boxed in e `noGain ≥ TUNNEL_PASSES` | teleportado | `toSafety` precisa de cama ou centro carregado | senão nada acontece | `fabric/work/ClimbOutward.java:77-88` | não |
| encalhado | em telhado | descido | `onARoof`, `groundNear` | pulo até 3 vezes, depois `requestTeleport`; 3 voltas soltam a tarefa | `fabric/work/RoofDescent.java:70-141` | não |
| qualquer | na água 200 tiques | busca margem | céu aberto, sem pouso | `startMovingTo` a cada 40; após +200 gelo, até 6 | `fabric/work/WaterRescue.java:65-126` | não |
| qualquer | a mais de 48 blocos da cama a cada 200 tiques | voltando à cama | colônia ACTIVE e atendida; ofício não é livre | `Task.release` de todas, escreve `WALK_TARGET` | `fabric/work/HomeLeash.java:43-109` | não |
| qualquer | noite, sem caminho até a cama em 2 checagens | teleportado à cama | `hasPathHome` falso 2 vezes, parado | `BedTeleport.toBed` | `fabric/work/NightHome.java:72-137` | não |
| com tarefa | 300 amostras sem WORK/WALK | solto, com descanso | `IdleWatch` | `rest` + `WorkerJobs.dropAll` | `fabric/work/IdleWatch.java:40-70` | não |
| com tarefa | 300 s sem progresso na 1ª tarefa | solto | `TaskProgressWatch`; 2ª falha abastece o baú | `recordFailure`, `supplyMissing`, `dropAll` | `fabric/work/TaskProgressWatch.java:49-75` | retries sim (`DemandRetries`) |
| qualquer | tique 10000, PANIC ou HIDE | fora do expediente | `WorkHours` | medição OFF; tarefas continuam reservadas | `WorkHours.java:52-62`; `WorkTime.java:113-126` | não |
| fora do expediente | 10000-11000 | reunião | `EveningGathering` | — | `fabric/work/EveningGathering.java:57-59` | não |
| encalhado | worker removido do registro | esquecido | `WORKERS.find` vazio | `forget` de 4 mapas | `StrandedEscape.java:123-131` | — |

## Riscos de progresso

| tipo | descrição | arquivo:linha | fato/hipótese | ID do 08 |
|---|---|---|---|---|
| sem saída | pastor em `JUMP_OUT`: sem prazo, `PenEscape.check` o ignora (`isHerding`), só os timers soltam a tarefa | `ShepherdHerding.java:302-304`; `PenEscape.java:185` | [FATO] | VC-BUG-0009 |
| oscilação | `HomeLeash` solta a tarefa e mantém `WorkTargets`; o Brain reescreve o alvo antigo | `HomeLeash.java:103-105`; `GoToWorkTargetTask.java:111-136` | [FATO] | VC-CONFLICT-0002 |
| oscilação | `WaterRescue`, `HomeLeash`, `StrayBlocks` escrevem `WALK_TARGET` sem `WalkOverride` | `WaterRescue.java:99`; `HomeLeash.java:105` | [FATO]/[HIPÓTESE] | VC-CONFLICT-0010 |
| laço | teleporte à cama não solta a tarefa nem zera por aldeão; reatribuída, volta ao mesmo buraco | `BedTeleport.java:176-202` | [HIPÓTESE] | VC-BUG-0017 |
| oscilação | `ClimbOut.tick` zera `WALK_TARGET` e para a navegação a cada tique, contra a tarefa mantida em `strandKeepingWork` | `ClimbOut.java:150-175`; `PenEscape.java:241-242` | [FATO]/[HIPÓTESE] | CF-IA-13 (em `conflicts/`) |
| sem validação | `ClimbOut` e `HomeLeash` mexem no destino sem olhar PANIC/HIDE | `ClimbOut.java:154-170`; `HomeLeash.java:80-94` | [FATO] | VC-CONFLICT-0021 |
| espera sem prazo | tarefa reservada por aldeão em chunk descarregado fica presa (sem `ENTITY_UNLOAD`) | `WorkTime.java:113-125` | [FATO] ausência | VC-BUG-0002 |
| sem saída | `ClimbOut` em modo OUTWARD só tem prazo se o encalhe veio de `strandBelow` (único que grava `SINCE`). Mineiro congelado pelo `WorkStall` (`frozeAt`) com 5 tentativas entra em OUTWARD sem `climbGaveUp`; o ramo "boxed in" chama `toSafety`, que devolve false sem cama e sem centro carregado, e nada mais acontece | `StrandedWorkers.java:151,171`; `ClimbOut.java:195-211`; `ClimbOutward.java:77-88` | [FATO] ausência de prazo; [HIPÓTESE] alcançável | novo |
| sem saída | `WaterRescue`: depois de `ICE_LIMIT`=6 gelos, ou sem margem a 8 blocos, nada mais roda (sem teleporte, sem prazo); o contador só zera ao pousar | `WaterRescue.java:93-104,116-119` | [FATO] ausência; [HIPÓTESE] efeito (afogamento) | novo |
| laço | `PenEscape`: se `PenLift.failedRound` não acha pouso fora do alcance, devolve false e a rodada recomeça em loop sem teto (`TIMES` só conta) | `PenEscape.java:405-423`; `PenLift.java:52-74` | [FATO] | novo (S4) |
| sem saída | aldeão encalhado em chunk descarregado ou colônia sem jogador: `pass` retorna cedo e o `STRANDED` não expira; retoma ao voltar | `StrandedEscape.java:133-140` | [FATO] | — (comportamento aceito) |
| inalcançável | transições de ofício (`unassign`, `giveUpProfession`, `VacancyEnforcer`) sem chamador; regra 383 vale por ausência de código | `Worker.java:239,264` | [FATO] | VC-DEBT-0002 |
| espera sem prazo | `WorkRescue.LIMIT=1200` é usada por 6 laços de ofício e `WorkStall.LIMIT=300` por `stuck`; em Farmer e Shepherd `job.stalled >= STALL_LIMIT` é segunda condição; Crafting e Lumberjack não têm o mesmo par | `FarmerWork.java:339`; `ShepherdWork.java:274`; `LumberjackWork.java:379` | [FATO] | VC-CONFLICT-0019 |
| laço | `Job` de `BuilderPaving` e `ShepherdDyes` não é limpo por `WorkerJobs.dropAll` nem pelo `forget` de morte (só 8 ofícios) | `WorkerJobs.java:27-39`; `VillagerLifecycleHandler.java:159-166`; `BuilderPaving.java:78` | [FATO] ausência; [HIPÓTESE] efeito | novo (S4) |
