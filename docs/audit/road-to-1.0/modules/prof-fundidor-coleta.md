# Ficha — Profissão Fundidor e Coleta de Superfície

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Pacotes: `fabric/work` (corpo), `fabric/integration` (`FurnaceReach`), `core/coordination` (`FurnaceGoals`).
Classes: `SmelterWork`, `SmelterAdvance`, `SmelterGathers`, `SmelterFallback`, `SmeltDone`, `SmeltInput`, `ClayOnRequest`, `SurfaceGatheringWork`, `FurnaceFeed`, `Crusher`, `FurnaceReach`, `FurnaceGoals`, `SandGathering` (do mineiro), `DesertQuarry` (do mineiro).
[FATO] Maiores: `SmelterWork` 500 linhas e `SurfaceGatheringWork` 500, exatamente no limite do projeto.

## 2. Objetivo e responsabilidade
O fundidor transforma cru em produto (pedra lisa, vidro, tijolo, terracota, lingote) e, quando falta cru de superfície (areia, argila, cacto), vai buscá-lo.
Produz: itens no baú dele (`SmelterWork.convert`, `fabric/work/SmelterWork.java:427-479`), com bônus da forja do mod (`ModBenchBonus.grantExtra`, `:470`).
Não é dele: moer areia (`Crusher`) e fazer insumo de fornalha (`FurnaceFeed`) são do **pedreiro**; ambos rodam em `CraftingWork` (`CraftingWork.java:364`, `:368`). O fundidor só os pede (`SmelterGathers.java:48`, `:83`).

## 3. Arquitetura interna
```mermaid
flowchart TD
  CY[ColonyCycleRunner:400 SmelterWork.run] --> SJ[JOBS por tarefa SMELT_MATERIAL]
  CY2[:401 SmelterAdvance.smeltForIdleSmelters] --> ADV[adianta bloco/lingote sem tarefa]
  TK[VillageDetectionHandler:364 SmelterWork.tick] --> SO[smeltOne 1 peca a cada 20 tiques]
  SO -->|sem cru| FB[SmelterFallback: outro item da obra]
  SO -->|ainda sem cru| GH[SmelterGathers.handOff]
  GH -->|pedreiro faz| MASON[FurnaceFeed / Crusher no CraftingWork]
  GH -->|superficie| SG[tarefa COLLECT_SURFACE_RESOURCE -> SurfaceGatheringWork]
  CY3[:404 SurfaceGatheringWork.run / VillageDetectionHandler:365 tick] --> SG
```
[FATO] **O fundidor não usa bloco de fornalha nem combustível:** `smeltFrom` retira o cru de um baú (`ChestWithdrawer.withdraw`, `SmelterWork.java:306`) e `convert` deposita o produto em outro baú (`ChestDepositor.deposit`, `:459`). A "fornalha" é uma conversão de baú para baú, uma peça a cada `TICKS_PER_PIECE = 20` (`:67`, `:159`). Sem fornalha física [INFERÊNCIA sobre o jogo: o jogador não vê fumaça nem fogo; o fundidor só balança a mão `:475`].

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `SmelterWork.run` (`SmelterWork.java:95`) | ciclo `ColonyCycleRunner:400` | `Job` por tarefa `SMELT_MATERIAL` aberta; registra ócio (`:118-122`) | `JOBS` |
| `SmelterWork.tick` (`:142`) | `VillageDetectionHandler:364` | a cada 20 tiques chama `smeltOne` se for expediente (`:150-165`) | consome cru, gera produto |
| `smeltOne` (`:182`) | `tick` | acha cru no livro de receitas, procura nos baús, converte; cai em receita de segundo nível (`:240-254`), `SmelterFallback`, `SmelterGathers` | `ClayOnRequest.stockIfMissing` (`:227`) pode **criar** argila/areia/cacto no baú |
| `SmeltDone.reached` (`SmeltDone.java:30`) | `convert` (`:478`) | conclui a tarefa ao atingir a quantidade pedida (Regra 308) | `task.complete` |
| `SmelterAdvance.smeltForIdleSmelters` (`SmelterAdvance.java:56`) | ciclo `:401` | para cada fundidor sem tarefa, 1 conversão de baú para baú até a reserva (Regra 340) | mexe nos baús; sem deslocamento do aldeão |
| `SmelterGathers.handOff` (`SmelterGathers.java:43`) | `smeltOne` (`:269`) | solta a fundição e pede pedreiro, ou cria `COLLECT_SURFACE_RESOURCE` e reserva para si (`:101-110`) | `task.release`, `TASKS.create` |
| `SurfaceGatheringWork.step` (`SurfaceGatheringWork.java:166`) | `tick` | anda até o bloco (alcance 4, `:57`) e quebra | remove bloco, deposita |
| `Crusher.askTheMason`, `FurnaceFeed.askTheMason` | ciclo `:336`, `SmelterGathers` | criam pedido ao pedreiro | tarefa de craft |

