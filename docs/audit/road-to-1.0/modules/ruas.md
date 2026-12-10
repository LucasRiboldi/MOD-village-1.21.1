# Ficha — Ruas

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- **Nome:** Ruas (grafo de ruas, três modos de montagem, calçada, extensão da rua, índice de ruas).
- **Pacotes:** `core/construction/model`, `data/save`, `fabric/work`, `fabric/integration`, `fabric/command`, `fabric/overlay`.
- **Classes principais (15):** `RoadGraphMode` (47 linhas), `RoadGraphRefresh` (499), `RoadGraphBuilds` (176), `RoadLines` (472),
  `RoadRegions` (181), `NeighborhoodRoads` (97), `NeighborhoodRoutes` (68), `RoadGraphStore` (159), `RoadGraphSave` (215),
  `RoadShape` (297), `StructureFronts` (283), `RoadIndex` (497), `RoadNetwork` (190), `PathPaving` (373), `WorldPathTerrain` (310).
- **Satélites:** `RoadGraphMigration` (118), `RoadPaving` (336), `RoadExtension` (490), `RoadGrowthPlanning` (209), `PlannedPaths` (39),
  `PathProposals` (63), `PathLinks` (61), `CorridorCut` (185), `GraphModeCommand`, `GraphModeSavedData`, `RoadStability`, `RoadSettling`.
- **Total de tipos:** ~40 nesta ficha [INFERÊNCIA: contado pela lista; total exato em `machine-readable/classes.csv`].

## 2. Objetivo e responsabilidade
Lê os caminhos da vila, monta um grafo de nós e arestas, e entrega às mãos do aldeão só o que calçar (Regras 214, 322, 390).
Também mantém o índice de ruas que o lote usa e faz a rua crescer quando falta lote (Regra 15).
**Não é dele:** o plano de alturas (Zelador, Regra 364), a escolha da obra (ficha Construção), a tarefa do aldeão.

## 3. Arquitetura interna
```mermaid
flowchart LR
  T[RoadGraphRefresh.tick] --> S[varredura + StructureFronts.read + RoadShape]
  S --> B[RoadGraphBuilds.build :54]
  B -->|ATUAL| RL[RoadLines.build]
  B -->|REGIOES| RR[RoadRegions + RoadLines]
  B -->|VIZINHANCA| NR[NeighborhoodRoads + NeighborhoodRoutes]
  B --> ST[RoadGraphStore.update]
  B --> PL[offerRepair -> PathLinks]
  PL --> PP[PathPaving.step/pave]
  EX[RoadExtension/RoadPaving.growByRoads] --> IDX[RoadIndex/RoadNetwork]
```
- [FATO] Três modos: `ATUAL`, `REGIOES`, `VIZINHANCA` (`core/construction/model/RoadGraphMode.java:14-20`).
  Só `RoadGraphRefresh` escreve o grafo; a escolha do modo é por mundo, em `GraphModeSavedData` (`data/save/GraphModeSavedData.java:19`).
