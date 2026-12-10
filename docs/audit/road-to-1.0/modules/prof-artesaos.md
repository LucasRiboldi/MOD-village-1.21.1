# Ficha — Profissões Artesãs (carpinteiro e pedreiro) e bancadas

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Pacote `fabric/work`, com `CraftedEnchant` e `BenchPresence` em `fabric/integration`, `MasonStock` em
`core/coordination`. Classes lidas: `CraftingWork` (467 linhas), `CraftingSteps` (432), `CraftStation` (204),
`CraftsmanRequest` (161), `BenchPanel` (115), `BenchPassives` (309), `BenchUpkeep` (251), `BenchYield` (124),
`CraftedEnchant` (60), `ValueGoods` (302), `MasonStock` (31). Não lidas por corpo: `Crusher`, `FurnaceFeed`,
`ItemStock`, `CraftingReport`, `CraftingLookup`. Profissões: `CARPENTER` e `MASON`, dois tipos de tarefa de
`CraftFamily.TYPES` (`CRAFT_WOOD_MATERIAL`, `CRAFT_STONE_MATERIAL`). Há uma só máquina para as duas
(`CraftingWork.java:186-196`). `wc -l` dá 1.177 linhas para `CraftingGameTest`, acima do teto de 500 do projeto.

## 2. Objetivo e responsabilidade
Fabricar a peça que a obra pede e que a vila não tem (tábua, escada, laje, tijolo, vidraça de pedra etc.), manter um
pouco de cada peça em estoque e adiantar produtos de valor quando o titular não tem tarefa. As bancadas do mod dão
passivas (Regra 132).
Não é deles: minerar, cortar tora (outros ofícios), assar minério (fundidor), pôr bloco (construtor).

## 3. Arquitetura interna
```mermaid
flowchart TD
  Req[CraftsmanRequest: obra pede peça] -->|TASKS.create nominal| Task
  Task --> Run[CraftingWork.run por tipo]
  Run --> Jobs[JOBS]
  Tick[CraftingWork.tick] --> Step --> Bench[atBench: CraftStation]
  Bench --> One[craftOne]
  One --> Crush[Crusher areia]
  One --> Feed[FurnaceFeed cru da fornalha]
  One --> Work[CraftingSteps.produceForWork]
  One --> Stock[ItemStock.step]
  One --> Goal[CraftingSteps.produceForGoal]
  One --> Conv[CraftingSteps.convertOne tora em tabua]
  Val[ValueGoods.pass a cada 1200 ticks] -.titular livre.-> chest
  Pass[BenchPassives / BenchUpkeep / BenchYield: eventos de servidor]
```
Duas camadas: (a) laço de tarefa por aldeão (`CraftingWork`), (b) rotinas globais de servidor sem aldeão
(`ValueGoods`, `BenchPassives`, `BenchUpkeep`), que agem como se o artesão trabalhasse, sem caminhar.

## 4. Métodos relevantes
| Método | Quem chama | O que faz | Efeito |
|---|---|---|---|
| `CraftingWork.run(world,colony)` (`:175`) e `run(...,type)` (`:197`) | `ColonyCycleRunner:376` | Job por tarefa reservada; relata ócio e estado | cria/remove Job |
| `CraftingWork.tick` (`:245`) | `VillageDetectionHandler:369` | passo por Job | remove Job concluído |
| `CraftingWork.step` (`:268`) | `tick` | baú, expediente, bancada, `craftOne` | solta tarefa sem baú `:276` |
| `CraftingWork.atBench` (`:316`) | `step` | acha a bancada uma vez por tarefa; anda até ela | `WorkTargets.set` |
| `CraftingWork.craftOne` (`:345`) | `step` | 20 ticks por peça; escolhe o que fazer | tira de baú e deposita no mesmo tique |
| `CraftingWork.finish` (`:415`) | `craftOne`, `CraftingSteps` | fecha a tarefa, registra resultado | `TaskChain.nextAfter` |
| `CraftingSteps.produceForWork` (`:83`) | `craftOne` | peça que a obra aberta espera | `ColonySupply.stockToward` |
| `CraftingSteps.convertOne` (`:364`) | `craftOne` | tora em tábua (só carpinteiro) | retira tora de baús de **todos** os trabalhadores `:377-393` |
| `CraftStation.benchFor` (`:199`) | `atBench` | bancada do mod, depois vanilla do ofício | só leitura |
| `CraftsmanRequest.askTheCraftsmanFor` (`:93`) | planejador (`WaitingWork`) | cria tarefa nominal (COBBLESTONE) | `TASKS.create` `:143` |
| `ValueGoods.pass` (`:112`) | tique de servidor, `% 1200 == 300` (`:97`) | lote por titular sem tarefa | move itens nos baús |
| `BenchUpkeep.fillIfHole` (`:157`) | tique `% 1200 == 600` | tapa buraco de rua perto da bancada do pedreiro | `setBlockState` `:186` |
| `CraftedEnchant.onCrafted` (`:30`) | `ItemStackCraftMixin` | encanta ferramenta, arma ou armadura fabricada | muda o item |

