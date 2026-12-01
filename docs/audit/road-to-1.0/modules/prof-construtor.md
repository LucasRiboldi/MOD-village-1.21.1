# Ficha — Profissão Construtor (o trabalhador)

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].
O subsistema de obra (planejador, lote, projeto, material) é de outra ficha. Aqui só o laço do aldeão.

## 1. Identificação
Pacote `fabric/work`. Classes lidas: `BuilderWork` (498 linhas), `BuilderHome` (159). Citadas, só por assinatura:
`BuilderPlacement` (433), `BuilderApproach` (466), `BuildWait` (109), `BuilderReport` (98), `HelperReach` (78),
`BuilderPaving` (306). `ProfessionType.BUILDER`. Um tipo de tarefa: `TaskType.BUILD`.

## 2. Objetivo e responsabilidade
Levar o construtor até a próxima peça do projeto aberto, esperar o tempo de assentar (20 ticks por bloco), pôr o bloco,
e fechar a obra. Mudar a cama dele para perto da obra (Regra 376).
Não é dele: escolher lote, planejar, pedir material (planejador e artesãos), calçar rua (Zelador, Regra 330).

## 3. Arquitetura interna
```mermaid
flowchart LR
  Run[BuilderWork.run por ciclo] --> Jobs[JOBS]
  Tick[BuilderWork.tick] --> Step
  Step --> Next[project.nextBlock]
  Step --> Appr[BuilderApproach: pe, alcance, zona]
  Step --> Wait[BuildWait.holds]
  Step --> Place[BuilderPlacement.placeOne]
  Place --> Done[complete -> finish]
  Home[BuilderHome.register: a cada 600] --> Settle[settle: cama livre ou troca]
```
Um Job por construtor. Um projeto aberto por colônia (`CONSTRUCTIONS.openOf`).

## 4. Métodos relevantes
| Método | Quem chama | O que faz | Efeito |
|---|---|---|---|
| `BuilderWork.run` (`:159`) | `ColonyCycleRunner:407` | Job por tarefa BUILD com executor; relata fila | cria Job; `BuilderReport` |
| `BuilderWork.tick` (`:220`) | `VillageDetectionHandler:370` | passo por Job | remove Job concluído |
| `BuilderWork.step` (`:245`) | `tick` | ver §5 | põe bloco, solta ou completa a tarefa |
| `BuilderWork.setAside` (`:396`) | `step` | adia a peça inalcançável | `project.defer(..., UNREACHABLE)` |
| `BuilderWork.complete` (`:426`) | `step` | fecha a obra: registra `Building`, semeia plantação grande, marca casa de comércio | `BUILDINGS.registerOrMerge`; `LargeFarmSeeds.sowAtCompletion` `:438`; `TradeHouseSign.mark` `:439` |
| `BuilderWork.finish` (`:461`) | `step`, `complete` | completa (se EXECUTING) ou solta (se `isHeld`) | `TaskChain.next` |
| `BuilderPlacement.placeOne` (`:66`) | `step :392` | põe o bloco no mundo | `setBlockState`, `EditLedger` |
| `BuilderHome.settle` (`:63`) | tique `% 600 == 200` (`:49`) | muda cama de quem dorme a mais de 30 blocos | `VillageFoundation.giveHome` |
| `BuilderHome.swapWithIdle` (`:101`) | `settle` | troca de cama com adulto sem ofício | zera `HOME` dos dois `:119-120` |

## 5. Estados
**Ciclo de trabalho.** [FATO]
1. `run` (600 ticks): sem projeto aberto → devolve 0 e não relata (`BuilderWork.java:163-165`). Com projeto, monta a fila de texto
   (`:171-196`); tarefa sem executor → anota o motivo da recusa (`BuildSiteGate.refusal`, `:184-187`); com executor →
   `JOBS.computeIfAbsent` (`:190`). Remove Job de tarefa terminada (`:198-207`).
2. `step` (todo tique): tarefa terminada ou projeto fechado → sai (`:246-257`); aldeão fora de chunk → espera (`:261`);
   fora do expediente → espera (`:266`); `RESERVED → start` (`:274`).
3. `nextBlock` vazio: projeto terminado → `complete`; `BuildWait.holds` → espera; senão `finish("every remaining piece is
   waiting...")` (`:278-290`).
4. Longe do alvo e fora da zona: escolhe o pé (`BuilderApproach.footOf`, `:301`); sem pé e há outras peças → `setAside`
   (`:306`); anda por etapas (`:315`); desiste por `UnreachableSpots` (`:317`), por `WorkStall` (`:321-337`), a cada 200 ticks
   adia a peça (`SET_ASIDE_AFTER`, `:340`) ou por `HelperReach.stallLimit` (`:347`).
5. Alguém no lugar da peça: empurra a cada 60 ticks (`SHOVE_AFTER`, `:372`), adia a cada 200 (`:376`).
6. No alcance: `progress++` até `TICKS_PER_BLOCK = 20` (`:386`), então `placeOne` (`:392`).
Persiste: nada do Job. O projeto e a tarefa seguem seu próprio estado (`ConstructionProject`, outra ficha).
`BuilderHome`: sem estado próprio; cada passada relê cama e obra.

## 6. Entradas e saídas
Lê: projeto aberto, `nextBlock`, mundo no alvo, `BuildWait`, camas (POI `HOME`), `Worker` e `Colony`.
Escreve: blocos (`placeOne`), `Building`, estado da tarefa, cama (`HOME` do cérebro, ticket de POI), `VC_BUILDER_HOME`
(`BuilderHome.java:81`), `VillageDiary.buildFinished` (`:442`).

