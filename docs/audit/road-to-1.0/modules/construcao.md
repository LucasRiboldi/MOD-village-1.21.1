# Ficha — Construção

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- **Nome:** Construção (escolha do que construir, lote, abertura da obra, construtor, fechamento, retomada, MAE).
- **Pacotes:** `core/construction/model`, `core/construction/service`, `fabric/work`, `fabric/integration`,
  `fabric/event`, `fabric/command`.
- **Classes principais (15):** `ConstructionProject` (499 linhas), `ConstructionState` (53), `ConstructionService` (276),
  `Building` (134), `BuildingRegistry` (267), `ConstructionPlanner` (383), `HousePlans` (500), `LotSeeking` (230),
  `SiteOpening` (440), `BuilderWork` (498), `BuilderPlacement` (433), `BuilderMaterials` (353), `WaitingWork` (429),
  `ConstructionResume` (310), `MaeSites` (484). [FATO] contagem por `wc -l`.
- **Satélites:** `BuildSiteScanner` (451), `LotLevel` (445), `LotTerraform` (357), `FoundationPreparation` (138),
  `BuildClosing`, `StuckPieces`, `UnreachablePieces`, `ConstructionCancellation`, `StructureBlueprintReader` (471),
  `BiomeBlueprints`, `ConstructionPalette`, `MaeRequestedWork`, `MaeCommand`, `SitePreparation`, `SiteSurroundings`,
  `LotClearance`, `LotSpacing`, `UrgentPlans`, `ConstructionTurn`.
- **Total de tipos:** ~45 nesta ficha [INFERÊNCIA: contado pela lista acima; o total exato está em `machine-readable/classes.csv`].

## 2. Objetivo e responsabilidade
Decide o que a vila constrói, acha o lote, abre a obra, deixa o construtor assentar bloco a bloco e registra a casa pronta.
Também retoma a obra do save e atende o pedido do jogador (MAE, Regra 213).
**Não é dele:** a calçada (ficha Ruas), o plano de alturas (Zelador, Regra 364), o estoque dos baús, a tarefa em si (ficha Tarefas).

## 3. Arquitetura interna
```mermaid
flowchart LR
  P[ConstructionPlanner.plan :259] --> R[ConstructionResume]
  P --> M[MaeRequestedWork :359]
  P --> BR[BuildingRepairPlanner :366]
  P --> L[LotSeeking.seek :373]
  P --> LP[LampPostWork :380]
  L --> HP[HousePlans.plansForNext]
  L --> BS[BuildSiteScanner]
  L --> SO[SiteOpening.open/openPlanned]
  M --> SO
  SO --> LT[LotTerraform + FoundationPreparation]
  SO --> SP[SitePreparation + SiteSurroundings]
  SO --> BW[BuilderWork.step]
  BW --> BP[BuilderPlacement] --> BM[BuilderMaterials]
  BW --> BC[BuildClosing / StuckPieces / UnreachablePieces]
```
- [FATO] Ordem de escolha: retomar, pedido MAE, reparo, lote, poste de luz (`fabric/work/ConstructionPlanner.java:259-380`).
- [FATO] Dentro de `LotSeeking.seek`: casa do mineiro devida (`LotSeeking.java:57`), casa do fazendeiro devida (`:75`),
  `HousePlans.plansForNext` (`:95`), crescer a rua se não há lote (`:131`, `:179`), abrir (`:220`).
