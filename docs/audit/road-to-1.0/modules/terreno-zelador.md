# Ficha — Terreno e Zelador

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- Nome: Terreno e Zelador (chão da vila: plano de alturas, calçada, solo do bioma, porta e escada da mina, proteção, diário).
- Pacotes: `fabric/work` (maioria), `fabric/integration` (proteção, geração, diário), `fabric/event`, `fabric/world`,
  `core/construction/model` (`GradePlan`, puro).
- Classes principais (linhas): `GroundKeeper` 238, `GradeSurvey` 386, `GradePlan` 460, `GradeWork` 313,
  `GroundSmoothing` 428, `PathPaving` 373, `PathTrim` 258, `DoorClearing` 160, `MineStairClearing` 141, `SoilRestore` 160,
  `UnderPieceFill` 165, `BuildingGaps` 261, `BlockProtection` 252, `EditLedger` 269, `BlockJournal` 111,
  `VillageGround` 490, `TerrainSnapshot` 304.
- Satélites: `BuilderPaving` 306 (nome enganoso, ver §10), `StrayBlocks` 272, `PostGrass` 128, `BiomeSoil` 73, `VillageSoil` 108,
  `DesertGround` 173, `PlayerGround` 81, `PlayerWorldChangeHandler` 190, `TerrainReport` 102, `SnowShovel`, `PathSupport`.
- Total de tipos: ~35 classes no escopo (fora ~115 escritores de bloco espalhados, §4).

## 2. Objetivo e responsabilidade
Manter o chão da vila andável e plano sem o jogador ver bloco "surgir do nada": o Zelador (Regra 330, ADR-059) executa
um plano de alturas (Regra 357, ADR-063) e calça a linha do grafo; a obra nova cuida do lote dela. `BlockProtection` diz
o que nunca se quebra. `EditLedger`/`BlockJournal` só registram.
**Não é dele:** decidir onde fica a rua (grafo, ADR-065), construir casa, minerar, colher árvore.

## 3. Arquitetura interna
```mermaid
flowchart TD
  K[GroundKeeper.pass a cada 200 tiques] --> D[DoorClearing + MineStairClearing]
  K --> S[SoilRestore]
  K --> T[PathTrim.work]
  K --> B[betweenBuildings: GroundSmoothing.aroundTheOpenBuild, UnderPieceFill, clearPens, BuildingGaps]
  K --> G[GradeWork.walk]
  P[PathPaving.tick, vez do Zelador] --> W[(mundo)]
  G --> C[GroundSmoothing.column]
  B --> C
  C --> W
  GS[GradeSurvey.read] --> GP[GradePlan.plan] --> G
  C -.mayBuildOver.-> BP[BlockProtection]
  C -.EditLedger.mod.-> EL[EditLedger] --> BJ[BlockJournal jsonl]
```
- [FATO] Ordem do dia: `GroundKeeper.day` (`fabric/work/GroundKeeper.java:104-153`): portas/escada, solo, `PathTrim`, entre
  construções, plano de alturas. A calçada roda por fora, em `PathPaving` (Regra 358).
- [FATO] Todo corte/aterro de coluna passa por `GroundSmoothing.column` (`GroundSmoothing.java:309`), chamado por
  `GradeWork:157,270` e `BuildingGaps:224,255`.
- [FATO] `PathPaving.PAVERS` e `BuilderPaving.PAVERS` só têm `GROUNDSKEEPER` (`PathPaving.java:49`, `BuilderPaving.java:57`).

