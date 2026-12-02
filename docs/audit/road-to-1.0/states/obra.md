# Máquina de estados — Obra (ConstructionProject, peça, Pending)

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Leitura de código; nada foi rodado.
Base: `modules/construcao.md`. Corrige o diagrama de `03-ARCHITECTURE-MAP.md` §5: a saída "WAITING_RESOURCES -> giveUp" **não existe por tempo** (ver riscos).

## Níveis

1. **Projeto** (`core/construction/model/ConstructionProject.java`): `ConstructionState` {PLANNED, PREPARING, WAITING_RESOURCES, BUILDING, COMPLETED}.
   A tabela de transições legais está no enum (`ConstructionState.java:39-46`) e `moveTo` lança fora dela (`ConstructionProject.java:240-248`).
   Uma obra aberta por colônia: `register` lança se já há (`core/construction/service/ConstructionService.java:130-140`).
   Saídas **sem** estado: `forget` com `RemovalAudit` (`ConstructionService.java:213-221`), `purgeFinished` (`:236`), `removeOfColony` (`:257`).
2. **Peça:** `remaining` (a pôr), `deferred` (de lado, com `SkipReason` UNSUPPORTED, UNREACHABLE, WAITING_MATERIAL), `deferrals` (contador por posição) e posta
   (`markPlaced` tira de `remaining`) (`ConstructionProject.java:62-68,308-338,417-427`). Pular também vira "posta" (`markPlaced` sem pôr o bloco).
3. **Pending:** a obra como o save a guarda (id, colônia, planta, origem, estado, peças de lado), sem o `Blueprint`; `registerPending` na carga
   (`ServerLifecycleHandler.java:131`), `ConstructionResume.resume` a reabre ou descarta (`fabric/work/ConstructionResume.java:79-300`). `Pending` **não** guarda `deferrals`
   (`ConstructionService.java:64-70`).

## Diagrama

```mermaid
stateDiagram-v2
  [*] --> PLANNED: ConstructionProject.plan / repair
  PLANNED --> PREPARING: SiteOpening.openPlanned (:310)
  PREPARING --> BUILDING: base validada (:318)
  PREPARING --> WAITING_RESOURCES: permitido pelo enum, sem chamador
  BUILDING --> WAITING_RESOURCES: BuilderMaterials.waitForResources (:348)
  WAITING_RESOURCES --> BUILDING: wakeIfSupplied / giveUpIfStalled (material chegou)
  BUILDING --> COMPLETED: BuilderWork.complete, BuildClosing, StuckPieces, UnsupportedClosing
  WAITING_RESOURCES --> BUILDING: antes de fechar (complete passa por BUILDING)
  BUILDING --> [*]: giveUp (sem prazo de material), PATIENCE_ABANDONMENT
  WAITING_RESOURCES --> [*]: giveUp so por ConstructionReach.isOutOfReach
  BUILDING --> [*]: cancelamento do jogador (Tocha da Alma)
  COMPLETED --> [*]: purgeFinished
  [*] --> Pending: carga do save
  Pending --> BUILDING: ConstructionResume.resume register
  Pending --> [*]: dropPending (9 saidas)
```

