# Ficha — Estoque e Logística

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- Nome: Estoque e Logística (baús, retirada, depósito, fabricação por demanda, "aparecer" sem origem, telemetria de estoque).
- Pacotes: `fabric/integration` (baús e suprimento), `fabric/work` (ordens de estoque, cadeias), `core/coordination`
  (`SupplyException`, `CraftFamily`, `BlockReserve`), `core/storage/model` (`VillageChestRule`).
- Classes principais (linhas): `ColonyChests` 373, `VillageChests` 369, `ChestInventoryReader` 414, `ChestWithdrawer` 420,
  `ChestDepositor` 325, `ChestTransfer` 49, `ColonySupply` 362, `BiomeConstructionSupply` 447, `SupplyGapLedger` 114,
  `Supplies` 70, `ItemStock` 300, `ItemFlow` 168, `KeepLedger` 123, `BlockLedger` 198, `MaterialRequests` 55,
  `ConstructionSupplyDispatches` 242, `CraftsmanRequest` 161, `FurnaceFeed` 196, `PublicChests`, `DropIngredients` 44,
  `SupplyRoutes` 98, `SupplyException`.
- Total de tipos: ~28 classes no escopo.

## 2. Objetivo e responsabilidade
Dar à obra e aos ofícios o material de que precisam. A fonte de verdade são os baús do mundo (sem saldo em memória;
`ChestInventoryReader.java:283`). Quando a cadeia produtiva não entrega, uma lista declarada de exceções faz o item
aparecer no baú (Regra 111, ADR-028, ADR-034 §9). **Não é dele:** decidir o que construir (planejador), colher ou fabricar
(profissões), nivelar terreno.

## 3. Arquitetura interna
```mermaid
flowchart LR
  P[Profissões: lenhador, fazendeiro, mineiro, pastor, fundidor, carpinteiro, pedreiro] -->|deposit| CH[(baús do mundo)]
  CH -->|withdraw| B[Construtor: BuilderMaterials]
  B -->|falta| CSD[ConstructionSupplyDispatches.watch]
  CSD -->|2 ciclos sem progresso| BCS[BiomeConstructionSupply.stock*]
  B -->|receita de artesão| CR[CraftsmanRequest]
  BCS -->|deposit sem origem| CH
  BCS --> SGL[SupplyGapLedger jsonl]
  BCS --> SUP[Supplies VC_SUPPLY]
  CH <-->|Colony/PublicChests| PL[baús livres do jogador na caixa]
  CH --> IF[ItemFlow VC_FLOW] & BL[BlockLedger VC_BLOCKS] & KL[KeepLedger VC_KEEP]
```
- [FATO] `ColonyChests.nearestFirst` junta baús de trabalhador, baú da boca da mina e `VillageChests.around`
  (`ColonyChests.java:54-90`), ordenados por distância.
- [FATO] `ChestDepositor`/`ChestWithdrawer` são as portas e alimentam `ItemFlow` (`ChestDepositor:76-77,107`,
  `ChestWithdrawer:68,179,320`).
- [FATO] Pedido da obra: `BuilderMaterials.supply` (`BuilderMaterials.java:261`) decide entre profissão, `CraftsmanRequest`
  e `stockForConstruction`.