## 5. Estados
Ciclo de trabalho (fundidor; `Job` em `SmelterWork.java:74`):
```mermaid
stateDiagram-v2
  [*] --> Aberta: Job criado (SmelterWork.run:109)
  Aberta --> Contando: ++progress < 20 (SmelterWork.java:159)
  Contando --> Convertendo: progress=20 (SmelterWork.java:163-165)
  Convertendo --> Aberta: peca feita, ainda falta quantidade (convert:478)
  Convertendo --> Concluida: SmeltDone.reached (SmeltDone.java:36)
  Convertendo --> SemCru: nenhum cru em baus (SmelterWork.java:257)
  SemCru --> Aberta: misses < 2, StopLog (SmelterWork.java:280-283)
  SemCru --> TrabalhoParaObra: misses >= 2, SmelterFallback (SmelterWork.java:259-266)
  TrabalhoParaObra --> Aberta: fez outro item
  SemCru --> Soltou: SmelterGathers.handOff (SmelterWork.java:269)
  Soltou --> ColetaDeSuperficie: reserva COLLECT_SURFACE_RESOURCE (SmelterGathers.java:101-110)
  Soltou --> PedeAoPedreiro: FurnaceFeed/Crusher (SmelterGathers.java:48, :83)
  SemCru --> Liberada: SmelterFallback.letGo (SmelterWork.java:274-277)
  Convertendo --> Liberada: sem receita, baus cheios (SmelterWork.finish:481)
  Concluida --> [*]
  Liberada --> [*]
```
Coleta de superfície (`SurfaceGatheringWork`): `Job` sem alvo -> busca em espiral (`VillageSpiralSweep`, `:102`) -> `WorkTargets.set` e anda (`:205`) -> quebra (`mine:333`) -> deposita; guarda `STILL_LIMIT=300` (`:58`) e `SurfaceHits.unreachable` (`:202`, Regra 144).
Persistido: nada. Memória: `JOBS`, `MISSES` (`SmelterFallback.java:54`), `MADE` (`SmeltDone`).
Para quando: quantidade pedida (Regra 308), cru acabou e cedeu, baú cheio, fim do expediente.

## 6. Entradas e saídas
Lê: `CraftingLookup` (receitas de fornalha do Minecraft), todos os baús da colônia (`ColonyChests.nearestFirst`), `BuildReserve` (o que a obra aberta ainda gasta), `StockRules`/`StockReserve`.
Escreve: itens nos baús; blocos de superfície (coleta); **itens criados do nada** em `ClayOnRequest` (`ClayOnRequest.java:73`, até `SURGE`, teto `STORED_CEILING=64` para argila, `:31`).

## 7. Dependências
De: tarefas, `ColonyChests`, `CraftingLookup`, `BuildReserve`, mineiro (pedra/areia), pedreiro (`Crusher`, `FurnaceFeed`).
Dependem dele: obra (vidro, tijolo, terracota), pedreiro, carpinteiro (lingote) e `FurnaceGoals` (metas de produto).

## 8. Regras
| Regra | Título curto | Citada em |
|---|---|---|
| 132, 100, 146 | bancada; autossuficiência; fundidor produz mais | `SmelterWork.java:470` (bônus) |
| 190 | cru na reserva, larga o pedido | `SmelterGathers.java:72-79` (`"held by the reserve"`) |
| 249 | fundição sem cru chama o pedreiro | `SmelterGathers.java:48` |
| 257, 258 | areia e argila sem reserva; adiantamento lê todas as estruturas | `SmelterAdvance.java:26-30` |
| 263 | funde onde está | `SmelterWork.java:182-284` (não exige construção; [INFERÊNCIA]) |
| 301, 308, 381 | argila, parada na quantidade, areia e cacto sob pedido | `ClayOnRequest.java:23`, `SmeltDone.java:14` |
| 311 | pedreiro mói areia antes | `Crusher.java:24` |
| 340, 343 | reserva por classe; medida das travas | `SmelterAdvance.java:26-28`, `:86` (`KeepLedger`) |
| 144 | pedra inalcançável marcada | `SurfaceGatheringWork.java:202` |
| 372 | coleira da cama (fundidor incluído) | [NÃO VERIFICADO no corpo] |