## 4. Métodos relevantes
| Método | Quem chama | O que faz | Efeito no mundo/estado |
|---|---|---|---|
| `GroundKeeper.register` (`GroundKeeper.java:55`) | `VillageColonyMod` | tique de servidor, `now % 200 == 100` | chama `pass` por colônia ativa |
| `GroundKeeper.day` (`:104`) | `pass` | uma etapa do dia, na ordem da Regra 358 | escreve bloco via classes abaixo; `ActionJournal` |
| `GradeSurvey.read` (`GradeSurvey.java:194`) | `GradeWork:294`, `TerrainReport:93` | monta `GradePlan` da caixa da vila | só lê |
| `GradePlan.plan` (`GradePlan.java:142`) | `GradeSurvey` | altura-alvo por coluna (puro, sem Minecraft) | nenhum |
| `GradeWork.walk` (`GradeWork.java:105`) | `GroundKeeper:148` | Zelador anda até a coluna e a leva ao alvo (Regra 391) | `GroundSmoothing.column` |
| `GroundSmoothing.column` (`:309`) | `GradeWork`, `BuildingGaps` | corta/aterra; só chão natural (`:317`) | `setBlockState` `:331-344` + `EditLedger.mod` |
| `GroundSmoothing.refusal` (`:356`) | `column` | recusas: obra da colônia, `mayBuildOver`, boca da mina, sob construção | nenhum |
| `PathPaving.pave` (`PathPaving.java:272`) | `layStep` | põe o bloco de caminho, tira planta/teto | `breakBlock` `:298,307`, `setBlockState` `:314` |
| `PathTrim.apply` (`PathTrim.java:242`) | `work` | devolve caminho que a colônia pôs ao solo do bioma (Regra 390) | `setBlockState` `:248` + `EditLedger` `:255` |
| `DoorClearing.remove/floor` (`:123,131`) | `GroundKeeper:112` | limpa a frente da porta | `setBlockState` `:124,142` |
| `MineStairClearing.clear` (`:69`) | idem | limpa a escada da mina | `setBlockState` `:84,114` |
| `SoilRestore.put` (`:156`) | `pass` | terra em chão de areia volta ao bloco do bioma (Regra 363) | `setBlockState` `:157` |
| `UnderPieceFill.fill` (`:118`) | `GroundKeeper:171` | aterra vão sob peça da vila | `setBlockState` `:156` (sem ledger) |
| `StrayBlocks.remove` (`:238`) | `IdleRoutine:92` (qualquer ocioso) | quebra bloco solto e toco (Regra 294) | `setBlockState` `:264`, baú, sem ledger |
| `BlockProtection.mayBreak/mayDigOut/mayBuildOver` (`:59,81,96`) | ~90 arquivos | porta única de "posso mexer?" | nenhum |
| `EditLedger.mod` (`EditLedger.java:133`) | 12 arquivos | registra a edição do mod por posição | só log e `BlockJournal` |
| `TerrainSnapshot.start` (`:82`) | `TerrainReport`/comandos | foto `.json.gz` da vila (Regra 361) | arquivo em `logs/` |

## 5. Estados
- [FATO] `GradeWork.State` por colônia em `STATES` (`GradeWork.java:52`), alvo corrente em `TARGETS` (`:61`). Memória, não save.
- [FATO] `GroundKeeper.DAY`/`GRAPH` (`GroundKeeper.java:35-38`): contadores do dia, memória. Todos os mapas se limpam por
  `ServerMemory`.
- [FATO] `PlayerGround` persiste via `WorkMarksSavedData` (`ServerLifecycleHandler.java:98,307`): colunas que o jogador cavou.
- [FATO] `PathTrim` só devolve o que `roadLaid` guarda no save (Regra 390). `GradePlan` e `TerrainSnapshot` não guardam estado.
- [FATO] `EditLedger` guarda no máximo 4096 posições na memória (`EditLedger.java:52`); `BlockJournal` grava `.jsonl` por sessão.

## 6. Entradas e saídas
- Lê: mundo, `Colony.bounds()`, grafo (`RoadGraphRefresh`), obras abertas (`BlockProtection.isOpenSite`), minas, `PlayerGround`.
- Escreve: blocos (tabela abaixo), `VC_KEEPER`/`VC_GRADE` (`TerrainReport`), `villagecolony-blocks-*.jsonl`, `terrain-*.json.gz`.

### Tabela de escritores de bloco (todo `setBlockState`/`breakBlock`/`removeBlock` em `fabric/`)
Colunas BP e EL: [FATO] por **arquivo** (a classe cita `BlockProtection`/chama `EditLedger.mod`); não prova que cada escrita
passa por ele. "n*" = a proteção está a montante (chamador), não no arquivo.