## 4. Métodos relevantes
| Método | Quem chama | O que faz | Efeito |
|---|---|---|---|
| `ColonyChests.nearestFirst` (`:54`) | ~todos | lista os baús da colônia por distância | só lê |
| `VillageChests.around` (`:151`) | `ColonyChests:88`, `PublicChests:38` | baús livres dentro da caixa da vila | cache 20 tiques |
| `ChestWithdrawer.withdraw` (`:53`) | `ColonyChests.withdraw`/`:196` | tira item do baú | muda inventário; `ItemFlow.out` |
| `ChestDepositor.deposit` (`:50,58`) | muitos | põe item com teto de compartimentos | muda inventário; `ItemFlow.in/refused` |
| `ColonySupply.take` (`:65`) | `BuilderMaterials:97,104`, `BlockShaping:473` | tira 1 item, **fabrica na hora se faltar** | retira de baús; `craft` instantâneo |
| `ColonySupply.stockToward` (`:102,116`) | `CraftingSteps:221`, `ItemStock:181`, `FurnaceFeed:159` | fabrica até a meta | `craft` instantâneo no baú |
| `ColonySupply.craft` (`:153`) | `take`, `stock*` | consome ingredientes, deposita resultado, sem aldeão | `:195-203` (o depósito em `:203`) |
| `ColonySupply.appear` (`:276`) | `makeWhatIsMissing` (`:233`) | deposita drop automático | **cria item**, `Supplies.record(AUTOMATIC_DROP)` |
| `BiomeConstructionSupply.stockFor` (`:263`) | `stockAfterEmptySearches`, `stockForCraftsman` | deposita a peça/ingrediente sem rota | **cria item**, `SupplyGapLedger.report` |
| `ConstructionSupplyDispatches.watch` (`:143`) | `renewForCycle` | conta ciclos sem entrega e dispara `stockForConstruction` (`:184`) | **cria item** no baú do construtor |
| `ItemStock.openOrders` (`:116`) | ciclo da colônia | abre ordens de estoque "um pouco de tudo" (reserva por classe) | tarefa de fabricação |
| `FurnaceFeed.askTheMason` (`:48`) | fundidor | pede ao pedreiro o cru da fornalha | tarefa |
| `ChestTransfer.bring` (`:26`) | `stockFor` | traz de outro baú antes de criar | move item |

## 5. Estados
- [FATO] Não há estoque em memória; o estado é o inventário dos baús. Cache de varredura: `VillageChests.cache` (`:106`),
  invalidado por evento de bloco-entidade.
- [FATO] Memória, fora do save: contador por peça em `ConstructionSupplyDispatches` (`:~55`, "não vai para o save", javadoc `:21`),
  `ItemFlow`, `KeepLedger`, `BlockLedger`, `Supplies`.
- [FATO] Em disco só os relatórios: `supply-gaps.jsonl` (`SupplyGapLedger`), linhas `VC_SUPPLY/VC_FLOW/VC_BLOCKS/VC_KEEP`.
- [FATO] `BiomeConstructionSupply.TREE_WAIT_ATTEMPTS` vai e volta do save (`restoreTreeWaitAttempts`, `:137`).

## 6. Entradas e saídas
- Lê: inventários de baús (`ChestBlockEntity`) em chunks carregados; planta da obra; receitas (`CraftingLookup`); bioma.
- Escreve: itens nos baús; `ItemEntity` no chão quando não cabe; logs e `supply-gaps.jsonl`.

### Quais baús do jogador entram (VC-FEATURE-0001)
[FATO] `VillageChests.around` (`VillageChests.java:151-193`) devolve todo `ChestBlockEntity` que esteja:
1. na caixa da vila medida e na janela de altura das camas (`isInside`, `:266-267`, `:224-227`); sem caixa, em raio e **só dentro de
   casa** (`isIndoors`, `:314,357`);
2. fora do baú privado de cama (`VanillaBedChests.isPrivateBedChest`, `:267,329`);
3. fora dos baús reivindicados por trabalhador (`claimed`, `:157-163`) e fora da BigHouseMOD (`:183`);
4. **sem nome** ou com nome padrão: `VillageChestRule.mayTake` (`:187`). Nomes padrão em `VillageChestRule.java:42-45`
   ("chest", "baú", "large chest", "trapped chest"…).

**Opt-out:** [FATO] único é nomear o baú numa bigorna (javadoc `VillageChests.java:16-17`; `VillageChestRule.mayTake`).
Não existe comando, config nem marca por jogador. [FATO] Barril não é varrido (`scan` só testa `ChestBlockEntity`,
`:266,304`; busca por `BarrelBlockEntity` em `fabric/` não acha nada), embora `DEFAULT_NAMES` liste "barrel"/"barril"
(`VillageChestRule.java:45`): entrada morta. [FATO] A colônia **retira e deposita**: `ColonySupply.take`/`craft` usam
`nearestFirst`; `PublicChests.store` (`PublicChests.java:52`, Regra 143) deposita sobra de lenhador, mineiro, pastor e
coleta nos mesmos baús livres (`MinerHaul:116,151`, `TreeFelling:229,270,322`, `Cuttings:33`, `VillageHelpers:138`).
Regra 45 e 243 documentam o comportamento. **Veredito:** é decisão de produto registrada, não bug; falta opt-out além da bigorna
e falta aviso ao jogador. [INFERÊNCIA] baú de armazenagem do jogador sem nome dentro da vila é esvaziado por obra.

