# Ficha — Telemetria e infraestrutura

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Nome: Telemetria (linhas `VC_*`, diários, ledgers), comandos `/vc`, relatórios Python, Sentinela, CI/release.
Pacotes: `fabric/work` (`ActionJournal`, `VillageDiary`, `AnalyticsLog`, `WorkTime`, `BlockLedger`, `KeepLedger`,
`PenLog`…), `fabric/event/CycleCost`, `fabric/integration` (`BlockJournal`, `EditLedger`, `ItemFlow`, `SnapshotHistory`,
`SupplyGapLedger`), `fabric/command` (7 arquivos), `scripts/`, `Sentinela/`, `.github/workflows/`.
Classes principais: `ActionJournal` (286 linhas), `VillageDiary` (259), `AnalyticsLog` (99), `WorkTime` (326),
`CycleCost` (222), `BlockJournal`, `EditLedger` (269), `SnapshotCommand`, `BlockCommand`, `BiomeCheck`,
`VillageLogCommand`, `GraphModeCommand`, `MaeCommand`.
Scripts: 58 `.py` em `scripts/` (+ `audit/`, `assess/`, `research/`), `Sentinela/sentinela_gui.py`, 2 workflows.
Prefixos `VC_*` emitidos: **78** distintos (grep `"VC_[A-Z_]+` em `src/main`) [FATO].

## 2. Objetivo e responsabilidade
Dar ao autor evidência de jogo para decidir correção: o log nunca muda comportamento, só registra (Regras 344, 345).
Também protege a entrega (CI, release, Sentinela local). **Não é dele:** decidir se uma regra foi cumprida; os scripts
só medem (`scripts/test_lab.py:6-8`).

## 3. Arquitetura interna
```mermaid
flowchart LR
  G[Codigo do mod] -->|LOGGER.info VC_*| L[latest.log]
  G -->|jsonl| A1[logs/villagecolony-actions-*.jsonl]
  G -->|jsonl| A2[logs/villagecolony-blocks-*.jsonl]
  G -->|jsonl| A3[mundo/villagecolony/analytics/*.jsonl, snapshot-*.txt]
  L --> TL[time_ledger / cost_ledger / stock_report]
  A1 --> AR[action_report]
  L --> GR[game_report]
  A1 --> GR
  CMD[/vc salvar/] --> A3
```
Três destinos: log do jogo (`VC_*`), `logs/*.jsonl` (diários de ação e de bloco) e `<mundo>/villagecolony/analytics/`
(retrato por dia, `snapshot-*.txt`) [FATO, `ActionJournal.java:90-94`, `BlockJournal.java:61-66`,
`AnalyticsLog.java:22`, `SnapshotCommand.java:~163`].

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `WorkTime` janela (`fabric/work/WorkTime.java:146-152`) | tique do servidor | A cada `REPORT_EVERY`=6000 tiques fecha janela, `VillageDiary.addWindows`, emite `VC_TIME` (:244) | Log |
| `CycleCost.sample` (`fabric/event/CycleCost.java:178,207`) | ciclo da colônia, 1 em 10 | Mede fases do ciclo e emite `VC_COST` | Log |
| `ActionJournal.append/flush` (`ActionJournal.java:168,246`) | transições de tarefa e ações | Lote `PENDING`, grava a cada 200 tiques ou 2000 linhas, e em `SERVER_STOPPING` (:78) | Escreve jsonl com `APPEND` (:254); em falha `file=null` e para (:257-258) |
| `AnalyticsLog.record` (`AnalyticsLog.java:~40-90`) | tique (a cada 6000) e `/vc dados` | Um registro JSON por dia, teto `MAX_BYTES`=32 MiB (:~27) | Escreve em `<mundo>/villagecolony/analytics` |
| `EditLedger` (`fabric/integration/EditLedger.java:105-148`) | eventos de bloco | `VC_PLAYER_EDIT/UNDO/INSIST`, `VC_MOD_OVERRIDE` | Log + `BlockJournal` |
| `SnapshotCommand.save` (`fabric/command/SnapshotCommand.java:~104-180`) | fim do tique após `/vc salvar` | Roda `vc log/bioma/blocos/dados` como jogador e `vc grafo modo/mae estado` com `withLevel(2)` (:147-148); grava `snapshot-AAAAMMDD-HHMMSS.txt` | Arquivo + foto do terreno (`TerrainSnapshot.save`) + `ActionJournal.flush` |

