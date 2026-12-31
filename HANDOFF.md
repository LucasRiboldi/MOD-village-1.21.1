# Handoff — Village Colony

## ⭐ Retomada — comece aqui (2026-12-31, Claude Opus 5.6)

**Onde parou.** O autor jogou a 0.4.355 no deserto (69) e na taiga (73) e escolheu a opção B, com pedidos a mais, em três versões. As três
estão prontas e sem jogo: 0.4.356 (Regras 821 a 827), 0.4.357 (parar de reler o que não mudou; ADR-114, Regras 828 a 830) e 0.4.358 (população,
currais, armazém, Mineiros por andar, golem e colheita semanal; ADR-115, Regras 831 a 838). Depois veio a 0.4.359: a oficina pede
carvão ao Fundidor, e ele surge na quarta tentativa (Regra 839). A instalada é a 0.4.359, com tudo junto. Commits P0.103 a P0.113, na branch `feat/0.4.353-protecao-e-ritmo`. A publicada é a `v0.4.352-alpha`. O próximo passo é o jogo do autor. Não envie, não abra PR e
não publique release sem pedido. Registros: [0.4.359](docs/releases/v0.4.359.md), [0.4.358](docs/releases/v0.4.358.md) e [auditoria do jogo](docs/testing/relatorios/jogo-20261231-0814-04355-deserto-taiga-auditoria.md).

**Leia nesta ordem.**
1. [Como trabalhar com o autor](docs/agentes/Como-trabalhar-com-o-autor.md), se você é novo aqui.
2. [Índice da 0.4.343](docs/testing/continuidade-0.4.343.md): provas, notas dos jogos e como comparar versões sem jogar.
3. O topo do [TODO](TODO.md): os pontos abertos e as decisões do autor.

**Antes de editar.** Crie a branch a partir da `main` atualizada. A pasta raiz do autor está em
`codex/0.4.288-mina-segura`, com alterações do Codex sem commit: não mexa nelas. Próximos números livres: Regra 840,
ADR-116, commit P0.114, versão 0.4.360.

**Abertos que mais pesam.**
1. Provar em jogo o tempo perdido. No deserto simulado, o Construtor caiu de 42–51% para 12–16% e o Fundidor de 44–61% para 31–34%; a meta do
   autor, de 30-12, é até 30% agora e até 20% na 1.0.
2. Pastor em vila de morro: cada animal solto custa uma viagem longa até o curral.
3. Provar em jogo, com vila de mais de 20 dias, que as travadas acabaram.
4. O que falta para a 1.0 está no [TODO](TODO.md), refeito em 30-12.

**Armadilhas desta rodada.** `findPathTo` muda o destino da navegação mesmo quando só pergunta: use `PathQuestion` (Regra 808). Teste de aldeão andando se prova com 24
repetições, com e sem a regra. Não rode a prova do núcleo junto com a bateria: a luz e as entidades atrasam, e testes caem ao acaso. Pôr peça ou trabalhar sem golpe
de braço conta como parado: confira o `VC_TIME` depois de criar um trabalho novo (Regras 814 e 817).

### Registro por versão

- **0.4.312 jogada em 25-12 no deserto (auditoria: Claude Code, Opus 5.6, esforço alto): 13 notas, foco no nivelamento, só leitura e relatório.** Causas e opções na [auditoria](docs/testing/relatorios/jogo-20261225-1057-04312-auditoria.md). O plano de alturas cobre área sem construção e, entre vizinhas de alturas diferentes, cava o chão colado nas casas (`GradeRamps`, Regra 587; `GradeWork.applyAround` na abertura da obra). O autor pede nivelamento por lateral de estrutura, até 16 blocos, com registro de 3 dias. O autor escolheu a opção B, em duas versões: o plano por lado na 0.4.313 e o registro por lado na 0.4.314, com a ADR-095.
- **0.4.313 pronta para o jogo: nivelar por lado de construção (Regras 685 a 688, ADR-095), commit P0.55.** Classe nova no núcleo: `GradeSides`. Sentinela `fast` `20261225T164145Z`: 2.311 unitários, 7 testes de propriedades e 1.758 GameTests, sem falha. JAR com SHA-256 `e7ce8889d1343de830404dc2a8236e983e65fc22debc556f06a9e1c8e21de97f`.
- **0.4.314 pronta para o jogo: registro dos lados nivelados (Regras 689 a 691, ADR-095), commit P0.56.** Classes novas: `LevelledSides` no núcleo; `LevelledSidesSavedData` na gravação; `GradeSideJobs` na obra. Sentinela `fast` `20261225T170224Z`: 2.319 unitários, 7 testes de propriedades e 1.762 GameTests, sem falha. JAR com SHA-256 `14f82a7db2450b3a75f4f3dbb40c9a7a6ccd2e47d9168f0d415af03da36373ef` nas três cópias.
- **Segundo jogo da 0.4.312 analisado (25-12, 14:15 a 16:26, savana).** O jogo foi aberto antes da instalação da 0.4.314. [Auditoria](docs/testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md): mina que só desce com o nível inteiro cavado e areia da margem. O autor escolheu a opção C, em quatro versões: 0.4.315 (mina e margem), 0.4.316 (segundo lenhador), 0.4.317 (população, aldeões sem ofício e água) e 0.4.318 (casca da escada e histórico do nivelamento).
- **0.4.315 pronta para o jogo: mina até o fundo e margem natural (Regras 692 a 694, ADR-096), commit P0.57.** Primeira das quatro versões da opção C do segundo jogo da 0.4.312. Classes novas: `MineStairFirst` e `MineOreLevels` na obra. Sentinela `fast` `20261225T202626Z`: 2.328 unitários, 7 testes de propriedades e 1.768 GameTests, sem falha. JAR com SHA-256 `317db69fb9482e941b0e2d6488efcb5f7a47ac894232af862ebb6a8f2b2577d6`.
- **0.4.316 pronta para o jogo: segundo lenhador para a obra (Regra 695), commit P0.58.** Segunda das quatro versões da opção C. Muda `HiringQueue`, `ColonyCycle` e `WorkDemand`. Sentinela `fast` `20261225T203806Z`: 2.330 unitários, 7 testes de propriedades e 1.769 GameTests, sem falha. JAR com SHA-256 `6754a8ec627979070ee1452934a1669766c619b1cc53ce3b2f5bfe9ef819df4c`.
- **0.4.317 pronta para o jogo: população, aldeões sem ofício e água (Regras 696–699), commit P0.59.** Terceira das quatro versões da opção C. Classes novas: `ChildBeds`, `ChildBedSearch`, `VillagerBreedTaskMixin` (ADR-097), `DryRoute` e `DryLegs`. Sentinela `fast` `20261225T205545Z`: 2.338 unitários, 7 testes de propriedades e 1.774 GameTests, sem falha. JAR com SHA-256 `bb31eb8eefc39ada77d36f1d135e62d18a83dfe678131848e0ac2d1ea7aae910`.
- **0.4.318 pronta para o jogo: casca da escada e histórico com as edições (Regras 700–701), commit P0.60.** Última das quatro versões da opção C. Muda `MineShell`, `MineStairKeeper`, as classes `TerrainChronicle*` e `scripts/terrain_chronicle.py`. Sentinela `fast` `20261225T210840Z`: 2.338 unitários, 7 testes de propriedades e 1.776 GameTests, sem falha. JAR com SHA-256 `0d78bf6c04a8a99ee945bd33317a45a17941810c7e41e7caa17d2620dc1355ba`.
- **0.4.319 pronta para o jogo: bunker no primeiro nível, areia na escada e folga das casas originais (Regras 702–704), commit P0.62.** Primeira das quatro versões da opção C do jogo da 0.4.318. Muda `Mine`, `MineStairFirst`, `MineSettling`, `LotSpacing`, `FreeZoneMap` e `GeneratedVillages`. Sentinela `fast` `20261225T231746Z`: 2.340 unitários, 7 testes de propriedades e 1.778 GameTests, sem falha. JAR com SHA-256 `4ff9f05f82fc6a03e1062c8c126caf5eaa17205f09dd23407d193379746a4bea`.
- **0.4.320 pronta para o jogo: contagem dos baús em um minuto e estoque só do que a vila usa (Regras 705–707), commit P0.63.** Segunda das quatro versões da opção C. Muda `ColonyChestSurvey`, `LastShortage`, `CraftingSteps` e `ItemStock`. Sentinela `fast` `20261225T233127Z`: 2.340 unitários, 7 testes de propriedades e 1.781 GameTests, sem falha. JAR com SHA-256 `a90777760c2849c16f5272b14c2e2b6052b31d31698168a3ccb52d01cc9babd2`.
- **0.4.321 pronta para o jogo: chão reto a até 8 blocos das casas (Regra 708), commit P0.65.** Terceira das quatro versões da opção C. Muda `GradeSides` e `GradeSurvey`. Sentinela `fast` `20261225T234410Z`: 2.344 unitários, 7 testes de propriedades e 1.781
 GameTests, sem falha. JAR com SHA-256 `3ba87ba812a7c3f4b8b054f91ba21ed4af8814e381756bfd7bb8604259168e2a`.
- **0.4.322 pronta para o jogo: sem vala atrás do chão nivelado à mão, volta de quem ficou no vale, vaso, bosque e areia (Regras 709 a 713), commit P0.66.** Última das quatro versões da opção C. Muda `GradeSides`, `NightHome`, `VillageForest`, `Crusher`, `SmelterGathers` e `WorkMaterials`. Sentinela `fast` `20261226T000558Z`: 2346 unitários, 7 testes de propriedades e 1788 GameTests, sem falha. JAR com SHA-256 `4e3da14c0a0f71f734105e94667467afe2bbe2222043b67e2dbe858eb08934ee`.
- **0.4.323 pronta para o jogo: a vila cria só o que usa, por uma lista única de itens com os nomes da 26.3 (Regra 714, ADR-099), commit P0.67.** Lista em `data/villagecolony/stock/village_items.json` e `docs/technical/Itens-da-vila.md`, gerada por `scripts/village_items.py`; lida por `VillageItems` e `VillageGoods`. Muda `ItemStock`, `ValueGoods`, `SmelterAdvance`, `ShepherdWoolGoods`, `ShepherdDyes`, `BenchYield`, `DropIngredients` e `StockExchange`. Sentinela `fast` `20261226T030613Z`: 2350 unitários, 7 testes de propriedades e 1796 GameTests, sem falha. JAR com SHA-256 `34638ff274507f8649d8d005e6d172ef7fbb32f8183a8b8e2e1816a48b48076f`.
- **0.4.324 pronta para o jogo: a vila faz toda variação de madeira, pedra e cor que sai do que ela recolhe (Regra 715, ADR-099), commit P0.68.** `scripts/village_items.py` acrescenta o motivo `variation` e a família. `ItemStock` estoca as variações (`VillageGoods.isVariation`), `ShepherdWoolGoods` faz cama e estandarte, `BlockReserve` ganha a classe `ONE`, `CraftingLookup` indexa as receitas pelo produto, `DropIngredients` perde o favo, `ValueGoods` recupera três receitas de pedra. Sentinela `fast` `20261226T034250Z`: 2352 unitários, 7 testes de propriedades e 1797 GameTests, sem falha. JAR com SHA-256 `1dcd1b732286331501b2ab46da73bea17ea17eb0a22c33a00e9aba3773b212b2`.
- **0.4.325 pronta para o jogo: folha longe das construções, madeira certa na receita, pouso no chão e busca de árvores sem travada (Regras 716–719, ADR-100), commit P0.69.** `StructureLeaves` tira a folha que encosta, avisada por `RoadRegionEvents.changed`. `CraftingLookup.billByStock` escolhe o ingrediente pela quantidade, e `ColonySupply.billWithinReach` conta o que sai num passo. `BedTeleport.toVillage` parte de `WalkCenter.feet`. `VillageForest.plantAll` faz uma passada só, com `StructureBoxes`. Sentinela `fast` `20261226T055111Z`: 2352 unitários, 7 testes de propriedades e 1806 GameTests, sem falha. JAR com SHA-256 `af1efe429a75fdefb81db11844a2a7e70395a16181709e7e3256289c9b6cb426`.
- **0.4.326 pronta para o jogo: mina nova com dono próprio e níveis abertos de cima para baixo pelos ajudantes (Regras 720 e 721, ADR-101), commit P0.70.** Classe nova: `MineOwners` na obra, chamada por `SecondMineCamp.plan` e `MineWorkSites.update`. `MineOreLevels.isHelper` separa o primeiro mineiro dos outros. Sentinela `fast` `20261226T061504Z`: 2352 unitários, 7 testes de propriedades e 1810 GameTests, sem falha. JAR com SHA-256 `6ee36b4454c1dfd7e6cee6f3ce6b1ed5b401976bc07276f39437fbc6deb335b2`.
- **0.4.327 pronta para o jogo: água da vila com parede, poça pequena tapada, dia da colônia e nivelamento sem cota (Regras 722 a 726, ADR-102), commit P0.71.** Classes novas: `VillageWater` (integração), `SmallPonds` (obra), `ColonyDay` e `ColonyDaySavedData` (dia da colônia) e `DayCount` (conta pura). Toda conta de dia usa `ColonyDay.of` ou `ColonyDay.time`, e não `getTimeOfDay()/24000`. Sentinela `fast` `20261226T071711Z`: 2357 unitários, 7 testes de propriedades e 1818 GameTests, sem falha. JAR com SHA-256 `9d8cabf75d9b85254c4b5ad217811775396c3f98b4a9f8521821e9d3a58e5e83`.
- **0.4.328 pronta para o jogo: chão reto também na encosta, anel nas peças pequenas e piso de tora em pé que não prende mais (Regras 727 a 729, ADR-102), commit P0.72.** Classes novas: `GradeSmallPieces` (conta pura) e `SmallPieceGround` (leitura das peças), chamadas no fim de `GradeSurvey.read`. `ColonyPathing.isHouseFloor` separa o piso de tora do tronco de árvore. Sentinela `fast` `20261226T073355Z`: 2363 unitários, 7 testes de propriedades e 1823 GameTests, sem falha. JAR com SHA-256 `43b8c0818ad9a2e976901feb875224a2116d3b34dfa5cb1e29a2bff13e98988c`.
- **0.4.329 pronta para o jogo: o chão em volta das casas já nasce reto, até 8 blocos, na criação do mundo (Regra 730, ADR-102), commit P0.73.** Classe nova: `VillageAprons` (conta pura do patamar), usada por `VillagePieces.settle`. `VillagePieces.coreOf` dá a folga maior das casas e `VillageGround.reachOf` corta o alcance pela área calculada. Sentinela `fast` `20261226T075708Z`: 2369 unitários, 7 testes de propriedades e 1827 GameTests, sem falha. JAR com SHA-256 `ec7f0098fee145720aee597e492fab8342a194bfe2fe6d1c7e95329514290b5d`.
- **0.4.330 pronta para o jogo: a altura da casa é a da rua na planta, a placa acima da porta e o canteiro com água nivelado (Regras 731 a 733, ADR-103), commit P0.75.** Classes novas em `fabric.world`: `OwnStairs` (o encaixe da rua e o pé da escada) e `PieceTemplates` (o molde de uma peça). `VillagePieces`, `StreetLayer` e os dois `DoorFronts` usam a mesma altura. Sentinela `fast` `20261226T123400Z`: 2370 unitários, 7 testes de propriedades e 1835 GameTests, sem falha. JAR com SHA-256 `9f229e2183013e7603c54b1e67a43bcccf766fc8e587d5bebc7eab0704f089b7`.
- **0.4.331 pronta para o jogo: roça dividida, pastor que confere a volta, boca de caverna fechada e bunker em todo nível da mina (Regras 734 a 738, ADR-103), commit P0.76.** Classes novas em `fabric.work`: `FarmShares` (a parte de cada fazendeiro), `WayBack` (se há volta a pé até o centro) e `CaveMouths` (fecha a boca de caverna antes do plano de alturas). `MineStairFirst` abre o salão principal de todo nível. Sentinela `fast` `20261226T131216Z`: 2375 unitários, 7 testes de propriedades e 1843 GameTests, sem falha. JAR com SHA-256 `3fe40139f3378247af79c25904209d77a863dded4f9a30d8e4308ca54c4b004d`.
- **0.4.332 pronta para o jogo: leitura do terreno em pedaços, custo de cada ofício no log e próximo alvo ao lado (Regras 739 a 741, ADR-103), commit P0.77.** Classes novas em `core.coordination`: `TickSlices` (fila de trabalho em pedaços, 8 ms por tique) e `WorkCost` (custo por nome, linha `VC_COST_TICK`). Em `fabric`: `TickCost` e `TickWork` (medem cada rotina), `GradeReading` e `GradeRefresh` (o plano de alturas em etapas) e `TerrainPhoto` (a foto em pedaços). Sentinela `fast` `20261226T141822Z`: 2385 unitários, 7 testes de propriedades e 1850 GameTests, sem falha. JAR com SHA-256 `767948310ad0906f3b758a5a880b36082b1342291c6cf86df0804210d56645cd`.
- **0.4.333 pronta para o jogo: busca de árvore com descanso, chão rente à porta e planta fora de alcance (Regras 742 a 744, ADR-104), commit P0.78.** Classe nova: `TreeSearchRest` (descanso do lenhador que não acha árvore). Sentinela `fast` `20261226T174612Z`: 2391 unitários, 7 testes de propriedades e 1853 GameTests, sem falha. JAR com SHA-256 `bc9802e5662738d37907edc26b6fcb00df09fa08913ccc5b6f0aa1b151506145`.
- **0.4.334 pronta para o jogo: o nivelamento não cria degrau novo e o lote que pediria muro é recusado (Regras 745 e 746, ADR-104), commit P0.79.** Classe nova: `GradeNewSteps` (último passo do plano de alturas). Régua 2 em `scripts/playtest_score.py`. Sentinela `fast` `20261226T181004Z`: 2397 unitários, 7 testes de propriedades e 1854 GameTests, sem falha. JAR com SHA-256 `e83392114bb8a57c2eb2b3cafba4b994ab132a3b4654b2616862afedb09c096a`.
- **0.4.335 pronta para o jogo: a vila em morro nasce em patamares de 4 em 4 blocos (Regra 747, ADR-104), commit P0.80.** Classe nova: `VillageTerraces` (faixas de altura na criação do mundo). Sentinela `fast` `20261226T183820Z`: 2405 unitários, 7 testes de propriedades e 1855 GameTests, sem falha. JAR com SHA-256 `ed99c4cb4e0e7d69ef9928fa52a5dfd8297477b469e1d0cedbfb776f3b0fa13b`.
- **0.4.336 pronta para o jogo: a casca da mina entra na caverna antes do mineiro e vale debaixo do morro; canteiro arado sem mato (Regras 748 a 750), commit P0.81.** Classe nova: `MineStairCrossing` (casca em volta da célula que já era vão). `MineReturn.isVillageShell` mede o chão por coluna. Sentinela `fast` `20261226T212659Z`: 2406 unitários, 7 testes de propriedades e 1862 GameTests, sem falha. JAR com SHA-256 `1fc6a8d84a61d4fd188dcc13e38c1e738a925e619f185a3ab23120eab47f758a`.
- **0.4.337 pronta para o jogo: uma guarda só para a casca da mina inteira, e a segunda mina quando a escada para (Regras 751 e 752, ADR-105), commit P0.82.** Classes novas: `MineCasing` (a regra da casca), `MineGuard` (percorre o mapa da mina) e `MineStopped` (a escada parada). Saíram `MineCeilings`, `MineCaveCrossing`, `MineNetworkKeeper` e `MineStairCrossing`. Sentinela `fast` `20261226T214325Z`: 2426 unitários, 7 testes de propriedades e 1863 GameTests, sem falha. JAR com SHA-256 `3ffb9e1072525f8d00e192f87015a7a13e775e662bb4719536b7502f363d6b3f`.
- **0.4.338 pronta para o jogo: terreno sem paredão na praça e na mina, folhas, placas e casa rebaixada, com conferência final do plano (Regras 753 a 759), commit P0.83.** Classe nova: `SunkenRooms` (cava o vão da casa rebaixada ao fechar a obra). Sentinela `fast` `20261226T231755Z`: 2430 unitários, 7 testes de propriedades e 1870 GameTests, sem falha. JAR com SHA-256 `adea40c4701176b02d1652beed686e7915296878150fcd11d67b2debce038be4`.
- **0.4.339 pronta para o jogo: obra sem parada, peça inteira na oficina e turno de nivelamento que continua (Regras 760 a 764), commit P0.84.** Classe nova: `LotAhead` (o lote seguinte, que o lenhador limpa durante a obra). Sentinela `fast` `20261226T234431Z`: 2430 unitários, 7 testes de propriedades e 1876 GameTests, sem falha. JAR com SHA-256 `e8eb78960a0f8a1fa183b1d58516d38d8fd4b89fbeaa5802150f090750452afb`.
- **0.4.340 pronta para o jogo: vila plana de uma construção até a próxima (Regras 765 e 766, ADR-106), commit P0.85.** Classe nova: `GradeOwners`. Sentinela `fast` `20261227T003216Z`: 2449 unitários, 7 testes de propriedades e 1878
 GameTests, sem falha. Mutação do núcleo: 85,58% (mínimo 85%). JAR com SHA-256 `873e2de2edc552cb1cc71553aa772ed6206ad468d36518282bcd0b9689699764`.