- [FATO] `HousePlans.plansForNext` (`fabric/work/HousePlans.java:258`): primeiro `UrgentPlans.of` (armazém; curral grande;
  plantação grande; planta de plantação/curral), depois `ConstructionTurn` (déficit de fazenda, oficina faltando),
  depois alternância casa/outros por `ConstructionPriority` e `ConstructionOrder.nextOrRepeat`
  (`HousePlans.java:354-420`, `UrgentPlans.java:33-62`).

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `ConstructionPlanner.plan` (`fabric/work/ConstructionPlanner.java:259`) | `ColonyCycleRunner:276` | Escolhe a próxima obra ou segura a aberta; larga obra fora de alcance (`ConstructionPlanner.java:329`, `WaitingWork.giveUp`) | Abre/larga obra, cria tarefa BUILD |
| `HousePlans.plansForNext` (`HousePlans.java:258`) | `LotSeeking:95` | Lista de plantas oferecidas ao lote | Nenhum (leitura; `READ` cacheia plantas) |
| `LotSeeking.seek` (`LotSeeking.java:56`) | `ConstructionPlanner:373` | Lote por varredura ou crescimento da rua | Pode estender rua (`RoadGrowthPlanning`) |
| `SiteOpening.open` (`fabric/work/SiteOpening.java:137`) | `LotSeeking` | Gira a planta para a rua, sorteia entre irmãs, paleta, cria o projeto | Nenhum até `openPlanned` |
| `SiteOpening.openPlanned` (`:259`) | `open`, `MaeRequestedWork:103` | Limpa decoração, nivela, valida base, registra, calça caminho, prepara, vira BUILDING | **Escreve no mundo antes de recusar** (ver VC-BUG-0001) |
| `LotTerraform.level` (`fabric/integration/LotTerraform.java:146`) | `SiteOpening:267` | Corta/aterra a pegada e o anel | Escreve blocos; guarda itens cortados em `Cuttings` |
| `FoundationPreparation.refusal` (`fabric/integration/FoundationPreparation.java:64`) | `SiteOpening:274`, `ConstructionResume:209`, `BuildingRepairPlanner:129`, `BuildSiteGate:36`, `MaeSites:167` | Leitura: diz por que a base não serve | Nenhum |
| `BuilderWork.step` (`fabric/work/BuilderWork.java:245`) | `BuilderWork.run/tick` | Um bloco por passo | Escreve bloco, consome baú |
| `BuilderWork.complete` (`:426`) | `step` | COMPLETED, `Building.of(project,true)`, registro, semeia plantação, quadro de ofício (`:438`, Regra 392) | Registra `Building` |
| `BuildClosing.finishBySurging` (`fabric/work/BuildClosing.java:58`) | `WaitingWork`/planner | Faz surgir as peças que faltam e fecha | Cria bloco sem origem física; `SupplyGapLedger` |
| `ConstructionResume.resume` (`fabric/work/ConstructionResume.java:79`) | `plan` | Reabre a obra `Pending` do save ou a descarta | `dropPending` em 9 saídas (`:97,109,124,150,169,223,246,289,295`) |
| `MaeRequestedWork.openNext` (`fabric/work/MaeRequestedWork.java:77`) | `plan:359` | Abre a obra pedida; se recusa, move o pedido a cada 6000 ticks (`:31,110`) | Pode mover pedido (`MaeSites.move`) |

## 5. Estados
- [FATO] `ConstructionState`: PLANNED, PREPARING, WAITING_RESOURCES, BUILDING, COMPLETED
  (`core/construction/model/ConstructionState.java:18-30`). `isOpen()` é "não COMPLETED" (`:51`).
- [FATO] Transições permitidas: PLANNED→PREPARING; PREPARING→WAITING/BUILDING; WAITING→BUILDING; BUILDING→WAITING/COMPLETED
  (`ConstructionState.java:39-46`). WAITING→COMPLETED é proibido; `BuilderWork.complete` passa por BUILDING (`BuilderWork.java:427-431`).
- [FATO] PLANNED dura zero ciclos na prática: `openPlanned` vai a PREPARING (`SiteOpening.java:310`) e BUILDING (`:318`) na mesma chamada.
- [FATO] Uma obra aberta por colônia (`ConstructionService.java:133-136`). A obra do save volta como `Pending`
  (`ServerLifecycleHandler.java:131`) e as peças já postas são reconstruídas do mundo.
- **Persistido:** projeto e `Building` no `ColonySavedData`. **Em memória:** `WaitingWork` (progresso), `LAST_MOVE` do MAE,
  adiamentos de peça (`DeferredPiece`, `ConstructionProject.java:73`).

## 6. Entradas e saídas
- **Lê:** blocos do mundo (varredura do lote), índice de ruas (`RoadNetwork`/`RoadIndex`), baús (`ColonyChests`),
  plantas `.nbt` (`StructureBlueprintReader`), bioma/paleta (`BiomeBlueprints`, `ConstructionPalette`), pedidos MAE.
