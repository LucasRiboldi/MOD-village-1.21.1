# Ficha — Profissão Fazendeiro

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Pacote `fabric/work` (mais `fabric/integration` e `core/construction/model`). Classes lidas:
`FarmerWork` (500 linhas), `FarmerChores` (379), `FarmRound` (120), `FarmerTill` (90), `FarmerCompost` (110),
`FarmerBakery`, `BoneMealRound` (300), `OwnFarm` (114), `FarmOwners` (222), `FarmPlans` (172),
`FarmerHomePlans` (59), `LargeFarmPlans` (87), `UrgentPlans`, `CropPatch` (497, `fabric/integration`),
`FarmRingPaths` (88, `core/construction/model`). Aldeão da profissão: `ProfessionType.FARMER`.
Tipos do subsistema: cerca de 25 (inclui `FarmerStand`, `FarmerSetAside`, `FieldRest`, `LargeFarm*`).

## 2. Objetivo e responsabilidade
Colher lavoura madura, replantar, semear canteiro vazio, compostar a semente sobrante e pôr pó de osso
na lavoura verde. Guardar tudo no baú dele. Fazer pão do trigo acima da reserva.
Não é dele: abrir roça nova (é da obra; `FarmerWork.java:102-105`), nivelar chão (Zelador, Regra 330),
criar a obra de plantação (planejador; `FarmPlans`, `UrgentPlans` só decidem *quando* pedir).

## 3. Arquitetura interna
```mermaid
flowchart LR
  Run[FarmerWork.run por ciclo] -->|tarefa COLLECT_FOOD| Job
  Run -->|sem tarefa| Round[FarmRound.offer: ronda da roça]
  Tick[FarmerWork.tick todo tique] --> Step[step]
  Step --> Find[FarmerChores.findWork]
  Find --> Own[OwnFarm.work: roça própria]
  Find --> Survey[CropPatch.survey: vila toda]
  Step -->|nada| Till[FarmerTill] --> Bone[BoneMealRound] --> Comp[FarmerCompost] --> Nothing[LargeFarmPlans.nothingToDo]
  Step --> Do[harvest / sow / FERTILIZE]
```
`FarmerWork` cuida do ciclo (tarefa, passo, guarda de imobilidade); `FarmerChores` é o que a mão faz
(`FarmerChores.java:40-48`). O mapa `JOBS` é estático (`FarmerWork.java:91`).

## 4. Métodos relevantes
| Método | Quem chama | O que faz | Efeito |
|---|---|---|---|
| `FarmerWork.run` (`:187`) | `ColonyCycleRunner:406` | liga tarefa COLLECT_FOOD a Job; oferece ronda; relata ócio | cria `Job`; cria tarefa de ronda |
| `FarmerWork.tick` (`:268`) | `VillageDetectionHandler:367` | um passo por Job a cada tique | descarta Job de tarefa fechada |
| `FarmerWork.step` (`:292`) | `tick` | escolhe alvo, anda, age | ver §5 |
| `FarmerChores.findWork` (`:61`) | `step` | roça própria, depois varredura da vila | `WorkTargets.set` |
| `FarmerChores.harvest` (`:307`) | `step` | colhe, replanta, guarda, assa pão | remove/põe bloco; deposita; `FarmerBakery.bakeSurplus` |
| `FarmerChores.sow` (`:269`) | `step` | tira a semente do baú, ara a terra comum, planta | `setBlockState` |
| `FarmerTill.till` (`:57`) | `step` | ara 1 casa a cada 100 tiques na borda da roça | `setBlockState(FARMLAND)` `:75` |
| `FarmerCompost.tend` (`:63`) | `step` | composta semente acima da reserva | retira semente; deposita pó de osso |
| `BoneMealRound.aim/apply` (`:95`, `:122`) | `step` | uma aplicação por segundo em cada pé verde | consome pó de osso |
| `FarmRound.offer` (`:66`) | `FarmerWork.run:218` | uma tarefa de ronda por fazendeiro livre | `Task.create` fora da fila |
| `UrgentPlans.firstBuild` (`:33`) | `UrgentPlans.of:52` | plantação grande devida (Regra 374) | só decide |

## 5. Estados
**Ciclo de trabalho.** [FATO]
1. `run`, a cada 600 ticks (`VillageDetector.CYCLE_TICKS`, `:60`): `FarmOwners.assign` (`FarmerWork.java:191`),
   Job por tarefa COLLECT_FOOD (`:195-215`), ronda para o fazendeiro livre (`:218`).