## 7. Dependências
- Depende de: `BlockProtection` (`isVillageOriginal`, `isColonyBuilt` em `VillageChests.isIndoors`), `BigHouseFoundation`,
  `VanillaBedChests`, receitas do jogo, `ProfessionRegistry`, `ActionJournal`.
- Dependem dele: construção (`BuilderMaterials`, `WaitingWork`), todas as profissões produtoras, telemetria
  (`scripts/flow_report.py`, `stock_report.py`).

## 8. Regras
| Regra | Título curto | Citada no código |
|---|---|---|
| 45, 243 | Baús da colônia = todos da vila; baú de qualquer lugar | `VillageChests`, `ColonyChests` |
| 111 | Suprimento excepcional só pela lista declarada | `SupplyException:7` |
| 143 | Baú público enche um antes do seguinte | `PublicChests` |
| 132 | Passivas da bancada (dobro de minério etc.) | `BenchYield`, `BenchPassives` |
| 148 | Obra nunca largada meio pronta (surge o que falta) | `BuildClosing` |
| 294 | Ociosos tiram a sobra (e guardam no baú) | `StrayBlocks` |
| 301, 308, 381 | Argila/areia/cacto aparecem sob pedido | `ClayOnRequest`, `SupplyException:31-36` |
| 342, 343 | `VC_BLOCKS`, `VC_KEEP` | `BlockLedger`, `KeepLedger` |
| 344 | `VC_FLOW` | `ItemFlow:3` |
| 340, ADR-062 | Reserva por classe | `ItemStock:12`, `StockReserve` |
| 40, ADR-040 | Despacho físico e 4 tentativas | `BiomeConstructionSupply:96-113` |

## 9. Testes
- Unitários: `VillageChestRuleTest`, `ChestSlotCapTest`, `SupplyExceptionTest`, `BlockLedgerTest`, `KeepLedgerTest`,
  `StockCeilingTest`, `AdvanceStockTest`, `MasonStockTest`, `CraftFamilyTest`, `ChestSurveyCoverageTest`,
  `BiomeConstructionSupplyClockTest`, `MaterialRequestTest`.
- GameTests: `VillageChestsGameTest`, `VillageChestReachGameTest`, `PublicChestsGameTest`, `PublicChestPlacementGameTest`,
  `ColonyChestSurveyGameTest`, `ItemFlowGameTest`, `ItemStockGameTest`, `StockWholeOrderGameTest`,
  `BuilderMaterialsGameTest`, `FurnaceFeedGameTest`, `NaturalSupplyGameTest`, `ClayLoopGameTest`,
  `ProfessionChestOverflowGameTest`, `BlockLedgerGameTest`.
- [NÃO COBERTO] Nenhum teste prova que o item natural **nunca** aparece em produção (§10 item 1). Nenhum teste de opt-out do
  jogador além do nome.

## 10. Riscos, problemas e conflitos
1. **Guarda "o natural nunca aparece" não está ligada.** [FATO] `BiomeConstructionSupply.isNatural` (`:158`) só é chamada por
   `NaturalSupplyGameTest:28,32`; nenhuma classe de produção a consulta. ADR-028 §5 e ADR-034 §9 dizem que tora, pedra, terra,
   areia, lã e trigo "só vêm das profissões". `stockForConstruction` (`ConstructionSupplyDispatches:184`) faz aparecer
   qualquer item de bloco travado por 2 ciclos. S3.
2. **Regra 381 contradiz ADR-034 §9** [FATO]: areia aparece sob pedido (`SupplyException.SURFACE_ON_REQUEST`, `:35`), e a ADR-034
   lista areia entre o que "só vêm das profissões". Regra 381 está "Candidata" e não há ADR que emende. Idem argila (301; a
   `isNatural` trata argila como natural, `:176`). S2.
