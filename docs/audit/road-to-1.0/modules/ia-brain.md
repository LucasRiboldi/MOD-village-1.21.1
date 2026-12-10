# Ficha — IA / Brain

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- Nome: IA / Brain da colônia (a camada que liga a colônia ao `Brain` Vanilla do aldeão).
- Pacotes: `fabric/brain`, `fabric/mixin` (6 de 11 mixins), `fabric/integration` (só `VanillaProfessionGuard`).
- Classes (13): `ColonyBrainInitializer`, `GoToWorkTargetTask`, `BrainHeartbeat`, `WalkOverride`, `WorkHours`,
  `WorkRest`, `WorkTargets`, `VanillaProfessionGuard`, `VillagerEntityMixin`, `VillagerDataMixin`,
  `MoveToTargetTaskMixin`, `FindEntityTaskMixin`, `GatherItemsVillagerTaskMixin`, `MeetVillagerTaskMixin`.
- Total de tipos do subsistema: 14 (7 em `fabric/brain` sem `package-info`, 1 guarda, 6 mixins).
- [FATO] Os 6 mixins estão em `src/main/resources/villagecolony.mixins.json:7-17` com `defaultRequire: 1` (linha 20).

## 2. Objetivo e responsabilidade
Fazer o aldeão da colônia andar até o alvo de trabalho sem remover nenhuma task Vanilla (ADR-004 §4), e tirar dele
o que o Vanilla daria de concorrente: ofício Vanilla e conversa durante o expediente. A colônia decide o alvo
(`WorkTargets`); o `Brain` só o executa pela memória `WALK_TARGET`.
Não é dele: escolher a tarefa (profissões em `fabric/work`), recuperar quem encalhou (ficha de navegação e
recuperação), nem o custo dos nós do caminho (`ColonyPathing`, ficha de navegação).

## 3. Arquitetura interna
```mermaid
flowchart LR
  VE[VillagerEntityMixin initBrain TAIL] --> CBI[ColonyBrainInitializer]
  CBI -->|setTaskList CORE prio 5| GT[GoToWorkTargetTask]
  WT[(WorkTargets: UUID para BlockPos)] --> GT
  WO[(WalkOverride: UUID segurados)] --> GT
  WH[WorkHours.isWorkTime] --> GT
  GT -->|remember WALK_TARGET + LOOK_TARGET| BR[Brain Vanilla]
  BR --> MT[MoveToTargetTask] --> MX[MoveToTargetTaskMixin] --> CP[ColonyPathing.legToward]
  GT --> HB[BrainHeartbeat.beat]
  VDM[VillagerDataMixin] --> VPG[VanillaProfessionGuard]
```
- [FATO] Tudo é registrado em uma task só, em `Activity.CORE`, prioridade 5: `ColonyBrainInitializer.java:140-143`.
  Não há `Activity` própria (justificativa em `ColonyBrainInitializer.java:102-114`).
- [FATO] Estado em mapas estáticos (`WorkTargets.TARGETS` `WorkTargets.java:70`, `WalkOverride.HELD`
  `WalkOverride.java:179`, `BrainHeartbeat.LAST/WARNED` `BrainHeartbeat.java:35,38`), todos registrados em
  `ServerMemory` para limpeza.

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `ColonyBrainInitializer.install` (`ColonyBrainInitializer.java:140`) | `VillagerEntityMixin` (`VillagerEntityMixin.java:34-38`) | põe a task em CORE; captura `RuntimeException` | se falhar, aldeão fica Vanilla (`:144-150`) |
| `GoToWorkTargetTask.shouldRun` (`:55`) | `Brain` Vanilla | chama `BrainHeartbeat.beat`; exige expediente, alvo e não segurado | marca hora do último pulso |
| `GoToWorkTargetTask.aim` (`:111`) | `run` `:64`, `keepRunning` `:86` | grava `LOOK_TARGET` e `WALK_TARGET` se o alvo mudou | memória do `Brain` (`:120,126`) |
| `GoToWorkTargetTask.finishRunning` (`:98`) | `Brain` | `forget(WALK_TARGET)` | solta o andar para a rotina Vanilla |
| `WorkHours.isWorkTime` (`WorkHours.java:255`) | task, `WorkStall.stuck`, `canSocialize` | falso para bebê, `PANIC`, `HIDE`; senão `WorkClock.isWorkTime` | nenhum |
| `WorkHours.canTalkToCurrentTarget` (`:277`) | `GatherItemsVillagerTaskMixin` (`:26`) | se um dos dois trabalha, cancela a conversa | `forget(WALK_TARGET)` + `navigation.stop()` (`:293-294`) |
| `WorkRest.release` (`WorkRest.java:9`) | `ColonyCycleRunner.java:390`, `ShepherdLead.java:41,63` | esquece `WALK_TARGET`, `LOOK_TARGET`, `CANT_REACH...` | para a navegação (`:13`) |
| `WalkOverride.hold/release` (`WalkOverride.java:185,190`) | pastor e curral (`PenEscape`) | tira a task de cena para um aldeão | conjunto concorrente |
| `BrainHeartbeat.inspect` (`BrainHeartbeat.java:51`) | ciclo da colônia | avisa uma vez quem não consulta a task há 200 tiques | só `LOGGER.warn` (`:68`) |
| `VanillaProfessionGuard.filter` (`VanillaProfessionGuard.java:40`) | `VillagerDataMixin` (`:26`) | troca o ofício Vanilla por `NONE` se o aldeão tem ofício da colônia | log `VC_VANILLA_JOB` |
| `VanillaProfessionGuard.strip/sweep` (`:56,102`) | ciclo da colônia | tira ofício Vanilla e `JOB_SITE`/`POTENTIAL_JOB_SITE` | `releaseTicketFor` (`:79,86`) |

