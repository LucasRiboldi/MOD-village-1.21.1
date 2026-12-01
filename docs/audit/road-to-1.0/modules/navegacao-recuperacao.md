# Ficha — Navegação e recuperação

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
- Nome: Navegação do aldeão e recuperação de encalhe/cercado/água/telhado/mina.
- Pacotes: `fabric/integration` (`ColonyPathing`, `PenFloors`), `fabric/mixin` (`LandPathNodeMakerMixin`,
  `MoveToTargetTaskMixin`), `fabric/work` (20 classes de recuperação e apoio). Companhia: `VillagerMoves`
  (Regra 171/172), `NightHome`, `PenLift`, `PenMoves`, `ClimbReshape`, `ClimbTerrain` (não são o foco).
- Classes (22 pedidas, tamanho em linhas): `ColonyPathing` 274, `PenFloors` 100, `LandPathNodeMakerMixin` 96,
  `StrandedEscape` 500, `StrandedWorkers` 351, `WorkStall` 154, `ClimbOut` 364, `ClimbPolicy` 71, `ClimbOutward` 244,
  `MineReturn` 440, `BedTeleport` 208, `SafeLanding` 78, `PenEscape` 497, `FencedIn` 493, `RoofDescent` 216,
  `WaterRescue` 178, `HomeLeash` 123, `EscapeBackfill` 170, `TemporarySteps` 96, `LeafPassage` 231,
  `PathSupport` 119, `MoveToTargetTaskMixin` 35.
- [FATO] `StrandedEscape` tem 500 linhas (limite do projeto: "menos de 500", `CLAUDE.md` do usuário/projeto).

## 2. Objetivo e responsabilidade
Duas metades. (a) **Custo do caminho:** o aldeão da colônia prefere rua, evita água/curral, quebra folha natural,
pula 2 blocos e usa a rede de ruas em trajeto longo. (b) **Recuperação:** quem ficou parado, cercado, na água, num
telhado ou fundo na mina sai por escada, salto, portão, ou é posto num lugar seguro (cama, vila). Não é dele:
escolher tarefa, WALK_TARGET do ofício (ficha IA/Brain), construir ruas (grafo/construção).

## 3. Arquitetura interna
```mermaid
flowchart TD
  LPM[LandPathNodeMakerMixin RETURN getNodeType] --> PF[PenFloors.forWalker] --> CP[ColonyPathing.forWalker]
  MTT[MoveToTargetTaskMixin hasFinishedPath] --> LT[legToward]
  WS[WorkStall 300 tiques parado] -->|2x no mesmo ponto| SW[StrandedWorkers.strand]
  SW --> SE[StrandedEscape.tick 1/s]
  SE --> PE[PenEscape] & RD[RoofDescent] & CO[ClimbOut] & WR[WaterRescue]
  CO --> MR[MineReturn] & COW[ClimbOutward] & BT[BedTeleport]
  BT --> SL[SafeLanding]
  NH[NightHome] --> BT
  PE --> PL[PenLift] --> SL
  HL[HomeLeash] -.coleira.-> WT[(WALK_TARGET)]
```
- [FATO] Ordem em `StrandedEscape.tick` (`StrandedEscape.java:71-119`): `PenEscape.tick` -> `WaterRescue.tick` ->
  `StrandedWorkers.dropMarkedJobs` -> `ClimbOut.tick` (todo tique); depois, a cada 20 tiques (`PASS_EVERY`, `:62`):
  `MineReturn.record`, `WorkTime.sample`, `GroundPickup`, `LeafPaths`, `SweepCadence`, `HomeMove`, `BedChoice`,
  `pass` de cada encalhado, `NightHome.pass`, `EscapeBackfill.tick`, `FencedIn.tick`. Chamado de
  `VillageDetectionHandler.java:373-374`.
