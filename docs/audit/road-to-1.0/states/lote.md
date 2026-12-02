# Máquina de estados — Lote (varredura, recusa, abertura, reserva, liberação)

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura; nada executado.
Etiquetas: [FATO] visto no código com arquivo:linha; [HIPÓTESE] plausível, não provada; [NÃO VERIFICADO] não fechei.

Escopo: `BuildSiteScanner`, `SweepState`, `SweepCursorSave`, `RoadIndex` (reserva e índice), `LotLevel`, `LotRefusals`, `SiteOpening`, `WaitingWork`, `BuildingRepairPlanner`, `ConstructionService`.

## 1. Máquina do lote (por colônia: um projeto aberto por vez)

```mermaid
stateDiagram-v2
  [*] --> SemBusca
  SemBusca --> Indice: roads indexado (RoadNetwork.indexIfMissing)
  SemBusca --> Varredura: sem indice, anel a anel
  Varredura --> Varredura: orcamento de colunas acabou (cursor ring+column grava)
  Varredura --> LoteAceito: RoadsideSites acha Site
  Varredura --> SemBusca: raio acabou sem lote (indexWhatWasSeen)
  Indice --> LoteAceito: findAmongRoads acha Site (cursor apagado)
  Indice --> Indice: 4 voltas vazias contadas (EXHAUSTED)
  Indice --> Varredura: indice descartado depois de 4 voltas vazias
  LoteAceito --> Recusado: SiteOpening recusa (sem plano, fundacao, ja ha obra)
  Recusado --> LoteAceito: proxima passagem escolhe o mesmo lote (sem memoria)
  LoteAceito --> Preparando: openPlanned registra, nivela, limpa
  Preparando --> Construindo: SitePreparation e SiteSurroundings
  Construindo --> EsperandoMaterial: nenhum material para o proximo bloco
  EsperandoMaterial --> Construindo: wakeIfSupplied
  EsperandoMaterial --> EsperandoMaterial: sem saida por tempo
  Construindo --> Concluido: BuildClosing.closeIfDone
  Construindo --> Abandonado: sem movimento sem nada de pe (giveUp)
  Construindo --> Concluido: ja havia peca em pe (finishBySurging)
  Abandonado --> Reparo: BuildingRepairPlanner.open
  Reparo --> Concluido: tudo em pe
  Reparo --> Esgotado: tentativa fechou sem avanco
  Reparo --> Liberado: nada em pe e FoundationPreparation recusa (BUILDINGS.remove)
  Esgotado --> Esgotado: lote preso, sem saida
```

