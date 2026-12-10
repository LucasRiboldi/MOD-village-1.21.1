# Qualidade das asserções nos pontos quentes

Commit `5c807933`

Escopo: 15 classes de produção do ranking `machine-readable/hotspots.csv`. Amostra de até 4 testes por classe, cada um julgado depois de ler a asserção. Caminhos: `src/test/java/com/villagecolony/...` (T) e `src/gametest/java/com/villagecolony/...` (G). Linha citada é a da asserção principal. Só leitura; nada foi executado.

Legenda: AF = asserção fraca; CV = condição vazia ou negativa sem controle; CP = copia o predicado; DO = ordem/ambiente; SE = sem efeito colateral conferido; RS = ramo sem teste.

## BuilderWork

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| theBuilderGoesOnPastAPieceWithoutMaterial | G gametest/BuilderMaterialWaitGameTest.java:97,99 | a pedra da peça seguinte foi posta; a peça sem material ficou em `deferredPieces` com `WAITING_MATERIAL` | ok |
| theFinishedHouseBecomesColonyInfrastructure | G gametest/BuilderGameTest.java:1562-1584 | obra concluída, tarefa `COMPLETED`, casa no registro de construções, dona existe | ok |
| withoutMaterialNothingIsBuilt | G gametest/BuilderGameTest.java:1608-1616 | com baú vazio nenhum bloco entra e o estado é `WAITING_RESOURCES` | ok (confere um só bloco) |
| theLanternAppearsInTheBuildersChestAfterFourDispatches | G gametest/BuilderGameTest.java:654-665 | 3 consultas não abastecem; o 4º despacho põe exatamente 1 lampião no baú | ok |
| anUnsupportedPieceStaysPartialAndTheRescueReopensTheTask | G gametest/BuildProgressGameTest.java:119-134 | bloco continua ar, 1 restante, 1 adiado, tarefa reaberta | ok |

Classe: DO em todos os testes de obra: `BuilderGameTest` (36 testes), `BuildSiteGameTest` e `MinerGameTest` têm 0 `setAiDisabled`, então o aldeão de teste roda com IA (`BuilderGameTest.java` inteiro). RS: nenhum teste unitário de `BuilderWork` (complexidade máxima 25); o ramo de morte do construtor está só em `WorkerLossGameTest.java:169-182` (lido, ok).

## ShepherdHerding

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aFarPostGivesTheShepherdMoreTime | G fabric/work/ShepherdHerdingGameTest.java:307,309 | `step` continua true a 90 blocos do poste e a vaca segue na corda | DO leve: vaca e pastor com IA, sem `setAiDisabled` |
| aDroppedAnimalIsTiedToTheNearestFence | G fabric/work/ShepherdHerdingGameTest.java:338,340 | prazo vencido: `step` false e a vaca presa em nó de corda na cerca certa | DO leve (IA ligada) |
| aHerdToAPenNeverGivesUp | G fabric/work/ShepherdHerdingGameTest.java:450-456 | para curral, `step` continua true e a vaca fica na corda (Regra 309) | ok |
| theShepherdLeadsALooseCowToTheFence | G fabric/work/ShepherdHerdingGameTest.java:156-177 | rebanho escolhido, corda, nó na cerca, `isKept` | ok |

RS: `ShepherdHerding.step` (complexidade 48). Sem teste que force: curral não fechado (`ShepherdHerding.java:294-298`), `losesPatience` dentro de `step` (só a função isolada em `fabric/work/ShepherdRoundGameTest.java:167-172`), `sheltersAnimal` com retorno false (:364-366; só o filtro de candidatos em `ShepherdHerdingGameTest.java:125`), `WALK_LIMIT` na fase `EXIT` (:340-346; só o limite em `PenAccessGameTest.java:146`). Confirma VC-TEST-0004.