- [FATO] `StrandedEscape` acumula também gancho de coleta, cama e semeadura: acoplamento de "tick de recuperação"
  com rotinas sociais (`:90-112`). Ver §10.

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `ColonyPathing.forWalker` (`ColonyPathing.java:84`) | `LandPathNodeMakerMixin` (`:57-58`) | tipo do nó: folha, alçapão, `OFF_STREET`, porta+guia bloqueia | `prepare` grava penalidades no aldeão (`:100`, `:232-249`) |
| `ColonyPathing.legToward` (`:173`) | `MoveToTargetTaskMixin` (`:33`) | próximo trecho da rede de ruas; senão devolve o alvo | uma busca extra `findPathTo(feet,0)` (`:198`) |
| `ColonyPathing.stepFor` (`:259`) | mixin (`:94`) | passo de 2 blocos para trabalhador | só valor lido |
| `PenFloors.forWalker` (`PenFloors.java:71`) | mixin (`:58`) | chão de curral: `BLOCKED` fora, `DANGER_OTHER` dentro; pastor livre | nenhum |
| `WorkStall.stuck` (`WorkStall.java:75`) | profissões (ex. `FarmerWork.java:338`) | conta tiques parado; no 300º chama `frozeAt` | marca encalhe (`:107`) |
| `StrandedWorkers.frozeAt` (`StrandedWorkers.java:103`) | `WorkStall` | 2º congelamento a até 2 blocos marca encalhado, fixa `PINNED` | `worker.strand()`, `DROP_JOBS` (`:216-253`) |
| `StrandedEscape.pass` (`StrandedEscape.java:121`) | `tick` por encalhado | cerca -> telhado -> prazo -> "fora" -> `ClimbOut.pass` | `letGo`, `EscapeBackfill.begin` (`:193-205`) |
| `ClimbOut.pass` (`ClimbOut.java:179`) | `StrandedEscape` | `MineReturn` primeiro; escada/túnel/outward; conta tentativas | `BedTeleport.attempt` (`:358`) |
| `BedTeleport.land` (`BedTeleport.java:176`) | `toBed/toVillage` | forget `WALK_TARGET`, `requestTeleport`, encerra fugas, `VillageDiary` | **teleporte** (`:182`) |
| `RoofDescent.check` (`RoofDescent.java:70`) | `StrandedEscape` (`:151`) | salto curto até 3x (`:95-109`) ou `letDown` | `requestTeleport` (`:132`), solta tarefas (Regra 362) |
| `WaterRescue.watch` (`WaterRescue.java:65`) | `tick` todo tique | 200 tiques na água -> margem por navegação; +200 -> gelo | `ICE` sem origem (`:122`), `startMovingTo` (`:99`) |
| `PenEscape.tick` (`PenEscape.java:120`) | `StrandedEscape` (`:78`) | mede cercado a cada 20 tiques, abre portão ou pula | `PenLift` após falhas |
| `PenLift.failedRound` (`PenLift.java:44`) | `PenEscape` (`:421`) | 3 rodadas falhas -> põe do lado de fora | **teleporte** (`:62`) |
| `HomeLeash.pass` (`HomeLeash.java:80`) | `END_SERVER_TICK` cada 200 tiques (`:44-48`) | fora de 48 blocos da cama: solta tarefas e manda voltar | `WALK_TARGET` (`:105`), `VC_LEASH` |
| `LeafPassage.look` (`LeafPassage.java:114`) | `END_WORLD_TICK` 1/20 tiques (`:76-85`) | quebra folha natural à frente de quem parou | `breakBlock` (`:131`) |
| `PathSupport.support` (`PathSupport.java:74`) | `END_WORLD_TICK` 1/`EVERY` | terra sob caminho voador até `MAX_GAP`=6 | `setBlockState` (`:102`), bloco sem origem |
| `TemporarySteps.sweep` (`TemporarySteps.java:59`) | `END_SERVER_TICK` | remove pedregulho do desvio após 24 000 tiques | remove blocos |
| `EscapeBackfill.tick` (`EscapeBackfill.java`) | `StrandedEscape` (`:115`) | tampa a escada de fuga, 1 bloco por passagem | recoloca bloco do baú dele |
| `VillagerMoves.needsHighJump` (`VillagerMoves.java:81`) | `END_WORLD_TICK` todo tique | pulo maior só se encalhado, em fuga de curral ou colidindo | modificador de atributo `obstacle_jump` |

