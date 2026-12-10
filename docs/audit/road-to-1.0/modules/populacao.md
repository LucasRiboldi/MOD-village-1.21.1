# Ficha — População

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- Nome: População (registro de aldeões, moradia e camas, vagas de ofício, nascimento e morte).
- Pacotes: `fabric/event`, `fabric/integration`, `fabric/work`, `core/worker/{model,service}`, `core/coordination`.
- Classes principais (15):
  `fabric/event/VillagerRegistration.java` (360), `fabric/integration/VillagerScanner.java` (409),
  `fabric/event/VillagerLifecycleHandler.java` (182), `core/worker/service/ProfessionAssigner.java` (476),
  `core/worker/service/HiringQuota.java` (119), `core/worker/service/VacancyEnforcer.java` (104),
  `core/worker/model/ProfessionPolicy.java` (50), `fabric/work/BedChoice.java` (367),
  `core/coordination/BedPlan.java` (208), `fabric/work/HomeMove.java` (196), `fabric/work/NightHome.java` (160),
  `fabric/work/BoxBeds.java` (75), `fabric/work/WorkerHousingNeeds.java` (46),
  `fabric/integration/HomeChestMoves.java` (170), `fabric/integration/VillageFoundation.java`.
- Também: `fabric/work/VillageMeals.java` (224), `fabric/work/VillageMood.java`, `core/colony/model/VillageHappiness.java`.
- Total de tipos lidos: 18 (15 acima + 3 de nascimento). O resto de `core/worker` (Worker, WorkerService, ProfessionDemand) pertence à ficha `trabalhador.md`.

## 2. Objetivo e responsabilidade
Saber quem mora na vila, dar a cada adulto um ofício, uma cama e um baú, e tirá-lo do registro ao morrer. A vila
nasce com adultos fundadores e cresce por procriação vanilla, estimulada pela comida e pelo humor.
**Não é dele:** executar o trabalho do ofício, tarefas, estoque, construção de casas (só sinaliza `needsHouse`).

## 3. Arquitetura interna
- **Registro:** `VillagerRegistration.registerVillagers` (orquestra) usa `VillagerScanner.scan` (lê entidades) e `ProfessionAssigner.assignMissing` (decide).
- **Vagas (Core):** `ProfessionAssigner` (ordens `FOUNDATION_ORDER`, `GROWTH_ORDER`), `HiringQuota` (cota por população e tetos), `ProfessionPolicy` (teto/raio/ativo por mundo), `VacancyEnforcer` (hoje sem efeito, ver §10).
- **Moradia:** `BedPlan` (Core, troca de cama), `BedChoice` (mede e aplica), `HomeMove` (muda de casa quem não alcança o trabalho), `NightHome` (leva à cama quem está preso à noite), `BoxBeds` (conta camas), `HomeChestMoves` (baú da casa), `WorkerHousingNeeds` (sinal "falta casa").
- **Vida e morte:** `VillageFoundation` (adultos fundadores), `VillageMeals` + `VillageMood` (comida e humor), `VillagerLifecycleHandler` (morte, conversão, abandono).