## SurfaceGatheringWork

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| smelterGathersGrassOutsideTheProtectedVillageRadius | G gametest/SurfaceGatheringGameTest.java:214-251 | tarefa aberta, bloco escolhido some, pá na mão, 1 grama no baú, tarefa `COMPLETED` | CP parcial: o filtro do alvo usa `GrassPatch.in` (:231-233), a mesma função da produção |
| smelterGathersSandOnlyOutsideTheProtectedVillageRadius | G gametest/SurfaceGatheringGameTest.java:310-320 | areia próxima intacta, areia externa removida e entregue | ok |
| smelterGathersClayBallsWithItsSilkTouchShovel | G gametest/SurfaceGatheringGameTest.java:367-381 | `run`==1, argila removida, item no baú, `COMPLETED` | ok |
| villageFluidIndexRecognizesSurfaceWaterAndLava | G gametest/SurfaceGatheringGameTest.java:71-75 | `VillageFluidIndex.skip` para água, lava, não para sólido | fora do alvo: testa `VillageFluidIndex`, não `SurfaceGatheringWork` |

RS: nenhum teste de recusa (alvo em fluido, fora do setor, sem pá). Só 2 testes na classe (coluna `tests` do CSV).

## RoadGraphRefresh

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| countsChangesWithinADayAndStartsOverTheNextDay | T fabric/work/RoadGraphChangesTest.java:16-19 | contador 1,2,3 no dia; recomeça no dia seguinte | ok (estático por UUID aleatório) |
| aStretchSettlesAfterTenDaysAndLetsGoWhenThePathIsGone | G fabric/work/GraphStabilityGameTest.java:139-161 | trecho assenta aos 10 dias e solta quando o caminho some | ok |
| (pathInColumn) | G fabric/work/GraphFloorGameTest.java:58,79 | coluna com tábua conta; sem ela, vazio | ok |
| (coverPath/pathInColumn) | G fabric/work/RoadRulesGameTest.java:110-112 | caminho coberto entra, o de teto baixo não | ok |

RS: `scanNow` só em 2 testes (`BigHouseEntranceGameTest.java:129`, `GraphStabilityGameTest.java:97`); `publish` sem teste de recusa ou erro.

## MinerWork

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aClosedJobReleasesItsMineClaimOnTheNextTick | T fabric/work/MinerWorkLifecycleTest.java:76-79 | job fechado some e a claim é liberada | ok (limpa estático em `@AfterEach`) |
| theStoneLeavesTheWorldAndReachesTheChest | G gametest/MinerGameTest.java:253 | só `stored > 0` no baú | AF + SE: não confere o bloco que saiu do mundo (justificado no comentário :246-251); DO: `shortenMineDistanceTo` é global e IA ligada |
| aVeinWithNowhereToStandIsDropped | G gametest/MinerGameTest.java:3841-3855 | veio inalcançável não é alvo e é descartado; guarda de pré-condição | ok |
| thePickThatOpensWaterSealsItAtOnce | G gametest/MinerGameTest.java:4408-4413 | `seal`==1 e a nascente cessa | ok |

Observação: `MinerGameTest.java` tem 6.014 linhas e 89 GameTests (regra do projeto: 500 linhas).

## MineDigging

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aStoneUnderSomethingLooseIsNotServed | G gametest/MineLooseGameTest.java:54 | `!(target.isPresent() && target.equals(first))` | CV + AF: passa também com `target` vazio (mina sem nenhum alvo); sem controle positivo |
| theFirstCutWithWaterBehindItIsNotServed | G gametest/MineFluidGameTest.java:78-87 | `target.isEmpty()`, corte 0 não pulado, volta quando seco | ok |
| theSameCutWithoutWaterIsServed | G gametest/MineFluidGameTest.java:102 | sem água o mesmo corte é servido | ok (controle positivo) |
| anExhaustedMineClimbsOutAwayFromTheCentre | G fabric/work/MineRampGameTest.java:49-56 | vira rampa, lado oposto ao centro, altura e 1 ramal | CP leve: o lado esperado vem de `Side.awayFrom` (:50), função de produção |