### Teletransportes (lista completa de `requestTeleport`/`refreshPosition...` em `fabric`)
| Onde | Quando | Limite |
|---|---|---|
| `BedTeleport.java:182` (`land`) | 5 tentativas de escalar no mesmo lugar (`STUCK_ATTEMPTS`, `:39`); à noite sem caminho e parado 2 conferências (`NightHome.java:109-136`); sem degrau natural (`ClimbPolicy.giveUp`); outward sem passagem (`ClimbOutward.java:84`) | cama carregada e `SafeLanding`; senão centro da vila (`:155-174`) |
| `PenLift.java:62` | 3 rodadas de saída do curral falhas (`ROUNDS`, `PenLift.java:32`) | `SafeLanding.on` fora do alcance interno |
| `RoofDescent.java:132` | telhado: 3 pulos falhos, queda grande, ou 3 descidas iguais (`LOOPS`, `:43`) | `groundNear`, 8 blocos (`SEARCH`) |
| `ClimbOutward.java:99` | pilar: sobe 1 bloco para pôr bloco debaixo dos pés | só mineiro (`ClimbPolicy.java:28-30`) |
| `DetourWalker.java:334` | recentra no bloco para pôr o degrau | meio bloco |
| `BuilderApproach.java:99` | `shoveOutOf` empurra quem estiver no bloco da obra | **qualquer `LivingEntity` vivo** (`:84-85,93`) |
| `VillageFoundation.java:135,165` | fundação da vila | fora de escopo |
- [FATO] Regra 372: "ninguém é teletransportado (`HomeLeash`)" (`HomeLeash.java:25`). O texto vale para a coleira;
  os teletransportes acima continuam ativos para quem a Regra 372 deixa de fora ou para outros gatilhos
  (ADR-036 item 15, `BedTeleport.java:21`). [INFERÊNCIA] A frase da regra pode ser lida como proibição geral.

## 5. Estados
- [FATO] `StrandedWorkers`: não encalhado -> `STRANDED` (2 congelamentos a até 2 blocos, `SAME_SPOT`, `:47`,
  ou `strandNow` do curral) -> solto por `letGo` (saiu e `mayLeaveAt`, `StrandedEscape.java:165`), por prazo
  `CLIMB_DEADLINE` 2 400 + `CLIMB_REST` 6 000 (`StrandedWorkers.java:~72-78`), ou por `BedTeleport`.
- [FATO] `ClimbOut.Mode`: `STAIRS` -> `TUNNEL` (só mineiro) -> `OUTWARD` (Regra 312), troca após `NO_GAIN_PASSES`=6
  passagens sem ganho (`ClimbOut.java:78`); `TUNNEL_PASSES`=11 (`:89`).
- [FATO] `PenEscape`: medir cada 20 tiques, 2 grupos (`:60,63`); cada saída 400 tiques (`:66`); `PenLift` 3 rodadas.
- [FATO] Tudo vive em `HashMap` estáticos registrados em `ServerMemory`. `MineReturn` é a exceção: persiste o rastro
  (`ServerLifecycleHandler.java:101,308` via `WorkMarksSavedData`). `TemporarySteps` não persiste (`:22-23`).

## 6. Entradas e saídas
- Lê: mundo (blocos, fluido, céu), `Colony.bounds`, `RoadNetwork`/`StreetRoute`, `HOME` do `Brain`, `WORKERS`,
  `WorkClock`, `WorkTargets`.
- Escreve: `WALK_TARGET` (`HomeLeash`), navegação (`WaterRescue`), posição (teleportes), blocos (degrau, gelo,
  terra, folha quebrada, escada de fuga e tampão), atributos (`JUMP_STRENGTH`, `WATER_MOVEMENT_EFFICIENCY`,
  penalidades de nó), logs `VC_LEASH`, `VC_WATER_*`, `VC_ROOF_LOOP`, `VillageDiary teleport`.

## 7. Dependências
- Depende de: `Brain` (`HOME`, `WALK_TARGET`), `core/worker`, `core/construction` (`ColonyRoads`, `StreetRoute`),
  `BlockProtection`, `VillageFocus`, `ActionJournal`, `ShepherdPens` (currais), `MinerSteps`.
- Dependem dele: `FarmerWork`, `LumberjackWork`, `ShepherdWork`, `MinerWork` (`WorkStall.LIMIT`), `WorkTime`,
  `IdleWorkers`, `GroundPickup`, `BuilderPaving` (`isStranded`), pastor (`FencedIn`).