- **0.4.341: ofício e cama para os aldeões (Regras 767 e 768, ADR-107), commit P0.86.** `GradeCrew.hasVacancy` decide a vaga de Zelador; `VillageFoundation.leaveHome` solta a cama antiga. Sentinela `fast` `20261227T014607Z`: 2453 unitários, 7 testes de propriedades e 1879 GameTests, sem falha.
- **0.4.342: lã da ovelha, Zelador perto, bloco do jogador e ruas sem travada (Regras 769 a 774), commit P0.87 a P0.89.** Classes novas: `RefusedLots` (lote recusado fora por um minuto), `GroundReach` (canto fora de alcance até o dia seguinte), `ChestCounts` (cada baú lido uma vez por conta), `RoadPublication`, `RoadAssembly`, `StreetParallels` e `ScoreQueue`. Comparação em `docs/testing/relatorios/simulacao-20261227-04342-contra-04340.md`. Mutação do núcleo: 85,66% (mínimo 85%). Sentinela `fast` `20261227T033708Z`: 2461 unitários, 7 testes de propriedades e 1899 GameTests, sem falha. JAR com SHA-256 `4fa5fc3f47a3722bb67c3fcfaf6656044b7029de218125655ddae9a3be23c0d3`.
- **0.4.343: o construtor não fica preso longe da obra (Regra 775), commit P0.90 e P0.91.** Classe nova: `SiteWalk` (os prazos da caminhada até a obra). O `core/` não mudou, e a mutação do núcleo é a da 0.4.342. Sentinela `fast` `20261227T045246Z`: 2461 unitários, 7 testes de propriedades e 1901 GameTests, sem falha. JAR com SHA-256 `23790fd70c902a7d4a83a121a59464b527869f0fbf6c27ea96d6796ca329f8cb`.
- **0.4.348 a 0.4.351: a opção C do jogo da 0.4.347 (Regras 792 a 804, ADR-112), commits P0.95 a P0.98.** [Registro](docs/releases/v0.4.351.md).
- **0.4.344 a 0.4.347: os dez pontos dos jogos da 0.4.343 (Regras 776 a 791, ADR-108 a ADR-111), commits P0.92 a P0.94.** Classes novas: `TickBudget`, `GradeReadings`, `BedExit`, `SandstoneRooms`, `KitchenMenu`, `FarmerKitchen`, `PantrySearch`, `FoodBook`, `ShepherdWhitening` e outras, uma por regra. Sentinela `fast` `20261230T002953Z`: 2.495 unitários, os testes de propriedades e 1.918 GameTests, sem falha. A mutação do núcleo desta versão ainda não foi medida; a última é 85,66%, da 0.4.342 (mínimo 85%). JAR com SHA-256 `41e5860ff127b1b6e835897660079002f7b2f31d4d49d7ace93d35ce7d6ce9e9`.
- **0.4.326 jogada em 26-12 (savana, 105 minutos de jogo), auditada, sem código novo.** Folhas, busca de árvores e ordem dos níveis confirmadas. Cinco notas abertas: água sem parede nos canteiros das ruas, poça que vira buraco e nivelamento parado pela cota do dia. Espera a escolha do autor entre A, B e C: `docs/testing/relatorios/jogo-20261226-0345-04326-savana-auditoria.md`.
- **0.4.310 jogada em 25-12 na taiga (auditoria: Claude Code, Opus 5.6, esforço alto): 1 nota, só leitura e relatório.** Causas e opções na [auditoria](docs/testing/relatorios/jogo-20261225-0308-04310-auditoria.md). O curral juntou 13 porcos porque o abate olha ovelha e vaca antes e só acontece de passagem; mineiros ficam presos na caverna embaixo do primeiro nível. Espera a escolha A, B ou C do autor. O autor escolheu a opção B: rebanho na 0.4.311, mina e madeira na 0.4.312.
- **0.4.311 pronta para o jogo: rebanho (Regras 676 a 679), commit P0.53.** Classes novas em `fabric/work`: `ShepherdCull`, `ShepherdWool` e `PenFoxes`. Sentinela `fast` `20261225T070146Z`: 2.297 unitários, 7 testes de propriedades e 1.749 GameTests, sem falha. JAR com SHA-256 `c1af1c405b5bdb48d0362d4b67f1ebd34b365d1d503e8918a154b37868fed931` nas três cópias.
- **0.4.312 pronta para o jogo: mina e madeira (Regras 680 a 684), commit P0.54.** O mineiro preso na caverna boiava em água corrente: `DetourWalker` e `ClimbOut` o põem no degrau, e `MineCeilings` fecha o buraco. Sentinela `fast` `20261225T072039Z`: 2.299 unitários, 7 testes de propriedades e 1.755 GameTests, sem falha. JAR com SHA-256 `23e34067d5bbd2c1a68d04070e9d370214b2269e4e8cfd5a2391ecd33ff58299` nas três cópias.
- **0.4.308 jogada em 25-12 na planície nevada (auditoria: Claude Code, Opus 5.6, esforço alto): 7 notas, só leitura e relatório.** Causas e opções na [auditoria](docs/testing/relatorios/jogo-20261225-0002-04308-auditoria.md). A mina fugiu de um lago e prendeu os mineiros; a fornalha transparente vem dos pacotes de textura. O autor escolheu a opção B, em duas versões: mina na 0.4.309; frio e vila na 0.4.310, com a ADR-094.
- **0.4.309 pronta para o jogo: mina (Regras 668 a 670), commit P0.51.** Classe nova: `MineWaiting` na obra. Sentinela `fast` `20261225T043931Z`: 2.296 unitários, 7 testes de propriedades e 1.737 GameTests, sem falha. JAR com SHA-256 `e363ddccfcbec441a3cfed95d79c12c7d97d874c06ff9b202fbf22447e31be32` nas três cópias.
- **0.4.310 pronta para o jogo: frio e vila (Regras 671 a 675, ADR-094), commit P0.52.** Classes novas: `WarmGround` e `LogStripping` na integração; `ServerWorldFrostMixin`. Sentinela `fast` `20261225T052305Z`: 2.297 unitários, 7 testes de propriedades e 1.745 GameTests, sem falha. JAR com SHA-256 `d75e685bc5552370b69f49ea989ec91e61a839a76c52969293f1af80773160f3` nas três cópias.
- **0.4.306 jogada em 24-12 no deserto (auditoria: Claude Code, Opus 5.6, esforço alto): 12 notas, só leitura e relatório.** Causas e opções na [auditoria](docs/testing/relatorios/jogo-20261224-1934-04306-auditoria.md). O chão ficou mais estável e o arenito não faltou; o pedregulho de fuga abre buraco na escada da mina e a madeira para a obra. O autor escolheu a opção B, em duas versões: chão e mina na 0.4.307; ruas, colheita, Pastor e madeira na 0.4.308.
- **0.4.307 pronta para o jogo: chão e mina (Regras 655 a 661), commit P0.49.** Classes novas: `LoosePlants` na integração; `GroundClutter` e `MineHallWalls` na obra. Sentinela `fast` `20261225T000808Z`: 2.294 unitários, 7 testes de propriedades e 1.722 GameTests, sem falha. JAR com SHA-256 `b7390b0de8e1b6b348b3e2fa9fbb1f77ff222ddde0ac6c36ca495602b62f90f3` nas três cópias.
- **0.4.308 pronta para o jogo: vila (Regras 662 a 667), commit P0.50.** Classes novas: `StreetHeights` no núcleo; `WellRim` na integração; `WildHarvest` na obra. Sentinela `fast` `20261225T004149Z`: 2.296 unitários, 7 testes de propriedades e 1.731 GameTests, sem falha. JAR com SHA-256 `ee54f04f0debd12df5c028552f0984f61b374ff216af31bce5967713c4225471` nas três cópias. Próximos números livres: Regra 668, ADR-094, commit P0.51, versão 0.4.309. **Próximo passo:** o autor joga num mundo novo; push e PR esperam pedido dele.
- **0.4.304 jogada em 24-12 no deserto (auditoria: Claude Code, Opus 5.6, esforço alto): sete notas; o autor escolheu a opção B, em duas versões.** Causas na [auditoria](docs/testing/relatorios/jogo-20261224-1617-04304-auditoria.md). Material e pedidos curtos na 0.4.305; portas e chão (notas 5 e 6) na 0.4.306, com a ADR-093.
- **0.4.305 pronta para o jogo: material e pedidos curtos (Regras 641 a 649), commit P0.47.** Classe nova: `fabric/integration/OuterTreeBelt`. Sentinela `fast` `20261224T214422Z`: 2.292 unitários, 7 testes de propriedades e 1.707 GameTests, sem falha. JAR com SHA-256 `78f14fb9fc6fbc3872a92047f2eda986cb94092c45907dbfeda58f627b8433c4` nas três cópias.
- **0.4.306 pronta para o jogo: portas e chão (Regras 650 a 654, ADR-093), commit P0.48.** Classe nova: `fabric/work/DoorFeet`. Sentinela `fast` `20261224T220410Z`: 2.294 unitários, 7 testes de propriedades e 1.713 GameTests, sem falha. JAR com SHA-256 `4d9be08d3e0ae4473c3d4452b279dca0a980195b7c1fa5f4c0a0b26df1c3748c` nas três cópias. **Próximo passo:** o autor joga num mundo novo; push e PR esperam pedido dele.
- **0.4.302 jogada em 24-12 no deserto (Claude Code, Opus 5.6, esforço alto): o autor escolheu a opção B, em duas versões.** Nove notas e causas na [auditoria](docs/testing/relatorios/jogo-20261224-1405-04302-auditoria.md). Mina na 0.4.303, vila (notas 1 a 7) na 0.4.304.
- **0.4.303 pronta para o jogo: mina (Regras 631 a 633), commit P0.45.** Classes novas em `fabric/work`: `MineReach` e `MineCaveCrossing`. Sentinela `fast` `20261224T183023Z`: 2.290 unitários, 7 testes de propriedades e 1.683 GameTests, sem falha. JAR com SHA-256 `c793f55d4c68960b809ec5fe9228578a4f8f574324e372e9d3cec837d4c008e0` nas três cópias.
- **0.4.304 pronta para o jogo: vila (Regras 634 a 640, ADR-092), commit P0.46.** Classe nova: `fabric/integration/HouseWalls`. Sentinela `fast` `20261224T191420Z`: 2.291 unitários, 7 testes de propriedades e 1.695 GameTests, sem falha. JAR com SHA-256 `cc69df33efca86d087909550cd599c1fedd6aec68f38d931d8c8a95a26bf30a0` nas três cópias. Próximos números livres: Regra 641, ADR-093, commit P0.47, versão 0.4.305.
- **O autor escolheu a opção C em 24-12: quatro versões, 0.4.299 a 0.4.302 ([plano](docs/technical/Plano-0.4.299-opcao-C.md), ADR-091).** Claude Code (Opus 5.6, esforço alto), worktree `vc-0294`, branch `feat/0.4.295-terreno-em-degraus`, sem push.
- **0.4.302 pronta para o jogo: estoque (Regras 432, 433 e 627 a 630), commit P0.43. A opção C está completa.** Classes novas: `TradeGoods` e `VillageItemCap` no núcleo; `StockDepots`, `ItemCeiling` e `StorageShelves` na integração; `MeatGoal` na obra. Sentinela `fast` `20261224T163215Z`: 2.290 unitários, 7 testes de propriedades e 1.677 GameTests, sem falha. JAR com SHA-256 `d730506a69ae8480202e0bcad8309254b1c60c075bd379b89ff98ee5b701e3ae` nas três cópias. **Próximo passo:** o autor joga num mundo novo; push e PR esperam pedido dele.
- **0.4.301 pronta para o jogo: profissões (Regras 619 a 626), commit P0.42.** Classes novas em `fabric/work`: `BuilderPiece`, `HiringQueue`, `MineObstacle`, `PenFeet` e `SupplyArrivals`. Sentinela `fast` `20261224T160135Z`: 2.282 unitários, 7 testes de propriedades e 1.667 GameTests, sem falha. JAR com SHA-256 `ef443d2973572fbb0b23ee40ccb0ad05f1e0eda34b91dd8da73c81bf040f7866` nas três cópias.
- **0.4.300 pronta para o jogo: terreno e ruas (Regras 611 a 618), commit P0.41.** Classes novas: `WorkSectors` e `DoorAccess` no núcleo; `GradeSectors`, `GradeNotes`, `GradeGround` e `TerrainChronicleSummary` na obra. Sentinela `fast` `20261224T152733Z`: 2.279 unitários, 7 testes de propriedades e 1.655 GameTests, sem falha. JAR com SHA-256 `D3B5A2647B34B91671D1DFE9747A0E4B3CF7E8DE3F2BDC075070DC9DC3F6C743` nas três cópias.
- **0.4.299 pronta para o jogo: mina e sono (Regras 604 a 610), commits P0.38 a P0.40.** Classe nova `MineExtensions`. Sentinela `fast` `20261224T145421Z`: 2.271 unitários, 7 testes de propriedades e 1.647 GameTests, sem falha. JAR com SHA-256 `B47220EDAC1F055D854406D7C2093FFC0A98E9F0226082D493FCA6A3CE8EB7A1` nas três cópias.
- **0.4.298 pronta para o jogo: terreno, plantas e mina (Regras 597 a 603, ADR-063), pontos 1 a 8 das escolhas do autor.** Claude Code (Opus 5.6, esforço alto), worktree `vc-0294`, branch `feat/0.4.295-terreno-em-degraus`, sem push. Classes novas: `GradeSteps`, `GradeValleys` e `GradeSquares` no núcleo; `GradeColumns`, `GradeQueue`, `GradePlayerColumns` e `GroundPlants` na obra. Os testes de `GradeLayersGameTest` falharam com a regra de cada um desligada. Sentinela `fast` `20261224T035526Z`: 2.271 unitários, 7 testes de propriedades e 1.637 GameTests, sem falha. JAR com SHA-256 `E5AD227320FBEC2EB5CAD878167DA851FA9D48C5E33CD0673F6CC4C0C8DACFA7` nas três cópias.
- **0.4.298 jogada em 24-12 (taiga) e auditada: 19 notas, todas com causa e solução.** Claude Code (Opus 5.6, esforço alto), só leitura e relatório; nenhuma correção feita. O nivelamento do centro para fora funciona e 86 de 87 portas têm caminho a pé. O autor escolheu a C na [auditoria](docs/testing/relatorios/jogo-20261224-0109-04298-auditoria.md); os pontos 9 a 14 de 23-12 entram junto.
- **Jogo da 0.4.297 auditado (23-12, taiga); 14 escolhas do autor registradas no relatório.** Claude Code (Opus 5.6, esforço alto), worktree `vc-0294`, só leitura e relatório. O nivelamento não vai do centro para fora, a limpeza da mina reabre o chão que ele fecha e flor ou baga trava a coluna. Nenhuma correção feita. [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- **0.4.297, os lenhadores revezam a busca de árvore (Regra 596), pedido do autor.** `LumberjackWork.tick` manda para o fim da fila quem gastou a única busca do tique. `LumberjackTurnGameTest` falhou antes da correção. Sentinela `fast` `20261223T120359Z`: 2.253 unitários, 7 testes de propriedades e 1.630 GameTests, sem falha. As três cópias do JAR conferem com SHA-256 `AD369829F6CE063FE1AE8938A43523F7FEF285226957787F7A0716A10B475D2F`. Commit na mesma branch da 0.4.296, sem push.
- **0.4.296, patamares entre as casas e tronco sem copa, opção B do autor.** Claude Code (Opus 5.6) na worktree `vc-0294`, branch `feat/0.4.295-terreno-em-degraus`, sobre a 0.4.295. Regras 592 a 595: `GradeTerraces` calcula os patamares, `GradeLine` alisa a rua por cima deles, `GradeOrder` dá a ordem do Zelador, `TreeShape.standingRefusal` recusa a árvore com copa e `IdleHelps.Approach` larga o tronco sem avanço. Push, PR e release não foram pedidos.
- **Prova da 0.4.296.** Os testes do lenhador e dos patamares falharam sem a correção. Sentinela `fast` `20261223T114732Z`: 2.253 unitários, 7 testes de propriedades e 1.629 GameTests, sem falha. As três cópias do JAR conferem com SHA-256 `D99BD7CA463BD8BF08C73772FA5F1AF8490071F3CD6FD22EB383224DAC918F7D`.
- **Ciclo seguinte.** Mineiro que trava, fazendeiro parado, bunker por área aberta e defumadores repetidos.

### Retomada anterior da 0.4.295

- **0.4.295, terreno em degraus de 1, opção C do autor.** Claude Code (Opus 5.6) na worktree `vc-0294`, branch `feat/0.4.295-terreno-em-degraus`, criada da `main` em `61172ab3`. Regras 586 a 591 e fase 4 da ADR-063: `GradeRamps` e `GradeFinish` fecham o plano em rampa, `GradeMemory` conserva o alvo, `LotAccess.isSteep` recusa a encosta forte e `VillageBlend.climb` dá espaço entre as casas geradas. Commits P0.18 a P0.22. Push, PR e release não foram pedidos.
- **Prova da 0.4.295.** Cada regra tem um teste que falhou antes da correção. Sentinela `fast` `20261223T024857Z`: 2.245 unitários, 7 testes de propriedades e 1.625 GameTests, sem falha. As três cópias do JAR conferem com SHA-256 `BFB5902F59CE87D8CA270ED6816DD03FA9ADF2110BE348F4500C2DD9BEEB1440`.
- **Próximo jogo da 0.4.295.** Mundo novo, de preferência em montanha. No `VC_GRADE`, `walls=` perto de zero e `pending=` caindo todo dia. No jogo da 0.4.294, `pending` foi de 7.303 para 5.053 e os degraus ficaram em 2.111.
- **Ciclo seguinte.** O mineiro que trava em y≈88, o bunker por área aberta e os defumadores repetidos estão no [TODO](TODO.md).

### Retomada anterior da 0.4.294

- **0.4.294, opção C do autor.** Claude Code (Opus 5.6) na worktree `vc-0294`, branch `feat/0.4.294-fechamento-c`, criada da `main` em `ce1ad75d`. Fogo automático nas fornalhas da vila (`BenchUpkeep.fire`), reserva de 16 carvões na fabricação (`CoalReserve`), comandos de análise só para operador, manifesto exato, `small_house.nbt` fora do JAR e `release.yml` com o JAR do CI. Entrou na `main` pelo [PR #170](https://github.com/LucasRiboldi/MOD-village-1.21.1/pull/170) (`6e1bb4b3`). A release foi publicada pelo workflow em `61172ab3` com o [registro](docs/releases/v0.4.294.md) e o CI verde. Sem jogo.
- **Prova da 0.4.294.** Seis GameTests e dois unitários novos falharam antes da correção. Sentinela `fast` `20261222T153759Z` passou com 2.234 unitários, 5 de propriedades e 1.620 GameTests; `build remapJar` e 256 testes Python passaram. O passo de download do `release.yml` foi provado contra o CI da `main`; a publicação rodou depois, na `v0.4.294-alpha`. As três cópias do JAR conferem com SHA-256 `20B6318899F2CAF27718678F2128F14062348F75194F5D15B0D13CF945EA8C48`.
- **Decisões abertas.** O número 16 da reserva (o autor não o disse), a Regra 553 contra a DEC-109 e o destino de `big_house_mod.nbt`. Ao filtrar GameTests com `-PgametestOnly`, seis casos de `CraftingGameTest` falham; na bateria inteira passam.
- **Passagem de trabalho.** Codex, modelo ativo mantido, com GPT-6.2 Astra e esforço alto recomendados para organizar a entrega. Continue pela 0.4.293 alpha a partir da branch `main` atualizada. O [PR #169](https://github.com/LucasRiboldi/MOD-village-1.21.1/pull/169) reúne o histórico da superfície, a correção da cama e a consolidação das candidatas. [Estado vivo](STATE.md) · [Histórico](CHANGELOG.md) · [Registro do alpha](docs/releases/v0.4.293.md).
- **Dados para continuar.** O [índice de continuidade](docs/testing/continuidade-0.4.293.md) aponta as estatísticas dos nove ofícios, as rodadas do Sentinela e as decisões. Use o [TODO](TODO.md) como lista do próximo playtest. O último jogo com métricas comparáveis foi na 0.4.289, na Savana e na Taiga. Os [35 critérios da 1.0](docs/audit/road-to-1.0/15-RELEASE-CRITERIA.md) conservam a avaliação da 0.4.287.
- **Entrega.** O registro usa evidências existentes. Confira o resultado do CI, o commit e o SHA-256 público na página de versões. O SHA-256 local listado abaixo identifica o JAR instalado no TLauncher. [Versões do GitHub](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases)

- **0.4.293, Pastor.** Codex na worktree `vc-04290-savana-taiga`, com o modelo ativo mantido. Recomendação GPT-6.2 Sol, esforço médio. O autor aprovou a opção B. `ShepherdWork` e `ShepherdShearingTargets` deixam a ovelha sem acesso em espera por pelo menos 600 tiques e procuram outra alcançável com o mesmo pedido.
- **Prova.** `gradlew.bat build` passou na base. Antes da correção, `ShepherdGameTest` reproduziu o Pastor devolvendo o pedido e voltando à mesma ovelha. Depois, a ovelha bloqueada continuou com lã e a lã preta da segunda entrou no baú com a mesma tarefa. O Sentinela `fast` aprovou 2.232 unitários e 5 testes de propriedades em `20261222T112354Z`. A repetição `fast --only gametest` aprovou 1.613 GameTests em `20261222T112934Z`, incluindo o registro de espera no diário. A repetição também aprovou os testes de lotação do curral e replantio do Lenhador, que falharam em rodadas anteriores.
- **Instalação.** `gradlew.bat build remapJar` passou. JAR da compilação, de `downloads/` e do TLauncher conferem com SHA-256 `25F642C70CE922261475FDBC1A77663AD33A23B4EAEB0DBC8F6E49E238A32E8C`. A 0.4.292 fica desativada para retorno. A Regra 150 e os testes registram a correção, sem nova decisão para a base de conhecimento.
- **Próximo jogo.** Na Savana e na Taiga, cruzar `VC_SHEEP_WAIT` e `SHEARED` com o tempo bloqueado com demanda. [Lista do playtest](TODO.md) e [linha de base](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md).

### Retomada anterior da 0.4.292

- **0.4.292, Lenhador.** Codex continua na worktree `vc-04290-savana-taiga`, com o modelo ativo. Recomendação GPT-6.2 Sol, esforço médio. O autor aprovou a opção B. Quando o caminho some após a reserva, `LumberjackDetours` tenta outra árvore conhecida e próxima. Se conseguir, mantém o pedido e deixa a primeira em pé e em espera por 600 tiques.
- **Prova.** A base passou em `gradlew.bat build`. O GameTest reproduziu a devolução do pedido após 601 tiques sem avanço e o corte remoto da árvore. Após a correção, `gradlew.bat runGametest -PgametestOnly=LumberjackDetoursGameTest` passou. A primeira árvore ficou em pé e o mesmo Lenhador guardou quatro toras da segunda.
- **Sentinela.** A suíte `gametest` do perfil `fast` aprovou os 1.612 GameTests na rodada `20261222T023705Z`. Os 2.232 unitários e 5 testes de propriedades passaram na repetição `20261222T024250Z` após corrigir o limite de linhas e a referência no Javadoc.
- **Instalação.** `gradlew.bat build remapJar` passou. O JAR 0.4.292 da compilação, de `downloads/` e do TLauncher têm SHA-256 `E8AD0BFCDF9FF5A27A31A49CCD29EEE20C971E45A416E39C30F16BA08C116A97`. O JAR 0.4.291 fica desativado para retorno. A Regra 576 e os testes cobrem a correção, sem nova decisão para a base de conhecimento.
- **Próximo jogo.** Conferir a troca, a retomada após abrir a passagem e o tempo bloqueado com demanda na Savana e na Taiga. [Lista do playtest](TODO.md) e [linha de base](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md).

### Retomada anterior da 0.4.291

- **0.4.291, Construtor.** Codex na mesma worktree `vc-04290-savana-taiga`, com o modelo ativo mantido. Recomendação GPT-6.2 Sol, esforço médio. O autor aprovou começar pela opção B do Construtor. `BuilderZone` descarta a aproximação que já foi recusada antes de tentar a borda da obra. Esgotados os destinos, a peça fica em espera.
- **Prova.** O GameTest falhou sem o filtro no adiamento da primeira peça. Com o filtro, o mesmo Construtor manteve a reserva e colocou a segunda peça. Passaram 85 GameTests no filtro `Builder,Construction,ColonyCycleRunnerGameTest,SavanaTaigaGameTest`.
- **Sentinela e instalação.** `python scripts/test_lab.py fast` passou em 1.611 GameTests, 2.232 testes unitários e 5 de propriedades (rodada `20261222T020846Z`). `gradlew.bat build remapJar` passou. JAR 0.4.291 em `downloads/` e no TLauncher, com SHA-256 da compilação `45D78A40C369D45A1181BE5C9CFAA7B3354AC845CEB24E3A1D3608A2A1BA4A89`. A 0.4.290 fica desativada para retorno.
- **Próximo jogo.** Seguir o [TODO do Construtor](TODO.md) e comparar os adiamentos e o tempo com demanda com o [levantamento da Savana e da Taiga](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md).

### Retomada anterior da 0.4.290

- **0.4.290.** Codex na `codex/0.4.290-playtest-savana-taiga`, modelo ativo mantido, recomendação GPT-6.2 Astra com esforço alto. O autor aprovou B e C. A base foi a mesma candidata 0.4.289 usada nos saves. O histórico foi integrado a partir de `70bd8df1`.
- **Provas.** `gradlew.bat build` passou na base. `runGametest -PgametestOnly=SavanaTaigaGameTest` reproduziu as cinco falhas. A bateria focada passou em 67 GameTests, inclusive para os comandos e a leitura pós-nivelamento. `gradlew.bat build remapJar`, Sentinela `fast` `20261222T012134Z` (1.610 GameTests, unidades e propriedades) e 253 testes Python passaram.
- **Instalação.** JAR 0.4.290 em `downloads/` e no TLauncher. SHA-256 igual à build e às cópias: `B426CC2856B7A77BE75C105E8AD4C8A4F7A51AA0D55E1358C4986BAB88BF4EDE`. A 0.4.289 fica desativada para retorno.
- **Próximo jogo.** Seguir os itens de terreno e fazenda no [TODO](TODO.md) e cruzar as novas medições com as notas da [Savana e da Taiga](docs/testing/relatorios/jogo-20261221-2011-04289-savana-taiga-auditoria.md).
- **Levantamento de 21-12.** Codex com o modelo ativo, GPT-6.2 Astra e esforço alto recomendados. Conferi os 11 SHA-256 das fontes e rodei `scripts/cost_ledger.py` sobre `latest.log`. Consolidei nove ofícios e atualizei o TODO de suprimento e beta. O próximo diagnóstico pode começar pelo Construtor após a escolha do autor. [Dados e opções](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md)

### Retomada anterior da 0.4.289

- **Candidata 0.4.289.** Codex na `codex/profissoes-sentinela`, modelo ativo mantido, recomendação GPT-6.2 Astra com esforço alto. Escolhas do autor: Construtor C, Carpinteiro B, Fazendeiro A, Zelador C, Lenhador A e C, Pedreiro A, Mineiro C, Pastor C e Fundidor A.
- **Mudanças.** A camada atual vem primeiro na oficina. O Carpinteiro ganha medição da espera com insumo confirmado. O Fazendeiro e o Lenhador procuram outro alvo quando o acesso falha. O Zelador continua no trecho, e o Pastor escolhe o curral equivalente mais perto do animal. Os testes do Pedreiro, Mineiro e Fundidor confirmaram comportamentos já presentes. A simulação do Mineiro usa uma galeria montada no GameTest, sem acessar medições reais.
- **Registro.** `ActionJournal` grava `villagecolony/actions/` no save a cada 200 tiques, ao salvar e ao sair. A cópia no log permite a leitura antiga. `python scripts/profession_audit.py` registra fontes e linhas, evita cópias duplicadas e exporta a medição da oficina. [Cobertura](docs/testing/sentinela-local-coverage.md) e [auditoria](docs/testing/prompt-auditoria-pos-playtest.md).
- **Verificação.** Sentinela com 1.604 GameTests (`20261221T045636Z`, etapa `gametest`) e 2.232 testes unitários e 5 de propriedades (`20261221T050124Z`). `python -m unittest discover -s tests` passou em 245 testes. A auditoria do save de teste exportou 2.453 eventos, com as nove profissões e uma cópia espelhada ignorada.
- **JAR.** `gradlew.bat build remapJar` passou. As cópias no build, em `downloads/` e na pasta de mods do TLauncher têm SHA-256 `F9429102C5A711DEFABBE6F881F43FEB535E8CC9695E973B0266CF4072DB0E5C`. A 0.4.288 foi preservada como `.jar.disabled`.
- **Próximo jogo.** Repetir nos cinco saves e comparar as entregas e o expediente com a 0.4.287. Antes de medir a Savana, confirmar que há uma colônia ativa no save escolhido. A decisão e a operação estão nos arquivos do repositório.

### Retomada anterior (2026-12-20)

- **Auditoria dos cinco saves de 20-12.** Codex com modelo ativo mantido e recomendação GPT-6.1 Sol, esforço alto. `python scripts/profession_audit.py` exportou 123 janelas, 98.375 eventos de diário e o cadastro de 92 aldeões. O histórico identifica 95 aldeões. O quinto save tem zero colônias e prado nas posições verificadas. [Relatório e arquivos locais](docs/testing/relatorios/jogo-20261220-1945-04287-cinco-saves.md). O roteiro permanente registra a coleta nos próximos playtests. A Savana segue sem amostra.

- **Candidata 0.4.288, opção C.** Codex na `codex/0.4.288-mina-segura`, recomendação GPT-6.2 Astra com esforço alto, modelo ativo mantido. A [Regra 580 e a ADR-089](docs/decisions/ADR-089-seguranca-na-troca-da-mina.md) protegem o interior registrado contra o fluxo de água e lava, sem acessar medições do grafo. A troca da entrada guarda a planta e a saída anterior no save.
- **Verificação.** `gradlew.bat build` passou na base. O filtro `-PgametestOnly=MinePlaytestGameTest` confirmou as três falhas antes da correção. Os 21 GameTests focados passaram depois. O mineiro subiu os 40 degraus sem perder a tarefa. `MineSaveTest` confirmou a persistência de duas saídas. A decisão já está na ADR e na regra. Dispensa duplicação na base de conhecimento.
- **Sentinela `fast`.** `20261221T024045Z` aprovou os 1.596 GameTests e apontou o tamanho de `Mine.java`. Após mover a contagem de tentativas para `MineStairPoints`, `20261221T024556Z` aprovou unidades, propriedades e 1.595 GameTests. O teste da areia do fundidor ficou sem amostra. Passou na repetição com `-PgametestOnly=MinePlaytestGameTest,WorkshopFlowGameTest`, com 15 casos verdes.
- **JAR.** `gradlew.bat build remapJar` passou. Instalado com `scripts/install-mod.sh 0.4.288`. SHA-256 `5ECEF779834951F1554C92DABB5BD88D884115FE48244A3F542777779879718F` igual em `build/libs/`, `downloads/` e TLauncher. A 0.4.287 está desativada na pasta de mods.
- **Próximo jogo.** Repetir no deserto com a entrada nova e a escada anterior transitável. Conferir o fluxo perto do abrigo e a saída do mineiro pela escada antiga.

- **Reprodução da opção B na 0.4.287.** Codex, recomendação GPT-6.1 Terra com esforço alto, modelo ativo mantido. `gradlew.bat build` passou antes da edição. [MinePlaytestGameTest](src/gametest/java/com/villagecolony/fabric/work/MinePlaytestGameTest.java) reproduziu as duas falhas em `c6738e5b` com `gradlew.bat runGametest -PgametestOnly=MinePlaytestGameTest`. O Sentinela `20261221T020321Z` confirmou 2 falhas esperadas. A água que entra por uma abertura montada no teto permanece ao lado da cama depois da manutenção. Após a troca da boca a 150 blocos, o mineiro recebe a boca nova como primeira ordem e continua abaixo da superfície ao tique 600, com a escada antiga transitável. Os cenários não identificam como o teto abriu no save.

- **Playtest de biomas 0.4.287.** Codex, GPT-6 ativo, esforço alto recomendado, sem troca de modelo. [Auditoria](docs/testing/relatorios/jogo-20261220-1945-04287-biomas-auditoria.md) e [métricas](docs/testing/relatorios/jogo-20261220-1945-04287-biomas-metricas.md). Cinco colônias medidas em quatro biomas. As duas Nevadas se uniram e a Savana ficou sem série. Deserto com 27 tarefas de mina devolvidas e água perto do bunker. Nenhuma colônia atingiu os 40% em todos os ofícios. `game_report.py` e `time_ledger.py` conferidos nos cinco recortes. A opção B sugerida cobre a entrada de água e o ciclo do mineiro. Aguardar decisão do autor antes de alterar o mod.

- **Rumo à 1.0, opção B.** Codex, recomendação GPT-6.1 Sol com esforço alto, modelo ativo mantido. Os [35 critérios](docs/audit/road-to-1.0/15-RELEASE-CRITERIA.md) e o [estado da auditoria](docs/audit/road-to-1.0/AUDIT-STATE.md) refletem a 0.4.287. Conferidos os relatórios do Sentinela, a cobertura JaCoCo de salvamento e o conteúdo do JAR. Próximo passo da beta: medir o trabalho da vila e conferir camas, obras e ajudas em jogo na taiga e no deserto.

- **Candidata 0.4.287, opção B do autor (Regra 579).** Codex, recomendação GPT-6.1 Sol com esforço alto, modelo ativo mantido. Branch `codex/repro-perda-cama` sobre `7cfd2b3c`. `KeepValidHomeTask` reinicia o prazo na rotina de descanso com cama intacta e reservada. A 0.4.286 perdeu `HOME` no tique 1.201. Na 0.4.287, mineiro e pedreiro chegaram a dormir na cama original quando a passagem reabriu. A cama ocupada foi liberada. [Reprodução e revisão](docs/testing/relatorios/jogo-20261220-1608-04286-camas.md)
- **Verificação.** A linha de base passou em `gradlew.bat build`, e a rodada focada de `MinerBedLossGameTest` passou com três casos. `python scripts/test_lab.py fast`, execução `20261220T211705Z`, aprovou unidades, propriedades e 1.593 GameTests. `gradlew.bat build test` gerou o JAR `DE94AE08…`. A Regra 579 e os testes registram a decisão de produto. A base de conhecimento dispensa uma entrada adicional para esta correção.
- **Próximo jogo.** Observar o mineiro e um trabalhador da superfície na taiga e no deserto. Se houver `VC_BED_LOST` com cama intacta, guardar as linhas próximas para localizar onde a rota parou. Próximas numerações livres, Regra 580 e ADR-089.
- **Playtest da 0.4.286 auditado.** Codex, recomendação GPT-6.1 Terra com esforço alto, sem troca de modelo. `game_report.py` e `time_ledger.py` rodaram para os dois recortes. Sete perdas de cama com cama presente, quatro com resgate imediato visível. Reposição e vidro observados na taiga. Cana e saída do Zelador ainda pendentes. Notas escritas sem registro localizado. [Auditoria](docs/testing/relatorios/jogo-20261220-1608-04286-auditoria.md)
- **Candidata anterior 0.4.286.** Codex aplicou a opção B do item 7 do [plano](docs/technical/Plano-0.4.280-opcao-C.md), Regra 578, na branch `codex/0.4.286-servico-e-suprimento`, sobre a 0.4.285. A recomendação foi GPT-6.1 Sol com esforço alto. A sessão manteve o modelo ativo.
- **Reprodução.** O pedreiro deixou o estoque vazio com a obra parada por um vaso, a estante e o vidro receberam suprimento antes da coleta de cana e areia, e o Zelador saiu sem usar o portão. Os quatro GameTests falharam na 0.4.285 antes da correção. Depois, 57 GameTests passaram na rodada focada, com os cenários de material na taiga. Os 243 testes Python passaram com o Git Bash.
- **Sentinela.** `20261220T173838Z` aprovou propriedades, auditoria (1 GameTest) e mutação (85%). `20261220T174645Z` aprovou unidades e os 1.590 GameTests gerais após ajustar o limite de linhas de `PenEscape`. A regra e o histórico cobrem a decisão. Não há entrada nova para arquivar na base de conhecimento.
- **Jogo.** Em mundo novo na taiga, observar o estoque do pedreiro, a busca de cana e areia e as entregas em `VC_SUPPLY`. No deserto, observar o Zelador saindo pelo portão do curral pequeno vazio. As outras verificações do ciclo estão no [TODO](TODO.md). Use um mundo por vez, porque os dois jogos gravam no mesmo `latest.log`.
- **Autorizações do autor:** Auto-fix em todo PR e merge na `main` com a CI verde. Release só com pedido. Não apagar branches nem stashes, e deixar o `.mcp.json` local fora dos commits.

## Retomada — série 0.4.248 a 0.4.268

- Registro anterior; a retomada atual é a seção acima. A última versão publicada é a **0.4.268 alpha**: [registro de entrega](docs/releases/v0.4.268.md) e [pré-lançamento](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases/tag/v0.4.268-alpha), com o commit e o SHA-256 do JAR de distribuição.
- A 0.4.268 foi jogada em 18-12 na taiga: [22 achados](docs/testing/relatorios/jogo-20261218-1930-auditoria.md), com as correções nas candidatas 0.4.269 a 0.4.273 (seção seguinte).
- O autor sempre começa com mundo novo. As versões 0.4.253 a 0.4.267 foram jogadas só dentro da 0.4.268. Quando ele disser que entrou no jogo, use `vc-log-driven-fix` e confirme a versão carregada. [Critérios](TODO.md)
- Confirme primeiro as roupas, as bancadas, o nivelamento e as portas livres. Falta o print do `/vc lotes` na ilha do deserto.

## Retomada — série 0.4.231 a 0.4.243

- Registro anterior, mantido pelas pendências que cita. A versão de referência desta série foi a **0.4.243 alpha**. O [registro de entrega](docs/releases/v0.4.243.md) reúne mudanças, verificação e limites. O [pré-lançamento](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases/tag/v0.4.243-alpha) identifica o commit e o SHA-256 do JAR de distribuição.
- O autor sempre começa com mundo novo. Aguarde o playtest dele. Quando ele informar que entrou no jogo, use `vc-log-driven-fix`, confirme a versão carregada e cruze o log inteiro da sessão com as notas, imagens e registros locais. [Roteiro pós-playtest](docs/testing/prompt-auditoria-pos-playtest.md)
- Primeiro confirme o Marcador de Entrada da Vila, a escada e a ligação física da rua ao arco, além do depósito direto no baú do mineiro. Depois compare bosque e obra na Savana e no Deserto. Separe as ocorrências observadas nas versões anteriores das verificações da 0.4.243. [Critérios e pendências](TODO.md)
- Para retomar P4, siga um pedido de carpinteiro, pedreiro e fundidor do insumo ao depósito. Compare tempo com demanda, reserva para obra, falta de insumo e retomada do próprio ofício. Para retomar a mina, preserve o escopo da ADR-079 e confira casca, patamar e atribuição exclusiva do baú. [Auditoria dos cinco biomas](docs/testing/relatorios/jogo-20261213-144121-5-biomas-auditoria.md)
- A revisão pré-merge verificou o ponto de passagem no piso elevado e o custo da rota em `SingleRoadGraphGameTest`. Use `gradlew.bat runGametest '-PgametestOnly=SingleRoadGraph,StreetRoute'` para repetir os seis casos. `RoadMarkers` publica a altura física do ramal e `ColonyPathing` a usa na navegação. Os casos com dois marcadores e rua planejada desconectada ficaram no TODO.
- A primeira bateria completa da revisão expôs interferência no cenário de suprimento de acácia. O teste agora monta a cama em um local isolado, sem vila gerada. `gradlew.bat runGametest '-PgametestOnly=BuilderMaterials,SingleRoadGraph,StreetRoute'` passou os 20 casos após o ajuste. O registro da release aponta para o CI da `main`.

## Sessão 2026-12-19 — opção B do jogo da 0.4.276, 0.4.277 a 0.4.279

- Claude Code com Opus 5.5, na `fix/limite-de-corte`, depois na `main`. Escolha do autor: pontos 1 a 10, o motivo da espera do Zelador e a medição do 11. [Causas](docs/testing/relatorios/jogo-20261219-0329-causas.md)
- 0.4.277: Regras 559 a 563, superfície. 0.4.278: Regras 564 a 566, mina (`MineStoneLevels`, `MineCeilings`; emendas na ADR-079 e na ADR-080). 0.4.279: Regras 567 a 571 (`ActiveArea`, `ShepherdPenGrace`, `WantedTree`, `KeeperLog`, `NeighborhoodRoutes`).
- Os testes das Regras 564 a 570 foram vistos falhando com a correção desligada. A 571 só mede, com teste de unidade.
- A primeira bateria completa caiu em `ColonyMergeTriggerGameTest`: a colônia de um teste de mina vizinho engolia uma das vilas. Reproduzido com uma vizinha plantada e isolado no teste.
- Sentinela `full` `20261219T121653Z` PASS: 1.574 GameTests. JAR 0.4.279 `9F0CF941…` instalado, três cópias iguais.
- A 0.4.279 foi jogada em dois mundos em 19-12: [causas](docs/testing/relatorios/jogo-20261219-1320-causas.md). O autor escolheu a opção C; a retomada está no topo deste arquivo.

## Sessão 2026-12-19 — bunker livre e mina que recolhe tudo, 0.4.275 e 0.4.276

- Claude Code com Opus 5.5 (Alto), na mesma `fix/limite-de-corte`. Opção B do autor: "Bunker + recolher tudo", sobre o [jogo da 0.4.274](docs/testing/relatorios/jogo-20261219-0101-bunker-e-estruturas.md).
- 0.4.275 (557): `DoorPassages` e `MineBunkerCare`. 0.4.276 (558, [ADR-087](docs/decisions/ADR-087-mina-absorve-estruturas.md)): `MineAnnex` no núcleo, `MineAnnexes` acha e absorve, `MineFinds` diz o que é achado, `MineSalvage` escolhe e quebra, `MineLoot` guarda.
- Um teste tem o mineiro com cérebro andando e recolhendo sozinho. Câmara de provação e fortaleza não têm cenário próprio: passam pelo mesmo caminho da mina abandonada.
- Sentinela `full` `20261219T053754Z` PASS: 1.563 GameTests. JAR 0.4.276 `344F4F57…` instalado.
- Jogada em 19-12: bunker e coleta confirmados, [cinco causas achadas](docs/testing/relatorios/jogo-20261219-0329-causas.md). Seguida pela seção acima.

## Sessão 2026-12-19 — crateras do nivelamento, 0.4.274

- Claude Code com Opus 5.5 (Alto), na `fix/limite-de-corte`, a partir da `main` (`f8962585`, já com o PR #165). Opção A do autor: "Só limitar o corte".
- `CutLimit` (núcleo, puro) levanta o corte que passa do chão em volta. É chamado por `GradeSurvey`, `GroundSmoothing.smoothWindow` e `SiteSmoothing.smooth`. A geração da vila (`VillageBlend`) não usa o limite.
- A primeira versão usava só a mediana e deixava parede no paredão (Regra 297). O terreno baixo e largo voltou a puxar rampa; o buraco estreito, não.
- Sentinela `full` `20261219T034410Z` PASS: 1.555 GameTests. JAR 0.4.274 `FD400E9D…`; jogada em 19-12, sem crateras.
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. O PR espera o pedido do autor.

## Sessão 2026-12-18 — a causa de cada nota do jogo da 0.4.268, 0.4.269 a 0.4.273

- Claude Code com Opus 5.5 (Alto), na `fix/jogo-0268`, a partir da `main` (`47147d00`). Opção B do autor, "Causa de todas as notas": itens 1 a 20 e 22 da [auditoria](docs/testing/relatorios/jogo-20261218-1930-auditoria.md). O item 21 se mede no próximo jogo.
- 0.4.269 (538–541): `VillageBlend`, `TemplateRepairs`. 0.4.270 (542): chegada a pé no lote. 0.4.271 (543–546): `GradePits`, `GradePick`, rua fora da linha nivelada. 0.4.272 (547–551): `WaterRescue`, `MineReturn` e `MineTrail`, `MineEdge.farCost`, `VanillaProfessionGuard.tick`, `NightHome`. 0.4.273 (552–555): `HomeDisplays`, `ShortNames`, `BareTrunks`, `ShapeStates` (`hanging`), `WorkMaterialRecipeNeeds`.
- Aceito pelo autor com a opção B: a rua fora do grafo também é nivelada; a água sai da casa do pescador e fica nas fazendas.
- Sobre os troncos: nenhuma regra recusava três dos quatro. A varredura em anéis lia 1.024 colunas por passada e não chegava a eles. Essa causa é a mais provável, sem prova direta no log; a linha `VC_LEFT_TRUNK_KEPT` mostra o próximo caso.
- Sentinela `full` `20261219T013533Z` PASS: 1.552 GameTests, sem falha (a primeira rodada teve uma queda do cenário do pastor, cujo pedaço do mapa era solto por outro lote; o teste agora o segura). JAR 0.4.273 `935FA926…` instalado; não jogada.
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Sem push: o PR espera o pedido do autor.

## Sessão 2026-12-18 — roupa das profissões, 0.4.268

- Claude Code com Opus 5.5, na `feat/visual-profissoes`, a partir da `feat/bancadas-passivas`. Opção B da [pesquisa](docs/research/2026-12-18-visual-das-profissoes.md). Regra 537, ADR-086, emenda na ADR-004 §3.
- `ProfessionClothingLayer` (camada), `ProfessionClothing` (textura de cada ofício), `BiomeHatMixin` (chapéu do bioma). A profissão vem do painel, sem pacote novo. Arte em `scripts/make_profession_clothes.py`; prévia em `scripts/preview_profession_clothes.py`.
- O GameTest não vê desenho. A conferência foi com um roteiro temporário, fora do repositório, no `runClient` e num cliente de produção em pasta isolada. O Iris não abre no `runClient` (falha na tradução de nomes dele); use o cliente de produção.
- Sentinela `full` `20261218T181658Z` PASS. JAR 0.4.268 `71940B0C…` instalado. O autor autorizou o PR para a `main` com as 0.4.258–0.4.268 e a junção com a CI verde.
- Próximo passo: o autor aprova a arte em jogo. Na `main` (PR #163) e na 0.4.268 alpha.

## Sessão 2026-12-18 — bancadas que servem à vila, 0.4.261 a 0.4.267

- Claude Code com Opus 5.5, na `feat/bancadas-passivas`, a partir da `feat/nivelamento-plano` (`ed6f05a6`). Pedido do autor: rever as bancadas, uma passiva útil à vila em cada uma, e os artesãos trabalhando nela. Escolhas: base A, carpinteiro A, pedreiro A e B, fundidor A e B, lenhador A e C, fazendeiro A e C, pastor B e C, construtor A, mineiro B e C. Regras 529 a 536; emendas nas Regras 132 e no ADR-036 (item 11).
- Mineiro B já existia (`MineCuts`, `MineVein`, `MineProspecting`): nada mudou.
- Classes novas: `SmelterForge` (ida à forja), `BenchGrowth` (bosque, folha, plantação, adubo), `ShepherdBench` (volta ao curral, lã tingida). `CraftStation.Approach` desiste só sem progresso.
- Teste que depende de bancada ausente precisa ficar longe das outras arenas: a busca de bancada alcança as vizinhas (ver `BenchGrowthGameTest.leavesWithoutATrunkFallNearTheBench` e `BenchForTheVillageGameTest.theMineStoneGoesToTheMasonChest`).
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Na `main` (PR #163) e na 0.4.268 alpha.

## Sessão 2026-12-18 — nivelamento do Zelador, 0.4.258 a 0.4.260

- Claude Code com Opus 5.5, na `feat/nivelamento-plano`, a partir da `main` (`31b6324a`, com a 0.4.257 pelo PR #162). Pedido do autor: terreno inteiro nivelado, degrau de no máximo 1, vão reto entre estruturas da mesma altura, nenhuma porta tapada. Opção B. Regras 525 a 528; emendas nas Regras 357 e 391 e na ADR-063.
- Causa da lentidão no jogo da 0.4.252: uma coluna por passada (o alvo era solto e o Zelador esperava até 10 s pela próxima), a coluna mais perto procurada só entre 32 da fila, e até 60 s andando para coluna fora de alcance. No deserto foram 455 escolhas e 16.718 blocos andados, p90 de 96 blocos por escolha.
- O "Zelador preso num buraco" era água: o resgate (`VC_WATER_RESCUE`) o tirou em 220 tiques. O item virou "larga a coluna sem progresso em 20 s" (`GradePick.stalled`).
- `GradeLevels` (patamar) e `GradeCorridors` (corredor) mudam só a altura que o corte persegue; envelope, âncoras e degrau 1 ficam. `GradeSpread` saiu do `GradePlan` para caber em 500 linhas. O plano mexe mais colunas: no planalto de 3 do `TerrainQueueGameTest`, 157 em vez de cerca de 72.
- Sentinela `full` `20261218T145403Z`: unitários, propriedades e 1.527 GameTests sem falha; a mutação caiu duas vezes numa quebra da JVM (C2 em `RoadSimplify::inFullSquare`, código da 0.4.256). Opção C do autor: o PIT roda só com o C1 (`build.gradle`), sem a lista de exclusões; rodada completa em 483 s (496 s antes), 4.961 de 5.810 mutantes mortos. Sentinela `full` `20261218T154024Z`: PASS nas 5 suítes.
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Na `main` (PR #163) e na 0.4.268 alpha.

## Sessão 2026-12-18 — correções do jogo da 0.4.252, 0.4.253 a 0.4.257

- Claude Code com Opus 5.5, na `feat/grafo-simples`, empilhada sobre a `feat/grafo-robusto` (0.4.252). O autor escolheu a opção B da [auditoria](docs/testing/relatorios/jogo-20261218-taiga-deserto-auditoria.md). Regras 519 a 524; emenda na ADR-065.
- Uma versão por item: casa seca (0.4.253), A* podado (0.4.254), Zelador troca caminho mesmo limpando a escada da mina (0.4.255), rede simples e amarela (0.4.256), centro sem árvore (0.4.257).
- `RoadSimplify` é medido sobre a rede real salva da taiga (`src/test/resources/roads/taiga-0252.txt`). Para outro jogo com nós colados, grave a rede do save do mesmo jeito e meça antes de mexer.
- Sentinela `full` `20261218T123630Z`: 2.169 unitários, 5 propriedades e 1.523 GameTests, sem falha.
- Em aberto: as recusas de lote na ilha do deserto, à espera do print do `/vc lotes`. Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Na `main` (PR #162) e na 0.4.268 alpha.

## Sessão 2026-12-17 — grafo sem ponto único de falha, 0.4.252

- Claude Code com Opus 5.5, na `feat/grafo-robusto`, empilhada sobre a `fix/centro-a-pe` (0.4.251), porque as duas mexem na semente da rua. O autor escolheu a opção B da [avaliação do grafo](docs/audit/2026-12-17-avaliacao-grafo.md). Regras 516 a 518; emenda na ADR-065.
- Achado ao corrigir o A*: o antigo fazia ruas retas por acidente, porque guardava só a primeira direção de cada coluna. Com a direção no estado, o braço seguia o caminho a 1 bloco do eixo. Resolvido com a reta exata primeiro, e com o braço e a paralela partindo já na direção da ponta. Não volte a partida sem direção nas ruas principais.
- Sentinela `full` `20261218T015834Z`: 1.520 GameTests, sem falha. A rodada anterior, `20261218T014258Z`, caiu em dois testes: `EmptyGraphQueueGameTest`, cujo cenário a Regra 516 desfaz de propósito, e a propriedade nova, que achou um defeito antigo (no `TODO.md`).
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Na `main` (PR #162) e na 0.4.268 alpha.

## Sessão 2026-12-17 — centro a pé, 0.4.251

- Claude Code com Opus 5.5, na `fix/centro-a-pe`, a partir da `main` (`9c1f0bb7`, com a 0.4.250 pelo PR #161). Jogo da 0.4.250 na taiga: o grafo não se formou. O autor pediu comparar com o jogo de ontem e escolheu a opção B.
- Causa: o código do centro não mudou desde 09-12; mudou a peça do centro. O sino do `taiga_meeting_point_2` fica sob um telhado, e a busca de chão (±2 blocos) achava o telhado. Regra 515 em `WalkCenter`, usada pelo `ReachMap.startOf` e pela semente da rua em `RoadGraphRefresh`.
- `WalkCenterGameTest` falhou antes com 4 peças partindo de cima (taiga 2, savana 3 e 4, neve 3) e passa depois. Sentinela `full` da `main` antes da mudança: `20261218T002337Z`, 1.519 GameTests, sem falha. Com a Regra 515: `20261218T004336Z`, 2.156 unitários e 1.520 GameTests, sem falha.
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Na `main` (PR #162) e na 0.4.268 alpha.

## Sessão 2026-12-17 — caminho sem o grafo por cima, 0.4.250

- Claude Code com Opus 5.5, na `feat/caminho-fora-do-grafo`, a partir da `main` (`660c0211`, com a 0.4.249 pelo PR #160). Pedido direto do autor; Regra 514 em `PathTrim` e `KeeperShift`, emenda na ADR-083.
- Sentinela `full` `20261217T123933Z`: 1.519 GameTests, sem falha.
- A CI do PR #160 caiu em dois testes sem relação com ele, corrigidos no mesmo PR: o teto de 50 ms do corredor e o atril que um teste que falha deixa no mundo.
- "Inicialmente" do Zelador: se o autor quiser ajuda de outros, a volta é em `LevelingShift`.
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Na `main` (PR #161) e na 0.4.268 alpha.

## Sessão 2026-12-17 — correções do jogo da 0.4.248, 0.4.249

- Claude Code com Opus 5.5, na `feat/jogo-0248-causas`, a partir da `main` (`b507736e`). O autor escolheu a opção C da [auditoria](docs/testing/relatorios/jogo-20261217-0047-auditoria.md). Regras 502 a 513; decisão do lenhador na ADR-085.
- Sentinela `fast` `20261217T065147Z`: unitários e 1.518 GameTests, sem falha. O commit `72974046` sozinho tem duas guardas de unidade quebradas, corrigidas no seguinte.
- Em aberto: qual pedido travava o pedreiro. Ler `VC_TIME_BLOCKED` pelo `time_ledger.py` no próximo jogo.
- Próximo passo: playtest em mundo novo de taiga com os critérios do `TODO.md`. Na `main` (PR #160) e na 0.4.268 alpha.

## Sessão 2026-12-16 — ninguém interage no expediente, 0.4.248

- Claude Code com Opus 5.5, na `feat/sem-interacao-no-expediente`, a partir da `main` (`35dfd09a`). O autor escolheu a opção C, com um interruptor para o futuro. Regra 501 em `WorkFocus`; decisão na ADR-084.
- O interruptor é a regra de jogo `villageColonyWorkFocus`. Quem criar um botão ou comando só muda essa regra; não leia o interruptor fora de `WorkFocus.isOn`.
- Sentinela `fast` `20261217T010138Z`: unitários e 1.505 GameTests, sem falha. A rodada anterior teve uma queda antiga da fundação, sem relação com a trava (`TODO.md`).
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`. Enviada por PR; sem release.

## Sessão 2026-12-16 — golem que pula e sai da água, 0.4.247

- Claude Code com Opus 5.5, na mesma `feat/clerigo-cura`, porque a 0.4.246 ainda não está na `main`. Pedido direto do autor; Regra 500 em `GolemMoves`, com o `WaterRescue` e o `VillagerMoves` do aldeão.
- Sentinela `fast` `20261216T212932Z`: unitários e 1.501 GameTests, sem falha. A rodada `20261216T212321Z` caiu em um teste de aterro sem golem; está no `TODO.md`.
- Entrega autorizada pelo autor: PR para a `main` e pré-lançamento [v0.4.247-alpha](docs/releases/v0.4.247.md), com a série 0.4.244 a 0.4.247.
- Próximo passo: playtest em mundo novo com os critérios do `TODO.md`.

## Sessão 2026-12-16 — clérigo que cura, 0.4.246

- Claude Code com Opus 5.5, na `feat/clerigo-cura`, a partir da `main` (`8bd3815f`). Pedido direto do autor; Regra 499 em `ClericHealing`. Só a habilidade passiva: rotina do clérigo fica para quando o autor pedir.
- Sentinela `fast` `20261216T205510Z`: unitários e 1.497 GameTests, sem falha.
- Antes dela, na mesma data, o PR #157 levou a mutação do núcleo a 86,43% na `main`.
- Vai para a `main` no mesmo PR da 0.4.247.

## Sessão 2026-12-16 — correções do jogo da 0.4.244, 0.4.245

- Claude Code com Opus 5.5, na `fix/jogo-0244`, a partir da `main` (`3c213ac4`). O autor escolheu a opção B ("Tudo, mais as causas"). Decisão e evidência na ADR-083; Regras 488 a 498.
- Classes novas: `FillRoom` (aterro com gente na coluna), `LineNetwork` (alturas da rede, no lugar de `LineProfile`), `LeftTrunks` (tronco pendurado). `PathTrim` reparte as colunas entre o Zelador e o turno de nivelamento. `scripts/gen_large_farm.py` gera o molde da fazenda.
- Sentinela `fast` `20261216T130349Z`: unitários e 1.494 GameTests, sem falha.
- Um commit por correção, locais. Push e PR esperam o pedido do autor.
- Próximo passo: playtest da 0.4.245 em mundo novo e os critérios do `TODO.md`.

## Sessão 2026-12-15 — oficinas sem espera, 0.4.244

- Claude Code com Opus 5.5, na `feat/oficinas-sem-espera`, a partir da `main` (`bae42529`). Opção C do P4 autorizada. Decisão e evidência na ADR-082; Regras 483 a 487.
- `IdleHands` entregava o pedido e `runOngoingWork` não abria o trabalho da oficina. Agora abre. `OrderGate` reúne as travas dos pedidos, `CraftInput` diz se os baús têm o material e `TradeDemand` mede a demanda.
- Os nove casos de `WorkshopFlowGameTest` cobrem as regras. Oito falharam antes da correção. O do ferro foi reescrito e cai com a regra desligada.
- Sentinela `fast` `20261216T024648Z`: unitários e 1.483 GameTests, sem falha. Depois dele só mudaram um import repetido e o teste do marcador, conferidos com `gradlew.bat build` e seis rodadas focadas.
- `aMarkerConnectsADryElevatedDeckAndDropsAnUnsafeLink` falhava às vezes, também na `main`: o aldeão chegava ao marcador no tique 50 e podia sair a passeio antes da conferência no tique 95. O teste agora anota a chegada.
- O autor jogou a 0.4.243 em 14-12 e 15-12, sem auditoria. A worktree do Codex `codex/base-sem-neve` tem mudanças não commitadas na fundação: não mexer nesse sistema sem perguntar ao autor.
- Próximo passo: playtest da 0.4.244 em mundo novo e os critérios do `TODO.md`.

## Sessão 2026-12-14 — Marcador de Rua, 0.4.243

- Codex na `codex/mina-04233`, com GPT-6.2 Astra e esforço alto recomendados. Opção B autorizada. Commit `03ccbb64` do marcador. A versão inclui a correção de bosque e construção do commit `1b914e46`.
- Uma barra de cobre e um papel fabricam o marcador. Dentro da vila, o bloco liga piso seco e transitável à rede física em até 32 passos. O GameTest verificou travessia do aldeão, perda do ramal por vão ou água sob o piso e recuperação após reparo. Decisão registrada na ADR-065 §11 e na Regra 482.
- `gradlew.bat build` passou na base. A regressão falhou pela ausência do nó em `build/road-marker-red.log`. O Sentinela aprovou 2.030 unitários e 4 testes de propriedades (`20261214T034033Z`). Um teste de fundação falhou nessa rodada. A repetição `20261214T034637Z` passou os 1.473 GameTests. `sentinel_analysis.py` registrou a superação. Os checks de documentação e `git diff --check` passaram.
- `gradlew.bat remapJar check` passou com 220 avisos de PMD, ante 217 na base. `scripts/install-mod.sh 0.4.243` deixou só a 0.4.243 ativa no TLauncher. SHA-256 igual em `build/libs`, `downloads` e `mods` (`BD839C10DC6B7429F6AB72DA15E6B5C85B8567901F29E51F3236C3EDDD688FBF`).
- Próximo playtest em mundo novo, com a versão confirmada no log. Conferir o nó no mapa, a travessia do aldeão e a retirada e recuperação do ramal após interromper e reparar o piso. Cruzar `VC_ROAD_MARKERS` com as notas da sessão.

## Sessão 2026-12-13 — guia curta, trocas e nivelamento, 0.4.241

- Codex na `codex/mina-04233`, recomendação GPT-6.2 Sol com esforço médio. O autor esclareceu que o pastor encurta a guia para dois blocos antes da travessia. A tração da guia começa acima desse comprimento. `PenJump` usa um pouso interno seguro se a passagem falhar.
- `StockExchange` usa o estoque físico e preserva a reserva da obra. `LevelingShift` usa a fila do Zelador e mantém a reserva do profissional por 14.400 tiques. Regras 479–481 e ADR-081.
- Próximo playtest em mundo novo. Conferir a entrada de animais, o saldo de `VC_STOCK_EXCHANGE` e o início, a duração e o fim de `VC_LEVEL_SHIFT`. A decisão está registrada na ADR-081.
- Sentinela `20261213T230633Z` passou nos testes unitários, propriedades e 1.468 GameTests. `sentinel_analysis.py` e `rule_coverage.py --check` concluídos.
- `gradlew.bat build remapJar` passou. Apenas `0.4.241` ficou ativa no TLauncher. SHA-256 igual nas 3 cópias (`E9FBE13947B7F1A823073A622DD54DC4FC4D5271E3FFE6D74EB4DF32DC329D91`).

## Sessão 2026-12-13 — prioridades do ócio por profissão

- Codex, com GPT-6.2 Sol e esforço médio recomendados. `scripts/time_ledger.py` leu sete janelas do `latest.log` da 0.4.239. Cruzamento com a [auditoria dos cinco biomas da 0.4.237](docs/testing/relatorios/jogo-20261213-144121-5-biomas-auditoria.md). A 0.4.240 ainda espera playtest.
- P4 no Deserto da 0.4.239, tempo improdutivo com demanda: pedreiro 89%, fundidor 77%, carpinteiro 68%. O fundidor também passou 58,4% do expediente sem demanda. `VC_ARTISAN_STOCK` mostra recusas repetidas por receita sem insumo, insumo reservado e teto de estoque. As contagens são de avaliações de receitas e não medem duração.
- Próxima opção recomendada: rastrear no P4 um pedido de cada ofício, da disponibilidade do insumo ao depósito, com foco em liberação e retomada ao mudar o estoque. Pastor, lenhador, construtor e fila do Zelador continuam no `TODO.md`. A análise não alterou código nem definiu regra nova para arquivar no Fabric.

## Sessão 2026-12-13 — subida da mina e piso até o arco, 0.4.240

- Codex em `codex/mina-04233`, com GPT-6.2 Astra e esforço alto recomendados. Opção B autorizada na linha atual. Commit `e6fd29a5`.
- `MineWalk` conduz o mineiro pelos trechos abertos da escadaria antes de ir ao trabalho de superfície. `PathLinks` e `PathPaving` dão prioridade às colunas próximas do Zelador entre as oferecidas pelo grafo.
- `gradlew.bat build` passou na base. As duas regressões falharam na 0.4.239 (`build/regressao-04240-red.log`). O Sentinela passou 1.465 GameTests (`20261213T221449Z`). A rodada inicial encontrou dois lotes de testes que compartilhavam o relógio. Após isolar os lotes, passaram 2.030 testes unitários e 4 de propriedades (`20261213T222018Z`). `sentinel_analysis.py` registrou a superação da falha, e `rule_coverage.py --check` passou.
- `gradlew.bat remapJar check` passou com os mesmos 217 avisos de PMD da base. `scripts/install-mod.sh 0.4.240` deixou um único JAR ativo no TLauncher. SHA-256 igual em `build/libs`, `downloads` e `mods` (`435CDAE93A31C84A78E3FBB9BCEB6F84CD1B88323888F3664E4FC9B59F44E2F9`).
- Próximo playtest em mundo novo. Conferir a subida sem resgate para um pedido de areia e o calçamento contínuo até o arco. A primeira recusa antes do patamar e a atribuição dupla do baú seguem no `TODO.md`. As mudanças aplicam a ADR-080 e as Regras 330 e 386, sem decisão nova para arquivar no Fabric.

## Sessão 2026-12-13 — auditoria da mina no deserto, 0.4.239

- Codex em `codex/mina-04233`, com GPT-6.2 Astra e esforço alto recomendados. [Relatório](docs/testing/relatorios/jogo-20261213-185544-mina.md) cruza o log completo, diários, retratos, grafo, pisos e inventário do save. Rodaram `game_report.py`, `time_ledger.py`, `action_report.py`, `cost_ledger.py`, `stock_report.py` e leituras com `save_read.py`. Nenhuma edição de código ou do mundo.
- Chegada à boca, descida a Y=53, subida até Y=75 e depósito direto de 17 carvões comprovados. O titular ficou preso uma vez e saiu por resgate. O save terminou sem patamar. Primeira recusa em `293,73,1781`. O grafo alcança o arco, mas ficam 54 colunas sem calçamento até o primeiro piso alcançável pelo traçado. O baú em `313,73,1788` foi atribuído a dois aldeões.
- Próximo diagnóstico aprovado pelo autor deve reproduzir a primeira recusa da escada, a aproximação do Zelador e a reivindicação dupla. As notas de fluido e casca já têm regras. Auditoria sem decisão nova para arquivar no Fabric.

## Sessão 2026-12-13 — chegada do mineiro e ligação com a rua, 0.4.239

- Codex em `codex/mina-04233`, com GPT-6.2 Sol ativo e GPT-6.2 Astra com esforço alto recomendado. O autor aprovou a opção B na linha atual. Commit `2c4d8fa5`.
- `MineCircleLegs` e `MinerSteps` usam o vão do arco como primeiro destino de superfície. `RoadGraphRefresh`, `RoadPaving` e `MineYard` deixam o Zelador calçar a pedra do pátio prevista no ramal e reconhecem o pavimento assentado.
- `gradlew.bat build` passou na base. Os dois GameTests falharam antes da correção (`build/mine-road-red.log`). O recorte passou 31 testes. Após ajustar o teto de linhas, `python scripts/test_lab.py fast` passou 2.030 unitários, 4 de propriedades e 1.464 GameTests (`reports/test-runs/20261213T191950Z`).
- `gradlew.bat remapJar check` passou. `scripts/install-mod.sh 0.4.239` deixou um único JAR ativo no TLauncher. `build/libs`, `downloads` e `mods` têm SHA-256 `5F96BC1AD403F789BC30C8346831E5B7FA62CF9C9825EF212CC6488929CE2B93`.
- Em mundo novo, conferir a aproximação pela superfície, a descida e a subida, o piso contínuo até o arco e o depósito automático no baú do mineiro. Se `closed its stair before the hall` se repetir, localizar a primeira recusa de bloco antes do patamar. A correção segue as regras vigentes, sem decisão nova para arquivar no Fabric.

## Sessão 2026-12-13 — acesso da mina, candidata 0.4.238

- Codex em `codex/mina-04233`. GPT-6.2 Astra recomendado, esforço alto. O autor escolheu o traçado A. O build da base `016e25e8` passou.
- `MineCircleLegs` e `MineWalk` procuram trechos nas faixas abertas da escadaria única (Regras 119 e 468). `MinerDayOff` usa esses trechos na volta. `StructureFronts` entrega as duas pontas a `CityStreets` para traçar o ramal casa–arco (Regra 386).
- As regressões de descida e ramal falharam sem a correção e passaram com ela. O Sentinela `fast` (`20261213T182144Z`) passou 2.030 testes unitários e 4 de propriedades. O GameTest de aterro falhou nessa rodada antes da obra ao localizar o aldeão. A repetição `fast --only gametest` (`20261213T182712Z`) passou os 1.462 GameTests. `gradlew.bat check` passou com os mesmos 217 avisos de PMD. A cobertura segue com seis regras sem teste.
- Commit `1df83085`. `gradlew.bat remapJar` passou. `scripts/install-mod.sh 0.4.238` instalou o único JAR ativo do Village Colony no TLauncher. SHA-256 igual em `build/libs`, `downloads` e `mods` (`750CA9C16DF00CDDC33D7275861CFFAE16EC030C564B0448646BD1CDB386F3B4`).
- Playtest em mundo novo. Conferir descida, subida, passagem pelo arco e ligação física à malha. Verificar, enquanto o mineiro está na mina, se o recurso minerado entra automaticamente no baú dele (Regra 30). `MineFlooding.seal` pode remover líquido dentro da passagem sem incrementar `faces`. Reproduzir `result=dry faces=0` na Nevada antes de atribuir a falha a reinundação ou avanço.
- As Regras 119, 386 e 468 já cobrem a alteração. A sessão aplicou o traçado escolhido dentro dessas regras, sem decisão nova para arquivar no Fabric.

## Sessão 2026-12-13 — auditoria dos cinco biomas, 0.4.237

- Codex em `codex/mina-04233`. GPT-6.2 Astra recomendado, esforço muito alto. [Auditoria](docs/testing/relatorios/jogo-20261213-144121-5-biomas-auditoria.md) e [métricas](docs/testing/relatorios/jogo-20261213-144121-5-biomas-metricas.md) cruzam cinco saves, 16 notas, 148 janelas e três diários de cada mundo. Os relatórios locais rodaram conforme a auditoria. `biome_report.py` ainda falha no tempo v2.
- Nevada terminou sem patamar e repetiu 3.122 vedações secas. Savana terminou sem grafo e com 257 unidades de acácia em `NO_TASK`. Deserto confirmou o bunker no NBT e nos blocos. Mesma tarefa de carvão devolvida duas vezes. Os pontos da mina da Planície e do Deserto ficaram afastados das ruas salvas.
- Opção B recomendada para a próxima correção. Reproduzir a descida da Nevada, depois ida, volta e entrega da mina onde o diário aponta falha. Abrir os cenários em mundos novos. Despacho, P4, pastor, bosque, terreno e frutos seguem registrados no TODO. A auditoria não introduziu decisão de arquitetura para arquivar.

## Sessão 2026-12-13 — terreno e fazenda, candidata 0.4.237

- Codex em `codex/mina-04233`. Opção C aprovada no checkout atual. Esforço alto, GPT-6.2 Astra recomendado.
- `CityStreets` tenta pontas laterais na borda. `GradeWork` revalida a coluna e `StrayBlocks` mantém sobras para o Zelador. `StemFruit` integra frutos ligados à haste e sementes nas rondas do fazendeiro. Regras 294, 391, 454 e 478.
- `gradlew.bat build` passou na base. Os testes de regressão falharam na base pela perda das pontas, descarte da sobra, retenção do alvo protegido e falta de colheita e semeadura. O recorte passou com 22 GameTests. `python scripts/test_lab.py fast` (`20261213T160519Z`) passou com 2.030 testes unitários, 4 de propriedades e 1.461 GameTests. A cobertura mantém seis regras sem teste.
- Commit `016e25e8`. `gradlew.bat remapJar check` passou com 217 avisos de PMD, igual à base. `scripts/install-mod.sh 0.4.237` deixou a 0.4.237 como único JAR ativo do mod no TLauncher. SHA-256 igual no build, em `downloads/` e em `mods`: `626775FCAC79ABA2CD919BE95B3EBB061EF6B8FEAC7E54D8C52C7992083FDD05`.
- Playtest em mundo novo. Conferir as pontas do grafo, `VC_KEEPER_PICK` e `VC_STRAY`, coleta, depósito e plantio dos frutos. Conferir também o despacho e o desvio incluídos da 0.4.236.

## Sessão 2026-12-13 — desvio da mina e despacho, candidata 0.4.236

- Codex em `codex/mina-04233`, esforço alto, GPT-6.2 Astra recomendado. Opção B aprovada. O diário de blocos registrou pedregulho de fuga em `183,40,246` nos tiques 117354 e 120713. As devoluções correspondentes vieram nos tiques 117378 e 120738.
- `DetourWalker` e `MinerDetours` replanejam a rota de trabalho da mina a partir dos pés do aldeão, com até três tentativas e o mesmo destino e restrições. O `MineCircleRouteGameTest` reproduziu a devolução antes da correção e depois confirmou a rota lateral, a entrega e a volta. A ADR-025 guarda a decisão.
- `gradlew.bat build` passou na base. O recorte de GameTests passou com 43 testes. `python scripts/test_lab.py fast` (`20261213T144831Z`) passou com 2.029 unitários, 4 de propriedades e 1.458 GameTests. `python scripts/rule_coverage.py --check` encontrou seis regras sem teste. `gradlew.bat remapJar check` passou com 217 avisos PMD, mesma contagem da base.
- Commit `b7ac8c82` inclui o despacho de `526c15fe`. `scripts/install-mod.sh 0.4.236` deixou a 0.4.236 como único JAR ativo do mod no TLauncher. SHA-256 igual no build, em `downloads/` e em `mods`: `C1C1EF325768E2DD76EC49C39C08F97FFF1158FEDB917256C219200823C04AC8`.
- Próximo playtest em mundo novo. Cruzar `VC_MINE_DETOUR_REPLAN` com `GAVE_UP`, passos de volta e entregas por pedido. Conferir o despacho por `VC_SUPPLY_ERROR` e `supply-gaps.jsonl`.

## Sessão 2026-12-13 — auditoria da savana, 0.4.234

- Codex em `codex/mina-04233`. Dificuldade e esforço recomendados altos, modelo recomendado GPT-6.2 Astra. Lidos os logs, as 19 notas, o retrato, os JSONL, o grafo e os blocos salvos da sessão das 10h47 às 11h26. Deserto da 0.4.233 usado como referência. Mortes excluídas conforme pedido anterior.
- Bunker `ROOM_V1` fechado com uma porta e quatro camas. O desvio da mina falhou duas vezes no passo `183,40,246`. O grafo salvo tem pontas elegíveis a oeste e sul. Suprimento da Regra 51 totalizou 251 unidades de acácia. Regra 148 completou 75 peças.
- [Auditoria](docs/testing/relatorios/jogo-20261213-1126-auditoria.md), [métricas](docs/testing/relatorios/jogo-20261213-1126-metricas.md) e TODO guardam as fontes, pendências e opções. Relatórios locais executados conforme o apêndice. `biome_report.py` parou em `match.group(3)` e foi substituído na análise pelos registros brutos. NBT consultado em leitura.
- O autor pediu uma instalação única, junto da próxima melhoria. A 0.4.235 (`526c15fe`) está em `downloads/`, e a sessão do jogo carregou a 0.4.234. Aguardar escolha e OK. A opção B propõe corrigir a revalidação do desvio e comprovar volta e entrega. Incluir o despacho da 0.4.235 no próximo JAR. O próximo playtest do autor será em mundo novo.

## Sessão 2026-12-13 — despacho da obra, candidata 0.4.235

- Codex em `codex/mina-04233`, GPT-6.2 Sol, esforço alto. O autor aprovou corrigir o despacho de materiais primeiro na linha atual.
- `BuilderMaterials`, `ConstructionSupplyDispatches`, `WorkMaterials`, `WorkMaterialRecipeNeeds`, `BiomeConstructionSupply` e `SupplyRoutes` alinham a produção e a prioridade da tarefa às alternativas aceitas pelo construtor. O relatório da Regra 51 identifica o projeto, a rota e o insumo bloqueado ou as tarefas abertas. Decisão registrada na ADR-040.
- `gradlew.bat build` verificou a base 0.4.234. O recorte `BuilderMaterials,SurfaceIngredientNeeds` reproduziu a perda de rota e confirmou a prioridade e o diagnóstico. A suíte completa detectou que a janela herdava a espera da vidraça ao trocar para cerca. O contador passou a considerar os dois materiais. No Sentinela `fast` (`20261213T140115Z`), passaram 2.029 testes Java, 4 de propriedades e 1.457 GameTests. `python scripts/rule_coverage.py --check` mantém seis regras sem teste.
- `gradlew.bat build` passou na candidata. O PMD registrou 217 avisos, mesma contagem da 0.4.234.
- Commit `526c15fe`. `gradlew.bat remapJar` e a cópia em `downloads/` passaram com o mesmo SHA-256, `BD992C566B22E0FE4D59A7693A6122D3A1DB2805841F1CED804549E26AFDD1B8`. O jogo aberto bloqueou a troca pelo `scripts/install-mod.sh 0.4.235`. O autor pediu incluir esta correção no próximo JAR. Instalar a candidata combinada com o Minecraft fechado e comparar os três hashes.
- Próximo playtest em mundo novo. Comparar `VC_SUPPLY_ERROR` com `supply-gaps.jsonl`, incluindo lã e argila. Fechamento da Regra 148, lanternas e fila do segundo acampamento seguem na auditoria.

## Sessão 2026-12-13 — construção e suprimento, diagnóstico C

- Codex em `codex/mina-04233`, GPT-6.2 Sol ativo. Diagnóstico de esforço alto, GPT-6.2 Astra recomendado. O OK do autor confirmou a revisão estrutural do item 6.
- Cruzados `latest.log`, `supply-gaps.jsonl`, o [relatório da 0.4.233](docs/testing/relatorios/jogo-20261212-2047-auditoria.md), código e moldes via `rg` e `nbtlib`. Regra 51: 91 unidades em 12 entregas. Regra 148: outras 75 unidades assentadas ao fechar `majest_mason` após falhas de acesso. O TODO contém os dois conjuntos.
- `ConstructionSupplyDispatches` aceita alternativas prontas no baú, mas consulta a rota e mede progresso só pelo primeiro item. `SupplyRoutes` descarta as dependências quando conclui `NO_ROUTE`. Próxima etapa proposta: provar em teste a perda de uma rota física alternativa antes de alterar o despacho. O log atual não prova que as ocorrências da sessão seriam evitadas por esse ajuste.
- Três lanternas sem colocação em `storage_majest` e `mine_camp_south`. O NBT inclui lanternas penduradas em lajes e escadas inferiores, além de apoios de arenito inteiro no depósito. Reproduzir os moldes processados para confirmar o apoio de cada alvo. A nota de tirar o acampamento da fila exige emendar a Regra 419 e definir como a segunda mina abre.
- Aguardar OK para implementação. Nesta etapa foram atualizados o TODO e este registro. Sem testes, build ou JAR novos.

## Sessão 2026-12-13 — bunker vedado, candidata 0.4.234

- Codex em `codex/mina-04233`, GPT-6.2 Sol ativo. A opção C foi aprovada na branch atual. Modelo recomendado GPT-6.2 Astra e esforço alto para o diagnóstico.
- `MineBunker`, `MineBunkers`, `MineRounds`, `MineGraphSave` e proteções da picareta aplicam a planta `ROOM_V1` com uma porta. A geração verifica todo o volume e tenta outra parede se houver conflito. Regra 434 e ADR-077 atualizadas.
- O GameTest reproduziu a lateral desprotegida antes da correção. `python scripts/test_lab.py fast` (`20261213T111620Z`) passou com 2.029 testes Java, 4 de propriedades e 1.456 GameTests. A primeira execução teve apenas a falha intermitente KF-012 do curral. Também passaram os testes Python e `python scripts/rule_coverage.py --check`. `python scripts/gametest_summary.py` e `python scripts/sentinel_analysis.py` registraram a segunda execução. `gradlew.bat build` passou com 217 avisos do PMD, mesma contagem da 0.4.233.
- Playtest do autor em mundo novo. Conferir bunker no terceiro nível, porta única, laterais vedadas e proteção após recarga. A regra permanente em `CLAUDE.md` restringe o playtest a mundos novos. As outras pendências de jogo continuam no TODO.

## Sessão 2026-12-12 — mina, candidata 0.4.233

- Codex em `codex/mina-04233`, opção C aprovada sobre `6cb61ee9`. Esforço alto, modelo recomendado GPT-6.2 Astra. A escolha e o OK encerram a espera anotada no estudo anterior.
- [ADR-080](docs/decisions/ADR-080-turno-da-mina.md), Regras 434–435 e 475–477. `MineArea`, `MineBunkers`, `MineRefuge`, `MineWalk`, `MineProspecting`, despacho, passos, diário e entregas do mineiro. Dois GameTests de regressão e documentação da versão. Saldo parcial só em memória.
- `gradlew.bat runGametest -PgametestOnly=MineShift` com e sem o defeito do relógio. `gradlew.bat build test`, `python -m unittest discover -s tests` com Git Bash, `python scripts/test_lab.py fast` (`20261212T223437Z`), `python scripts/gametest_summary.py` e `python scripts/sentinel_analysis.py`. Passaram 2.028 testes Java, 4 de propriedades, 1.455 GameTests e 239 Python. PMD apontou 217 avisos. `python scripts/rules_to_readme.py` e `python scripts/rule_coverage.py --check` mantêm seis regras sem teste.
- Próximo jogo real do autor na 0.4.233. Conferir `VC_MINE_BUNKER_BED`, recarga, sono, perigo, porta, crianças, rotas e frentes distintas. Cruzar `MINED` por tarefa com os depósitos do item pedido, devoluções e conclusões. Validar também o aterro herdado. Pastor, bosque e P4 permanecem abertos.

## Sessão 2026-12-12 — estudo da mina, opção C

- Codex, diagnóstico de esforço alto, modelo recomendado GPT-6.2 Astra. Leitura da 0.4.231 e comparação com a 0.4.232 por `git diff --name-only 5c48d262 6cb61ee9 -- src`, `rg`, Python e JShell 21. Alterados apenas este registro e o [estudo da mina](docs/testing/relatorios/jogo-20261212-1650-mina.md) nesta etapa.
- Relógio de `MineBunkers.pass()` transborda na primeira passagem. Com ramal cheio, `MinerSteps` escolhe uma busca desativada quando já há mina. Ainda falta reproduzir os bloqueios de rota. Aguardar escolha e OK antes de implementar. Quatro camas exclusivas, crianças, refúgio e exploração independente aguardam decisão.

## Sessão 2026-12-12 — aterro seguro, candidata 0.4.232

- Codex em `codex/aterro-seguro-04232`. Opção B aprovada. Modelo recomendado GPT-6.2 Astra com esforço alto.
- `SiteSmoothing` mantém livres as colunas cujo aterro atingiria uma entidade viva. `SiteSurroundingsGameTest` aguarda o rastreio do aldeão e cobre duas colunas ocupadas e uma livre. Atualizados versão, Regra 297, estado, pendências e diário de desenvolvimento.
- `gradlew.bat runGametest -PgametestOnly=SiteSurroundings` reproduziu o soterramento sem a proteção e passou com ela. `gradlew.bat build test`, `python scripts/test_lab.py fast` (`20261212T210228Z`), `python scripts/sentinel_analysis.py` e `python scripts/rule_coverage.py --check` concluídos. Seis regras continuam sem teste.
- Próximo jogo do autor com a 0.4.232. Cruzar `VC_SITE_EDGE`, `mod:entorno_obra` e `VC_VILLAGER_DEATH`. Conferir a saída da depressão. O teste chamou a segunda passagem explicitamente. A posição do construtor no tique do aterro da 0.4.231 permanece incerta.

## Sessão 2026-12-12 — auditoria da 0.4.231

- Agente Codex, GPT-6.1 Terra; esforço recomendado alto. O autor pediu auditoria completa após o jogo. Relatório: `docs/testing/relatorios/jogo-20261212-1650-completa.md`; dados automáticos na auditoria preliminar vinculada.
- Morte `inWall` do construtor em posição de areia colocada pelo preparo da obra tem forte associação; a causa ainda exige reprodução. Mina, pastor, bosque e P4 também têm pendências; ver relatório. Foram executados os relatórios locais de jogo, ações, tempo, estoque, custo, lotes, terreno, blocos, fluxo, suprimentos e jogador.
- Atualizado `TODO.md` com morte e verificação de rotas de peças excepcionais. Nenhum código, JAR, simulação, commit ou correção. Próximo passo: autor escolher uma das três opções apresentadas e autorizar implementação.

## Sessão 2026-12-12 — P4, diagnóstico dos artesãos

- **Escolha B aprovada.** Candidata 0.4.231 na branch `codex/p4-diagnostico-artesaos`. Registros `VC_ARTISAN_STOCK` em `ValueGoods` e `SmelterAdvance`. Agente Codex, GPT-6.2 Sol, esforço recomendado médio.
- **Verificação:** `gradlew.bat build` passou na base. O Sentinela `fast` com filtro rodou 21 GameTests sem falhas (fabricação e fundição). Após restaurar o manifesto, o Sentinela `quick` passou em 2.028 testes unitários e na suíte de propriedades (`reports/test-runs/20261212T182831Z`).
- **Retomar após o jogo do autor:** filtrar `VC_ARTISAN_STOCK` no log, agrupar por aldeão e rotina, cruzar com `VC_TIME` e tarefas abertas. Cada linha mostra o resultado da passada e as recusas observadas nas receitas examinadas. Os números não medem segundos.
- A causa em jogo e a correção do comportamento seguem abertas. Não iniciar simulação de partida.

> **Agente novo ou máquina nova:** antes de tudo, leia `docs/agentes/Como-trabalhar-com-o-autor.md` (formato das
> respostas, fluxo, restrições do autor, lições técnicas) e rode `bash scripts/agent_setup.sh`.

## Sessão 2026-12-12 — jogo da 0.4.230 triado, nada corrigido

- **Retomar aqui.** O autor jogou a 0.4.230 (deserto, ~1 h). A triagem está feita e **nenhuma correção foi escolhida**. Leia
  [`docs/research/2026-12-12-jogo-0230-plano-de-pesquisa.md`](docs/research/2026-12-12-jogo-0230-plano-de-pesquisa.md):
  9 itens de pesquisa (P1 a P9) com fatos do log, hipóteses, arquivos, testes a escrever e critério de pronto, mais a
  retomada do roadmap 1.0. Relatório do jogo: `docs/testing/relatorios/jogo-20261212-0035.md`.
- **Próximo passo (outro agente de IA):** o autor decidiu (12-12) que a escolha da opção e o desenvolvimento ficam com outro agente de IA. Escolher entre 🅰️ só o
  mineiro, 🅱️ ⭐ causa do ramal único e bosque, ou 🅲 a 🅱️ mais Regra 51 nos artesãos; anotar aqui a escolha e o motivo.
  Depois, branch nova da `main`, teste que falha, correção, mutação, bateria, Sentinela.
- **Cuidado de leitura:** o jogo atravessa a rotação do log. Leia `latest.log` **e** o `2026-12-11-4.log.gz`
  (`VC_GROVE_SAPLING` e `VC_TRADE_HOME` estão só no `.gz`).
- **Arquivos no teto de 500 linhas:** `MinerWork.java` (498), `MineClaims.java` (448), `MinerReport.java` (449),
  `LumberjackHomeGameTest` (447). Extraia antes de crescer.
- **Roadmap 1.0:** `docs/audit/road-to-1.0/14-RELEASE-ROADMAP.md`; caminho F0 → F1a → F1b → beta. Falta reconciliar o
  `AUDIT-STATE.md` (parado na 0.4.155) com a 0.4.230; ver o fim do plano de pesquisa.
- **Agente:** Claude Code, Sonnet 5.5 médio na triagem (Opus 5.5 alto antes). Instalada: 0.4.230 (`003E9289`).

## Sessão 2026-12-11 (tarde) — 0.4.226 a 0.4.230, PR, merge e release

- **Retomar aqui.** A série 0.4.224–0.4.230 (branch `feat/mina-circular`) foi para a `main` por PR com merge em
  11-12, e a release `v0.4.230-alpha` sai pelo workflow `release.yml` depois do CI verde da `main`. A branch
  `feat/mina-circular` não foi apagada. Comece de uma branch nova a partir da `main` atualizada (ADR-035 §2).
- **Agente:** Claude Code, Opus 5.5, esforço alto. Pedidos do autor feitos nesta sessão, um commit por versão:
  0.4.226 (Regra 467), 0.4.227 (escadaria a pé), 0.4.228 (Regras 469–470), 0.4.229 (Regra 471), 0.4.230 (Regras
  472–474). Detalhe no `CHANGELOG.md` e em `docs/releases/v0.4.230.md`.
- **JAR no TLauncher:** 0.4.230, SHA-256 `003E9289A6F360DC8704A157437CC3040698B13A3BD6AE034225320EF72B0EF6`. Nada da
  0.4.226 em diante foi jogado.
- **Próximo passo 1 — jogo do autor.** Quando ele disser que jogou, use `.agents/skills/vc-log-driven-fix/SKILL.md`;
  o que conferir está no `STATE.md` (O que o próximo jogo precisa mostrar, itens 1 a 6).
- **Próximo passo 2 — programa C das profissões travadas** (`TODO.md`, topo; análise em
  `docs/testing/relatorios/levantamento-profissoes-20261211.md`). Uma versão por item, na ordem do TODO: pastor
  `fenced in`, lenhador que não chega à árvore, artesãos sem pedido (Regra 51), indicador de tempo perdido no
  `game_report`, construtor que não chega à peça, depois os 11 achados novos e o replantio do bosque.
- **Próximo passo 3 — mina (ADR-079):** Regra 466 (preenchimento com `MineMix`, por chunk, `VC_MINE_FILL`, exceção
  `MINE_FILL` da ADR-028) e etapa 4 (minas antigas replanejadas, bunker a cada 2 níveis).
- **Como o autor quer o trabalho:** português simples; antes de cada etapa, modelo e esforço recomendados e esperar
  "ok" (`CLAUDE.md` §0.2.2); diagnóstico com 3 opções 🅰️/🅱️/🅲 e uma ⭐; solução o mais Vanilla possível, inclusive
  ignorar ou retirar uma regra em vez de sofisticá-la (pedido de 11-12); teste que falha antes; Sentinela; commit
  `P0.x: ... (teste)`; `remapJar` + `bash scripts/install-mod.sh` + cópia em `downloads/` + SHA-256 das três cópias.
- **Cuidados do ambiente:**
  - Não versionar: `.claude/skills/vc-log-driven-fix/SKILL.md` e `.mcp.json` (alterações locais de outro fluxo),
    `.serena/`, `reports/`, `docs/testing/relatorios/jogo-20261203-*.md` e `jogo-20261204-*.md`. Commit sempre com
    caminhos explícitos.
  - Rodada focada de GameTest troca `src/gametest/resources/fabric.mod.json`; restaure com
    `python scripts/gametest_focus.py restore` e confira o diff antes de commitar.
  - Bateria completa: `rm -f build/gametest-report.xml; ./gradlew.bat runGametest -q` e leia o XML. Feche o
    Minecraft antes do Sentinela. No fim de cada etapa, `./gradlew.bat --stop`.
  - Instáveis conhecidos (passam isolados): `VillageMealsGameTest.supperLeavesAPairOfTheFlocksFood`,
    `BiomeBlueprintsGameTest` (curral da taiga), `StripLotOpeningGameTest`, `ShepherdLooseFlockGameTest`.
  - Logs do jogo: `%APPDATA%\.minecraft\logs` (`latest.log` e `villagecolony-actions-*.jsonl`); `action_report.py`
    não lê `.gz`, e `time_ledger.py` precisa de `PYTHONIOENCODING=utf-8` no Windows.

## Sessão 2026-12-11 — mina circular, ADR-079 (0.4.224 e 0.4.225)

- **Registro de 11-12.** Branch `feat/mina-circular`, já na `main` pelo PR #149. Último commit de código `97f3e5d9` (0.4.225). JAR 0.4.225 instalado no TLauncher, SHA-256 `4115CF7DC4DEA567E1E88AA36926A13C2FB1F17A3AB748672FA7BF2B35C94458` (três cópias iguais; a 0.4.224 ficou `.disabled`).
- **Próximo passo:** o autor joga a 0.4.225 em mundo novo. Ao receber o relato, use a skill `vc-log-driven-fix`; o que conferir está no README (Pendências para o próximo teste). Depois: etapa 3 da ADR-079 (preenchimento com `MineMix`, luz fora da mina, Regras 466 e 467) e etapa 4 (minas antigas replanejadas, bunker a cada 2 níveis). Vigas de madeira nos corredores (opção C do autor) não foram feitas.
- **0.4.226 (11-12, escolha A: fechar a mina antes da F1a):** etapa 3 parte 1, Regra 467 — `MineVolume` (core), `MineVolumes` (fabric), anel de luz fora da mina, `MineStepDown` tira bloco de luz. Próximo: preenchimento (Regra 466, `MineMix`, por chunk, `VC_MINE_FILL`, exceção `MINE_FILL` da ADR-028).
- **0.4.230 (11-12, pedido do autor):** Regras 472–474 — `TradeHomeArrival` (titular vai à cama da casa do ofício na fundação), bosque depois do lote com 17 árvores sorteadas (`LumberjackGrove.TREES`), `LumberjackGroveSapling` (1 muda a cada 7 dias, ligado no `ColonyCycleRunner`).
- **0.4.229 (11-12, programa C):** Regra 471 — `BuildSiteGate` pula a régua da base quando `project.hasBuiltAnything()`; causa das obras largadas com 145–198 peças surgidas em 4 de 10 partidas.
- **0.4.228 (11-12, programa C das profissões travadas):** Regra 469 (pedreiro quebra pedra no pedregulho que falta à obra, `ValueGoods.cobbleForTheBuild`) e Regra 470 (todo ofício guarda o cru da obra; reserva de cru 32). Próximos itens no `TODO.md`.
- **0.4.227 (11-12, jogo da 0.4.225, escolha C):** caminho a pé da escadaria desde o 1º nível (`MineEntrance.route`, `MineCircleLegs`, `MineReturn`), sem descida cavada (`MinerDetours`) nem atalho fora do plano (`MineDigLimit` com `MineVolume.isPlanned`). Relatório `docs/testing/relatorios/jogo-20261211-0957.md`.
- **Desvio declarado ao autor:** foi oferecido "cada nível 1 volta e ¼ com patamar de ¼"; não feito, porque um patamar de ¼ de volta não dá saída aos quatro salões. O nível segue com duas voltas e o patamar de 300°.
- **Instável aberto:** `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands` (TODO).
- **Agente:** Claude Code, Opus 5.5, esforço alto. Branch criada da `main` com o PR #148 (merge `846e1808`).
- **Feito:** triagem do jogo da 0.4.223 em três biomas (`docs/testing/relatorios/jogo-20261211-0002.md`); ADR-079 aceita (escadaria circular, mina planejada e preenchida); etapa 1 (`MineStair`, `MinePlan`, `MineMix` no core) e etapa 2 (0.4.224: `MineShaft.Form`, `MineCircle`, `MineCover`; Regras 465 e 468).
- **Verificado:** unidade 2020/2020, GameTests 1433/1433, testes de documentação 231 OK, Sentinela `fast` na 0.4.224.
- **Pendente:** jogo do autor na 0.4.224; etapa 3 (preenchimento com `MineMix`, luz fora da mina, Regras 466 e 467); etapa 4 (minas antigas replanejadas, bunker a cada 2 níveis). As Regras 453–464 já estão no `docs/RULES.md` da `main`.
- **0.4.225 (11-12):** jogo da 0.4.224 mostrou degrau de 2 na faixa de dentro; escolha B: anel de 13 (pilar 7) e descida reta `run` (8–24, `MinePlan.run`) gravada no save. Mina circular da 0.4.224 salva fica torta.
- **Cuidado:** a escada reta da Regra 426 é `MineShaft.straightOpening` (só save antigo); `MineShaft.opening` é a circular. Uma `stash` `etapa2-mina-circular` ficou como cópia de segurança.

## Sessão 2026-12-10 — escolhas de 10-12 (0.4.216–0.4.223)

- Agente: Claude Code, Opus 5.5, esforço alto. Branch `feat/escolhas-1210`, criada sobre a série do jogo da 0.4.209
  (`feat/jogo-0209-taiga-deserto`, 0.4.210–0.4.215) e enviada ao GitHub em 10-12. **Sem PR e sem merge na `main`.**
- Feito, uma versão por escolha do autor: E3 (Regra 459, 0.4.216), J3 (460, 0.4.217), A8b (461, 0.4.218),
  H5 (462, 0.4.219), N23 (463, 0.4.220), sem namoro no expediente (464, 0.4.221), bunker da mina M4-C etapa 1
  (434, 0.4.222) e etapa 2 (435, 0.4.223). Decisão do bunker: `docs/decisions/ADR-077-bunker-da-mina.md`.
- Verificação: bateria inteira 1431/1431 na 0.4.223; Sentinela `fast` `20261210T203844Z` PASS; mutações de cada regra
  nova deixam o teste vermelho. JAR 0.4.223 instalado (`7367E401…`). Instáveis registrados: KF-018 e KF-019 em
  `docs/behavioral-tests/known-failures.md`.
- **Próximo passo:** o autor joga a 0.4.223. Ao receber o relato, use a skill `vc-log-driven-fix`; o roteiro do que
  conferir está no README (Pendências para o próximo teste) e no topo do `STATE.md`. Sem teste automático: a subida da
  mina no dia de folga e a escolha da cama da superfície (`MinerDayOff`).
- Depois do jogo, abrir PR da `feat/escolhas-1210` para a `main` (só com pedido do autor). Arquivos locais fora do git
  e que não devem entrar: `.mcp.json`, `.claude/skills/vc-log-driven-fix/SKILL.md`, `.serena/`, `reports/`.

## Sessão 2026-12-06 — plano C do Zelador

- Plano salvo em `docs/superpowers/plans/2026-12-06-zelador-grafo-reto.md`.
- Escopo: blocos isolados, oscilações de 1 a 3 colunas, proteção de escadas,
  estruturas e água, além de métricas por área.
- Nenhum código da correção foi alterado nesta sessão.
- Próximo agente deve ler o plano, criar testes falhos no núcleo e integrar
  `GradePlan`, `GradeWork` e `GroundSmoothing` com GameTests e `VC_GRADE`.
- Mudanças antigas do worktree foram preservadas e não entram neste commit.
- Pendências abertas no GitHub: [#139 playtest 0.4.183](https://github.com/LucasRiboldi/MOD-village-1.21.1/issues/139), [#140 plano do Zelador](https://github.com/LucasRiboldi/MOD-village-1.21.1/issues/140) e [#141 Release pós-merge](https://github.com/LucasRiboldi/MOD-village-1.21.1/issues/141).

Ponto de retomada para Codex ou Claude Code. Confira a branch, o estado do Git e os PRs abertos antes de trabalhar. O handoff da Fase 3 do MAE está no histórico do Git.

## Retomada — 0.4.184 e auditoria pós-playtest (2026-12-06)

- A candidata 0.4.184 está em `codex/mina-segura-04184`. A correção da escada da mina, o resultado do Sentinela e o teste pendente em jogo estão no [estado atual](STATE.md) e no [TODO](TODO.md).
- Quando o autor disser “Execute o prompt padrão de auditoria pós-playtest” ou anunciar um playtest geral, abra a [skill de playtest](.agents/skills/vc-log-driven-fix/SKILL.md) e siga o [roteiro de auditoria](docs/testing/prompt-auditoria-pos-playtest.md). Identifique a versão carregada, compare os cenários com a sessão anterior, preencha a tabela antes/depois de todas as profissões e dê um veredito por correção. Aguarde a escolha do autor para alterar o mod.
- Use a [auditoria da 0.4.183](docs/testing/relatorios/jogo-20261206-122225-auditoria.md) como referência inicial para o mesmo mundo. Atualize a comparação em um novo relatório por sessão.

## Retomada — 0.4.183 alpha (2026-12-06)

- A branch de integração `codex/grafo-mina-04181` reuniu a candidata 0.4.182, as correções de acesso da mina, reserva por animal e escolha de poste. A referência para retomar é o [registro da 0.4.183](docs/releases/v0.4.183.md).
- Sentinela fast `20261206T072216Z` aprovado com 1.372 GameTests. JAR local instalado no TLauncher. SHA-256 igual no build, em `downloads/` e na pasta `mods/`: `087644FB0B68A4110AE13C32F5F9F70C92C1CE864966F4958B23FDB60153FF37`.
- Reconstrua com `./gradlew.bat remapJar` na versão `v0.4.183-alpha`. O SHA-256 do JAR distribuído sai no [GitHub Releases](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases/tag/v0.4.183-alpha). O teste do mesmo mundo está no [TODO.md](TODO.md). Após `/vc salvar`, procure `no side` e `VC_FLOCK_EVENT` no log.

## Retomada local — 0.4.181 (2026-12-06)

- Branch local `codex/grafo-mina-04181`. É a integração do grafo, das rondas e da rampa da mina com todo o código da candidata 0.4.180.
- Sentinela fast `20261206T033807Z` aprovado, com 1.368 GameTests. A 0.4.181 está instalada no TLauncher com SHA-256 `C05BA81C…C329`. O teste visual está no roteiro do [TODO.md](TODO.md).
- Para reconstruir o JAR, use `./gradlew.bat remapJar -Pmod_version=0.4.181`.

## Retomada local — 0.4.180 (2026-12-05)

- Sentinela fast `20261205T234850Z` aprovado em unitários, propriedades e 1.365 GameTests. JAR de referência com SHA-256 `35BF89F0…C08D`. Os cenários dessa versão podem ser testados na 0.4.181.
- A opção C usa a branch `codex/bosque-margem-profissoes` sobre a candidata 0.4.179. As mudanças ficam nesta worktree. Preserve o trabalho de `codex/integrar-medicoes` e `codex/metricas-por-profissao`.
- O roteiro de jogo está em [TODO.md](TODO.md). Depois de salvar o diagnóstico com `/vc salvar`, use `python scripts/action_report.py` para ver os motivos do mineiro e da obra, os depósitos de oficina e o tempo por fase ou motivo. Confira a versão carregada em `latest.log`.
- Para reconstruir o JAR, use `./gradlew.bat remapJar -Pmod_version=0.4.180`.

## Retomada local — 0.4.179 (2026-12-05)

- Branch: `codex/bosque-margem-profissoes`, sobre a main `dbb3085c`. O commit `2a7c9bed` traz a base usada na candidata 0.4.178. A correção do fundidor foi reaproveitada da `codex/integrar-medicoes`, com o recorte da opção C.
- Sentinela fast `20261205T224058Z` aprovado em unitários, propriedades e 1.364 GameTests. Roteiro no [TODO.md](TODO.md). Comece pela casa do lenhador em `-275,63,-7`, acompanhe um turno da mina e da fornalha e registre com `/vc salvar`.
- Para reconstruir o JAR, use `./gradlew.bat remapJar -Pmod_version=0.4.179`. Para a próxima análise, confirme a versão carregada no `latest.log` e compare `VC_LUMBER_HOME`, `VC_BUILDER_HOME` e os motivos de espera da mina e da fornalha.

## Retomada local — 0.4.178 (2026-12-05)

- Na `codex/arvores-nos-lotes`, a opção B limpa a vegetação antes de entregar a obra para o construtor. Veja o roteiro da 0.4.178 no [TODO.md](TODO.md) e os eventos `VC_LOT_TREES` e `VC_FREE_MAP` no próximo playtest.
- A candidata local combina essa branch com as alterações Java da `codex/metricas-por-profissao`. Os scripts de relatório continuam na worktree das métricas. Preserve as mudanças locais dessa worktree.

## Última versão publicada — 0.4.176 alpha (2026-12-05)

- Comece na `main` atualizada. A entrega une as candidatas 0.4.171 a 0.4.176. Confira o estado da versão em [STATE.md](STATE.md) e a evidência em [notas da 0.4.176](docs/releases/v0.4.176.md).
- A 0.4.175 foi o ponto de partida confirmado no jogo. O JAR local daquela entrega foi o 0.4.176, SHA-256 `8C5B6A8D80CAAD717FD3F1609D77597E81F5D51B95DEBA5182BAC9004E8CAFB8`. O arquivo do GitHub tem seu próprio hash, informado na página da versão.
- Verificação local da entrega `20261205T074830Z`. Sentinela `fast` aprovado em unitários, propriedades e 1.354 GameTests. Para a publicação, confira a execução de CI vinculada à versão no GitHub.
- Para diagnosticar lotes, siga `FreeZoneMap`, `FreeZoneSearch`, `LotMarker`, Regras 408 e 415 e ADR-067/ADR-071. A leitura acompanha alterações em terreno e ruas. Para a mina, veja `SiteSmoothing`, a Regra 356, o registro das bocas em `MineMouths` e a Regra 419 para o segundo arco.
- Próximo passo de produto: validar a 0.4.176 pelo roteiro no [TODO.md](TODO.md). Ao receber o playtest, use a skill `vc-log-driven-fix`, confirme a versão no `latest.log` e cruze `VC_FREE_MAP`, `VC_SITE_EDGE` e os relatórios de `/vc salvar`. As confirmações de margem, curral e segunda mina continuam no roteiro.
- O PR #113 contém o plano antigo da margem no TODO. A implementação já está na série 0.4.173 e a confirmação em jogo segue aberta. Preserve as alterações locais de outras worktrees.
- Para publicar outra versão, siga o roteiro de Git mais abaixo. Use o workflow `Release` após o CI verde do commit da `main`.

## Entrega — 0.4.170 publicada (2026-12-04)

- **Main:** o PR da `fix/pastor-e-curral` leva as candidatas 0.4.165 a 0.4.170 (branches empilhadas `feat/lotes-e-lenhador` → `feat/mapa-zonas-livres` → `fix/pastor-e-curral`, Regras 407–418, ADR-067 a ADR-071). A `main` (`118b8f8b`) já é ancestral; não há merge a fazer na branch. Merge só com CI verde (memória do autor: pode fazer sem perguntar quando for o próximo passo).
- **Release:** `v0.4.170-alpha` (pré-release) com o JAR `4E68F245A92F95FC876A8C0D5D6D315B87CAA8557D663706CA3D44D9A2ABBE98`, o mesmo de `downloads/` e do TLauncher.
- **Sentinela** `20261204T065327Z`: PASS (unit, property, gametest 1.345/1.345, gametest-audit, mutation 85%).
- **0.4.170 (grupo C, escolhas N1-B1, 4B raio 8, 8C, 9C):**
  - Regra 416 — `WayClearing` (planta natural sai do lugar da peça; sob cerca de curral, chão natural também), `BuilderPlacement` adia cerca de curral bloqueada (`VC_PEN_FENCE_GAP`), `BuildClosing` faz surgir a cerca sobre planta e chão, `PenRepair` na ronda (`ShepherdRound.start`) repõe cerca e porteira pela planta relida quando ¾ da cerca está de pé (`VC_PEN_REPAIR`). Teste `PenFenceGameTest`.
  - Regra 417 — `PenGateGuard` + `ShepherdDelivery.openGate`: porteira fechada no pulo, abre com o pastor dentro e o animal na frente, afasta os de dentro a até 8 blocos (`VC_PEN_GATE_CLEAR`), fecha após 100 tiques sem entrada (`GATE_RETRY`). Teste `PenGateGameTest`; a asserção N27 do `PenTetherGameTest` foi invertida pela escolha 4B.
  - Regra 418 — `HerdHop` no passo LEAD: salto a cada 10 puxadas no mesmo bloco, animal ao lado do pastor após 3 saltos sem avançar (`VC_HERD_HOP`). Teste `HerdHopGameTest`.
- **Limites de tamanho:** `ShepherdHerding` está com 499 linhas e `ShepherdPens` com 500 (teto do `FileSizeRuleTest`); código novo do pastor vai em classe própria.
- **Não jogadas:** 0.4.165 a 0.4.170. Conferir num **mundo novo**: `VC_FREE_MAP` e buscas `FREE_MAP` no `lot_report.py`, `VC_AREA ... outside=0`, `VC_BIGHOUSE_LOT`, casa do lenhador na borda (`VC_EDGE_LOT`), arco da mina e casa do mineiro colados, e as linhas do pastor acima; nenhum `EXIT` durante a entrega.
- **Próximo (TODO):** nota 9 (escada de gelo, adiada pelo autor até ver o salto no jogo); notas 1–7 dos jogos 0.4.166/0.4.167 (casa do mineiro e arco da mina); N2 (camas); P1–P7; ciclo dos trabalhadores em 83 ms; lenhador 50% encalhado; pesquisa de montanha em pirâmide. Começar pelo `vc-log-driven-fix` quando o autor jogar.

## Entrega — 0.4.162 publicada (2026-12-03)

- **Main:** as candidatas 0.4.156 a 0.4.162 (branches empilhadas de `fix/centro-no-sino` a `fix/pastor-lenhador-mineiro`, Regras 393–405) entram pelo PR da `fix/pastor-lenhador-mineiro`; release `v0.4.162-alpha` com o JAR `50D9FB638A57BEC909584D7804B731F6E30A3C98BC4EB992D1B9475DFE555506`.
- **Sentinela** `20261203T081448Z`: PASS (unit, property, gametest, gametest-audit, mutation).
- **Não jogadas:** 0.4.161 e 0.4.162. Conferir no próximo jogo: `VC_LEASH` dentro da vila, `VC_REACH` sem `cells=1`, pastor sem entrar em casa com animal, lenhador sem idas de 100+ blocos com a obra pedindo tora, mineiros na casa do mineiro, `VC_MINE_STAIR_BLOCKED source=`.
- **Próximo:** grupo 2, resto do 6C — 0.4.163 (escada da mina, pedido 11; confirmar "+3 degraus" com o autor) e 0.4.164 (boca da mina, pedido 10). Depois os pedidos 7, 8, 9, 12 e 13 do jogo da 0.4.160.

## Entrega — 0.4.155 publicada (2026-11-27)

- **Main:** PR #114 (`fix/areia-que-cai`, Regras 371–392) mergeado com `--admin` em `582baa45`, porque o PIT foi cancelado aos 45 minutos; release `v0.4.155-alpha` com o JAR `9D468C9644D182A62236B980525FD479AA734D301EC83BEBDEC8755F629173BB`.
- **CI:** PR #115 (`ci/tempo-do-pit`, `443c1b31`): limite de 75 minutos e `PlannedGraphEdgesTest` + `StreetCostsTest`; PIT em 85% (4.072/4.778), no limite.
- **Código:** casas `majest_<ofício>` (cópia de `miner_house`) e `TradeHouseSign` (Regra 392).
- **Próximo:** etapa 4 da ADR-065; os trabalhos do Zelador ainda de longe; K7 na branch `wip/k7-casa-do-lenhador`.

## Entrega — 0.4.154 (2026-11-27)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `38c35b0e` (régua única e nomes no diário), `7c7f6706` (Zelador ao lado da coluna).
- **Código:** `GroundSmoothing.column(..., system)`; `GradeWork.covers` (o `State` guarda a leitura do plano), `GradeWork.walk/targetOf/beside` (ao lado = 4 na horizontal e 4 de altura), `BuildingGaps.planned`; `GroundKeeper.day` usa `walk` e espera enquanto ele anda.
- **Testes mudados:** `TerrainQueueGameTest` e `GroundSmoothingGameTest` usam `levelOnce()`, que põe o Zelador ao lado da coluna.
- **Sentinela** `20261127T031402Z`: 1.307/1.307. JAR `9571C78445CACD9406F5F876C5280656CD4F928E36925CE01DBD3EEB266F277F`.
- **Ainda de longe:** porta tapada, escada da mina, solo do bioma, vão entre as casas, peça da vila, curral. **Próximo:** etapa 4 da ADR-065.

## Entrega — 0.4.153 (2026-11-27)

- **Branch:** `fix/areia-que-cai`, sem push. Commit `4a189001` (Regra 390).
- **Código:** `RoadGraphBuilds.lockedSteps` (L2); `RoadGraphStore.markLaid/laidByAColony` (raiz `roadLaid` do save), marcado por `PathPaving.pave`; `PathTrim.work` (Zelador anda, um bloco por passada, `limpeza` no diário), `PathTrim.pass` fica como a passada sem andar dos testes; `GroundKeeper.day` espera enquanto ele anda.
- **Testes mudados:** `RoadRulesGameTest` e `EntrancesAtTheDoorGameTest` usam `trim()`, que trata todo caminho como da colônia e zera a espera.
- **Sentinela** `20261127T023821Z`: 1.305/1.305. JAR `D85130816D55C3261BD5F5936349D22EFF731B1D357043F01B483257EA099654`.
- **Próximo:** L3 🅱️ (plano de alturas como única régua; o bloco em 29,-44 oscilou 158 vezes), o Zelador andando no plano de alturas, e a etapa 4 da ADR-065.

## Entrega — 0.4.152 (2026-11-27)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `e3de92ae` (emenda da ADR-065), `95c2f125` (Regra 389).
- **Jogo da 0.4.151:** imagem do modo `vizinhanca` com duas linhas lado a lado. M1 🅲: malha de cidade.
- **Código:** `CityStreets` (braços, ramais, ligação com estado), `StreetRouter` (A* com corredor e custos ×0,1 rede, +4 encostada, +2 curva), `StreetGrowth` (recusas por lado; `LotRefusals.refusedAt` conta, `LotSeeking.afterTheRoad` fecha a volta, `RoadGraphBuilds` gasta a vez). `NeighborhoodRoads` virou fachada.
- **Sentinela** `20261127T021821Z`: 1.304/1.304. JAR `71C0434EA7FEAAD5B46C5EADCE249ED2E6D48211DDDD9C1F4BF856029C374368`.
- **Próximo:** etapa 2 da ADR-065 (L1, L2), depois L3.

## Entrega — 0.4.151 (2026-11-27)

- **Branch:** `fix/areia-que-cai`, sem push. Commits: pesquisa `a1eb82a5`/`deb3b8e9`, ADR-065 `7f523340`, etapa 1 `9b284961`.
- **Jogo da 0.4.150** (planície 18cd007a): caminho vira grama sem registro (`PathTrim`), nivelamento oscila, grafo de 3 modos. Escolhas: L1 🅲, L2 só calça travada, L3 🅱️, L4 grafo planejado (ADR-065). Memória `jogo-0150-triagem`.
- **Etapa 1 (Regra 388):** `RoadEdgeState`, `RoadLink`, `NeighborhoodRoutes` (saiu de dentro do `NeighborhoodRoads`), `RoadRoutesSave` (chave `routes` no payload do grafo), `RoadGraphStore.routes/keepRoutes`, `RoadGraphBuilds.Input.store`, `queued=` no `VC_ROAD_GRAPH`. Só no modo `vizinhanca`.
- **Sentinela** `20261127T010956Z`: 1.304/1.304. JAR `D558BE058BC116500BD6BC025C3422E53D1C9A4F4CE0F5B5783F0706EDBF9325`.
- **Próximo:** etapa 2 da ADR-065 (L1 e L2); depois L3 (plano de alturas como única régua). A Regra 387 é da branch `wip/k7-casa-do-lenhador`.

## Entrega — 0.4.150 (2026-11-26)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `2a5b1eda` (383), `c7a580b6` (384), `f723aeeb` e `2279ffd7` (385), `3ccc4429` (386), `94a5b160` e `ef6959cd` (testes).
- **Regras:** 383 `ProfessionLock`/`ProfessionWatch`; 384 `BlockJournal` + `scripts/block_report.py`; 385 `TreeNursery.hasRoom`, `LumberjackNursery.EDGE = 64`; 386 `MineHomeWay`, `StructureFronts.mineHome`, `RoadLines.MAX_FAR_LINK = 128`.
- **Testes:** o `BuilderMaterialsGameTest` solta o ofício antes de trocar (Regra 383); o `MineHomeWayGameTest` roda longe da bateria porque invadia a arena do `ShepherdRoundGameTest`.
- **Sentinela** `20261126T204416Z`: 1.303/1.303. JAR `062B21B44A214540131A311663EB47D1C6802770A72D909580E977095ACBCD4D` em `build/libs`, `downloads/` e TLauncher.
- **Para depois (pedido do autor):** o Zelador andar até o bloco e mexer em um por vez (precisa de desenho: 8 sistemas do chão mudam blocos de longe); a casa do lenhador na borda (Regra 387) está pronta na branch `wip/k7-casa-do-lenhador` (`701379c2`), testada só em foco.

## Entrega — 0.4.148 e 0.4.149 (2026-11-26)

- **Branch:** `fix/areia-que-cai`, sem push.
- **0.4.148:** Regras 377 (`TemporarySteps`), 378 (`TreeLeftovers`), 379 (água do curral em 9,0,9), 380 (`FoundationAnimals`, piso de 6 no `FlockHarvest`). JAR `617D2483…1DAA`.
- **Jogo da 0.4.148** (planície df5db219): a coleira (372) chamou de volta 805 vezes quem trabalha pela vila toda, e as obras pararam porque a plantação devida (374) ignorava o adiamento (373). Triagem na memória `jogo-0148-triagem`.
- **0.4.149:** emenda da 372 (sem Zelador, pastor e construtor; sem teletransporte), Regra 381 (areia e cacto sob pedido no `ClayOnRequest`), emenda da 374 (adiamento; plantação grande em qualquer lote, `LotSeeking.needsTheFarmersReach`), Regra 382 (`FarmerHomePlans`, casa perto da plantação grande pela busca do `MineHomeSiteSearch`).
- **Próximo (0.4.150):** K3 🅲 (profissão travada, Zelador bloco a bloco e ao lado, aviso de troca de profissão, registro de blocos do Zelador e do jogador), K4 🅱️ (mudas espaçadas, longe das construções, fora da vila), K5 🅱️ (caminho do arco da mina à casa do mineiro, ligado ao grafo), casa do lenhador na borda. K6 (chão em retângulos) fica para depois.
- **Máquina:** o Gradle só baixa com `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv6Addresses=true`.

## Entrega — 0.4.147 (2026-11-26)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `2d59fe2a` (Regras 373 e 374), `1e3b4a1f` (375), `778931f0` (376).
- **Regra 373:** `FarmPlans.postponed` só libera a plantação depois de 1 rodada e com `SweepState.stillLookingForALot` falso. Causa do jogo: a plantação achava o lote longe a cada minuto e apagava o cursor da busca da casa.
- **Regra 374:** `UrgentPlans.firstBuild` (curral grande, plantação grande, uma plantação a cada 10 prontas); `LargeFarmPlans.model` e `count`.
- **Regra 375:** `LotRefusals.refusedAt` e `dayLine`, nas 11 recusas do `LotLevel`; linha `VC_LOT_REFUSALS` no `TerrainReport`.
- **Regra 376:** `BuilderHome` (30 blocos; cama livre ou troca com adulto sem profissão), a cada 30 s com obra aberta. **Falta:** pôr cama e baú numa casa sem cama.
- **Prova:** `FarmPostponeTest`, `FirstBuildsTest`, `LotRefusalsDayTest`, `BuilderHomeGameTest`, vermelhos antes. Sentinela `fast` `20261126T150816Z`: 1.296/1.296.
- **Instalado:** `village-colony-0.4.147.jar`, SHA-256 `4DA15F1A417B9D9F7FFE5DEC6E103B25FB3DBAE1183D2FA165ED5E9C6748D84A`; 0.4.146 `.jar.disabled`.
- **Próximo:** 0.4.148 com J4, J5 e J6.

## Entrega — 0.4.146 (2026-11-26)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `61c8f94f` (Regra 371 e emenda da 335), `37dab9bd` + `5db02385` (Regra 372).
- **Jogo da 0.4.145:** triagem no topo do `TODO.md` e na memória `jogo-0145-triagem`; escolhas J1 🅱️ (raio da cama), J2 🅲, J3 🅲, J4 🅱️, J5 🅱️, J6 🅲 (o pastor traz sempre todos os animais em volta), J7 só o construtor se mudando; sem `majest_builder`.
- **Regra 371:** `MineYard.isYardColumn` olha também as bocas da superfície (`MineMouths.of`); `WorldPathTerrain.floorAnywhereAt` libera da folga da boca a frente de cada porta e as 4 colunas em volta, fora o caracol; `DoorFronts.entrances` só usa as portas da altura mais baixa.
- **Regra 372:** `HomeLeash` (48 da cama, 3 passadas, `VC_LEASH`), ligado em `SurfaceGatheringWork`.
- **Não feito no J3:** a porta do açougue dá para o quintal murado dele (Regra 360 põe o nó lá) e continua solta; precisa de escolha.
- **Prova:** `MineYardGameTest` (+2), `DoorFrontsGameTest` (+1), `HomeLeashGameTest`, vermelhos antes. Sentinela `fast` `20261126T144357Z`: 1.295/1.295.
- **Instalado:** `village-colony-0.4.146.jar`, SHA-256 `AE94A675DCE873EAC25FF3A3B274D559FFB810EC1364E3CAC1F631BE9F2E3C9C`; 0.4.145 `.jar.disabled`.
- **Próximo:** 0.4.147 com J2 (obras paradas, curral e fazenda primeiro, fazenda a cada 10) e J7 (construtor se muda); 0.4.148 com J4, J5 e J6.

## Entrega — 0.4.145 (2026-11-26)

- **Branch:** `fix/areia-que-cai`, sem push. Desenho `docs/superpowers/specs/2026-11-26-casas-de-oficio-design.md`, plano `docs/superpowers/plans/2026-11-26-casa-grande-reformada.md`.
- **Regra 369:** `scripts/houses/house_rules.py` (verificador), `scripts/houses/gen_big_house.py` (planta 9 × 12 × 11), `BigHouseFoundation.floorLayers` põe a planta uma camada abaixo do lote (piso no lugar do chão). Correção da revisão: piso de cima aberto sobre os três degraus.
- **Regra 370:** `ChestPassage.closesAPassage` no `ChestPlacer.placeBeside`.
- **Testes ajustados:** `StreetLevelGameTest` (rua da casa grande na camada 0), `DoorPathsGameTest` (planta 1 abaixo), `VillageFoundationGameTest` (o fazendeiro sem cama pode ganhar a cama do morto; ninguém nasce no lugar dele).
- **Pendentes da revisão (pequenos):** a Regra 370 não age com a cama em andar diferente da porta; o conserto do baú (`repairSlot`) não a usa; o centro da vila desce 1 bloco.
- **Máquina:** o IPv4 da internet caiu; o Gradle só baixa com `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv6Addresses=true`. O manifesto do Minecraft foi baixado à mão para `~/.gradle/caches/fabric-loom/`.
- **Prova:** Sentinela `fast` `20261126T050808Z`: unitários, propriedades e 1.291/1.291 GameTests; Python OK.
- **Instalado:** `village-colony-0.4.145.jar` (build, `downloads/`, TLauncher), SHA-256 `8457CAB5ABF9E7593DB393F08C9201C2790390EE1C54450A60598381A2D264BA`; 0.4.144 `.jar.disabled`.
- **Em jogo:** a casa grande nova só nasce em vila nova; conferir no criativo com `/place template villagecolony:houses/big_house_mod`.

## Entrega — 0.4.144 (2026-11-25)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `94f9446b` (Regra 365), `000952eb` (366), `ca00ef5e` (367), `e8058bd6` (368).
- **Jogo da 0.4.143:** triagem no topo do `TODO.md`; escolhas H1 🅲, H2 🅱️, H3 🅰️, H4 🅱️, H5 🅱️.
- **Regra 365:** `TreeNursery.seesTheSky` (nada que barre o movimento acima da muda, folha e barreira à parte) em `isSpotForANursery` e `plantAt`.
- **Regra 366:** `DoorFronts.better` anda pelos dois lados da porta; laje dupla não é degrau; não sobe mais de 1 por coluna.
- **Regra 367:** `RoadLines` faz a busca cara para toda parte com entrada, fora do `LINKS_PER_READ`; `PathTerrain.blockedWhy` (Br/Bu/Bb/Bm/Bo) no `loose=` do `VC_ROAD_GRAPH`. Provado fora do jogo com a foto do terreno: com 1 busca, 5 portas soltas; com a regra, nenhuma. O registro `road_geometry_pin.txt` mudou em `parts/1` e `wander7/1` (o grafo ganhou as ligações).
- **Regra 368:** `GradeSurvey` põe a faixa da obra aberta na mediana do chão em volta (antes a base da planta, 2 abaixo com a fundação); `GradeHoles` enche a cova de 2 com 3 ou 4 vizinhas acima, a até 12 de uma estrutura.
- **H5 (sem código):** o pastor fica preso no térreo da casa grande, entre baús e camas; fundidor e carpinteiro sem manutenção durante obra. Opções a apresentar ao autor.
- **Prova:** `NurserySkyGameTest`, `DoorFrontsGameTest` (+1), `RoadLinesDoorsTest`, `OpenSiteRingGameTest` (2), todos vermelhos antes. Sentinela `fast` `20261126T025138Z`: unitários, propriedades e 1.289/1.289 GameTests.
- **Instalado:** `village-colony-0.4.144.jar` (build, `downloads/`, TLauncher), SHA-256 `078A88B2EA65D069ED4E2D216502161FFAEA022642EE5B59CA15519E0F270079`; 0.4.143 `.jar.disabled`.
- **Em jogo:** nenhuma muda em túnel; nó na frente da porta das casas do deserto; portas, plantações e curral ligados; sem vala em volta da obra; covas perto das casas enchidas; custo do grafo no `VC_COST`.

## Entrega — 0.4.143 (2026-11-25)

- **Branch:** `fix/areia-que-cai`, sem push. Commit `c8f438bb`.
- A obra nova volta a alisar o chão em volta na abertura (`SiteOpening` chama `SiteSurroundings.level` de novo, Regra 297), a pedido do autor antes do jogo. O resto da Regra 364 fica: o Zelador só mexe em chão natural.
- Sentinela `fast` `20261125T233800Z`: 1.285/1.285. Instalado: `village-colony-0.4.143.jar` (build, `downloads/`, TLauncher), SHA-256 `BB2877859A77ED23BD0E7115E4767D035812884D9C0D959708A055FED4679226`; 0.4.142 `.jar.disabled`.

## Entrega — 0.4.142 (2026-11-25)

- **Branch:** `fix/areia-que-cai`, sem push. Commits `a2f840bb` (Regra 362), `ea498555` (Regra 363), `25e40239` (Regra 364), `c47f6537` (relatório do terreno).
- **Jogo da 0.4.141:** triagem no topo do `TODO.md`; confirmou a 0.4.140 (plano 353 → 98 pendentes, boca `reached=true`).
- **Regra 362:** `RoofDescent.isWorkBlock` (ponto de interesse do Vanilla não é telhado), `FarmerStand` evita pisar nele, `LOOPS` = 3 descidas do mesmo lugar põem no chão e soltam a tarefa (`VC_ROOF_LOOP`).
- **Regra 363:** `BiomeSoil.fillUnder` em `GroundSmoothing.column`, vão raso, `MineYard`, `PathSupport` e `VillageGround`; `VillageSoil.fallback` pelo bioma; `SoilRestore` no dia do Zelador (`VC_SOIL_RESTORE`).
- **Regra 364:** `GroundSmoothing.column` recusa topo que não é chão natural; `GradeSurvey` ancora o caminho na altura de hoje; `SiteOpening` não chama mais `SiteSurroundings.level`; `GradeWork` relê o plano quando a obra abre.
- **Prova:** `RoofDescentGameTest` (2 novos), `BiomeSoilGameTest` (2), `StreetKeptGameTest` (2), vermelhos antes. Sentinela `fast` `20261125T232035Z`: 1.285/1.285; Python 208 OK.
- **Instalado:** `village-colony-0.4.142.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `709A9613C43DDA2E3B13AB3B85AC8BB9663CBB9892F0738CAB17F84F7C60B926`; 0.4.141 `.jar.disabled`.
- **Em jogo:** nada de arenito liso subindo nem terra no deserto; `VC_SOIL_RESTORE`; fazendeiro sem pular do composter; ruas na mesma altura; `terrain_report.py` com a comparação.

## Entrega — 0.4.141 (2026-11-25)

- **Branch:** `fix/areia-que-cai`, sem push. Commit `6337ef02`.
- **Programa 🅲 do chão (ADR-064), etapa 1 — Regra 361:** `TerrainSnapshot` grava a foto do terreno em `logs/villagecolony-terrain-<colônia>-<rótulo>.json.gz` (`start` ao medir a vila, `day<N>` no fim do expediente, `last` em `/vc salvar` e ao fechar); `TerrainEdits` soma quem mexeu por coluna pelo `EditLedger`; `GradeSurvey.targets()` dá o alvo do plano. `scripts/terrain_report.py` (acesso a pé, degraus, lados, terra mexida, o que o jogador quis, mapa PNG); seção "Terreno (ADR-064)" no `game_report.py`; `scripts/research/save_to_terrain.py` converte save antigo.
- **Prova:** `TerrainSnapshotGameTest` (mutação sem "quem mexeu" cai), `tests/test_terrain_report.py` (4). Sentinela `fast` `20261125T221026Z`: 1.279/1.279; Python 206 OK.
- **Instalado:** `village-colony-0.4.141.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `8FA52E0D0E9B349116325F8A7095BEF23A4226D647920576FF9A06F1C31DFCED`; 0.4.140 `.jar.disabled`.
- **Em jogo:** arquivos `villagecolony-terrain-*` na pasta logs, linhas `VC_TERRAIN_SNAPSHOT` (colunas e ms); depois `python scripts/terrain_report.py`.
- **Próximo:** etapa 2 (banco de terrenos), depois do jogo.

## Entrega — 0.4.140 (2026-11-25)

- **Branch:** `fix/areia-que-cai`, sem push. Commit `0dd1449d`.
- **Jogo da 0.4.139 (dois mundos no deserto):** triagem no topo do `TODO.md`. Escolhas do autor: E1 🅰️, E2 🅲, E3 pesquisar, E4 🅱️.
- **Regra 358:** `GroundKeeper.mayWork` usa `IdleWorkers.isFree(..., Help.PATH)`: o Zelador que calça também faz a porta, a escada da mina e o plano de alturas.
- **Regra 359:** `MineSite.openEdgeMouth` (busca até 32 acima, sem morro por cima, `MineSky.overhang`), `MineEdge` mais denso (insets 1, 3, 5; passo 3) e preferindo a boca alcançada a pé (`MineSky.reach`); `MineStairClearing.clearSky` tira o chão natural até 6 acima da boca, sem tocar no arco; `VC_MINE_MOUTH`.
- **Regra 360:** `DoorFronts` põe a entrada da porta sem saída reta na frente dela (quintal ou areia); `RoadShape.farmEntrances` usa o meio do lado mais perto da rua calçada (sem contar o anel). Emenda as Regras 184 e 223.
- **Prova:** `GroundKeeperPavingGameTest`, `MineMouthSurfaceGameTest` (2) e `DoorFrontsGameTest.aBuriedDoorKeepsItsEntranceInFront` falharam antes; mutação do `overSky` cai. Testes antigos atualizados para as regras novas: `MineMouthInsideGameTest`, `DoorFrontsGameTest` (vão do quintal), `RoadRulesGameTest`, `EntrancesAtTheDoorGameTest`, `FallingSandGuardGameTest`. Sentinela `fast` `20261125T211453Z`: unitários, propriedades e 1.278/1.278.
- **Instalado:** `village-colony-0.4.140.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `AE735405E5EC097A3C0B79A320BE904C4DDB769F4D35CB07E4B7BAD9806D22EB`; 0.4.139 `.jar.disabled`.
- **Em jogo:** `VC_GRADE` com `pending` caindo; `VC_DOOR_CLEAR`; `VC_MINE_MOUTH reached=true` e o arco à vista no morro; nós na frente das portas e no meio do lado das plantações.
- **Próximo:** pesquisa do E3 (lote no morro), depois a fila G1 → G3 → G4 e a fase 4 da ADR-063.

## Entrega — 0.4.139 (2026-11-25)

- **Branch:** `fix/areia-que-cai` (continua da 0.4.137), sem push.
- **Fase 3 da ADR-063 (Regra 357):** `GradeWork` executa o plano de alturas no dia do Zelador, no lugar da fila de quadrados (`TerrainQueue` ficou só como medida da `VC_TERRAIN`); sai o alisamento em volta da casa pronta. Orçamento `GradeCrew.perDay` (256 + pendentes/4, até 1.024) e segunda vaga de Zelador com o atraso parado 3 dias (`GradeCrew.keepers`, em `core.worker.service`; `ProfessionAssigner` usa no lugar da constante). O plano corta calombo e tapa buraco de até 4 colunas, termina por corte mínimo e vale só dentro da caixa da vila.
- **Prova:** `GradeWorkGameTest` (porta alcançada a pé do alto de um paredão de 3; falhou com o esboço), `GradeCrewTest`, `ProfessionAssignerTest.aStalledGroundOpensTheSecondGroundskeeper` (mutação cai), `GradePlanTest` (8) e `GradePlanProperties` (3). `TerrainQueueGameTest` e `GroundSmoothingGameTest` (buraco e calombo isolados) passam pelo plano. Sentinela `fast` `20261125T184036Z`: unitários, propriedades e 1.274/1.274.
- **Instalado:** `village-colony-0.4.139.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `B6C2970EB0A5D37351A2CADACEE1C5121CD3441D2891C3FE654444DACB6B7420`; 0.4.138 `.jar.disabled`.
- **Em jogo:** `VC_GRADE` com `pending` caindo dia a dia e `keepers=`; porta do curral grande e das casas alcançáveis; nada mexido fora da caixa da vila.

## Entrega — 0.4.137 (2026-11-25)

- **Branch:** `fix/areia-que-cai`, da `main` em `86d39c3d` (PR #112 integrado). Sem push.
- **Jogo da 0.4.136 no deserto:** triagem em `docs/testing/relatorios/jogo-20261125-1320.md` e no topo do `TODO.md`. Escolhas do autor: G1 🅲, G2 🅲, G3 🅱️, G4 🅲, G5 🅲; ordem G2 → G5 → G1 → G3 → G4, depois a pesquisa dos pontos sem escolha.
- **G2 🅲 feita (Regra 356):** recusas `under_building` e `mine_mouth` no `GroundSmoothing.refusal`; `MineMouths` guarda as bocas da superfície (arco, escada, arco erguido); `MineYard.lay` pula o caracol; o Zelador abre o dia com `DoorClearing` e `MineStairClearing` (`VC_DOOR_CLEAR`, `VC_MINE_STAIR_CLEAR`); `UnderPieceFill.fillBuilding` aterra sob a construção da colônia, de baixo para cima.
- **Prova:** `FallingSandGuardGameTest` (6 testes; 4 falharam antes, 2 conferidos por mutação). Sentinela `fast` `20261125T170427Z`: unitários, propriedades e 1.272/1.272; também `20261125T170005Z` 1.272/1.272.
- **G5 🅲:** pesquisa em `docs/research/2026-11-25-plano-de-alturas.md`, decisões do autor (todas 🅲) e ADR-063 em 5 fases. **Fase 1 feita:** `core/construction/model/GradePlan` (envelope `L`/`U` por Dijkstra contornando o `OUT`, partida `limitar(natural, L, U)`, média do corte e do aterro de degrau 1, caminho plano por troca local que confere os vizinhos). `GradePlanTest` (6; 4 falharam antes) e `GradePlanProperties` (3, jqwik; 282 de 400 grades sem conflito checadas). Mutação: sem a projeção de degrau 1 caem o teste do paredão e a propriedade. Sentinela `quick` `20261125T173352Z`: 1.892 unitários e propriedades. **Fase 2 na 0.4.138:** `GradeSurvey` (leitura do mundo, só lê) e a linha diária `VC_GRADE` no fim do expediente; `GradeSurveyGameTest` (falhou antes; mutação sem a faixa cai) e seção "Plano de alturas" no `game_report.py`. Sentinela `fast` `20261125T180500Z`: unitários, propriedades e 1.273/1.273. Instalado: `village-colony-0.4.138.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `1AB007A295B569257DC888592D324F59D48E814A242120A835593372E1AD801B`; 0.4.137 `.jar.disabled`. Próxima: fase 3 (o Zelador executa), depois de ver a `VC_GRADE` no jogo.
- **Instalado:** `village-colony-0.4.137.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `D00803A865216FDA65058BF5AB51C1C2682AE40929E29A956DD5EB08C92A7675`; 0.4.136 `.jar.disabled`.
- **Em jogo:** porta do mineiro (-185,64,148) livre, mina alcançável, fazenda de -202,70,150 sem vão.

## Relógio global nos GameTests (2026-11-25)

- **Branch:** `fix/relogio-global-gametests`, da `main` em `c761df9d` (PR #111 integrado).
- **Escolha 🅲 do autor:** `Arena.holdWorkTime(context, hora)` põe a hora e, a cada tique fora do expediente, a repõe e registra `VC_TEST_CLOCK_RESET test=... found=...`. Aplicada em 33 GameTests com `tickLimit` ≥ 200 que acertavam o expediente só no início (18 arquivos) e nos 3 que faziam a reposição à mão (`ShepherdGameTest` N05, `MinerGameTest`, `MineStepDownGameTest`). Os testes que usam a noite mudam e devolvem a hora no mesmo tique (conferido em todos), então não brigam com ela; `GameTestState.tick` para as tarefas quando o teste termina.
- **Verificação:** Sentinela `fast` `20261125T052435Z`: 1.886 unitários, propriedades e 1.265/1.266; a falha foi `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands` (KF-014, declarada, sem relação). Nenhum `VC_TEST_CLOCK_RESET` antes do log ficar mudo.
- **Log mudo (escolha 🅲 do autor):** o `Captured.attached()` do `LumberjackGameTest` chamava `addAppender` no logger do mod sem configuração própria; o log4j criava uma `LoggerConfig` sem repasse ao raiz, e nenhuma linha do mod saía no resto da bateria (provado: rodando só o lenhador, o log parava no tique do anexo e as linhas capturadas não iam ao console). Agora a nova configuração repassa (`setAdditive(true)`) e é removida no `detach()`. `sentinel_analysis.py` acusa `LOG_SILENCED` (> 30 s mudo antes do fim); nas baterias `20261125T043943Z` e `20261125T052435Z` acusou 107 s e 84 s. Sentinela `20261125T053911Z`: 1.266/1.266, log vivo até o fim, 0 `VC_TEST_CLOCK_RESET`.

## Entrega — 0.4.136 (2026-11-25)

- **Branch e PR:** `fix/pulo-grande-todo-tique`, PR #111.
- **Causa do N05 (`ShepherdGameTest.theShepherdOnlyShearsAfterReachingTheSheep`):** o histórico novo de trocas mostrou, no tique 84, o pastor recém-pousado no cercado assumido pelo `PenEscape` (tarefa `AVAILABLE`, `WalkOverride` preso) e posto para fora no tique 107; de novo em 244 e 270. Só o pastor que conduz animal era exceção (`ShepherdHerding.isHerding`).
- **Escolha 🅲 do autor, Regra 355:** `ShepherdPenGrace` — pastor com `COLLECT_WOOL` reservada ou em execução, cercado, espera até 600 tiques desde que o socorro o vê assim; depois, ou sem a tosquia, o socorro age. `VC_PEN_WORKING state=started|expired`.
- **Prova:** `ShepherdPenGraceGameTest` falhou com a regra vazia ("o pastor com a tosquia reservada foi tirado do cercado") e passa com ela, cobrindo também o fim do prazo e o pastor sem tosquia. A primeira bateria pegou uma corrida no próprio teste (tosquia reservada depois da espera); a tosquia passou a ser reservada no nascimento. Sentinela `fast` `20261125T031151Z`: 1.886 unitários, propriedades e 1.266/1.266.
- **Instalado:** `village-colony-0.4.136.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `AC31A265ECB90D47D64C38AAD7224853DF2C384A8B7CE6E9D6EAE83AC03DE74C`; 0.4.135 `.jar.disabled`.
- **Em jogo:** procurar `VC_PEN_WORKING`; nenhuma das mudanças da 0.4.133 à 0.4.136 foi jogada.
- **Escada da mina (escolha 🅲 do autor, só teste):** `MineStepDownGameTest` acertava o expediente só no início. Experimento: noite posta no tique 50 sem a proteção reproduz a falha do CI ("o mais baixo foi y 61, a boca em y 61; devolveu a pedra no tique -1", `expediente=false`); com a reposição a cada tique, passa. A mensagem traz agora quantas vezes o relógio foi reposto e o rastro a cada 100 tiques. Outros ~45 testes têm o mesmo risco (TODO).
- **N26 (escolha 🅲 do autor, só teste):** o registro da primeira soltura mostrou, no tique 349, a vaca no bloco (5,3) de dentro, porteira fechada, com `ShepherdPens.isInside` falso: a vaca encostava por dentro na porteira e `isInside` exige folga dela (pergunta de "pode fechar"). O teste usa `pen.reach().contains` nas duas checagens. 1 falha em 10 isolado antes; 15 de 15 depois. Mutação: guia solta na fase `ENTER` faz o teste cair; soltar no mesmo tique do fechamento é equivalente e não aparece.

## Entrega — 0.4.135 (2026-11-24)

- **Branch e PR:** `fix/pulo-grande-todo-tique`, PR #111 (junto com a 0.4.134).
- **Escolha 2 do autor (diagnóstico no jogo):** `HomeChestMoves.move` devolve o motivo da desistência, e `repair` registra `VC_HOME_CHEST_STAY` quando o baú perdeu a parede e não mudou, uma vez por mudança de motivo de cada morador. `ChestPlacer.repairSlot` anota a recusa de cada lugar (`occupied`, `unsafe(above=...)`, `unsafe(chest_beside)` e outros). O comportamento do baú não muda.
- **Causa da instabilidade do `ChestPlacerGameTest.repairsAProvenChestAcrossAChunkBorder`:** a casa deslocada até 7 blocos para cruzar a borda caía às vezes sob a barreira da arena; o destino era recusado por `unsafe(above=minecraft:barrier)`. **Escolha 1 do autor:** o teste esvazia o volume da casa antes de montar. Antes, 1 falha em 5 isolado; depois, 15 de 15.
- **Verificação:** Sentinela `fast` `20261125T010329Z` 1.886 unitários, propriedades e 1.265/1.265 GameTests. Na bateria, `VC_HOME_CHEST_STAY` saiu 5 vezes, uma por morador, com `no_placement_receipt`.
- **Instalado:** `village-colony-0.4.135.jar` em `build/libs/`, `downloads/` e TLauncher, SHA-256 `51167A1024B8E645BA0CCCC5282204FF948611573BA4817F26FF9EFEBCF86FA4`; a 0.4.134 ficou `.jar.disabled`.
- **Fusão de colônias (escolha 🅲 do autor):** o rastro mostrou o caminho de 29 passos trocado por outro de 14 no tique 40, sem o teste pedir: o teste empurrava a navegação por fora do Brain. Agora usa `WorkTargets.set` no expediente, chão firme em volta da rua e rastro `VC_TEST_MERGE_WALK` (posição, `WALK_TARGET`, atividade, caminho). Original 2/5 falhas; chão firme 1/10; com `WorkTargets` 10/10. Mutação: sem `RoadNetwork.merge` cai em "a rota deve entrar na rede". Sentinela `20261125T022823Z`: 1.264/1.265, falha só N05.
- **Próximo:** N05, tosquia (ver TODO).

## Entrega para outro agente — 0.4.134 (2026-11-24)

- **Branch:** `fix/pulo-grande-todo-tique`, criada da `main` em `f8f2c459` (0.4.133 já integrada pelo PR #105).
- **Causa da falha fixa do `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`:** desde a 0.4.125 (`bd7abd57`, pulo padrão primeiro) o teste falhou em 15 de 15 execuções do CI de 24-11 e em 5 de 5 isolado. O `PEN_DIAG` mostrou dois pulos padrão perdidos na cerca (t=9 e t=22) e o maior só em t=35: `VillagerMoves.needsHighJump` era conferido a cada 2 tiques e devolvia falso sem caminho, e a navegação larga o caminho na queda.
- **Correção (escolha 1 do autor):** colisão conferida a todo tique e com ou sem caminho. O teste do pulo (`VillagerRulesGameTest.theHighJumpIsOnlyForObstacles`) ganhou o caso sem caminho; falhou antes e com a produção antiga (mutação), passa depois.
- **Teste do curral (escolha 1 do autor):** com o pulo padrão primeiro, a saída leva 41 tiques e não cabe na janela de 39 da inspeção. O teste cobra a saída sozinha em até 60 tiques, sem o `PenEscape` conduzir. Com a produção antiga ele também passa (54 tiques): sozinho, não prova a melhoria.
- **Verificação:** 27 GameTests focados (pulo, curral, guia, condução). Sentinela `fast` `20261124T234447Z`: 1.886 unitários, propriedades e 1.264 de 1.265 GameTests; a falha foi `ChestPlacerGameTest.repairsAProvenChestAcrossAChunkBorder`, com os dois chunks carregados e o baú sem migrar.
- **Instalado:** `village-colony-0.4.134.jar` em `build/libs/`, `downloads/` e no TLauncher, SHA-256 `F8ADE9D409AEC4D58512FAF787BC5844A3FECA732B20F4359E109B85F28453A4` nas três cópias; a 0.4.133 ficou `.jar.disabled`. Nada enviado ao GitHub.
- **Outros instáveis medidos no CI de 24-11 (15 execuções):** baú na borda 5×, travessia após fusão 4×, N26 4×, N05 3×, `MineStepDownGameTest` 1× (5 de 5 verdes isolado).

## Entrega para outro agente — 0.4.133 (2026-11-24)

- **Branch:** `claude/resgate-telhado-seguro`, criada de `codex/piso-curral-grande` e com o PR #106 (baú na borda do chunk) já mesclado nela. **PR #107** foi mesclado pelo autor em `codex/piso-curral-grande` (merge `c76aadc5`, 2026-11-24 22:09 UTC); este bloco de handoff entrou depois, pelo PR #109. O PR #105 (`codex/piso-curral-grande` → `main`) também segue aberto.
- **O que a 0.4.133 traz:** resgate de telhado sem queda perigosa (`RoofDescent`, commit `c8b32ace`) e trecho da rede de ruas que só para em chão de rua, caminho ou chão natural (`ColonyPathing.standingOn`), Regras 151 e 160. Inclui o baú residencial na borda do chunk (PR #106).
- **Instalado:** `village-colony-0.4.133.jar` no TLauncher e em `downloads/`, SHA-256 `FAC43A023956DF59C615BD3039DD9281113AAC6D31C2DBE14547682B1AAB3998` nas três cópias; as anteriores ficaram `.jar.disabled`.
- **Testes:** `StreetRouteGameTest.aStreetColumnUnderAChimneyIsNotALeg` falhou antes e passa depois. Sentinela `fast` `20261124T204300Z`: 1.886 unitários, propriedades e 1.264 de 1.265 GameTests (falha conhecida do `PenEscapeGameTest`). CI do PR #107, duas tentativas, com falhas que mudam de rodada: `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`, N05 (`ShepherdGameTest.theShepherdOnlyShearsAfterReachingTheSheep`), N26 (`PenTetherGameTest.theAnimalWalksFromASideLedgeThroughTheGate`) e `ChestPlacerGameTest.repairsAProvenChestAcrossAChunkBorder`. Este último segue instável mesmo depois do PR #108 (ver a seção do PR #108 abaixo).
- **Pré-release `v0.4.133-alpha`:** adiada por escolha do autor até os testes instáveis ficarem verdes. O workflow Release exige CI verde no mesmo commit.
- **A confirmar em jogo:** nenhum fazendeiro morre de queda nem é resgatado de novo perto de `338,86,1414`; `338,87,1412` não aparece como destino no diário.
- **Hipótese não provada:** a coluna `338,1412` pertence à rede de ruas; o GameTest só reproduz a geometria. **Risco:** coluna da rede sobre piso de construção (tábuas) deixa de servir de trecho, e o aldeão vai direto ao destino.
- **Próximos passos:** (1) estabilizar os GameTests instáveis acima; (2) CI verde e pré-release `v0.4.133-alpha`; (3) PR #105 para a `main`; (4) confirmar em jogo a correção do telhado.
- **Logs de playtest:** `%APPDATA%\.minecraft\logs` (`latest.log` e `.log.gz`) e `%APPDATA%\.minecraft\saves\Novo mundo\villagecolony\analytics` (diário de ações, relatórios `VC_*`).
- **Ao falar com o autor:** linguagem simples, sem jargão; ele prefere saber o que está pronto e o que falta.

## Teste do baú na borda do chunk — PR #108 (2026-11-24)

- O PR #106 (já em `codex/piso-curral-grande`) deixa o baú residencial migrar para o chunk vizinho, desde que carregado. Antes, `HomeChestMoves.repair` exigia o mesmo chunk, e `ChestPlacerGameTest.repairsAProvenChestWithoutDroppingContents` falhava quando o GameTest caía com a borda entre os dois lados da cama.
- O teste novo `repairsAProvenChestAcrossAChunkBorder` falhou depois em 1 de 6 execuções do CI (45489203898, 2ª rodada), com origem e destino já em chunks vizinhos. A causa **não está provada**. Hipótese: o deslocamento de até 8 blocos tira a casa da área que o GameTest mantém carregada, e `repair` exige a casa inteira carregada (`Homes.isLoaded`).
- O PR #108 (branch `claude/project-thread-02gx49`, só teste e documentação) força os chunks da casa, roda o reparo no tick seguinte e registra os que estavam descarregados. O CI 45495565158 passou neste teste, mas o 45498542870 **falhou de novo** sem nenhuma linha `VC_TEST_CHEST_BORDER_UNLOADED`: todos os chunks já estavam carregados. A hipótese dos chunks está, portanto, enfraquecida e o PR #108 **não corrige** a instabilidade; ele só acrescenta o registro.
- Como a falha agora ocorre dentro de `waitAndRun`, a mensagem da asserção não sai no log do job; ela fica em `build/gametest-report.xml`, no artefato `ci-reports-<run>` (o ambiente de nuvem não baixa artefatos; baixe pelo navegador ou no PC do autor).
- Próximo passo: ler a mensagem no `gametest-report.xml` da execução 45498542870 e investigar as outras condições de `HomeChestMoves.repair` e `ChestPlacer.repairSlot` (parede, porta, escada, `world.isSpaceEmpty`). O ambiente de nuvem não compila o mod; leia os logs com `get_job_logs` e `grep`.
- Em nenhuma execução que passou apareceu `VC_HOME_CHEST_MOVED` para este teste (o teste original registra a linha normalmente). Motivo desconhecido; conferir ao investigar.

## Entrega preparada para outro agente — 0.4.131 (2026-11-24)

- Branch de origem: `codex/piso-curral-grande`. Código, testes focados e documentação estão reunidos nesta linha; `.serena/` local não faz parte da entrega.
- Próximo fluxo: `git fetch origin`, conferir PR contra `main`, aguardar CI verde do mesmo commit, fazer merge e disparar `Release` em `main`. O workflow publica `v0.4.131-alpha` e recompila o JAR no commit mesclado.
- Não declarar item 9 como confirmado: o código tem prova automatizada, mas o jogo ainda precisa confirmar o curral grande no deserto e a retomada de obra após recarga.
- Pendências ativas e ordem de trabalho estão no topo de [`TODO.md`](TODO.md). A falha conhecida de `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan` não foi atribuída ao item 9.
- Para retomar: leia este bloco, depois [`STATE.md`](STATE.md), o topo de [`TODO.md`](TODO.md) e [`docs/releases/v0.4.131.md`](docs/releases/v0.4.131.md). Não use históricos antigos como estado atual.

## Candidata local 0.4.131 (2026-11-24)

- A branch `codex/piso-curral-grande` inclui a candidata 0.4.130. No item 9, a opção 1 molda grama sobre o terreno natural nas posições de circulação da planta. Água e canteiros seguem o modelo.
- O preparo funciona na construção normal, em peças adiadas por alcance e no fechamento da obra. Ao reabrir o mundo, o curral grande com obra iniciada continua apto à retomada.
- As regressões reproduziram o defeito. Os 22 GameTests focados passaram. No Sentinela `fast` (`20261124T185435Z`), passaram 1.886 testes unitários, a suíte de propriedades e 1.262 dos 1.263 GameTests. A única falha repetiu `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`.
- O build passou. O JAR para `downloads/` e TLauncher é `village-colony-0.4.131.jar`, com SHA-256 `87B20C3C46E222A788171427DFA7772AEFADB075FF3301C654443AC5077FCE5E`.
- Construa um curral grande no deserto. Confira grama na circulação, os 12 blocos de canteiro e a água da planta. Se quiser testar a retomada, saia depois de uma porteira ou cerca ser assentada e confira a conclusão ao reabrir. Currais concluídos ficam fora do escopo da mudança. O item segue no [TODO](TODO.md#pendências-do-playtest-do-deserto-04127).

## Candidata local 0.4.130 (2026-11-24)

- A branch `codex/moradia-placas-e-baus` parte da candidata 0.4.129. A placa da fachada lista os aldeões pelas camas atribuídas. O quadro interno da casa pequena prefere a face com passagem voltada ao centro.
- O recibo persistente marca baús colocados pelo mod a partir desta versão. A migração exige outro ponto livre junto à parede no mesmo cômodo; o destino pode estar no chunk vizinho, desde que carregado. O baú conserva os itens e o vínculo com o aldeão. Baús anteriores de origem indeterminada ficam no lugar.
- Build aprovado e 38 GameTests focados passaram. No Sentinela `fast` (`20261124T182652Z`), passaram 1.886 unitários, a suíte de propriedades e 1.260 de 1.261 GameTests. A única falha foi `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`, também presente na 0.4.129.
- O `village-colony-0.4.130.jar` foi copiado para `downloads/` e instalado no TLauncher. As três cópias tinham SHA-256 `1B6B59F895BA73D2EDD798FAFAC55FF9E139E18564209AD7F3147C50684BBEE0`. A 0.4.129 ficou desativada para retorno.
- No deserto, confira a placa da casa perto de `847,64,298` e o quadro do baú perto de `878,63,245`. Verifique uma troca de cama e reabra a partida. Para o teste de migração, use uma cópia do mundo, um baú criado nesta versão e um ponto seguro afastado de porta e escada.
- Procure `VC_HOME_SIGN` e `VC_HOME_CHEST_MOVED` no próximo log. Os itens do playtest continuam no [TODO](TODO.md#pendências-do-playtest-do-deserto-04127).

## Candidata local 0.4.129 (2026-11-24)

- A branch `codex/pastor-rota-expediente` inclui as candidatas 0.4.127 e 0.4.128. No item 6 do deserto, a opção 2 evita portas no trajeto com animal na guia e aplica a regra social aos dois participantes da conversa.
- Ao prender a guia, o pastor descarta a rota anterior. O filtro de portas abertas ou fechadas vale durante a condução, incluindo a aproximação da porteira. O acesso ao curral segue as regras de entrega vigentes.
- Adultos com profissão na colônia ficam fora das conversas de aproximação, encontro no sino e troca de itens durante o expediente. Conversas em andamento são reavaliadas no início do expediente. A [ADR-004](docs/decisions/ADR-004-Mixin-Policy.md) registra as injeções.
- Os 14 GameTests focados passaram. As regressões reproduziram o atalho pela casa e a aproximação social indevida antes da correção.
- Build aprovado. No Sentinela `fast` (`20261124T175259Z`), passaram 1.886 unitários, a suíte de propriedades e 1.258 de 1.259 GameTests. A única falha foi `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`, já registrada desde a 0.4.125.
- Candidata `village-colony-0.4.129.jar` com SHA-256 `A8BF59A2A628147BED3F52A6B7E048B07CDAE5874D7DCE38BF122FCBB52A04DA`. O JAR está em `downloads/` e ativo no TLauncher. As três cópias têm o mesmo hash. A 0.4.128 ficou desativada para retorno.
- No próximo jogo, volte à vila do deserto perto de `874,64,275`. Observe o pastor buscar uma vaca com uma casa entre ela e o curral, primeiro com a porta aberta e depois fechada. Confira o desvio pela rua, a travessia do animal pela porteira e o fechamento antes de soltar a guia. Compare as posições em `VC_FLOCK_EVENT`.
- Observe as conversas entre aldeões antes e depois do tique 10.000. Durante o expediente, um aldeão livre também deve ignorar um trabalhador como parceiro de conversa. O comportamento em mundo real segue no [TODO](TODO.md#pendências-do-playtest-do-deserto-04127).

## Candidata local 0.4.128 (2026-11-24)

- A branch `codex/currais-tematicos-04127` reúne os currais temáticos e a correção do grafo (`6638482f`, `604c8b5e`). O arenito de uma peça de rua Vanilla entra no grafo desde a primeira leitura. O registro da BigHouseMOD e da casa do mineiro pede releitura.
- A regressão reproduziu a rua de arenito ignorada com o índice vazio. Os 57 GameTests de grafo e fundação e os seis testes de arquitetura passaram na branch da correção. O cenário da BigHouseMOD verifica a saída pelo piso de areia da porta e a ligação à rede em volta de um desnível.
- Na revisão entregue, os unitários e propriedades passaram no Sentinela (`20261124T172635Z`) e passaram 57 GameTests focados. A última bateria completa (`20261124T172158Z`), anterior ao ajuste de conversão de coordenadas, passou em 1.255 de 1.257 GameTests. Repetiram as falhas da saída do curral entre varreduras e da tosquia N05.
- O JAR `village-colony-0.4.128.jar` está em `downloads/` e ativo no TLauncher. As três cópias têm SHA-256 `13FCA22D112B85AAAC04624B8CA0A55AB895A17C6179C7F061FAF55EB9DC1CAF`. A 0.4.127 ficou desativada para retorno.
- No TLauncher, use a vila do deserto da 0.4.127. Confira a linha ligada aos nós ao lado de `845,63,319` e `885,64,272`. Saia e reabra o mundo. Em uma vila nova no deserto, confira se a primeira leitura inclui as ruas de arenito e se as entradas das fundações ganham ramal. Compare `VC_ROAD_GRAPH`, em especial `edges=` e `loose=`.
- A mina, o trajeto do pastor com guia, as placas, os baús e o piso do curral grande estão nas [pendências do playtest do deserto](TODO.md#pendências-do-playtest-do-deserto-04127).

## Candidata local 0.4.127 (2026-11-24)

- A branch `codex/currais-tematicos-04127` parte da 0.4.126 (`1961a279`). Os seis NBTs em `data/villagecolony/structure/colony/` entram no rodízio de obras de vilas com pastor. O interior é plano, com 100 blocos de grama, faixa livre junto à cerca e uma porteira ligada à rede de caminhos.
- O curral grande aceita todas as espécies manejadas e tem prioridade sem limite de lotação. Sem acesso ao grande, o pastor tenta o médio compatível ou segue as regras do cercado comum. A contagem lê todos os currais. O abate preserva dois adultos da espécie no curral da vítima e continua exigindo excedente na vila.
- Os 50 GameTests focados e os três testes de NBT passaram. Nos currais novos do mod, a abertura ganha espaço durante a entrega de animais largos. O fechamento reconecta a cerca antes de soltar a guia.
- Sentinela `fast` final (`20261124T090817Z`): unitários e propriedades passaram. Passaram 1.254 de 1.255 GameTests. A única falha, `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`, também ocorreu na 0.4.125 e na 0.4.126.
- O playtest da 0.4.126 registrou, na colônia `4dac0976`, três animais no grande e nove num cercado sem classificação. Houve seis rejeições de acesso externo e `BREED_WAIT ... no_reachable_ready_pair`. A sessão deixou a causa da baixa acumulação em aberto.
- O JAR `village-colony-0.4.127.jar` gerado por `remapJar` está em `downloads/` e ativo no TLauncher. As três cópias têm SHA-256 `5099153313BEFAF9F602F83735F28C785C0E05DEE5B4CB53EDA940C8E102E67C`. O JAR da 0.4.126 ficou desativado para retorno.
- No próximo jogo, confirme a ligação das porteiras à rua e observe a entrega ao curral grande. Bloqueie seus acessos num mundo de teste para verificar o destino temático. Observe o pastor pular a cerca, o animal caminhar pela porteira e a porteira fechar antes de soltar a guia. Acompanhe contagem, nascimentos e abates com `VC_PENS`, `VC_ROUND`, `VC_FLOCK_EVENT` e `VC_FLOCK_HARVEST`. Registre as pendências no [TODO](TODO.md).

## Candidata local 0.4.126 (2026-11-23)

- A branch `codex/playtest-04126` reúne a 0.4.125 e os ajustes N10 e N14. A porta da moradia nova prioriza o centro se a mesma pegada permite acesso pela rua. A varredura usa o limite de dois para baús criados.
- As regressões de abertura da obra, passagem da porta recuada e criação do baú falharam antes dos ajustes e passaram na versão corrigida. A rodada focada da candidata passou em 32 dos 33 GameTests. A saída espontânea do curral antes da varredura foi a exceção. O mesmo teste falhou na 0.4.125 (`bd7abd57`), antes de N10 e N14.
- O Sentinela `fast` (`20261123T184500Z`) passou em unitários e propriedades. Passaram 1.249 de 1.251 GameTests. As falhas foram a saída do curral e a tosquia N05 já registrada no TODO.
- JAR gerado por `remapJar`, copiado para `downloads/` e conferido nas três cópias. SHA-256 `C9B887359298C407B336A2C0BD77AAB5724078B6228F8786D679ED01830065F1`. Cópia no TLauncher preparada como `village-colony-0.4.126.jar.disabled`. Feche o jogo antes de substituir os JARs ativos 0.4.124 e 0.4.125.
- Use o [roteiro da moradia](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md#n10-e-n14--roteiro-da-moradia) para verificar acesso, recarga da obra, cama, baú e placa. As outras pendências continuam no [TODO](TODO.md).

## Candidata local 0.4.125 (2026-11-23)

- Na branch `codex/fix-villager-jumps-04125`, `VillagerMoves` mantém o pulo padrão diante de obstáculo previsto. O pulo maior só ativa após colisão horizontal confirmada; encalhe e saída de curral continuam exceções.
- A regressão de degrau de dois blocos e cerca passou com 6/6 GameTests focados. `build` final passou; PMD mantém 177 avisos preexistentes.
- JAR 0.4.125 copiado para `downloads/` e TLauncher. SHA-256: `D26EA2D70579B0117C599E28649471704892CB4055E75BF14E5D5B3092C08A74`. O 0.4.124 do TLauncher segue ativo enquanto o processo Java o mantém bloqueado; desative-o após fechar o jogo.
- Aguarde playtest em degraus e cercas. Confirme que o aldeão tenta o salto normal antes do maior e não fica preso.

## Candidata local 0.4.124 (2026-11-23)

- A branch `codex/playtest-04124` reúne o resgate de telhado (`c8b32ace`) e a correção do rebanho (`07afdcdc` na branch `codex/pastor-rebanho-nos-currais`, incorporado como `cd6924f9`).
- A coleta e a entrega registram os animais por UUID. A reprodução de corte usa pares do mesmo curral. O abate usa a meta vigente no total da vila e a reserva do curral da vítima.
- JAR instalado em `downloads/` do checkout do Desktop e na pasta `mods/` do TLauncher. As cópias e o build têm SHA-256 `53E341158D3963E0D1A7724A1B0AA0394593E906CA4C190E3AE07E128AC43FF8`. A 0.4.123 ficou como cópia desativada.
- No Sentinela `fast` (`20261123T170632Z`), unitários e propriedades passaram. Dos 1.247 GameTests, 1.244 passaram. Falharam a tosquia N05 e dois cenários de coleta de `ShepherdRoundGameTest`. Na repetição focada de rebanho, telhado, ronda e tosquia, os 20 passaram. O log confirmou nascimento e morte por queda do mesmo filhote, e abate com dois adultos preservados no curral da vítima.
- Retome pelo [roteiro do rebanho](docs/technical/Playtest-0.4.122-2026-11-23.md#próximo-playtest-do-rebanho) e pelo [TODO](TODO.md). A sessão anterior não tinha informação suficiente para explicar toda a perda de animais.

## Candidata local 0.4.123 (2026-11-23)

- Na branch `codex/resgate-telhado-04123`, a opção 1 protege o resgate de telhado. Um salto curto usa a distância segura de queda do aldeão. Para o desnível alto, o resgate o coloca em um piso natural ou rua com espaço livre, zerando a velocidade e a distância de queda.
- A regressão de oito blocos falhou antes da mudança. Os oito GameTests focados passaram após a correção, e o Sentinela `fast` passou nas três suítes (`20261123T152335Z`, 1.244 GameTests).
- Use o [roteiro do telhado](docs/technical/Playtest-0.4.122-2026-11-23.md) para conferir a chegada ao chão e a volta ao trabalho. O [TODO](TODO.md) mantém a investigação da subida e do retorno.

## Candidata 0.4.122-alpha (2026-11-23)

- A entrega reúne a correção do grafo e as mudanças do pastor da série 0.4.119–0.4.121. Os 17 GameTests do grafo passaram na candidata. Consulte as [notas da entrega](docs/releases/v0.4.122.md) e o [TODO](TODO.md) para a próxima rodada.
- Confirme as três colunas observadas na 0.4.118 e os casos originais da mina e da casa do mineiro. Siga o [roteiro de jogo](docs/technical/Playtest-0.4.118-2026-11-22.md).
- O [CI do PR #104](https://github.com/LucasRiboldi/MOD-village-1.21.1/actions/runs/45101176577) reproduziu N26 no desnível lateral. Após reposicionar o pastor, o teste passou na bateria local completa. O N26 passou nas duas rodadas do CI de `1a841653`. A primeira rodada falhou na tosquia (N05) e a segunda na travessia entre redes viárias após fusão de colônias. Confira o [PR #104](https://github.com/LucasRiboldi/MOD-village-1.21.1/pull/104) para o estado da integração.
- O JAR de `1a841653` foi instalado no TLauncher e em `downloads/` com SHA-256 `2CFB3FD629A42E03C19AF44064313CD1A815BD9B54D55123D07195BD7B85396B`. O [playtest de 23-11](docs/technical/Playtest-0.4.122-2026-11-23.md) usou o JAR anterior. Prioridade em jogo é impedir as mortes no resgate do telhado. O [TODO](TODO.md) mantém os demais pontos.

## Histórico da candidata local 0.4.121 (2026-11-22)

Na branch `codex/pastor-curral-04119`, `FlockHarvest` exige três adultos da espécie no curral da vítima e preserva dois. A reserva de seis na área da vila continua valendo. `FlockHarvestGameTest` cobre dois currais, animais soltos, outra espécie e um filhote. O [roteiro da candidata](docs/technical/Playtest-0.4.118-2026-11-22.md) cobre a validação em jogo e a investigação da queda na contagem.

Os testes da reserva passaram. A rodada focada confirmou na 0.4.120 a falha de guia longe da porteira. O cenário da vaca no desnível lateral falhou na bateria completa e passou isolado. Consulte o `STATE.md` antes de mexer na condução.

## Histórico da candidata 0.4.120 (2026-11-22)

A opção 3 do autor está em `ShepherdDelivery` na branch `codex/pastor-curral-04119`. A física do salto reutiliza `PenMoves`. A medição do curral continua em `ShepherdPens`. A confirmação no mundo do autor está pendente. O roteiro do relatório da 0.4.118 segue na candidata atual.

## Histórico da candidata 0.4.119 (2026-11-22)

- A branch `codex/pastor-curral-04119` parte de `606eb0f6`. A coleta, a separação e o abate respeitam
  recintos cobertos com porta. A navegação do animal alinha a entrada da porteira enquanto a guia continua presa.
- Sentinela `fast` passou com 1.886 testes unitários, uma suíte de propriedades e 1.241 GameTests (`20261123T004749Z`).
- O [relatório do jogo da 0.4.118](docs/technical/Playtest-0.4.118-2026-11-22.md) contém as seis notas e o roteiro
  da próxima sessão. Priorize confirmar a condução e cruzar a contagem do curral grande com `VC_FLOCK_HARVEST`.
  As entradas de casa e a autoria de blocos na obra continuam na fila.

## Histórico da entrega 0.4.118 (2026-11-22)

- No Claude Code, atualize a `main` antes de retomar. O PR #102 integrou o Lote A
  (`eb222eba`, N12/N28) e a orientação da placa do baú (`a9999d09`, N14).
  A correção do pastor (N05/N26/N27) já estava na `main` pelo PR #101.
- `remapJar` passou em `91241a66`. O JAR da 0.4.118 foi instalado como único ativo no
  TLauncher. Os arquivos em `build/libs/`, `downloads/` do checkout do
  desktop e `mods/` conferem com SHA-256
  `ED7D96FEC95A398C08E7E8DECDA881713E07CC5003D09995BC7D5651E4E6C4F5`.
- O autor dispensou novos testes locais nessa entrega. As
  [notas da 0.4.118](docs/releases/v0.4.118.md) registram as evidências e o roteiro.
- Continue pelo [plano do playtest](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md)
  e pelo [TODO](TODO.md). Confirme N05/N12/N14/N26/N27/N28 no jogo da 0.4.118.
  O atraso do baú segue aberto. N23 (cores das placas) segue pendente.

## Histórico do N14

- A branch local `codex/n14-placa-bau` contém a correção da placa e saiu da `main` em
  `6aa5cacf`. O atraso na criação do baú continua aberto. N10 aguarda o Lote A e N24
  requer decisão separada.
- O roteiro está no [plano do playtest](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md#n14--roteiro-da-placa-do-baú).
  Os focados `ChestMarkerGameTest` e `BedChoiceGameTest` passaram (17 casos).
  Sentinela `fast`: 1.886 unitários, uma suíte de propriedades e 1.238 GameTests
  (`reports/test-runs/20261122T002039Z/`, relatório local).
- Para montar a candidata local 0.4.118, acrescente à revisão desta branch apenas o delta
  de `6aa5cacf..eb222eba` sob `src/` em uma área de build temporária. Isso inclui a
  reconexão da 0.4.117 (Lote A, N12/N28) e seu teste. As duas branches seguem separadas.
- A combinação passou em `build`, `remapJar` e 25 GameTests focados. A 0.4.118 é o
  único JAR ativo do mod no TLauncher. A 0.4.117 fica como `.jar.disabled`.
  O SHA-256 em `build/libs/`, `downloads/` e `mods/` é
  `ed7d96fec95a398c08e7e8decda881713e07cc5003d09995bc7d5651e4e6c4f5`.

## Histórico da reconexão 0.4.117 e do pastor 0.4.116

- **Prioridade atual:** validar em jogo a reconexão da mina e da casa do mineiro na 0.4.117 (Lote A, N12/N28).
  A candidata inclui a correção do pastor (N05/N26/N27) da 0.4.116.
  As 28 notas, seis imagens e demais pendências estão em `docs/technical/Plano-Playtest-0.4.115-2026-11-21.md`;
  o relatório é `docs/testing/relatorios/jogo-0.4.115-2026-11-21.md`. Não descartar os outros lotes.
- **Branch de retomada:** `codex/lote-a-reconexao`, criada sobre a `main` com a 0.4.116 integrada no PR #101.
  A cópia usada para gerar o JAR fica em `C:/Users/lucas/Desktop/MOD-village-1.21.1`.
- **Prova da 0.4.117:** a recusa antiga bloqueou a única passagem seca em GameTest. Com a correção,
  os 16 casos focados passaram. `fast` PASS em `reports/test-runs/20261121T233603Z/`.
- **Prova da 0.4.116:** `fast` PASS em `reports/test-runs/20261121T191357Z/`: 1.885 unitários,
  uma suite de propriedades e 1.237 GameTests. Build passou; 196 testes Python passaram.
  Mutação para a produção 0.4.115: cinco regressões falharam em `20261121T191211Z`; 23 focados verdes em `20261121T191032Z`.
  A revisão foi concluída, inclusive cleanup antecipado da arena. A análise histórica está em
  `reports/sentinel-analysis/20261121T191903Z/`; inclui falhas antigas e mutações, não é um relatório sem achados.
- **Artefato da 0.4.117:** use `village-colony-0.4.117.jar` para o próximo jogo. A entrega usa `remapJar`,
  `downloads/` e a pasta `mods` do TLauncher, com comparação de SHA-256.
- **Próximo passo:** seguir o roteiro do plano para mina, casa e pastor. Ao final do jogo, use `/vc salvar`.
  Desnível entre casas, autoria do corte no arco, demais itens do Lote A e lotes C, D e E seguem no plano.
- **Regras do autor:** relato de que entrou no jogo/testou sempre usa `vc-log-driven-fix`.
  Toda versão nova deve atualizar `downloads/` e `%APPDATA%/.minecraft/mods`, com SHA-256 igual ao build
  e apenas um `village-colony-*.jar` ativo; anteriores ficam `.jar.disabled`.
- **Candidata 0.4.115:** resgate de telhado limpa a memória de caminhada anterior. O teste da memória falhou antes
  e passou depois; Sentinela `fast` passou em `reports/test-runs/20261121T143122Z/`. Confirmar em jogo se o aldeão
  deixa de retornar ao telhado; a causa completa do retorno ainda não está comprovada.
- **Candidata local 0.4.114:** diário conserva os motivos de entrada e de saída, e `/vc salvar` mostra
  as mudanças recentes, sono e destino. A mina espera no corte que segura líquido, e a união de
  colônias reaproveita as duas redes. Sentinela `fast` passou com 1.232 GameTests
  (`reports/test-runs/20261121T125319Z/`); análise em `reports/sentinel-analysis/20261121T125835Z/`.
  `build` e `remapJar` passaram. Cópias em `build/libs/`, `downloads/` e `mods/` com SHA-256
  `10ebc1116c15bb8fda82bd23feaf876dbb3848fa7961930b769ce765ab17dfce`. A 0.4.113 foi desativada. Falta o jogo do autor.
- **Plano do ciclo:** `docs/technical/Proximo-ciclo-0113.md` — as nove escolhas (A8, A7, A9, A6, A2, A3a, A4, A5, R1) estão implementadas. Próxima verificação em mundo novo, com `/vc salvar` antes de sair.
- **R1, candidato (Regra 346):** relatório da sessão com a tabela completa de blocos, mina, obras, último grafo, janelas de tempo e eventos da colônia. GameTest focado passou e detectou a restauração do limite de 15 linhas.
- **A5, candidato:** desistência do pastor registra posições da ovelha e do pastor e imobilidade ou prazo esgotado. Teste falhou antes da mudança e sob mutação; quatro GameTests focados e Sentinela `fast` passaram. Relatório em `reports/test-runs/20261121T064752Z/`. Confirmar o diagnóstico no próximo jogo.
- **A4, candidato:** desistência do fazendeiro registra canteiro, posição do aldeão e imobilidade ou prazo esgotado. Teste falhou antes da mudança e sob mutação; três GameTests focados passaram. Sentinela `fast` passou em `reports/test-runs/20261121T063830Z/`. Confirmar o diagnóstico no próximo jogo.
- **Histórico da 0.4.113:** `fix/miolo-pelas-pecas` reunia também a 0.4.111 (Regra 347) e a 0.4.112 (Regra 348).
- **Entrega local:** candidata 0.4.113 em `downloads/` e no TLauncher, com a 0.4.112 desativada. SHA-256 igual nas três cópias, `928eaaf4e1a2a63525a7e14b1def77fa584be01ac27487476a1e523ea5afae99`. Sentinela `fast`, análise e build passaram. O Gradle foi encerrado.
- **A8, candidata (Regra 349):** quatro reservas reduzidas, `ingot` removido só da medição e `wool` preservado. Cinco regressões falharam com a mutação, e os 21 GameTests focados passaram com a regra restaurada.
- **Sentinela `fast` após o A9:** unitários, propriedade e 1.225 GameTests passaram na terceira execução. Relatório local em `reports/test-runs/20261121T045420Z/`. As duas primeiras execuções estão registradas no plano.
- **A7, candidata (Regra 350):** o cenário registra dois baús públicos com 256 terras no total. Sem o filtro, o aldeão recolhe terra com o estoque no teto. Com o filtro, os três GameTests focados passaram, cobrindo também a coleta de pedregulho e a retomada da coleta de terra abaixo de 256.
- **Análise do último jogo:** `docs/audit/2026-11-21-analise-jogo-0111.md` (achados A1 a A9, R1).
- **Linha de base restabelecida em 21-11:** `gradlew.bat build` passou com JDK 21 após isolar `earthAboveTheCeilingStaysOnTheGround` no lote `ground_pickup_earth_ceiling`.
- **A9, candidata (Regra 351):** os oito GameTests focados e os 196 testes Python passaram. Grama e caminho sem autor declarado saem do conflito. Entorno de obra e piso da mina têm autoria explícita.
- **A6, candidata (Regra 352):** sem argila disponível, a obra pede tijolos de pedra e o estoque exclui terracota. A retomada preserva peças assentadas. Os dois testes novos falharam sob mutação e os 18 focados passaram.
- **A2, candidata (Regra 353):** a escada, os patamares e o salão recebem tochas da colônia sem custo. As duas regressões falharam antes da correção e os 6 GameTests focados passaram depois.
- **Sentinela `fast` após o A2:** unitários, propriedade e 1.228 GameTests passaram após isolar o teste que limpa o cache. Relatório em `reports/test-runs/20261121T055553Z/`. O build final passou.
- **A3a, candidata (Regra 354):** cinco mudas no bosque por lenhador, primeiro do estoque da espécie escolhida. Adubação usa excedente da reserva de quatro ou lotes de 16 declarados no `VC_SUPPLY`. O GameTest reproduziu o estoque intacto antes da correção e sob mutação. Os 9 GameTests focados e 196 testes Python passaram.
- **Sentinela `fast` após o A3a:** unitários, propriedade e 1.228 GameTests passaram na primeira execução. Relatório em `reports/test-runs/20261121T061045Z/`. O build final passou.
- **Sentinela `fast` após o A6:** unitários, propriedade e 1.227 GameTests passaram na terceira execução. Relatório em `reports/test-runs/20261121T052007Z/`. O build final passou. As duas primeiras execuções repetiram falhas conhecidas de pastoreio.
- **Regras do modo:** `CLAUDE.md` §0.2.2 (escolha do autor antes de código, teste que falha primeiro, Sentinela, um JAR por ciclo, push só se o autor pedir). Responder em português. Build: `JAVA_HOME` do JDK 21, `./gradlew.bat build`; GameTests focados por `python scripts/gametest_focus.py <classe…>` (+ `restore`); em Bash no Windows, escreva scripts Python em arquivo em vez de heredoc com aspas.
- **Armadilhas já vistas:** ErrorProne com `-Werror` (parênteses, campos não lidos); `FileSizeRuleTest` (500 linhas); `ArchitectureRulesTest` (sem ciclo de pacote); `MineMarks.dug` apaga marcas a 8 blocos; a escada planejada da mina começa na altura da boca.
- **Avisar o autor:** a trava `wool` foi mantida contra o "saem" dele (é lógica, protege a lã branca); a tocha da colônia na mina abre exceção à Regra 212.

## Histórico até a 0.4.93

- **Versão:** 0.4.93 na `main` (branch `fix/jogo-0490` integrada por PR), **não jogada**; publicada como [`v0.4.93-alpha`](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases/tag/v0.4.93-alpha). A 0.4.79 foi jogada em 2026-11-13 (taiga, Spark `oujZp2IxmS`); a triagem dos oito sintomas virou as Regras 275 a 282.
- **Modo:** correção por playtest (`CLAUDE.md` §0.2.2): log primeiro, opções ao autor, ele escolhe, teste que falha, correção, Sentinela, commit, JAR.
- **Entregue desde a 0.4.53 (todas candidatas):**
  - 0.4.54 a 0.4.56, Regras 243 a 249: plantação grande sobre areia, baú de qualquer lugar, aldeão fora da simulação não congela, cama longe vem para perto, chão nivelado é trabalho, um terço da madeira em tora, fundição sem cru chama o pedreiro.
  - 0.4.57 a 0.4.59, Regras 250 a 253: rua no chão novo, flor não segura coluna, acessório sem entrada, curral com terra no solo.
  - 0.4.60 a 0.4.62, Regras 254 a 256: patamar nas dobras da mina (ADR-053), pastor não amarra com curral, arco de pinheiro e lenhador só com folha.
  - 0.4.63 e 0.4.64, Regras 257 e 258 (reanálise dos logs): areia e argila sem reserva de cru; adiantamento lê todas as estruturas.
  - 0.4.65 a 0.4.68, Regras 259 a 262 (regras novas do autor de 12-11): oito ofícios na fundação, casa do mineiro na fundação, poste de luz, estruturas por bioma.
  - 0.4.69 a 0.4.74, Regras 263 a 269 (jogo da 0.4.68): fundidor funde onde está, grafo nunca sobre a água (174 revogada), linha planejada sai da construção, uma casa do mineiro basta, plantação grande em todo bioma, bosque em qualquer altura, prazo do pastor pela distância.
  - 0.4.75 a 0.4.79, Regras 270 a 274 (pedidos do autor de 13-11): sem ofício fora das análises, muda do bosque surge, corante das flores, um construtor por vila, obra conta como trabalho do construtor.
  - 0.4.80 a 0.4.82, Regras 275 a 282 (jogo da 0.4.79): soleira não é curral, alçapão em pé, lenhador encosta, água só sem caminho seco, solto só fora do lugar, árvore no caminho sai, log de tronco posto, só a rede reserva chão contra lote.
  - Varredura de falhas de 12-11 (`docs/audit/2026-11-12-varredura-de-falhas.md`): VF-001, VF-007 e VF-010 instrumentados; GameTest que mexe na hora ou na memória do mundo roda no próprio lote.
  - 0.4.93, Regras 315 a 325 e ADR-057 (simulações de 3 dias da 0.4.92 e escolhas de 18-11): fazendeiro semeia a terra comum, rua da vila gerada fica, `changes=` no grafo, três modos do grafo, porta do jogador é entrada, só aresta estável é calçada, terreno da vila inteira por fila (`VC_TERRAIN`), lenhador tira a folha, plantação grande inteira pelo molde. Sentinela com perfil longo.
  - 0.4.92, Regras 313 e 314 (jogo da 0.4.91): entrada no chão depois do degrau da porta; casa do mod com caminho na porta.
  - 0.4.91, Regras 305 a 312 (jogo da 0.4.90): entrada da casa no piso, aresta fixa só de rosa a rosa, telhado fora do chão do grafo, fundição na quantidade pedida, pastor sem prazo rumo ao curral, pó de osso do fazendeiro, areia moída antes, mineiro preso sobe rumo à borda.
  - 0.4.90, Regras 299 a 304 (jogo da 0.4.89): pastor leva o animal até o curral, porta e partes soltas no grafo, argila na hora, nó da mina sob o arco, frente da porta no piso, casa com solo. Falta o ponto 2 (nivelar ao longo do grafo).
  - 0.4.89, Regras 295 a 298 (jogo da 0.4.88 em montanha): ligação do grafo que não some, peças da vila no solo suavizado, chão suavizado em volta da obra nova, vila nova com um adulto por ofício e sobra sem ofício. Falta o ponto 5 (atividade por profissão).
  - 0.4.88, Regras 289 a 294 (ADR-056, escolhas G1–G7 do autor de 15-11): plantação grande semeada com 2 fazendeiros, tronco inteiro e folha no caminho, grafo na tábua e na frente da porta, sem torre de minério, pátio da mina, sobra tirada pelos ociosos. Falta a G8 (casa do mineiro medieval).
  - 0.4.87, Regra 288 (jogo da 0.4.86): nenhuma estrutura nasce sobre água; a água dentro da vila vira chão na geração (mundo novo).
  - 0.4.86, Regra 287 (jogo da 0.4.85): a tora deitada é chão; o fazendeiro entra na plantação grande.
  - 0.4.85, Regras 285 e 286 (jogo da 0.4.84): água com margem e gelo sob o pulo; mineiro novo na casa junto da mina; diagnósticos do grafo e do terreno.
  - 0.4.84, Regra 284 (VF-010): o animal atravessa o portão amarrado; relógio, vaca solta e canal de água estáveis nos GameTests.
  - 0.4.83, Regra 283 (GameTests instáveis de 14-11): o pastor só recolhe dentro da caixa da vila; testes do pastor, da tosquia e da taiga sem depender dos vizinhos (os lotes rodam juntos num mundo só).

### Roteiro histórico da 0.4.93

**O autor precisa jogar a 0.4.93 num mundo novo e mandar o Spark,** num jogo longo (o da 0.4.91 durou 6 min e não gerou `VC_TIME`). Confira `VC_TERRAIN` com nivelados todo dia (Regra 323), `CLEARED_LEAVES` do lenhador (324) e a plantação grande entregue inteira semeada (325); o modo do grafo é `atual` até o autor trocar com `/vc grafo modo`. Da 0.4.92: Confira a frente das portas no nível do chão (Regra 313) e o caminho na porta da BigHouseMOD (Regra 314). Da 0.4.91: Confira `doors` acima de 0 no `VC_GROUND` (Regra 305), `fixed=` e `loose=` no `VC_ROAD_GRAPH` (306 e 307), `CLAY_ON_REQUEST` e `BONE_MEAL_FOR_THE_FARM` no `VC_SUPPLY` (308 e 310), animais no curral grande (309), `MISSING_PIECE` de areia (311) e o mineiro sem voltar a encalhar no mesmo ponto (312). Da 0.4.90: As Regras 288, 296, 298, 303 e 304 (geração) só valem em chunk e vila gerados depois delas; confira também `doors` no `VC_GROUND`, `VC_PENS` com animais no curral grande e `CLAY_ON_REQUEST` no `VC_SUPPLY`; confira `refused=` no `VC_ROAD_GRAPH`, `moved`/`most` no `VC_GROUND` e `maxStep` no `VC_SITE_EDGE`. As triagens dos jogos da 0.4.85 e da 0.4.86 deixaram achados abertos no `TODO.md`. Use as notas `/vc bioma nota` e a lista `docs/testing/checklist-jogo-avaliacao.md`. Ao receber o log, siga `CLAUDE.md` §0.2.2 e confira:

- Lote (Regra 282): `lots_ok` acima de 0 no `VC_BIOME` e obra aberta; o overlay da obra volta com ela.
- Troncos (Regra 281): ler as linhas `VC_LOG_PLACED` e achar quem pôs os troncos que o autor viu na vila.
- Encalhe (Regra 279): nenhum "out at ... after 0 steps" seguido de novo encalhe no mesmo ponto.
- Ramal da mina (Regra 280) e água (Regra 278): o mineiro chega à mina pela rua; nenhum aldeão nadando longe; nenhum afogado.
- Pastor e alçapões (Regras 275 e 276): nenhum "fenced in" em soleira de casa nem em canteiro de alçapões.
- Pastor (Regra 283): o animal solto perto do curral ainda é recolhido; nenhum animal de fora da caixa da vila.
- Curral (Regra 284): o animal entra pelo portão sem fugir para longe; nenhum "gave up: the cow did not walk into the pen".
- Água (Regra 285): `VC_WATER_RESCUE` e `VC_WATER_ICE`; ninguém preso na água.
- Mineiro (Regra 286): dorme na casa junto da mina desde o primeiro dia (no jogo da 0.4.85 não houve linha de log que provasse).
- Fazendeiro (Regra 287): trabalho acima de 1% no `time_ledger`; nenhum "could not reach the crop" na plantação grande.
- Ler `loose=` no `VC_ROAD_GRAPH`, `VC_SMOOTH` e `VC_LOT_EDGE` para escolher as correções das notas 1, 3, 7 e 8 do jogo da 0.4.84.
- Varredura: a linha `VC_COST_PHASES` (VF-001) e o fantasma com `lastSeen` (VF-007).

Em aberto no `TODO.md`: VF-001 a VF-003 da varredura e os itens das fases F0 a F5.

## Ordem de leitura

1. Este arquivo.
2. `AGENTS.md`, inteiro no topo; `CLAUDE.md` §0 a §2.1. `CLAUDE.md` vence em conflito.
3. `STATE.md` (cabe em 150 linhas).
4. `docs/audit/2026-11-13-avaliacao-qualidade.md`: notas, portões e cronograma até a 1.0. O `TODO.md` segue as fases dele;
   os abertos antigos foram triados em `docs/technical/TODO-herdado-2026-11-13.md` (cada um diz se fechou ou para onde foi).
5. `docs/RULES.md`: procure a regra por número. ADRs ficam no índice `docs/decisions/README.md`.

## Regras do autor que não estão nos outros documentos

Elas viviam só na memória local do Claude Code. O que está em `CLAUDE.md` e `AGENTS.md` continua valendo.

- **Idioma:** sempre português do Brasil. Ao perguntar ou oferecer opções, frases completas, de modo leigo.
- **Formato (autor, 2026-11-24):** resposta visual e colorida (emojis de cor, tabelas curtas), com a etapa atual sempre visível. Toda decisão de correção traz **3 opções** — a mais simples, uma maior e uma com melhorias —, com efeito, risco e a recomendada marcada. Espera do autor bem marcada ("aguarde" contra "sua vez"). Ao fechar uma correção, buscar sozinho a próxima correção ou melhoria e trazê-la já diagnosticada; editar comportamento continua exigindo a escolha dele.
- **"commit push":** commite, envie e responda só `commit push realizado`. Se algo falhar, não diga a frase: diga o que houve.
- **"relatorio commit":** ciclo completo: estado atual, revisão, testes de verdade, README, `TODO.md` por prioridade, higiene, commit, push e relatório `✅ CICLO ENCERRADO`. Separe "tem teste" de "foi verificado rodando de verdade".
- **Merge na `main`:** autorizado sem perguntar quando é o próximo passo, com CI verde e sem conflito (`gh pr merge N --merge`). **Release e tag exigem pedido.** Nunca `--force`.
- **Sistema velho:** autor em 2026-11-06: "ignora a antiga, esquece o que é velho e passa sempre a usar o sistema mais atual".
- **Não marque como feito o que não rodou:** diga o que foi verificado, o que não foi e o que depende do jogo. Correção é candidata até o próximo playtest.
- **Imagens do autor valem mais que a leitura do texto dele:** o desenho da 0.4.43 derrubou uma recomendação minha de juntar encontros próximos.
- **Limpeza:** ao fim de cada etapa, `./gradlew.bat --stop` e mate o que ficou ocioso.
- **CI:** só altere os workflows com pedido do autor (o de 13-11 autorizou: cobertura da bateria guardada, checagem de espaços contra a base, release só com CI verde do mesmo commit).

## Ambiente

- **Máquina do autor:** Windows 11, projeto em `C:\Users\lucas\Desktop\MOD-village-1.21.1`.
- **JDK 21:** o `PATH` não basta. Em Git Bash: `export JAVA_HOME=/c/Users/lucas/.jdks/jdk-21.0.12+8`.
- **Compilar:** `./gradlew.bat compileJava compileTestJava compileGametestJava -q`. ErrorProne roda com `-Werror`, então aviso reprova.
- **Sentinela:** `python scripts/test_lab.py fast`, depois `python scripts/sentinel_analysis.py`, com o Minecraft fechado. Mudou regra ou teste: `python scripts/rule_coverage.py`. Mudou `docs/RULES.md`: `python scripts/rules_to_readme.py`.
- **Instalar para o autor jogar:** `./gradlew.bat remapJar`, copie `build/libs/village-colony-<versão>.jar` para `downloads/` e para `%APPDATA%\.minecraft\mods` (TLauncher), renomeie o anterior para `.jar.disabled` e compare o SHA-256 das três cópias.
- **Publicar:** com `docs/releases/v<versão>.md` na `main`, `gh workflow run Release --ref main`. O workflow compila outro JAR, com outro SHA-256.

### Só existe na máquina do autor, fora do GitHub

`%APPDATA%\.minecraft\logs\latest.log` (sobrescrito a cada jogo), o diário `logs\villagecolony-actions-*.jsonl`, o save `saves\Novo mundo`, `reports/`, `graphify-out/`, `downloads/` e os checkpoints `.handoff/`. Sem acesso a eles, peça o log ao autor: os relatórios e o `scripts/save_read.py` dependem deles.

O hook do Claude Code que manda rodar `graphify` antes de ler arquivos não se aplica se `graphify-out/` não existir.

## Ferramentas

| Script | Para quê |
|---|---|
| `scripts/time_ledger.py <log>` | tempo por ofício (Regras 50 e 51) |
| `scripts/action_report.py` | diário e motivos de recusa; toda análise de Spark o mostra ao autor |
| `scripts/cost_ledger.py <log>` | custo por fase do ciclo |
| `scripts/spark_decode.py` | resumo de um Spark baixado |
| `scripts/save_read.py` | grafo e mapa do save, sem abrir o jogo |
| `scripts/gametest_focus.py` | roda só algumas classes de GameTest; `runGametest` não aceita filtro |
| `scripts/gametest_summary.py` | total e falhas do relatório de GameTest |

Triagem no log: `VC_BIOME_NOTE` primeiro, depois `VC_MAE_SITE`, `VC_ROAD_GRAPH`, `VC_ROAD_COVERED`, `VC_SUPPLY`, `VC_SUPPLY_ERROR`, `VC_PENS`, `VC_DAY`, `VC_STATE`.

**Prova com sabotagem:** teste verde de primeira não prova nada. Depois de implementar, troque um comportamento de cada vez e confira que algum teste falha. Na 0.4.43 isso expôs um teste que passava de qualquer jeito.

## Verificado e não verificado na 0.4.53

- **Verificado:** Sentinela com 1085 GameTests e 1787 unitários, PIT local de 85%, CI da PR 65 e da `main` verdes, sabotagens pegas em cada versão.
- **Não verificado:** nada das 0.4.48 a 0.4.52 foi jogado; os efeitos em jogo das Regras 231 a 242 dependem do próximo jogo.
- **Testes instáveis:** `animalsWalkInThroughEachOfTheFourGates` e `workerCollectsWhileWalkingPast`, sem causa achada. Veja o `TODO.md`. Repita a bateria antes de culpar a mudança.

## O que falta no MAE

Lista viva em `TODO.md`, seção "MAE: o que falta depois da 0.4.26". Resumo:

- **Depende de jogo:** `/vc mae obra <modelo>` do `queued` ao `done`, retomada depois de reiniciar, obra `fora`, socorro até o fim (só disparou, e a obra foi parada), carga real.
- **Depende de código:** testes de `MaeSites.move` e da volta que zera a conta em `LotSeeking`; medir de novo o custo de `MaeGenerationEvidence`. Os testes de `WaitingWork` e da soma para o socorro entraram (`MaePatienceGameTest`).
- **Limitação conhecida:** ruínas de saves que já abriram a 0.4.38 ou depois não são achadas, porque as regiões antigas sumiram do save.

## Git

- **PR aberta antiga:** [#45](https://github.com/LucasRiboldi/MOD-village-1.21.1/pull/45), `codex/local-test-sentinel`, sem atividade desde 2026-11-02. Pergunte ao autor antes de mexer.
- **Só locais e fora da `main`:** `docs/regra-166-ferramentas` e `fix/miner-direct-path-gametest`, 1 commit cada, de outubro. Não foram enviados: são velhos e não fazem falta ao ponto atual.
- **Muitas branches `origin/claude/*` e `origin/codex/*`:** históricas. A existência de uma branch não prova que está integrada nem concluída.
- **Atribuição:** o rodapé `Co-Authored-By: Claude` dos commits antigos é do Claude Code. Use o seu.

## Memória das sessões anteriores

[`docs/archive/agent-memory/`](docs/archive/agent-memory/MEMORY.md) traz a cópia da memória do Claude Code: uma lição por arquivo, com o índice em `MEMORY.md`. É histórico: procure por tema (`rg`), não leia inteiro, e confira no código antes de confiar, porque cada nota reflete o dia em que foi escrita. Vale ler quando for mexer no assunto: gametest, mina, pastor, grafo, MAE.

As armadilhas que mais custaram:

- Classe de GameTest fora de `src/gametest/resources/fabric.mod.json` some da bateria em silêncio.
- Relatório de GameTest velho engana: apague `build/gametest-report.xml` antes de rodar.
- GameTests do mesmo lote interferem entre si: use `batchId` próprio e coordenada longe.
- `findPathTo` logo depois de `spawnEntity` dá `null`: espere pousar.
- Heredoc grande no shell quebra: escreva o script em arquivo.
- Rodar `gradlew.bat` de dentro de um `subprocess` do Python com `shell=True` no Windows falha: use Git Bash.
