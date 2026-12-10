# Ficha — Trabalhador e profissões (genérico)

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Nome: Trabalhador / Profissões (parte genérica, sem a lógica de cada ofício).
Pacotes: `core/worker/{model,service}`, `core/storage/{model,service}`, `core/coordination` (`WorkClock`),
`fabric/work` (`ProfessionWatch`, `Idle*`, `WorkTime`, `WorkMemory`, `WorkerStrikes`, `WorkerJobs`, `VillageHelpers`,
`PublicChestPlacement`), `fabric/brain` (`WorkHours`, `WorkTargets`), `fabric/integration` (`ChestPlacer`,
`WorkerEquipment`, `ToolUpgrade`).
Classes principais [FATO]: `Worker` (472 linhas), `ProfessionType` (9 valores), `Profession`, `ProfessionRegistry`,
`ProfessionAssigner` (476), `WorkerService`, `VacancyEnforcer`, `WorkerStrikes`, `ProfessionWatch`, `WorkClock`,
`WorkHours`, `WorkTime` (326), `IdleWatch`, `IdleHelps`, `IdleWorkers`, `IdleRoutine`, `VillageHelpers`, `WorkTargets`,
`WorkMemory`, `StorageRegistry`, `ChestPlacer` (438).
Total de tipos: `core/worker` 18 arquivos .java (inclui 3 `package-info`); o resto do subsistema espalha-se por
`fabric/work` (mais de 100 arquivos, ver `03-ARCHITECTURE-MAP.md`). Total exato [NÃO VERIFICADO].

## 2. Objetivo e responsabilidade
Dá a cada aldeão adulto um ofício fixo (oito produtivos mais o Zelador), mede o tempo dele no expediente, e decide o que
ele faz quando está sem tarefa. Guarda a ligação aldeão-baú e a posição do baú. Dá o relógio do expediente.
**Não é dele**: a lógica de cada ofício (`MinerWork`, `FarmerWork`...), a fila de tarefas (ver `tarefas.md`), a
construção e o chão (Zelador, Regra 330).

## 3. Arquitetura interna
- Domínio puro (`core/worker`): `Worker` guarda ofício, descansos (`rest`), contagem de desistências e castigos.
  `ProfessionRegistry` é o catálogo estático (`ProfessionRegistry.java:34-52`). `ProfessionAssigner` escolhe a vaga;
  `VacancyEnforcer` virou casca vazia (ver 10).
- Borda Fabric (`fabric/work`): laços de tick por ofício + vigias transversais: `WorkTime` (amostra por segundo),
  `IdleWatch` (Regra 128), `TaskProgressWatch`, `ProfessionWatch` (Regra 383), `IdleHelps`/`VillageHelpers`
  (cadeia de alternativas), `IdleRoutine` (aparência).
- Destino de caminhada: `WorkTargets` (mapa em memória, `fabric/brain/WorkTargets.java:70`), lido por `GoToWorkTargetTask`.