| Grupo | classe:linha | BP | EL |
|---|---|---|---|
| Zelador | `GroundSmoothing:211,248,331,335,340,344` | s | s |
| Zelador | `PathPaving:298,307,314` | s | s |
| Zelador | `PathTrim:248` | s (parcial, `:116`) | s |
| Zelador | `DoorClearing:124,142` | s | s |
| Zelador | `MineStairClearing:84,114` | s | s |
| Zelador | `SoilRestore:157` | s | s |
| Zelador | `UnderPieceFill:156` | n | n |
| Zelador | `BuilderPaving:207` (tira planta) | s | n |
| Zelador | `SnowShovel:148` | s | n |
| Zelador (via `column`) | `GradeWork`, `BuildingGaps` | s | s |
| Sistema (sem ofício) | `PathSupport:102` (terra sob caminho, tique) | n | n |
| Sistema | `DesertGround:149` (areia vira arenito, tique) | n | n |
| Sistema | `VillageGround:354-384,438`, `VillageSoil:102` (geração, chunk) | n | n |
| Obra nova | `BuilderPlacement:132,222,269` | s | s |
| Obra nova | `BuildClosing:80`, `UnreachablePieces:76`, `GrowingPieces:97` | n | n |
| Obra nova | `BuriedPieces:79` | s | s |
| Obra nova | `CorridorCut:136,154,174,177` | n | s |
| Obra nova | `SiteSmoothing:219` | s | s |
| Obra nova | `SitePreparation:73,198`, `LotTerraform:260,332,344,350`, `LotClearance:262`, `LotGrowth:157,159`, `BlockShaping:295,342,478` | s | n |
| Obra nova | `MaeClearing:140,142,168`, `BigHouseFoundation:365,371` | s | n |
| Obra nova | `MaeRuins:43`, `MaeWater:80`, `FoundationPreparation:50`, `DoorPaths:49,52`, `DoorStep:102`, `PieceGround:53`, `FunctionalPieces:60` | n (`FunctionalPieces` s) | n |
| Obra nova | `StreetSurface:63`, `PathObstacles:63`, `TreeClearing:222` | s | n |
| Mineiro | `MinerHands:132` | n* (`MineRock`/`MineDigging` têm BP) | n |
| Mineiro | `MineYard:68,109,135,153` | s | n |
| Mineiro | `MineGate:205`, `MineFlooding:126,130`, `MineStepDown:379,415`, `MineSettling:92`, `WaterMineAccess:127,131,138` | s | n |
| Mineiro | `MineFloor:71` | s | s |
| Mineiro/fuga | `DetourWalker:300,355`, `EscapeBackfill:144`, `TemporarySteps:80` | n | só `TemporarySteps` |
| Lenhador | `TreeHarvester:431`, `TreeReplanting:88,156`, `TreeNursery:166,174,179`, `TrunkStand:71`, `LeafPassage:131,204`, `LeafPaths:58`, `OutskirtsPlanting:120`, `VillageForest:303,314` | s | n |
| Coleta de superfície | `SurfaceGatheringWork:382` | s | n |
| Ocioso (qualquer ofício) | `StrayBlocks:264` | s | n |
| Fuga | `ClimbOutward:102`, `StrandedEscape:460`, `WaterRescue:122` | s, s, n | n |
| Fazendeiro/pastor | `CropPatch:418-488`, `FarmerTill:75`, `OwnFarm:107,110`, `LargeFarmSeeds:169`, `FarmPlots:85`, `BoneMealRound:260`, `BenchPassives:170` | só `FarmPlots` | n |
| Fazendeiro/pastor | `ShepherdPens:490`, `ShepherdRound:178`, `FencedIn:285,341`, `PenGateClearance:53`, `ShepherdDyes:123`, `PostGrass:107` | só `ShepherdDyes`, `PostGrass` | n |
| Outros | `ChestPlacer:139`, `PublicChestPlacement:95`, `HomeChestMoves:114-127`, `ColonyTorches:53`, `RoadGraphRefresh:266`, `BenchUpkeep:186`, `ColonyTorchBlock:48,62`, `SandPathBlock:71` | n | n |

[FATO] Só 12 arquivos chamam `EditLedger.mod` (grep `EditLedger\.mod`); dos ~85 arquivos escritores, ~12 registram.
`BlockJournal` não é chamado direto por escritor: é alimentado pelo `EditLedger` (`BlockJournal.java:25-29`).
`RoadGraphRefresh:266` (`coverPath`) só é chamado por `PathTrim:246`, ou seja, via Zelador.

## 7. Dependências
- Depende de: grafo (`RoadGraphRefresh`, `PathLinks`), obras (`ConstructionService`, `SiteOpening`), minas (`MineGate`),
  `BiomeSoil`, `ActionJournal`, `WorkTime`, `IdleWorkers`.