## 5. Estados
**Ciclo de trabalho.** [FATO]
1. `run` a cada 600 ticks: para cada tipo, Job por tarefa RESERVED/EXECUTING com executor (`CraftingWork.java:200-214`);
   remove Job fechado (`:216-225`); `IdleLog` por ofício (`:227-231`); `CraftingReport.report` (`:233`).
2. `tick`: pula vila sem foco (`:255`); `step`: tarefa fechada → sai (`:269`); sem baú → solta a tarefa (`:275-284`);
   aldeão fora de chunk → espera (`:286-289`); fora do expediente → espera (`:291-293`).
3. `atBench`: bancada = mod, senão vanilla (mesa de trabalho para carpinteiro; POI MASON), senão nenhuma
   (`CraftStation.java:147-183`). Até `APPROACH_BUDGET = 200` ticks de expediente andando; passado o prazo fabrica no lugar
   (`:50`, `:85-97`).
4. `craftOne`: `RESERVED → start` (`:348`); contador `progress` até `TICKS_PER_PIECE = 20` (`:92,:356`); depois, em ordem:
   areia (britador, `:363`), cru da fornalha (`:368`), peça da obra (`:377`), estoque (`:382`), meta da tarefa (`:388`),
   tora em tábua só `CRAFT_WOOD_MATERIAL` (`:395-401`). `finish` quando nada resta.
Estado de Job em memória (`JOBS`, `:112`); nada persiste. `ValueGoods` e passivas não têm estado por aldeão.

## 6. Entradas e saídas
Lê: baús da vila (`ColonyChests.nearestFirst`), projeto aberto (`CONSTRUCTIONS.openOf`, `remainingMaterials`),
bancadas por POI (raio 64) ou varredura de 33x9x33 blocos do carpinteiro (`CraftStation.java:168-170`), receitas via
`CraftingLookup`. Escreve: itens nos baús, tarefas novas, blocos de rua (`BenchUpkeep:186`), crescimento de planta
(`BenchPassives.growAt`), durabilidade de item de jogador (`mend`), encantamento (`CraftedEnchant`), `ActionJournal`.

## 7. Dependências
Depende de: `core/coordination` (`CraftFamily`, `AdvanceStock`, `MasonStock`), `ColonySupply`, `BuildReserve`,
`LocateFallback`, `TaskChain`, `ModContent` (POI das bancadas), `BenchPresence`.
Dependem deles: construtor (recebe a peça), planejador de obra (`CraftsmanRequest`), `BenchPassives` toca `BuilderWork.JOBS`
(`:305`), `FlockHarvest` usa `BenchYield.butchered`.

## 8. Regras
| Regra | Resumo | Onde o código a cita |
|---|---|---|
| 59 | só carpinteiro e pedreiro ajudam a obra | `BuildHelper` (arquivo não existe mais; `PAVERS` agora só Zelador) |
| 132 | bancadas com painel e passivas | `BenchPanel.java:22`, `BenchPassives.java:35`, `BenchUpkeep.java:36`, `BenchYield.java:23`, `CraftedEnchant.java:16` |
| 133, 146 | produtos de valor com titular sem tarefa | `ValueGoods.java:25-35` |
| 192 | só o carpinteiro converte tora em tábua | `CraftingWork.java:394` |
| 232 | diário grava o produto real | `CraftingWork.java:414` |
| 339 | parada na barreira não é pedido cumprido | `CraftingWork.java:422-424` |
| 340 | reserva por classe de estoque | `ValueGoods.java:33` (`StockReserve`) |
| 330 | só o Zelador calça e nivela | `BenchUpkeep.fillIfHole` o contraria, ver §10 |
`MasonStock` (ADR-036 item 8) lista as peças que o pedreiro adianta (`MasonStock.java:19-22`).