## 5. Estados
- [FATO] A task (MultiTickTask) liga quando `isWorkTime && WorkTargets presente && !WalkOverride.isHeld`
  (`GoToWorkTargetTask.java:58-60`) e desliga pelas mesmas três condições (`:72-74`). Teto `MAX_RUN_TIME` 24 000
  (`:48`).
- [FATO] "Expediente" é o dia inteiro (`WorkClock`, Regra 18; `WorkHours.java:235-237`), menos `PANIC`/`HIDE`.
- Em memória: tudo. Nada do subsistema é persistido; `WorkTargets` some ao parar o servidor (`ServerMemory`).
  [INFERÊNCIA] Depois de recarregar, o alvo é recriado no próximo ciclo da profissão.

## 6. Entradas e saídas
- Lê: `WorkTargets` (alvo e folga `arrivalOf`), `WalkOverride`, `WorkClock`, atividades do `Brain`
  (`PANIC`/`HIDE`), `VillageColonyMod.WORKERS`.
- Escreve: `WALK_TARGET`/`LOOK_TARGET` (task), `INTERACTION_TARGET` indiretamente (esquece `WALK_TARGET` na conversa),
  `VillagerData` (ofício), `JOB_SITE`.

### Quem escreve `WALK_TARGET` (busca completa no pacote `com.villagecolony`)
| Escritor | arquivo:linha | Tipo | Quando | Folga |
|---|---|---|---|---|
| `GoToWorkTargetTask.aim` | `fabric/brain/GoToWorkTargetTask.java:126` | remember | todo tique da task, só se o alvo mudou (`:114`) | `WorkTargets.arrivalOf` |
| `HomeLeash.bringBack` | `fabric/work/HomeLeash.java:105` | remember | a cada 200 tiques, quem está a mais de 48 da cama | 1 |
| `BuildingUpkeep` | `fabric/work/BuildingUpkeep.java:95` e `:114` | remember | visita de manutenção (`:113`: só se sem `WALK_TARGET`) | `range` |
| `EveningGathering` | `fabric/work/EveningGathering.java:95` | remember | reunião da noite (`:94`: só se sem `WALK_TARGET`) | `AT_THE_SPOT-1` |
| `IdleRoutine` | `fabric/work/IdleRoutine.java:128` | remember | rotina de quem está à toa (`:90`: só se sem `WALK_TARGET`) | `ARRIVED` |
| `StrayBlocks` | `fabric/work/StrayBlocks.java:212` | remember | recolher bloco solto, velocidade 0,5 | 1 |
| `WorkHours.dropSocialWalk` | `fabric/brain/WorkHours.java:293` | forget | conversa cancelada | - |
| `WorkRest.release` | `fabric/brain/WorkRest.java:13` | forget | repouso | - |
| `GoToWorkTargetTask.finishRunning` | `fabric/brain/GoToWorkTargetTask.java:99` | forget | task termina | - |
| `ClimbOut.tick` | `fabric/work/ClimbOut.java:167` | forget | **todo tique** de quem escala | - |
| `ClimbPolicy.giveUp` | `fabric/work/ClimbPolicy.java:69` | forget | desistência sem cama | - |
| `BedTeleport.land` | `fabric/work/BedTeleport.java:180` | forget | antes do teleporte | - |
| `RoofDescent.check` | `fabric/work/RoofDescent.java:85` | forget | resgate de telhado | - |
| `PenEscape` | `fabric/work/PenEscape.java:455` | forget | saída de curral | - |
| `PenMoves` | `fabric/work/PenMoves.java:209` | forget | voo curto/saída do curral | - |