## 8. Regras
| Regra | Título curto | Onde o código cita |
|---|---|---|
| 114 | Ninguém posto onde o corpo não cabe / não fica preso para sempre | `SafeLanding.java:10`, `PenLift.java`, `BedTeleport.java:139` |
| 122 | Curral é do pastor | `PenFloors.java:20`, `LandPathNodeMakerMixin.java:23` |
| 142 | À noite só o preso vai à cama | `NightHome.java:27` |
| 151 | Prefere rua, evita água (texto antigo diz custo 48) | `ColonyPathing.java:25-34` |
| 160 | Construtor no chão; telhado desce | `RoofDescent.java:21` |
| 171 | Pulo padrão primeiro | `VillagerMoves.java` (não em `legToward`); implementado só por `horizontalCollision` (`:~82-86`) |
| 181 | Pulo confere o teto | `LandPathNodeMakerMixin.java:35` |
| 197/290 | Folha no caminho | `LeafPassage.java:29-33`, `ColonyPathing.java:132-135` |
| 276, 278, 279, 285, 287 | alçapão, água 256, solto = saiu, água/gelo, tora em pé | `ColonyPathing.java:31,47,127,150`; `StrandedWorkers.java:~85`; `WaterRescue.java:18` |
| 312 | Mineiro sobe rumo à borda | `ClimbOutward.java` header |
| 362 | Telhado repetido solta a tarefa | `RoofDescent.java:25,43` |
| 372 (+ emenda K1) | Coleira da cama, 48 blocos | `HomeLeash.java:19-25,60-65` |
| 377 | Degrau de fuga some em 1 dia | `TemporarySteps.java:19` |
- [FATO] Regra 151 em `docs/RULES.md` diz "custo 48"; o código tem `WATER_COST = 256` (`ColonyPathing.java:52`,
  Regra 278). Texto de 151 está superado. S4.

## 9. Testes
- Unitários: `StrandedWorkersTest`, `ClimbReshapeTest` (cobre `ClimbPolicy`), `MineReturnTest`, `PenEscapeOutTest`,
  `MinerLegTest` (cita `legToward`).
- GameTests: `ColonyPathingGameTest`, `StreetRouteGameTest`, `PenFloorsGameTest`, `WaterTerrainControlGameTest`,
  `StrandedEscapeGameTest`, `ClimbOutGameTest`, `ClimbOutwardGameTest`, `ClimbOutPiecesGameTest`,
  `MineReturnGameTest`, `PinnedOnFlatGameTest`, `BedTeleportGameTest`, `NightHomeRangeGameTest`,
  `PenEscapeGameTest`, `FencedInGameTest`, `PenLiftGameTest`, `RoofDescentGameTest`, `WaterRescueGameTest`,
  `HomeLeashGameTest`, `TemporaryStepsGameTest`, `LeafPassageGameTest`, `VillagerRulesGameTest` (pulo/água).
- Não coberto [INFERÊNCIA por nome]: nenhum teste cita `PathSupport`; nenhum cita `MoveToTargetTaskMixin` nem
  `LandPathNodeMakerMixin` diretamente; nenhum teste prova que `legToward` devolve o destino para mob que não é
  trabalhador (hipótese de VC-COMPAT-0001); `BuilderApproach.shoveOutOf` com jogador não testado.

## 10. Riscos, problemas e conflitos
1. **VC-COMPAT-0001 (já em `08-FINDINGS.md`) — DESCARTADO quanto ao desvio de destino.** [FATO] `legToward`
   devolve `target` sem alteração para (a) qualquer `MobEntity` que não é `VillagerEntity`
   (`ColonyPathing.java:174-176`), (b) aldeão sem registro de trabalhador, porque `WORKERS.find(...)` vazio
   deixa `next` vazio (`:178-185`), (c) trajeto curto, rua inútil, chunk descarregado ou sem chão
   (`:183-196`) e (d) trecho sem caminho completo (`:198-199`). Só aldeão registrado, com rede de ruas e
   `StreetRoute.nextWaypoint` presente recebe outro destino (`:187-199`). Resíduo [FATO]: o `@WrapOperation`
   envolve a chamada para todo `MobEntity` (`MoveToTargetTaskMixin.java:28-34`), então há custo de uma
   chamada extra por busca; e [HIPÓTESE] o `@Local(argsOnly)` e o alvo de `hasFinishedPath` podem conflitar
   com outro mod que também envolva essa chamada. Reclassificar: S2 -> S4 (custo/compat de mixin).
2. **VC-CONFLICT-0002 — CONFIRMADO no código** (`HomeLeash.java:103-105` x `GoToWorkTargetTask.java:99,120-128`);
   detalhe e efeito limitado em `ia-brain.md` §10 item 1. Não repetido aqui.
3. **`BuilderApproach.shoveOutOf` teleporta qualquer vivo [FATO]** (`BuilderApproach.java:84-85,93,99`): usa
   `LivingEntity` com filtro só `isAlive()`. Pode mover jogador, animal ou monstro sem aviso. S3. Candidato novo.