## 5. Estados
Em memória, tudo registrado em `ServerMemory` (`ActionJournal.java:46`, `SnapshotCommand.java:~58`, `BlockJournal`).
Persistido só como arquivo de texto (jsonl, txt); nenhum entra em `PersistentState` [FATO].
Perdas: lote não gravado em crash (≤10 s ou 2000 linhas); janela corrente de `WorkTime` em qualquer saída.

### Prefixos `VC_*` e primeiro emissor (arquivo:linha)
Todos `LOGGER.info/warn` salvo indicação. Lista completa dos 78 (um emissor por prefixo; contagem de pontos de emissão
entre parênteses quando >1):
- Tempo e custo: `VC_TIME` (`work/WorkTime.java:244`), `VC_TIME_WAIT` (`work/WaitReasons.java:59`), `VC_COST`
  (`event/CycleCost.java:207`), `VC_COST_PHASES` (`event/PlannerPhases.java:111`).
- Registros do dia: `VC_BLOCKS` (`work/BlockLedger.java:127`), `VC_KEEP` (`work/KeepLedger.java:120`), `VC_FLOW`
  (`integration/ItemFlow.java:134`), `VC_VILLAGER_DAY` e `VC_VILLAGER_DEATH` (`work/VillagerDay.java:122,99`), `VC_DAY`,
  `VC_EVENT`, `VC_AUDIT` (`work/VillageDiary.java:190,99,238`), `VC_STATE` (`work/AnalyticsLog.java:60`),
  `VC_ACTIVITY` (`work/ActivityLog.java:46`), `VC_LOOP` (`work/TaskOutcome.java:17`), `VC_TASK_PROGRESS`
  (`work/TaskProgressWatch.java:69`, 2).
- Jogador × mod: `VC_PLAYER_EDIT`, `VC_PLAYER_INSIST`, `VC_PLAYER_UNDO`, `VC_MOD_OVERRIDE`
  (`integration/EditLedger.java:105,112,115,148`).
- Suprimento: `VC_SUPPLY` (`integration/Supplies.java:49`), `VC_SUPPLY_ERROR` (`integration/SupplyGapLedger.java:61`, 2;
  também `work/BuilderPlacement.java:171`), `VC_LOG_PLACED` (`integration/PlacedLogs.java:34`).
- Comandos: `VC_BIOME` (`command/BiomeCheck.java:78`), `VC_BIOME_NOTE` (`:172`), `VC_SNAPSHOT`
  (`command/SnapshotCommand.java:171`), `VC_ROAD_GRAPH` (`command/GraphModeCommand.java:85`, 4 emissores).
- Estradas e grafo: `VC_ROAD_COVERED` (`work/RoadGraphRefresh.java:267`), `VC_ROAD_MERGE`
  (`event/ColonyMergeTrigger.java:77`), `VC_ROAD_TIP` (`work/RoadShape.java:254`).
- Mina: `VC_MINE_BRANCH` (`work/MineBranches.java:136`), `VC_MINE_HOME` (`integration/MineHomeSiteSearch.java:70`, 3),
  `VC_MINE_MOUTH` (`work/MineEdge.java:145`), `VC_MINE_STAIR_BLOCKED` (`work/MineCuts.java:127`),
  `VC_MINE_STAIR_CLEAR` (`work/MineStairClearing.java:61`).
- MAE: `VC_MAE_SITE` (`integration/MaeRescue.java:99`, 14 emissores em 5 arquivos).
- Pastor/curral: `VC_PENS`, `VC_FLOCK_EVENT` (6) (`work/PenLog.java:90,146`), `VC_FLOCK_HARVEST`
  (`work/FlockHarvest.java:93`), `VC_PEN_WORKING` (`work/ShepherdPenGrace.java:46`), `VC_ROUND` (`work/ShepherdRound.java:190`),
  `VC_LEASH` (`work/HomeLeash.java:106`), `VC_FOUNDATION_ANIMALS` (`integration/FoundationAnimals.java:55`).