## 7. Dependências
Depende de: `core/construction` (projeto, bloco), `fabric/integration` (`BlockShaping`, `BuriedPieces`, `EditLedger`,
`TradeHouseSign`), `MineApproachPath` (andar por etapas), `WorkStall`, `WorkerStrikes`, `PointOfInterestStorage`.
Dependem dele: `BenchPassives` (acelera a obra, lê `BuilderWork.JOBS` em `BenchPassives.java:305`), `BenchUpkeep.bringBuildMaterial`
(passa material ao baú do construtor), `WaitingWork` (chama `BuilderWork.forget`, `:422`), `WorkerJobs.release`.

## 8. Regras
| Regra | Resumo | Onde o código a cita |
|---|---|---|
| 59 | só carpinteiro e pedreiro ajudam a obra | revogada em parte pela 330; `BuilderPaving.java:57` só Zelador |
| 74 | troca de cama ao amanhecer | citada no javadoc de `BuilderHome` (`:30-31`) |
| 289 | plantação grande fecha semeada | `BuilderWork.java:438` |
| 297, 364 | obra nova cuida do terreno dela | `BuilderPlacement.java:126-136` (forma o chão), sem citação da regra [NÃO VERIFICADO] |
| 330 | só o Zelador calça e nivela | `BuilderPaving.PAVERS` = Zelador |
| 376 | construtor mora perto da obra (30 blocos) | `BuilderHome.java:36,81`; **a parte "pôr cama e baú numa casa sem cama" não existe** (texto da regra) |
| 392 | marca a casa de comércio | `BuilderWork.java:439` |
| 345 | livro de edições do mundo | `BuilderPlacement.java:133` |

## 9. Testes
GameTests: `BuilderGameTest`, `BuilderMaterialWaitGameTest`, `BuildProgressGameTest`, `HelperReachGameTest`,
`WorkerLossGameTest`, `LeafInTheWayGameTest`, `LampPostGameTest`, `GardenSurgesGameTest`, `PenModelGameTest`,
`ConstructionSupplyAuditGameTest`, `ColonyCycleRunnerGameTest`, `WorkMaterialsGameTest`, `ChainRootsGameTest`.
`BuilderHomeGameTest` tem **um** teste, `theBuilderSwapsBedsWithAnIdleAdultNearTheBuild` (`:29-30`): cobre a troca de cama;
o ramo "cama livre perto da obra" (`freeBedNear`) e a falha parcial da troca não têm teste [FATO pela contagem de métodos].
Unitário: `OrphanedProjectTest`. Sem teste de unidade de `BuilderWork.step`.

## 10. Riscos, problemas e conflitos
- [HIPÓTESE] **`isOngoing` do construtor é mais largo que o dos outros ofícios.** `BuilderWork.java:494-496` aceita qualquer
  estado menos COMPLETED e CANCELLED, inclusive AVAILABLE. Os outros usam RESERVED ou EXECUTING (`FarmerWork.java:446`,
  `ShepherdWork.java:457`, `CraftingWork.java:463`). Um Job com tarefa devolvida à fila continuaria pondo blocos sem ser dono
  da tarefa. Mitigação provável: os guardas soltam por `WorkerJobs.release`, que chama `BuilderWork.forget`
  (`WorkerJobs.java:28,37`). Um `task.release` direto fora dali deixaria o Job vivo. S4.
- [INFERÊNCIA] **Troca de cama parcial.** `swapWithIdle` zera o `HOME` e solta o ticket dos dois (`BuilderHome.java:119-122`) e
  só depois chama `move(...) && move(...)` (`:124`). Se o segundo `move` falha (cama quebrada), o construtor mudou e o
  adulto fica sem cama até a próxima troca. S4.
- [FATO] **Regra 376 incompleta por texto da própria regra**, e só um teste de GameTest. `settle` considera só o projeto aberto
  (`BuilderHome.java:55`); `near` mede só em horizontal (`:153-158`).
- [FATO] **Comentário velho:** `BuilderPaving.java:32` diz "o construtor sem obra calça a rua", mas `PAVERS` é só `GROUNDSKEEPER`
  (`:57`). Mudou pela Regra 330. S4.
- [INFERÊNCIA] Construtor semeia (`LargeFarmSeeds.sowAtCompletion`, `BuilderWork.java:438`): atividade do fazendeiro. Autorizada
  pela Regra 289. Sem violação encontrada da regra de 02-11.
- Ligado a VC-BUG-0001 (obra recusada depois de nivelar): fora deste laço (`SiteOpening`). Ligado a VC-BUG-0003:
  `finish` usa `isHeld` (`:467`); sem lançamento.
- Ócio: sem projeto aberto, sem tarefa BUILD; `BuildWait.holds` esperando material (`:283`). Encalhe: `WorkStall`, `UnreachableSpots`,
  `SET_ASIDE_AFTER = 200`, `HelperReach.stallLimit`, `finish` com `WorkerStrikes.gaveUp` (`:325,349`).

## 11. Limitações desta ficha
Não li o corpo de `BuilderPlacement` (só o início de `placeOne`), `BuilderApproach`, `BuildWait`, `HelperReach`, `BuilderReport`,
`ConstructionProject`, `VillageFoundation.giveHome`. Não rodei nada. Não medi tempo de ócio do construtor em jogo.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `time_ledger.py` em playtest: construtor com ocioso+bloqueado+encalhado ≤ 15% quando há obra aberta (Regra 51).
2. Teste que prove que `BuilderWork.isOngoing` e os guardas de solta nunca deixam Job vivo para tarefa AVAILABLE.
3. GameTest da cama livre perto da obra e da troca com `move` falhando; ambos passam sem deixar aldeão sem cama.
4. Regra 376 reescrita ou a parte faltante implementada, sem texto prometendo o que não existe.
5. `grep "calça a rua" src` sem comentário que contradiga a Regra 330.