```mermaid
flowchart LR
  PA[ProfessionAssigner] -->|worker.assign| W[Worker]
  W --> WA[WorkAssignment]
  WA -->|reserveFor| T[Task]
  T --> JOB[XxxWork.step]
  JOB -->|sem tarefa| IW[IdleWorkers.isFree]
  IW --> VH[VillageHelpers / IdleHelps]
  WT[WorkTime] --> IWD[IdleWatch / TaskProgressWatch]
  IWD -->|WorkerJobs.dropAll| T
```

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `Worker.assign` (`core/worker/model/Worker.java:230`) | `ProfessionAssigner.assignPass` (`:470`) | Dá ofício só se não tem (Regra 383) | muda estado do `Worker` |
| `Worker.rest` (`:342`) | `WorkerStrikes.gaveUp`, `IdleWatch.letGo`, `MinerHands.waitForStorage` | Descanso de capacidade + conta desistência | só memória; não troca ofício |
| `Worker.giveUpProfession` (`:264`) | só testes | Zeraria o ofício com castigo | nenhum em produção [FATO] |
| `ProfessionAssigner.vacancyFor` (`:174-188`) | `VillagerRegistration` (`:165` via `assignMissing`) | Escolhe a vaga por ordem de fundação/crescimento | — |
| `WorkClock.isWorkTime` (`core/coordination/WorkClock.java:48`) | `WorkHours:52`, `WorkTime` | `floorMod(t,24000) < 10000` | — |
| `WorkHours.isWorkTime` (`fabric/brain/WorkHours.java:52`) | quase todo `fabric/work` | Criança, `PANIC`, `HIDE` fora; resto pelo relógio | — |
| `WorkTime.sample` (`fabric/work/WorkTime.java:103`) | tick do servidor | Classifica WORK/WALK/WAIT/BLOCKED/IDLE/STRANDED; emite `VC_TIME` | chama `IdleWatch.sample` e `TaskProgressWatch.sample` |
| `WorkTime.idleRuleShare` (`:255`) | `/vc`, `BiomeCheck` | Ocioso+bloqueado+encalhado em % | — |
| `IdleWatch.letGo` (`fabric/work/IdleWatch.java:58`) | `sample` após 300 s | `rest` + `WorkerJobs.dropAll` | solta tarefas, esquece jobs |
| `WorkerJobs.dropAll` (`fabric/work/WorkerJobs.java:27`) | `IdleWatch:63`, `TaskProgressWatch:67`, `StrandedWorkers:260` | `releaseAllOf` e `forget` de 8 ofícios | solta tarefas |
| `VillageHelpers.helps` (`fabric/work/VillageHelpers.java:91`) | `pass`, 1x/min | Pastor alimenta; pedreiro/carpinteiro mantêm obra; sem ofício carrega | escreve baús e mundo |
| `IdleHelps.lumberjackInTheGrove` (`fabric/work/IdleHelps.java:111`) | tick (`%10==5`) | Lenhador livre cuida do bosque | planta muda, farinha de osso |
| `IdleWorkers.isFree` (`fabric/work/IdleWorkers.java:~24`) | todas as ajudas | Livre = sem tarefa, no expediente, sem outra ajuda | — |
| `ProfessionWatch.read` (`fabric/work/ProfessionWatch.java:~43`) | tick a cada 600 | Compara ofício antes/agora; log `VC_PROFESSION_CHANGE` | só log |
| `WorkMemory.save/load` (`fabric/work/WorkMemory.java:~21`) | save | 7 seções: árvores, superfície, veios, braços, adiantamento, rebanhos, roças | NBT |
| `ChestPlacer.placeBeside` (`fabric/integration/ChestPlacer.java:60`) | adoção da vila | Põe baú ao lado da cama, encostado na parede, nunca diante de porta | **escreve bloco no mundo** |

## 5. Estados
- Estado de ofício [FATO]: `Worker.profession` nulo ou um dos 9 tipos; só muda de nulo para ofício (`Worker.java:230-236`).
  `unassign` existe (`:239`) mas nenhum chamador de produção.
- Estado de tempo (`WorkTime.State`, `WorkTime.java:55`): WORK, WALK, WAIT, BLOCKED, IDLE, STRANDED; regra de decisão em
  `classify` (`:203-230`). Em memória (`WINDOW`, `LAST`), não persistido.
- Descansos e desistências (`Worker.resting`, `strikes`): em memória e nos saves do `Worker` [INFERÊNCIA: `ColonySaveReader:312` só restaura ofício].
- Persistido: ofício (`Worker.restore`), baú (`StorageRegistry`), `WorkMemory` (7 seções). Em memória: `WorkTargets`,
  `IdleWatch.WAITING`, `IdleHelps.IDLE_SINCE`, `WorkTime.*`.

## 6. Entradas e saídas
Lê: lista de aldeões, `TaskService.assignedTo`, hora do mundo, memórias do `Brain` (PANIC/HIDE), baús, camas, POI.
Escreve: `Worker` (ofício), `WorkTargets` (destino), baús (`ChestPlacer`, `PublicChests.store`), mundo (muda, farinha),
logs `VC_TIME`, `VC_PROFESSION_CHANGE`, `VC_TASK_PROGRESS`, diário `ActionJournal`.

## 7. Dependências
Depende de: `core/task` (assignedTo, releaseAllOf), `core/coordination` (`WorkAssignment`), `core/colony`,
`fabric/brain`, `fabric/integration` (baús), `data/save`.
Dependem dele: todos os `fabric/work/*Work`, `ColonyCycleRunner`, `VillagerRegistration`, `/vc` e `game_report.py`
(linhas `VC_TIME`).