- Terreno e obra: `VC_TERRAIN` (`work/TerrainReport.java:81`), `VC_LOT_REFUSALS` (`:89`), `VC_TERRAIN_SNAPSHOT`
  (`work/TerrainSnapshot.java:120`), `VC_GRADE` (`work/GradeSurvey.java:181`), `VC_GROUND`
  (`integration/VillageGround.java:294`), `VC_LOT_EDGE` (`integration/LotTerraform.java:171`), `VC_SITE_EDGE`
  (`integration/SiteSurroundings.java:112`), `VC_SMOOTH` (`work/GroundSmoothing.java:176`), `VC_STRAY`
  (`work/StrayBlocks.java:269`), `VC_SOIL_RESTORE` (`work/SoilRestore.java:75`), `VC_KEEPER` (`work/GroundKeeper.java:229`),
  `VC_END_OF_BUILD` (`work/BuildClosing.java:98`), `VC_UNREACHABLE` (`work/UnreachablePieces.java:84`),
  `VC_UNSUPPORTED` (`work/UnsupportedClosing.java:56`), `VC_FUNCTIONAL_MISSING` (`work/FunctionalPieces.java:69`),
  `VC_ROOF_LOOP` (`work/RoofDescent.java:94`), `VC_ESCAPE_STEPS` (`work/TemporarySteps.java:87`), `VC_DOOR_CLEAR`
  (`work/DoorClearing.java:69`), `VC_REACH`/`VC_REACH_DETAIL`/`VC_REACH_START` (`work/ReachMap.java:295,299,138`).
- Casa e vila: `VC_BUILDER_HOME` (`work/BuilderHome.java:81`), `VC_BIGHOUSE_SEARCH`
  (`integration/BigHouseFoundation.java:216`), `VC_HOME_CHEST_MOVED`/`_STAY` (`integration/HomeChestMoves.java:137,75`),
  `VC_HOME_SIGN` (`integration/HomeDisplays.java:192`), `VC_TRADE_HOUSE_SIGN` (`integration/TradeHouseSign.java:61`),
  `VC_VILLAGE_BED_CHEST` (`integration/VanillaBedChests.java:84`, 2), `VC_LAMP_POST` (`work/LampPostWork.java:71`),
  `VC_GATHER` (`work/EveningGathering.java:122`), `VC_PROFESSION_CHANGE` (`work/ProfessionWatch.java:73`),
  `VC_VANILLA_JOB` (`integration/VanillaProfessionGuard.java:45`, 2).
- Água: `VC_WATER_RESCUE` (`work/WaterRescue.java:80`, 2), `VC_WATER_ICE` (`:124`).
- Simulação: `VC_SIM` (`event/VillageDetectionHandler.java:412`, lido por `scripts/biome_sim.py`).
Linhas montadas por `StringBuilder` (`VC_TIME`, `VC_COST`) escapam de grep por `LOGGER.info("VC_` simples; a lista usou
`"VC_[A-Z_]+` em qualquer posição [FATO].

## 6. Entradas e saídas
- Entradas: eventos do mod; `-Dvillagecolony.actions=false` desliga o `ActionJournal` (`ActionJournal.java:~40` javadoc).
- Saídas: ver os três destinos acima.
- Scripts (leitura):
| Script | Lê |
|---|---|
| `game_report.py` (224 l.) | `latest.log` + diário de ações; agrega `VC_PLAYER_INSIST`, `VC_VILLAGER_*`, `VC_FLOW`, `VC_BLOCKS`, `VC_KEEP`, `VC_VANILLA_JOB`; chama os outros relatórios |
| `time_ledger.py` (135) | `VC_TIME` (`WorkTime`), aceita `.log.gz`; critérios Regras 50/51 |
| `action_report.py` (204) | `logs/villagecolony-actions-*.jsonl` (`TASK_*`, `TARGET_REJECTED`, `GAVE_UP`, `SET_ASIDE`, `STRANDED`) |
| `cost_ledger.py` (102) | `VC_COST`, por faixa de colônias: média, p95, máx |
| `stock_report.py` (140) | `VC_BLOCKS` e `VC_KEEP`; sugere SUBIR/DESCER/FALTA CRU; decisão é do autor |
Os cinco assumem `%APPDATA%/.minecraft/logs` por padrão (cliente TLauncher). Servidor dedicado exige passar o caminho
[FATO por docstring; `time_ledger.py:~9`].

## 7. Dependências
Depende de: `core/*` (tipos), `fabric/work` (fluxo de tarefas, `TaskTransitions`), `fabric/integration` (ledger). Dependem
dele: autor/playtest (`vc-log-driven-fix`), `scripts/*`, Sentinela. `SnapshotCommand` depende de `VillageLogCommand`,
`BlockCommand`, `BiomeCheck`, `ActionJournal`, `TerrainSnapshot`.