### Tabela de transições

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| SemBusca | `findSite` com índice presente | Indice | `ROADS` não nulo, centro não derivou mais de 20 | `RoadIndex.findAmongRoads` | `fabric/integration/BuildSiteScanner.java:205-251`; `fabric/integration/SweepState.java:100,252-257` | índice sim (`RoadGraphStore`); `ROADS` em memória |
| Indice | centro derivou | Varredura | `drifted` | `rebasedTo`, apaga cursores | `BuildSiteScanner.java:209-242` | não |
| Indice | achou lote | LoteAceito | `chosen` | apaga `ROAD_CURSOR`, `EXHAUSTED`, `RoadExtension.lotFound` | `fabric/integration/RoadIndex.java:150-205,243-257`; `BuildSiteScanner.java:261-264` | não |
| Indice | volta sem lote | Indice | `EXHAUSTED.merge(+1)` | `ROAD_CURSOR.remove` | `RoadIndex.java:213-224` | não |
| Indice | 4 voltas vazias seguidas | Varredura | `EMPTY_ROUNDS_BEFORE_DROP = 4` | `ROADS.remove`; a varredura roda na passagem seguinte | `BuildSiteScanner.java:266-281`; `SweepState.java:202` | não |
| Varredura | orçamento (`MAX_COLUMNS` 1024 ou prazo) | Varredura | `columns > cap` ou `SweepDeadline.expired` | `SWEEPS.put(ring, column)` | `BuildSiteScanner.java:347-356`; `fabric/integration/SweepDeadline.java` | sim (`SweepCursorSave.write`, `data/save/SweepCursorSave.java:47-72`) |
| Varredura | `siteBesideRoadAt` aceita | LoteAceito | `LotLevel.flatGroundAt` sem recusa | cursor avança 1 coluna e **fica**; `RoadExtension.lotFound` | `BuildSiteScanner.java:358-394`; `fabric/integration/LotLevel.java:112-392` | sim |
| Varredura | raio esgotado | SemBusca | nenhuma coluna aceita | `SWEEPS.remove`, `RoadIndex.indexWhatWasSeen` | `BuildSiteScanner.java:402-411` | índice sim |
| Varredura/Indice | candidata recusada | (continua) | `LotRefusals.Reason` (NO_GROUND, BED, NOT_NATURAL_GROUND, PROTECTED, ROAD, OFF_ROAD_LEVEL, OCCUPIED, TOO_CLOSE) | só contagem e amostras; **não é um portão**; alimenta `StreetGrowth.refusedAt` | `fabric/integration/LotRefusals.java:50-94,132-148,178-185`; `fabric/integration/StreetGrowth.java:31-42` | não |
| LoteAceito | `SiteOpening.open`: nenhum plano serve | Recusado | `fitting.isEmpty()` | só `LOGGER.warn`; devolve vazio | `fabric/work/SiteOpening.java:205-226` | não |
| LoteAceito | `openPlanned`: terraplanagem e limpeza antes de recusar | Recusado | — | `LotClearance`, `LotTerraform.level`, `Cuttings.keep` **já escreveram** | `SiteOpening.java:262-268` | mundo |
| LoteAceito | `FoundationPreparation.refusal` presente | Recusado | camada da rua com vão fundo, fluido ou menos de `MIN_SUPPORTED_PERCENT` | `LOGGER.warn`, devolve vazio | `SiteOpening.java:273-281`; `fabric/integration/FoundationPreparation.java:64-98` | não |
| LoteAceito | já há obra aberta ou pendente | Recusado | `openOf` ou `pendingOf` presente | `LOGGER.warn` (depois da terraplanagem) | `SiteOpening.java:285-291` | não |
| LoteAceito | tudo certo | Preparando | — | `CONSTRUCTIONS.register`, `pavePathTo`, `DoorStep`, `BuriedPieces` | `SiteOpening.java:293-307`; `core/construction/service/ConstructionService.java:130-138` | obra sim (`ConstructionResume`) |
| Preparando | `SitePreparation.clear` e `SiteSurroundings.level` | Construindo | — | `moveTo(PREPARING)` depois `moveTo(BUILDING)`, `ensureTask` | `SiteOpening.java:310-322` | idem |
| Construindo | falta material do próximo bloco | EsperandoMaterial | `BuilderMaterials` | — | `fabric/work/WaitingWork.java:121-136` | idem |
| EsperandoMaterial | material chegou | Construindo | `hasMaterialForNextBlock` | `moveTo(BUILDING)` | `WaitingWork.java:121-136,176-189` | idem |
| EsperandoMaterial | paciência vence | EsperandoMaterial | `PatienceClock.ranOut` | **só tenta acordar; devolve falso em todos os caminhos** | `WaitingWork.java:150-192` | — |
| Construindo | `BUILDING` sem avançar por tempo de trabalho | Abandonado | `ranOutOfPatience`, nada de pé | `giveUp(blamePlan=false)` | `WaitingWork.java:226-309` | sim |
| Construindo | só peças adiadas restam | Construindo | até 2 janelas (`UNSUPPORTED_WINDOWS`) | `reconsiderDeferredPieces`, depois `UnsupportedClosing`/`finishBySurging` | `WaitingWork.java:252-282` | não |
| Construindo | `hasBuiltAnything` | Concluido | — | `BuildClosing.finishBySurging` | `WaitingWork.java:284-291` | sim |
| Abandonado | `giveUp` | (lote ocupado) | — | `BUILDINGS.registerOrMerge(Building.of(project))`, `CONSTRUCTIONS.forget`, cancela tarefas BUILD | `WaitingWork.java:380-401,403-413` | sim: Building inacabado |
| Abandonado | `BuildingRepairPlanner.open` | Reparo | `!finished`, `isTurnOf`, não esgotado, planta existe | `ConstructionProject.repair`, `CONSTRUCTIONS.register`, `ACTIVE.put` | `fabric/work/BuildingRepairPlanner.java:74-150`; chamada em `fabric/work/ConstructionPlanner.java:366-371` | `ACTIVE`, `SKIP_ONCE`, `EXHAUSTED` não |
| Reparo | nada de pé e `FoundationPreparation` recusa | Liberado | `standing.isEmpty()` | `BUILDINGS.remove(building.id())` | `BuildingRepairPlanner.java:128-141` | sim |
| Reparo | tentativa fechou sem mais blocos de pé | Esgotado | `madeNoProgress` | `EXHAUSTED.add(buildingId)`; o laço pula o prédio | `BuildingRepairPlanner.java:69,83-86,189-217,236-250` | `EXHAUSTED` não |
| Esgotado | — | — | nenhuma transição de saída além de o jogador agir, ou reiniciar o servidor | — | `BuildingRepairPlanner.java:83-86` | — |
| qualquer | carregar mundo com obra salva | pendente | `Pending` em `ConstructionService`; só vira aberta depois de `ConstructionResume` | `registerPending` | `ConstructionService.java:92-96`; `fabric/work/ConstructionResume.java` | sim |

### Reserva de área

| fonte | o que reserva | arquivo:linha |
|---|---|---|
| `RoadIndex.isReservedAgainstLots` | só **calçamento já posto** que seja coluna da rede publicada, do índice ou do conjunto `BUILDING` da varredura | `fabric/integration/RoadIndex.java:464-497` |
| `LotLevel` TOO_CLOSE | 3 blocos de outra obra | `fabric/integration/LotLevel.java:112-120`; `LotRefusals.java:82` |
| `Building` inacabado | permanece no `BuildingRegistry` e ocupa o lote (OCCUPIED/TOO_CLOSE) | `WaitingWork.java:380-401` |
| Rua planejada e não calçada | **não reserva** | VC-CONFLICT-0014 |

