# Ficha — Colônia

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- Nome: Colônia (detecção, adoção, identidade, caixa, expansão, fusão, abandono, foco do jogador).
- Pacotes: `core/colony/{model,service}`, `core/coordination` (parte), `fabric/event`, `fabric/integration`, `fabric/work` (parte).
- Classes principais (15):
  `core/colony/model/Colony.java` (480 linhas), `core/colony/model/VillageBounds.java` (260),
  `core/colony/service/ColonyService.java` (286), `core/colony/service/VillageDetector.java` (357),
  `core/colony/service/ColonyAbandonment.java` (172), `core/coordination/ColonyIdentity.java` (167),
  `core/coordination/ColonyMerge.java` (126), `core/coordination/VillageExpansion.java` (242),
  `core/coordination/VillageGrowth.java` (90), `fabric/event/VillageAdoption.java` (488),
  `fabric/event/VillageDetectionHandler.java` (499), `fabric/event/ColonyMergeTrigger.java` (179),
  `fabric/event/VillageMeasure.java` (105), `fabric/integration/VillageFocus.java` (164),
  `fabric/integration/VillageScanner.java` (276).
- Também: `fabric/integration/SimulatedObserver.java`, `fabric/work/VillageExpansionSurvey.java` (145), `fabric/work/BoxBeds.java`.
- Total de tipos lidos: 13 em `core/colony` (10 model, 3 service) + 6 em `core/coordination` + 9 em fabric = 28. [FATO] contagem por `wc`/`ls`; `VillageZone`, `ColonyStateLog`, `ClusterRejection` não foram lidos por inteiro.
- `ColonyGoals` (`core/coordination/ColonyGoals.java:1-60`) **não** é "meta da colônia" no sentido de estado: é a meta de estoque por recurso (Regra 1). Pertence ao subsistema Estoque. [FATO]

## 2. Objetivo e responsabilidade
Achar uma vila vanilla, adotá-la como colônia, dar-lhe identidade, centro e caixa, deixá-la crescer, fundir duplicatas e
marcá-la como abandonada quando a vila some. Só trabalha com jogador por perto (`VillageFocus`).
**Não é dele:** contratar aldeões (População), construir, planejar lote (Construção), grafo de ruas, estoque.

## 3. Arquitetura interna
- Core puro: `Colony` (estado), `VillageDetector` (regras ADR-003), `ColonyService` (registro), `ColonyAbandonment`, `ColonyIdentity`, `ColonyMerge`, `VillageBounds`, `VillageGrowth`, `VillageExpansion`.
- Fabric: `VillageDetectionHandler` (gatilhos e ciclo longo) chama `VillageAdoption` (detecção, adoção, abandono, ciclo de vida). `VillageScanner` lê POI e aldeões. `VillageMeasure` mede a caixa. `ColonyMergeTrigger` decide fusão. `VillageFocus` diz quem trabalha.