- [FATO] **Padrão: `ATUAL`** (`GraphModeSavedData.java:19`, e `:49` cai em `ATUAL` se o NBT for ilegível).
- [FATO] `RoadGraphBuilds.build` despacha por `switch` (`fabric/work/RoadGraphBuilds.java:54-65`); os três devolvem o mesmo `RoadLines.Result`.
- [FATO] A releitura é por colônia, a cada `SOON = 600` ticks, só se a colônia está ativa e atendida (`RoadGraphRefresh.java:61,151`).

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `RoadGraphRefresh.publish` (`fabric/work/RoadGraphRefresh.java:287`) | `advance` ao fim da varredura | Monta o grafo pelo modo (`:375-379`), grava, publica a rede, cresce pontas | Escreve no `RoadGraphStore`; `RoadNetwork.publish` |
| `RoadGraphBuilds.build` (`RoadGraphBuilds.java:54`) | `publish` | Despacha `ATUAL`/`REGIOES`/`VIZINHANCA` | Memória por colônia (`PRINTS`, `ROUTES`, `STABILITY`) |
| `RoadGraphBuilds.stableSteps` (`:129`) | `publish` | Só aresta estável (Regra 322); se há `ROUTES`, só travado (`lockedSteps:153`, Regra 390) | Nenhum |
| `RoadGraphRefresh.modeChanged` (`:114`) | `GraphModeCommand.set:84` | Limpa plano, turnos, memória de modos | Estado em memória apagado |
| `RoadGraphStore.update` (`data/save/RoadGraphStore.java:42`) | `RoadGraphRefresh.update` | Grava o grafo, preserva trava de trecho e rotas; recusa versão futura | Marca o save como sujo |
| `PathPaving.step` (`fabric/work/PathPaving.java:~159`) | tick do calçador | Anda até a coluna, derruba árvore, calça um passo | Escreve bloco; `GroundKeeper.paved` |
| `PathPaving.layStep` (`:254`) | `layAndRecord:236` | Recusa coluna `blocked` ou fora de `MAX_FILL`/`MAX_CUT` | Nenhum até `pave` |
| `PathPaving.pave` (`:272`) | `layStep` | Valida tudo antes da 1ª escrita (`:279-296`), corta/aterra, põe o piso | `setBlockState`, `RoadIndex.remember`, `markLaid`, `EditLedger` |
| `RoadPaving.growByRoads` (`fabric/integration/RoadPaving.java:144`) | `ColonyCycleRunner:193` | Cresce os limites da vila por cadeia de caminho fora da caixa | `VillageColonyMod.reportGrowth` |
| `RoadPaving.refusalOfTheGround` (`:192`) | `RoadExtension`, `refusalAt` | Recusa bloco original da vila e obra do mod (`isColonyBuilt`, `:203`) | Nenhum |
| `CorridorCut.cut` (`fabric/work/CorridorCut.java:49`) | `SiteOpening.pavePathTo:432` | Abre o corredor na encosta do lote recuado | Escreve terreno; guarda itens cortados |
| `RoadGraphMigration.usable/firstFloor` (`fabric/integration/RoadGraphMigration.java:87,103`) | `RoadGraphRefresh:231,318` | Piso utilizável da coluna | Nenhum |

## 5. Estados
- **Modo:** `ATUAL` ⇄ `REGIOES` ⇄ `VIZINHANCA`, só por `/vc grafo modo` (`GraphModeCommand.java:57-85`); troca zera memória (`modeChanged:114-122`).
- **Aresta (modo 3):** `RoadEdgeState` com `PLANNED`, `LOCKED`, `PAVED` (`RoadEdgeState.java:9-13`) e outros; só `LOCKED` e `PAVED` chegam a quem calça (`RoadGraphBuilds.java:153-166`).
- **Persistido:** grafo, trava de trecho (`settled`), rotas, colunas calçadas pelo mod (`roadLaid`, Regra 390), modo. Versão do payload: `CURRENT = 1` (`RoadGraphSave.java:23`); versão futura é recusada (`RoadGraphStore.java:43`).
- **Em memória:** impressões por quadrado, estabilidade, plano de calçada (`PathLinks`), `PlannedPaths`, varreduras em curso.

## 6. Entradas e saídas
- **Lê:** blocos de caminho da caixa da vila, portas e portões (`StructureFronts`), plantações (`RoadShape`), obras (`WorldPathTerrain`), eventos de bloco mudado (mixin → `RoadRegionEvents`), mina (`MineMouths`).
- **Escreve:** grafo no save, `RoadNetwork` (índice), `PathProposals`, fila de calçada (`PathLinks`), blocos de caminho/terra (`PathPaving.pave`), linha `VC_ROAD_GRAPH` (`RoadGraphRefresh.java:~455`).

## 7. Dependências
- **Depende de:** `BlockProtection`, `LotGround`, `VillageRoad`, Zelador (limpeza e troca, `PathTrim`), mina (`MineYard`, `MineMouths`), Colônia (limites).
- **Dependem dele:** Construção (índice de ruas para o lote, `BuildSiteScanner:205`; `RoadExtension.isGrowing` em `LotSeeking:~127`), Overlay (`RoadMapSync`), Zelador, Mineiro (casa e entrada).