- [FATO] Só 6 pontos `remember` existem fora do `Brain` Vanilla; a lista acima vem de `grep` por `WALK_TARGET` e
  `new WalkTarget(` em todo o pacote. Nenhum outro `new WalkTarget(` aparece.
- [FATO] Navegação direta (sem memória): `WaterRescue.java:99` chama `navigation.startMovingTo`; os outros
  `startMovingTo` achados são `ShepherdDelivery`, `ShepherdPens`, `TreeChoice` (não lidos nesta ficha).
- [FATO] Ordem por tique: a task roda no tick de entidade do `Brain` (prioridade 5 em CORE, depois de água, porta,
  pânico e da task que anda: comentário `ColonyBrainInitializer.java:119-126`). Os escritores de `fabric/work`
  rodam em `END_SERVER_TICK`/`END_WORLD_TICK` (ex.: `HomeLeash.java:44`, `IdleRoutine.java:66`,
  `EveningGathering.java:57`). [INFERÊNCIA] Logo, num mesmo tique o `Brain` escreve primeiro e os escritores de
  `work` escrevem depois; o `Brain` do tique seguinte lê o resultado. A ordem relativa entre dois `END_SERVER_TICK`
  é a de registro (não verificada).

## 7. Dependências
- Depende de: `core/coordination.WorkClock`, `core/worker` (`Worker`), `VillageColonyMod.WORKERS`, `ServerMemory`,
  `ColonyPathing` (mixin de caminho), Mixin/MixinExtras (`WrapOperation`, `@Local`), Fabric Yarn 1.21.1.
- Dependem dele: toda profissão em `fabric/work` (`WorkTargets.set/clear`, 34 chamadas `WorkTargets.set`), `WorkStall` (usa
  `WorkHours.isWorkTime`), `PenEscape`/pastor (`WalkOverride`), ciclo da colônia (`BrainHeartbeat.inspect`,
  `VanillaProfessionGuard.sweep`).

## 8. Regras
| Regra | Título curto | Onde o código cita |
|---|---|---|
| 18 | Dia inteiro é expediente; sem conversa com ofício | `WorkHours.java:235,268`; mixins `FindEntity/Gather/MeetVillager` (ADR-004) |
| 341 | Trabalhador sem ofício Vanilla | `VanillaProfessionGuard.java:97` |
| ADR-004 §4 (3 regras de mixin) | sem cancelar, delegar | citada nos 6 mixins; `@Overwrite` ausente [FATO] |
| ADR-029 | ofício único | `VillagerDataMixin.java:11`, `VanillaProfessionGuard.java:13` |
| 171 | pulo | não citada neste subsistema (está em `VillagerMoves`, ficha de navegação) |
- [FATO] Sem `cancellable`/`@Overwrite` nos 6 mixins deste subsistema: só `@Inject` TAIL/HEAD, `@WrapOperation`,
  `@ModifyVariable`.

## 9. Testes
- Unitário: `WorkTargetsTest` (`src/test`). Citam as classes: `MinerReachTest`.
- GameTest (`src/gametest`): `BrainHeartbeatGameTest`, `WorkHoursGameTest` (cobre `WorkRest`),
  `VanillaTradeAfterHireGameTest`, `VillagerRulesGameTest` (`VanillaProfessionGuard`, `VillagerMoves`),
  `PenEscapeGameTest` e `ShepherdGameTest` (`WalkOverride`), `MinerGameTest`, `ColonyMergeTriggerGameTest`.
- Não coberto [INFERÊNCIA, por nome de classe]: nenhum teste cita `MoveToTargetTaskMixin`, `FindEntityTaskMixin`,
  `MeetVillagerTaskMixin`, `GatherItemsVillagerTaskMixin` pelo nome; nenhum teste de coexistência de `WALK_TARGET`
  entre `GoToWorkTargetTask` e `HomeLeash`/`IdleRoutine`.

## 10. Riscos, problemas e conflitos
1. **VC-CONFLICT-0002 (já em `08-FINDINGS.md`) — CONFIRMADO no código, efeito [HIPÓTESE] limitado.**
   - [FATO] `HomeLeash.bringBack` solta as tarefas (`HomeLeash.java:103-104`) e grava `WALK_TARGET` para a cama
     (`:105`). Não chama `WorkTargets.clear` (grep: nenhuma chamada em `HomeLeash`).
   - [FATO] `Task.release` só devolve a tarefa à fila (`core/task/model/Task.java:234-247`). O `WorkTargets` morre
     quando o laço da profissão vê a tarefa não mais em curso: ex. `FarmerWork.java:279-283` (`!isOngoing` ->
     `WorkTargets.clear`), chamado em `VillageDetectionHandler.java:367`.
   - [FATO] Se `WorkTargets` ainda existe no tique seguinte e a task está rodando, `aim` compara
     `WALK_TARGET` com o alvo de trabalho (`GoToWorkTargetTask.java:131-136`); a cama é outro alvo, então
     regrava o alvo antigo (`:120-128`). Se `WorkTargets` já foi limpo, `shouldKeepRunning` fica falso
     (`:72-74`) e `finishRunning` esquece `WALK_TARGET` (`:99`), apagando a cama.
   - [INFERÊNCIA] Nos dois casos o pedido de volta se perde em até um tique. `HomeLeash.pass` repete a cada
     200 tiques (`HomeLeash.java:36,48`) enquanto o aldeão estiver a mais de 48 blocos (`:90`). Quando a task
     não roda (sem `WorkTargets`), o pedido sobrevive. Efeito real: atraso, não impasse. [NÃO VERIFICADO em jogo].
   - [FATO] O teste `HomeLeashGameTest.java:58-59` roda `HomeLeash.pass` direto e não exercita o `Brain`.