```mermaid
flowchart TD
  CL[CHUNK_LOAD: onChunkLoad] --> P[pending, 1 por tick]
  P --> DA[VillageAdoption.detectAround]
  PL[ciclo longo 600 ticks: jogadores] --> DA
  DA --> SV[VillageScanner.survey]
  SV --> ID[ColonyIdentity.ownerOf]
  ID -->|dona achada| REG[so registra aldeoes]
  ID -->|vila nova| AD[ColonyService.adopt + BigHouseFoundation]
  AD --> M[VillageMeasure.measure: caixa]
  PL --> SO[detectFromColonyCenters: sonda]
  SO --> J[ColonyAbandonment.judge]
  J --> ST[setState STABLE/ABANDONED]
  PL --> MG[ColonyMergeTrigger]
```

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `VillageDetectionHandler.onChunkLoad` (`fabric/event/VillageDetectionHandler.java:242`) | evento `CHUNK_LOAD` (`:140`) | enfileira chunk com cama (POI HOME), teto 256 (`:113`) | só a fila `pending` (`:124`) |
| `drainOnePending` (`:270`) | `tickActiveServer` (`:356`) | 1 gatilho por tick; descarta cama já conhecida (`:284-296`) | chama `detectAround` |
| `VillageAdoption.detectAround` (`fabric/event/VillageAdoption.java:261`) | `drainOnePending`, ciclo longo (`VillageDetectionHandler.java:403`), sonda (`VillageAdoption.java:80`) | varre, resolve dono, adota, funda | cria colônia, `BigHouseFoundation.ensure` (`:324`), baús, animais, árvores |
| `ColonyIdentity.ownerOf` (`core/coordination/ColonyIdentity.java:69`) | `detectAround` (`VillageAdoption.java:286`) | 4 perguntas: centro a 64, dentro da caixa (+16), mesma vila gerada, perto de construção (32) | nenhum |
| `ColonyService.adopt` (`core/colony/service/ColonyService.java:86`) | `detectAround` (`:321`) | acha colônia a 64 do centro ou cria; `observe`; força ACTIVE | muda registro |
| `VillageAdoption.detectFromColonyCenters` (`:61`) | ciclo longo (`VillageDetectionHandler.java:430`) | sonda a partir do centro de cada colônia **atendida** | mede caixa, julga abandono |
| `ColonyAbandonment.judge` (`core/colony/service/ColonyAbandonment.java:73`) | `judgeAbandonment` (`VillageAdoption.java:108`) | devolve `STABLE`, `ABANDONED` ou vazio | nenhum (puro) |
| `VillageAdoption.judgeAbandonment` (`:105`) | `detectFromColonyCenters` | aplica o veredito, exceto se há 3+ trabalhadores na caixa (`:110`, `:134-146`) | `setState` (`:114`), `dismissIfAbandoned` (`:126`) |
| `Colony.observe` (`core/colony/model/Colony.java:361`) | `adopt` | conta camas; só a sonda própria move o centro; após medida, só atualiza a memória da sonda (`:391-393`) | muda centro/camas |
| `VillageMeasure.measure` (`fabric/event/VillageMeasure.java:36`) | `detectAround` (`:368`), sonda (`:74`) | caixa = vila gerada ou 144x144 típica (`VillageBounds.java:37`), soma construções | `colony.measure`, `TerrainSnapshot.start` (`:67`) |
| `Colony.measure/grow` (`Colony.java:248`, `:274`) | `VillageMeasure`, `VillageGrowth` | 1ª medida centra a caixa e põe o centro no meio; depois só cresce (Regra 141) | muda `bounds` |
| `VillageGrowth.byPiece/byRoad` (`core/coordination/VillageGrowth.java:33`, `:56`) | construção e rua | crescem a caixa pela peça (+claim 16/24) | muda `bounds` |
| `VillageGrowth.byStrip` (`:45`) | **ninguém em `src/main`** | cresceria a caixa por faixa | nenhum [FATO, ver §10] |
| `VillageExpansionSurvey.sweptWithoutLot` (`fabric/work/VillageExpansionSurvey.java:54`) | planejador (fora do escopo) | mede 4 lados, escolhe o melhor alcançável por rua, no máx. 1 por 30 min (`:36`) | `VillageExpansion.annexed`, `StripRoad.lead` (`:94-95`) |
| `ColonyMergeTrigger.mergeTouchingColonies` (`fabric/event/ColonyMergeTrigger.java:67`) | ciclo longo (`VillageDetectionHandler.java:437`) | funde pares até não sobrar | `ColonyMerge.merge`, `RoadNetwork.merge` (`:75`) |
| `ColonyMerge.merge` (`core/coordination/ColonyMerge.java:81`) | trigger | move trabalhadores, tarefas, obras, construções, mina; `colonies.remove(from)` (`:120`) | remove a absorvida |
| `VillageFocus.attend` (`fabric/integration/VillageFocus.java:50`) | `onServerTick` (`VillageDetectionHandler.java:330`) | marca presença do jogador a cada 20 ticks | `Colony.attend` |
| `VillageAdoption.updateLifecycles` (`:216`) | ciclo longo (`VillageDetectionHandler.java:426`) | ACTIVE/DORMANT por `shouldTick` do chunk do centro | `setLifecycle` |