## HousePlans

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aWorkerWithoutASafeHomeCreatesAHousingDeficit... | T fabric/work/HousePlansTest.java:108 | `effectiveBedsForPriority(colony,6,6)`==5 | AF leve: número fixo, sem o efeito no registro de necessidade |
| theSkippedPlanLeavesAndTheListStepsDown | T fabric/work/HousePlansTest.java:131-139 | planta marcada sai e a menor assume | ok |
| withEverythingSkippedTheSmallestStillStands | T fabric/work/HousePlansTest.java:155-157 | sobra 1 planta, a menor | ok |
| constructionTurnsAlternateAndTheSecondOtherTypeDiffers | T fabric/work/HousePlansTest.java:322-340 | alternância de turnos | ok |

RS: seleção de planta por bioma e `paletteOf` só por GameTests incidentais (`MinerGameTest.java:176`).

## FarmerWork

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| theEmptyPlotIsSownFromTheChest | G gametest/FarmerGameTest.java:150-153 | planta nasceu e o baú tem 3 de 4 sementes | ok |
| ripeWheatEndsUpInTheFarmersChest | G gametest/FarmerGameTest.java:292 | `wheat > 0` | AF: sem a quantidade esperada; sem conferir o campo replantado |
| aTaskBackInTheQueueIsNoLongerWorked | G gametest/FarmerGameTest.java:597-600 | `wheat == 0` aos 120 tiques | CV: o fazendeiro é removido do registro (:588-592), então 0 não distingue "tarefa respeitada" de "nunca trabalharia"; sem controle positivo |
| theWheatInsideAPenIsNotTheFarmersCrop | G fabric/work/FarmRoundGameTest.java:59-73 | curral lido; trigo do curral fora da colheita; o de fora entra | ok (com controle) |

## ShepherdWork

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| theWoolLeavesTheSheepAndTheSheepStays | G gametest/ShepherdGameTest.java:119-123 | lã no baú, ovelha viva e tosquiada | ok (`wool > 0` coberto pelos outros dois) |
| theStallGuardDoesNotCountOutsideWorkHours | G gametest/ShepherdGameTest.java:202-205 | `stallOf == 0` aos 60 tiques | CV: 0 também ocorre se o aldeão nunca entrou na lógica; sem controle positivo no mesmo teste |
| theShepherdOnlyShearsAfterReachingTheSheep | G gametest/ShepherdGameTest.java:342-359 | longe não tosquia, perto tosquia, IA religada | ok |

RS: classe tem 3 GameTests próprios e 0 unitários (complexidade 17): sem teste de tarefa sem ovelha, sem baú, ovelha jovem, tesoura ausente.

## VillageDetectionHandler

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aVillageBecomesAColony | G gametest/ColonyDetectionGameTest.java:71-74 | existe alguma colônia perto da âncora | AF + DO: só presença; `runCycleNow` na arena (`batchId colony_detection_alone`) pode adotar colônia vizinha e satisfazer a asserção |
| aVillageWithoutASafeBigHouseLotIsNotAdopted | G gametest/ColonyDetectionGameTest.java:104-107 | nenhuma colônia a 1.000.000 blocos da arena | ok (isolado por deslocamento; controle é o teste acima) |
| aClusterBesideAColonyBuildingIsNotANewColony | G gametest/ColonyDetectionGameTest.java:153-160 | sem colônia nova e aldeões entram na antiga | ok |
| villagersBecomeWorkersWithAProfession | G gametest/ColonyDetectionGameTest.java:263-282 | cada produtor tem 2 trabalhadores | ok (não lido além das linhas citadas) |

## SmelterWork

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| smoothStoneWithOnlyCobblestoneSmeltsTheStoneFirst | G gametest/SmelterChainGameTest.java:75-77 | pedra+lisa > 0 e pedregulho < 32 | AF: sem quantidade exata nem o forno |
| theSandInTheChestBecomesGlass | G gametest/SmelterGameTest.java:196-198 | vidro > 0 e areia < 4 | AF |
| withoutTheRawMaterialTheSmelterWorksForTheOpenBuild | G gametest/SmelterGameTest.java:127-130 | vidro > 0 e a tarefa de lingote segue `held` | AF parcial (vidro > 0); `held` ok |
| afullChestDoesNotSwallowTheSand | G gametest/SmelterGameTest.java:571-575 | areia + vidro >= 4 (nada some) | ok (conservação) |