- Dependem dele: construção (`SiteSurroundings`, `LotTerraform`), mineiro (`BlockProtection`), lenhador, `Stock/Supplies`
  (registro de `FOUNDATION_GROUND`), telemetria `scripts/block_report.py`.

## 8. Regras
| Regra | Título curto | Citada no código |
|---|---|---|
| 330 | Zelador, dono do chão (ADR-059) | sim, 19 arquivos (`GroundKeeper:21`) |
| 356 | Chão do Zelador não estraga a vila | sim, 12 arquivos (`GroundSmoothing:368,377`) |
| 357 | Plano de alturas (ADR-063) | sim, 7 arquivos |
| 358 | Calçar não tira a vez do resto | `GroundKeeper:27-30` |
| 361 | Foto do terreno (ADR-064) | 1 arquivo (`TerrainSnapshot`) |
| 362 | Bloco de trabalho não é telhado | 2 arquivos (fazendeiro, fora deste escopo) |
| 363 | Aterro usa o chão do bioma | 8 arquivos (`BiomeSoil`, `GroundSmoothing:302`) |
| 364 | Só o Zelador muda o terreno | `GradeSurvey:239`, `GradeWork:286`, `GroundSmoothing:302,317`, `SiteOpening:315` |
| 388–391 | Ligação planejada, malha, só calça travado, nivelar ao lado | 5/6/5/4 arquivos |
| 384 | Diário dos blocos | `BlockJournal:24` |
| 345, 351 | Telemetria de conflito | `EditLedger`, 12 chamadas |
| 294 | Ociosos tiram a sobra | `StrayBlocks` |
| 92, 304 | Chão firme do deserto; casa não fica sem solo | `DesertGround`, `VillageGround` |