## 5. Estados
- Dois eixos: `ColonyLifecycle {ACTIVE, DORMANT}` (`core/colony/model/ColonyLifecycle.java:51-62`) e `ColonyState {STABLE, PRODUCTION, EXPANSION, ABANDONED}` (`ColonyState.java:10-41`).
- Lifecycle: nasce DORMANT ao ler o save (`data/save/ColonySaveReader.java:261`); `adopt` força ACTIVE (`ColonyService.java:103`); `updateLifecycles` alterna por `shouldTick` (`VillageAdoption.java:216-240`), só para colônia atendida (`VillageDetectionHandler.java:426`).
- State: `STABLE` ao criar (`Colony.java:122`). **Único `setState` de produção:** `VillageAdoption.java:114`.
- **VC-ARCH-0003 fechado:** `ColonyAbandonment.judge` só devolve `ColonyState.STABLE` (`ColonyAbandonment.java:93`), `ColonyState.ABANDONED` (`:110`) ou vazio (`:96`, `:101`, `:107`). `PRODUCTION` e `EXPANSION` não são produzidos por nenhum código de produção. Só aparecem em testes (`ColonyTest.java:45,55`, `ColonyLifecycleTest.java:39,61`) e na leitura do save (`ColonySaveReader.java:355-361`). [FATO]
- Revive: ABANDONED volta a STABLE só com 2 leituras seguidas (`READS_TO_REVIVE=2`, `ColonyAbandonment.java:51,90`). O contador `REVIVAL_READS` vive em memória (`:53`) e é limpo por `ServerMemory` (`:45`).
- Em memória: `pending`, `overlapsReported` (`VillageDetectionHandler.java:124,132`), `REVIVAL_READS`, 6 mapas estáticos de `VillageExpansion` (`:73-88`), `LAST_ANNEX` (`VillageExpansionSurvey.java:38`). Persistido: colônia, estado, lifecycle, caixa (`VillageBoundsSave`), `observedBeds`. [INFERÊNCIA] a partir de `ColonySaveReader.java` e do ponteiro de `persistencia.md`; o conteúdo exato do save não foi relido aqui.
- Presença: `attend` guarda `arrivedAt`/`attendedAt` (`Colony.java:281-290`); atendida = presente e há 1200 ticks (`SETTLE_TICKS`, `:219`; `PRESENCE_GAP_TICKS=40`, `:225`).

## 6. Entradas e saídas
- Lê: POI `HOME` por chunk e por raio 64 (`VillageScanner.java:152-176`), aldeões vivos na área (`:233`), vila gerada (`GeneratedVillages.boundsAt`), posição de jogadores, `shouldTick`.
- Escreve no mundo: `BigHouseMOD`, baús ao lado da cama (`VanillaBedChests.ensure`), 2 de cada animal, bosque inicial (`VillageAdoption.java:376-378`), foto do terreno (`VillageMeasure.java:67`).
- Escreve no registro: `COLONIES`, `bounds`, `state`, `lifecycle`; na fusão, `WORKERS`, `TASKS`, `CONSTRUCTIONS`, `BUILDINGS`, `MINES` (`ColonyMerge.java:98-118`).
- Logs: `ColonyStateLog.transition` (`VillageAdoption.java:120`), "Colony created", "Deferred colony adoption" (`:334`), `VC_ROAD_MERGE` (`ColonyMergeTrigger.java:77`).

## 7. Dependências
- Depende de: Construção (`BuildingRegistry`, `BigHouseFoundation`, `ConstructionService`), Trabalhador (`WorkerService`, `VillagerRegistration`), Ruas (`RoadNetwork.merge`), Persistência (`ColonySaveReader`), `GeneratedVillages`.
- Dependem dele: quase tudo. `VillageFocus.isWorking` é chamado por Ciclo, Zelador, Marcadores (`VillageDetectionHandler.java:383`; fan_in de `VillageFocus` = 26 em `classes.csv`).
- Fronteira: `ColonyIdentity`, `ColonyMerge`, `VillageGrowth`, `VillageExpansion` ficam em `core/coordination`, que importa `core/colony` (`ColonyIdentity.java:3-9`). [FATO] é a exceção declarada no `AGENTS.md` ("core/coordination").

