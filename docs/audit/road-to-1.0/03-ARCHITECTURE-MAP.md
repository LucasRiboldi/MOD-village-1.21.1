# 03 — Arquitetura recuperada

**Fase 2 da Operação Road to 1.0.** Data: 2026-12-01. Commit: `5c807933`.
**Método:** quatro investigações só de leitura, por subagente, sobre o fonte atual.
O graphify serviu só para orientar; o `graphify-out` é de 24-11 e está defasado.
O orquestrador conferiu por amostra, no fonte, as afirmações de maior peso.
Essas aparecem como [CONFIRMADO]. As demais, citadas por arquivo e linha, são [FATO]
na leitura do subagente.
Caminhos relativos a `src/main/java/com/villagecolony/`.
Substitui as seções 2, 3 e 7 do `docs/audit/SYSTEM-MAP.md` de 06-10. As divergências estão no §10.

## 1. Contexto (C4 nível 1)

```mermaid
flowchart LR
  J[Jogador] -->|joga, quebra, põe blocos, comandos /vc| MC[Minecraft 1.21.1<br/>servidor integrado ou dedicado]
  MC -->|eventos Fabric, 12 mixins| VC[Village Colony<br/>mod Fabric]
  VC -->|setBlockState, Brain, inventário de baús| MC
  VC -->|5 payloads| CL[Cliente do mod<br/>overlays, Mod Menu]
  VC -->|PersistentState: 6 arquivos| SAVE[(save do mundo)]
  VC -->|linhas VC_*, diários| LOG[(latest.log e arquivos de sessão)]
  LOG --> PY[scripts Python<br/>game_report, time_ledger...]
  MC -.->|Fabric API 0.116.15, Loader 0.19.3| VC
```

## 2. Camadas (C4 nível 2)

```mermaid
flowchart TB
  subgraph client[client — 14 tipos]
    R[3 renderizadores, Mod Menu, mixin de nome]
  end
  subgraph fabric[fabric — 546 tipos, 99,5 mil linhas]
    EV[event: tick, ciclo, adoção, ciclo de vida]
    WK[work: 302 tipos — profissões, Zelador, resgate]
    IN[integration: 175 tipos — lotes, ruas, baús, proteção]
    MX[mixin: 11]
    AD[adapter: MinecraftTypeAdapter]
    CMD[command, network, overlay, content, world, brain]
  end
  subgraph data[data — 17 tipos]
    SV[save: 6 PersistentState e leitores]
  end
  subgraph core[core — 176 tipos, sem Minecraft]
    CO[colony, worker, task, construction, coordination, telemetry, type]
  end
  ROOT[VillageColonyMod<br/>8 registros estáticos] --- fabric
  client --> fabric
  fabric --> core
  data --> core
  fabric --> data
  core --> T[core.type.ServerMemory<br/>limpeza do estado estático]
```

[FATO] Nenhum tipo de `core` importa Minecraft, Fabric ou Mojang (inventário, §2).
A conferência por bytecode está no [04](04-DEPENDENCY-MAP.md).

## 3. Inicialização

```mermaid
sequenceDiagram
  participant L as Fabric Loader
  participant M as VillageColonyMod
  participant C as VillageColonyClient
  L->>M: carrega a classe: 8 registros estáticos (:48-162)
  M->>M: static {} BUILDINGS.whenRegistered, CONSTRUCTIONS.whenOpened (:166-171)
  L->>M: onInitialize (:191-253)
  M->>M: ModContent.register — 9 blocos, 2 tochas, BlockEntity, 9 POIs (:196)
  M->>M: payloads S2C overlay_snapshot e road_map (:197-201)
  M->>M: ServerLifecycleHandler e cerca de 33 registradores de work e integration (:202-236)
  M->>M: handlers de evento, 6 comandos /vc, ProfessionPolicyNetworking (:237-250)
  L->>C: onInitializeClient (client/VillageColonyClient.java:12-26)
  C->>C: receptores, 3 renderizadores, camada cutout das tochas
```

Ao todo há cerca de 70 registros de evento. A tabela completa está em
[evidence/2026-12-01-fase2-entrada.md](evidence/2026-12-01-fase2-entrada.md).
Mais de 30 desses registros são `END_SERVER_TICK` ou `END_WORLD_TICK` de classes de `fabric/work`.
[INFERÊNCIA] Esses ticks rodam **fora** do `VillageDetectionHandler` e do `CycleCost`.
Não estão na medição de custo do ciclo. A fase 10 confirma.