2. `tick`, todo tique: ignora vila sem foco (`:275`); remove Job de tarefa fechada (`:279-286`).
3. `step`: sem alvo → `findWork` (`:306`); sem colheita nem canteiro → `till`, `BoneMealRound.aim`,
   `FarmerCompost.tend`, nessa ordem (`:310-312`); tudo falso → `LargeFarmPlans.nothingToDo` e
   `FarmRound.nothingLeft` (`:313-314`).
4. Com alvo: `stillWorth` (`:320`, falha → `FarmerSetAside.refuse`, Regra 315); fora de alcance → anda por etapas
   (`:328-343`), conta `stalled` só em expediente, desiste por `WorkStall` ou `STALL_LIMIT` (`:339`).
5. No alcance: `job.stall.reset()` (`:348`) e age: HARVEST, SOW ou FERTILIZE (`:350-354`).

Estados do Job: alvo nulo → alvo (`Chore` HARVEST/SOW/FERTILIZE, `:107-117`) → `release` (`:411`) → alvo nulo.
`FarmRound`: livre → ronda (`:88-92`) → fim por tarefa da fila, fim de expediente (`:78-81`) ou `nothingLeft`
(`:109-114`, descanso `REST=1200`). Tudo em memória (`JOBS`, `ROUNDS`, `RESTING`); nada persiste.
`FarmOwners` tem `save/load` (`FarmOwners.java:203,212`).

## 6. Entradas e saídas
Lê: blocos da roça (`CropPatch`, `OwnFarm`), baús (`ChestWithdrawer`, `ColonyChests`), `WorkHours`,
`ProfessionPolicySavedData` (raio, `FarmerWork.java:177-180`), `WorkTime.lastWindowOf` (ócio).
Escreve: blocos (colheita, semente, `FARMLAND`), baú dele (colheita, pão, pó de osso), `WorkTargets`,
`ActionJournal` (`HARVESTED`, `GAVE_UP`), `WorkerStrikes`, `IdleLog`.

## 7. Dependências
Depende de: `core/task`, `core/coordination` (`WorkAssignment`, `IdleReason`), `fabric/brain` (`WorkHours`,
`WorkTargets`), `fabric/integration` (`CropPatch`, `ColonyChests`, `KnownFarmland`, `PenFloors`),
`MineApproachPath` (do mineiro, reaproveitado para andar por etapas, `FarmerWork.java:332`).
Dependem dele: `UrgentPlans`, `FarmerHomePlans` (construção), `ShepherdFlock` (trigo e semente), `VillageMeals` (pão).

## 8. Regras
| Regra | Resumo | Onde o código a cita |
|---|---|---|
| 52 | roça por fazendeiro; substituída pela 67 | `FarmerWork.java:190`, `FarmPlans.java:63` (citação velha) |
| 237 | composteira pela roça, reserva `max(8, canteiros)` | `FarmerCompost.java:36,90` |
| 241, 267 | plantação grande quando ocioso mais de 70% | `LargeFarmPlans.java:27,80` |
| 289 | plantação grande tem 2 donos; sem semente, ela surge | `FarmerChores.java:131,179`, `FarmOwners` |
| 310 | pó de osso em cada pé, uma volta por vez | `BoneMealRound`, `FarmerWork.java:115` |
| 315 | alvo recusado fica de lado 30 s | `FarmerWork.java:321`, `FarmerChores.java:140` |
| 333 | ronda da roça | `FarmRound.java:22`, `FarmerWork.java:206,217` |
| 374 e emenda | plantação grande 2ª obra, e 1 a cada 10 obras | `UrgentPlans.java:19,33` |
| 382 | casa do fazendeiro a 20 blocos da plantação | `FarmerHomePlans.java:23,29` |
| 208 | caminho colado na plantação sai do grafo | `FarmRingPaths.java:7` (grafo; `RoadLines:234`) |
Não verifiquei se a Regra 374 emenda ("sem o alcance do fazendeiro") está no lote: `LargeFarmPlans.model` não
filtra por alcance, o que é coerente [INFERÊNCIA].