3. **Drift de números** [FATO]: ADR-034 diz "3ª tentativa"; código tem 4 (`BiomeConstructionSupply:103`); comentário de
   `BuilderMaterials` diz "quatro despachos" enquanto `DISPATCHES_BEFORE_STOCKING=2` (`:113`). S1.
4. **Criação sem origem fora da lista Regra 111/`VC_SUPPLY`** [FATO]: `BenchYield:62-81` (dobro de minério, ferramenta extra,
   pedregulho extra) e `BenchPassives:207` (pó de osso da composteira, conserva) não gravam `Supplies.record`; Regra 132 as
   autoriza, mas nenhuma ADR. `PathSupport:102` põe terra sem origem e só loga (não grava `Supplies`). `ClimbOut:262` e
   `WorkerEquipment:167` estão em ADR-034 §9 mas fora do enum. S2.
5. **`ColonySupply.craft` fabrica sem aldeão nem tempo** [FATO] (`:195-203` (o depósito em `:203`)), chamado dentro de `take` pelo construtor
   (`BuilderMaterials:97,104`). Contorna a cadeia de ofícios quando há ingredientes nos baús. [INFERÊNCIA] é de propósito
   (ADR-028 §4: "o que tem cadeia usa a cadeia"), mas o limite exato não está em teste. S2.
6. **Baús do jogador** (VC-FEATURE-0001, §6). Sem opt-out além da bigorna; `PublicChests.store` também enche baú dele. S3.
7. **Entrada morta** `barrel` em `DEFAULT_NAMES` (§6). S1. [FATO]
8. **Cobertura de aparecer**: `ClayOnRequest`/areia só valem para "pedido de obra"; fora disso aparece via `stockFor`. [NÃO VERIFICADO] se os
   dois caminhos podem criar o mesmo item duas vezes no mesmo ciclo.

### Pontos de "aparecer" (criação sem origem física) e autorização
| Ponto (classe:linha) | Enum `SupplyException` / registro | O que cria | ADR autorizador |
|---|---|---|---|
| `BiomeConstructionSupply:283,301,354` | `MISSING_PIECE` (Regra 51) + `SupplyGapLedger` | peça/ingrediente sem rota | ADR-028 (contexto), ADR-034 §9, ADR-040 |
| `ConstructionSupplyDispatches:184` | `SupplyGapLedger` | peça travada 2 ciclos | ADR-040; **sem guarda de natural** |
| `ColonySupply:276-290` | `AUTOMATIC_DROP` (41) | corante, linha, drops de bicho | ADR-028 §3, ADR-034 §9 |
| `BuilderPlacement:136`, `BuriedPieces:85`, `LargeFarmSeeds:136` | `SHAPED_GROUND` (69) | canteiro/água/caminho/cultivo no local | ADR-028 (caminho 1); lava nunca |
| `BuilderPlacement:226` | `APPEARING_PIECE` (88) | terracota, feno, argila, gelo, neve | só Regra 111; sem ADR |
| `UnreachablePieces:79`, `StuckPieces:47`, `BuilderPlacement:329` | `UNREACHABLE_PIECE` (86), `STUCK_PIECE` (113) | peça posta no lugar | só Regra 111; sem ADR |
| `BuildClosing:93-95` | `END_OF_BUILD` (148) | tudo que falta, qualquer item, para fechar a casa | só Regra 148/111; sem ADR |
| `LotTerraform:159`, `SiteSurroundings:102`, `UnderPieceFill:73`, `BuilderPlacement:163` | `FOUNDATION_GROUND` (90) | chão do bioma | ADR-045 (MAE), ADR-059 |
| `ChestSpawner:104` | `CHEST_FOR_A_WORKER` (96) | baú ao lado da cama | só Regra 96; sem ADR |
| `VillageFarmAnimals:81` | `FOUNDING_ANIMALS` (102) | 8 animais na fundação | só Regra 111; sem ADR |
| `PostGrass:108` | `GRASS_FOR_THE_SHEEP` (103) | bloco de grama | só Regra 111; sem ADR |
| `ShepherdFlock:352` | `ANIMAL_FEED` (117) | ração do par | só Regra 111; sem ADR |
| `TaskProgressWatch:108` | `WAITED_TOO_LONG` (128) | produto da tarefa largada | só Regra 111; sem ADR |
| `VillageGrove:182` | `GROVE_SAPLING` (271) | muda do bosque | ADR-055 item 10 |
| `ShepherdDyes:214` | `FLOWER_DYE` (272) | corante sem flor | ADR-055 |
| `LargeFarmSeeds:98` | `SEED_FOR_THE_FARM` (289) | 16 sementes | ADR-056 G2 |
| `ClayOnRequest:76` | `CLAY_ON_REQUEST` (301) | argila para obra | só Regra 301/308; sem ADR |
| `BoneMealRound:275`, `VillageGrove:214` | `BONE_MEAL_FOR_THE_FARM/GROVE` (310, 354) | pó de osso | só Regra; sem ADR |
| `ClayOnRequest:76` | `SURFACE_ON_REQUEST` (381) | areia e cacto | só Regra 381; **conflita com ADR-034 §9** |
| `WorkerEquipment:167` | — (fora do enum) | ferramenta inicial | ADR-034 §9 |
| `BigHouseFoundation`, `VillageFoundation` | — | BigHouseMOD e adultos | ADR-034 §9 |
| `ClimbOut:262` | — | pedregulho do preso | ADR-034 §9 |
| `TreeNursery:166-179` | — | terra enraizada e muda | ADR-028 (caminho 3) |
| `BlockShaping.isShapedFromTheGround` | `SHAPED_GROUND` | bloco sem item | ADR-028 (caminho 1) |
| `BenchYield:62-81` | — | dobro, ferramenta, pedregulho | só Regra 132; sem ADR; sem `VC_SUPPLY` |
| `PathSupport:102` | — (só log) | terra sob caminho | sem ADR; sem `VC_SUPPLY` |