## BuildSiteScanner

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| anExpiredDeadlinePausesTheSweepEarly... | G gametest/SweepDeadlineGameTest.java:148-156 | anel de pausa com prazo < sem prazo e <= 4 | ok (isolado a 5.000 blocos) |
| theIndexThatNeverAnswersIsDropped | G gametest/BuildSiteGameTest.java:2589-2620 | índice sobrevive à 1ª volta vazia e cai depois de 8 | ok |
| threeBlocksOffTheRoadLevelIsStillRefused | G gametest/BuildSiteGameTest.java:500-502 | `site.isEmpty()` | CV leve: vazio também por outra recusa; os pares positivos estão em outros testes (ex.: :1720) |
| groundWithoutARoadIsNotALot | G gametest/BuildSiteGameTest.java:1157 | `site.isEmpty()` sem rua | CV leve (sem controle local) |

## BiomeConstructionSupply

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aTreeRequestBecomesEligibleOnlyOnTheTwentiethWaitAndSurvivesSaving | T fabric/integration/BiomeConstructionSupplyClockTest.java:117-126 | falso nas 19 primeiras esperas; verdadeiro na 20ª depois de salvar e restaurar | ok (limpa estático) |
| onlyManufacturedPiecesMayBeConjured | G gametest/NaturalSupplyGameTest.java:91-95 | 13 itens naturais true, 9 manufaturados false | ok |
| theWholeOrderAppearsAtOnce | G fabric/work/StockWholeOrderGameTest.java:58-64 | peça surge e são exatamente 5 | ok |
| theFourthEmptySearchStocksTheSmeltersSand | G fabric/work/LocateFallbackGameTest.java:52-74 | 3ª busca nada, 4ª põe 8 areias no baú do fundidor, não no do construtor | ok |

## ConstructionPlanner

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aTypicalVillageSearchesPastTheOld64 | T fabric/work/ConstructionPlannerReachTest.java:42 | `reachOf(144)`==117 | AF leve: número fixo (pino de regressão), sem fórmula |
| theSearchCoversTheCornersAndPassesTheEdge | T fabric/work/ConstructionPlannerReachTest.java:52 | alcance >= canto + margem | CP leve: reimplementa a hipotenusa |
| thereIsNoCeilingTheSearchGrowsWithTheVillage | T fabric/work/ConstructionPlannerReachTest.java:68-73 | monotônico e > 2.900 | ok |
| theVillageGrowingMakesTheSearchGrow | T fabric/work/ConstructionPlannerReachTest.java:98 | raio cresce com a vila | ok |

RS: o teste só cobre o raio de busca (`searchRadius`/`reachOf`). O planejamento em si (escolha de lote, tipo, ordem) só passa por GameTests incidentais (`BuilderGameTest`, `BuildProgressGameTest`).

## StrandedEscape

| Teste | Arquivo:linha | O que afirma | Defeito |
|---|---|---|---|
| aStrandedWorkerDigsAStaircaseOutOfAStonePit | G gametest/StrandedEscapeGameTest.java:71-100 | pré-condição presa; degrau sobe 1 bloco; sai em <= 5; parede lateral intacta | ok |
| theEscapeStairsAreBackfilledWithWhatCameOutOfThem | G gametest/StrandedEscapeGameTest.java:151-189 | pedregulho vai ao baú; vãos livres tampados; vão ocupado não; gasto bate | ok (IA do aldeão parado ligada) |
| theEscapeNeverBreaksABuiltBlock | G gametest/StrandedEscapeGameTest.java:207-213 | sem degrau em parede de tábua, parede intacta | ok |
| theEscapeTakesAnotherWayRatherThanOpenWater | G gametest/StrandedEscapeGameTest.java:235-241 | escolhe outro degrau, pedra e água intactas | ok |

