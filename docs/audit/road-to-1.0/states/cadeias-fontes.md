# Cadeias: fontes cruas e quem fabrica o quê

Saída: `docs/audit/road-to-1.0/machine-readable/chain-sources.json` (5 biomas, 104 entradas em `direct`, 5 famílias em `crafting`, 27 em `appear`, `mod_recipes`, `max_route_depth` 5).
Árvore lida: working tree da branch `docs/road-to-1.0` (HEAD c9d7dc99). O campo `commit` do JSON ficou 5c807933 como pedido.

## Como extraí
1. Leitura direta do código (sem Gradle, sem jogo, sem graphify; está defasado).
2. Fonte de verdade das "fontes diretas": `BiomeConstructionSupply.directSourceInBiome` (:368-446). Só item que vira `ResourceType` (`MinecraftTypeAdapter.toResourceType`, :52-166) ou está em `DropIngredients` conta como fonte; o resto só por receita.
3. Receita: `SupplyRoutes.inBiome` (:21-82): fonte direta → "descascado" → `CraftingLookup.billFor` (crafting + stonecutting) → `smeltingInputsFor`. Profundidade 5 (:16). Execução usa `ColonySupply.RECIPE_DEPTH`=2 (:49).
4. Quem fabrica: `CraftFamily.of` (core/coordination, :44-72) decide o ofício pelo NOME do resultado (substrings). Não há lista de tipo de receita nem de material por ofício.
5. "appear": enum `SupplyException` (20 exceções, Regra 111) cruzado com `Supplies.record(` em todo o código; mais `BenchYield`, `PathSupport`, `WaterRescue`.
6. Geração do JSON por script (Python) para garantir validade; validado com `json.load`.

## Achados que mudam a simulação
- Madeira: o planejador só aceita como fonte a espécie da vila (planície carvalho; taiga/neve pinheiro; savana acácia; deserto carvalho só com árvore em alcance). O lenhador derruba qualquer espécie que exista em alcance, mas só tora.
- Pedra: cobblestone é fonte só fora do deserto; sandstone só no deserto (paleta). carvão, charcoal (mapeado como COAL), ferro cru e calcita: todo bioma.
- Superfície (fundidor): areia/cacto no deserto; argila, grama fora do deserto; gelo/bola de neve só em "snowy". Provas do mundo (`WorldEvidence`) abrem areia fora do deserto, argila no deserto, madeira no deserto.
- `SHEARED` (lã) e `SOIL_GATHERED` (terra, flores) são fechados no deserto pela regra.
- Fundidor: troca item no baú por `RecipeType.SMELTING` (sem blasting/smoking), sem combustível, sem fornalha (`SmelterWork.java:435`).
- Descascar tora: troca log→stripped no baú do carpinteiro, sem machado (`CraftingSteps.java:233`).
- Britador do pedreiro (mod): 2 pedregulho→1 cascalho, 2 cascalho→1 areia; rota de areia em qualquer bioma com mina.
- Aparecimento: qualquer peça sem entrega em 2 ciclos aparece no baú do construtor (ADR-040). Na prática nada trava a obra; o simulador deve separar "tem rota" de "só aparece".
- Corante e drops de bicho/inimigo aparecem imediatamente quando uma receita pede.

## Aproximações (INFERENCIA)
- Espécies físicas (birch, acacia no deserto, oak na savana) vêm da tabela do bosque fundacional, não de leitura do mundo.
- Minérios do mineiro (cobre, ouro, redstone, lápis, diamante, esmeralda, cascalho, granito...) = drop vanilla de tudo que a picareta abre; depende da profundidade; não são fonte para o planejador.
- Cores de lã além do branco: depende da cor das ovelhas; do contrário vem de lã branca + corante.
- Padrões de `crafting`: globs que aproximam as substrings de `CraftFamily`. A regra real é ordenada (override redstone/bookshelf/lectern; depois têxtil, fazenda, metal, alvenaria, senão madeira). O carpinteiro "aceita tudo" menos o que cai nas outras famílias.
- Chaves extras além das pedidas: `SHEPHERD`, `FARMER` em `crafting`; `also_crafts` no SMELTER (família metal); `allow_overrides`; `mod_recipes`; campos `note`, `biomes_physical`, `evidence` em `direct`.
- Faixas de linha (`a-b`) são aproximadas ao bloco lido; ClayOnRequest e AppearingPieces conferidos individualmente.

## Não lidos / pendentes
- `VillageFarmAnimals` (regra do coelho por bioma), `GroundPickup` (ovos/itens do chão), taxa de criação do pastor.
- Quantidades, reservas (`KEEP_RAW`, `StockReserve`, `BuildReserve`) e vazão: fora do JSON.
- docs de contexto (`estoque-logistica.md`, `prof-*.md`, `economia-jogador.md`) não foram abertos; tudo vem do código.

## Arquivo:linha consultados (principais)
- fabric/integration/BiomeConstructionSupply.java:43-447
- fabric/integration/SupplyRoutes.java:16-98; SupplySource.java
- fabric/integration/VillageBiomes.java:47-200; TreeSpecies.java:43-217; VillageForest.java:83-262; WoodNearby.java; WorldEvidence.java:22-36
- fabric/integration/DropIngredients.java:26-43; ColonySupply.java:40-362; CraftingLookup.java:65-396
- fabric/integration/CropPatch.java:88; PlantPatch.java:49-125; BiomeSoil.java:24-62
- fabric/adapter/MinecraftTypeAdapter.java:52-166
- core/type/ResourceType.java; Production.java; core/coordination/CraftFamily.java:19-100; SupplyException.java:12-37; FurnaceGoals.java; ColonyCycle.java:415-435
- core/worker/service/ProfessionRegistry.java:33-52; core/construction/model/VillagePalette.java:47-95
- fabric/work/TreeChoice.java:110-170; TreeHarvester.java:270-299; TreeLeftovers.java
- fabric/work/MinerHands.java:107-175; MineRock.java:102-107; BenchYield.java:33-124; MinerHaul.java
- fabric/work/SurfaceGatheringWork.java:240-300,340-370; SmelterGathers.java:55-142; SandGathering.java; ClayOnRequest.java:28-85; Crusher.java:33-145
- fabric/work/SmelterWork.java:425-475; SmelterAdvance.java:20-146; ValueGoods.java:44-150; FurnaceFeed.java
- fabric/work/CraftingWork.java:380-410; CraftingSteps.java:95-431; CraftStation.java:140-180; CraftsmanRequest.java:100-130
- fabric/work/FlockHarvest.java:41-60; ShepherdWork.java:341-400; ShepherdWoolGoods.java:35-70; ShepherdDyes.java:83-215; ShepherdFlock.java:70-86,343-352
- fabric/work/FarmerBakery.java:29-100; LargeFarmSeeds.java:55-98; BoneMealRound.java:58,275; BenchPassives.java:63,179-262
- fabric/work/BuilderMaterials.java:60-325; ConstructionSupplyDispatches.java:170-190; AppearingPieces.java; BuildClosing.java:38-127; UnreachablePieces.java:34-119; StuckPieces.java:47; PathSupport.java:90-103; WaterRescue.java:111-124; TaskProgressWatch.java:66-113; LocateFallback.java:84; VillageGrove.java:182,214; PostGrass.java:108; ChestSpawner.java:104; ModBenchBonus.java