### Cadeias produtivas (quem produz o que a obra pede)
[FATO] `Production` → tarefa (`ColonyCycle.java:424-432`) → profissão: `HARVESTED` lenhador; `FARMED` e `SOIL_GATHERED`
fazendeiro (`ProfessionRegistry:49`); `MINED` mineiro; `SURFACE_GATHERED` fundidor (`ProfessionRegistry:45`: areia, argila, cacto, gelo);
`SHEARED` pastor; `CRAFTED_WOOD` carpinteiro; `CRAFTED_STONE` pedreiro; `SMELTED` fundidor. Sem produtor por ofício:
drops de bicho/inimigo e corantes (nenhuma profissão caça ou tinge, `DropIngredients:3-12`), que **só existem por aparecer**.
Fora do `ResourceType`, o item entra por receita (`CraftingLookup`) e `SupplyRoutes.inBiome` (`:35-75`).
[NÃO VERIFICADO] Lista completa de itens de planta sem produtor nem receita; precisa varrer `blueprints` contra
`SupplyRoutes` (cabe à fase 4).

## 11. Limitações desta ficha
- Não li `ChestInventoryReader`, `ChestSpawner`, `VillageFoundation`, `WorkerEquipment`, `SmelterWork`, `CraftingSteps` por inteiro.
- Linhas marcadas `~` são aproximadas e devem ser reconferidas. A tabela de "aparecer" vem de `Supplies.record` e de `ChestDepositor.deposit` achados por grep, sem rastrear cada chamador.
- Ordem de grandeza de uso (quantos itens aparecem por jogo) não medida: precisa dos `VC_SUPPLY` de um playtest.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Decidir e registrar em ADR a lista de itens que podem aparecer (reconciliar ADR-034 §9 com as Regras 301, 381, 148 e 132).
2. `isNatural` ligada a `stockFor`/`stockForConstruction` com teste que falha se tora/pedra/terra/areia/lã/trigo aparecer
   (ou a ADR muda e a guarda sai).
3. Todo ponto da tabela "aparecer" grava `Supplies.record` ou está declarado como fora da lista; `grep "ChestDepositor.deposit"`
   sem `Supplies.record` só em caminhos de conservação.
4. VC-FEATURE-0001 decidido: opt-out documentado ao jogador (nome de bigorna na ajuda do jogo) ou comando/gamerule.
5. `./gradlew test runGametest` verde nos testes de §9; num playtest, `VC_FLOW` com "por fora" explicável e `VC_SUPPLY` só
   com exceções da lista.