## Tabela de transições

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| (nada) | `LotSeeking.seek` / `MaeRequestedWork.openNext` / `BuildingRepairPlanner.open` / `LampPostWork.openIfIdle` | PLANNED | uma por colônia; planta oferecida por `HousePlans.plansForNext` | nenhum até `openPlanned` | `fabric/work/ConstructionPlanner.java:359-380`; `HousePlans.java:258` | não |
| PLANNED | `SiteOpening.openPlanned` | PREPARING | lote livre | limpa decoração, nivela (`LotTerraform.level`), guarda cortes | `fabric/work/SiteOpening.java:259-310` | não |
| PREPARING | base validada | BUILDING | `FoundationPreparation.refusal` vazio; vaga livre; `register` | registra, calça caminho, prepara; **recusas depois de nivelar não desfazem** (VC-BUG-0001) | `SiteOpening.java:262-318` | sim (`Pending`) |
| PLANNED→BUILDING | poste de luz | BUILDING | — | — | `fabric/work/LampPostWork.java:66-67` | sim |
| BUILDING | próximo bloco sem material | WAITING_RESOURCES | `state == BUILDING` | `BuilderWork.finish`, tarefa BUILD volta à fila | `fabric/work/BuilderMaterials.java:340-352` | sim |
| WAITING_RESOURCES | `wakeIfSupplied` (a cada `plan`) | BUILDING | `hasMaterialForNextBlock` (verdadeiro se não há `nextBlock`, se bloco desconhecido, moldado, nunca posto ou "aparece") | log | `fabric/work/WaitingWork.java:121-136`; `BuilderMaterials.java:123-151` | sim |
| WAITING_RESOURCES | `PatienceClock` (20 ciclos) e material voltou | BUILDING | `hasMaterialForNextBlock` | log | `WaitingWork.java:174-188`; `core/coordination/PatienceClock.java:42-58` | sim |
| WAITING_RESOURCES | `PatienceClock` esgotado, sem material | **WAITING_RESOURCES** | nenhuma | nenhum; devolve false | `WaitingWork.java:191` | — |
| WAITING_RESOURCES | `ConstructionSupplyDispatches.watch`: 2 ciclos sem entrega (`DISPATCHES_BEFORE_STOCKING`) | WAITING_RESOURCES até o item "aparecer" no baú | `stockForConstruction` | cria item no baú do construtor (sem origem física) | `fabric/work/ConstructionSupplyDispatches.java:117-186`; `fabric/integration/BiomeConstructionSupply.java:113,205-215` | não |
| BUILDING | último bloco posto | COMPLETED | `isFinished`; se WAITING, passa antes por BUILDING | `Building.of(project,true)`, semeia plantação, quadro de ofício (Regra 392), cancela BUILD | `fabric/work/BuilderWork.java:426-438` | sim |
| BUILDING/WAITING | `closeIfDone` / `finishBySurging` | COMPLETED | só peças de lado ou sem apoio; 2 janelas de paciência | cria as peças que faltam (sem origem física), `SupplyGapLedger` | `fabric/work/BuildClosing.java:47-120`; `WaitingWork.java:150-159,262-269` | sim |
| BUILDING | só peças de lado, fila vazia | COMPLETED | `StuckPieces.rescue` exige BUILDING | volta peça a peça (`PieceRescue.TRIES=4`) ou faz surgir | `fabric/work/StuckPieces.java:38-76`; `core/construction/model/PieceRescue.java:19` | sim |
| BUILDING | só sem apoio após 2 janelas | COMPLETED | `UnsupportedClosing.close` | registra `Building` | `fabric/work/UnsupportedClosing.java:25-60` | sim |
| BUILDING | parada: mesmo `remaining` por `PatienceClock.TICKS` de expediente | saída (giveUp) ou fechamento | `givesUpIfItIsNotMoving`; `hasBuiltAnything` decide fechar por surgimento ou largar | `forget` + `cancelBuildTasks` + `Building.of(project)` inacabado | `WaitingWork.java:226-309,380-413` | sim |
| BUILDING/WAITING | fora de alcance (`ConstructionReach.isOutOfReach`) e não pedida pelo MAE | saída (giveUp) | não `insideTheVillage`, não `besideARoad` | idem | `ConstructionPlanner.java:311-329` | sim |
| WAITING/BUILDING | jogador cancela (Tocha da Alma) | saída | `RemovalAudit.playerCancellation` | `forget`, cancela BUILD | `fabric/event/ConstructionCancellation.java:111-133` | sim |
| COMPLETED | fim do ciclo | removida | `!isOpen` | `purgeFinished` | `ColonyCycleRunner.java:157-170`; `ConstructionService.java:236-242` | — |
| aberta | fusão das colônias | outra colônia | — | `joinColony`; **não** passa por `register`, e a `Pending` da absorvida cai se há outra | `core/coordination/ColonyMerge.java:105-117` | sim |
| (save) | carga | Pending | `registerPending` | **não é `openOf`** nem `isOpenSite` até `resume` | `ServerLifecycleHandler.java:131`; `ConstructionService.java:148-157` | sim |
| Pending | `resume` | BUILDING (restore) | sem outra aberta; não em modelo aposentado; não já concluída; é a vez da casa; a planta existe; base ainda serve ou algo de pé; não substituída | `restore`, relê o mundo e marca as peças de pé, `register`, `dropPending` | `ConstructionResume.java:79-300` | sim |
| Pending | `resume` recusa | descartada | 9 saídas com `dropPending` | em `:217-221` também remove o `Building` inacabado | `ConstructionResume.java:97,109,124,150,169,223,246,289,295` | — |

### Peça

| de | evento | para | guarda | arquivo:linha |
|---|---|---|---|---|
| a pôr | `placeOne` põe | posta (`markPlaced`) | `canPlaceAt` | `fabric/work/BuilderPlacement.java:84-275` |
| a pôr | sem apoio, 5ª falha | pulada (`markPlaced` sem bloco) | `failsForTheLastTime` (`deferrals+1 ≥ 5`); peça funcional vira `FunctionalPieces.missing` | `BuilderPlacement.java:168-181`; `ConstructionProject.java:65,352` |
| a pôr | sem apoio, falha 1 a 4 | de lado UNSUPPORTED | `defer` conta +1 | `BuilderPlacement.java:183-199`; `ConstructionProject.java:308-329` |
| a pôr | inalcançável (`SET_ASIDE_AFTER`, ou sem pé) | de lado UNREACHABLE | só se há outra peça (`remaining.size() > 1`) | `fabric/work/BuilderWork.java:306-309,340-345,396-405` |
| a pôr | sem material | de lado WAITING_MATERIAL | não conta em `deferrals` | `BuilderPlacement.java:243`; `ConstructionProject.java:332-338` |
| de lado UNSUPPORTED | apoio mudou ou "já cabe" | a pôr | `retryIfSupportChanged`, `fitsNow` | `BuilderPlacement.java:341-362` |
| de lado WAITING_MATERIAL | material no baú ou "nada mais a pôr" | a pôr | `isInTheChests`, `nothingElse` | `BuilderPlacement.java:312-318` |
| de lado UNREACHABLE | `nothingElse` e `deferralsAt ≥ 3` | posta por surgimento | `UnreachablePieces.isDue` (`TRIES=3`) | `BuilderPlacement.java:326-339`; `UnreachablePieces.java:37,45-47,54-83` |
| de lado | nada mais a pôr, fila de peças | a pôr, ou surge na 4ª | `PieceRescue.next` | `StuckPieces.java:43-52` |