## 8. Regras
- Regras 50 e 51 (tempo dos aldeões; ocioso+bloqueado+encalhado ≤15%): citadas em `time_ledger.py` docstring; no mod,
  `WorkTime` [FATO].
- Regra 344 (telemetria T1..T6): `ActionJournal`, `game_report.py` [FATO]. Regra 345 (conflito com o jogador): `EditLedger.java:~28`.
- Regras 342 e 343: `BlockLedger`, `KeepLedger`, `stock_report.py`. Regra 346 (`/vc salvar` é comando de jogador):
  `SnapshotCommand.java:~51` javadoc. Regra 361 (foto do terreno): `SnapshotCommand.java:~158`.
- Regra 176 (sinalizador, operador): `MaeCommand.java:56`.
Não declaro implementada nenhuma só pela citação.

## 9. Testes
Python (`tests/`, 40+ arquivos): `test_game_report`, `test_time_ledger`, `test_action_report`, `test_cost_ledger`,
`test_stock_report`, `test_test_lab`, `test_sim_gate`, `test_sentinel_analysis`, `test_rule_coverage`… CI roda
`python -m unittest discover -s tests` (`ci.yml:~58`). GameTests de comando: `fabric/command/SnapshotCommandGameTest`,
`BiomeCheckCommandGameTest`, `VillageLogCommandGameTest` (:59 afirma que o jogador de teste não é operador).
Unitários: `StateLinesTest`, `VillageLogPresenterTest`.
**Não cobertos [NÃO VERIFICADO]:** `BlockCommand` (sem GameTest com esse nome), permissão de `/vc salvar` e `/vc blocos`
para jogador sem nível; teto de tamanho de `ActionJournal`/`BlockJournal`; `CycleCost`, `BlockJournal`, `VillageDiary`
por nome.

## 10. Riscos, problemas e conflitos
1. **VC-SEC-0001 — CONFIRMADO no código, com contexto.** `/vc salvar` (`SnapshotCommand.java:88-89`) e `/vc blocos`
   (`BlockCommand.java:37-38`) não têm `.requires(...)`. Também sem `requires`: `/vc log` (`VillageLogCommand.java:37-38`),
   `/vc bioma`, `/vc bioma nota`, `/vc dados` (`BiomeCheck.java:63-69`). Têm `requires(2)`: `/vc grafo` (`GraphModeCommand.java:37`)
   e `/vc mae` (`MaeCommand.java:56`) [FATO]. **A Regra 346 define `/vc salvar` como "comando de jogador"**
   (`docs/RULES.md` linha da Regra 346), então a ausência é decisão do autor, não esquecimento. O risco vale só em
   servidor multijogador: qualquer jogador de nível 0 grava arquivo no disco do servidor a cada chamada
   (`snapshot-*.txt` + foto do terreno, `SnapshotCommand.java:~163,~158`), sem limite de taxa nem de quantidade; dentro
   do mesmo segundo o nome repete e sobrescreve (`STAMP` em segundos, :~62) [FATO]. Severidade: S3→S4 em jogo solo; S3 em
   servidor público [HIPÓTESE].
2. **`/vc salvar` eleva o nível:** roda `vc grafo modo` e `vc mae estado` com `source.withLevel(2)`
   (`SnapshotCommand.java:147-148`); são leituras (comentário :62-63), mas é um jogador sem permissão disparando comandos
   de operador. Se alguém trocar a lista `OPERATOR_READS` por um comando que muda estado, vira escalada [INFERÊNCIA, S4].
3. **`ActionJournal` e `BlockJournal` não têm teto de tamanho de arquivo** (só `MAX_PENDING`=2000 em memória,
   `ActionJournal.java:53`, `BlockJournal.java:35`), enquanto `AnalyticsLog` tem 32 MiB (`:~27`) [FATO por grep de
   `MAX_BYTES`]. Servidor de longa duração enche o disco [HIPÓTESE, S4].
4. Falha de escrita desliga o diário em silêncio depois de um aviso (`ActionJournal.java:257-258`); o relatório
   Python então lê um arquivo incompleto sem saber [INFERÊNCIA].
5. `/vc bioma nota <texto>`: texto livre de qualquer jogador vai para o log e para o jsonl
   (`BiomeCheck.java:166-181`); só troca `"` por `'`. Chat não aceita quebra de linha, então não forja linhas de log
   [INFERÊNCIA]. Sem limite de taxa.