## 9. Testes
GameTests: `SmelterGameTest` (636 linhas), `SmelterChainGameTest`, `SmeltInputGameTest`, `SmelterAdvanceGameTest`, `SmelterFallbackGameTest`, `SmelterGathersGameTest`, `SmelterReleaseGameTest`, `FurnaceFeedGameTest`, `FurnaceReachGameTest`, `CrusherGameTest`, `SurfaceGatheringGameTest` (482).
Unitário: `SmelterFallbackTest` (30 linhas). Não há teste unitário de `SmeltDone`, `ClayOnRequest` ou `SmelterAdvance` [INFERÊNCIA pela listagem de nomes].
Não coberto: coleta de superfície com chunk descarregado; `ClayOnRequest` sob limite de 64 em mundo carregado do save.

## 10. Riscos, problemas e conflitos
1. **Regra temporária de 02-11 (nenhuma profissão faz atividade de outra): sem violação confirmada.** [FATO] `Crusher` e `FurnaceFeed` são do pedreiro e rodam no `CraftingWork`. O fundidor coleta superfície porque `Capability.COLLECT_SURFACE_RESOURCE` é dele (`core/worker/service/ProfessionRegistry.java:45`). Dois pontos de fronteira:
   a. `SurfaceGatheringWork` também atende `COLLECT_SOIL` (`SurfaceGatheringWork.java:431-433`), que é capacidade do **fazendeiro** (`ProfessionRegistry.java:49`): a mesma classe serve duas profissões; quem executa é o fazendeiro com a capacidade dele [INFERÊNCIA, S4].
   b. O texto de `SmelterGathers` diz "vai ajudar outro ofício (a cadeia de alternativas da Regra 51)" (`SmelterGathers.java:25`); o corpo só solta a tarefa (`:50`, `:76`, `:85`). Qual ofício o fundidor liberado faz depois depende da distribuição de tarefas [NÃO VERIFICADO]. Comentário em tensão com a regra de 02-11.
2. **Fundição sem fornalha, sem fuel e sem deslocamento:** `SmelterWork.convert` e `SmelterAdvance.smeltOnce` movem item de baú para baú (`SmelterWork.java:306-311`, `:459`; `SmelterAdvance.java:93-94`). Nenhum bloco de fornalha é lido, e o `Regra 132` fala em "bancada". Se a 1.0 promete fornalha visível, é lacuna de produto [HIPÓTESE, S3].
3. **Itens criados do nada** (`ClayOnRequest.java:73`, Regras 301/381): `ChestDepositor.deposit` põe areia, argila e cacto no baú do fundidor quando nenhum baú tem; fica registrado em `Supplies.record` (`:76`). É decisão do autor, mas conflita com o princípio "o mundo é a fonte da verdade" de `AGENTS.md`, que só aceita recurso sem origem física nos casos da ADR-028/034 [FATO na regra; D, S3].
4. **Dois caminhos para areia**: `MinerWork` com `SandGathering` (`MineDigging.java:422`) e `SurfaceGatheringWork` com `COLLECT_SURFACE_RESOURCE` (`SmelterGathers.java:101`). Mais o `Crusher` do pedreiro. Prioridade entre eles depende de `ColonyCycle.java:427`; risco de duas profissões disputando o mesmo bloco de areia [HIPÓTESE, S4].
5. `SmelterWork.java` e `SurfaceGatheringWork.java` com 500 linhas exatas; qualquer acréscimo falha `FileSizeRuleTest` [FATO].
6. `SmelterWork.smeltOne` devolve `true` (mantém o `Job`) quando falta cru até 2 vezes (`:280-283`), e o fundidor espera sem produzir; é o "ócio" da profissão. O caso de 58% de espera já fora medido (`SmelterAdvance.java:24`).
7. Encalhe: coleta tem `STILL_LIMIT=300` e `SurfaceHits.unreachable`; a fundição não anda, então não encalha. [INFERÊNCIA] Preso é só o fundidor em coleta de superfície, que a Regra 372 (coleira) limita.

## 11. Limitações desta ficha
Não li o corpo de `Crusher`, `FurnaceFeed`, `FurnaceGoals`, `FurnaceReach`, `SmeltInput`, `SmelterFallback.wanted`, `SurfaceGatheringWork.findTarget/mine` (333-430) nem `ColonyCycle` (ordem das tarefas). Não verifiquei Regra 263 nem 372 no código.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `python scripts/time_ledger.py`: fundidor com espera ≤ 40% e ocioso+bloqueado+encalhado ≤ 15% (Regras 50 e 51).
2. `SmelterGameTest`, `SmelterAdvanceGameTest` e `SurfaceGatheringGameTest` verdes na Sentinela.
3. `python scripts/stock_report.py` mostra `VC_SUPPLY SURFACE_ON_REQUEST` dentro dos tetos (Regras 301, 381).
4. Decisão registrada do autor sobre fornalha física versus conversão de baú (risco 2).
5. `SmelterWork` e `SurfaceGatheringWork` com margem abaixo de 500 linhas.