```mermaid
flowchart LR
  VS[VillagerScanner.scan] --> AM[ProfessionAssigner.assignMissing]
  AM --> W[WorkerService]
  VF[VillageFoundation: adultos fundadores] --> VS
  VM[VillageMeals/VillageMood] -->|vanilla breeding| VS
  D[AFTER_DEATH / MOB_CONVERSION] --> LF[VillagerLifecycleHandler.forget]
  AB[abandono] --> LF
  BC[BedChoice/HomeMove/NightHome] --> BED[(HOME no Brain)]
```

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `VillagerRegistration.registerVillagers` (`fabric/event/VillagerRegistration.java:111`) | `detectAround` (`VillageAdoption.java:296,350,363`) | registra, contrata, nomeia, equipa, marca baú | muitos; retorna cedo se ABANDONED (`:113`) |
| `VillagerScanner.scan` (`fabric/integration/VillagerScanner.java:102`) | `registerVillagers` | registra todo `VillagerEntity` vivo na caixa de 128 blocos de lado (`:107-111,128`), reivindica baú, gera baú (máx. 2 por passagem, `:239`) | `workers.register`, `VanillaProfessionGuard.strip` |
| `VillagerScanner.canWork` (`:332`) | `scan` | exclui bebê e nitwit do emprego | nenhum |
| `ProfessionAssigner.vacancyFor` (`core/worker/service/ProfessionAssigner.java:188`) | `assignMissing` (`:407`) | ordem: entre-ofícios, fundação, demanda da obra, Zelador, `GROWTH_ORDER`, nenhum (Regra 298) | `HiringLog.record` |
| `HiringQuota.targetCount` (`core/worker/service/HiringQuota.java:91`) | `vacancyFor` | meta = 8 por lote de 15 adultos (`ADULTS_PER_BATCH`, `ProfessionAssigner.java:86`) | nenhum |
| `HiringQuota.atMaximum` (`:79`) | idem | teto da política; construtor limitado a 1 (`:77,84`) | nenhum |
| `VacancyEnforcer.enforceVacancies` (`core/worker/service/VacancyEnforcer.java:72-86`) | `dismissExtraWorkers` (`VillagerRegistration.java:263`) | **devolve sempre `Set.of()`** | nenhum [FATO] |
| `VillagerRegistration.dismissExtraWorkers` (`:263`) | `registerVillagers` (`:160`) | chama o `VacancyEnforcer`; o corpo de limpeza só roda se vier não vazio | efetivamente nenhum |
| `VillageFoundation.ensure` (`fabric/integration/VillageFoundation.java:75`) | `detectAround` (`VillageAdoption.java:357`) | cria adultos fundadores só na criação ou quando a casa sobe (N1, Regra 298) | `world.spawnEntity` (`:136,167`) |
| `VillageMeals.tick` (`fabric/work/VillageMeals.java:87`) | `tickActiveServer` (`VillageDetectionHandler.java:378`) | ao fim do expediente, doa comida até 12 pontos por adulto (`BREEDING_FOOD`, `:57`) | tira dos baús, põe no inventário |
| `VillageMood.meet` (`fabric/work/VillageMood.java:60`) | `ColonyCycleRunner.java:198` | mede humor; infeliz segura filhos (`setBreedingAge`), feliz reduz a espera (`:113,123`) | muda `breedingAge` dos adultos |
| `BedChoice.pass` (`fabric/work/BedChoice.java:136`) | `StrandedEscape.tick` (`StrandedEscape.java:105`) | ao amanhecer, 1 vez por dia e por colônia com caixa (`:136-150`), troca camas (Regra 74) | `apply` (`:257`) troca HOME e baú |
| `BedPlan.plan/leave` (`core/coordination/BedPlan.java:98,180`) | `BedChoice.reassign` (`:161`) | decide trocas se ganho >= 16 blocos (`MIN_GAIN`, `:33`) | nenhum (puro) |
| `HomeMove.move` (`fabric/work/HomeMove.java:101`) | `HomeMove.pass` (`:75`) | após 2 desistências abaixo do trabalho, dá cama livre na altura ou troca com adulto sem ofício | muda HOME, `STORAGES.remove` (`:146,151`) |
| `NightHome.check` (`fabric/work/NightHome.java:108`) | `NightHome.pass` (`:72`) | sem caminho (128 blocos, 4x nós) e parado em 2 checagens, leva à cama | teleporte via `BedTeleport` |
| `BoxBeds.count` (`fabric/work/BoxBeds.java:55`) | tick a cada 600 (`EVERY`, `:26`), registrado em `VillageColonyMod.java:212` | conta POI HOME na caixa, só com todos os chunks carregados | `Colony.countBeds` |
| `VillagerLifecycleHandler.onDeath/onConversion` (`fabric/event/VillagerLifecycleHandler.java:54,94`) | eventos Fabric (`:50-51`) | esquece o trabalhador, solta tarefas e baú | `WORKERS.remove`, `STORAGES.remove` (`:168-169`) |
| `dismissColony` (`:118`) | `dismissIfAbandoned` (`:103`) | ao abandonar, esquece todos os trabalhadores da colônia | idem |