## 8. Regras
| Regra | Título curto | Onde o código cita |
|---|---|---|
| 214 | Quem decide o caminho é o grafo; trecho traçado vale até calçar | `PlannedPaths:13`, `PathLinks:13`, `RoadGraphRefresh:~420` |
| 216 | Linhas do grafo viram a rede | `RoadNetwork`, `RoadGraphRefresh` (`publishNetwork`) |
| 225 / 306 | Trava de dias; só no modo atual | `RoadGraphBuilds` (javadoc de `build`), `RoadSettling` |
| 242 | Caminho sem marca volta ao solo | `PathTrim`, `RoadGraphRefresh:~405` |
| 264 | Nada se calça sobre a água | `PathPaving.isOverWater:~211`, `RoadLines` |
| 295 | Coluna recusada sai da busca | `WorldPathTerrain:~63`, `RoadLines` |
| 319 / 320 | Quadro sujo só em 2 releituras; ligação guardada só refeita se cruzada | `RoadRegions`, `RoadGraphBuilds:71,85` |
| 322 | Só aresta estável é calçada | `RoadGraphBuilds:129` |
| 364 | Terreno só pelo Zelador e obra nova | `PathPaving:~278` ("Regra 334": piso do jogador); ver VC-CONFLICT-0003 |
| 388 / 389 | Rotas no save; malha de cidade (modo 3) | `NeighborhoodRoads`, `RoadGraphBuilds:85-88` |
| 390 | Só calça o travado; só sai o que a colônia pôs | `RoadGraphBuilds:153`, `PathPaving.pave` (`markLaid`, `:~308`), `RoadGraphStore.markLaid:105` |
| 140 | Rua de 3 de largura | `RoadExtension`, `RoadPaving` |
Observação [FATO]: "citada" não prova "implementada".

## 9. Testes
**Tabela de testes por modo de grafo**
| Modo | Unitários (`src/test`) | GameTests (`src/gametest`) | Veredito |
|---|---|---|---|
| `ATUAL` (padrão) | `RoadLinesTest` (24), `RoadLinesDoorsTest`, `RoadStabilityTest`, `RoadSettlingTest`, `GraphStabilityTest`, `RetiredSpursTest`, `RoadGraphTest` | Sem teste que fixe o modo. `RoadRulesGameTest` (10), `GraphOnlyPathsGameTest` (7), `GraphStabilityGameTest` (3), `EntrancesAtTheDoorGameTest` (10), `StructureEntrancesGameTest` (8), `BigHouseEntranceGameTest` (3) chamam `RoadGraphRefresh.publish/scanNow` e herdam o modo do save (padrão `ATUAL`) [INFERÊNCIA] | Testado, por herança do padrão |
| `REGIOES` | `RoadRegionsTest` (17) | **Nenhum.** Só `RoadRegionEventsGameTest` testa o aviso por evento que alimenta os modos 2 e 3 | Mantido no código, **sem GameTest** |
| `VIZINHANCA` | `NeighborhoodRoadsTest` (4), `CityStreetsTest` (6), `RoadEdgeStateTest` (3), `LockedStepsTest` (1), `PlannedGraphEdgesTest`, `RoadGraphSaveTest`, `RoadGraphStoreTest` | `PlannedGraphReopenGameTest` (1): fixa `VIZINHANCA` (`:52`), restaura no `finally` (`:84`) | Testado, só **1** GameTest |
Comum: `RoadGraphModeTest` (2, nomes e cores), `RoadMapRunsTest` (2), `RoadGraphMigrationGameTest` (inspeção do legado), `RoadExtensionGameTest` (14), `PathPavingTest`, `PathNetworkGameTest`.
[FATO] `grep` de `RoadGraphMode.`/`modes.set` em `src/gametest` e `src/test` só acha `PlannedGraphReopenGameTest` e `RoadGraphModeTest`: nenhum teste liga `REGIOES` e nenhum compara os três modos sobre a mesma entrada.
**Não coberto:** pavimento sobre obra aberta (nenhum teste usa `WorldPathTerrain.blocked` com obra aberta; só mina `MineYardGameTest:129-142` e coluna recusada `GraphFloorGameTest:208`); troca de modo a quente com colônia ativa em GameTest.