## 4. Tick e ciclo da colônia

Só roda no Overworld e só com jogador ou observador simulado
(`fabric/event/VillageDetectionHandler.java:320-323`).

```mermaid
flowchart TB
  T[END_SERVER_TICK<br/>onServerTick :320] -->|cada 20 ticks| F[VillageFocus.attend]
  T --> A[tickActiveServer :353, todo tick]
  A --> P[drainOnePending: 1 cama da fila de CHUNK_LOAD]
  A --> W["8 *Work.tick (:363-370)"]
  A --> S[StrandedEscape.tick: PenEscape, WaterRescue, ClimbOut todo tick;<br/>MineReturn, WorkTime, BedChoice, NightHome e mais a cada 20]
  A --> MS[VillageMeals, SiteMarker, VillageMarker a cada 20]
  A -->|tickCounter = 600| CY[CICLO LONGO, 30 s]
  T -->|cada 20 ticks| IH[IdleHands.assignNow]
  CY --> D1[DETECT: detectAround por jogador e observador simulado]
  D1 --> LC[LIFECYCLE: updateLifecycles só para colônias atendidas]
  LC --> D2[detectFromColonyCenters e julgamento de abandono]
  D2 --> MG[ColonyMergeTrigger.mergeTouchingColonies]
  MG --> RC[runColonyCycles: colônias ativas e assistidas, PlannerTurns]
  RC --> RCO[runCycleOf por colônia]
```

`runCycleOf` (`fabric/event/ColonyCycleRunner.java:175-379`), em fases medidas pelo `CycleCost`:

| Fase | O que roda |
|---|---|
| POPULATION | `VillageForest.plantForPopulation`, `RoadPaving.growByRoads`, `VillageMood.meet` |
| CHESTS | `ColonyChests.nearestFirst`, `ColonyChestSurvey.advance`, registro de recursos, espaço livre |
| PLANNER | `PhantomWorkerLog.probe`, `ConstructionPlanner.plan` com prazo, `CycleDemand`, `MineSupply` |
| ASSIGN | `ConstructionSupplyDispatches`, `ColonyCycle.run` (core), `Crusher.askTheMason` |
| WORKERS | `BrainHeartbeat.inspect`, `runOngoingWork`: o `run` de cada profissão, `CraftsmanRequest`, `ItemStock.openOrders`, `CraftingWork.run` |

Depois do laço de colônias: `TASKS.purgeClosed`, `CONSTRUCTIONS.purgeFinished` e
`reportIfSlow` (≥ 50 ms).

## 5. Colônia: estados

São dois eixos: `ColonyLifecycle` {ACTIVE, DORMANT} e `ColonyState` {STABLE, PRODUCTION, EXPANSION, ABANDONED}.

```mermaid
stateDiagram-v2
  [*] --> ACTIVE: ColonyService.adopt (vila sem dono, a mais de 64 blocos de outra)
  ACTIVE --> [*]: criada sem BigHouseMOD segura, adoção adiada (VillageAdoption:331-337)
  ACTIVE --> DORMANT: chunk do centro sem tick (updateLifecycles, só para colônia atendida)
  DORMANT --> ACTIVE: chunk volta a ter tick, ou adopt()
  [*] --> DORMANT: carregada do save (ColonySaveReader:261)
  ACTIVE --> ABANDONED: judge e menos de 3 trabalhadores vivos na caixa (VillageAdoption:105-127)
  ABANDONED --> ACTIVE: a sonda vê a vila de novo
  ACTIVE --> [*]: absorvida na fusão (ColonyMerge)
```

[CONFIRMADO] O único `setState` de colônia em produção é `fabric/event/VillageAdoption.java:114`.
**PRODUCTION** e **EXPANSION** não são atribuídos por nenhum outro caminho. [CONFIRMADO na fase 3]
`ColonyAbandonment.judge` só devolve STABLE (`:93`) e ABANDONED (`:110`), então os dois valores estão mortos em
produção (VC-ARCH-0003).

## 6. Trabalhador e tarefa

**Profissões reais:** 9 no enum `core/worker/model/ProfessionType.java:13-62`.
São MINER, LUMBERJACK, MASON, SMELTER, CARPENTER, FARMER, SHEPHERD, BUILDER e GROUNDSKEEPER.
O `CLAUDE.md` §0.2 fala em "oito profissões"; a contagem diverge.