## 5. Estados
- Aldeão: não registrado, registrado sem ofício, com ofício, removido. Transições: `workers.register` (`VillagerScanner.java:157`), `Worker.assign` só se sem ofício (`core/worker/model/Worker.java:230-234`, Regra 383), `forget` (`VillagerLifecycleHandler.java:134`).
- **Ofício não troca:** `assign` ignora quem já tem ofício (`Worker.java:230`). `Worker.unassign` (`:239`) e `Worker.giveUpProfession` (`:264`) existem, mas só testes os chamam (`WorkerTest.java:76,272`, `BuilderMaterialsGameTest.java:149`, `WorkerEquipmentGameTest.java:890`). [FATO] por `grep` em `src/main`.
- **Perda do ofício hoje só acontece por:** morte, conversão em zumbi, abandono da colônia (remove o registro, `VillagerLifecycleHandler.java:123`). [FATO]
- Morte: só o evento prova (`:39-43`); ausência na varredura não conta. Observação de sumiço sem morte: `PhantomWorkerLog` (descartado como falso positivo em 08).
- Em memória: `WorkerHousingNeeds.WORKERS`, `BedChoice.WORKED/DAY_DONE`, `HomeMove.PENDING/COUNTS/WARNED`, `NightHome.NEXT_CHECK/STILL`, `HomeChestMoves.LAST_STAY`, `VillageMood.LAST`, `VillageMeals.SERVED_ON`; todos registram limpeza em `ServerMemory` (`BedChoice.java:53`, `HomeMove.java:43`, `NightHome.java:34`). Persistido: `Worker` (profissão, tally) no save da colônia (`ColonySaveReader.java:312`); política de ofícios em `ProfessionPolicySavedData` (sem versão, VC-SAVE-0001); baú da casa como attachment persistente (`HomeChestMoves.java:35`).
- Nascimento: **o mod não cria filhos.** A procriação é vanilla. O mod só (a) doa comida (`VillageMeals`), (b) mexe na espera de reprodução por humor (`VillageMood.apply`, `:113,123`) e (c) lê o evento de comer (`VillagerEntityMixin.java:42`, `VillagerMeals.ate`). [FATO]
- Crescimento: bebês são registrados mas não empregados (`VillagerScanner.java:332-334`); ao crescerem viram elegíveis no ciclo seguinte. Não há código do mod que acelere ou retarde o amadurecimento. [FATO] (busca por `setBreedingAge` só acha fundação, animais e humor).
- Velhice: a Regra 47 diz que o aldeão não envelhece nem morre de velhice; não há código do mod para isso (comportamento vanilla). [NÃO VERIFICADO]

## 6. Entradas e saídas
- Lê: `VillagerEntity` vivos na caixa (`VillagerScanner.java:128`), POI HOME, memória `HOME` do Brain, inventário e baús, `ProfessionPolicySavedData` (`VillagerRegistration.java:171`).
- Escreve: `WORKERS`, `STORAGES`, memória HOME e tickets de POI (`HomeMove.java:143-144`), nome e equipamento (`WorkerNameplate`, `WorkerEquipment`), baús e marcas, `breedingAge`, itens no inventário dos aldeões.
- Eventos: `AFTER_DEATH`, `MOB_CONVERSION`, tick do servidor, `END_SERVER_TICK` (`BoxBeds`).
- Rede: `ProfessionPolicyNetworking` exige permissão 2 (`:13,34`).

## 7. Dependências
- Depende de: Colônia (`Colony`, `VillageBounds`), Estoque/Baús (`ChestScanner`, `ChestSpawner`, `ColonyChests`), Trabalhador (`WorkerService`), Navegação (`ReachMap`, `BedTeleport`), Vanilla (Brain `HOME`, POI, reprodução).
- Dependem dele: Planejamento de obra (`HousePlans.needsHouse`, `HousePlans.java:202`), todos os ofícios (registro de quem trabalha), telemetria (`VillageDiary`, `ProfessionWatch`).