## 2. Riscos de progresso

| tipo | descrição | arquivo:linha | [FATO]/[HIPÓTESE] | ID do 08 |
|---|---|---|---|---|
| transição sem validação | A terraplanagem (`LotClearance`, `LotTerraform.level`, `Cuttings.keep`) acontece antes de qualquer recusa; os três ramos de recusa de `openPlanned` (fundação, obra já aberta ou pendente) vêm depois e nada desfaz. O ramo "obra já aberta" também nivela primeiro. | `fabric/work/SiteOpening.java:262-291` | [FATO] | VC-BUG-0001 |
| laço sem progresso | Nenhuma recusa de `SiteOpening` (sem plano, fundação, obra aberta) fica guardada em lugar nenhum: só `LOGGER.warn`. O índice escolhe sempre o lote de melhor nota e apaga o cursor ao escolher (`chosen`); a próxima passagem pode escolher o mesmo lote de novo, e a planta sorteada pode repetir a recusa. Cada volta edita o terreno de novo. | `SiteOpening.java:221-226,273-291`; `fabric/integration/RoadIndex.java:243-257`; `BuildSiteScanner.java:384` (varredura: o cursor avança, o lote volta na volta seguinte) | [FATO] na ausência de memória; [HIPÓTESE] na repetição (o sorteio de planta em `SiteOpening.java:229-230` pode quebrar o ciclo) | novo (S2) |
| estado sem saída | `WAITING_RESOURCES` não tem abandono: `giveUpIfStalled` termina em `return false` depois da paciência; só `wakeIfSupplied`, o suprimento por `appear` e um abandono manual tiram a obra. Como há uma obra por vez, a colônia fica parada se o suprimento não vier. | `fabric/work/WaitingWork.java:150-192` | [FATO] | novo (S2); ver também `pedido-recurso.md` |
| estado sem saída | Prédio inacabado cujo reparo foi esgotado (`EXHAUSTED`) fica preso: continua no registro, ocupa o lote e nenhum caminho o reabre ou o remove até reiniciar o servidor (o mapa é só memória). | `fabric/work/BuildingRepairPlanner.java:69,83-86,206-207` | [FATO] no código; [HIPÓTESE] no efeito | novo (S3) |
| laço sem progresso | A busca de lote não tem estado terminal: varredura completa, índice, 4 voltas vazias, descarta o índice, varredura de novo. Sem recuo nem sinal de "vila sem espaço", só o custo por ciclo. | `BuildSiteScanner.java:266-281,402-411`; `SweepState.java:202` | [FATO] | novo (S3) |
| oscilação | `LotRefusals.refusedAt` alimenta `StreetGrowth`, que faz o braço da malha crescer do lado com mais recusas, que muda o índice de lotes. Cresce no máximo uma vez por dia por lado, limitado pelo `limit` da caixa. | `fabric/integration/LotRefusals.java:132-134`; `fabric/integration/StreetGrowth.java:31-70` | [HIPÓTESE] | novo (S4) |
| perda de dados | `LotRefusals.refused/accepted` esvaziam o mapa de **todas** as colônias ao chegar a 256 entradas; a diferença antes e depois da varredura (`ScanReport`) pode sair errada. | `LotRefusals.java:106,178-201`; `SweepState.java:312-344` | [FATO] | novo (S4) |
| espera sem prazo | Lote aceito sobre linha de rua planejada e ainda não calçada: a reserva vale só para calçamento já posto. | `RoadIndex.java:477-479` | [FATO] | VC-CONFLICT-0014 |
| transição sem validação | Obra pendente logo após carregar não é `isOpenSite` nem `openOf`; fica sem proteção até `ConstructionResume`. | `ConstructionService.java:92-96,148-157` | [HIPÓTESE] | VC-CONFLICT-0016 |
| perda de dados | A fusão passa as obras da colônia absorvida sem `register`; `openOf` vê uma e o save perde a outra. | `core/coordination/ColonyMerge.java` | [FATO] no 08 | VC-CONFLICT-0012 |
| perda de dados | `ConstructionResume` descarta a pendente sem remover o prédio inacabado; o reparo pode reabrir a casa sobre algo já feito. | `fabric/work/ConstructionResume.java:217-221,238,246,289` | [HIPÓTESE] | VC-SAVE-0005 |
| estado inalcançável | Lote e `SiteSmoothing` não têm guarda da boca da mina (só a casa do mineiro): podem selar a escada. | `fabric/integration/SiteSmoothing.java:30,111,147` | [HIPÓTESE] | VC-CONFLICT-0015 |
| laço sem progresso | `ColonyState.PRODUCTION` e `EXPANSION` não são alcançados em produção; a colônia só alterna estável e abandonada, então nada reage à busca de lote falha. | `core/colony/service/ColonyAbandonment.java:93,110` | [FATO] no 08 | VC-ARCH-0003 |