## 10. Riscos, problemas e conflitos
- **VC-CONFLICT-0001 — DESCARTADO como falha efetiva do calçador; vira lacuna residual** (consta em `../08-FINDINGS.md`).
  `BlockProtection.mayBuildOver` de fato não consulta obra aberta (`fabric/integration/BlockProtection.java:96-100`), enquanto `isColonyBuilt` (`:138-146`) a inclui via `isOpenSite` (`:155-167`).
  Mas o guarda existe antes do `pave`: `PathPaving.layStep` chama `terrain.blocked(x,z)` (`PathPaving.java:256`);
  `WorldPathTerrain.readBlocked` bloqueia a coluna dentro da pegada da obra aberta (`WorldPathTerrain.java:299-305`, fonte `CONSTRUCTIONS.openOf` no construtor, `:48`)
  e é recriado a cada passo, então não envelhece. A coluna do eixo é a única que o calçador escreve (`layStep:254-264`). O outro escritor, `RoadPaving.refusalOfTheGround`, usa `isColonyBuilt` (`RoadPaving.java:203`), que inclui obra aberta.
  `mayBuildOver` fica sem a pergunta de obra de propósito: "a obra não se protege de si mesma" (`BlockProtection.java:86-90`).
  Residuais: (a) `Pending` do save não conta como aberta até `ConstructionResume` rodar [HIPÓTESE]; (b) só a pegada x/z da planta é bloqueada, não o anel de `SiteSurroundings` [INFERÊNCIA]; (c) não há teste [FATO].
- **Os 3 modos continuam no código mas a ADR-057 está "substituída" pela ADR-065**, que manda deixar só `vizinhanca` na etapa 4 (`docs/decisions/ADR-065-grafo-planejado.md:30,105`; `TODO.md:32`). [FATO] A etapa 4 ainda não foi feita; o padrão segue `ATUAL`, o modo que a ADR-065 manda remover. [INFERÊNCIA] Decisão de produto pendente: quem joga em `ATUAL` não recebe a Regra 390 no grafo (só em `VIZINHANCA` o calçador filtra por travado, `RoadGraphBuilds.java:129-137`).
- **[FATO] `RoadGraphMigration.inspect` só é chamada por GameTest** (`RoadGraphMigrationGameTest`); produção usa só `usable` e `firstFloor` (`RoadGraphRefresh.java:231,318`). Código morto parcial. S4.
- **[FATO] O mixin do aviso de bloco mudado existe:** `fabric/mixin/WorldChunkBlockChangeMixin.java:27` chama `RoadRegionEvents.changed`; está em `villagecolony.mixins.json`. Os modos 2 e 3 dependem dele. Mixin cancela nada? [NÃO VERIFICADO]; só li a linha 27.
- **[FATO] Sem versão de esquema para `GraphModeSavedData`** além de `parse(...).orElse(ATUAL)` (`:49`); `RoadGraphSave.CURRENT = 1` sem teste de migração (VC-SAVE-0001 em `08-FINDINGS`).
- **[HIPÓTESE] Arquivos no teto:** `RoadGraphRefresh` 499, `RoadIndex` 497, `RoadExtension` 490 linhas; novo código tende a quebrar `FileSizeRuleTest` (teto 500, `FileSizeRuleTest.java:31`). S4.

## 11. Limitações desta ficha
Li por inteiro: `RoadGraphMode`, `RoadGraphBuilds`, `PathPaving:150-373`, `WorldPathTerrain:40-110,160-310`, `BlockProtection:80-170`,
`RoadGraphRefresh:365-499`, `RoadGraphStore:30-60`. Não li: `RoadLines` (472), `RoadRegions`, `NeighborhoodRoads`/`Routes`,
`RoadShape`, `StructureFronts`, `RoadIndex`, `RoadNetwork`, `RoadExtension`, `RoadGrowthPlanning`, `PathLinks`, `RoadEdgeState`,
`RoadGraphSave` além do cabeçalho. Não rodei teste nem jogo. Contagens de `@Test`/`@GameTest` vêm de `grep -c`.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Decidir e registrar qual modo é o da 1.0 (ADR-065 etapa 4 ou revisão da ADR) e remover ou testar os outros.
2. Se `REGIOES` ficar na 1.0: um GameTest que a ligue e confira grafo igual ao anterior nos quadrados limpos.
3. Um GameTest com obra aberta cobrindo o eixo do caminho: `PathPaving.layStep` devolve falso e nenhum bloco muda.
4. `PlannedGraphReopenGameTest` verde, mais um teste de mundo antigo carregado (etapa 4 da ADR-065).
5. Playtest: `VC_ROAD_GRAPH` com `changes` por dia estável e `python scripts/game_report.py` sem calçada sobre obra.