## Riscos de progresso

| tipo | descrição | arquivo:linha | fato/hipótese | ID do 08 |
|---|---|---|---|---|
| inconsistência de efeito | recusa depois de nivelar e de tirar velas deixa o terreno alterado sem obra | `SiteOpening.java:262,267,280,290,293` | [FATO] | VC-BUG-0001 |
| espera sem prazo | **`WAITING_RESOURCES` não tem saída por tempo.** `giveUpIfStalled` espera `PatienceClock.TICKS`, e se o material não chegou devolve false sem fazer nada. O javadoc de `WaitingWork:28` e de `:143` fala em "duas saídas" e em "paciência acaba e ela sai da frente"; o diagrama do `03` §5 também desenha `WAITING_RESOURCES -> [*]`. A obra só sai por (a) material chegar, (b) o item "aparecer" depois de 2 ciclos sem entrega, (c) `isOutOfReach`. Se `stockForConstruction` não age, a colônia fica com 1 obra aberta, sem abrir outra, até o jogador agir | `WaitingWork.java:174-191,28,143`; `ConstructionPlanner.java:311-330`; `BiomeConstructionSupply.java:205-215` | [FATO] ausência de saída por tempo; [HIPÓTESE] que o surgimento falhe | novo |
| sem saída | colônia ABANDONED não planeja: `ConstructionResume.resume` (dentro de `plan`) não roda, `Pending` e obra aberta ficam congelados e o lote continua protegido até a vila voltar | `ColonyCycleRunner.java:271`; `ConstructionPlanner.java:260`; `ColonyAbandonment.java:174-176` | [FATO] encadeamento; [HIPÓTESE] efeito | novo |
| sem validação | `ConstructionProject.restore` aceita qualquer `ConstructionState` do save, sem passar por `canBecome` | `ConstructionProject.java:186` | [FATO] | novo (S4) |
| espera sem prazo | `deferrals` (contador de 5 falhas e de 3 voltas da peça inalcançável) não entra no `Pending`: depois de recarregar, as tentativas recomeçam do zero e a peça vê de novo `TRIES` e `PLACEMENT_FAILURES_BEFORE_SKIP`; o limite vira "por sessão" | `ConstructionProject.java:68,172-200`; `ConstructionService.java:64-70`; `UnreachablePieces.java:45-47` | [FATO] ausência; [HIPÓTESE] efeito | novo |
| espera sem prazo | `BUILDING` parado com uma só peça restante e inalcançável: `setAside` exige `remaining().size() > 1`, então a peça só sai por `stall.stuck` (soltar a tarefa), `givesUpIfItIsNotMoving` e, se há obra, `finishBySurging`; o limite é o tempo de expediente acumulado (20 ciclos) | `BuilderWork.java:306,340`; `WaitingWork.java:226-309` | [FATO] | — (limitado, S4) |
| inconsistência | `Pending` só é obra aberta depois de `resume`: sem `isOpenSite`/`openOf` logo depois da carga | `ConstructionService.java:148-157`; `BlockProtection.java:156-165` | [HIPÓTESE] | VC-CONFLICT-0016 |
| perda | fusão passa obras sem `register` (duas abertas na mesma colônia) e o save grava só uma por colônia | `ColonyMerge.java:105-117`; `ConstructionService.java:95,133-136` | [FATO] | VC-CONFLICT-0012 |
| perda | `ConstructionResume` descarta a `Pending` sem remover o prédio inacabado em 7 das 8 saídas de descarte; o reparo pode reabrir a casa sobre algo já construído | `ConstructionResume.java:97,109,124,150,169,246,289`; `BuildingRepairPlanner.java:128-131` | [FATO] ausência | VC-SAVE-0005 |
| oscilação | `ItemStock` só cede ao pedido da obra em WAITING; em BUILDING a ordem do ofício come o cru da obra, que cai em WAITING e depois em surgimento | `ItemStock.java:104-108,130,161` | [FATO] | VC-CONFLICT-0017 |
| espera sem prazo | o pedido do MAE nunca desiste: `isRequested` devolve false em `giveUpIfStalled`, e o planejador só move o pedido a cada 6000 ticks | `WaitingWork.java:162-164`; `MaeRequestedWork.java:31,107-111` | [FATO] | novo (S4) |
| duplicação | dois caminhos de fechamento (`BuilderWork.complete`, `BuildClosing.complete`) com `TradeHouseSign.mark` cada | `BuilderWork.java:426-438`; `BuildClosing.java:108-120` | [FATO] | — (S4) |