## 8. Regras
| Regra | Resumo | Onde o código cita |
|---|---|---|
| 02-11 (temporária) | Nenhuma profissão faz atividade de outra | `VillageHelpers.java:18-28` (javadoc), `IdleHelps.java:22-28`; ver 10 |
| 18 | Expediente; adulto com ofício não conversa | `WorkClock.java:12`; `WorkHours.java:66` (`canSocialize`) |
| 195 | Expediente acaba em 10000; reunião até 11000 | `WorkClock.java:22-36` |
| 50 | Toda verificação mede o tempo | `WorkTime.java:43` (`VC_TIME`) |
| 51 (15%) | Ócio+bloqueio+encalhe <= 15% | `WorkTime.idleRuleShare:255`, `IdleYield.java:4`, `BiomeCheck.java:49`. **ID colide com a Regra 51 de `RULES.md:91`** |
| 127 | Ajudas fixas por ofício | `IdleHelps.java:22`, `VillageHelpers` |
| 128 | 5 min sem progresso larga a tarefa | `IdleWatch.java:33-39`, `TaskProgressWatch` |
| 219 | Rotina à vista de quem está sem tarefa | `IdleRoutine.java:30-36` |
| 220 | Sem ofício só carrega | `VillageHelpers.haulerHelps` |
| 221 | Carpinteiro e pedreiro visitam construções | `VillageHelpers.java:99` cita; texto em `RULES.md:268` bate |
| 330 | Zelador, dono do chão | `VillageHelpers.java:24`, `PathPaving.java:49`, `BuilderPaving.java:57`, `SnowShovel.java:81` |
| 341 | Todo trabalhador sem ofício vanilla, a cada ciclo | `ColonyCycleRunner.java:394` |
| 372 | Coleira da cama | `HomeLeash.java:104` |
| 383 | Ofício não troca, e a troca é dita | `Worker.java:226-236`, `ProfessionWatch.java:11-12`. Status candidata |
| 339/190 | Fundidor larga pedido impossível | `SmelterFallback.java:70`, `SmelterGathers.java:50-85` |
| 48/350 | Todo aldeão recolhe item caído | `GroundPickup.java:5-8` |

Não declaro nenhuma implementada só por ser citada. A Regra 383 tem teste (ver 9) para `assign`, mas o vigia só loga.

## 9. Testes
Unitários: `WorkerTest`, `ProfessionLockTest`, `ProfessionAssignerTest`, `ProfessionChurnTest`, `ProfessionFloorTest`,
`ProfessionGrowthTest`, `ProfessionShunTest`, `ProfessionRegistryTest`, `HiringLogTest`, `GradeCrewTest`,
`WorkerServiceTest`, `WorkClockTest` (todos em `src/test/java/.../core/{worker,coordination}`);
`fabric/work/WorkerStrikesTest`, `WorkTimeTest`, `SmelterFallbackTest`.
GameTests: `IdleWatchGameTest`, `IdleRoutineGameTest`, `VillageHelpersGameTest`, `WorkTimeSwingGameTest`,
`HomeLeashGameTest`, `RoofDescentGameTest`, `SmelterGathersGameTest`, `SmelterFallbackGameTest`, `ChestPlacerGameTest`,
`PublicChestPlacementGameTest`, `PublicChestsGameTest`, `WorkHoursGameTest`, `IdleHandsGameTest` (`src/gametest/...`).
Não cobertos [NÃO VERIFICADO por busca de nome]: `ProfessionWatch` (nenhum arquivo de teste com esse nome); `IdleHelps`
(só via `IdleRoutineGameTest`?); `WorkMemory` round-trip; `TaskProgressWatch` (sem teste com o nome).

## 10. Riscos, problemas e conflitos
1. [FATO] **Regra 02-11, caminhos conferidos: nenhuma violação.** `VillageHelpers.helps` (`:91-107`) só dá ao pastor
   `FlockCare.feed`, ao pedreiro/carpinteiro `BuildingUpkeep` do próprio material, ao sem-ofício o transporte. `IdleHelps`
   só o lenhador no bosque. `SmelterGathers.handOff` põe o fundidor a coletar areia/argila (`:105-111`), mas o fundidor
   tem `COLLECT_SURFACE_RESOURCE` no catálogo (`ProfessionRegistry.java:44-45`): é ofício dele. Chão: só `GROUNDSKEEPER`
   (`PathPaving.java:49`, `BuilderPaving.java:57`, `SnowShovel.java:81`).