### Texto exato da Regra 364 (`docs/RULES.md:411`, status "Candidata", 25-11)
> **Só o Zelador muda o terreno, e só o chão natural** (autor 25-11, nota do jogo da 0.4.141, escolha N2 com a calçada e o
> lote: "blocos surgindo do nada ... o grafo não deve alterar nenhum bloco, e o sistema de nivelar só roda antes de gerar a
> vila ... as alterações de terrenos só pelo Zelador" — o Zelador subia a coluna da rua copiando o arenito liso, e o jogador
> quebrou 296 deles): depois da geração da vila, o terreno muda só pelo Zelador (plano de alturas, calçada, solo do bioma,
> porta e escada da mina) e pela obra nova, que cuida do terreno dela como sempre: o lote, a retirada de blocos, o corredor
> na encosta e o alisamento em volta na abertura (Regra 297; autor 25-11: "a obra nova deve continuar como antes sobre a
> lida com o terreno"). O Zelador só sobe ou desce coluna cujo topo é chão natural; a rua e o caminho ficam no bloco e na
> altura em que estão, e o plano de alturas os trata como âncora na altura de hoje (a faixa em volta das estruturas e a
> frente de porta não os mexem). A obra aberta entra no plano de alturas na hora em que abre.

**A mina é exceção escrita na 364? Não.** [FATO] O texto só cita a "porta e escada da mina" (e atribui ao Zelador). Não
cita mineiro, pátio, arco, piso, alagamento nem descida. [FATO] Nenhum código de mina cita a Regra 364 (a lista de arquivos que
a citam não inclui `Mine*`). [FATO] Os escritores de mina da tabela citam outras regras (302 em `MineYard:57`).

## 9. Testes
- Unitários: `GradePlanTest`, `GradePlanProperties`, `TerrainDefectsTest`, `GroundKeepersTest`, `PathPavingTest`,
  `BlockJournalTest`, `PlannedPathsTest`, `RoadLinesDoorsTest`.
- GameTests: `GroundKeeperGameTest`, `GroundKeeperPavingGameTest`, `GradeSurveyGameTest`, `GradeWorkGameTest`,
  `GroundSmoothingGameTest`, `PathTrimKeeperGameTest`, `BuildingGapsGameTest`, `DoorFrontsGameTest`, `SoilRestore` via
  `BiomeSoilGameTest`, `DesertGroundGameTest`, `PlayerGroundGameTest`, `EditLedgerGameTest`, `TerrainSnapshotGameTest`,
  `StrayBlocksGameTest`, `StreetKeptGameTest` (cita 364), `VillageGroundGameTest`, `MinerTerrainGameTest`.
- [NÃO COBERTO / NÃO VERIFICADO] Não achei teste que prove "só o Zelador escreve" (varredura de escritores). Não achei teste
  de `UnderPieceFill` nem de `PathSupport`. Nenhum teste liga a lista de escritores à Regra 364.

## 10. Riscos, problemas e conflitos
1. **VC-CONFLICT-0003** (08-FINDINGS) — [FATO] confirmado como lacuna de texto. Mineiro escreve superfície (`MineYard:68,109,135,153`,
   `MineGate:205`, `MineFlooding:126,130`, `WaterMineAccess:127-138`, `MineSettling:92`, `MineStepDown:379,415`) e a 364 não
   o menciona. [INFERÊNCIA] Cavar a galeria subterrânea não é "terreno da vila"; o pátio, o arco e o alagamento são
   superfície. Decisão do autor: escrever a exceção da mina na 364 ou tirar o que passa da galeria. S3.
2. **Ocioso de qualquer ofício quebra bloco de terreno** — [FATO] `StrayBlocks:264` roda de `IdleRoutine:80,92`; a Regra 294
   o autoriza, a 364 (posterior, 25-11) diz "só o Zelador". Sem `EditLedger`. S3.
3. **Escritores de sistema sem ofício, sem ledger e sem BP**: `DesertGround:149` (aterro de arenito a cada dia),
   `PathSupport:102` (terra sem origem em vila nova). Regra 92 e 363 cobrem; a 364 não os menciona. S2.
4. **Registro incompleto**: ~12 de ~85 arquivos escritores chamam `EditLedger.mod` (§6). O `block_report.py` subconta o mod
   (BuilderPaving, StrayBlocks, MineYard, UnderPieceFill ficam de fora). S2. [FATO]
5. `BuilderPaving` é o Zelador limpando planta na linha do grafo, mas o nome e o javadoc dizem "o construtor sem obra calça a
   rua" (`BuilderPaving.java:32`). Comentário velho; ADR-035 §6. S1. [FATO]
6. `SiteOpening.openPlanned:267` nivela o lote antes das recusas (já em 08-FINDINGS). A Regra 364 diz que a obra cuida do
   lote, mas uma recusa deixa terreno alterado sem obra. [FATO]
7. `BlockProtection.mayBuildOver` não olha obra aberta (`BlockProtection.java:96-100`, já constatado). [FATO]
8. `BlockProtection.isPlayerPlaced` só responde para folha persistente (`BlockProtection.java:249-251`): a proteção do bloco do
   jogador é, na prática, a ausência de prova de "floresta/natural". Risco de bloco do jogador em terra/pedra. [INFERÊNCIA]
9. A Regra 364 está "Candidata": ainda não aprovada pelo jogo. [FATO] (`RULES.md:411`)

## 11. Limitações desta ficha
- Não li `GradePlan` além da assinatura; não li `VillageGround`/`VillageSoil` além dos pontos de escrita.
- Os BP/EL da tabela são por arquivo, não por escrita. Não li `PathTrim.next/isDue`, `BuildingGaps.ring`, `TerrainSnapshot` inteiro.
- `BenchUpkeep:186`, `EscapeBackfill:144`, `DetourWalker` classificados só pelo nome e contexto próximo.
- Não rodei teste nem jogo; a ordem do dia vem do código e do javadoc, não de log de partida.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. A Regra 364 diz, por escrito, o que a mina e os ociosos podem escrever (exceção explícita ou código ajustado).
2. `grep -rE "setBlockState|breakBlock|removeBlock" fabric/` só acha classes listadas numa tabela de dono (Zelador/obra/mina/
   lenhador/…) mantida em doc, com teste de arquitetura que falha se surgir escritor novo.
3. Todo escritor de terreno do Zelador chama `EditLedger.mod`; `scripts/block_report.py` num playtest não mostra posição
   "mod?" para as classes do Zelador.
4. `./gradlew test runGametest` verde nos testes de §9 e `TerrainSnapshotGameTest`.
5. Playtest: `VC_KEEPER` com `toPave=0` e degraus >1 caindo dia a dia (Regra 357), sem `VC_PLAYER_INSIST` em bloco do Zelador.
