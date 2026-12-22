# Cobertura do Sentinela Local

Mapa manual entre regra, prova automatizada e menor perfil do Sentinela Local.
`scripts/test_lab.py` recusa executar quando uma linha não aponta teste e perfil.
Ele não agenda testes e não altera CI. O cruzamento de todas as regras com os testes
está em [`regras-e-testes.md`](regras-e-testes.md).

| funcionalidade | regra | teste | perfil mínimo |
| --- | --- | --- | --- |
| Histórico de superfície | Liga a coleta no save, força quadros com `medir`, registra o nivelamento real, separa líquidos dos pisos e verifica acesso a pé | `TerrainChronicleGameTest`, `tests/test_terrain_chronicle.py` | fast |
| Reprodução da Savana e da Taiga (0.4.289) | Aprovação da expansão, reserva de um pé por fazendeiro para adubar, contenção e manutenção da irrigação, retomada de ronda bloqueada e reparo lateral da escada com as passagens preservadas | `SavanaTaigaGameTest` | fast |
| Progresso de tarefa | Aldeão não insiste mais de 5 min sem ação útil; libera tarefa e tenta suprimento uma vez | `DemandRetriesTest`, `IdleWatchGameTest.usefulProgressResetsWalkingDeadline` | fast |
| Relatório de ações | Tarefa aberta informa idade e tempo sem progresso pelo diário existente | `ActionReportTest.test_open_task_reports_elapsed_and_time_without_progress` | quick |
| Validação de cobertura | Toda mudança funcional declara teste e perfil mínimo | `CoverageManifestTest.test_requires_a_test_and_minimum_profile_for_each_feature` | quick |
| Reserva ociosa do fundidor | Sem obra, somente lingotes de minério ficam em reserva até 64 | `SmelterAdvanceGameTest.anIdleSmelterKeepsAvailableIngotsAt64` | fast |
| Frente autônoma da mina | Sem demanda de obra, mineiro produz no máximo 64 pedras por dia; escadaria e frente continuam protegidas pelos GameTests de mina | `MineSupplyTest`, `MinerGameTest.theMinerDoesNotDigThePlayersStaircase` | fast |
| Profissões fixas | Falta de baú ou tarefa travada não remove, troca ou desvia profissão; só construtor inicia obra ou caminho | `ProfessionAssignerTest.aChestlessWorkerKeepsTheJobWhenSomeoneElseCanGetAChest`, `ProfessionFloorTest.dismissalNeverRemovesAProfession`, `HelperReachGameTest.onlyTheBuilderCanTakeOrStartTheBuild`, `BuilderPavingGameTest.anIdleCarpenterDoesNotPaveTheRoad`, `PathPavingTest.onlyTheBuilderPavesPathLinks` | fast |
| Curral grande | Cada vila nova recebe no máximo um curral grande com capacidade 20, água, 12 cultivos, grama e tochas; cercados legados continuam utilizáveis | `PenPlansTest.onlyTheLargePenBlocksAnotherLargePen`, `PenModelGameTest.theLargePenHasWaterCropsGrassGateAndPostTorches`, `ShepherdPensGameTest.aRegisteredLargePenHoldsTwentyAnimals` | fast |
| Casa do mineiro | Vila nova planeja uma moradia junto à boca da mina, sem duplicar uma casa próxima | `MineHomePlansTest.recognizesOnlyAHouseNearTheMineMouth` | fast |
| Simulação longa | Perfil `longo`: 3 dias sem jogador em planície, deserto e taiga, comparados com a base; indicativo, só reprova com `--strict` | `MeasureTest`, `CompareTest`, `MainTest` (`tests/test_sim_gate.py`), `LongProfileTest` | longo |
| Grafo de ruas | Vila nova usa somente colunas fisicamente revalidadas no RoadGraph; vila antiga continua no índice legado | `RoadGraphMigrationGameTest`, `RoadGraphActivationTest.exposesEveryConfirmedGraphColumn` | fast |
| Construtor | A oficina atende primeiro as peças da camada atual, sem perder a demanda das camadas futuras | `BuilderMaterialsGameTest.theWorkshopFinishesTheCurrentLayerBeforeStockingTheNext` | fast |
| Construtor e acesso à obra | Após esgotar as aproximações de uma peça, o construtor a deixa em espera e coloca outra ao alcance com a mesma reserva | `BuilderRefusedSpotGameTest.aPieceWithNoAccessWaitsWhileTheBuilderPlacesAnother` | fast |
| Carpinteiro | Pedido entregue entre ciclos começa. O diário mede a espera depois da confirmação de insumos | `WorkshopFlowGameTest.theWorkshopStartsAnOrderHandedBetweenCycles`, `ActionJournalGameTest.theCarpenterJournalTimesOnlyAnObservedReadyOrder` | fast |
| Fazendeiro | Uma colheita sem rota fica em espera e outra madura pode ser escolhida | `FarmRoundGameTest.aCropSetAsideDoesNotHideTheNextHarvest` | fast |
| Zelador | Enquanto houver coluna vizinha disponível, ele continua no trecho que começou | `GroundKeeperPavingGameTest.aPavingTurnFollowsTheStretchItStarted` | fast |
| Lenhador | Pausa árvore inacessível e tenta outra conhecida. Se perde a passagem depois de escolher a primeira, mantém o pedido quando encontra outra e deposita a madeira. Procura árvore madura perto da casa antes de andar longe | `LumberjackDetoursGameTest.aLumberjackSkipsAnUnreachableTree`, `LumberjackDetoursGameTest.aLumberjackFellsAnotherTreeWhenItsRouteCloses`, `LumberjackHomeGameTest.theHomeGroveLooksNearbyBeforeWalkingToAnOldTree` | fast |
| Pedreiro | Pedido sem insumo espera e abre espaço para outro pedido executável ou para a reposição | `WorkshopFlowGameTest.anOrderWithoutMaterialWaitsAndLetsTheNextOnePass`, `WorkshopFlowGameTest.theMasonStocksHisOwnPiecesWhileTheBuildWaitsForAPot` | fast |
| Mineiro | Um segundo mineiro produz em galeria enquanto o primeiro conserva a descida reservada | `MineShiftGameTest.secondMinerUsesTheGalleryWithoutTakingTheDescent` | fast |
| Pastor | Escolhe o curral equivalente alcançável mais próximo do animal. Na tosquia, deixa a ovelha sem acesso em espera e guarda a lã de outra com a mesma tarefa | `ShepherdPensGameTest.looseAnimalGoesToTheNearerOfTwoEquivalentPens`, `ShepherdGameTest.theShepherdWaitsOnAnInaccessibleSheepAndShearsAnother` | fast |
| Fundidor | Produz vidro enquanto o pedido de arenito espera insumo | `WorkshopFlowGameTest.theSmelterMakesGlassWhileTheSandstoneOrderWaits` | fast |
| Diário de profissões por save | Cada sessão grava ações dos nove ofícios com identidade completa. A auditoria prioriza a cópia do save e ignora duplicatas | `ActionJournalGameTest.theActiveSaveKeepsEveryProfessionAndTheFullWorkerIdentity`, `tests/test_profession_audit.py` | fast |