2. [INFERÊNCIA] Zona cinzenta: `GroundPickup.idleHelperNear` (`GroundPickup.java:298-318`) manda **qualquer** trabalhador
   livre (qualquer ofício) buscar peça da obra. A Regra 48 (emenda 10-31, `RULES.md:87`) autoriza; a regra de 02-11
   ressalva "coleta comum". Decisão do autor se vale. S4.
3. [FATO] Capacidades em `Set.copyOf`/`Set.of` (`Profession.java:56`, `ProfessionRegistry.java:59`): ordem de iteração
   muda entre execuções; `WorkAssignment.takeOneTask` (`WorkAssignment.java:297`) reserva a primeira capacidade que achar.
   Fundidor (3), pastor (2), fazendeiro (3) ficam com prioridade interna não determinística. [HIPÓTESE] efeito em jogo. S3.
4. [FATO] Código morto/desatualizado do antigo troca-de-ofício: `Worker.giveUpProfession` (`:264`), `Worker.unassign`
   (`:239`), `VacancyEnforcer.enforceVacancies` devolve sempre `Set.of()` (`VacancyEnforcer.java:~88`) e
   `VillagerRegistration.dismissExtraWorkers` (`:263`) é laço sobre conjunto sempre vazio. O log em `WorkerStrikes.java:89`
   ("left the trade") só dispara para quem já não tinha ofício; o javadoc `:30-33` ainda promete troca. S4.
5. [FATO] Documentação conflitante: `WorkHours.java:32` diz "O dia inteiro é expediente" e `RULES.md:52` (Regra 18) também,
   mas o código corta em 10000 (`WorkClock.java:25`, Regra 195). S4.
6. [FATO] ID "Regra 51": `CLAUDE.md` §0.4, `IdleYield.java:4`, `BiomeCheck.java:49` usam para o teto de 15%; `RULES.md:91`
   dá o ID 51 a outra regra (peça que falta); o teto de 15% só aparece em `RULES.md:473`. S4.
7. [FATO] `TaskProgressWatch.sample` usa só `tasks.getFirst()` para contagem de tentativa (`TaskProgressWatch.java:56`),
   mas `dropAll` solta todas as tarefas do aldeão. S4.
8. [FATO] Registrado em `../08-FINDINGS.md`: VC-CONFLICT-0002 (`HomeLeash` mantém `WorkTargets`), VC-PERF-0001
   (handlers de tick fora do `CycleCost`), VC-CONFLICT-0003 (mineiro e terreno), VC-BUG-0003 (ver `tarefas.md`).
9. [INFERÊNCIA] `ProfessionWatch` só registra; não impede nem reverte troca. Se `Worker.assign` é o único ponto de escrita,
   a troca só ocorre por `giveUpProfession`/`unassign` (sem chamador) ou por perda do registro [NÃO VERIFICADO: save/restore].

## 11. Limitações desta ficha
Não li: `IdleLog`, `IdleRoutine` (corpo), `WorkTime` (corpo além de `classify`), `WorkTargets` (corpo), `ToolUpgrade`,
`WorkerEquipment` (corpo), `PublicChestPlacement`, `ChestPlacer` (corpo), `HiringLog`, `HiringQuota`, `ProfessionDemand`,
`GradeCrew`. Equipamento e baú do trabalhador ficaram só no nível de assinatura. Não rodei teste nem o jogo.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `python scripts/time_ledger.py` por profissão: ocioso+bloqueado+encalhado <= 15% e espera <= 40% em playtest limpo.
2. Zero linhas `VC_PROFESSION_CHANGE` com `to=NONE`/`GONE` de aldeão vivo em 3 dias de jogo.
3. `grep` sem chamador de produção para `giveUpProfession`/`unassign`, ou removê-los; teste do `Worker` continua verde.
4. Teste que fixa a ordem de capacidades do fundidor/pastor/fazendeiro (ordem declarada, não `Set.of`).
5. `docs/RULES.md` e `CLAUDE.md` com o mesmo ID para o teto de ócio.
6. Nenhuma ajuda ociosa executada por ofício fora do catálogo (revisão de `VillageHelpers.helps`).