| Profissão | Classe | `run` (ciclo, `ColonyCycleRunner`) | `tick` (`VillageDetectionHandler`) |
|---|---|---|---|
| MINER | `MinerWork` | :399 | :363 |
| LUMBERJACK | `LumberjackWork` | :398 | :368 |
| SMELTER | `SmelterWork` e `SurfaceGatheringWork` | :400, :404 | :364, :365 |
| SHEPHERD | `ShepherdWork` (→ `ShepherdHerding`, `ShepherdRound`) | :405 | :366 |
| FARMER | `FarmerWork` | :406 | :367 |
| BUILDER | `BuilderWork` | :407 | :370 |
| CARPENTER e MASON | `CraftingWork` | :376 | :369 |
| GROUNDSKEEPER | `GroundKeeper` (→ `GradeWork`, `PathPaving`, `PathTrim`, `GroundSmoothing`) | fora do ciclo | tick próprio (`VillageColonyMod.java:216`), a cada 200 ticks |

```mermaid
stateDiagram-v2
  direction LR
  [*] --> Registrado: VillagerScanner:155 (VillagerRegistration)
  Registrado --> Empregavel: canWork
  Empregavel --> ComOficio: ProfessionAssigner.assignPass, com vaga e baú livre
  ComOficio --> Encalhado: segundo congelamento no mesmo ponto (WorkStall, StrandedWorkers)
  Encalhado --> ComOficio: StrandedEscape.letGo
  ComOficio --> [*]: AFTER_DEATH ou MOB_CONVERSION (VillagerLifecycleHandler.forget)
  ComOficio --> Empregavel: colônia ABANDONED
```

[CONFIRMADO na fase 3] A troca de ofício não acontece em produção. `VacancyEnforcer.enforceVacancies`
devolve sempre vazio (`core/worker/service/VacancyEnforcer.java:83-85`, regra de 02-11), e `Worker.giveUpProfession`
só é chamado por teste. As transições "vagas sobrando" e "3 desistências", que estavam nesta figura, foram
retiradas (VC-DEBT-0002).

```mermaid
stateDiagram-v2
  direction LR
  [*] --> AVAILABLE: TASKS.create (7 criadores)
  AVAILABLE --> RESERVED: reserveFor (WorkAssignment.reserveOne e mais 3 caminhos)
  RESERVED --> EXECUTING: start
  EXECUTING --> COMPLETED: complete
  RESERVED --> AVAILABLE: release(why)
  EXECUTING --> AVAILABLE: release(why)
  AVAILABLE --> CANCELLED: cancel
  RESERVED --> CANCELLED: cancel
  COMPLETED --> [*]: purgeClosed
  CANCELLED --> [*]: purgeClosed
```

- [FATO] As tarefas **não** vão para o save (`TaskService`; javadoc de `VillageColonyMod.TASKS`).
  A reserva fica no próprio `Task.executorId`. Cada `*Work` guarda seu `Job` num mapa estático.
- [CONFIRMADO] `Task.release` lança `IllegalStateException` se a tarefa não estiver segura
  (`core/task/model/Task.java:234-239`). Quatro guardas soltam tarefas por critérios
  diferentes: `WorkStall` 300 ticks, `WorkRescue.LIMIT` 1200, `IdleWatch`/`TaskProgressWatch` e `HomeLeash`.
  [HIPÓTESE] Um caminho que chame `release` direto, fora do `releaseAllOf`, pode lançar a exceção.
  `FarmerWork.java:249` comenta um stack trace nesse ponto.
- [CONFIRMADO] Não há `ENTITY_UNLOAD` nem `CHUNK_UNLOAD`. Só há `BLOCK_ENTITY_UNLOAD`, para os baús.
  A tarefa RESERVED de aldeão em chunk descarregado fica presa até ele voltar ou morrer.
- [FATO, conhecido] Um aldeão removido sem `AFTER_DEATH` nem `MOB_CONVERSION` continua registrado.
  `fabric/event/PhantomWorkerLog.java` mede isso de propósito, sem consertar ("ausência não é morte").

## 7. Integração com o Brain Vanilla

O mod **acrescenta** e **filtra**, sem remover nada do Brain:

| Mecanismo | Efeito | Onde |
|---|---|---|
| `GoToWorkTargetTask` em `Activity.CORE`, prioridade 5 | anda até o alvo de trabalho no expediente, escreve `WALK_TARGET` e `LOOK_TARGET` | `VillagerEntityMixin:33` → `fabric/brain/ColonyBrainInitializer` |
| `FindEntityTask`, `MeetVillagerTask`, `GatherItemsVillagerTask` (mixins) | profissional em expediente não conversa nem troca itens | `WorkHours.canSocialize` |
| `MoveToTargetTask.hasFinishedPath` (mixin) | troca o destino do `findPathTo` por um trecho pelas ruas | `ColonyPathing.legToward` |
| `LandPathNodeMaker` (mixin, 3 injeções) | custo fora da rua, piso do curral, altura do degrau; **lógica própria de caixa** em `:77-85` | `ColonyPathing`, `PenFloors` |
| `VillagerEntity.setVillagerData` (mixin) | não deixa o trabalhador da colônia pegar profissão Vanilla | `VanillaProfessionGuard.filter` |
| `BrainHeartbeat` | avisa se o Brain parou de consultar a tarefa por 200 ticks | `BrainHeartbeat:34,60-79` |

Escrevem `WALK_TARGET` fora da tarefa: `HomeLeash`, `ClimbOut` (esquece), `WorkRest` (esquece)
e `WorkHours.canTalkToCurrentTarget` (esquece).
[FATO] `HomeLeash` solta as tarefas mas não limpa `WorkTargets`. O `GoToWorkTargetTask` pode reescrever o
alvo antigo no tick seguinte. A fase 6 investiga como conflito.

## 8. Construção, ruas, terreno e estoque

```mermaid
stateDiagram-v2
  direction LR
  [*] --> PLANNED: ConstructionProject.plan (SiteOpening)
  PLANNED --> PREPARING: SiteOpening:310
  PREPARING --> BUILDING: limpeza e alisamento (SiteOpening:318)
  BUILDING --> WAITING_RESOURCES: sem material (BuilderMaterials:344-348)
  WAITING_RESOURCES --> BUILDING: chegou material (WaitingWork:121-130)
  BUILDING --> COMPLETED: último bloco (BuilderWork:426-431), BuildClosing, StuckPieces, UnsupportedClosing
  PLANNED --> [*]: giveUp ou cancelamento do jogador (vira Building inacabado)
  BUILDING --> [*]: giveUp
  WAITING_RESOURCES --> [*]: giveUp
  COMPLETED --> [*]: purgeFinished
```

- **Uma obra aberta por colônia.** `ConstructionService.register` lança exceção se já houver outra aberta.
- **Escolha** (`ConstructionPlanner.plan:259`): retomar → pedido do jogador (MAE, Regra 213) →
  reparo → `LotSeeking.seek` → poste de luz. O lote nasce sempre encostado em rua indexada
  (`BuildSiteScanner.findForFootprints`), e a validação de recusa está em `LotLevel`.
- **Retomada:** a obra aberta volta do save como `Pending`. As peças já colocadas são **reconstruídas do mundo**,
  não do save. `ConstructionResume` tem 9 caminhos de descarte.
- **Ruas:** há 3 modos (`RoadGraphMode`: `atual`, `regioes`, `vizinhanca`). O modo é **global do servidor**,
  gravado em `GraphModeSavedData`, padrão `atual`, e só muda por `/vc grafo modo`.
  Só `RoadGraphRefresh` escreve o grafo. Os únicos que gravam calçada são `PathPaving.pave` e o Zelador,
  e a calçada não passa pelo sistema de tarefas.
- **Terreno:** pela Regra 364 (candidata), o terreno muda só pelo Zelador e pela obra nova. [FATO] O código do
  mineiro também escreve terreno: `MineYard`, `MineFloor`, `MineGate`, `MinerHands`. O lenhador e a coleta também
  escrevem, todos sob `BlockProtection`.
- **Estoque:** a fonte de verdade são **os baús do mundo**. Não há contagem em memória nem reserva de item
  (`ChestInventoryReader:283`). A colônia também usa **baús do jogador** dentro da caixa da vila (`VillageChests.around`).
  Há criação de item sem origem física, prevista e registrada em `SupplyGapLedger`: `ColonySupply.appear`,
  `BiomeConstructionSupply`, `AppearingPieces`, `BuildClosing.finishBySurging`, `UnreachablePieces.surge`.

