# Regras e testes

Gerado por `python scripts/rule_coverage.py`; não editar à mão. Toda suite do Sentinela Local roda todos os testes das classes
abaixo: a pergunta aqui é se existe teste para a regra, não se ele rodou. Citar não prova que o teste mede a regra, e usar a
classe prova menos ainda.

- **Cita a regra:** 724
- **Só usa a classe indicada:** 93
- **Sem nenhum teste:** 7
- **Fora de vigor:** 14

| # | regra | grau | testes |
| --- | --- | --- | --- |
| 1 | Colher até os baús encherem | cita | ChestPlacerGameTest, ColonyCycleGameTest, ColonyCycleTest |
| 2 | Colher no tempo de um jogador com ferro | cita | LumberjackGameTest, ProfessionRegistryTest |
| 3 | Nunca destruir construções da vila original, da colônia ou do jogador | cita | ArchitectureRulesTest, BuildSiteGameTest, BuilderGameTest |
| 4 | Dois trabalhadores por profissão | fora de vigor |  |
| 5 | Fabricar até metade do armazém | fora de vigor |  |
| 6 | Estrada primeiro, casa ligada a ela | cita | BuildSiteGameTest |
| 7 | O lenhador planta onde cortou | cita | FarmerGameTest, ShepherdGameTest |
| 8 | Um baú ao lado de cada cama — em toda casa (da vila e construída), encostado na parede, n… | cita | ChestPlacerGameTest |
| 9 | Subir e descer para alcançar, e poder voltar | cita | LumberjackGameTest |
| 10 | O construtor fabrica o que a expansão pede | cita | BuilderGameTest, HouseBillOfMaterialsGameTest, SmelterGameTest |
| 11 | Uma de cada profissão em cada vila | cita | ProfessionFloorTest |
| 12 | O centro fica em bloco que existe | cita | test_rule_coverage |
| 13 | A obra é uma que a colônia consiga fazer | cita | BuildSiteGameTest, ConstructionProjectTest, ConstructionResumeGameTest |
| 14 | O construtor alcança o alto da obra — desde a ADR-037 B1, de qualquer lugar da zona da ob… | cita | BuilderGameTest |
| 15 | A estrada cresce com a vila: a ponta pede as colunas ao grafo, e o aldeão calça (Regra 21… | cita | BuildSiteGameTest, RoadExtensionGameTest |
| 16 | Cada casa com espaço em volta | classe | BigHouseFoundationGameTest, BuildSiteGameTest, ColonyRoadsTest |
| 17 | A casa com uma lateral na estrada. Em moradias novas, priorizar a porta voltada ao centro… | cita | BlueprintDoorSideTest, BlueprintRotationTest, BuildSiteGameTest |
| 18 | O dia inteiro é expediente. Durante o expediente, adultos com ofício na colônia não inici… | cita | BuildProgressGameTest, WorkClockTest, WorkHoursGameTest |
| 19 | O lote fica no nível da estrada | cita | BuildSiteGameTest, LotTerraformGameTest |
| 20 | Cada vila constrói no estilo do bioma | cita | VillageBiomesGameTest, VillagePaletteTest |
| 21 | Toda casa nasce com cama, baú e lampião — resolvida em 10-22 (C-02, autor): cama, porta e… | cita | BuilderGameTest, ConstructionSaveTest, HouseBillOfMaterialsGameTest |
| 22 | O lote é livre no volume | cita | BuildSiteGameTest, TreeOrdersGameTest, VolumeSampleGameTest |
| 23 | O que já foi analisado se analisa de novo | cita | RingSweepResumeTest, TreeMarksTest |
| 24 | A vila de planície levanta a casa do jogo | cita | ConstructionProjectTest, ConstructionResumeGameTest, MinerGameTest |
| 25 | ~~A maior planta que couber no lote~~ | fora de vigor |  |
| 26 | Cadeia de produção, e paleta por bioma | classe | ActionJournalGameTest, AdvanceStockTest, BiomeBlockSwapTest |
| 27 | Só o catálogo do jogo, e o construtor aguarda | cita | BuilderGameTest, CraftingWorkFamilyTest, DesertSandTest |
| 28 | ~~Barreira de teste: casa pequena, mobília dispensada~~ | fora de vigor |  |
| 29 | A mina em escada, duas salas, galeria sem fim | cita | MinerGameTest |
| 30 | O mineiro recolhe tudo, e a boca tem endereço | cita | MinerGameTest, SmelterGameTest |
| 31 | O fazendeiro planta o que tem e colhe o que está pronto | classe | ActionJournalGameTest, ActiveAreaGameTest, BoneMealRoundGameTest |
| 32 | ~~Móveis e cama entram depois da casa pronta~~ — substituída em 10-22 pela 21 (C-02, auto… | fora de vigor |  |
| 33 | Pedido de commit+push também atualiza o JAR local | nenhum |  |
| 34 | A lava nunca surge automática | classe | BuilderGameTest, BuilderMaterialsGameTest, ChainRootsGameTest |
| 35 | Carpinteiro titular na BigHouseMOD, cama e baú à direita da porta, corredor livre até a e… | cita | BigHouseModBlueprintGameTest |
| 36 | O viveiro (terra enraizada + rebento) é do lenhador | classe | DesertFixesGameTest, LumberjackNurseryTargetTest, NurserySkyGameTest |
| 37 | Cada aldeão usa a ferramenta de ferro apropriada para a ação | classe | BetterToolGameTest, LumberjackGameTest, ProfessionReviewGameTest |
| 38 | Contratar primeiro a profissão de que a demanda depende, depois a lista | cita | HiringProperties |
| 39 | Comida é feita pelo fazendeiro (pão do trigo acima de 32) | classe | ProfessionReviewGameTest, VillageMealsGameTest |
| 40 | Piso de fundido só com cadeia do cru | cita | BuilderMaterialsGameTest |
| 41 | Corante, linha, pó de osso e drops de inimigo e animal aparecem automáticos | classe | BuilderGameTest, BuilderMaterialsGameTest, CharcoalOrderGameTest |
| 42 | Mineiro para de guardar um tipo aos 256 no baú (fora o pedido) | classe | BenchForTheVillageGameTest, DesertSupplyGameTest, MineShiftGameTest |
| 43 | O pastor faz o rebanho procriar | classe | FlockHarvestGameTest, FlockHarvestTest, FlockSurplusGameTest |
| 44 | Ofício do mod exclui ofício Vanilla | cita | VillagerRulesGameTest |
| 45 | Os baús da colônia são todos os da vila, e só eles: com a vila medida, todo baú livre den… | cita | GroundPickupGameTest |
| 46 | A fome não influencia o trabalho: a comida decide só a procriação (Vanilla) | classe | VillageMealsGameTest |
| 47 | O aldeão não envelhece nem morre de velhice | nenhum |  |
| 48 | Todo aldeão da colônia recolhe qualquer item caído a até 5 blocos ao passar e o guarda em… | cita | GroundPickupGameTest, MinerOverflowGameTest |
| 49 | A ordem das obras (consolida 55 e 60, 1A de 13-10): faltando cama, casa; senão a oficina… | cita | ConstructionOrderTest, ConstructionPriorityTest, TradeHouseModelsTest |
| 50 | Toda verificação mede o tempo dos aldeões — trabalhando, andando, bloqueado, ocioso, enca… | cita | WorkTimeTest |
| 51 | Peça que falta aparece na 4ª tentativa sem sucesso, no baú da profissão que tentou (colet… | cita | BuilderMaterialsGameTest, VillageLogPresenterTest, WorkshopFlowGameTest |
| 52 | ~~Uma roça por fazendeiro~~ | fora de vigor |  |
| 53 | A boca da mina só nasce na faixa da borda da caixa da vila (até 8 blocos da linha, dentro… | classe | MineEdgeGameTest, MineExtensionsGameTest, MineFarCostTest |
| 54 | Mina em rede (ADR-042): passada a escadaria e o salão, cada nível é uma grade de nós a ca… | classe | MineAccessGameTest, MineCaveStairGameTest, MineReturnGameTest |
| 55 | Roça grande primeiro; fundidor ocioso adianta o cru; lenhador ocioso planta mudas até 10… | cita | GrowingPiecesGameTest |
| 56 | Expansão do terreno: a caixa cresce só com rua e obra, nunca com faixa vazia anexada (0.3… | cita | PublicChestPlacementGameTest, VillageExpansionGameTest, VillageExpansionTest |
| 57 | O pastor põe no máximo um poste por casa e um por cercado (nenhum poste novo a até 6 bloc… | classe | EntrancesAtTheDoorGameTest, FarmRoundGameTest, FlockHarvestGameTest |
| 58 | Madeira e pedra cruas podem passar dos limites do baú do ofício e do teto por tipo: o exc… | classe | BenchForTheVillageGameTest, DesertSupplyGameTest, MineShiftGameTest |
| 59 | Ajudam a obra só carpinteiro e pedreiro (fazendeiro e pastor não); o carpinteiro guarda u… | classe | BuilderPavingGameTest, ConstructionZoneGameTest, DesertSupplyGameTest |
| 60 | O tipo de obra que passa uma volta inteira da varredura sem lote fica 30 min fora da vez;… | classe | BigHouseFoundationGameTest, ColonyModelsGameTest, ConstructionOrderTest |
| 61 | A colônia só é dada como abandonada sem vila à vista do centro nem dentro da caixa, e com… | classe | ColonyAbandonmentTest, GroundPickupGameTest, test_graphify_relabel |
| 62 | A vila trabalha com o jogador dentro da caixa ou a até 48 blocos dela (VillageFocus.PERIM… | classe | AbandonedColonyGameTest, ColonyBoundsTest, DrawnFromTest |
| 63 | Socorro contra parada com prazo único: o ofício que anda sem chegar ao alvo há 1 minuto d… | classe | WorkRescueTest |
| 64 | As ruas da vila são medidas como rede de caminhos conectados a partir do centro (de bloco… | classe | BuildSiteGameTest, ColonyMergeTriggerGameTest, FreeZoneFarLotGameTest |
| 65 | Bancadas exclusivas do mod: três blocos próprios (carpenter_bench, mason_cutter, blacksmi… | classe | BenchApproachTest, BenchForTheVillageGameTest, BenchGrowthGameTest |
| 66 | Cercado no nível da rua: estrutura cuja camada y=0 é só solo natural (grama, terra, areia… | classe | StreetLayerTest |
| 67 | Plantação por população: uma roça a cada 15 adultos, no mínimo uma desde a fundação; ao p… | cita | ConstructionPriorityTest, FarmOwnersTest, FarmPlanGameTest |
| 68 | O pastor aproveita o rebanho: somente um pastor vivo a até 5 blocos abate um adulto exced… | cita | FlockHarvestTest |
| 69 | A horta da casa surge sem gastar recurso: os blocos de chão da planta que não têm item ne… | cita | GardenPiecesGameTest, VillageItemsGameTest |
| 70 | Forma do caminho: um bloco de largura, reto a partir da porta, virando só em ângulo reto.… | fora de vigor |  |
| 71 | O mineiro não constrói para fora da montanha: o desvio dele não põe bloco ao céu aberto (… | cita | DetourCostsTest, MinerCautionGameTest |
| 72 | Destino e contagem do rebanho: o curral grande misto tem prioridade e aceita todas as esp… | cita | PenModelGameTest, ShepherdRoundGameTest |
| 73 | Caminho de areia: a vila do deserto tem caminho próprio — cópia do caminho de terra do Va… | classe | BenchForTheVillageGameTest, BenchGrowthGameTest, BenchPassivesGameTest |
| 74 | A cama mais perto do trabalho: cada aldeão dorme na cama da vila mais perto de onde traba… | cita | BedChoiceGameTest, BedPlanTest, WalksTest |
| 75 | Movimentação natural: só o mineiro remodela o terreno para subir (degrau, túnel); ninguém… | classe | ClimbReshapeTest |
| 76 | O encalhado nunca desiste: larga o ofício e sobe até a superfície; a escada da fuga é tam… | classe | ClimbOutGameTest, ClimbOutwardGameTest, ClimbReshapeTest |
| 77 | Cama como último recurso: preso 5 vezes no mesmo lugar, ou sem caminho para casa à noite,… | classe | ArchitectureRulesTest, BedTeleportGameTest, ClimbOutwardGameTest |
| 78 | Caminhada longa por etapas: um trajeto de 50 a 130 blocos vira etapas na superfície | classe | DryLegsGameTest, WalkLegsGameTest |
| 79 | A pedra é emprestada: o alvo do mineiro vale por um prazo curto, e só o progresso renova | classe | MineDescentLeaseGameTest, MineLeaseGameTest, MineLeaseTest |
| 80 | Só vira alvo o bloco com posição de trabalho válida e alcançável | classe | MineReachGameTest, MineSalvageGameTest, MinerPicksTest |
| 81 | Ramal com dono: cada ramal da mina é reservado a um mineiro, com o estado dito pelo nome | classe | MineBranchTest, MineCaveStairGameTest, MineDescentTest |
| 82 | O mineiro memoriza a entrada da mina e chega por ela, por etapas, até o nível de agora | classe | ArchitectureRulesTest, IdleFixesGameTest, MineAccessGameTest |
| 83 | Espera a areia assentar antes de voltar a cavar | classe | MineGravityGameTest, MineLooseGameTest, MineSettlingGameTest |
| 84 | Tapa e escora com o bloco do bioma (arenito no deserto) | classe | BiomeCoverageGameTest, MineGravityGameTest |
| 85 | O ferro descansa onde a mina não o tem: o piso de ferro cru não força busca sem veio | classe | DesertGroundGameTest |
| 86 | A peça que o construtor não alcança surge no lugar | classe | PenModelGameTest, UnreachablePiecesGameTest |
| 87 | Peça equivalente: sem a exata e sem tag do jogo, vale a equivalente da tabela | classe | EquivalentPiecesTest |
| 88 | Terracota, feno, argila, gelo e neve aparecem quando a obra pede (a Regra 352 retira a te… | classe | BuilderGameTest, DesertFixesGameTest, GardenPiecesGameTest |
| 89 | Degrau na frente da porta do lote que fica um bloco acima da rua | classe | FoundationPreparationGameTest |
| 90 | Terraplanagem do lote: no legado, corta até 8 e aterra até 4 blocos (Regra 459) do chão d… | classe | BuildSiteGameTest, DuneCutGameTest, LotEdgeGameTest |
| 91 | Casa fundadora: primeiro o lote plano exato, depois o aplainável; a vegetação do lote sai | classe | BigHouseLevelGameTest, BiomeCoverageGameTest, BiomeSiteGameTest |
| 92 | Deserto: a areia da planta vira arenito (emenda à Regra 27), e o chão da vila de areia nã… | classe | DesertGroundGameTest, DesertSandTest |
| 93 | Obra abandonada tem retomada limitada antes de a vila aceitar obra nova | classe | FarmPlanGameTest, FoundationRepairGameTest |
| 94 | Faixa de construção: o lote novo nasce ao lado da rua; muda, flor alta ou arbusto crescen… | cita | VillagerRulesGameTest |
| 95 | Todo ofício trabalha independente do pedido (produção contínua até os tetos) | classe | StandingWorkTest |
| 96 | Todo trabalhador de ofício tem um baú nascido para ele (emenda à Regra 8) | classe | ChestSpawnerGameTest |
| 97 | Baú cheio chama os outros ofícios, e os 10 últimos espaços dos baús da colônia ficam semp… | classe | DesertSupplyGameTest, IdleFixesGameTest, ProfessionChestOverflowGameTest |
| 98 | O que a vila provou não ter no alcance não é mais buscado, e o raio varrido vazio espera | classe | ClayOnRequestGameTest, EmptySweepsTest, KnownAbsentTest |
| 99 | O alcance da coleta cresce com a vila | classe | GatheringReachTest |
| 100 | Autossuficiência: britador do pedreiro (pedra → areia), janela sem vidro, compostor do fa… | classe | BuilderMaterialsGameTest, ClayOnRequestGameTest, CrusherGameTest |
| 101 | Receita de tingir peça pronta é ignorada | classe | RecolorRecipesTest |
| 102 | Toda vila nasce com 2 ovelhas, 2 galinhas, 2 vacas e 2 porcos | classe | VillageFarmAnimalsGameTest |
| 103 | Grama ao pé do poste da ovelha amarrada, e o golem sai do curral pela porteira | classe | DesertFixesGameTest, PostGrassGameTest |
| 104 | O que o jogador tirou não volta: árvore, muda ou flor quebrada pelo jogador não é replant… | classe | ConstructionZoneGameTest |
| 105 | Duas colônias da mesma vila viram uma, e a identidade é a vila gerada, não o centro | classe | ColonyIdentityTest, ColonyMergeTriggerGameTest |
| 106 | A vila é uma caixa medida pela vila gerada, e não um raio | classe | BedChoiceGameTest, BedReservationGameTest, BedTeleportGameTest |
| 107 | Marcas no mundo: contorno de chamas no lote, área da vila, dono de cada baú, nome do alde… | classe | BuildSiteGameTest, ChestMarkerGameTest, CraftingLookupGameTest |
| 108 | A Tocha das Almas cancela a obra: uma tocha das almas (também a de parede) posta pelo jog… | cita | LotLightDecorGameTest, MaeSitesGameTest |
| 109 | A casa fundadora BigHouseMOD: toda vila adotada a recebe uma única vez — cópia editada da… | classe | BedChoiceGameTest, BedReservationGameTest, BigHouseFoundationGameTest |
| 110 | Nada que a colônia corta some (R-059 do estudo v2, autor 10-22): o que a terraplanagem do… | cita | CuttingsGameTest, LotTerraformGameTest |
| 111 | Suprimento excepcional só pela lista declarada (R-080 do estudo v2, autor 10-22): o que s… | cita | FarmerKitchenGameTest, SupplyExceptionTest, VillageFarmAnimalsGameTest |
| 112 | Vocabulário único de bloqueio (R-052 do estudo v2, autor 10-22): toda soltura, desistênci… | cita | BlockCodeTest |
| 113 | A obra parada só em peças de lado não prende a vila (autor 10-22, playtest do deserto: o… | cita | BuildProgressGameTest, PieceRescueTest, StuckPiecesGameTest |
| 114 | Ninguém é posto onde o corpo não cabe, e ninguém fica preso para sempre (autor 10-27, jog… | cita | BedTeleportGameTest, PenLiftGameTest |
| 115 | O armazém do mod sobe do chão e é feito do material do bioma (autor 10-27: o armazém nasc… | cita | ColonyModelsGameTest, ConstructionOrderTest, StreetLevelGameTest |
| 116 | A argila aparece na terceira busca vazia, em todo bioma (autor 10-27, jogo da 0.3.93: na… | cita | LocateFallbackGameTest |
| 117 | O pastor recebe ração quando o fazendeiro não produziu (autor 10-27, jogo da 0.3.93: "the… | cita | ShepherdWoolDeficitGameTest |
| 118 | No deserto o bosque do lenhador é o dobro e se espalha pelas bordas (autor 10-27, jogo da… | classe | LargeFarmGameTest, VillageGroveGameTest |
| 119 | A mina desce em caracol, abre salão e desce de novo pelos quatro cantos, e o caminho que… | cita | BlueprintDoorSideTest, MineCircleRouteGameTest, MineEntranceGameTest |
| 120 | A tarefa do lenhador fecha concluída quando o alcance esvazia (autor 10-27, jogo da 0.3.9… | cita | TreeFellingGameTest |
| 121 | A roça conhecida responde primeiro, sempre (autor 10-27, jogo da 0.3.93: 622 "still sweep… | cita | CropRegistryGameTest |
| 122 | O curral é do pastor (autor 10-27, jogo da 0.3.93: 217 entradas em curral na planície e o… | cita | PenFloorsGameTest |
| 123 | A rede de caminhos da vila: toda porta se liga à rede pelo grafo, com o trajeto mais curt… | cita | PathNetworkGameTest, VillagePathPlannerTest |
| 124 | Construção nova nasce a no mínimo 3 blocos de qualquer construção (autor 10-27, D1): o lo… | cita | OriginalHouseGapGameTest, PathNetworkGameTest |
| 125 | Quem assenta o caminho (autor 10-27, D6): o pedreiro, o carpinteiro e o fundidor sem tare… | classe | DesertGraphGroundGameTest, GraphOnlyPathsGameTest, GroundKeeperGameTest |
| 126 | Peça colorida sai branca (autor 10-27, item 5; jogo da 0.3.93: 64 "cama sem lã" e lã pret… | classe | BigHouseEntranceGameTest, BigHouseFoundationGameTest, BigHouseModBlueprintGameTest |
| 127 | Ajudas de quem está sem tarefa do ofício, cada uma com um ofício fixo (autor 10-27, item… | cita | ColonyTorchesGameTest, MineLightRingGameTest |
| 128 | Nenhuma profissão espera mais de 5 minutos por nada (autor 10-27, emenda 11-02): 300 s se… | cita | IdleWatchGameTest, WoolSupplyGameTest |
| 129 | O nome sobre a cabeça tem a cor do estado (autor 10-27): laranja no ofício, azul em ajuda… | classe | ActionJournalGameTest, BuildersGameTest, GradeWorkGameTest |
| 130 | Cinco animais no mesmo poste pedem curral, com prioridade (autor 10-27): o curral do esti… | cita | CrowdedPostGameTest |
| 131 | O chão em volta da obra nova fica na altura da rua (autor 10-27; o anel e a rampa viraram… | cita | DuneCutGameTest |
| 132 | As bancadas do mod têm painel e passivas (autor 10-27): shift+clique mostra titulares, es… | cita | BenchPassivesGameTest |
| 133 | Estoque cheio vira obra e produto (autor 10-28, jogo da 0.3.99: lenhador 74%, pedreiro 48… | classe | BuildFirstGoodsGameTest, ColonyCycleTest, ColonyDetectionGameTest |
| 134 | O adulto que sobra vai ao ofício que a vila espera (autor 10-28, jogo da 0.3.99: 6 de 18… | fora de vigor |  |
| 135 | Tarefa só abre quando pode render (autor 10-28, jogo da 0.3.99): a ordem de estoque de pe… | classe | DesertSupplyGameTest, IdleFixesGameTest, ItemStockGameTest |
| 136 | O fazendeiro alcança como o jogador (autor 10-28, jogo da 0.3.99: roça 2 blocos acima, a… | classe | ActionJournalGameTest, BoneMealRoundGameTest, ColonyFixture |
| 137 | A escada da mina recomeça do topo (autor 10-28, jogo da 0.3.99: o mineiro passou 30 min n… | classe | IdleFixesGameTest |
| 138 | A rua da colônia é só caminho e é da vila (autor 10-28; depois do jogo da 0.3.104: "volta… | cita | StreetSurfaceGameTest |
| 139 | O lote sai do mapa de interesse (autor 10-28, jogo da 0.3.102: casa a 140 blocos, 24 acim… | cita | LotScoreMemoryTest |
| 140 | A rua estica pela ponta mais perto do centro, com um bloco de largura (Regra 186), pedind… | cita | RoadExtensionGameTest |
| 141 | O centro da vila não muda (autor 10-28, taiga simulada: o curral sem lote foi a 98 blocos… | cita | ColonyBoundsTest, ColonySavedDataTest, ConstructionPlannerReachTest |
| 142 | À noite só o preso vai à cama (autor 10-28, taiga simulada: 114 teleportes, um por aldeão… | cita | BedTeleportGameTest, NightHomeRangeGameTest |
| 143 | O baú público enche inteiro (autor 10-28, taiga simulada: 27 vezes o lenhador largou tora… | classe | BenchForTheVillageGameTest, BlockLedgerGameTest, BoneMealRoundGameTest |
| 144 | Alvo de coleta inalcançável sai da memória (autor 10-28, taiga simulada: 3 fazendeiros vo… | cita | SurfaceHitsTest |
| 145 | As camas da vila são as da caixa (autor 10-28, taiga simulada: a sonda de 64 blocos via p… | cita | ColonyBoundsTest, VillageDiaryGameTest |
| 146 | Fundidor e pedreiro produzem mais (autor 10-28, taiga simulada: fundidor 80% e pedreiro 6… | cita | IdleFixesGameTest |
| 147 | O diário da vila bate com o jogo (autor 10-28): cada fato vira VC_EVENT (obra aberta e fe… | cita | VillageDiaryGameTest |
| 148 | A obra nunca fica largada meio pronta (autor 10-28, taiga simulada: casa em "0 blocks lef… | cita | BuildClosingGameTest |
| 149 | Rua sem falha: falha de até 2 blocos de chão natural numa linha reta entre duas colunas d… | cita | HouseSurroundingsGameTest, VillageHelpersGameTest |
| 150 | O pastor só tosquia junto da ovelha (autor 21-11, N05 do jogo da 0.4.115; substitui o alc… | cita | ShepherdGameTest, WoolSupplyGameTest |
| 151 | O aldeão da colônia prefere a rua e evita a água (autor 10-28, jogo da 0.3.104: 4 de 7 te… | cita | ColonyMergeTriggerGameTest, StreetRouteGameTest |
| 152 | O solo da vila nasce suave na geração (autor 10-29: crateras e montanhas no meio das vila… | classe | ClearAbovePieceGameTest, OwnStairsGameTest, VillageApronsTest |
| 153 | Mais ajudas de quem está sem tarefa (autor 10-28, O1/O3/O4/O8; pedido de novo em 10-29),… | classe | BuildFirstGoodsGameTest, GroundSmoothingGameTest, IdleFixesGameTest |
| 154 | Lenhador, fundidor e fazendeiro: os ajustes do O5–O7 (autor 10-28; pedido de novo em 10-2… | cita | VillageGroveGameTest |
| 155 | A boca da mina ganha o portão do autor (10-29, estrutura mine_entrance.nbt, 9×7×5): no lu… | classe | BiomeBlueprintsGameTest, EntrancesAtTheDoorGameTest, MineGateTestAccess |
| 156 | O pedreiro alisa o chão da vila (autor 10-29, 11-06): sem tarefa, uma vez por minuto ele… | classe | BiomeSoilGameTest, CutLimitGameTest, DesertGroundGameTest |
| 157 | O mineiro não quebra o que segura algo solto (autor 10-29, jogo da 0.3.108: o cascalho pe… | classe | MineBunkerGameTest, MineCircleRouteGameTest, MineGravityGameTest |
| 158 | Sem cama no andar de baixo da casa de escada de mão (autor 10-29, jogo da 0.3.108: 9 de 2… | classe | BedChoiceGameTest, BedPlanTest, BedReservationGameTest |
| 159 | O aldeão da colônia pula 2 blocos e por cima da cerca (autor 10-29, depois do jogo da 0.3… | cita | LumberjackGameTest, PenEscapeGameTest |
| 160 | O construtor trabalha do chão, e quem fica num telhado desce. Da zona da obra (pegada + 4… | cita | StreetRouteGameTest |
| 161 | Comer enche a vida (autor 10-29): todo aldeão que come (a comida do inventário, ou para c… | cita | VillagerRulesGameTest |
| 162 | O miolo do cercado fica livre (autor 10-29, jogo da 0.3.110: o cercado nasceu com blocos… | classe | BiomeSoilGameTest, CutLimitGameTest, DesertGroundGameTest |
| 163 | Roça por fazendeiro e pela maior das contas (autor 10-30): a vila abre uma roça para cada… | cita | ConstructionPriorityTest, FarmOwnersTest |
| 164 | Casa de reserva respeita teto de camas (autor 10-30): sem outro tipo com lote, a casa de… | cita | ConstructionPriorityTest, LotTypeRefusalsGameTest |
| 165 | Armazém pequeno antes do grande (autor 10-30): quando a vila precisa de armazenamento, ab… | cita | StoragePriorityGameTest |
| 166 | Transição em volta do lote: após cortar o terreno para a obra, o corredor de seis colunas… | classe | BuildSiteGameTest, DuneCutGameTest, LotEdgeGameTest |
| 167 | Cuidado físico do rebanho: só pastor vivo a até 5 blocos alimenta ou abate. A bancada não… | cita | ShepherdHerdingGameTest |
| 168 | Currais da colônia: um grande misto prioritário por vila e cinco modelos médios no rodízi… | cita | PenModelGameTest |
| 169 | Passagem livre: aldeão da colônia quebra aos poucos as folhas naturais que bloqueiam seu… | classe | LeafPathsGameTest |
| 170 | Lote sem árvores: ao escolher terreno para qualquer estrutura, remove a árvore natural in… | classe | BiomeCoverageGameTest, BiomeSiteGameTest, FoundationPreparationGameTest |
| 171 | Pulo do aldeão (autor 11-04; pulo padrão primeiro desde a 0.4.125): a altura padrão do jo… | cita | PenEscapeGameTest, VillagerRulesGameTest |
| 172 | Água aberta (autor 11-04): com mais de 5 blocos de água à frente, todo aldeão anda cerca… | cita | VillagerRulesGameTest |
| 173 | Zona da obra limpa (autor 11-04): árvore, tronco, folha e flor saem em todas as alturas,… | cita | TreeClearingGameTest |
| 174 | Ponte (autor 11-04): sem caminho a seco na zona da vila, o construtor atravessa a água, a… | fora de vigor |  |
| 175 | Casa do mineiro: ver Regra 211. A casa e a boca da mina entram na rede pelo grafo (Regra… | classe | EntrancesAtTheDoorGameTest, GraphOnlyPathsGameTest, GroundKeeperGameTest |
| 176 | Sinalizador dos caminhos (autor 11-04): /vc mae mostrar ligar\ | cita | RoadMapSyncGameTest |
| 177 | Grafo como mapa de trilhos (autor 11-05): uma linha contínua por corredor, no bloco centr… | cita | CityStreetsTest, EntrancesAtTheDoorGameTest |
| 178 | Acesso livre (autor 11-05): o primeiro bloco fora de toda porta e portão é caminho; portã… | cita | BuildingGapsGameTest, EntrancesAtTheDoorGameTest, TreeClearingGameTest |
| 179 | Zona da obra limpa até o céu (autor 11-05): tudo que é natural e desprotegido na pegada,… | classe | FoundationPreparationGameTest, NeighborTreeLeavesGameTest, TreeAndLeafGameTest |
| 180 | Caminho coberto não é caminho (autor 11-05; emendada pela Regra 231): bloco de caminho se… | cita | KeeperReachGameTest, RoadRulesGameTest |
| 181 | Pulo confere o teto (jogo 11-05): o caminho do aldeão da colônia só sobe onde o corpo cab… | cita | VillagerRulesGameTest |
| 182 | A mina cresce por dentro (autor 11-05): fim de escada abre ramal a partir dos salões que… | cita | WaterMineAccessGameTest |
| 183 | Anel de caminho (autor 11-05): o chão em volta do chafariz é caminho, sem quina fixa no g… | cita | RoadRulesGameTest |
| 184 | Quina é entrada (autor 11-05): da terceira releitura em diante, a quina da plantação mais… | classe | EntrancesAtTheDoorGameTest, GraphFloorGameTest, RoadRulesGameTest |
| 185 | A ponta cresce (autor 11-05, emendada 11-10): por dia, as 4 pontas, uma por lado, avançam… | cita | RoadRulesGameTest |
| 186 | Rua de um bloco (autor 11-05; a rua da vila gerada fica, Regra 316): o caminho a até 3 bl… | cita | RetiredSpursTest, RoadRulesGameTest |
| 187 | Revogada (autor 11-06, ADR-047). A obra pedida não reserva região | classe | LotTypeRefusalsGameTest, MaeFinishGameTest, MaeRescueGameTest |
| 188 | Pedido só do que falta (jogo 11-05): o pedido de peça de obra não abre quando os baús cob… | classe | CraftFamilyGameTest, CraftingGameTest, FurnaceFeedGameTest |
| 189 | Madeira (autor 11-05): dentro da zona de prioridade, o lenhador pega a árvore conhecida m… | cita | ProfessionDemandTest |
| 190 | Cru na reserva (jogo 11-05): com o cru nos baús e a reserva impedindo assar, o fundidor l… | classe | CrusherGameTest, FurnaceFeedGameTest, SmelterGathersGameTest |
| 191 | Pedido sem resultado espera (autor 11-05): 3 fechamentos seguidos sem peça seguram o pedi… | cita | TaskLoopGuardTest |
| 192 | Tora é do carpinteiro (autor 11-05): sem peça a fazer, os outros ofícios fecham a tarefa… | classe | BuilderMaterialsGameTest, ChainRootsGameTest, ColonyFixture |
| 193 | Mineiro alarga o nível (autor 11-05): quem espera ramal cava em volta do salão, até 6 ané… | cita | MineStoneLevelsGameTest, MinerGameTest |
| 194 | Coleta no expediente (autor 11-05): abate do pastor e item do chão só no expediente; emen… | classe | FlockHarvestGameTest, FlockHarvestTest, FlockSurplusGameTest |
| 195 | Reunião do fim do dia (autor 11-05): o expediente acaba em 10000 tiques; até 11000 os ald… | cita | ShepherdGameTest, WorkClockTest |
| 196 | Curral antes do poste (autor 11-05): o pastor leva o animal solto ou amarrado ao curral c… | cita | PenAccessGameTest, ShepherdGameTest |
| 197 | Folha no caminho se corta (autor 11-05): todo aldeão da vila com destino, parado ao lado… | cita | LeafPassageGameTest, LeftTrunksGameTest |
| 198 | Lenhador no interior da vila (autor 11-05): a árvore do centro da vila vem primeiro (até… | cita | TreeNearestGameTest |
| 199 | Sem muda perto de estrutura (autor 11-05): árvore a até 3 blocos de casa, obra ou peça da… | cita | TreeReplantingGameTest |
| 200 | A obra pedida limpa o próprio lote (autor 11-05): árvore natural, folha e mato alto não r… | cita | MaeSitesGameTest |
| 201 | Revogada (autor 11-06, ADR-047). A régua do lote é a do construtor (Regra 213) | fora de vigor |  |
| 202 | Revogada (autor 11-06, ADR-047). A obra pedida não usa a prova por seção | fora de vigor |  |
| 203 | Revogada (autor 11-06, ADR-047). A água entra pelo construtor | fora de vigor |  |
| 204 | Revogada (autor 11-06, ADR-047). A peça da obra é posta pelo construtor | fora de vigor |  |
| 205 | Revogada (autor 11-06, ADR-047). A obra pedida não reserva região e não falha | fora de vigor |  |
| 206 | As pontas do grafo são os lados da vila (autor 11-05, emendada 11-10): fica a ponta mais… | cita | RoadMapSyncGameTest, RoadRulesGameTest |
| 207 | Toda porta térrea é entrada (autor 11-05): o marcador branco fica no primeiro bloco em fr… | cita | DoorFrontsGameTest |
| 208 | Plantação sem anel (autor 11-06): o chão em volta da plantação não é pedido como caminho,… | cita | RoadRulesGameTest |
| 209 | Porta de quintal fechado (autor 11-06): a caixa da peça pode incluir o quintal. Porta cuj… | cita | DoorFrontsGameTest |
| 210 | Toda estrutura onde se entra tem entrada (autor 11-06, 11-07): toda estrutura da vila ger… | cita | StructureEntrancesGameTest |
| 211 | Casa do mineiro na boca em uso (autor 11-06): a casa do mineiro fica ao lado da boca da s… | cita | StructureEntrancesGameTest |
| 212 | Sem tocha sozinha, vela não trava obra (autor 11-06): nenhum aldeão põe tocha da colônia… | cita | ArchitectureRulesTest, LotLightDecorGameTest |
| 213 | A obra MAE é a próxima do construtor (autor 11-06, ADR-047): a obra pedida entra na fila… | cita | MaePatienceGameTest, MaeSitesGameTest |
| 214 | Todo caminho é do grafo, em toda vila (autor 11-06, ADR-048): quem quer caminho só pede a… | cita | GraphOnlyPathsGameTest, PlannedPathsTest, RoadExtensionGameTest |
| 215 | O pedreiro ocioso ajuda no caminho e no chão (autor 11-06): sem tarefa do ofício, ele cal… | cita | GraphOnlyPathsGameTest |
| 216 | A rede é o grafo (autor 11-06, ADR-048): quem pergunta por onde se anda, o que está perto… | cita | GraphOnlyPathsGameTest |
| 217 | A ceia alimenta com o trigo de qualquer baú (autor 11-06): com fazendeiro na vila, a ceia… | cita | VillageMealsGameTest |
| 218 | A vila continua construindo (autor 11-06, muda a decisão de 10-12 de não repetir): com um… | cita | ConstructionOrderTest, VillageKeepsBuildingGameTest |
| 219 | Rotina à vista de quem está sem tarefa (autor 11-06; a visita ao vizinho só com a trava d… | cita | IdleRoutineGameTest, ResidentsGameTest |
| 220 | Quem não tem ofício trabalha na vila (autor 11-06, exceção à regra temporária de 11-02):… | cita | GraphOnlyPathsGameTest |
| 221 | A vila gasta o que produz (autor 11-06): depois da ceia, cada adulto come 1 ponto de comi… | cita | VillageConsumesGameTest, VillageMealsGameTest |
| 222 | O socorro do MAE (autor 11-06, ADR-049): depois de 2 voltas inteiras sem lote para a próx… | cita | MaePatienceGameTest, MaeRescueGameTest |
| 223 | Branco só onde se entra (o nó passou para o primeiro chão fora da estrutura pela Regra 30… | cita | CityStreetsTest, DoorFrontsGameTest, EntrancesAtTheDoorGameTest |
| 224 | Todo caminho conta e liga em reta (autor 11-10, ADR-050): o grafo lê o caminho da caixa e… | cita | GraphStabilityGameTest, GraphStabilityTest |
| 225 | O trecho que ficou trava (a trava passou a ser por aresta de rosa a rosa pela Regra 306;… | cita | GraphStabilityGameTest, GraphStabilityTest, RoadGraphStoreTest |
| 226 | Socorro da vila inteira, em bairro (autor 11-10, ADR-051): só a volta sem lote da casa co… | cita | LotTypeRefusalsGameTest, MaeFinishGameTest, MaePatienceGameTest |
| 227 | Água interna sob a obra pedida (autor 11-10, ADR-051): a obra do jogador aterra a água da… | cita | MaeFinishGameTest |
| 228 | Ruína de save antigo sai (autor 11-10, ADR-051): a obra MAE que uma versão anterior deixo… | cita | MaeFinishGameTest |
| 229 | As pontas levam a vila para fora (autor 11-10, ADR-052): uma ponta azul por lado da caixa… | cita | RoadRulesGameTest, RoadSidesTest |
| 230 | A zona alcança a ponta (autor 11-10, ADR-052): a ponta calçada que sai 7 blocos ou mais d… | cita | RoadRulesGameTest |
| 231 | Caminho sob laje e ponta na extremidade (autor 11-10, sobre o jogo da 0.4.47): o grafo lê… | cita | RoadRulesGameTest |
| 232 | A obra manda no artesão (autor 11-10, sobre a análise docs/audit/2026-11-10-qualidade-das… | cita | ProfessionBalanceGameTest |
| 233 | A vaga segue a falta (autor 11-10): com comida em falta, o fazendeiro vem primeiro na lis… | cita | ColonyCycleTest, ProfessionDemandTest, StockCeilingTest |
| 234 | O trecho travado sai verde (só aresta travada pela Regra 306 sai verde; autor 11-11): no… | cita | RoadMapSyncGameTest |
| 235 | Pastor pelo rebanho (autor 11-11, opção P1 de docs/audit/2026-11-11-atividade-das-profiss… | cita | ProfessionDemandTest |
| 236 | Pedreira de superfície no deserto (autor 11-11, opção M1): na vila de deserto, o mineiro… | cita | DesertQuarryGameTest |
| 237 | Composteira pela roça (autor 11-11, opção F2): o fazendeiro sem colheita, canteiro nem la… | cita | FarmerCompostGameTest |
| 238 | Rebanho solto cresce com comida sobrando: fora do manejo por curral, o pastor pode alimen… | cita | FlockHarvestTest, FlockSurplusGameTest |
| 239 | Todo animal que procria com comida (autor 11-11, opção P4): o pastor cria ovelha, vaca, p… | cita | FlockSurplusGameTest |
| 240 | Lã guardada vira peça de lã (autor 11-11, opção P5): o pastor sem tarefa, com mais de 16… | cita | ShepherdWoolGoodsGameTest, VillageItemsGameTest |
| 241 | Plantação grande do deserto (autor 11-11): a plantação do mod tem 16x16, borda de tora co… | cita | BuilderGameTest, LargeFarmGameTest |
| 242 | Quem arruma o chão (autor 11-11; a sobra da vila gerada fica, Regra 316): nenhum bloco de… | cita | BuildingGapsGameTest, GraphOnlyPathsGameTest, GroundKeepersTest |
| 243 | Baú de qualquer lugar (autor 11-11, opção T4 de docs/audit/2026-11-11-jogo-0453.md): todo… | cita | VillageChestReachGameTest |
| 244 | Fora da simulação não congela (autor 11-11, opção T1c de docs/audit/2026-11-11-jogo-0453.… | cita | PinnedOnFlatGameTest |
| 245 | Cama longe vem para perto (autor 11-11, opção T3b): na troca de camas do amanhecer (Regra… | cita | BedPlanTest |
| 246 | Arrumar o chão é trabalho (autor 11-11, opção O2a): quem nivela, tapa buraco ou devolve a… | cita | WorkTimeSwingGameTest, WorkTimeTest |
| 247 | Construtor sem obra arruma o chão (autor 11-11, opção O1b): o construtor sem obra aberta,… | cita | GroundSmoothingGameTest |
| 248 | Um terço da madeira fica em tora (autor 11-11, opção O2c): o carpinteiro converte em tábu… | cita | RawWithoutReserveTest |
| 249 | Fundição sem cru chama o pedreiro (autor 11-11, opção O2b-1): a cada ciclo, a tarefa de f… | cita | FurnaceFeedGameTest |
| 250 | A rua nasce no chão novo (autor 11-11, opção A): na geração, a coluna que o solo da vila… | cita | VillageGroundGameTest |
| 251 | Flor e muda não seguram a coluna (autor 12-11, opção A): na geração, a varredura do topo… | cita | VillageGroundGameTest |
| 252 | Acessório é enfeite (autor 12-11, opção A): peça accessory da vila gerada (plains_accesso… | cita | LampPostPlanTest, VillageGroundGameTest |
| 253 | O curral leva terra no solo (autor 12-11): o piso de grama da planta de curral sobre pedr… | cita | PenModelGameTest, StreetLevelGameTest |
| 254 | Patamar nas dobras da escada da mina (autor 12-11, ADR-053): cada dobra do caracol ganha… | cita | MineLandingGameTest, MineSaveTest, MineShaftLayoutTest |
| 255 | Animal na corda vai para o curral (autor 12-11, opções A e B): com curral na vila, o past… | cita | ShepherdTetherGameTest |
| 256 | O arco da mina e a árvore com folha (autor 12-11, opções 1 e 2): a boca da mina ganha um… | cita | LumberjackGameTest, MineLandingGameTest, MinerGameTest |
| 257 | Areia e argila sem reserva de cru (autor 12-11, solução 3 da reanálise dos logs): areia,… | cita | RawWithoutReserveTest |
| 258 | O adiantamento lê todas as estruturas da vila (autor 12-11, solução 2 da reanálise dos lo… | cita | BiomePiecesGameTest |
| 259 | Um aldeão de cada profissão na vila nova (autor 12-11; as camas da casa também contam os… | cita | VillageFoundationGameTest |
| 260 | Casa do mineiro na fundação (autor 12-11): quando a BigHouseMOD acaba de ser posta, a fun… | cita | MinerHomeFoundationGameTest |
| 261 | Poste de luz nas ruas fixas (autor 12-11, opção B): base de 1 bloco de pedra do bioma (ar… | cita | LampPostGameTest, LampPostPlanTest |
| 262 | Cada estrutura do mod na versão do bioma (autor 12-11, troca automática): ao erguer uma e… | cita | BiomeBlockSwapTest, BiomeBlueprintsGameTest |
| 263 | O fundidor funde onde está (autor 13-11, jogo da 0.4.68): a fundição não exige que o fund… | cita | ClayLoopGameTest, SmelterGameTest |
| 264 | O grafo nunca passa sobre a água (autor 13-11, jogo da 0.4.68): nenhuma linha do grafo de… | cita | CityStreetsTest, EntrancesAtTheDoorGameTest |
| 265 | O grafo não atravessa estrutura (autor 13-11, jogo da 0.4.68, opção "parede e casas Vanil… | cita | CityStreetsTest |
| 266 | Uma casa do mineiro basta (autor 13-11, jogo da 0.4.68): com uma casa do mineiro pronta n… | cita | StructureEntrancesGameTest |
| 267 | Plantação grande em todo bioma (autor 13-11, jogo da 0.4.68: fazendeiro da planície com 0… | cita | LargeFarmGameTest |
| 268 | O bosque acha o chão em qualquer altura (autor 13-11, jogo da 0.4.68: 0 mudas plantadas,… | cita | VillageGroveGameTest |
| 269 | O prazo do pastor pela distância (rumo a curral, sem prazo pela Regra 309; autor 13-11, j… | cita | ShepherdHerdingGameTest |
| 270 | Sem ofício fora das análises (autor 13-11, ADR-055 item 7): o aldeão sem ofício do mod nã… | cita | WorkTimeSwingGameTest, test_action_report, test_time_ledger |
| 271 | A muda do bosque surge se faltar no estoque, também no deserto (autor 13-11, ADR-055 item… | cita | VillageGroveGameTest |
| 272 | Corante das flores (autor 13-11, ADR-055 item 11): no ócio do ofício, o pastor colhe uma… | cita | ShepherdDyesGameTest |
| 273 | Um construtor por vila (autor 13-11, ADR-055): a vila tem uma obra aberta por vez, então… | cita | ProfessionGrowthTest, ProfessionShunTest |
| 274 | A obra conta como trabalho do construtor (autor 13-11, ADR-055 item 14): sem trabalho med… | cita | BedChoiceGameTest |
| 275 | Soleira de casa não é curral (autor 13-11, jogo da 0.4.75): o que se alcança passando por… | cita | FencedInGameTest, PenEscapeOutTest |
| 276 | Alçapão em pé se pula e se evita (autor 13-11, jogo da 0.4.79): o alçapão aberto prende c… | cita | FencedInGameTest |
| 277 | O lenhador encosta na árvore (autor 13-11, jogo da 0.4.79; revoga o corte de longe de 202… | cita | TreeChoiceSpeciesGameTest, TrunkStandGameTest |
| 278 | Água só sem caminho seco (autor 13-11, jogo da 0.4.75; muda a decisão de 2026-11-01): for… | cita | ColonyPathingGameTest, MinerCautionGameTest |
| 279 | Solto é quem saiu do lugar (autor 14-11, jogo da 0.4.75): o encalhado por congelar duas v… | cita | StrandedWorkersTest |
| 280 | Árvore no caminho não trava o calçamento (autor 14-11, jogo da 0.4.75): a árvore (tronco… | cita | LeafPathsGameTest, PathTreeClearingGameTest |
| 281 | Tronco posto sai no log (autor 13-11, jogo da 0.4.79): todo tronco que o mod põe no mundo… | cita | LeafPathsGameTest |
| 282 | Só a rede reserva chão contra lote (autor 14-11, jogo da 0.4.79): com a rede publicada pe… | cita | BuildSiteGameTest |
| 283 | O pastor recolhe só dentro da caixa da vila (autor 14-11, opção B da varredura dos GameTe… | cita | PenAccessGameTest, ShepherdGameTest, ShepherdHerdingGameTest |
| 284 | O animal atravessa o portão amarrado (autor 14-11, VF-010, opção "prender ao portão"): en… | cita | PenTetherGameTest |
| 285 | Aldeão preso na água sai (autor 14-11, jogo da 0.4.84: vários ofícios presos na água): o… | cita | WaterRescueGameTest |
| 286 | O mineiro novo dorme junto da mina (autor 14-11, jogo da 0.4.84: a cama ao lado da mina n… | cita | BedChoiceGameTest |
| 287 | O fazendeiro entra na plantação de borda de tora (autor 15-11, jogo da 0.4.85: o fazendei… | cita | ColonyPathingGameTest, IdleFixesGameTest, LogFloorGameTest |
| 288 | Nenhuma estrutura da vila nasce sobre água (autor 15-11, jogo da 0.4.86: casas e lampião… | cita | VillageCoreTest, VillageGroundGameTest |
| 289 | A plantação grande trabalha (autor 15-11, jogo da 0.4.86: 167 canteiros arados e 5 planta… | cita | FarmSharesTest, FarmerTillLoopGameTest, LargeFarmSeedsGameTest |
| 290 | Tronco inteiro e folha no caminho (autor 15-11, G7 da ADR-056; jogo da 0.4.85: "sobrou um… | cita | TreeAndLeafGameTest, WaterTerrainControlGameTest |
| 291 | O grafo pisa na tábua de rua e na frente de toda porta (autor 15-11, G1 e G5 da ADR-056;… | cita | GraphFloorGameTest |
| 292 | Sem torre de minério e sem ar protegido no alisamento (autor 15-11, G3 da ADR-056, escolh… | cita | OreTowerGameTest, VillageGroundGameTest |
| 293 | O pátio da boca da mina (autor 15-11, G4 da ADR-056; o nó de entrada passou para sob o ar… | cita | MineYardGameTest |
| 294 | O Zelador tira os blocos soltos e os ociosos tiram os tocos (G6 da ADR-056, emenda da Reg… | cita | StrayBlocksGameTest |
| 295 | A ligação do grafo não some na montanha (autor 15-11, jogo da 0.4.88, opção 3). O grafo o… | cita | EntrancesAtTheDoorGameTest, GraphFloorGameTest |
| 296 | As estruturas da vila nascem no solo suavizado (autor 15-11, jogo da 0.4.88 em montanha,… | cita | VillageBlendTest, VillagePiecesGameTest |
| 297 | O chão em volta da obra nova é suavizado como o da vila (autor 15-11, jogo da 0.4.88 em m… | cita | CutLimitTest, GradeLayersGameTest, SiteSurroundingsGameTest |
| 298 | A vila nova nasce enxuta (autor 15-11, jogo da 0.4.88, opção C corrigida: 9 aldeões da vi… | cita | HiringProperties, IdleFixesGameTest, ProfessionDemandTest |
| 299 | Entrega do rebanho. O abate preserva animais na guia ou em coleta. Na entrega, abre a por… | cita | FlockHarvestGameTest, ShepherdHerdingGameTest |
| 300 | A porta e as partes soltas entram no grafo (autor 16-11, jogo da 0.4.89, opção C com o ro… | nenhum |  |
| 301 | A argila aparece na hora pedida (só para obra e com teto de 64 guardadas pela Regra 308;… | cita | ClayLoopGameTest, ClayOnRequestGameTest, RockMillGameTest |
| 302 | O nó da mina fica sob o arco (autor 16-11, jogo da 0.4.89, opção A; muda o nó de entrada… | cita | MineNodeGameTest, MineYardGameTest |
| 303 | A frente da porta nasce no piso dela (a entrada passou para a primeira coluna livre e gan… | cita | DoorFrontsGameTest |
| 304 | Casa da vila não fica sem solo (autor 16-11, jogo da 0.4.89, opção A+B: casa suspensa sob… | cita | FallingSandGuardGameTest, UnderPieceFillGameTest |
| 305 | A entrada da casa e o patamar em volta ficam no piso (autor 17-11, jogo da 0.4.90, opção… | cita | DoorFrontsGameTest, EntrancesAtTheDoorGameTest, VillagePiecesGameTest |
| 306 | Só a aresta inteira de rosa a rosa fica fixa (autor 17-11, jogo da 0.4.90, opção B: fixed… | cita | GraphStabilityGameTest, LampPostGameTest, RoadMapSyncGameTest |
| 307 | Telhado não é chão do grafo (autor 17-11, jogo da 0.4.90, opção A: cinco das seis portas… | cita | GraphFloorGameTest |
| 308 | A fundição para na quantidade pedida, e a argila só surge para a obra (autor 17-11, jogo… | cita | ClayLoopGameTest, ClayOnRequestGameTest |
| 309 | O pastor leva o animal até o curral, seja qual for a distância (autor 17-11, jogo da 0.4.… | cita | ShepherdHerdingGameTest |
| 310 | O fazendeiro põe pó de osso em cada pé, uma volta por vez (autor 17-11, jogo da 0.4.90, o… | cita | BoneMealRoundGameTest, FarmerGameTest |
| 311 | O pedreiro mói a areia antes de a obra pedir (autor 17-11, jogo da 0.4.90, opção B: 525 p… | cita | CrusherGameTest |
| 312 | O mineiro preso sobe rumo à borda da vila (autor 17-11, jogo da 0.4.90: o mineiro ficou p… | cita | ClimbOutwardGameTest |
| 313 | Depois do degrau da porta, a entrada fica no chão (autor 17-11, jogo da 0.4.91, opção 1A:… | cita | DoorFrontsGameTest, OwnStairsGameTest, VillagePiecesGameTest |
| 314 | A casa do mod nasce com caminho na porta (autor 17-11, jogo da 0.4.91, opção 2A: a porta… | cita | DoorPathsGameTest |
| 315 | O fazendeiro semeia a terra comum até o fim, e o alvo recusado fica de lado (autor 18-11,… | cita | FarmerSetAsideTest, FarmerTillLoopGameTest |
| 316 | A rua da vila gerada não é sobra (autor 18-11, estudo do grafo §3.4, corte do laço: a pas… | nenhum |  |
| 317 | O log conta as mudanças do grafo no dia (autor 18-11, estudo do grafo §8 e §9 passo 2): a… | cita | RoadGraphChangesTest |
| 318 | Três modos do grafo, um ligado por vez (autor 18-11, ADR-057): o grafo de ruas é montado… | cita | RoadMapRunsTest |
| 319 | Modo regioes: o grafo refeito só onde mudou (autor 18-11, ADR-057, modo 2; emendada no me… | cita | RoadRegionEventsGameTest, RoadRegionsTest |
| 320 | Modo vizinhanca: o grafo nasce das entradas, liga todas e cresce (autor 18-11, ADR-057, m… | cita | NeighborhoodRoadsTest |
| 321 | A porta do jogador é entrada do grafo (autor 18-11, para todos os modos do grafo; cumpre… | cita | PlayerDoorsGameTest |
| 322 | Só se calça a aresta estável (autor 18-11, para todos os modos do grafo, junto da ideia d… | cita | EntrancesAtTheDoorGameTest, RoadStabilityTest |
| 323 | O terreno da vila inteira arrumado pelos aldeões (autor 18-11, escolha "a vila inteira":… | cita | GradePlanTest, TerrainDefectsTest, TerrainQueueGameTest |
| 324 | O lenhador encosta no carvalho de copa baixa (autor 18-11, escolha "tirar a folha"): quan… | cita | TrunkStandGameTest |
| 325 | A plantação grande arada e semeada inteira (autor 18-11, escolha "ler o molde e semear es… | cita | LargeFarmBedsGameTest |
| 326 | A árvore sai inteira, com galho e tronco ligados (autor 19-11, jogo da 0.4.93, escolha "t… | cita | PathTreeClearingGameTest |
| 327 | O curral é um lugar (autor 19-11, jogo da 0.4.93 em planície, ADR-058, pacote B): na leit… | cita | ShepherdRoundGameTest |
| 328 | O pastor desiste do desgarrado que não alcança (autor 19-11, ADR-058; emenda a Regra 309)… | cita | ShepherdRoundGameTest |
| 329 | A ronda do pastor (autor 19-11, ADR-058; emenda a Regra 72): uma vez por dia, no expedien… | cita | ShepherdRoundGameTest |
| 330 | O Zelador, dono do chão da vila (autor 19-11, ADR-059, pacote B; nome "Zelador", sem banc… | cita | GraphOnlyPathsGameTest, GroundKeepersTest, GroundSmoothingGameTest |
| 331 | O caminho atravessa o feno (autor 19-11, ADR-059): no cálculo do grafo, o fardo de feno s… | cita | GroundKeeperGameTest |
| 332 | O pasto do curral não é roça (autor 19-11, jogo da 0.4.93 em planície, ADR-060; emenda a… | cita | FarmRoundGameTest |
| 333 | A ronda da roça (autor 19-11, ADR-060, pacote B; emenda a Regra 267): sem tarefa de comid… | cita | FarmRoundGameTest |
| 334 | O chão que o jogador mexeu fica como ele deixou (autor 20-11, jogo da 0.4.93 em planície,… | cita | CaveMouthsGameTest, GradeLayersGameTest, LotTerraformGameTest |
| 335 | O grafo nunca busca porta do andar de cima (autor 20-11, jogo da 0.4.93 em planície: a en… | cita | BigHouseEntranceGameTest, DoorFrontsGameTest |
| 336 | A descida cavada (autor 20-11, jogo da 0.4.93 em planície, escolha A3 da pesquisa docs/re… | cita | MineStepDownGameTest |
| 337 | Nada solto em cima da peça da vila (autor 20-11, jogo da 0.4.93 em montanha: pedra, terra… | cita | ClearAbovePieceGameTest |
| 338 | A BigHouseMOD nasce na altura das casas (autor 20-11, jogo da 0.4.93 em montanha, escolha… | cita | BigHouseLevelGameTest, FoundationLotSearchTest |
| 339 | O ofício não segura pedido impossível (autor 20-11, jogo da 0.4.93 em planície, opções O1… | cita | CraftBarrierTest, SmelterReleaseGameTest, WaitReasonsTest |
| 340 | A reserva por classe de bloco (autor 20-11, fase 2 do plano de ofícios e reservas, ADR-06… | cita | AdvanceStockTest, BiomePiecesGameTest, BlockReserveTest |
| 341 | O contratado perde o ofício Vanilla na hora (autor 20-11: viu um trabalhador do mod ganha… | cita | VanillaTradeAfterHireGameTest |
| 342 | O registro de blocos (autor 20-11, fase 3 do plano de ofícios e reservas, ADR-062): por c… | cita | BlockLedgerGameTest, BlockLedgerTest, test_stock_report |
| 343 | A medida das travas de cru (autor 20-11, fase 4 do plano de ofícios e reservas, ADR-062):… | cita | KeepLedgerTest, test_stock_report |
| 344 | A telemetria dos aldeões e dos itens (autor 20-11, plano docs/research/2026-11-20-telemet… | cita | ItemFlowGameTest, TaskTraceGameTest, VillagerDayGameTest |
| 345 | O conflito com o jogador e a reafirmação (autor 20-11, telemetria F1 a F3b do plano docs/… | cita | EditLedgerGameTest, test_player_report |
| 346 | Salvar todas as análises de uma vez (autor 20-11): /vc salvar, comando de operador desde… | cita | SnapshotCommandGameTest |
| 347 | O miolo da vila segue a forma das peças (autor 20-11, jogo da 0.4.110: "terreno quadrado… | cita | VillageApronsTest, VillageCoreTest |
| 348 | Uma descida por arco (autor 20-11, jogo da 0.4.111: muitas aberturas de mina em volta do… | cita | MineDigLimitTest, MineLooseGameTest, MineOneDescentTest |
| 349 | Menos matéria-prima retida nos baús (autor 21-11, análise A8, ADR-062): a reserva de pó d… | cita | BoneMealRoundGameTest, BuildFirstGoodsGameTest, IdleFixesGameTest |
| 350 | A terra excedente fica no chão (autor 21-11, análise A7, exceção à Regra 48): ao passar p… | cita | GroundPickupGameTest |
| 351 | Grama e caminho na telemetria (autor 21-11, análise A9, emenda à Regra 345): sem autor de… | cita | EditLedgerGameTest, MineFloorGameTest, SiteSurroundingsGameTest |
| 352 | Tijolos de pedra quando falta argila (autor 21-11, análise A6, emenda à Regra 88): sem ar… | cita | BiomeBlueprintsGameTest, ItemStockGameTest |
| 353 | Tochas da colônia na mina (autor 21-11, análise A2, exceção à Regra 212): o mineiro insta… | cita | ArchitectureRulesTest, MineLandingGameTest, MineShaftLightsTest |
| 354 | Cinco mudas por lenhador no bosque perto da vila (autor 21-11, análise A3a): o lenhador u… | cita | VillageGroveGameTest |
| 355 | O pastor que tosquia dentro do cercado está trabalhando (autor 25-11, escolha C do N05):… | cita | ShepherdPenGraceGameTest |
| 356 | O chão que o Zelador mexe não estraga a vila (autor 25-11, jogo da 0.4.136 no deserto, es… | cita | BlockedDoorsGameTest, FallingSandGuardGameTest, MineCircleGameTest |
| 357 | O plano de alturas da vila (autor 25-11, ADR-063, G5 do jogo da 0.4.136, decisões 🅲: "a v… | cita | GradeCorridorGameTest, GradeWorkGameTest, KeeperReachGameTest |
| 358 | Calçar não tira a vez do resto do chão (autor 25-11, jogo da 0.4.139, escolha E1 🅰️: o Ze… | cita | GroundKeeperPavingGameTest |
| 359 | A boca da mina nasce no chão aberto e alcançado a pé (autor 25-11, jogo da 0.4.139 no des… | cita | GradeLayersGameTest, MineMouthInsideGameTest, MineMouthSurfaceGameTest |
| 360 | O nó de entrada fica na frente da porta, e o da plantação no meio do lado (autor 25-11, n… | cita | DoorFrontsGameTest, EntrancesAtTheDoorGameTest, FallingSandGuardGameTest |
| 361 | A foto do terreno da vila (autor 25-11, ADR-064, programa 🅲: medições profundas do estado… | cita | TerrainSnapshotGameTest |
| 362 | Bloco de trabalho não é telhado, e a descida não vira laço (autor 25-11, nota do jogo da… | cita | RoofDescentGameTest |
| 363 | O aterro usa o chão do bioma (autor 25-11, G1 🅲 do jogo da 0.4.136 e notas do jogo da 0.4… | cita | BiomeSoilGameTest |
| 364 | Só o Zelador muda o terreno, e só o chão natural (autor 25-11, nota do jogo da 0.4.141, e… | cita | StreetKeptGameTest, VillagePieceGroundGameTest |
| 365 | O viveiro só nasce a céu aberto (autor 25-11, nota do jogo da 0.4.143, escolha H3 🅰️: "nã… | cita | NurserySkyGameTest |
| 366 | A porta que olha para fora não leva o nó para trás da casa (autor 25-11, notas do jogo da… | cita | DoorFrontsGameTest |
| 367 | Toda entrada de construção se liga ao grafo sem esperar a vez (autor 25-11, notas do jogo… | nenhum |  |
| 368 | Sem vala em volta da obra, e a cova funda perto das construções é enchida (autor 25-11, n… | cita | OpenSiteRingGameTest |
| 369 | A casa grande é andável por dentro (autor 26-11, H5 do jogo da 0.4.143, o pastor preso no… | cita | BigHouseModBlueprintGameTest, DoorPathsGameTest, StreetLevelGameTest |
| 370 | Baú novo não tira o acesso a uma cama (autor 26-11, H5 do jogo da 0.4.143: "todos baú est… | cita | ChestPassageGameTest |
| 371 | A entrada da mina e as portas perto dela entram no grafo (autor 26-11, notas do jogo da 0… | cita | MineYardGameTest |
| 372 | A coleira da cama (autor 26-11, notas do jogo da 0.4.145, escolha J1 🅱️ com o raio contad… | cita | HomeLeashGameTest |
| 373 | A plantação sem lote perto espera a busca da casa terminar (autor 26-11, notas do jogo da… | cita | FarmPostponeTest, FirstBuildsTest |
| 374 | Curral e plantação grandes primeiro: o primeiro curral grande e a primeira plantação gran… | cita | FirstBuildsTest |
| 375 | O log diz por que os lotes foram recusados (autor 26-11, notas do jogo da 0.4.145, escolh… | cita | LotRefusalsDayTest |
| 376 | O construtor mora perto da obra (autor 26-11, notas do jogo da 0.4.145, J7: "o construtor… | cita | BuilderHomeGameTest |
| 377 | O degrau de fuga some em um dia (autor 26-11, notas do jogo da 0.4.145, escolha J4 🅱️: "i… | cita | TemporaryStepsGameTest |
| 378 | O lenhador leva o galho solto e a copa (autor 26-11, notas do jogo da 0.4.145, escolha J5… | cita | LumberjackGameTest, TreeLeftoversGameTest |
| 379 | A água do curral grande fora da reta dos portões (autor 26-11, nota do jogo da 0.4.145, J… | cita | test_large_animal_pen |
| 380 | A vila nasce com animais: na fundação da casa grande nasce a oeste dela um casal adulto d… | cita | FlockHarvestTest, FoundationAnimalsGameTest, PenFeedingGameTest |
| 381 | Areia e cacto aparecem sob pedido (autor 26-11, K1 do jogo da 0.4.148: "areia e cacto dev… | cita | ClayOnRequestGameTest |
| 382 | A casa do fazendeiro perto da plantação grande (autor 26-11, K2 do jogo da 0.4.148: "adic… | cita | FarmerHomeTest |
| 383 | O ofício não troca, e a troca é dita (autor 26-11, K3 🅲 do jogo da 0.4.148: "nenhum aldeã… | cita | BuilderMaterialsGameTest, ProfessionLockTest, ProfessionShunTest |
| 384 | O diário dos blocos (autor 26-11, K3 do jogo da 0.4.148: "uma função para registrar cada… | cita | BlockJournalTest, test_block_report |
| 385 | Muda com espaço (autor 26-11, K4 🅱️ do jogo da 0.4.148: "rebentos não devem ser plantados… | cita | NurserySkyGameTest, TreeNurseryGameTest |
| 386 | O caminho da mina à casa do mineiro (nota do jogo da 0.4.148, K5 🅱️: "o caminho do arco d… | cita | CityBlocksTest, MineHomeWayGameTest, MineHomeWayTest |
| 387 | A casa do lenhador na borda (autor 26-11, J4 🅱️ do jogo da 0.4.145 e K7 🅱️ do jogo da 0.4… | nenhum |  |
| 388 | A ligação planejada tem estado e fica no save (ADR-065 §6 e §8, etapa 1, no modo vizinhan… | cita | CityBlocksTest, EmptyGraphQueueGameTest, PlannedGraphEdgesTest |
| 389 | A malha de cidade (ADR-065, emenda de 27-11, M1 🅲 do jogo da 0.4.151: "deixar todos em li… | cita | CityStreetsTest, NeighborhoodRoadsTest, PlannedGraphEdgesTest |
| 390 | Só se calça o travado, e só sai o que a colônia pôs (ADR-065 etapa 2; jogo da 0.4.150: de… | cita | EntrancesAtTheDoorGameTest, LockedStepsTest, PathTrimKeeperGameTest |
| 391 | O plano de alturas é a única régua, e o Zelador nivela ao lado da coluna (L3 🅱️ do jogo d… | cita | BuildingGapsGameTest, GradeChainGameTest, GradeWorkGameTest |
| 392 | A casa de ofício, por enquanto igual à do mineiro (H5, item 6, autor 27-11: "faça todas a… | cita | TradeHouseModelsTest, TradeHouseSignGameTest |
| 393 | O centro da vila é o lugar do sino, e não muda mais (G1 🅳 do jogo de 12-02 na 0.4.155, AD… | cita | BellCenterGameTest, ColonyBellCenterTest, ReachMapGameTest |
| 394 | O telhado não é ponto de interesse (autor 02-12: "por que os aldeões tentam subir nos tel… | cita | ReachMapGameTest |
| 395 | O degrau de fuga sai mesmo depois de reabrir o mundo, o desvio não termina no telhado, e… | cita | DetourStoneGameTest, DetourWalkerGameTest, TemporaryStepsGameTest |
| 396 | O nitwit não conta para as vagas (G3 🅲 do jogo de 12-02 na 0.4.155: a vila tinha 6 adulto… | cita | HiringGapsTest, VillageFoundationGameTest |
| 397 | A casa grande tem porta dupla e hall livre (G4 do jogo de 12-02 na 0.4.155: o baú do carp… | cita | BigHouseEntranceGameTest, BigHouseModBlueprintGameTest, test_house_rules |
| 398 | O piso de tábua coberto não é rua (G5 🅰️ do jogo de 12-02 na 0.4.155: dos 7 pedaços solto… | cita | GraphFloorGameTest |
| 399 | A coleira é a área da vila, e não a cama (defeito 1 do jogo da 0.4.160, opção C do autor:… | cita | HomeLeashGameTest |
| 400 | O pedreiro faz areia com terra (opção C do autor, jogo da 0.4.160: "criar uma alternativa… | cita | CrusherGameTest |
| 401 | Toda contratação diz quem e qual ofício (opção C do autor, jogo da 0.4.160: "criar um mod… | cita | HiringGapsTest |
| 402 | O mapa de alcance nunca parte de cima do sino (defeito 2 do jogo da 0.4.160: com o centro… | cita | ReachMapGameTest |
| 403 | O pastor com o animal na corda não vai para a cama (opção A do autor, defeito 5 do jogo d… | cita | BedTeleportGameTest, ShepherdNightLeadGameTest |
| 404 | Com a obra pedindo tora, o lenhador corta a árvore mais perto dele (opção A do autor, def… | cita | TreeNearestGameTest |
| 405 | O mineiro contratado dorme junto da mina, e a escada diz onde está a água (opção C do aut… | cita | BedChoiceGameTest, MineFluidSourceGameTest |
| 406 | A copa da árvore não esconde o curral (opção C do autor, revisão da regra da ovelha em 03… | cita | ShepherdRoundGameTest |
| 407 | O diário dos lotes (autor 03-12, notas do jogo da 0.4.164: "uma ferramenta que anota todo… | cita | DuneCutGameTest, LotJournalTest, test_lot_report |
| 408 | O sinalizador da escolha de lotes (autor 03-12, jogo da 0.4.164: "criar um comando que li… | cita | LotJournalTest, LotMarkerTest |
| 409 | A casa do lenhador nasce com a vila (autor 03-12, jogo da 0.4.164: "a casa do lenhador de… | cita | LumberjackHomeGameTest |
| 410 | O lenhador corta primeiro o bosque dele (autor 03-12, escolha "a1 e lenhador" do jogo da… | cita | LumberjackHomeGameTest |
| 411 | A casa do lenhador nasce na borda da vila (autor 03-12, jogo da 0.4.165: "só procurar das… | cita | EdgeLotSearchTest, LumberjackHomeGameTest |
| 412 | O arco da mina e a casa do mineiro nascem juntos (autor 03-12, jogo da 0.4.165: "a estrut… | cita | MinerHomeFoundationGameTest, test_compose_mine_camp |
| 413 | A área da vila contém toda estrutura que nasceu nela (autor 03-12: "a área da vila deve i… | cita | VillageAreaGameTest, VillageGrowthTest, VillageMeasureGameTest |
| 414 | A casa grande nasce perto das casas da vila (autor 03-12, jogo da 0.4.166: a casa nasceu… | cita | BigHouseLevelGameTest, FoundationLotSearchTest |
| 415 | O mapa de zonas livres escolhe o lote (autor 04-12, jogo da 0.4.167: "se o quadrado possu… | cita | FreeGroundSearchTest, FreeGroundTest, FreeZoneMapGameTest |
| 416 | A cerca do curral fica inteira (autor 04-12, jogo da 0.4.155: o curral grande fechou com… | cita | PenFenceGameTest |
| 417 | Porteira fechada no pulo e rebanho parado na entrega: o pastor pula a cerca com a porteir… | cita | PenGateGameTest, PenTetherGameTest |
| 418 | O animal preso na corda salta (autor 04-12, jogo da 0.4.166: a ovelha ficou 17 minutos na… | cita | HerdHopGameTest |
| 419 | A segunda mina tem casa na divisa (autor 04-12, opção 1, ADR-068). A partir de 26 constru… | nenhum |  |
| 420 | O lote livre abre a própria rua (autor 08-12, jogo da 0.4.184: a vila parou depois da 1ª… | cita | FreeGroundFarTest, FreeGroundSearchTest, FreeZoneFarLotGameTest |
| 421 | O mineiro nunca para de minerar (autor 08-12, jogo da 0.4.184: os 5 mineiros ficaram 98,8… | cita | MineFluidGameTest, MineWaitingRoundGameTest |
| 422 | Todo caminho da mina tem 3 de largura desde a boca (autor 08-12, ao escolher a opção C: "… | cita | MineRoundGameTest, MineStairPointsTest, MineWaitingRoundGameTest |
| 423 | A escada da mina é contínua e nunca é destruída (autor 08-12, jogo da 0.4.184: "as escada… | cita | MineFluidGameTest, MineRoundGameTest, MineStairKeeperGameTest |
| 424 | Lava não nasce na área da vila (autor 08-12, jogo da 0.4.184: "na area de nascimento da v… | cita | VillageLavaGameTest |
| 425 | A mina é uma rede planejada e salva (autor 09-12, M2 do jogo da 0.4.184: "caminhos da min… | cita | MineGraphTest, MineOpeningGameTest, MineRoundGameTest |
| 426 | A boca da mina desce por escada reta (autor 09-12, M2: "a primeira descida da mina deve t… | cita | MineOpeningGameTest, MineOpeningLevelTest, MineOpeningStairTest |
| 427 | A mina tem casca (autor 09-12, M2: "são adicionados/substituídos automaticamente ao redor… | cita | MineShellGameTest, MineShellTest |
| 428 | A guarda cobre a rede da mina (autor 09-12, M2: "todo caminho fica salvo de conhecimento… | cita | MineNetworkKeeperGameTest |
| 429 | Conversa só na reunião, cada povo com o seu (autor 09-12: "impedir a interação de aldeões… | cita | WorkFocusGameTest, WorkHoursGameTest, WorkHoursSocialTest |
| 430 | Um comando liga todos os grafos (autor 09-12: "criar um único comando que liga a visibili… | cita | GraphsCommandGameTest |
| 431 | A folha protegida não segura o tronco (autor, V2 do jogo da 0.4.184 na taiga: "troncos co… | cita | OpenSiteRingGameTest, TreeProtectedLeafGameTest |
| 432 | Teto de 10 espaços por item na vila inteira (autor 09-12, reafirmado na opção C de 24-12)… | cita | StockCeilingTest, StockNetworkGameTest, VillageItemCapTest |
| 433 | Armazém pequeno em corredor (autor 09-12, reafirmado na opção C de 24-12): o storage_smal… | cita | StockNetworkGameTest |
| 434 | O bunker da mina (autor 09-12, M4 opção C, e 10-12, ADR-077): no salão principal do prime… | cita | MineBunkerGameTest, MineBunkerTest, MineGraphTest |
| 435 | O bunker acompanha a frente e o mineiro folga (autor 09-12, M4 opção C, ADR-077): vale o… | cita | BedReservationGameTest, DayOffTest, MineBunkerGameTest |
| 436 | Um grafo só (autor 09-12, L4 9🅰️ e opção B da etapa 4, ADR-065): o grafo de ruas é sempre… | cita | CityStreetsTest, StreetHubTest, TestHouse |
| 437 | Andar não é calçar (autor 09-12, opção C do deserto sem grafo, ADR-065): o terreno do tra… | cita | CityStreetsTest, DesertGraphGroundGameTest, RoadLinesGraphTest |
| 438 | A rua do deserto nasce em caminho de areia (autor 09-12, opção B da pesquisa docs/researc… | cita | DesertStreetPathGameTest, VillageSquareGroundGameTest |
| 439 | O Zelador é da primeira leva (autor 09-12, opção C do Zelador no deserto: a bancada do de… | cita | GradeCrewTest, HiringGapsTest, ProfessionAssignerTest |
| 440 | No deserto a linha inteira vira caminho de areia (autor 09-12, opção C com "ele troca os… | cita | DesertGraphGroundGameTest, PathTrimKeeperGameTest |
| 441 | O Zelador nivela entre as vezes de calçar, e no deserto a linha é nivelada antes da calça… | cita | KeeperShiftGameTest, KeeperShiftTest, RoadRulesGameTest |
| 442 | Ruas paralelas em quarteirões e a ponta de cada lado andando 1 bloco por dia (autor 09-12… | cita | CityStreetsTest, GraphStabilityGameTest, PlannedGraphEdgesTest |
| 443 | A rua do grafo fica lisa, e a linha fora da altura espera o nivelamento em todo bioma (au… | cita | KeeperShiftGameTest, LineNetworkTest |
| 444 | A ponta azul de cada lado fica no extremo da vila (autor 09-12, notas do jogo da 0.4.199… | cita | CityBlocksTest, CityStreetsTest, GraphStabilityGameTest |
| 445 | O mineiro que chega depois desce pela escada já aberta (autor 09-12, A1 do jogo da 0.4.19… | cita | MineStepDownGameTest |
| 446 | Longe da obra, o construtor vai primeiro à zona dela (autor 09-12, A9 do jogo da 0.4.199… | cita | BuilderRefusedSpotGameTest, UnreachablePiecesGameTest |
| 447 | No deserto o aterro em volta da obra não ganha grama (autor 09-12, nota do jogo da 0.4.19… | cita | SiteSurroundingsGameTest |
| 448 | Tochas na rede da mina (autor 10-12, escolha 4B sobre a nota do jogo da 0.4.199 em -55,60… | cita | MineLandingGameTest, MineSpineTest |
| 449 | O lenhador parado diz por que não pega o pedido de madeira (autor 10-12, escolha 3B sobre… | cita | LumberjackDetoursGameTest |
| 450 | Capim baixo no pasto do curral (autor 10-12, escolha 1A sobre o A8b do jogo da 0.4.199: "… | cita | PenGrassGameTest |
| 451 | Vila grande, dois Zeladores (autor 10-12, escolha 6C sobre a calçada mais lenta com o rev… | cita | GradeCrewTest, PathTrimKeeperGameTest |
| 452 | Curral ligado à rua e salto do animal parado (autor 10-12, escolha 2C sobre o A4 do jogo… | cita | PenJumpGameTest, PenStreetTest |
| 453 | O grafo não encolhe (autor 10-12, nota D1 do jogo da 0.4.209 no deserto: "grafos já conec… | cita | DoorLinkStaysTest, RoadGraphHoldTest |
| 454 | Só a ponta de crescimento é fim de braço (autor 10-12, nota T5 do jogo da 0.4.209 na taig… | cita | ArmEndsAtTheTipTest, PlannedGraphEdgesTest, StreetHubTest |
| 455 | O mineiro na beira da escada aberta desce por ela (G2 B do jogo da 0.4.209 no deserto: mi… | cita | MineStepDownGameTest |
| 456 | A distância do sino decide antes da rua (autor 10-12, nota D2 do jogo da 0.4.209 no deser… | cita | FreeZoneOrderTest |
| 457 | As árvores de dentro da vila saem primeiro e inteiras (autor 10-12, notas T2–T4 do jogo d… | cita | NeighborTreeLeavesGameTest, TreeNearestGameTest |
| 458 | Cada Zelador com a coluna dele, e sem esperar a passada (autor 10-12, notas T1 e T6 do jo… | cita | GradeWorkGameTest |
| 459 | O lote no morro vale com dois lados acessíveis (autor 10-12, E3 do jogo da 0.4.139, escol… | cita | BuildSiteGameTest, DuneCutGameTest, HillLotGameTest |
| 460 | O quintal murado entra pelo vão (autor 10-12, J3 do jogo da 0.4.145, escolha 🅲: a porta d… | cita | DoorFrontsGameTest |
| 461 | A comida do curral grande (autor 10-12, A8b, escolha 🅲 e "ele replanta o trigo"; emenda a… | cita | PenFeedingGameTest |
| 462 | As peças de ofício têm quem as faça (autor 10-12, H5, escolha 🅲; emenda a Regra 26): toch… | cita | BiomePiecesGameTest, CraftFamilyTest, ProfessionReviewGameTest |
| 463 | O nome do aldeão diz o estado e o motivo (autor 10-12, N23, escolha 🅲): o nome sobre a ca… | cita | ShownStateTest, StateOverlayGameTest |
| 464 | Sem namoro no expediente (autor 10-12: "nenhum aldeão namora em horário de serviço, nenhu… | cita | CourtshipGameTest |
| 465 | A mina debaixo da terra (autor 11-12, escolha 🅲 do jogo da 0.4.223, ADR-079: "precisa apr… | cita | MineCircleGameTest, MineDescentTest, MineExtensionsGameTest |
| 467 | Luz fora da mina (autor 11-12, ADR-079 item 9; jogo da 0.4.223 na taiga: o bloco de luz d… | cita | MineLightRingGameTest, MineStepDownGameTest, MineVolumeTest |
| 468 | Escadaria circular (autor 11-12, ADR-079: "a descida deve formar uma escadaria circular l… | cita | MineCircleGameTest, MineCircleRouteGameTest, MineCircleTest |
| 469 | O pedreiro faz o pedregulho da obra (autor 11-12, mesma análise: na 0.4.223 a obra espero… | cita | BuildFirstGoodsGameTest |
| 470 | A obra antes do produto de valor (autor 11-12, análise das 10 partidas de 06-12 a 11-12:… | cita | BuildFirstGoodsGameTest |
| 471 | A base só é julgada antes da primeira peça (jogos da 0.4.182, 0.4.199, 0.4.209 e 0.4.225:… | cita | StartedBuildBaseGameTest |
| 472 | O mineiro e o lenhador começam na casa do ofício (autor 11-12: "o mineiro do mod deve nas… | cita | ColonyVillagers, ColonyVillagersGameTest, LumberjackHomeGameTest |
| 473 | O bosque do lenhador vem depois da casa (autor 11-12: "todo o bosque o lenhador só tenta… | cita | LumberjackHomeGameTest |
| 474 | O lenhador planta uma muda a cada sete dias em volta da casa (autor 11-12: "a cada 7 dias… | cita | LumberjackHomeGameTest |
| 475 | Segurança no subsolo (ADR-080). Crianças não entram pela navegação e podem sair. Adultos… | classe | MineShiftGameTest |
| 476 | Frentes independentes (ADR-080). A descida continua com um titular. Outro mineiro já na m… | classe | MineOwnerGameTest, MineShiftGameTest, SecondMineCampGameTest |
| 477 | Entrega por pedido de mineração (ADR-080). Só o item pedido que entrou no baú conta para… | classe | MineShiftGameTest |
| 478 | Colheita e plantio de melancia e abóbora (item 6 da savana, opção C). O fazendeiro recolh… | cita | WildHarvestGameTest |
| 479 | Guia curta no curral. Ao se aproximar da porteira, o pastor encurta a guia para dois bloc… | cita | PenJumpGameTest, PenTetherGameTest, ShepherdHerdingGameTest |
| 480 | Troca de estoque 1:1. Quando faltar material à obra ou à fila de produção, um bloco de te… | cita | IdleSupportGameTest |
| 481 | Turno de nivelamento. Um profissional livre por dois minutos pode ajudar no plano de altu… | cita | GradeWorkGameTest, IdleSupportGameTest |
| 482 | Marcador de Rua. Dentro da vila, o marcador registra uma entrada no piso já existente. O… | cita | SingleRoadGraphGameTest |
| 483 | A oficina começa na hora (autor 15-12, P4, opção C; ADR-082). O pedido de oficina entregu… | cita | WorkshopFlowGameTest |
| 484 | Pedido sem material espera na fila (ADR-082; emenda a Regra 191). O pedido de oficina só… | cita | IdleHandoutsTest, ReservationGateTest, TradeFlowGameTest |
| 485 | Um pedido por artesão (ADR-082; emenda a Regra 232). Cada oficina mantém um pedido de est… | cita | WorkshopFlowGameTest |
| 486 | A tora não é serrada à toa (ADR-082; emenda a Regra 192). Só o pedido de tábua serra tora… | cita | WorkshopFlowGameTest |
| 487 | Demanda é o pedido livre na fila (ADR-082; emenda a DEC-103a). O pedido na mão do colega… | cita | WorkTimeSwingGameTest, WorkshopFlowGameTest |
| 488 | O aterro não soterra ninguém (autor 16-12, jogo da 0.4.244; ADR-083: 21 aldeões morreram… | cita | GroundSmoothingGameTest |
| 489 | O aterro do acampamento não cobre a escada da mina (autor 16-12, jogo da 0.4.244; ADR-083… | cita | SecondMineCampGameTest |
| 490 | A escada alagada seca inteira (autor 16-12, jogo da 0.4.244; ADR-083; emenda as Regras 42… | cita | MineSealGameTest, MineStairKeeperGameTest |
| 491 | Todo arco tem o seu mineiro (autor 16-12, jogo da 0.4.244; ADR-083: "todo arco de mina de… | cita | ProfessionDemandTest |
| 492 | A rua do grafo não sobe e desce à toa (autor 16-12, jogo da 0.4.244; ADR-083: "linhas de… | cita | GradeSurveyGameTest, LineNetworkTest |
| 493 | A vila grande também é nivelada (autor 16-12, jogo da 0.4.244; ADR-083). Na vila com mais… | cita | GradeSurveyGameTest |
| 494 | A linha do grafo acompanha o chão (autor 16-12, jogo da 0.4.244; ADR-083: "para que o gra… | cita | NeighborhoodRoadsTest |
| 495 | Caminho fora da linha volta ao solo do bioma (autor 16-12, jogo da 0.4.244; ADR-083; emen… | cita | PathTrimKeeperGameTest, RoadRulesGameTest |
| 496 | A fazenda grande em quatro lavouras (autor 16-12, jogo da 0.4.244; ADR-083; emenda as Reg… | cita | FarmRoundGameTest, LargeFarmBedsGameTest, LargeFarmGameTest |
| 497 | A tora de qualquer baú da vila vira tábua (autor 16-12, jogo da 0.4.244; ADR-083: 844 tor… | cita | CraftingGameTest |
| 498 | Árvore nenhuma fica pela metade (autor 16-12, jogo da 0.4.244; ADR-083: "troncos de árvor… | cita | LeftTrunksGameTest |
| 499 | O clérigo cura quem está perto (autor 16-12: "cura a vida e a fome do jogador que estiver… | cita | ClericHealingGameTest |
| 500 | O golem de ferro pula 2 blocos e sai da água com gelo (autor 16-12: "poder pular 2 blocos… | cita | GolemMovesGameTest |
| 501 | No expediente, ninguém da colônia interage com outro aldeão (autor 16-12: "nenhum aldeão… | cita | IdleRoutineGameTest, WorkFocusGameTest |
| 502 | A árvore dentro da praça ou da rua não é peça da vila (escolha C do autor, 17-12, jogo da… | cita | VillagePieceGroundGameTest |
| 503 | O arco da mina sobe sem folhas (escolha C do autor, 17-12, jogo da 0.4.248: arco com folh… | cita | EntrancesAtTheDoorGameTest, VillagePieceGroundGameTest |
| 504 | O tronco de pé sem copa também cai (escolha C do autor, 17-12, jogo da 0.4.248: 13 tronco… | cita | VillagePieceGroundGameTest |
| 505 | Porta nenhuma fica fechada pelo chão (escolha C do autor, 17-12, jogo da 0.4.248: o fazen… | cita | BlockedDoorsGameTest, VillagePieceGroundGameTest |
| 506 | A casa do ofício é do titular (escolha C do autor, 17-12, jogo da 0.4.248: "a casa do len… | cita | BedChoiceGameTest, VillageFoundationGameTest |
| 507 | O primeiro salão da mina já tem bunker (escolha C do autor, 17-12, jogo da 0.4.248: pedid… | cita | MineBunkerGameTest |
| 508 | O ramal chega ao arco da mina e à casa atrás do rio (escolha C do autor, 17-12, jogo da 0… | cita | CityStreetsTest, EntrancesAtTheDoorGameTest |
| 509 | A rua que nasceu com a vila também fica lisa (escolha C do autor, 17-12, jogo da 0.4.248:… | cita | VillagePieceGroundGameTest |
| 510 | O lenhador sem pedido limpa a vila (escolha C do autor, 17-12, jogo da 0.4.248; ADR-085;… | cita | TreeOrdersGameTest |
| 511 | O lenhador derruba as árvores do lote antes da obra (escolha C do autor, 17-12, jogo da 0… | cita | TreeOrdersGameTest |
| 512 | O bloqueio diz qual pedido esperava (escolha C do autor, 17-12, jogo da 0.4.248: pedreiro… | cita | WorkTimeSwingGameTest, WorkshopFlowGameTest, test_time_ledger |
| 513 | De noite, o aldeão segue o caminho inteiro até a cama (escolha C do autor, 17-12, jogo da… | cita | NightHomeRangeGameTest |
| 514 | Caminho sem o grafo por cima vira relva, e arenito no deserto (autor, 17-12: "todos os bl… | cita | GroundKeepersTest, KeeperShiftTest, PathTrimKeeperGameTest |
| 515 | O centro da vila a pé é o chão livre mais perto do sino, nunca o telhado sobre ele (escol… | cita | WalkCenterGameTest |
| 516 | A rua não nasce numa ilha ao lado do centro (opção B do autor, 17-12, sobre a avaliação d… | cita | EmptyGraphQueueGameTest, RoadGraphRobustnessTest |
| 517 | A fila de ligações anda mais depressa quando há entrada esperando (opção B do autor, 17-1… | cita | RoadGraphRobustnessTest |
| 518 | O A* das ruas guarda a direção de chegada, e a rua principal fica reta até onde der (opçã… | cita | RoadGraphRobustnessTest |
| 519 | Casa de ofício só em chão seco (jogo da 0.4.252, nota do autor no deserto: "estrutura nas… | cita | LumberjackHomeGameTest |
| 520 | O A* das ruas poda a chegada vencida (jogo da 0.4.252: a montagem do grafo levava 486 ms… | cita | RoadGraphRobustnessTest |
| 521 | A limpeza da porta e da escada da mina não gasta a vez do chão do Zelador (jogo da 0.4.25… | cita | PathTrimKeeperGameTest |
| 522 | A rede é simples, como as ruas de uma cidade (autor, jogo da 0.4.252 na taiga: sete nós c… | cita | RoadSimplifyTest |
| 523 | O grafo é amarelo no mapa (autor, jogo da 0.4.252; ADR-065): a aresta do grafo sai em ama… | cita | RoadMapRunsTest |
| 524 | O centro da vila fica sem árvore (autor, jogo da 0.4.252 na taiga; ADR-085; emenda as Reg… | cita | LumberjackGameTest, TreeNearestGameTest, TreeOrdersGameTest |
| 525 | O Zelador nivela o que está ao alcance da mão, sem andar à toa (autor 18-12, opção B do p… | cita | GradeChainGameTest |
| 526 | O chão vai ao patamar em volta (autor 18-12, opção B do nivelamento: "o terreno fique o m… | cita | GradeLevelsTest, GradePlanProperties, TerrainQueueGameTest |
| 527 | Corredor reto entre estruturas da mesma altura (autor 18-12, opção B do nivelamento: "esp… | cita | GradeCorridorGameTest, GradeCorridorsTest, GradeLevelsTest |
| 528 | O relatório conta as portas tapadas (autor 18-12, opção B do nivelamento: "nenhuma porta… | cita | BlockedDoorsGameTest, test_game_report |
| 529 | As bancadas servem à vila, com ou sem o jogador (autor 18-12, decisão de base A da revisã… | cita | BenchForTheVillageGameTest |
| 530 | O artesão fica na bancada (autor 18-12, revisão das bancadas, carpinteiro A e pedreiro A)… | cita | BenchApproachTest, BenchPassivesGameTest |
| 531 | O cortador corta o que a obra espera (autor 18-12, revisão das bancadas, pedreiro B): com… | cita | BenchForTheVillageGameTest |
| 532 | O fundidor funde na forja (autor 18-12, revisão das bancadas, fundidor A e B): havendo a… | cita | BenchForTheVillageGameTest, SmelterForgeGameTest, SmelterGameTest |
| 533 | O lenhador cuida do bosque dele (autor 18-12, revisão das bancadas, lenhador A e C): com… | cita | BenchGrowthGameTest |
| 534 | A bancada do fazendeiro cuida de toda plantação (autor 18-12, revisão das bancadas, fazen… | cita | BenchGrowthGameTest |
| 535 | O rebanho volta ao curral e a lã sai na cor da obra (autor 18-12, revisão das bancadas, p… | cita | ShepherdBenchGameTest |
| 536 | Construtor mais rápido e pedra da mina ao pedreiro (autor 18-12, revisão das bancadas, co… | cita | BenchForTheVillageGameTest |
| 537 | Cada profissão tem a sua roupa (autor 18-12, opção B da pesquisa docs/research/2026-12-18… | cita | ProfessionClothingTest, StateOverlayGameTest |
| 538 | A casa que nasce da rua pisa no chão, mesmo dentro da caixa da praça (opção B do autor 18… | cita | VillageBlendTest, VillagePiecesGameTest |
| 539 | A estrutura sem porta fica na altura da rua (opção B do autor 18-12, jogo da 0.4.268: "es… | cita | StreetLevelGameTest |
| 540 | Alçapão decorativo não prende ninguém (opção B do autor 18-12, jogo da 0.4.268: "tem estr… | cita | ShapeStatesTest, TemplateRepairsTest, VillagePiecesGameTest |
| 541 | Sem água dentro das estruturas da vila (autor 18-12, jogo da 0.4.268: "nunca deve nascer… | cita | TemplateRepairsTest, VillagePiecesGameTest |
| 542 | O lote só vale onde se chega a pé à vila (opção B do autor 18-12, jogo da 0.4.268 na taig… | cita | LumberjackHomeGameTest |
| 543 | A rua inteira fica lisa, e não só a linha do grafo (opção B do autor 18-12, jogo da 0.4.2… | cita | GradePlanTest, KeeperShiftGameTest, StreetKeptGameTest |
| 544 | Chão acima da base da casa colada na mina sai (opção B do autor 18-12, jogo da 0.4.268: "… | cita | StructureEdgeGameTest |
| 545 | Cova ao lado das construções é enchida rente ao chão (opção B do autor 18-12, jogo da 0.4… | cita | GradePitsTest, OpenSiteRingGameTest, StructureEdgeGameTest |
| 546 | O Zelador termina a volta dele antes de atravessar a vila (opção B do autor 18-12, jogo d… | cita | GradePickTest, PathPavingTest |
| 547 | Ninguém se afoga debaixo de uma beirada (opção B do autor 18-12, jogo da 0.4.268: dois pa… | cita | WaterRescueGameTest |
| 548 | O mineiro preso só sobe (opção B do autor 18-12, jogo da 0.4.268: "mineiro não voltou de… | cita | DesertFixesGameTest, MineFarCostTest, MineReturnGameTest |
| 549 | A boca nova da mina fica perto da vila (opção B do autor 18-12, jogo da 0.4.268: a mina m… | cita | MineFarCostTest |
| 550 | O trabalhador não vai atrás de emprego do jogo (opção B do autor 18-12, jogo da 0.4.268:… | cita | VanillaTradeAfterHireGameTest |
| 551 | Alçapão na altura da cabeça fecha o caminho, e quem fica parado à noite vai para a cama (… | cita | FencedInGameTest, NightHomeRangeGameTest |
| 552 | A placa da casa fica acima da porta, e quem não tem ofício tem nome de gente (opção B do… | cita | HomeDisplaysGameTest, ShortNamesTest |
| 553 | O lenhador acha todo tronco sem copa da vila de uma vez (opção B do autor 18-12, jogo da… | cita | LeftTrunksGameTest |
| 554 | O lampião do teto fica pendurado na obra (opção B do autor 18-12, jogo da 0.4.268: os doi… | cita | PlanStatesGameTest, ShapeStatesTest |
| 555 | Estante, atril e mesa de cartografia pedem cana ao fazendeiro (opção B do autor 18-12, jo… | cita | SurfaceIngredientNeedsGameTest |
| 556 | Nenhum nivelamento cava abaixo do chão em volta (opção A do autor 19-12, jogo da 0.4.273:… | cita | CutLimitGameTest, CutLimitTest, GradeRampGameTest |
| 557 | O bunker fica livre e nenhum bloco tapa uma porta (opção B do autor 19-12, jogo da 0.4.27… | cita | MineBunkerFreeGameTest |
| 558 | A mina absorve a estrutura que ela toca e o mineiro recolhe tudo (opção B do autor 19-12,… | cita | MineAnnexTest, MineSalvageGameTest, MineSaveTest |
| 559 | O cavalo fica solto (nota do autor 19-12, jogo da 0.4.276: "cavalos não devem ser alvo do… | cita | PenModelGameTest, ShepherdPensGameTest |
| 560 | Caminho enterrado não é rua (notas do autor 19-12, jogo da 0.4.276: "zeladores parecem tr… | cita | RoadRulesGameTest |
| 561 | A coluna fora de alcance é largada em 200 tiques (opção B do autor 19-12, jogo da 0.4.276… | cita | PathTrimKeeperGameTest |
| 562 | Nenhum lote no arco da mina (nota do autor 19-12, jogo da 0.4.276: "não deve nascer const… | cita | FreeZoneMapGameTest |
| 563 | O caminho que o jogador tira também é chão dele (opção B do autor 19-12, jogo da 0.4.276:… | cita | PlayerGroundGameTest |
| 564 | O pedregulho sai dos níveis de rocha comum (opção B do autor 19-12, jogo da 0.4.276: 2.97… | cita | MineStoneLevelsGameTest |
| 565 | Quem saiu da mina debaixo da terra volta a ela (opção B do autor 19-12, jogo da 0.4.276:… | cita | MineStoneLevelsGameTest |
| 566 | O teto e o chão da mina fecham onde ela cruzou uma caverna (opção B do autor 19-12, jogo… | cita | MineStoneLevelsGameTest |
| 567 | O trabalho escolhido fica na área ativa (opção B do autor 19-12, jogo da 0.4.276: pastor,… | cita | ActiveAreaGameTest |
| 568 | O pastor sai do curral dele sem alarme (opção B do autor 19-12, jogo da 0.4.276: 20 dos 3… | cita | ShepherdPenGraceGameTest |
| 569 | Fora do centro, a árvore mais perto do lenhador (opção B do autor 19-12, jogo da 0.4.276:… | cita | TreeNearestGameTest |
| 570 | O registro do Zelador diz o motivo da espera (opção B do autor 19-12, jogo da 0.4.276: 13… | cita | KeeperLogTest, PathTrimKeeperGameTest |
| 571 | As ruas traçadas de novo são contadas (opção B do autor 19-12, jogo da 0.4.276: 143 de 26… | cita | NeighborhoodRoadsTest |
| 572 | Quem está preso à noite pode voltar sem cama (opção C do autor 19-12, jogo da 0.4.279; em… | cita | MinerBedLossGameTest, NightHomeRangeGameTest, ShepherdHerdingGameTest |
| 573 | O mineiro desobstrui a passagem ou libera o ramal (opção B para a 0.4.281, item 2 do plan… | cita | MineDescentLeaseGameTest |
| 574 | A mina do alto tem caminho (opção B para a 0.4.282, item 3 do plano da 0.4.280). A rua li… | cita | MineHighEntranceGameTest |
| 575 | A rua que falhou espera o terreno mudar (opção B para a 0.4.283, item 4 do plano da 0.4.2… | cita | BlockedStreetRetryGameTest |
| 576 | A árvore sem acesso dá vez à próxima (opção B para a 0.4.284, item 5 do plano da 0.4.280)… | cita | LumberjackDetoursGameTest |
| 577 | O vai e volta sem progresso conta como travamento (opção B para a 0.4.285, ADR-088). A gu… | cita | VillagerStuckGameTest |
| 578 | Serviço próprio quando a obra espera (opção B para a 0.4.286, item 7 do plano). O pedreir… | cita | ClayOnRequestGameTest |
| 579 | O prazo de caminhada não libera uma cama válida (opção B para a 0.4.287, jogo da 0.4.286)… | cita | MinerBedLossGameTest |
| 580 | Interior da mina seco e saída antiga preservada (opção C, ADR-089). Água e lava podem esc… | classe | MinePlaytestGameTest, MineSaveTest, RoadIndexSaveTest |
| 581 | Ronda da roça sem expansão fora da obra (opções B e C, Savana/Taiga). A obra aprovada abr… | classe | SavanaTaigaGameTest |
| 582 | Escada protegida e ronda bloqueada em espera (opções B e C, Savana/Taiga). A revisão peri… | classe | SavanaTaigaGameTest |
| 583 | Histórico de terreno por save (ADR-090). A coleta optativa registra superfície, desníveis… | classe | TerrainChronicleGameTest |
| 584 | O carvão guardado (autor 22-12: "ainda pode ser recolhido pelo [mineiro] e guardados nos… | cita | CharcoalOrderGameTest, CoalReserveGameTest |
| 585 | Análise da vila é do operador (DEC-110, emenda a Regra 346). /vc salvar, /vc blocos, /vc… | cita | OperatorCommandsGameTest, VillageLogCommandGameTest |
| 586 | O corte travado vira rampa (escolha C do autor 22-12, jogo da 0.4.294: "que todo terreno… | cita | GradeRampGameTest, GradeRampsTest, GradeTerraceGameTest |
| 587 | Estruturas próximas de alturas diferentes se ligam por rampa (escolha C do autor 22-12; A… | cita | GradeRampGameTest, GradeRampsTest |
| 588 | O alvo planejado fica (escolha C do autor 22-12, jogo da 0.4.294: 4.714 colunas niveladas… | cita | GradeRampGameTest, KeptGradeTest |
| 589 | A árvore não fica em cima de uma coluna de terra (escolha C do autor 22-12). O tronco con… | cita | GradeRampGameTest, GradeRampsTest, GradeSidesTest |
| 590 | Lote em encosta forte é recusado (escolha C do autor 22-12, jogo da 0.4.294: lotes aceito… | cita | FoundationPreparationGameTest, HillLotGameTest |
| 591 | As casas nascem com espaço para a rampa (escolha C do autor 22-12, jogo da 0.4.294: uma c… | cita | VillageBlendTest |
| 592 | Patamares entre as estruturas (opção B do autor 23-12, jogo da 0.4.295: "retirar alturas"… | cita | GradeSquaresTest, GradeTerraceGameTest, GradeTerracesTest |
| 593 | A margem distante fica por último (opção B do autor 23-12, jogo da 0.4.295: 1.122 das 1.2… | cita | GradeOrderTest, GradeTerraceGameTest |
| 594 | Árvore com copa não é sobra (nota do autor 23-12, jogo da 0.4.295: "lenhador corta tronco… | cita | LeftTrunksGameTest |
| 595 | O tronco sem caminho não segura o lenhador (opção B do autor 23-12, jogo da 0.4.295: quat… | cita | LeftTrunksGameTest |
| 596 | Os lenhadores revezam a busca de árvore (pedido do autor 23-12: "corrigir a vez"). O serv… | cita | LumberjackTurnGameTest |
| 597 | O nivelamento vai do centro para fora (escolha do autor 23-12, jogo da 0.4.297; emenda as… | cita | GradeLayersGameTest, GradeOrderTest, GradePickTest |
| 598 | O vale longe das casas não é aterrado (escolha do autor 23-12, jogo da 0.4.297; emenda as… | cita | GradeLayersGameTest, GradeRampGameTest, GradeValleysTest |
| 599 | Bordas retas de 4 em 4 (escolha do autor 23-12, jogo da 0.4.297; completa a Regra 592). O… | cita | GradeLayersGameTest, GradeRampGameTest, GradeSquaresTest |
| 600 | Nivelar nunca cria degrau de 2, nem por um momento (escolha do autor 23-12, jogo da 0.4.2… | cita | GradeLayersGameTest, GradeSidesTest, GradeStepsTest |
| 601 | A planta volta na altura nova (escolha do autor 23-12, jogo da 0.4.297; emenda a Regra 15… | cita | GradeLayersGameTest |
| 602 | A mina limpa o céu só na folga da boca (escolha do autor 23-12, jogo da 0.4.297: 1.216 tr… | cita | GradeLayersGameTest |
| 603 | O chão do jogador muda só onde impede a passagem (escolha do autor 23-12, jogo da 0.4.297… | cita | GradeLayersGameTest, GradeStepsTest |
| 604 | O vão do arco da mina fica livre (escolha do autor 24-12, jogo da 0.4.298: um bloco volta… | cita | MineArchwayGameTest |
| 605 | A segunda mina procura a boca a partir do chão do centro (escolha do autor 24-12, jogo da… | cita | SecondMineCampGameTest |
| 606 | A mina que chegou ao fundo cresce para os lados (escolha do autor 24-12, jogo da 0.4.298:… | cita | MineExtensionsGameTest |
| 607 | A fuga não abre passagem para a água, e o tampão dela fecha tudo (escolha do autor 24-12,… | cita | EscapeFloodGameTest, MineBunkerFreeGameTest |
| 608 | Cada bunker fica com as camas dele (escolha do autor 24-12, jogo da 0.4.298; emenda a Reg… | cita | MineBunkerGameTest |
| 609 | A folga do mineiro acaba na hora de dormir (escolha do autor 24-12, jogo da 0.4.298; comp… | cita | BedReservationGameTest |
| 610 | A cama tem um dono só (escolha do autor 24-12, jogo da 0.4.298: 7.257 perdas de cama, 97%… | cita | BedReservationGameTest |
| 611 | Cada trabalhador tem o setor dele (escolha do autor 24-12, jogo da 0.4.298: "cada aldeão… | cita | WorkSectorsGameTest, WorkSectorsTest |
| 612 | O curral grande tem 3 blocos livres em volta, e a rua desce até ele (escolha do autor 24-… | cita | GradeYardGameTest |
| 613 | O chão fica plano a até 3 blocos de cada estrutura (escolha do autor 24-12, jogo da 0.4.2… | cita | GradeTerracesTest |
| 614 | Na linha do grafo, só bloco de caminho (escolha do autor 24-12, jogo da 0.4.298: 53 colun… | cita | BiomeSiteGameTest, SandPathGameTest, StreetSurfaceGameTest |
| 615 | A árvore no chão que a obra corta sai inteira (escolha do autor 24-12, jogo da 0.4.298: "… | cita | LotTerraformGameTest |
| 616 | A obra que abre deixa o chão na altura do plano da vila (escolha do autor 24-12, jogo da… | cita | GradeRefreshGameTest, OpenSitePlanGameTest |
| 617 | A porta sem caminho a pé vem antes de tudo (escolha do autor 24-12, jogo da 0.4.298: casa… | cita | DoorAccessTest, GradeYardGameTest, test_game_report |
| 618 | O histórico de terreno não perde quadro (escolha do autor 24-12, jogo da 0.4.298: 8 quadr… | cita | TerrainChronicleGameTest |
| 619 | O construtor que se aproxima não larga a peça (escolha do autor 23-12, jogo da 0.4.297: "… | cita | BuildersGameTest |
| 620 | O segundo construtor a partir de 40 moradores (escolha do autor 24-12, opção C; emenda a… | cita | BuildersGameTest, ConstructionProjectTest, ProfessionGrowthTest |
| 621 | O pastor segue tosquiando até 256 lãs (escolha do autor 23-12, jogo da 0.4.297: "corrigir… | cita | IdleFixesGameTest, TradeFlowGameTest |
| 622 | Na terceira falha a árvore cai de longe (escolha do autor 23-12, jogo da 0.4.297: "depois… | cita | LumberjackDetoursGameTest, TradeFlowGameTest |
| 623 | O mineiro tenta um desvio curto antes de soltar a tarefa (escolha do autor 23-12, jogo da… | cita | MineDescentLeaseGameTest, TradeFlowGameTest |
| 624 | A peça da obra só surge quando o material para de chegar (escolha do autor 23-12, jogo da… | cita | TradeFlowGameTest |
| 625 | Estoque maior, e ajuda no chão em 30 segundos (escolha do autor 23-12, jogo da 0.4.297: "… | cita | ColonyCycleRunnerGameTest, IdleSupportGameTest, ItemStockGameTest |
| 626 | Vaga a mais só com fila (escolha do autor 24-12, opção C; emenda as Regras 38, 189, 233 e… | cita | ColonyDetectionGameTest, ProfessionDemandTest, TradeFlowGameTest |
| 627 | O baú de ofício só guarda o que é do ofício (jogo da 0.4.298, opção C; ADR-091, decisão 2… | cita | StockNetworkGameTest, TradeGoodsTest |
| 628 | O barril é só de comida (jogo da 0.4.298, opção C; ADR-091, decisão 2). O barril da área… | cita | StockNetworkGameTest |
| 629 | Meta de carne: uma por morador (jogo da 0.4.298, opção C; emenda as Regras 299 e 380). Co… | cita | FlockHarvestGameTest |
| 630 | Carne assada na ceia (jogo da 0.4.298, opção C; emenda a Regra 217). A ceia serve a carne… | cita | VillageMealsGameTest |
| 631 | O mineiro só escolhe pedra que alcança a pé (opção B do autor 24-12, jogo da 0.4.302: 25… | cita | MineReachGameTest |
| 632 | A galeria é cavada em ordem (opção B do autor 24-12, jogo da 0.4.302; emenda a Regra 425)… | cita | MineReachGameTest |
| 633 | A galeria atravessa a caverna com piso, teto e parede (opção B do autor 24-12, jogo da 0.… | cita | MineReachGameTest |
| 634 | O desenho do grafo segue o chão de verdade (opção B do autor 24-12, jogo da 0.4.302: "pon… | cita | RoadMapSyncGameTest |
| 635 | Porta enterrada não é entrada da vila (opção B do autor 24-12, jogo da 0.4.302: a porta d… | cita | PlayerDoorsGameTest |
| 636 | O pé da árvore que segue na diagonal não é toco (opção B do autor 24-12, jogo da 0.4.302:… | cita | StrayBlocksGameTest |
| 637 | A muda não volta onde o Lenhador não chega (opção B do autor 24-12, jogo da 0.4.302: "tro… | cita | TreeReplantingGameTest |
| 638 | Três camadas de arenito sob a areia da vila (pedido do autor 24-12, jogo da 0.4.302: "var… | cita | DesertGroundGameTest |
| 639 | O piso de areia da casa do deserto não some (opção B do autor 24-12, jogo da 0.4.302: "es… | cita | UnderPieceFillGameTest |
| 640 | O baú encosta em parede, e não em móvel (opção B do autor 24-12, jogo da 0.4.302: "tem qu… | cita | ChestWallGameTest, PublicChestPlacementGameTest |
| 641 | O britador usa ardósia e conta o arenito (opção B do autor 24-12, jogo da 0.4.304; comple… | cita | DesertSupplyGameTest |
| 642 | O teto de 10 pilhas vale também para a mina (opção B do autor 24-12, jogo da 0.4.304; com… | cita | DesertSupplyGameTest |
| 643 | O arenito do deserto sai da superfície (opção B do autor 24-12, jogo da 0.4.304; emenda a… | cita | DesertSupplyGameTest |
| 644 | O estoque espera o arenito da obra (opção B do autor 24-12, jogo da 0.4.304). Fornalha, p… | cita | DesertSupplyGameTest |
| 645 | Gato não é criação, e pula a cerca (opção B do autor 24-12, jogo da 0.4.304: "devem ser c… | cita | PenGolemGameTest |
| 646 | O arbusto seco não volta (opção B do autor 24-12, jogo da 0.4.304: "nao deixar esta plant… | cita | GradeLayersGameTest |
| 647 | Quatro velas de cada cor (opção B do autor 24-12, jogo da 0.4.304: "reduzir a quantidade… | cita | BlockReserveTest |
| 648 | Armazém mais alto, com pilhas de 5 baús (opção B do autor 24-12, jogo da 0.4.304: "fazer… | cita | StockNetworkGameTest |
| 649 | Cinturão de árvores de todas as espécies (opção B do autor 24-12, jogo da 0.4.304: "adici… | cita | VillageForestGameTest |
| 650 | A altura da casa é decidida uma vez (opção B do autor 24-12, jogo da 0.4.304; completa a… | cita | GradeSettledGameTest |
| 651 | O chão pronto fica (opção B do autor 24-12, jogo da 0.4.304: colunas que subiam e desciam… | cita | GradeSettledGameTest, KeptGradeTest |
| 652 | A frente da porta alcança a porta (opção B do autor 24-12, jogo da 0.4.304: "todas portas… | cita | DoorAccessTest, GradeSettledGameTest |
| 653 | Uma conta só de portas (opção B do autor 24-12, jogo da 0.4.304: o plano acusava 2 portas… | cita | GradeSettledGameTest |
| 654 | O degrau que corta a rua vem antes (opção B do autor 24-12, jogo da 0.4.304: "como os dad… | cita | GradeSettledGameTest |
| 655 | O chão solto da vila sai antes do nivelamento (opção B do autor 24-12, jogo da 0.4.306: p… | cita | GroundClutterGameTest, VillageGroundGameTest |
| 656 | A muda da vila anda com o chão (opção B do autor 24-12, jogo da 0.4.306: muda no fundo de… | cita | GroundClutterGameTest |
| 657 | A escada da porta é da pedra do bioma (opção B do autor 24-12, jogo da 0.4.306; troca a e… | cita | FoundationPreparationGameTest |
| 658 | O degrau de fuga não abre buraco na escada (opção B do autor 24-12, jogo da 0.4.306; emen… | cita | MineStairKeeperGameTest |
| 659 | A mina aberta fica fechada (opção B do autor 24-12, jogo da 0.4.306: "a mina toda sempre… | cita | MineNetworkKeeperGameTest, MineStoneLevelsGameTest |
| 660 | Baú armadilhado só para a obra (opção B do autor 24-12, jogo da 0.4.306). Nenhuma oficina… | cita | ItemStockGameTest |
| 661 | O baú do alto da pilha se alcança do pé dela (opção B do autor 24-12, jogo da 0.4.306: o… | cita | ReachMapGameTest |
| 662 | O fazendeiro colhe o mato (opção B do autor 24-12, jogo da 0.4.306, nota 1: "coletar tamb… | cita | WildHarvestGameTest |
| 663 | A rua não passa por cima do poço (opção B do autor 24-12, jogo da 0.4.306, nota 7; emenda… | cita | VillageSquareGroundGameTest, WalkCenterGameTest |
| 664 | Uma rua para cada lado do centro, também em encosta (opção B do autor 24-12, jogo da 0.4.… | cita | CityStreetsTest |
| 665 | O pastor não insiste no animal que não consegue levar (opção B do autor 24-12, jogo da 0.… | cita | ShepherdSetAsideGameTest |
| 666 | O tronco da obra não vira estoque (opção B do autor 24-12, jogo da 0.4.306: 142 baús de e… | cita | BuildReserveGameTest |
| 667 | A árvore ao lado dele antes da que custa uma volta longa (opção B do autor 24-12, jogo da… | cita | TreeNearestGameTest |
| 668 | A escadaria circular não foge da água (opção B do autor 25-12, jogo da 0.4.308: a escada… | cita | MineLakeGameTest |
| 669 | Quem espera a escada cava os níveis prontos (opção B do autor 25-12, jogo da 0.4.308: 980… | cita | MineLakeGameTest |
| 670 | Ninguém fica na mina velha (opção B do autor 25-12, jogo da 0.4.308: mineiros presos na m… | cita | MineLakeGameTest |
| 671 | O frio não entra no curral, na plantação nem onde a tocha da colônia ilumina (opção B do… | cita | WarmGroundGameTest |
| 672 | Casa pronta sem neve dentro (opção B do autor 25-12, jogo da 0.4.308, nota 5; ADR-094). A… | cita | BuildClosingGameTest, WarmGroundGameTest |
| 673 | O fazendeiro recolhe a abóbora e a melancia soltas (opção B do autor 25-12, jogo da 0.4.3… | cita | WildHarvestGameTest |
| 674 | A oficina descasca a tora também no pedido e no estoque (opção B do autor 25-12, jogo da… | cita | LogStrippingGameTest |
| 675 | Resto de cru não abre reserva de fornalha (opção B do autor 25-12, jogo da 0.4.308; emend… | cita | ColonyGoalsTest |
| 676 | O abate tira toda a sobra ao alcance (opção B do autor 25-12, jogo da 0.4.310, a nota dos… | cita | FlockHarvestGameTest |
| 677 | O pastor vai ao curral abater a sobra (opção B do autor 25-12, jogo da 0.4.310, a nota do… | cita | FlockHarvestGameTest |
| 678 | A lã que não cabe vai para os baús da vila (opção B do autor 25-12, jogo da 0.4.310: baú… | cita | FlockHarvestGameTest |
| 679 | A raposa não entra no curral (opção B do autor 25-12, jogo da 0.4.310: uma raposa entrou… | cita | FlockHarvestGameTest |
| 680 | Quem caiu sem volta não segura o vão aberto (opção B do autor 25-12, jogo da 0.4.310: trê… | cita | MineStoneLevelsGameTest |
| 681 | O mineiro sai da água da caverna (opção B do autor 25-12, jogo da 0.4.310: mineiros até 2… | cita | MineCaveEscapeGameTest |
| 682 | A rota de fuga dá a volta no poço (opção B do autor 25-12, jogo da 0.4.310: um mineiro mo… | cita | DetourPlannerTest |
| 683 | Quem está na mina não é chamado para nivelar (opção B do autor 25-12, jogo da 0.4.310; em… | cita | MineStoneLevelsGameTest |
| 684 | O lenhador para no teto de troncos (opção B do autor 25-12, jogo da 0.4.310: 922 troncos… | cita | TreeOrdersGameTest |
| 685 | Só se nivela o lado das construções, até 16 blocos (opção B do autor 25-12, jogo da 0.4.3… | cita | GradeOwnersTest, GradeSidesGameTest, GradeSidesTest |
| 686 | A base da construção fica inteira na altura da entrada (opção B do autor 25-12, jogo da 0… | cita | GradeRampGameTest, GradeSidesGameTest, GradeSidesTest |
| 687 | Onde a escada não cabe, o degrau alto fica no meio do vão (opção B do autor 25-12, jogo d… | cita | GradeNewStepsTest, GradeRampGameTest, GradeSidesGameTest |
| 688 | O plano e a limpeza da porta pedem a mesma altura (opção B do autor 25-12, jogo da 0.4.31… | cita | GradeSidesGameTest, GradeSidesTest |
| 689 | A zona de quem nivela é um lado de construção (opção B do autor 25-12, jogo da 0.4.312; A… | cita | GradeSideRestGameTest |
| 690 | O lado pronto descansa três dias (opção B do autor 25-12, jogo da 0.4.312; ADR-095: "luga… | cita | GradeSideRestGameTest, GradeSidesTest, LevelledSidesSavedDataTest |
| 691 | Obra nova reabre os lados em volta, e a cor mostra o dia (opção B do autor 25-12, jogo da… | cita | GradeSideRestGameTest, LevelledSidesTest, RoadMapSyncGameTest |
| 692 | A mina vai primeiro ao fundo (opção C do autor 25-12, segundo jogo da 0.4.312; ADR-096: "… | cita | MineDescentTest, MineExtensionsGameTest, MineStairFirstGameTest |
| 693 | Cada pedido na altura do minério dele (opção C do autor 25-12, segundo jogo da 0.4.312; A… | cita | MineLakeGameTest, MineStairFirstGameTest |
| 694 | A margem natural (opção C do autor 25-12, segundo jogo da 0.4.312; ADR-096: "reduzir a ca… | cita | VillageGroundGameTest, VillageShoreTest |
| 695 | A obra que espera madeira chama o segundo lenhador (opção C do autor 25-12, segundo jogo… | cita | ColonyCycleTest, TradeFlowGameTest |
| 696 | O filho pode ter a cama em qualquer lugar da vila (opção C do autor 25-12, segundo jogo d… | cita | ChildBedsGameTest |
| 697 | O adulto sem ofício ajuda no nivelamento (opção C do autor 25-12, segundo jogo da 0.4.312… | classe | GradeWorkGameTest |
| 698 | A caminhada longa contorna a água (opção C do autor 25-12, segundo jogo da 0.4.312: 328 r… | cita | DryLegsGameTest, DryRouteTest |
| 699 | Duas quedas na mesma água largam o destino (opção C do autor 25-12, segundo jogo da 0.4.3… | cita | SurfaceGatheringGameTest, WaterRescueGameTest |
| 700 | A escada da mina tem casca do começo ao fim (opção C do autor 25-12, segundo jogo da 0.4.… | cita | MineStairKeeperGameTest |
| 701 | O histórico do terreno diz quem mexeu em cada coluna (opção C do autor 25-12, segundo jog… | cita | TerrainChronicleGameTest, test_terrain_chronicle |
| 702 | O primeiro nível com salões abre inteiro antes de a escada seguir (opção C do autor 25-12… | cita | MineDescentTest, MineStairFirstGameTest |
| 703 | O que cai do teto endurece antes do corte, colado ou pendurado (opção C do autor 25-12, j… | cita | MineGravityGameTest, MineLooseGameTest, SecondMineCampGameTest |
| 704 | A casa nova fica a 3 blocos das casas originais da vila (opção C do autor 25-12, jogo da… | cita | OriginalHouseGapGameTest |
| 705 | Todos os baús são contados em um minuto (opção C do autor 25-12, jogo da 0.4.318: a conta… | cita | ColonyChestSurveyGameTest |
| 706 | A oficina confere o baú antes de repetir um pedido (opção C do autor 25-12, jogo da 0.4.3… | cita | WorkshopFlowGameTest |
| 707 | O estoque guarda só o que a vila usa (opção C do autor 25-12, jogo da 0.4.318, notas 1 a… | cita | ItemStockGameTest |
| 708 | O chão fica reto a até 8 blocos da construção (opção C do autor 25-12, jogo da 0.4.318: 2… | cita | GradeSettledGameTest, GradeSidesTest, GradeYardGameTest |
| 709 | O chão mantido segura o terreno ao lado dele (opção C do autor 25-12, jogo da 0.4.318: 31… | cita | GradeSidesTest |
| 710 | O vaso com planta pede os tijolos do vaso (opção C do autor 25-12, jogo da 0.4.318: o ped… | cita | WorkMaterialsGameTest |
| 711 | Sem cama e sem caminho até o centro, ele volta à noite (opção C do autor 25-12, jogo da 0… | cita | NightHomeRangeGameTest |
| 712 | O lugar da árvore do bosque vale de novo depois do corte (opção C do autor 25-12, jogo da… | cita | LumberjackHomeGameTest |
| 713 | O fundidor busca areia quando a pedra não rende o que falta (opção C do autor 25-12, jogo… | cita | DesertSupplyGameTest |
| 714 | A vila cria só o que está na lista dela (pedido do autor 25-12: "a vila deve criar apenas… | cita | KitchenMenuTest, VillageItemsGameTest, VillageItemsTest |
| 715 | Toda variação de madeira, pedra e cor (pedido do autor 26-12: "permitir a criação de toda… | cita | BlockReserveTest, VillageItemsGameTest, VillageItemsTest |
| 716 | A receita usa a madeira que dá para a conta (opção B do autor 26-12, jogo da 0.4.323: a c… | cita | PlentifulWoodGameTest |
| 717 | Quem é levado ao centro pousa no chão a pé (opção B do autor 26-12, jogo da 0.4.323: 70 p… | cita | WellRoofLandingGameTest |
| 718 | Folha natural não encosta em construção da vila (pedido do autor 26-12: "folhas de arvore… | cita | LeafSweepGameTest, StructureLeavesGameTest |
| 719 | A busca de lugar para árvore é uma passada só (opção B do autor 26-12, jogo da 0.4.323: 1… | cita | VillageForestGameTest |
| 720 | A mina nova tem dono próprio (pedido do autor 26-12: "novas minas criadas devem recebem u… | cita | MineOwnerGameTest |
| 721 | Do segundo mineiro em diante, os níveis são abertos por inteiro de cima para baixo (pedid… | cita | MineStairFirstGameTest |
| 722 | Toda fonte de água da vila tem parede (opção C do autor 26-12, jogo da 0.4.326; ADR-102:… | cita | VillageWaterGameTest |
| 723 | A poça pequena perto das casas vira chão (opção C do autor 26-12, jogo da 0.4.326; ADR-10… | cita | SmallPondsGameTest |
| 724 | O dia da colônia vira quando a hora volta (opção C do autor 26-12, jogo da 0.4.326; ADR-1… | cita | ColonyDayGameTest, ColonyDaySavedDataTest, DayCountTest |
| 725 | O corte do chão não abre a água ao lado (opção C do autor 26-12, jogo da 0.4.326; ADR-102… | cita | SmallPondsGameTest |
| 726 | O Zelador nivela enquanto há serviço (opção C do autor 26-12, jogo da 0.4.326; ADR-102: a… | cita | GradeWorkGameTest |
| 727 | Na encosta o chão também fica reto a até 8 blocos da construção (opção C do autor 26-12,… | cita | GradeSidesTest |
| 728 | O piso de tora em pé da casa é chão (opção C do autor 26-12, jogo da 0.4.326; ADR-102: a… | cita | LogFloorGameTest |
| 729 | O bloco colado nas peças pequenas fica reto (opção C do autor 26-12, jogo da 0.4.326; ADR… | cita | GradeSmallPiecesTest, SmallPieceGroundGameTest |
| 730 | O chão em volta da casa já nasce reto (opção C do autor 26-12, jogo da 0.4.326; ADR-102:… | cita | VillageApronsTest, VillageGroundGameTest, VillagePiecesGameTest |
| 731 | A altura da construção é a da rua na planta dela (opção C do autor 26-12, jogo da 0.4.329… | cita | OwnStairsFrontsGameTest, OwnStairsGameTest |
| 732 | A tocha não tira a placa de cima da porta (opção C do autor 26-12, jogo da 0.4.329; ADR-1… | cita | HomeDisplaysGameTest |
| 733 | O chão em volta do canteiro com água fica na altura da terra arada (opção C do autor 26-1… | cita | GradeSmallPiecesTest, SmallPieceGroundGameTest |
| 734 | Cada dono fica com a sua parte da plantação (opção C do autor 26-12, jogo da 0.4.329; ADR… | cita | FarmSharesGameTest, FarmSharesTest |
| 735 | A roça solta é de um fazendeiro por vez (opção C do autor 26-12, jogo da 0.4.329; ADR-103… | cita | FarmSharesGameTest, FarmSharesTest, SavanaTaigaGameTest |
| 736 | O pastor não vai aonde não há volta a pé (opção C do autor 26-12, jogo da 0.4.329; ADR-10… | cita | ShepherdGameTest, WayBackGameTest |
| 737 | A boca de caverna perto das casas é fechada (opção C do autor 26-12, jogo da 0.4.329; ADR… | cita | CaveMouthsGameTest |
| 738 | Todo nível da mina com salões tem bunker (opção C do autor 26-12, jogo da 0.4.329; ADR-10… | cita | MineStairFirstGameTest |
| 739 | O trabalho grande do servidor sai em pedaços (opção C do autor 26-12, jogo da 0.4.329; AD… | cita | BiomePiecesGameTest, GradeRefreshGameTest, GradeSpreadTest |
| 740 | Cada trabalho do mod diz quanto custa (opção C do autor 26-12, jogo da 0.4.329; ADR-103,… | cita | WorkCostTest |
| 741 | O próximo alvo é o que está ao lado (opção C do autor 26-12, jogo da 0.4.329; ADR-103; te… | cita | KeeperShiftTest, LumberjackGameTest, NearestTargetGameTest |
| 742 | O lenhador que não acha árvore descansa (opção C do autor 26-12, jogo da 0.4.332; ADR-104… | cita | LumberjackTurnGameTest, TreeSearchRestTest |
| 743 | O chão colado à porta é rente ao piso dela (opção C do autor 26-12, jogo da 0.4.332; ADR-… | cita | DoorFrontsGameTest, GradeSettledGameTest, GradeSidesTest |
| 744 | A planta a que ninguém chega sai da lista de todos (opção C do autor 26-12, jogo da 0.4.3… | cita | FarmRoundGameTest, FarmerSetAsideTest |
| 745 | O nivelamento não cria degrau onde o chão não tem (opção C do autor 26-12, jogo da 0.4.33… | cita | GradeNewStepsTest, GradeSidesTest |
| 746 | O lote que pediria muro é recusado (opção C do autor 26-12, jogo da 0.4.332; ADR-104: cas… | cita | Arena, HillLotGameTest |
| 747 | A vila em morro nasce em patamares (opção C do autor 26-12, jogo da 0.4.332; ADR-104: cas… | cita | VillagePiecesGameTest, VillageTerracesTest |
| 748 | A escadaria ganha casca na caverna antes de o mineiro seguir (opção C do autor 26-12, jog… | cita | MineCaveStairGameTest, MineOneDescentTest |
| 749 | O canteiro já arado com mato também é limpo e semeado (opção C do autor 26-12, jogo da 0.… | cita | LargeFarmBedsGameTest |
| 750 | O chão da vila é medido em cada coluna (opção C do autor 26-12, jogo da 0.4.335; corrige… | cita | MineCaveStairGameTest |
| 751 | Uma guarda só cuida da casca da mina inteira (opção C do autor 26-12, jogo da 0.4.335; AD… | cita | MineGuardGameTest |
| 752 | A mina parada abre a segunda mina (opção C do autor 26-12, jogo da 0.4.335; ADR-105: outr… | cita | MineStoppedTest |
| 753 | O nivelamento não abre paredão ao lado da praça (opção C do autor 26-12, jogo da 0.4.336,… | cita | GradeKeptGroundGameTest |
| 754 | A folga da mina junto da casa sobe em degraus (opção C do autor 26-12, jogo da 0.4.336: 2… | cita | GradeKeptGroundGameTest |
| 755 | A árvore que sai devolve o lado à fila (opção C do autor 26-12, jogo da 0.4.336, notas 7… | cita | GradeKeptGroundGameTest, LevelledSidesTest |
| 756 | A folha encostada na casa sai também debaixo da caixa da rua (opção C do autor 26-12, jog… | cita | StructureLeavesGameTest |
| 757 | A placa fica rente à parede livre (opção C do autor 26-12, jogo da 0.4.336, nota 18; emen… | cita | HomeDisplaysGameTest |
| 758 | A casa rebaixada nasce com a porta no lugar e sem terra dentro (opção C do autor 26-12, j… | cita | SunkenHouseGameTest |
| 759 | O plano de alturas recusa o paredão que ele mesmo criaria (opção C do autor 26-12, jogo d… | cita | GradeNewStepsTest, test_game_report |
| 760 | A roça recusada cede a vez na mesma passagem (opção C do autor 26-12, jogo da 0.4.336: el… | cita | LotAheadGameTest |
| 761 | O lenhador limpa o lote seguinte durante a obra (opção C do autor 26-12, jogo da 0.4.336:… | cita | LotAheadGameTest |
| 762 | A peça sai inteira, ou o material fica guardado (opção C do autor 26-12, jogo da 0.4.336:… | cita | ItemStockGameTest |
| 763 | O pedido rápido não acaba com o turno de nivelamento (opção C do autor 26-12, jogo da 0.4… | cita | IdleSupportGameTest |
| 764 | A caminhada longa do turno não para entre os trechos (opção C do autor 26-12, jogo da 0.4… | cita | GradeWorkGameTest |
| 765 | O chão é plano de uma construção até a próxima (opção C do autor 26-12, jogo da 0.4.336,… | cita | GradeOwnersTest, GradeSettledGameTest, GradeSidesGameTest |
| 766 | O vão entre as casas já nasce plano (opção C do autor 26-12, jogo da 0.4.336, notas 1 a 3… | cita | VillageApronsTest, VillageBlendTest, VillagePiecesGameTest |
| 767 | A cama trocada continua com dono (opção C do autor 26-12, ponto 4: "fazendeiro 2.192 s se… | cita | BedChoiceGameTest, HomeMoveGameTest |
| 768 | A rua por arrumar abre vaga de Zelador (opção C do autor 26-12, pontos 1 e 3: "16 de 33 a… | cita | GradeCrewTest, GroundKeepersTest, ProfessionAssignerTest |
| 769 | A lã só vem da ovelha (opção C do autor 26-12, pontos abertos depois da 0.4.336: "do item… | cita | LocateFallbackGameTest, WoolSupplyGameTest |
| 770 | O Zelador faz o serviço que está mais perto (opção C do autor 26-12, pontos abertos depoi… | cita | KeeperReachGameTest |
| 771 | O preparo do lote não mexe no que o jogador fez (opção C do autor 26-12, pontos abertos d… | cita | LotTerraformGameTest |
| 772 | As contas das ruas e dos lotes não param o jogo (opção C do autor 26-12, pontos abertos d… | cita | FreeGroundSearchTest, FreeZoneRefusalsGameTest, FreeZoneTestHooks |
| 773 | A peça sem corpo não espera ninguém sair (achado na bancada em 26-12: a ferraria ficou um… | cita | BuilderShoveGameTest |
| 774 | O barranco sai inteiro das buscas, e não bloco por bloco (achado na bancada do deserto em… | cita | SurfaceHitsTest |
| 775 | O construtor preso longe da obra vai ao centro da vila, e quem não chega a solta (escolha… | cita | BuildersGameTest |
| 776 | A busca do Mineiro usa listas prontas (opção C do autor 29-12, ponto 1 dos jogos da 0.4.3… | cita | MineGraphTest, MineStoneLevelsGameTest |
| 777 | Os ofícios dividem um limite de 15 ms por tique (opção C do autor 29-12; ADR-108; complet… | cita | GameTestWorkerTickBridge, TickBudgetTest |
| 778 | A fila do nivelamento é lida uma vez para todos, com no máximo quatro ajudantes (opção B… | cita | GradeReadingsTest, GradeWorkGameTest |
| 779 | A cama de que um adulto não sai a pé não vale (opção B do autor 29-12, ponto 5 dos jogos… | cita | BedTeleportGameTest |
| 780 | O caminho da escadaria é achado inteiro e guardado (opção B do autor 29-12, ponto 9 dos j… | cita | MineBunkerFreeGameTest, MineStoneLevelsGameTest |
| 781 | O pedido de ferro é pequeno e vai à altura certa (opção B do autor 29-12, ponto 3 dos jog… | cita | ColonyCycleTest, DesertGroundGameTest, MineStairFirstGameTest |
| 782 | A mina do deserto tem salas de arenito (opção C do autor 29-12, ponto 10 do jogo do deser… | cita | SandstoneRoomsGameTest |
| 783 | O arenito vem de 64 em 64 e na frente do ferro (opção C do autor 29-12, ponto 10 do jogo… | cita | ColonyCycleTest, ColonyGoalsTest, FurnaceFeedGameTest |
| 784 | A lavoura cheia volta em 320 e dá lugar à que falta (opção B do autor 29-12, ponto 6 do j… | cita | FarmerKitchenGameTest, StockNetworkGameTest, VillageItemCapTest |
| 785 | O Fazendeiro cozinha (pedido do autor 29-12: "fazer os fazendeiros produzirem mais comida… | cita | FarmerKitchenGameTest, KitchenMenuTest, VillageMealsGameTest |
| 786 | O ingrediente que falta é procurado e, em um dia, aparece (pedido do autor 29-12: "os ing… | cita | FarmerKitchenGameTest |
| 787 | Tudo que a vila colhe, cozinha e come fica registrado (pedido do autor 29-12: "criar um r… | cita | FarmerKitchenGameTest, FoodBookTest, test_food_report |
| 788 | O adulto sem ofício é morador (opção A do autor 29-12, ponto 4 dos jogos da 0.4.343: 48 d… | cita | GradeWorkGameTest, ResidentsGameTest, VillageHelpersGameTest |
| 789 | A frente calçada da porta continua rente ao piso (opção B do autor 29-12, ponto 8 do jogo… | classe | GradeSidesTest |
| 790 | A coluna pronta descansa três dias (opção B do autor 29-12, ponto 8 do jogo da taiga da 0… | cita | GradeSideRestGameTest |
| 791 | A lã de cor vira branca quando a branca falta (opção B do autor 29-12, ponto 7 do jogo da… | cita | ShepherdWhiteningGameTest |
| 792 | O arbusto que fere sai de perto das casas e das ruas (opção C do autor 29-12, achado 1 do… | cita | ThornBushesGameTest |
| 793 | O morador desce do telhado (opção C do autor 29-12, achado 2 do jogo da 0.4.347: moradore… | cita | RoofDescentGameTest |
| 794 | A plantação da vila tem altura própria (opção C do autor 29-12, achado 3 do jogo da 0.4.3… | cita | VillagePieceLevelsGameTest |
| 795 | Coisa posta no chão não é o chão da porta (opção C do autor 29-12, achado 4 do jogo da 0.… | cita | VillagePieceLevelsGameTest |
| 796 | O enfeite de alçapão da taiga sai para nivelar (pedido do autor 29-12, nota do jogo da 0.… | cita | VillagePieceLevelsGameTest |
| 797 | A casa da vila gerada tem a altura do molde dela (opção C do autor 29-12, jogo da 0.4.347… | cita | VillagePieceLevelsGameTest |
| 798 | O baú que um trabalhador deixou cheio é da vila (opção C do autor 29-12, jogo da 0.4.347:… | cita | ChestPlacerGameTest |
| 799 | De peça de oficina a vila guarda quatro (opção C do autor 29-12, jogo da 0.4.347: 74 forn… | cita | BlockReserveTest |
| 800 | A ovelha solta volta com o Pastor que a tosquiou (opção C do autor 29-12, jogo da 0.4.347… | cita | ShepherdRoundGameTest |
| 801 | O Lenhador sem pedido poda a rua (opção C do autor 29-12, jogo da 0.4.347: 41% do expedie… | cita | LeftTrunksGameTest |
| 802 | O Zelador não espera pela rua de outro (opção C do autor 29-12, jogo da 0.4.347: 29 parad… | cita | KeeperReachGameTest |
| 803 | A pedreira do deserto continua onde parou (opção C do autor 29-12; completa a Regra 643).… | cita | DesertQuarryGameTest |
| 804 | A pergunta "há caminho até lá?" não muda para onde o morador da colônia anda, de dia nem… | cita | PathKeeperGameTest |
| 805 | Teto baixo não é passagem (opção C do autor 30-12; o Pastor da taiga preso na própria cas… | cita | LowCeilingPathGameTest |
| 806 | O Pastor não vai aonde não se chega a pé (opção C do autor 30-12; completa a Regra 736, q… | cita | ShepherdGameTest, WayBackGameTest |
| 807 | A obra seguinte abre no lote que o Lenhador já limpou (opção C do autor 30-12, ADR-113; e… | cita | LotAheadGameTest |
| 808 | Pergunta de caminho do mod não usa a navegação de quem anda (opção C do autor 30-12, ADR-… | cita | ArchitectureRulesTest, PathQuestionGameTest |
| 809 | O baú do jogador é dele (DEC-106, escolha do autor de 02-12; opção C de 30-12; emenda as… | cita | PlayerChestsGameTest, VillageChestRuleTest, WorkMarksSavedDataTest |
| 810 | O aldeão do jogador não é da vila (DEC-107, escolha do autor de 02-12; opção C de 30-12).… | cita | PlayerVillagersGameTest |
| 811 | As tochas da vila são lidas por uma cópia (opção C do autor 30-12; completa a proteção co… | cita | ColonyTorchesGameTest |
| 812 | O que a vila grava tem cópia de segurança (opção C do autor 30-12; critério de publicação… | cita | SaveBackupTest, SaveDuringPlayGameTest |
| 813 | O Mineiro esgota o trecho de areia em que está (opção C do autor 30-12; completa a Regra… | cita | DesertQuarryGameTest |
| 814 | Peça posta é trabalho (opção C do autor 30-12; completa a Regra 50). A peça que o Constru… | cita | BuildersGameTest |
| 815 | O material que falta sai da vez de uma só vez (opção C do autor 30-12). Sem o material de… | cita | BuildersGameTest, ConstructionProjectMaterialWaitTest |
| 816 | Quem coleta desiste do que não se aproxima (opção C do autor 30-12). O Fundidor, ou outro… | cita | SurfaceGatheringGameTest |
| 817 | A fornada da reserva toma o tempo dela (opção C do autor 30-12; completa as Regras 50 e 5… | cita | SmelterAdvanceGameTest |
| 818 | O mato longe espera a ronda do dia (opção C do autor 30-12; emenda a Regra 662). A mais d… | cita | WildHarvestGameTest |
| 819 | O Lenhador deixa a árvore e fica com o pedido (opção C do autor 30-12; completa a Regra 5… | cita | LumberjackDetoursGameTest, LumberjackGameTest |
| 820 | Quem dorme no bunker e trabalha mais fundo também sai pela porta (opção C do autor 30-12,… | cita | MineBunkerFreeGameTest |
| 821 | O arenito da obra passa à frente do ferro (opção B do autor 31-12, jogo da 0.4.355 no des… | cita | ColonyCycleTest |
| 822 | A lã branca para na reserva de 64 (opção B do autor 31-12, jogo da 0.4.355: a meta era se… | cita | StandingWorkTest |
| 823 | Granito e pedra viram arenito, areia e argila (pedido do autor 31-12, junto da opção B do… | cita | DesertSupplyGameTest, RockMillGameTest |
| 824 | A casa que traz o próprio degrau fica um bloco acima da rua (opção B do autor 31-12, jogo… | cita | BlueprintStreetLayerTest, StreetLevelGameTest |
| 825 | Sai da placa quem dorme fora da casa (opção B do autor 31-12, jogo da 0.4.355: "placa só… | cita | HomeDisplaysGameTest |
| 826 | Toda muda guarda a distância da copa (opção B do autor 31-12, jogo da 0.4.355: árvore cre… | cita | LotAheadGameTest, TreeReplantingGameTest |
| 827 | A tocha da mina tem outra parede quando a dela abriu (opção B do autor 31-12, jogo da 0.4… | cita | MineLandingGameTest |
| 828 | Quem lê a vila inteira lê uma vez, e depois só o que mudou (pedido do autor 31-12, jogo d… | cita | LeftTrunksGameTest, TerrainChronicleGameTest |
| 829 | Quem não achou trabalho espera antes de procurar de novo (pedido do autor 31-12, jogo da… | cita | WildHarvestGameTest |
| 830 | A mesma pergunta na mesma procura é feita uma vez (pedido do autor 31-12, jogo da 0.4.355… | cita | BuildingTest, ChestCountsGameTest, MineRegistryTest |
| 831 | O golem da vila ataca raposa, lobo e urso (opção B do autor 31-12, jogo da 0.4.355: "gole… | cita | GolemGuardGameTest |
| 832 | Filho só com cama sobrando, e no máximo dois por dia (opção B do autor 31-12, jogo da 0.4… | cita | ChildBedsGameTest, FirstBuildsTest |
| 833 | Um curral grande e uma plantação grande para cada 20 moradores (opção B do autor 31-12, j… | cita | FirstBuildsTest |
| 834 | Um tipo de item por baú do armazém (opção B do autor 31-12, jogo da 0.4.355: "organizar o… | cita | StockKindTest, StockNetworkGameTest |
| 835 | O armazém pequeno tem telhado próprio (opção B do autor 31-12, jogo da 0.4.355: "armazém… | cita | StockNetworkGameTest, test_gen_storage_small |
| 836 | A morte do rebanho solto diz quem matou (opção B do autor 31-12, jogo da 0.4.355: "raposa… | cita | GolemGuardGameTest |
| 837 | Um andar da mina para cada Mineiro (pedido do autor 31-12, jogo da 0.4.355: "um Mineiro n… | cita | MineStairFirstGameTest |
| 838 | Uma ronda ao mato por semana, mesmo com a roça cheia (pedido do autor 31-12, jogo da 0.4.… | cita | WildHarvestGameTest |
| 839 | A oficina pede carvão, e ele surge se ninguém conseguir (escolha do autor 31-12: "Pedir o… | cita | CharcoalOrderGameTest |