## 9. Testes
GameTests: `FarmerGameTest`, `FarmRoundGameTest`, `FarmerCompostGameTest`, `BoneMealRoundGameTest`,
`FarmerTillGameTest`, `FarmerTillLoopGameTest`, `OwnFarmGameTest`, `LargeFarmGameTest`, `LargeFarmBedsGameTest`,
`LargeFarmSeedsGameTest`, `CropPatchKnownFieldGameTest`, `FlockWheatGameTest`, `VillageMealsGameTest`.
Unitários: `FarmOwnersTest`, `FarmerReachTest`, `FarmerSetAsideTest`, `FarmPostponeTest`, `FarmPostponementTest`,
`FirstBuildsTest`, `FarmerHomeTest`.
Não coberto [NÃO VERIFICADO por leitura de teste]: baú cheio na colheita (`FarmerChores.java:368`), o hiato após
`giveUp` em ronda, `FarmRingPaths` sem teste dedicado (só via `RoadGraph*Test`).

## 10. Riscos, problemas e conflitos
- [FATO] **Item perdido com baú cheio.** `store` só avisa e descarta (`FarmerChores.java:368-374`). A lavoura já
  foi removida e replantada. Candidato novo (§ relatório). S3.
- [INFERÊNCIA] **Três caminhos de compostagem.** `FarmerCompost.compostASeed` (reserva `max(8, canteiros)`,
  `:90-107`), `ValueGoods` receita FARMER 24 sementes (`ValueGoods.java:88-89`) e `BenchPassives.compost`
  (reserva `4*SEEDS_FOR_SOWING`=32, `BenchPassives.java:178-212`). Reservas diferentes; um pode esvaziar o outro. S3.
- [HIPÓTESE] **Terreno escrito pelo fazendeiro.** `FarmerTill.java:75` e `OwnFarm.tillIfDirt` põem `FARMLAND`.
  A Regra 364 diz "só o Zelador e a obra nova". Parente de VC-CONFLICT-0003. Precisa decisão do autor. S4.
- [INFERÊNCIA] **Hiato após desistência na ronda.** `giveUp` solta a tarefa de ronda (`FarmerWork.java:436-438`);
  o `tick` remove o Job (`:279`), e `FarmRound.offer` só roda em `run`, a cada 600 ticks. Até 30 s sem Job. S4.
- [FATO] Comentário velho: `FarmPlans.java:63` e a emenda da Regra 374 citam a Regra 52, substituída pela 67. S4.
- [FATO] `CropPatch.KNOWN_PER_PASS = MAX_KNOWN = 4096` (`:63,:70`): a "leitura incremental" lê tudo por passagem.
  Custo por tique sem medição (ver VC-PERF-0001). S4.
- Ligado a VC-BUG-0003: o guarda `isHeld` existe aqui (`FarmerWork.java:436`) e falta em `ShepherdWork.java:451`.
- Executa atividade de outra profissão? **Pão** (`FarmerBakery`, decisão do autor 2026-09-30) é do fazendeiro por
  regra. Sem violação encontrada da regra de 02-11. O construtor semeia a plantação grande ao fechar a obra
  (`BuilderWork.java:438`, Regra 289), exceção autorizada.
- Ócio: sem colheita, canteiro, semente nem sobra para compostar (`FarmerWork.java:313`). Encalhe: `WorkStall`
  15 s parado ou `WorkRescue.LIMIT` (`:339`). Mede-se pelo `time_ledger` (meta da Regra 51: ocioso+bloqueado+encalhado ≤ 15%).

## 11. Limitações desta ficha
Não li o corpo de `FarmerStand`, `FarmerSetAside`, `FieldRest`, `LargeFarmBeds`, `LargeFarmSeeds`, `FarmPlots`,
`KnownFarmland`, `VillageMeals`. Li só por faixa `CropPatch` (`isRipe`, `fromKnownFarmland`, `replant`, `sow`).
Não verifiquei em jogo nem rodei teste. Não verifiquei se flor-tocha (Regra 241) é aceita por
`CropPatch.isSeed` (exige `CropBlock`, `:494-496`): [NÃO VERIFICADO], precisa de checagem no Yarn.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `python scripts/time_ledger.py` num playtest: ocioso+bloqueado+encalhado do FARMER ≤ 15% (Regra 51).
2. GameTest novo: colheita com baú cheio não perde item (falha hoje; vira verde com a correção).
3. Uma única reserva de semente documentada, e um teste que prove que os três caminhos de compostagem a respeitam.
4. `grep "Regra 52"` em `src` sem citação de regra substituída (ou nota "substituída pela 67").
5. Decisão escrita do autor sobre `FarmerTill`/`OwnFarm.tillIfDirt` frente à Regra 364.