- **Escreve:** terreno do lote, peças da casa, caminho da porta (`SiteOpening.pavePathTo:431`, `CorridorCut.cut:432`),
  `Building` no registro, tarefas BUILD, `VillageDiary` (`build_planned`, `SiteOpening.java:357`), linhas `VC_*`.

## 7. Dependências
- **Depende de:** Ruas (índice, `PathProposals`), Terreno (`LotLevel`, `GroundSmoothing`), Estoque (baús, `ColonySupply`),
  Tarefas (`ensureTask`), Colônia (centro, limites), `BlockProtection`.
- **Dependem dele:** Ruas (`BlockProtection.isColonyBuilt` consulta `CONSTRUCTIONS.all()`), Zelador (obra aberta entra no plano de alturas),
  Mineiro/Fazendeiro/Pastor (casas e currais devidos), Cerca/Coleira (`BuilderHome`, Regra 376).

## 8. Regras
| Regra | Título curto | Onde o código cita |
|---|---|---|
| 213 | Obra MAE é a próxima do construtor | `MaeWorkStore`, `MaeCommand`; ordem em `ConstructionPlanner:359`. [FATO] ordem implementada |
| 364 | Só o Zelador e a obra nova mudam o terreno | `SiteOpening:314` (obra nova), `GradeSurvey:239`, `GradeWork:286`. Ver VC-CONFLICT-0003 (mineiro) |
| 369 | Casa grande andável por dentro | `BigHouseFoundation:80` |
| 370 | Baú novo não tira acesso à cama | `ChestPassage`, `ChestPlacer` |
| 372 | Coleira da cama | `HomeLeash`, `SurfaceGatheringWork` |
| 373 | Plantação sem lote espera a casa | `FarmPlans:113`, `UrgentPlans:31` |
| 374 | Curral grande e plantação grande primeiro; 1 plantação a cada 10 obras | `LargeFarmPlans`, `LotSeeking:225`, `UrgentPlans:20,33-40` (`FARM_EVERY = 10`) |
| 375 | `VC_LOT_REFUSALS` | `LotRefusals:152` |
| 376 | Construtor mora perto da obra (>30 blocos) | `BuilderHome:27` |
| 382 | Casa do fazendeiro perto da plantação grande | `FarmerHomePlans:15`, `LotSeeking:74` |
| 392 | Casa de ofício igual à do mineiro, quadro na porta | `TradeHouseSign:22`, `ColonyModels:58`, `BuilderWork:438`, `BuildClosing:120` |
| 148 | Peça que falta surge no fim | `BuildClosing`, `WaitingWork` |
| 262 | Estrutura sem estilo usa madeira/pedra da vila | `SiteOpening:228`, `BiomeBlueprints` |
| 297 | Alisamento em volta na abertura | `SiteOpening:314`, `SiteSurroundings` |
Observação [FATO]: "citada" não prova "implementada". A Regra 392 diz "todas as casas idênticas à do mineiro"; o código só confirma o quadro (`TradeHouseSign`), não a equivalência dos modelos [NÃO VERIFICADO].

## 9. Testes
- **Unitários:** `ConstructionServiceTest`, `BuildingRegistryTest`, `HousePlansTest`, `ConstructionOrderTest`,
  `ConstructionPlannerReachTest`, `PlanRefusalsTest`, `PenPlansTest`, `MineHomePlansTest`, `WaitingWorkPatienceTest`,
  `FoundationLotSearchTest`, `LotRefusalsDayTest`, `DrawnFromTest` (todos em `src/test`).
- **GameTests (src/gametest):** `BuildSiteGameTest` (50), `BuilderGameTest` (36), `BuilderMaterialsGameTest` (12),
  `FoundationPreparationGameTest` (11), `FoundationRepairGameTest` (10), `BigHouseFoundationGameTest` (10),
  `MaeSitesGameTest` (13), `MaeRescueGameTest` (7), `MaeFinishGameTest` (6), `BuildProgressGameTest` (9),
  `LotTerraformGameTest` (5), `ConstructionResumeGameTest` (5), `StripLotOpeningGameTest` (4), `BuildClosingGameTest`,
  `ConstructionStallGameTest`, `ConstructionCancellationGameTest`, `BigHouseModBlueprintGameTest` (5).