Achados confirmados nesta fase (detalhe no [08-FINDINGS](08-FINDINGS.md)):
- [CONFIRMADO] `SiteOpening.openPlanned` nivela o lote (`fabric/work/SiteOpening.java:267`) **antes** das recusas
  das linhas 280 e 290 e do registro na linha 293. Uma recusa deixa terreno alterado sem obra.
- [CONFIRMADO] `BlockProtection.mayBuildOver` (`fabric/integration/BlockProtection.java:96-100`) não consulta obra
  aberta (`isOpenSite`), só infraestrutura terminada. [FALSO POSITIVO como defeito, fase 3] O calçador barra a área
  da obra aberta por `WorldPathTerrain.blocked` (`fabric/work/PathPaving.java:256`).

## 9. Persistência

```mermaid
flowchart LR
  subgraph mem[Registros em memória]
    COL[COLONIES] --- WOR[WORKERS] --- STO[STORAGES] --- CON[CONSTRUCTIONS] --- BUI[BUILDINGS] --- MIN[MINES] --- ACT[ACTIVITY_TRACES]
    TAS[TASKS: não salvo]
  end
  BS[BEFORE_SAVE e SERVER_STOPPING] -->|copyToSavedData| PS
  subgraph PS[PersistentState no Overworld]
    CS[villagecolony_colonies: colônias, trabalhadores, obras abertas, construções,<br/>minas, ruas, grafos, varreduras, traços, saveVersion=1]
    WM[villagecolony_marks: baús dos trabalhadores, rastros, recusas, chão do jogador]
    PP[villagecolony_profession_policies]
    GM[villagecolony_graph_mode]
    WMM[villagecolony_memory]
    DR[villagecolony_demand_retries]
  end
  PS -->|SERVER_STARTED: resetAll e restore| mem
```

- [FATO] Só o `ColonySavedData` tem versão de esquema (`SaveMigration.CURRENT=1`, BREEDER→SHEPHERD).
  Os outros 5 não têm versão nem teste de migração.
- [CONFIRMADO] O javadoc de `VillageColonyMod.STORAGES` (`:90-94`) diz "Não é persistido", mas o registro é gravado em
  `WorkMarksSavedData.workerChests` (`ServerLifecycleHandler.java:119-123, 312-316`).
- [FATO] `onServerStopping` marca `stopping = true` e copia para o save sem `try/finally`.
  Se a cópia lançar exceção, a limpeza dos registros não roda.
- [FATO] A colônia carregada nasce DORMANT e só trabalha depois de 1.200 ticks com jogador por perto,
  ou depois de uma readoção.

Detalhe completo na fase 9 (`12-SAVE-INTEGRITY.md`, pendente).

## 10. Divergências com o `SYSTEM-MAP.md` de 06-10

| Tema | Mapa de 06-10 | Código em 01-12 |
|---|---|---|
| Mixins | 2 | 12 (11 do servidor e 1 do cliente), com 17 injeções e uso de `@WrapOperation` e `@ModifyReturnValue` |
| Registries | "nenhum; o mod não adiciona item, bloco nem entidade" | 9 blocos com item, 2 tochas, 1 BlockEntity, 9 POIs (`fabric/content/ModContent.java:113-191`) |
| Comandos | só `/vc log` | `/vc log`, `blocos`, `salvar`, `bioma` (+ `nota`), `dados`, `grafo modo`, `mae` (5 subcomandos) |
| Rede | política e overlay | 5 payloads: `overlay_snapshot`, `road_map` e 3 de política |
| PersistentState | 3 | 6 |
| Gravação | só em SERVER_STOPPING | também em BEFORE_SAVE, com guarda `stopping` |
| Atenção do jogador | `Colony.ATTENTION_TICKS = 6000` | a constante não existe; agora presença com intervalo ≤ 40 ticks e chegada há ≥ 1.200 ticks. Os comentários "5 minutos" ficaram (`ColonyCycleRunner:138-139`, `VillageFocus:97`) |
| Eventos | 7 locais | cerca de 70 registros |
| Tamanho | 375 arquivos | 784 arquivos |

O `SYSTEM-MAP.md` deve ser marcado como histórico e passar a apontar para este documento.
Essa mudança fica para depois da aprovação do autor.