## 8. Regras
| ID | Título curto | Onde o código cita |
|---|---|---|
| 2 | Colher no tempo de ferramenta | `VillagerRegistration.java:212` (citação lateral, sobre equipar) |
| 4 | Dois por profissão | substituída na prática (RULES); não citada |
| 8 | Baú ao lado de cada cama | não citada por número; `ChestSpawner`, `HomeChestMoves` |
| 11 | Uma de cada profissão | `VillagerRegistration.java:159`, `VillagerScanner.java:387`; descreve substituição que hoje não acontece (§10) |
| 38 | Contratar primeiro a profissão da demanda | não citada por número; `HiringQuota.demandedVacancy` (`:34`) |
| 46 | Fome só decide a procriação | não citada; `VillageMeals` |
| 47 | Não envelhece nem morre de velhice | não citada; sem código [NÃO VERIFICADO] |
| 74 | Cama mais perto do trabalho | `BedChoice.java:40,92`, `BedPlan.java:19` |
| 142 | À noite só o preso vai à cama | `NightHome.java:22` |
| 145 | Camas = as da caixa | `BoxBeds.java:15` |
| 189 | Sem ofício vira lenhador se a obra pede madeira | `HiringQuota.java:53`, `ProfessionAssigner.java:322` |
| 217 | Ceia alimenta com trigo de qualquer baú | `VillageMeals.java:45,149` |
| 233 | Vaga segue a falta | `ProfessionAssigner.java:295` |
| 245 | Cama longe vem para perto | `BedChoice.java:180`, `BedPlan.java:61` |
| 273 | Um construtor por vila | `HiringQuota.java:76,83` |
| 274, 286 | Obra/boca da mina valem como trabalho na escolha de cama | `BedChoice.java:92,102` |
| 298 | Vila nova enxuta; sobra fica sem ofício | `VillageFoundation.java:66,103`; `ProfessionAssigner.java:321` |
| 330, 357 | Zelador (vaga e segunda vaga) | `ProfessionAssigner.java:282,285` |
| 341 | Contratado perde ofício Vanilla | `VillagerRegistration.java:176` |
| 383 | Ofício não troca e a troca é dita | `Worker.java:228`, `ProfessionWatch.java:19` |
| 202 | Revogada (ADR-047) | aparece na coluna `rules` de `VacancyEnforcer` em `classes.csv`; a regra está revogada |

## 9. Testes
- Unitários: `ProfessionAssignerTest`, `ProfessionFloorTest`, `ProfessionGrowthTest`, `ProfessionShunTest`, `ProfessionChurnTest`, `ProfessionDemandTest`, `ProfessionPolicySetTest`, `ProfessionPolicyTest`, `ProfessionPolicySavedDataTest`, `ProfessionPolicyPayloadCodecTest`, `BedPlanTest`, `WalksTest`, `VillageHappinessTest`, `WorkerTest`, `WorkerStrikesTest`, `HiringProperties`.
- GameTests: `BedChoiceGameTest`, `HomeMoveGameTest`, `NightHomeRangeGameTest`, `BedTeleportGameTest`, `VillageFoundationGameTest`, `VillageMoodGameTest`, `VillageMealsGameTest`, `WorkerLossGameTest`, `AbandonedColonyGameTest`, `FreeChestCountGameTest`, `ChestSpawnerGameTest`, `ChestPlacerGameTest`, `ProfessionPolicyPermissionGameTest`.
- **Não coberto:** `ProfessionWatch` (nenhum teste cita, Regra 383); `VillagerRegistration.registerVillagers` direto (só `FreeChestCountGameTest`); `VillagerLifecycleHandler.onConversion` e a rota de morte real; `WorkerHousingNeeds` só em `HousePlansTest`; reprodução vanilla sob `VillageMood` em vila grande; registro de aldeão de fora da vila (§10 item 3). [FATO] por `grep -rlw`.