## 9. Testes
GameTests: `CraftingGameTest` (1177 linhas), `CraftingAdvanceGameTest`, `CraftingLookupGameTest`, `CraftStationGameTest`,
`BenchPassivesGameTest` (cobre `BenchPanel`, `BenchUpkeep`, `BenchYield`, `CraftedEnchant`), `BenchUseGameTest`,
`MasonStockGameTest`, `ItemStockGameTest` (também cobre `ValueGoods`), `CraftFamilyGameTest`, `FurnaceFeedGameTest`,
`ProfessionBenchGameTest`. Unitários: `CraftingWorkFamilyTest`, `CraftingVehicleTest`, `MasonStockTest`,
`BenchApproachTest`, `CraftBarrierTest`.
Sem teste que cite `CraftingSteps` pelo nome [NÃO VERIFICADO se `CraftingGameTest` o exercita por `CraftingWork`].
Não coberto: `convertOne` com baú de outro ofício, `fillIfHole` em terreno com declive, `bringBuildMaterial` com baú cheio.

## 10. Riscos, problemas e conflitos
- [HIPÓTESE] **A bancada do pedreiro escreve terreno.** `BenchUpkeep.fillIfHole` põe bloco de rua (`:186`) a cada
  minuto. Regras 364 e 330 dizem que só o Zelador e a obra nova mexem no chão. Parente de VC-CONFLICT-0003. S3, decisão do autor.
- [FATO] **Guarda de imobilidade morto.** `STALL_LIMIT` (`CraftingWork.java:109`), `Job.stalled` (`:148`) e `Job.stall`
  (`:156`) só são zerados (`:303-304`); ninguém incrementa `stalled` nem chama `stall.stuck`. O javadoc promete soltar
  tarefa de aldeão "preso". Na prática só vale o `APPROACH_BUDGET` da ida à bancada. S4. Ver também VC-BUG-0002.
- [INFERÊNCIA] **`convertOne` tira tora do baú de qualquer trabalhador** da colônia (`CraftingSteps.java:377-393`), inclusive
  de profissões que precisam da tora (obra, lenhador). Os outros artesãos tiram por `ColonyChests`. S4.
- [INFERÊNCIA] **Três compostagens e duas receitas de carne.** `ValueGoods` FARMER (`:88-89`) e `BenchPassives.compost`
  (`:178-212`) coexistem com `FarmerCompost`; o fundidor assa carne em `ValueGoods` (`:75-79`) e o pastor também
  (`FlockHarvest.java:125-148`). Ver fichas do fazendeiro e do pastor. S3.
- [FATO] **Depósito sem conferir a sobra.** `BenchPassives.compost` deposita o pó de osso sem ler o retorno (`:207`)
  depois de retirar sementes e folhas. Com baú cheio, perde item. S4.
- [INFERÊNCIA] `BenchUpkeep.fillIfHole` usa `roads.contains` em `List<Long>` (`:165`): custo linear por vizinho. S4.
- [FATO] Mudança de regra sem limpeza de comentário: a Regra 59 (carpinteiro calça rua) saiu com a Regra 330; o
  javadoc de `BuilderPaving.java:32` ainda diz "construtor calça a rua" (ver ficha do construtor). S4.
- Executa atividade de outra profissão? Carpinteiro com tora → tábua: seu ofício. `FurnaceFeed` (`CraftingWork.java:368`)
  produz cru que falta à fornalha, sem fundir [NÃO VERIFICADO o corpo]. O pedreiro faz britador de areia
  (`Crusher`, `:363`), exceção documentada (P2c). Sem violação clara da regra de 02-11 nas artesãs.
- Ócio: `IdleLog` por ofício (`:227-231`) e `ValueGoods` com teto de estoque (`StockReserve`). Encalhe: só o prazo de ida à bancada.

## 11. Limitações desta ficha
Não li `Crusher`, `FurnaceFeed`, `ItemStock`, `CraftingReport`, `CraftingLookup` (397 linhas), `BenchPresence`, `AdvanceStock`,
nem o miolo de `BenchPassives` (`breed`, `gatherDrops`, `hurry`) e `BenchPanel.lines`. Li `CraftingSteps` sem os comentários
(`produceForWork` `:96-115` omitido por filtro). Nada foi executado.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `time_ledger.py` em playtest: carpinteiro e pedreiro com ocioso+bloqueado+encalhado ≤ 15% (Regra 51).
2. Decisão escrita do autor sobre `BenchUpkeep.fillIfHole` frente às Regras 330 e 364; teste que a fixe.
3. Remover ou ligar o guarda `STALL_LIMIT` do `CraftingWork`; teste que prove a soltura de tarefa de artesão encalhado.
4. Teste de `BenchPassives.compost` com baú cheio sem perda de item.
5. `CraftingGameTest` dividido em arquivos de até 500 linhas (regra do projeto).