4. **Bloco sem origem física [FATO]:** `PathSupport.java:102` (terra/arenito sob caminho; o javadoc
   admite "sem origem física", `:26`) e `WaterRescue.java:122` (gelo, `VC_WATER_ICE`). `AGENTS.md` pede ADR-028/034
   para exceção. [NÃO VERIFICADO] se ADR cobre os dois. S3.
5. **`StrandedEscape` com 500 linhas [FATO]** e papel misturado (`:90-112` chama bancada de cama e coleta). S4.
6. **Custo por tique de varreduras:** `WaterRescue.tick` copia `WORKERS.all()` a cada tique
   (`WaterRescue.java:~48-52`); `VillagerMoves` percorre todos os trabalhadores a cada tique
   (`VillagerMoves.java:~68-73`, `JUMP_EVERY`=1). [INFERÊNCIA] Cresce com a população; não medido (Regra 0.4:
   medir com `cost_ledger.py` antes). S3.
7. **Teletransporte vs Regra 372:** há 5 caminhos de teleporte (§4) e a Regra 372 diz que "ninguém é
   teletransportado". [INFERÊNCIA] A regra restringe só a coleira; o texto deveria dizer isso. S4.
8. **Texto de código defasado [FATO]:** `ClimbPolicy.java:16-17` diz que "ninguém põe bloco debaixo dos pés"
   para escalar, mas `ClimbOutward` (Regra 312) põe bloco e pilar (`ClimbOutward.java:96-101`). S4.
9. **`WaterRescue` disputa com o `Brain` [HIPÓTESE]:** manda `startMovingTo` (`WaterRescue.java:99`), mas o
   `GoToWorkTargetTask` pode reescrever `WALK_TARGET` no tique seguinte e a `MoveToTargetTask` recalcula. Sem
   `WalkOverride`. S3.
10. **Regra 171 [FATO/INFERÊNCIA]:** a lógica "pulo padrão primeiro, maior só após bater" está em
    `VillagerMoves.needsHighJump` (colisão horizontal, encalhe ou fuga de curral); `ColonyPathing.STEP` = 2
    deixa o caminho aceitar degrau de 2 (`ColonyPathing.java:252-262`). Porta/portão: aldeão abre porta de madeira
    (`isDoor`, `ColonyPathing.java:75-78`); portão só por `FencedIn.open` (`FencedIn.java:~46`), escada de mão
    é bloco natural sem lógica própria (`grep ladder` só em `BedChoice` e `ItemStock`). [NÃO VERIFICADO] caminho
    pela escada de mão da casa pequena além da Regra 158 (cama fora do andar baixo).

## 11. Limitações desta ficha
- Li por inteiro: `ColonyPathing`, `PenFloors`, `LandPathNodeMakerMixin`, `HomeLeash`, `BedTeleport`, `SafeLanding`,
  `WaterRescue`, `RoofDescent` (parte), trecho de `NightHome`, `StrandedEscape.tick/pass`, cabeçalhos dos demais.
- Não li o corpo de `PenEscape`, `FencedIn`, `MineReturn`, `ClimbReshape`, `ClimbTerrain`, `PenMoves`, `DetourWalker`,
  `EscapeBackfill`, `LeafPassage` (além de `look`), `StrandedWorkers` (entre `:135-165`, `:295-351`).
- Linhas marcadas `~` vieram de leitura por faixa e podem estar a poucas linhas; confira antes de citar.
- Nada executado (sem Gradle, sem jogo); `graphify` não usado (grafo defasado).

## 12. Critérios de aceitação para a 1.0 (proposta)
1. GameTest novo: mob não trabalhador (golem de ferro, vaca, aldeão sem registro) chama `legToward` e recebe o
   próprio `target` (fecha VC-COMPAT-0001 com prova).
2. `./gradlew runGametest` verde nos 20 testes de recuperação listados em §9, em 3 rodadas seguidas.
3. `python scripts/time_ledger.py` por profissão: bloqueado + encalhado <= 10% e ocioso + bloqueado + encalhado
   <= 15% (Regras 50 e 51); `python scripts/action_report.py` sem `STRANDED` repetido no mesmo ponto.
4. Log de playtest: nenhuma linha `teleported` fora dos 3 motivos de §4; contagem por noite em `VC_EVENT teleport`
   (`BedTeleport.java:201`) abaixo do limite que o autor definir.
5. `BuilderApproach.shoveOutOf` filtrado a aldeões e animais da vila (nunca jogador), com teste.
6. `StrandedEscape.java` abaixo de 500 linhas (`FileSizeRuleTest`).