2. **Escritores sem exclusão mútua [FATO, risco S3].** Seis escritores de `remember(WALK_TARGET)` (tabela §6).
   Só `BuildingUpkeep`, `EveningGathering` e `IdleRoutine` testam "sem `WALK_TARGET`" antes de escrever
   (`BuildingUpkeep.java:113`, `EveningGathering.java:94`, `IdleRoutine.java:90`); `HomeLeash:105` e
   `StrayBlocks:212` escrevem sem essa guarda. A contenção é por `WalkOverride`, usada só em curral/pastor
   (`WalkOverride.java:164-168`).
3. **`ClimbOut.tick` esquece `WALK_TARGET` todo tique** (`ClimbOut.java:167`) para quem escala; é intencional
   (`:163-164`) e funciona porque `StrandedWorkers.strand` solta as tarefas (`StrandedWorkers.java:216-253`).
   [HIPÓTESE] Se `WorkTargets` sobrar, a task religa e disputa a cada tique (sem prova).
4. **Texto defasado em `WorkStall.java:77` [FATO]:** diz "Fora da hora a `GoToWorkTargetTask` nem começa", mas
   o expediente é o dia inteiro (`WorkHours.java:235`). Risco S4 (só documentação).
5. **Falha silenciosa do Brain [FATO]:** `BrainHeartbeat` só avisa em log (`BrainHeartbeat.java:68-73`); outro mod
   que troque a IA do aldeão deixa o trabalhador sem andar. S3, já mitigado por aviso.
6. **Padrão assimétrico [FATO]:** `ColonyCycleRunner.java:390-391` chama `WorkRest.release` e logo `WorkTargets.clear`;
   `HomeLeash` solta a tarefa e escreve `WALK_TARGET` sem limpar `WorkTargets` (reforça o item 1). S3.
7. **Compatibilidade — VC-COMPAT-0001 (já em `08-FINDINGS.md`):** veredito na ficha `navegacao-recuperacao.md` §10
   (DESCARTADO quanto a mudar destino de mob não trabalhador; resta custo, ver lá).
8. **Mixin de caminho sem teste direto [INFERÊNCIA]:** `MoveToTargetTaskMixin` e `LandPathNodeMakerMixin` só são
   cobertos de modo indireto (`ColonyPathingGameTest`, `PenFloorsGameTest`).

## 11. Limitações desta ficha
- Não li `WorkTargets.java` inteiro (só assinaturas e doc), `WorkClock`, nem as 34 chamadas `WorkTargets.set` de `WorkTargets.set`.
- Não li `BuildingUpkeep`, `EveningGathering`, `IdleRoutine`, `StrayBlocks`, `ShepherdDelivery`, `ShepherdPens`,
  `TreeChoice` além da linha do `WALK_TARGET`.
- Ordem relativa entre handlers `END_SERVER_TICK` não verificada; nada foi executado (sem Gradle, sem jogo).
- `graphify` não usado para confirmar chamadas (grafo defasado); tudo por `grep` e leitura.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `./gradlew runGametest` verde incluindo `BrainHeartbeatGameTest`, `WorkHoursGameTest`, `VanillaTradeAfterHireGameTest`.
2. Teste novo (a criar) que, com `WorkTargets` ativo e task rodando, chama `HomeLeash.pass` e prova que o aldeão
   anda à cama em N tiques (fecha VC-CONFLICT-0002).
3. Log de um playtest sem a linha `works for colony ... brain has not run the colony task` (`BrainHeartbeat.java:68`).
4. `python scripts/time_ledger.py`: bloqueado + encalhado <= 10% e ocioso+bloqueado+encalhado <= 15% por ofício
   (Regras 50 e 51, `CLAUDE.md` §0.4).
5. Nenhum `@Overwrite` e nenhum mixin com `cancellable` novo sem ADR (verificável por `grep` em `fabric/mixin`).
