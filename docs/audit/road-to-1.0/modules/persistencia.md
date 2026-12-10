# Ficha — Persistência

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Nome: Persistência (saved data, migração, ciclo de vida do servidor, memória de servidor).
Pacotes: `data/save`, `fabric/event/ServerLifecycleHandler`, `core/type/ServerMemory`.
Classes principais (17 em `data/save`, 3 fora):
- `PersistentState` (5 tipos): `ColonySavedData` (chave `villagecolony_colonies`, `data/save/ColonySavedData.java:53`),
  `WorkMarksSavedData` (`villagecolony_marks`, :34), `WorkMemorySavedData` (`villagecolony_memory`, :16),
  `DemandRetrySave` (`villagecolony_demand_retries`, :21), `ProfessionPolicySavedData`
  (`villagecolony_profession_policies`, :20), `GraphModeSavedData` (`villagecolony_graph_mode`, :12). Total: 6 tipos.
- Codecs auxiliares (package-private, gravam dentro do `ColonySavedData`): `ColonySaveReader`, `SaveMigration`,
  `MineSave`, `RoadIndexSave`, `RoadRoutesSave`, `RoadGraphSave`, `RoadGraphStore`, `SweepCursorSave`,
  `ActivityTraceSave`, `VillageBoundsSave`, `MaeWorkStore`.
- Fora do pacote: `ServerLifecycleHandler` (325 linhas), `ServerMemory` (core/type).
Total de tipos no subsistema: 20 [FATO] (17 arquivos `data/save` incl. `package-info`, mais 3).

## 2. Objetivo e responsabilidade
Levar o estado das colônias do registro em memória (`VillageColonyMod.COLONIES` etc.) para o disco a cada salvamento
do mundo e no fechamento, e devolvê-lo no início. O mundo é a fonte da verdade para blocos; o save guarda só o que o
Minecraft não guarda (AGENTS.md "Invariantes"; ADR-035 §1).
**Não é dele:** progresso de obra (vem do mundo), tarefas, qualquer estado de IA do aldeão, telemetria.

## 3. Arquitetura interna
```mermaid
flowchart LR
  MEM[Registros em memoria] -- BEFORE_SAVE / STOPPING --> COPY[copyToSavedData]
  COPY --> CSD[ColonySavedData\n1 arquivo: colonias, workers, obras, predios,\nminas, ruas, sweeps, traces, roadGraphs, maeWork]
  COPY --> WMK[WorkMarksSavedData]
  COPY --> WMM[WorkMemorySavedData]
  COPY --> DRS[DemandRetrySave]
  UI[Mod Menu / /vc grafo] -- direto --> PPS[ProfessionPolicySavedData / GraphModeSavedData]
  CSD -- SERVER_STARTED --> MEM
```
- Colônia, trabalhadores, obras, prédios, minas, ruas, varreduras e traces vão no **mesmo** arquivo de propósito, para não
  haver obra órfã sem colônia (`ColonySavedData.java:~115-122`, javadoc de `projects`) [FATO].