## Resumo de contagens por defeito

Testes julgados: 63 (classes com menos de 4 linhas distintas já descritas acima). Um teste pode ter mais de um defeito.

| Defeito | Contagem | Onde |
|---|---|---|
| AF (asserção fraca) | 8 | MinerGameTest.java:253; MineLooseGameTest.java:54; FarmerGameTest.java:292; ColonyDetectionGameTest.java:71; SmelterChainGameTest.java:75; SmelterGameTest.java:196, :127; HousePlansTest.java:108; ConstructionPlannerReachTest.java:42 (9 se contar este) |
| CV (vazio / negativa sem controle) | 6 | MineLooseGameTest.java:54; FarmerGameTest.java:597; ShepherdGameTest.java:202; BuildSiteGameTest.java:500, :1157; (classe estática) |
| CP (copia predicado) | 3 | SurfaceGatheringGameTest.java:231; MineRampGameTest.java:50; ConstructionPlannerReachTest.java:52 |
| DO (ordem/ambiente) | 5 | IA ligada em Builder/BuildSite/MinerGameTest (0 `setAiDisabled`); ShepherdHerdingGameTest.java:307, :338; ColonyDetectionGameTest.java:71 (arena vizinha); MinerGameTest.java:253 (`shortenMineDistanceTo` global) |
| SE (sem efeito colateral) | 1 | MinerGameTest.java:253 |
| RS (ramo sem teste) | 6 classes | ShepherdHerding.step (4 ramos), ShepherdWork, SurfaceGatheringWork (recusas), RoadGraphRefresh (`scanNow`), ConstructionPlanner (planejamento), BuilderWork (sem unitário) |
| ok | 40 | restante |

## Registro

- `@Disabled` / `@Ignore`: 0 em `src/` (grep em todo o `src`).
- `assumeTrue` / `assumeFalse`: 0.
- `required = false` / `required=false`: 0 em testes. As ocorrências de `required` em `src/main` são campos de produção sem relação (`DetourWalker.java:276`, `MinerHands.java:95`, `TaskType.java:75`).
- Classes com `@GameTest` fora de `src/gametest/resources/fabric.mod.json` (`fabric-gametest`): 0. Código: 337 classes com `@GameTest` (1.309 métodos); registro: 338 entradas. A diferença é `com.villagecolony.gametest.GameTestWorkerTickBridge` (`fabric.mod.json`, entrypoint `main`; sem `@GameTest`), esperado.
- Comparação por nome simples de classe (`comm` entre os dois conjuntos); não foi verificada colisão de nomes iguais em pacotes diferentes: [NÃO VERIFICADO].
- `tickLimit` enorme: nenhum acima de 1.400. `MineStepDownGameTest` 1400 (`fabric/work/MineStepDownGameTest.java:53`), `PenAccessGameTest` 1200 (`fabric/work/PenAccessGameTest.java:129`). Vários testes sem `tickLimit` usam o padrão do Minecraft.
- Arquivos de teste acima de 500 linhas: `MinerGameTest.java` (6.014), `BuildSiteGameTest.java` (2.623), `BuilderGameTest.java` (2.033).

## Não verificado

- Não lidos por falta de orçamento: `ColonyCycleGameTest`, `ColonyCycleTest`, `ProfessionResponsibilityTest`, `MineLeaseTest`, `MinerRequestedResourceTest`, `MineSurfaceGameTest`, `ConstructionOrderTest`, `ActionJournalGameTest`, `FarmerReachTest` além das primeiras linhas. Lista de testes por classe no corpo é amostra.
- Nenhum teste foi executado; "ok" significa asserção lida e coerente com o nome, não prova de que o teste falha sem a correção (mutação).
- Cobertura de ramo de `ShepherdHerding.step` inferida por grep dos símbolos, não por JaCoCo.