- **Não coberto [FATO/NÃO VERIFICADO]:** nenhum teste exercita "recusa depois de nivelar" em `openPlanned`
  (`grep` de `SiteOpening` em `src/test` e `src/gametest` só acha `StripLotOpeningGameTest` e `DrawnFromTest`; este só testa `drawnFrom`).
  A ordem das casas de ofício (Regras 369–376, 382) tem testes de unidade para `ConstructionOrder`, não para a sequência completa em jogo.

## 10. Riscos, problemas e conflitos
- **VC-BUG-0001 — CONFIRMADO** (consta em `../08-FINDINGS.md`). `SiteOpening.openPlanned` roda `LotClearance.clearLightDecor`
  (`:262`) e `LotTerraform.level` (`:267`) e só depois recusa em `:276-280` (base inadequada) e `:285-290` (vaga ocupada).
  Nada na função desfaz o nivelamento nem a retirada de vela/tocha: o `return Optional.empty()` só loga.
  `Cuttings.keep` (`:268`) guarda o que foi cortado, então o item não some, mas o terreno fica alterado sem obra.
  Mitigação parcial [FATO]: o lote já passou na régua `LotLevel`, que usa `FoundationPreparation.isFillableBaseGap` (`LotLevel.java:434`),
  então a recusa em `:276` deve ser rara. [HIPÓTESE] frequência baixa; reincidência por ciclo é limitada porque o lote já nivelado
  não muda de novo.
- **[FATO] Mesmo padrão no MAE:** `MaeSites` limpa antes de validar e admite a recusa depois (`MaeSites.java:189-201`,
  resultado `refused_after_clearing`). Aqui é intencional e avisa o dono; o caso de `SiteOpening` é silencioso.
- **[INFERÊNCIA] Divergência `BlockProtection.mayBuildOver` × `isColonyBuilt`** (VC-CONFLICT-0001, ver ficha Ruas): a base da obra
  não se protege de si mesma de propósito (`BlockProtection.java:96-100`).
- **VC-CONFLICT-0003 (já em `08-FINDINGS`):** mineiro escreve terreno; Regra 364 não o lista.
- **[HIPÓTESE] `Pending` não conta como obra aberta:** `ConstructionService.openOf` só olha `projects` com `isOpen()`
  (`ConstructionService.java:148-157`); o `Pending` fica de fora até `ConstructionResume.resume` rodar. Janela curta depois de carregar o mundo.
- **[INFERÊNCIA] Dois caminhos de fechamento:** `BuilderWork.complete` (`:426`) e `BuildClosing.closeIfDone` (`:47`, `:52`, `:101`);
  cada um chama `TradeHouseSign.mark` (`BuilderWork:438`, `BuildClosing:120`). Risco de divergir numa mudança futura. S4.

## 11. Limitações desta ficha
Não li por inteiro: `BuilderWork.step` (:245-425), `BuilderPlacement`, `BuilderMaterials`, `WaitingWork`, `BuildSiteScanner`,
`LotLevel`, `StructureBlueprintReader`, `MaeSites`, `MaeCommand`, `BiomeBlueprints`, `StuckPieces`, `UnreachablePieces`,
`ConstructionCancellation`. Li por inteiro: `SiteOpening:200-440`, `LotTerraform:130-182`, `FoundationPreparation`, `HousePlans:150-302,354-420`,
`LotSeeking`, `UrgentPlans`, `ConstructionPlanner:240-383`. Não rodei teste nem jogo. Total de tipos é estimativa.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Um GameTest em que `openPlanned` recusa por base e o terreno do lote fica idêntico ao de antes (ou o nivelamento passa para depois da validação).
2. Sequência de abertura numa vila nova: curral grande, plantação grande, depois casa; conferir por `VC_LOT_REFUSALS` e diário `build_planned` num jogo curto.
3. `./gradlew test` e `runGametest` verdes nos testes de construção listados na seção 9.
4. Reabrir o mundo com obra `Pending` e ver `ConstructionResume` reabri-la sem duplicar `Building` (`ConstructionResumeGameTest`).
5. `grep "Refused construction"` no log de um playtest longo sem repetição do mesmo lote por ciclo.