## 8. Regras
| ID | Título curto | Onde o código cita |
|---|---|---|
| 12 | Centro em bloco que existe | não citada no código; `VillageDetector.evaluate` (`:173`) usa `findMeetingPoint` ou `anchoredCenterOf` (`:191`, `:298`) [NÃO VERIFICADO se o bloco existe] |
| 56 | Expansão só com rua e obra | `VillageExpansion.java:20`, `VillageBounds.java:82,94`; teto de 30 min em `VillageExpansionSurvey.java:36` |
| 61 | Abandono: sem vila à vista, nem na caixa, e <3 trabalhadores | não citada por número; `ColonyAbandonment.sees` (`:127-142`), `VillageAdoption.PEOPLE_TO_STAY` (`:131`) |
| 62 | Trabalha com jogador a até 48 da caixa | não citada por número; `VillageFocus.PERIMETER=48` (`:41`), `isInside` (`:85`) |
| 102 | 2 de cada animal na fundação | não citada; `VillageFarmAnimals.seedInitial` (`VillageAdoption.java:378`) |
| 105 | Duas colônias da mesma vila viram uma | não citada por número; `ColonyMergeTrigger.java:25`, `ColonyIdentity.java:20` (citam ADR-007/E51) |
| 106 | A vila é uma caixa | não citada por número; `VillageMeasure.java:36`, `VillageBounds.java:37` |
| 109 | `BigHouseMOD` na adoção | não citada por número; `VillageAdoption.java:324-337` |
| 141 | O centro não muda | `Colony.java:235,243,410` |
| 145 | Camas = as da caixa | `Colony.java:164,391`, `BoxBeds.java:15` |
| 260 | Boca da mina na borda após a casa | `VillageAdoption.java:370-372`, `VillageDetectionHandler.java:199` |

## 9. Testes
- Unitários (JUnit): `ColonyAbandonmentTest` (11 `@Test`), `ColonyMergeTest` (9), `ColonyIdentityTest` (10), `VillageDetectorTest`, `ColonyAdoptionTest`, `ColonyOverlapTest`, `PartialObservationTest`, `JoinSameVillageTest`, `ClusterRejectionTest`, `ColonyServiceTest`, `ColonyLifecycleTest`, `VillageBoundsTest`, `ColonyBoundsTest`, `VillageGrowthTest`, `VillageExpansionTest`, `VillageFocusTest`, `SimulatedObserverTest` (todos em `src/test`).
- GameTests: `AbandonedColonyGameTest`, `ColonyMergeTriggerGameTest`, `ColonyDetectionGameTest`, `ColonyEnduranceGameTest`, `BedWindowGameTest`, `VillageFocusPlayerGameTest`, `VillageExpansionGameTest`, `StripLotOpeningGameTest` (em `src/gametest`).
- **Não coberto:** `VillageMeasure` (nenhum teste cita a classe); `VillageAdoption.detectAround` só aparece em `GroundPickupGameTest`; sondagem de abandono com chunk parcialmente descarregado; `ColonyMerge` com estados diferentes (ABANDONED x STABLE); limpeza de estáticos da absorvida; `VillageGrowth.byStrip` (sem chamador e sem teste). [FATO] por `grep -rlw`.