- Marcas de trabalho vão em arquivo à parte, de vida curta (`WorkMarksSavedData.java:26-30`) [FATO].
- Migração por `SaveMigration.migrate` roda em `readNbt` antes dos leitores (`ColonySavedData.java:489`) [FATO].
- Leitura tolerante: cada entrada e cada seção têm `try/catch` que registra aviso e pula
  (`ColonySaveReader.java:151-165`) [FATO].

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `ServerLifecycleHandler.onServerStarted` (:67) | `SERVER_STARTED` (:50) | Limpa registros + `ServerMemory.resetAll` (:69-80); restaura marcas, colônias, workers, baús, obras pendentes, prédios, minas, memória, retries, traces, ruas, sweeps (:86-170) | Substitui todo estado em memória |
| `onBeforeSave` (:227) | `BEFORE_SAVE` (:51) | Se `stopping`, sai; senão `copyToSavedData` | `markDirty` nos saved data |
| `onServerStopping` (:242) | `SERVER_STOPPING` (:52) | `stopping=true` (:243), copia (:244), loga, `ColonyStateLog.report` (:257), `SweepLog.report` (:261), limpa registros (:263-270), `ServerMemory.resetAll` (:274) | Esvazia memória para o próximo mundo |
| `copyToSavedData` (:283) | os dois acima | `ColonySavedData.sync(...)` + `WorkMarksSavedData.sync*` (6 chamadas) + `WorkMemorySavedData.sync` + `DemandRetrySave.sync` | Sobrescreve o conteúdo dos 4 saved data |
| `ColonySavedData.writeNbt` (:~378) | `PersistentStateManager` | Grava colônias, workers, obras, prédios, `MineSave`, `RoadIndexSave`, `SweepCursorSave`, `ActivityTraceSave`, `roadGraphs`, `maeWork`, `SaveMigration.stamp` | Escreve NBT |
| `SaveMigration.migrate` (`SaveMigration.java:~62`) | `ColonySavedData.readNbt` | v0→v1: `BREEDER`→`SHEPHERD` (`:~100-119`); versão futura não regride; versão negativa tratada como 0 | Nunca toca o mundo |
| `ServerMemory.resetAll` (`core/type/ServerMemory.java:63`) | start e stopping | Roda cada `clearAll` inscrito; repete até ninguém novo aparecer (:72) | Zera ~218 classes com estado |
| `MineSave.read` (`MineSave.java:169`) | `ColonySaveReader` (:74) | Se `SHAPE_VERSION` (=9, :124) difere, zera `cuts` e mantém a mina (:203-207) | Mina recomeça do primeiro degrau |

## 5. Estados
- Flag `stopping` (`volatile`, :24 aprox.): `true` de `SERVER_STOPPING` até o próximo `SERVER_STARTED` (:68). Impede
  que o autosave pós-fechamento grave registros vazios sobre o save (javadoc :19-23, ADR-035 §1) [FATO].
- Em memória: registros de domínio + ~218 classes com `ServerMemory.register` (219 arquivos com a chamada, um deles
  `ServerMemory.java` em si) [FATO, contagem por grep].
- Persistido: ver tabela abaixo.

### Tabela: salvo × reconstruído do mundo × perdido ao reiniciar
| Categoria | Item | Onde | Fonte |
|---|---|---|---|
| **Salvo** | Colônias (id, centro, estado, camas observadas, marco de floresta, caixa da vila com `CURRENT_MODEL`=3) | `ColonySavedData` | `ColonySavedData.java:~385-397`, `VillageBoundsSave.java:31` |
| Salvo | Trabalhadores (villagerId, colonyId, profissão, estado) | `ColonySavedData` | `:~403-414` |
| Salvo | Obras abertas (id, blueprint, origem, estado, `deferredPieces`) — **sem** progresso | `ColonySavedData` | `:~420-448`; `openProjects` (`ServerLifecycleHandler.java:~190`) |
| Salvo | Prédios (caixa min/max, `finished`) | `ColonySavedData` | `:~455-469` |
| Salvo | Minas, índice de ruas, varreduras pausadas, traces de atividade | `ColonySavedData` via `MineSave`, `RoadIndexSave`, `SweepCursorSave`, `ActivityTraceSave` | `ColonySavedData.java:~471-476` |
| Salvo | Grafo de ruas por colônia, ligações planejadas, colunas calçadas; obras MAE | `RoadGraphStore`, `MaeWorkStore` | `ColonySavedData.java:472-473` |
| Salvo | Pedras recusadas pelo mineiro, tentativas de suprimento de árvore, plantas limpas pelo jogador, chão do jogador, rastro de volta da mina, baú por trabalhador | `WorkMarksSavedData` | `ServerLifecycleHandler.java:289-307` |
| Salvo | Memória de trabalho escolhida (ADR-039 C) | `WorkMemorySavedData` | `:309-310` |
| Salvo | Retries de demanda | `DemandRetrySave` | `:311-312` |
| Salvo (direto) | Política de profissão (Mod Menu) e modo do grafo (`/vc grafo modo`) | `ProfessionPolicySavedData`, `GraphModeSavedData` | `ProfessionPolicyNetworking.java:40-42`; `GraphModeCommand.java:77` |
| **Reconstruído do mundo** | Progresso da obra (o que já está de pé) | mundo + `ConstructionResume.resume` no 1º ciclo | `ServerLifecycleHandler.java:~118-122` (comentário) |
| Reconstruído | Blocos, baús, camas, POIs, aldeões | mundo/Minecraft | AGENTS.md "Invariantes" |
| Reconstruído | Colônias detectadas de novo se o save perdeu a entrada | `VillageDetectionHandler` | [INFERÊNCIA] |
| **Perdido** | Fila de tarefas (`TASKS`), reservas, progresso de tarefa em curso | memória | `ServerLifecycleHandler.java:266` limpa `TASKS`; não há sync de `TASKS` [FATO] |
| Perdido | Janela do `WorkTime`, diário `VillageDiary`, `CycleCost`, `BlockLedger`, `KeepLedger` do dia | memória | não há sync em `copyToSavedData` [FATO] |
| Perdido | Lote do `ActionJournal`/`BlockJournal` ainda não gravado (até 10 s) em **crash** | memória | `ActionJournal.java:50`; flush no stopping `:78` [FATO] |
| Perdido | Mapa de ruas do jogador (`RoadMapSync.WATCHERS`), `/vc salvar` pendente | memória | `RoadMapSync.java:~62`; `SnapshotCommand.java:~66` [FATO] |
| Perdido em crash | Tudo desde o último autosave (a cópia só ocorre em `BEFORE_SAVE`/stopping) | — | `ServerLifecycleHandler.java:~213-221` javadoc [FATO] |