6. Scripts presos a `%APPDATA%/.minecraft/logs`: servidor dedicado ou Linux precisa de argumento manual; `game_report`
   e `time_ledger` sem dado devolvem relatório vazio sem erro claro [INFERÊNCIA].
7. Muitos prefixos (78) sem catálogo único de formato: cada linha tem `version=N` em alguns (`VC_TIME version=1`,
   `VC_SUPPLY version=1`) mas não conferi se todos têm [NÃO VERIFICADO]. Mudança de campo quebra o script em silêncio.
8. **CI (`.github/workflows/ci.yml`):** job único `build` (75 min, :20), `permissions: contents: read` (:12), ações fixadas
   por SHA (:30,36,...), `concurrency` com cancelamento (:15-17). Roda: `git diff --check`, `python -m unittest`, `gradlew build
   --rerun-tasks`, `runGametest`, auditoria de dados (`-PgametestAudit=only`), PIT (`pitest`, só em PR/main/manual) e sobe
   relatórios e JARs. Push só dispara na `main` (`:4-8`) [FATO].
9. **Release (`release.yml`):** só `workflow_dispatch` (:12), `contents: write` (:15), passo "Require green CI on this
   commit" (:~42-52) usa `gh run list --workflow ci.yml --commit $GITHUB_SHA --status success`; sem run verde, sai com
   erro. **Depende de CI verde: SIM [FATO]**, mas só por SHA do commit e qualquer run do `ci.yml` (inclusive manual em
   outro ref) basta; o workflow não exige que o dispatch seja na `main` [HIPÓTESE, S4]. Não rodei o CI; memória do
   projeto registra CI instável (0/15 verdes em 24-11) [NÃO VERIFICADO aqui, vem da memória do autor].
10. O Sentinela não replica o CI: `quick/fast/full` não rodam `gradlew build` (Error Prone, PMD, ArchUnit só no CI e
    em `build`), nem `python -m unittest`, nem `git diff --check` [FATO por `PROFILES`, `test_lab.py:36-56`].

## 11. Limitações desta ficha
Não li `VillageDiary`, `WorkTime`, `CycleCost`, `BlockJournal`, `EditLedger` além do cabeçalho e linhas citadas. Não
li `sentinela_gui.py`, `sentinel_analysis.py`, `sim_gate.py` nem `biome_sim.py` por dentro. Não rodei o CI nem os
relatórios. A lista de prefixos vem de grep de literais; prefixos montados por concatenação (`"VC_" + x`) escapariam.
O `latest.log` do servidor dedicado não foi examinado.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Decisão registrada (ADR ou Regra 346 revista) sobre `/vc salvar`, `/vc blocos`, `/vc log`, `/vc bioma`, `/vc dados`
   em servidor multijogador; GameTest que mostra o nível exigido por cada subcomando de `/vc`.
2. Teto de tamanho (ou rotação) em `ActionJournal` e `BlockJournal`, como o de `AnalyticsLog`.
3. Catálogo único dos 78 prefixos `VC_*` (arquivo em `docs/`) conferido por teste: todo prefixo emitido está listado.
4. `python scripts/test_lab.py full` verde e, no CI, `build`, `runGametest` e `pitest` verdes no mesmo commit
   da release (`release.yml`).
5. Scripts de relatório aceitam o caminho do log do servidor e falham alto quando não acham linhas.

### Tabela: perfis da Sentinela (`scripts/test_lab.py:36-56`)
| Perfil | Suites e comandos | Uso |
|---|---|---|
| `quick` | `unit` (`gradlew test`), `property` (`propertyTest`) | lógica rápida |
| `fast` | `quick` + `gametest` (`runGametest --rerun-tasks`) | toca mundo ou Fabric |
| `full` | `fast` + `gametest-audit` (`-PgametestAudit=only`) + `mutation` (`pitest`) | validação completa manual |
| `longo` | `sim` (`biome_sim.py plains desert taiga --days 3`) + `sim-gate` (`sim_gate.py`, compara com `docs/testing/sim-baseline.json`) | simulação de 3 dias sem jogador |
Opções: `--repeat N`, `--dry-run`, `--budget-minutes`, `--only`, `--list`, `--resume` (`test_lab.py:428-436`). Falha que
passa em outra repetição vira `UNSTABLE`, nunca verde (docstring :9-10). Relatórios em `reports/test-runs`. Janela:
`Sentinela/sentinela_gui.py` (Tkinter). Tutorial: `Sentinela/TUTORIAL.md` (182 linhas).