## 10. Riscos, problemas e conflitos
1. **VC-ARCH-0003 (já em 08):** confirmado. `PRODUCTION` e `EXPANSION` são valores mortos em produção (§5). Sugestão: decidir remover os valores ou implementá-los. [FATO]
2. **Mapa 03 §6 desatualizado quanto à transição "3 desistências":** `Worker.giveUpProfession` (`core/worker/model/Worker.java:264`) não tem chamador em `src/main`; só testes. Pertence à ficha de População, citado aqui por cruzar o estado ABANDONED. [FATO]
3. **Abandono dispensa todos os trabalhadores** (`VillagerLifecycleHandler.dismissColony`, `:118-125` remove cada `Worker` do registro). Ao voltar, a vila re-registra e re-contrata, e o ofício pode mudar, o que o espírito da Regra 383 proíbe. O próprio código admite que "a marca oscila" (`ColonyAbandonment.java:158-159`). [FATO] no dispensar; [HIPÓTESE] no efeito em jogo.
4. **Falso abandono por entidade descarregada:** `peopleStillHome` usa `world.getEntity` (`VillageAdoption.java:140`), que devolve null para aldeão em chunk descarregado; caixa de 144 blocos pode ter chunks fora de simulação. A guarda dos 3 trabalhadores pode contar menos. [HIPÓTESE]
5. **Detecção roda em todo mundo, simulação só no Overworld:** `for (ServerWorld world : server.getWorlds())` (`VillageDetectionHandler.java:401-404`) chama `detectAround`, mas `Colony` não tem campo de dimensão (grep sem resultado) e a simulação usa `server.getOverworld()` (`:423-437`). O comentário em `VillageAdoption.java:208` diz "consulta apenas o Overworld". Cama+aldeões no Nether/End poderiam criar colônia com coordenadas do Overworld. [HIPÓTESE] raro. Além disso `pending` guarda `ChunkPos` sem mundo (`:124`) mas `onChunkLoad` recebe qualquer mundo (`:242`).
6. **`VillageGrowth.byStrip` é código morto** (`VillageGrowth.java:45`): nenhum chamador em `src/main` ou testes. Coerente com a Regra 56 ("nunca com faixa vazia"), mas o javadoc de `VillageExpansion` ainda descreve a opção C como "anexa STRIP blocos" (`:26-27`). [FATO]
7. **Estáticos de `VillageExpansion` não limpam por colônia absorvida:** `MISSES`, `OPENED`, `EDGE_TURN`, `SIDE`, `PENDING`, `STRIP_AWAITS` (`:73-88`) só se limpam em `clearAll` (`:228`); `ColonyMerge.merge` não os toca (`ColonyMerge.java:81-125`). `SIDE` e `PENDING` não são persistidos: reiniciar o servidor esquece para onde a vila crescia. Entra em VC-DEBT-0001 (estáticos). [FATO] na ausência de limpeza; [HIPÓTESE] no efeito.
8. **Fusão ignora `ColonyState` e `ACTIVITY_TRACES`:** o sobrevivente mantém o próprio estado; se ele é ABANDONED e a absorvida STABLE, o estado não é reconciliado. O histórico de traços não migra (**VC-SAVE-0003 já em 08**). [FATO] sem código de estado em `ColonyMerge`; [INFERÊNCIA] no efeito.
9. **Documentação:** `VillageFocus.attended` diz "até 5 minutos" (`VillageFocus.java:97`) e a regra real é 1200 ticks de assentamento + folga de 40 (**VC-DOC-0001 já em 08**). Há dois tipos chamados `ColonyState` (`core/colony/model/ColonyState` e `fabric/work/ColonyState`, usado em `BiomeCheck.java:156`), risco de confusão. [FATO]
10. **`VillageFocus.isWorking` sem jogador devolve true** (`VillageFocus.java:151-157`) para servidor vazio sem bancada. O handler de produção pausa antes (`VillageDetectionHandler.java:323-325`), mas outros chamadores diretos não. [INFERÊNCIA]
11. **Custo:** `ColonyIdentity.ownerOf` percorre `buildings.all()` para cada candidato (`ColonyIdentity.java:107`), e `mergeOnePair` é O(n²) com consulta a estrutura gerada (`ColonyMergeTrigger.java:94-116`). Sem medição aqui; ver VC-PERF-0001. [HIPÓTESE]

## 11. Limitações desta ficha
Não li `VillageZone`, `ColonyStateLog`, `ClusterRejection`, `VillageCandidate`, `VillageHappiness`, `ColonySaveReader` por inteiro, `GeneratedVillages`, `BigHouseFoundation`, `StripRoad`, `RoadNetwork`. `ColonyGoals` só o cabeçalho. Não rodei Gradle nem o jogo. Não reproduzi nenhum risco.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Cada valor de `ColonyState` é produzido por algum caminho ou removido; `grep "ColonyState\.\(PRODUCTION\|EXPANSION\)"` em `src/main` retorna resultado coerente com a decisão.
2. `ColonyAbandonmentTest`, `ColonyMergeTest`, `ColonyIdentityTest` e `AbandonedColonyGameTest` passam no CI (`./gradlew test`, `./gradlew runGametest`).
3. Em jogo: vila com jogador dentro por 1 minuto aparece como "attended" no log e, ao sair, "rests"; nenhuma colônia vira ABANDONED com 3 ou mais trabalhadores vivos na caixa (linha `ColonyStateLog`).
4. Dois aglomerados da mesma vila gerada resultam em uma só colônia (`Colony … absorbed colony …` no log, sem BigHouseMOD duplicada).
5. Após reiniciar o servidor, a caixa, o centro e o estado da colônia são os mesmos (comparar `/vc dados` antes e depois).
6. Cama ou aldeão no Nether/End não cria colônia (teste novo, se o autor aceitar a Regra).