## 10. Riscos, problemas e conflitos
1. **`VacancyEnforcer` e `dismissExtraWorkers` são código morto com comentário vivo.** `enforceVacancies` devolve `Set.of()` (`VacancyEnforcer.java:83-85`); o corpo de `dismissExtraWorkers` (`VillagerRegistration.java:263-330`) não roda. O mapa 03 §6 ainda desenha "ComOficio → Empregavel: vagas sobrando (dismissExtraWorkers)" e "3 desistências (Worker:264-283)". Ambas as transições não ocorrem em produção. Os comentários de `VillagerRegistration.java:159` e `VillagerScanner.java:387` ainda prometem a troca de vaga da Regra 11. [FATO] Sem ID em 08. Proposta nova (S4).
2. **`Worker.giveUpProfession` e `Worker.unassign` sem chamador em `src/main`** (`Worker.java:264`, `:239`). O comentário de `WorkerStrikes.java:33` e o de `ProfessionAssigner.java:164` ainda dizem que três desistências largam o ofício. [FATO] Documentação enganosa em relação à Regra 383 (S4). A mesma proposta nova do item 1.
3. **`scan` registra qualquer aldeão vivo na caixa de 128 blocos**, de qualquer vila ou do jogador (`VillagerScanner.java:128-146`). O único filtro é bebê/nitwit para emprego (`:332`). Aldeão trazido para trading hall dentro da área vira trabalhador. [INFERÊNCIA]; efeito em jogo [HIPÓTESE]. S3 proposto.
4. **Abandono apaga os ofícios** (`dismissColony`, `VillagerLifecycleHandler.java:118-125`) e a marca "oscila" (`ColonyAbandonment.java:158-159`). Ver `colonia.md` §10 item 3. [FATO]/[HIPÓTESE]
5. **`WorkerHousingNeeds` não limpa por fusão** (a colônia absorvida mantém entradas, `WorkerHousingNeeds.java`; `ColonyMerge.java:81-125` não a toca). `needsHouse(colonyId)` só depende da chave (`WorkerHousingNeeds.java:39`). Efeito: casa pedida para colônia que já não existe é inofensivo; o risco é só vazamento. [INFERÊNCIA] S4.
6. **`BedChoice.pass`, `NightHome.pass` e `BoxBeds` iteram todas as colônias** (`BedChoice.java:145`, `NightHome.java:81`, `BoxBeds.java:39`) sem filtro de "atendida" em `BedChoice` e `BoxBeds`. `NightHome` filtra por `VillageFocus.isWorking` (`NightHome.java:82`). `BoxBeds` varre POI de todos os chunks da caixa de cada colônia a cada 600 ticks, só se todos carregados (`BoxBeds.java:61`). Custo não medido, fora de `CycleCost` (parte de VC-PERF-0001). [HIPÓTESE]
7. **`HomeMove.move` apaga o baú dos dois** (`STORAGES.remove`, `HomeMove.java:146,151`) e confia na varredura seguinte para reivindicar o baú novo. Entre as duas passagens o trabalhador fica sem baú; o item já aparece como risco de desempenho de ofício. [INFERÊNCIA] S4.
8. **`HomeLeash` não foi lida** (fora do pedido). Ver VC-CONFLICT-0002 em 08.
9. **Dois `ColonyState` com o mesmo nome** (`fabric/work/ColonyState` e o enum do Core, importado em `VillagerRegistration.java:10`); risco de confusão ao ler. S4. [FATO]
10. **Cobertura de política:** `ProfessionPolicyUpdatePayload` exige nível 2 (`ProfessionPolicyNetworking.java:34`). Não vi falha. Os comandos `/vc salvar` e `/vc blocos` sem nível seguem em VC-SEC-0001 (08).

## 11. Limitações desta ficha
Não li `Worker`/`WorkerService` por inteiro, `ProfessionDemand`, `HiringLog`, `GradeCrew`, `ChestScanner`, `ChestSpawner`, `BedTeleport`, `HomeLeash`, `VillagerMeals`, `VillageFoundation` além do cabeçalho, `ProfessionWatch` além do javadoc. Não rodei testes nem jogo.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Todo adulto vivo da vila com ofício mantém o mesmo `ProfessionType` ao longo de 3 dias de jogo; `VC_PROFESSION_CHANGE` não aparece fora de morte, conversão ou abandono (Regra 383).
2. `./gradlew test` passa em `ProfessionAssignerTest`, `ProfessionFloorTest`, `ProfessionGrowthTest`, `BedPlanTest`; `runGametest` passa em `BedChoiceGameTest`, `HomeMoveGameTest`, `NightHomeRangeGameTest`, `VillageFoundationGameTest`, `WorkerLossGameTest`.
3. Vila nova nasce com no máximo um adulto por ofício da fundação (log "Foundation for colony … spawned N adults") e passa de 15 adultos só por procriação.
4. Nenhum aldeão passa a noite a mais de 128 blocos da cama sem ser levado (`VC_EVENT` de teleporte por noite medido pelo `game_report.py`).
5. `grep` por `giveUpProfession`/`enforceVacancies` em `src/main` tem resultado coerente com o que o mapa 03 desenha (ou o código morto é removido).