## 6. Entradas e saídas
- Lê: `PersistentStateManager` do Overworld (`ColonySavedData.java:186-189`, `*.get(server)` em todos); registros em memória.
- Escreve: arquivos `data/villagecolony_*.dat` do mundo (chaves acima).
- Não lê nem escreve o mundo (`SaveMigration` javadoc: "Nunca edita o mundo") [FATO].

## 7. Dependências
Depende de: `core/colony`, `core/worker`, `core/construction`, `core/mine`, `core/coordination` (tipos), Fabric
`ServerLifecycleEvents`. Dependem dele: `fabric/work/*` (`WorkMemory`, `MineMarks`, `TaskProgressWatch`), comandos
(`GraphModeCommand`), rede (`ProfessionPolicyNetworking`), `SweepPersistence`. Toda classe com estado depende de
`ServerMemory` (219 inscrições).

## 8. Regras
- Regra 56 (caixa do modelo; `VillageBoundsSave.CURRENT_MODEL`=3): citada em `VillageBoundsSave.java:31` [FATO].
- Regras 225 e 388 (trava de trecho, ligações planejadas sobrevivem à troca do grafo): `RoadGraphStore.java:~49` [FATO].
- Regra 390 (colunas calçadas, teto 32.768): `RoadGraphStore.java:~17-21` [FATO].
- Regra 330 (Zelador entra no fim da ordem): `ProfessionPolicySavedData.java:~88` [FATO].
- ADR-035 §1 (copiar em cada salvamento; `stopping`), ADR-025 (marcas), ADR-039 C (memória), ADR-043 (grafo): citadas
  nos javadocs. ADR-028/034 (recurso sem origem física): [NÃO VERIFICADO] aqui.
- Não declaro implementada nenhuma delas só pela citação.

## 9. Testes
Unitários (`src/test/java/com/villagecolony/data/save/`): `ColonySavedDataTest`, `ColonySaveFuzzTest`, `SaveMigrationTest`,
`MineSaveTest`, `RoadIndexSaveTest`, `RoadGraphSaveTest`, `RoadGraphStoreTest`, `ActivityTraceSaveTest`,
`ConstructionSaveTest`, `MaeWorkStoreTest`, `ProfessionPolicySavedDataTest`, `SessionResumeTest`.
`core/type/ServerMemoryTest`, `ServerMemoryRegistrationTest`. GameTest: `fabric/event/SaveDuringPlayGameTest`
(proteção do fechamento, usa `markStopping`).
**Não cobertos [NÃO VERIFICADO por grep de nomes]:** `WorkMarksSavedData`, `WorkMemorySavedData`, `DemandRetrySave`,
`GraphModeSavedData`, `SweepCursorSave` não têm teste com esse nome; exceção em `copyToSavedData`; troca de mundo no
mesmo processo com falha no stopping.

## 10. Riscos, problemas e conflitos
1. **VC-SAVE-0002 — CONFIRMADO no código.** `onServerStopping` (`ServerLifecycleHandler.java:242-275`) não tem
   `try/finally`. `copyToSavedData` (:244), `ColonyStateLog.report` (:257) e `SweepLog.report` (:261) rodam antes da
   limpeza (:263-274); uma exceção em qualquer uma pula os `clear()` e o `resetAll`. Além disso `stopping=true` (:243)
   já foi gravado, então o autosave pós-fechamento não corrige a cópia parcial. **Atenuante [FATO]:**
   `onServerStarted` repete a limpeza (:69-80), então o vazamento dura só até o próximo `SERVER_STARTED`.
   Risco residual [HIPÓTESE]: eventos de chunk/aldeão durante a carga do mundo seguinte, antes de `SERVER_STARTED`,
   enxergariam colônias do mundo anterior. Sugestão: S3→S4 se ninguém mostrar o vazamento em jogo.
2. **VC-SAVE-0001 — imprecisão no texto do achado.** `MineSave.read` **não descarta** a mina quando
   `SHAPE_VERSION != 9`: zera só `cuts` (`MineSave.java:203-207`) [FATO]. Também há versão própria em
   `VillageBoundsSave` (`CURRENT_MODEL`=3, descarta a caixa antiga :49), `RoadGraphSave` (`CURRENT`=1, :23) e
   `MaeWorkStore` (versão 1-3, :20-21). Continua verdadeiro: `WorkMarksSavedData`, `WorkMemorySavedData`,
   `DemandRetrySave`, `ProfessionPolicySavedData`, `GraphModeSavedData` não têm versão [FATO por grep de `VERSION`].
3. **VC-SAVE-0003** (fusão não move `ACTIVITY_TRACES`): não reverifiquei aqui [NÃO VERIFICADO].
4. `onBeforeSave` (:227) chama `copyToSavedData` sem proteção. Uma exceção ali propagaria para o evento do
   Minecraft durante o autosave/`/save-all` [HIPÓTESE; depende de como o Fabric trata exceção em `BEFORE_SAVE`].
5. `ServerMemory.resetAll` (`ServerMemory.java:72`) não isola exceção por resetter: um `clearAll` que lança impede
   os seguintes [FATO da ausência de `try`; efeito é inferência]. Combina com o item 1.
6. Perda em crash: tudo desde o último autosave, incluindo a fila de tarefas e janelas de telemetria [FATO].
7. `ProfessionPolicySavedData` e `GraphModeSavedData` guardam config global por mundo, sem versão; valor
   desconhecido volta ao padrão (`ProfessionPolicySavedData.java:~86-89`) [FATO].
8. `ColonySavedData.java` tem 495 linhas, no limite de 500 do projeto (CLAUDE.md "Rules") [FATO por `wc -l`].

## 11. Limitações desta ficha
Não li `ColonySaveReader` inteiro (363 linhas), `RoadGraphSave.decode/readGraph`, `RoadRoutesSave`,
`SweepCursorSave`, `ActivityTraceSave` por dentro, nem `SweepPersistence`. Números de linha marcados com `~` são
aproximados (leitura por faixa). Não rodei testes nem abri um save real. A cobertura de teste foi inferida por nome de
arquivo, não por execução.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `onServerStopping` limpa os registros mesmo se a cópia lançar: teste que injeta falha em `copyToSavedData` e confere
   `COLONIES.count()==0` depois (GameTest ou unitário com `markStopping`).
2. Todo `PersistentState` do mod tem teste de leitura de NBT vazio, truncado e de versão futura
   (`./gradlew test`, estender `ColonySaveFuzzTest`).
3. Salvar, fechar e reabrir um mundo com colônia, mina e obra aberta devolve o mesmo
   `Loaded N colonies ...` do `Saved N colonies ...` (linhas "Saved ..." em `ServerLifecycleHandler.java:246-254` e "Loaded ..." perto de :165-175), conferido em log de playtest.
4. Troca de mundo no mesmo processo não carrega colônia do mundo anterior (`SaveDuringPlayGameTest` ou novo teste).
5. Toda chave nova em `data/save` declara versão de esquema, ou tem decisão registrada de que não precisa.
