# Conflitos de IA e navegação

Commit `5c807933`. Grupo CF-IA. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura de código; nada executado.
Etiquetas: [FATO] código lido com arquivo:linha; [HIPÓTESE]; [FALSO POSITIVO]; [NÃO VERIFICADO].

**Aviso sobre as fichas.** `modules/ia-brain.md` diz que o expediente é "o dia inteiro" e cita `WorkHours.java:235,255` e
`ColonyBrainInitializer.java:140`. [FATO] No código atual `WorkClock.isWorkTime` é `hora < 10000` (`core/coordination/WorkClock.java:25,48-50`,
Regra 195), `WorkHours.java` tem 94 linhas (`isWorkTime` em `:52-63`) e `ColonyBrainInitializer.install` está em `:53-65`. Logo o item 4 da ficha
("texto defasado em `WorkStall.java:77`") é [FALSO POSITIVO]: o texto está certo, fora da hora a `GoToWorkTargetTask` não roda
(`GoToWorkTargetTask.java:55-61`). Isto muda CF-IA-14.

## Cenário 1 — Profissões × Vanilla

### CF-IA-01 — Guarda de ofício Vanilla apaga o `JOB_SITE` que o mod lê

- **Sistemas:** `VanillaProfessionGuard` (Regra 341) × `BoneMealRound.composterOf` / `IdleRoutine.benchOf`
- **Estado compartilhado:** memória `JOB_SITE` do Brain do aldeão.
- **Condições:** trabalhador com ofício do mod; varredura a cada ciclo e na contratação.
- **Fluxo:** `strip` esquece `JOB_SITE` e `POTENTIAL_JOB_SITE` (`fabric/integration/VanillaProfessionGuard.java:67-83`), chamado por `sweep` em `fabric/event/ColonyCycleRunner.java:396` e `fabric/event/VillagerRegistration.java:177`. Ninguém no mod grava `JOB_SITE` (grep: só leituras). O fazendeiro lê a composteira por `JOB_SITE` (`fabric/work/BoneMealRound.java:238-241`); `IdleRoutine.benchOf` também (`fabric/work/IdleRoutine.java:150-152`).
- **Evidência:** [FATO] os dois caminhos de código. [HIPÓTESE] o efeito: o Vanilla pode regravar `JOB_SITE` entre varreduras, então a composteira só vale por janelas curtas. Sem ela, `take` cai no baú (`BoneMealRound.java:255-270`), ou seja, degrada sem erro.
- **Impacto:** farinha de osso sai do baú em vez da composteira; passeio "BENCH" do ocioso quase nunca acontece.
- **Severidade proposta:** S4
- **Como reproduzir:** GameTest: fazendeiro contratado, `JOB_SITE` = composteira, rodar `sweep`, chamar `composterOf` (espera vazio).
- **Invariante violado:** quem lê uma memória não pode depender de algo que outra regra apaga.
- **Quem decide:** autor (a composteira é o "local de trabalho" do fazendeiro, ou não?).
- **Correção proposta:** guardar a composteira em `WorkTargets`/`CropPatch`, não em `JOB_SITE`.
- **Teste necessário:** GameTest `composterSurvivesProfessionSweep`.
- **Já registrado:** novo

### CF-IA-02 — Contratar apaga a troca com o jogador (trades)

- **Sistemas:** `VillagerDataMixin` / `VanillaProfessionGuard` × trades Vanilla
- **Estado compartilhado:** `VillagerData.profession` e ofertas do aldeão.
- **Condições:** todo aldeão contratado.
- **Fluxo:** `setVillagerData` passa por `@ModifyVariable` (`fabric/mixin/VillagerDataMixin.java:23-27`); `filter` troca por `NONE` (`VanillaProfessionGuard.java:40-48`); `strip` faz o mesmo (`:56-70`). Teste confirma a perda: `VanillaTradeAfterHireGameTest` (src/gametest, `aVillagerHiredWithAVanillaTradeLosesIt`).
- **Evidência:** [FATO] profissão vira `NONE`. [NÃO VERIFICADO] se `VillagerEntity.setVillagerData` zera as ofertas ao mudar de profissão (precisa do fonte Yarn); aldeão `NONE` não abre o comércio.
- **Impacto:** o jogador perde o comércio com todo aldeão contratado.
- **Severidade proposta:** S3
- **Como reproduzir:** contratar aldeão com ofício Vanilla e tentar comerciar.
- **Invariante violado:** nenhum escrito; é decisão de produto (ADR-029).
- **Quem decide:** autor.
- **Correção proposta:** se o comércio deve ficar, manter a profissão Vanilla só como visual e bloquear apenas o `JOB_SITE`.
- **Teste necessário:** GameTest que afirma o que acontece com `getOffers()` depois de contratar.
- **Já registrado:** novo

### CF-IA-03 — Brain Vanilla (reprodução e agenda) × `GoToWorkTargetTask`

- **Sistemas:** tasks Vanilla de IDLE/MEET (procriar, passear) × `GoToWorkTargetTask`
- **Estado compartilhado:** `WALK_TARGET`.
- **Condições:** expediente (0–10000), mas a Schedule Vanilla ainda põe IDLE/MEET nas primeiras e últimas horas.
- **Fluxo:** a task do mod fica em CORE prioridade 5 (`ColonyBrainInitializer.java:53-58`) e só regrava se o alvo difere (`GoToWorkTargetTask.java:114`). Conversa é barrada só para `INTERACTION_TARGET` (`fabric/mixin/FindEntityTaskMixin.java:28-30`); a caminhada de procriação é preservada de propósito (`fabric/brain/WorkHours.java:89`). Pânico/esconderijo tiram o aldeão do expediente (`WorkHours.java:57-60`).
- **Evidência:** [FATO] procriação não é filtrada pelo mixin. [HIPÓTESE] que dois escritores disputem `WALK_TARGET` a cada tique e façam a navegação recalcular; o próprio javadoc diz que o Vanilla pode escrever e o mod repõe (`GoToWorkTargetTask.java:76-84`). Pânico e raid: [FALSO POSITIVO] para a task (ela para, `finishRunning` esquece o alvo, `:98-100`).
- **Impacto:** custo de pathing e andar hesitante em casal que procria durante o trabalho.
- **Severidade proposta:** S3
- **Como reproduzir:** casal pronto para procriar com `WorkTargets` ativo; contar mudanças de `WALK_TARGET` por segundo.
- **Invariante violado:** um escritor de destino por aldeão por vez.
- **Quem decide:** código.
- **Correção proposta:** medir primeiro (`cost_ledger`); se confirmar, filtrar `BREED_TARGET` no expediente como já se faz com conversa.
- **Teste necessário:** GameTest com dois aldeões `isReadyToBreed` e alvo de trabalho; assert de no máximo N mudanças de destino em 200 tiques.
- **Já registrado:** novo

### CF-IA-04 — Pânico/raid × `ClimbOut` e `HomeLeash`

- **Sistemas:** Brain Vanilla (PANIC/HIDE) × `ClimbOut.tick`, `HomeLeash.bringBack`
- **Estado compartilhado:** `WALK_TARGET`, navegação.
- **Condições:** raid ou pânico com trabalhador encalhado subindo, ou longe da cama.
- **Fluxo:** `ClimbOut.tick` esquece `WALK_TARGET` e para a navegação em todo tique de quem sobe, sem checar `WorkHours` nem atividade (`fabric/work/ClimbOut.java:154-170`). `HomeLeash.pass` não checa pânico (`fabric/work/HomeLeash.java:80-94`), enquanto `EveningGathering` checa (`EveningGathering.java:101-105`).
- **Evidência:** [FATO] ausência dos guardas. [HIPÓTESE] efeito em jogo.
- **Impacto:** aldeão em pânico impedido de fugir enquanto estiver na subida.
- **Severidade proposta:** S3
- **Como reproduzir:** encalhado em `CLIMBS`, forçar `Activity.PANIC`, ver se `WALK_TARGET` de fuga sobrevive.
- **Invariante violado:** pânico tem prioridade sobre trabalho e resgate de trabalho.
- **Quem decide:** código.
- **Correção proposta:** `ClimbOut.tick` e `HomeLeash` pularem quem está em `PANIC/HIDE`.
- **Teste necessário:** GameTest `climbingVillagerStillFleesInPanic`.
- **Já registrado:** novo

### CF-IA-05 — POIs do mod × job site Vanilla

- **Sistemas:** 9 POIs de `ModContent` × AcquirePoi Vanilla
- **Estado compartilhado:** registro de POI, tickets.
- **Fluxo:** os POIs são registrados sem `VillagerProfession` (`fabric/content/ModContent.java:33-36,188-193`; 9 chaves em `:95-106`, ticket 1).
- **Evidência:** [FALSO POSITIVO] o Vanilla só adquire POI de profissão que o aponte como posto de trabalho; os POIs do mod não são de nenhuma. A parte que sobra é CF-IA-01 (estações Vanilla como composteira).
- **Impacto:** nenhum observado.
- **Severidade proposta:** S4
- **Como reproduzir:** aldeão `NONE` ao lado de bancada do mod: `POTENTIAL_JOB_SITE` deve ficar vazio.
- **Invariante violado:** nenhum.
- **Quem decide:** código.
- **Correção proposta:** nenhuma.
- **Teste necessário:** o GameTest acima, como regressão.
- **Já registrado:** novo (descartado)

## Cenário 2 — Navegação × Resgate

### CF-IA-06 — Quatro guardas de tempo soltando a mesma tarefa

- **Sistemas:** `WorkStall` (300 tiques) × `WorkRescue` (1200 tiques) × `IdleWatch` (300 s) × `TaskProgressWatch` (300 s)
- **Estado compartilhado:** `TASKS`, `Job` de cada ofício, `StrandedWorkers`.
- **Condições:** aldeão com tarefa, no expediente.
- **Fluxo:** `WorkStall.stuck` conta parado no mesmo bloco e no 300º chama `frozeAt` (`fabric/work/WorkStall.java:75-111`); o 2º congelamento perto do primeiro marca encalhe (`StrandedWorkers.java:103-130`). `WorkRescue.LIMIT=1200` é o prazo andando sem chegar (`core/coordination/WorkRescue.java:23`), usado por cada ofício (`FarmerWork.java:89`, `ShepherdWork.java:74`). `IdleWatch` conta 1/s em WAIT/BLOCKED/IDLE e solta aos 300 (`IdleWatch.java:40-55`). `TaskProgressWatch` conta qualquer estado e solta aos 300 s sem `progressed` (`TaskProgressWatch.java:49-75`). Todos terminam em `WorkerJobs.dropAll` (`WorkerJobs.java:27-40`). Só `WorkStall` tem guarda de chunk sem tique (`WorkStall.java:89`); os outros dois não (`WorkTime.java:113-135` só testa se a entidade existe).
- **Evidência:** [FATO] quatro relógios com unidades e condições distintas (tique, tique, segundo, segundo). [FATO] `progressed` só é chamado em Builder, Crafting, FarmerChores, MinerHands, SurfaceGathering, TreeFelling; não em `ShepherdWork`, `SmelterWork`, nem no plantio/preparo do fazendeiro. [HIPÓTESE] tarefa legítima longa (fundição grande, ronda do pastor) solta aos 300 s.
- **Impacto:** tarefa devolvida à fila no meio do trabalho; aldeão em chunk de borda congelado (carregado mas sem tique) perde a tarefa por tempo sem ter culpa.
- **Severidade proposta:** S3
- **Como reproduzir:** fundidor com tarefa de 64 itens; ou aldeão com IA desligada fora do raio de simulação por 300 s.
- **Invariante violado:** um prazo por causa; guardas não punem quem não pode se mover.
- **Quem decide:** código.
- **Correção proposta:** `IdleWatch`/`TaskProgressWatch` herdarem o guarda `shouldTickEntity`; chamar `progressed` nos ofícios que faltam.
- **Teste necessário:** GameTest com aldeão congelado fora de tique: após 300 s a tarefa continua dele.
- **Já registrado:** novo (relacionado a VC-BUG-0002)

### CF-IA-07 — `WorkStall` × trabalho em que se fica parado (cortar árvore)

- **Sistemas:** `WorkStall` × `LumberjackWork`/`TreeFelling`
- **Estado compartilhado:** contador `still` do `Job`.
- **Fluxo:** `stuck` é chamado a cada tique, inclusive com o lenhador cortando (`LumberjackWork.java:379` antes do ramo `touches`, `:395-403`); quem zera é `TreeFelling.chop` ao soltar cada bloco (`TreeFelling.java:131`).
- **Evidência:** [FALSO POSITIVO] para tronco comum: o reset por bloco está lá (E36). [HIPÓTESE] residual: um único bloco com `BlockBreakTime` acima de 300 tiques (sem machado em bloco duro) expulsaria o lenhador.
- **Impacto:** nenhum observado hoje.
- **Severidade proposta:** S4
- **Como reproduzir:** `required` > 300 em `chop`.
- **Invariante violado:** quem trabalha não está congelado.
- **Quem decide:** código.
- **Correção proposta:** zerar também no ramo `progress++` de `chop`.
- **Teste necessário:** unitário de `chop` com `required=400`.
- **Já registrado:** novo (descartado em parte)

### CF-IA-08 — Resgate interrompendo obra e mina

- **Sistemas:** `PenEscape.check`, `RoofDescent.check`, `StrandedEscape` × `BuilderWork`/`MinerWork`
- **Estado compartilhado:** `TASKS`, `Job`, posição.
- **Fluxo:** `PenEscape.check` vale para qualquer trabalhador perto de cerca (`PenEscape.java:182-224`); sem portão usa `strandNow` e larga a obra (`:241-245`). `RoofDescent.check` roda para encalhados (`StrandedEscape.java:148-153`) e teletransporta (`RoofDescent.java:132`, `letDown`). Casas com porta de madeira são livres (`FencedIn.check`, `:96-100`).
- **Evidência:** [HIPÓTESE] construtor que fecha o último trecho de cerca de um curral de dentro dele é tratado como cercado. [FATO] o mineiro em profundidade só é marcado por `MinerSteps.java:380` (`strandBelow`), com repouso `CLIMB_REST` 6000 (`StrandedWorkers.java:80,152`).
- **Impacto:** obra devolvida e construtor pulado para fora do próprio canteiro.
- **Severidade proposta:** S3
- **Como reproduzir:** construtor fechando curral sem portão pronto.
- **Invariante violado:** resgate não larga trabalho legítimo.
- **Quem decide:** código.
- **Correção proposta:** `PenEscape.check` ignorar quem tem tarefa BUILD com projeto aberto a menos de N blocos.
- **Teste necessário:** GameTest `builderInsideOwnPenIsNotRescued`.
- **Já registrado:** novo

### CF-IA-09 — `HomeLeash` × `GoToWorkTargetTask`

- **Sistemas:** `HomeLeash` × Brain / `WorkTargets`
- **Estado compartilhado:** `WALK_TARGET`, `WorkTargets`, tarefas.
- **Fluxo:** a cada 200 tiques solta as tarefas e grava `WALK_TARGET` para a cama sem limpar `WorkTargets` (`HomeLeash.java:36,100-107`). Se a task do Brain ainda roda, `aim` regrava o alvo antigo (`GoToWorkTargetTask.java:114-128`); se `WorkTargets` já sumiu, `finishRunning` apaga a cama (`:98-100`). A tarefa volta à fila e nada impede a mesma pessoa de pegá-la: `HomeLeash.within` só é consultado em `SurfaceGatheringWork.java:253`.
- **Evidência:** [FATO] confirma VC-CONFLICT-0002. [HIPÓTESE] laço "pega, vai longe, é chamado, solta, pega".
- **Impacto:** atraso, andar de ida e volta.
- **Severidade proposta:** S3
- **Como reproduzir:** fazendeiro com alvo a mais de 48 da cama.
- **Invariante violado:** um destino por aldeão; Regra 372.
- **Quem decide:** código.
- **Correção proposta:** `bringBack` chamar `WorkTargets.clear` e a atribuição respeitar `within` em todos os ofícios com coleira.
- **Teste necessário:** GameTest com `Brain` ligado, `HomeLeash.pass`, e assert de chegada à cama em N tiques.
- **Já registrado:** VC-CONFLICT-0002

### CF-IA-10 — `WaterRescue` × `GoToWorkTargetTask`

- **Sistemas:** `WaterRescue` × Brain
- **Estado compartilhado:** navegação, `WALK_TARGET`.
- **Fluxo:** 200 tiques na água, `startMovingTo` a cada 40 (`WaterRescue.java:59-100`) sem `WalkOverride` e sem marcar encalhe, enquanto a task do Brain regrava o alvo de trabalho. Só `PenEscape` usa `WalkOverride` (`WalkOverride.hold` só em `PenEscape.java:237`). `iceUnderTheJump` põe gelo sem origem (`:122`).
- **Evidência:** [FATO] código; [HIPÓTESE] efeito (a `MoveToTargetTask` recalcula para o alvo de trabalho).
- **Impacto:** nadador demora para sair; gelo fica no mundo.
- **Severidade proposta:** S3
- **Como reproduzir:** aldeão na água com `WorkTargets` do outro lado.
- **Invariante violado:** quem resgata é dono do andar.
- **Quem decide:** código.
- **Correção proposta:** `WalkOverride.hold` durante o resgate.
- **Teste necessário:** GameTest com Brain ligado e `WaterRescueGameTest` estendido.
- **Já registrado:** VC-CONFLICT-0010

### CF-IA-11 — Regra 372 × teletransportes

- **Sistemas:** `HomeLeash` (Regra 372) × `BedTeleport`, `PenLift`, `RoofDescent`, `ClimbOutward`, `BuilderApproach`
- **Fluxo:** `requestTeleport` em `BedTeleport.java` (`land`), `PenLift.java:62`, `RoofDescent.java:132`, `ClimbOutward.java:99`, `BuilderApproach.java:99`; a regra diz "ninguém é teletransportado" (`HomeLeash.java:25`).
- **Evidência:** [FATO] cinco caminhos; é divergência de texto, não de código.
- **Impacto:** documentação contradiz o jogo.
- **Severidade proposta:** S4
- **Como reproduzir:** ler.
- **Invariante violado:** regra e código dizem a mesma coisa.
- **Quem decide:** autor.
- **Correção proposta:** reescrever a Regra 372 como "a coleira não teletransporta".
- **Teste necessário:** nenhum.
- **Já registrado:** VC-CONFLICT-0009

### CF-IA-12 — Laço de teleporte à cama

- **Sistemas:** `BedTeleport`/`NightHome` × atribuição de tarefa
- **Estado compartilhado:** `ATTEMPTS`, `TASKS`, posição.
- **Fluxo:** `tooManyAttempts` zera o contador ao teletransportar (`BedTeleport.java:~95-100`); `land` não larga tarefa nem `WorkTargets` (`:176-205`); `release` do encalhe devolve o aldeão à fila (`StrandedWorkers.java:295-317`). A tarefa que o levou ao buraco pode voltar a ele. Mitigações: `PINNED`/`LEFT_IN_PLACE` (`:114-127`), `HomeMove` após 2 desistências (`HomeMove.java:34`), `RESTING` 6000 (`:152`).
- **Evidência:** [HIPÓTESE]; só há log `teleport` no `VillageDiary`, sem teto por aldeão.
- **Impacto:** teleporte repetido, visível no diário.
- **Severidade proposta:** S3
- **Como reproduzir:** simulação longa (Sentinela perfil longo) contando `VC_EVENT teleport` por aldeão.
- **Invariante violado:** Regra 114.
- **Quem decide:** código.
- **Correção proposta:** teto diário por aldeão e alvo marcado inalcançável.
- **Teste necessário:** GameTest que teletransporta duas vezes o mesmo aldeão e espera a tarefa marcada.
- **Já registrado:** novo

### CF-IA-13 — `ClimbOut.tick` × task do Brain

- **Sistemas:** `ClimbOut` × `GoToWorkTargetTask`
- **Fluxo:** `ClimbOut.tick` esquece `WALK_TARGET` todo tique (`ClimbOut.java:167`). O encalhe normal larga as tarefas (`StrandedWorkers.java:216-228`, `StrandedEscape.java:83`), mas `strandKeepingWork` do curral com portão mantém trabalho e `WorkTargets` (`PenEscape.java:241-243`); se ele não está "fora" (`isOut`, `StrandedEscape.java:165`) a subida começa com a task do Brain ligada, pois ninguém usa `WalkOverride` na subida.
- **Evidência:** [HIPÓTESE]; [FATO] só `PenEscape` segura o andar.
- **Impacto:** disputa a cada tique, subida lenta.
- **Severidade proposta:** S3
- **Como reproduzir:** curral num vale com portão e `WorkTargets` ativo.
- **Invariante violado:** um condutor por aldeão (comentário de `WorkerJobs.java:10-15`).
- **Quem decide:** código.
- **Correção proposta:** `WalkOverride.hold` enquanto `CLIMBS` contém o aldeão.
- **Teste necessário:** GameTest de curral em vale.
- **Já registrado:** novo

## Cenário 3 — Pastor × Navegação

### CF-IA-14 — `JUMP_OUT` sem prazo e sem socorro

- **Sistemas:** `ShepherdHerding`/`ShepherdDelivery` × `PenEscape` × guardas de tempo
- **Estado compartilhado:** `HERDS`, `ESCAPES`, `WorkTargets`.
- **Fluxo:** `step` devolve `!cross(...)` na fase `JUMP_OUT`, antes de qualquer teste de prazo ou expediente (`ShepherdHerding.java:302-304`); `cross` devolve `false` para sempre se `fenceCrossings` é vazio (`ShepherdDelivery.java:100-106`; re-busca a cada 80 tiques). `PenEscape.check` retorna cedo para quem está em `HERDS` (`PenEscape.java:185`), então o socorro **não** o tira. `WorkStall` não é chamado na coleta (`ShepherdWork.java:227`). `IdleWatch`/`TaskProgressWatch` soltam a tarefa e chamam `ShepherdWork.forget` (`ShepherdWork.java:462-466`), que não toca `HERDS`. `plan` e `IdleWorkers.isFree` também excluem quem está em `HERDS` (`ShepherdHerding.java:181`, `IdleWorkers.java:30`).
- **Evidência:** [FATO] fecha a dúvida do KF-012 da ficha ("só o socorro o tira [NÃO VERIFICADO]"): o socorro é desligado para ele. Saídas reais só por aldeão ou animal descarregado (`ShepherdHerding.java:310-316`) ou `pen_invalid` (`:294-299`).
- **Impacto:** pastor parado dentro do curral até recarregar o chunk; nenhuma coleta nem tosquia dele.
- **Severidade proposta:** S2
- **Como reproduzir:** curral cuja cerca não tem travessia `isVaultable` (muro alto, 3 blocos livres acima) e entrega concluída.
- **Invariante violado:** toda fase tem prazo finito.
- **Quem decide:** código.
- **Correção proposta:** prazo em `JUMP_OUT` (ex.: 3 buscas) seguido de `abort` e `PenLift`.
- **Teste necessário:** GameTest com curral sem cerca vaultável; espera `HERDS` vazio em N tiques.
- **Já registrado:** VC-BUG-0009 (agrava: sem socorro)

### CF-IA-15 — `TaskProgressWatch`/`IdleWatch` × coleta e ronda do pastor

- **Sistemas:** timers de 300 s × `ShepherdHerding`/`ShepherdRound`
- **Estado compartilhado:** tarefa `COLLECT_WOOL` reservada, `HERDS`, `ROUNDS`.
- **Fluxo:** a tosquia espera enquanto há coleta ou ronda (`ShepherdWork.java:226-229`); a tarefa continua atribuída, `WorkTime.stateOf` conta como "com tarefa" (`WorkTime.java:169-171`), e `ShepherdWork` não chama `progressed`. Aos 300 s `dropAll` roda: `forget` apaga `JOBS` e `WorkTargets` no meio da condução, mas `HERDS` segue (`:462-466`).
- **Evidência:** [FATO] ausência de `progressed`; [HIPÓTESE] coleta ou ronda passa de 300 s.
- **Impacto:** alvo de condução apagado por um tique (`ShepherdLead` o regrava em 5 tiques); tarefa recirculada.
- **Severidade proposta:** S3
- **Como reproduzir:** tarefa de lã reservada e coleta de 400 s.
- **Invariante violado:** progresso conta como progresso.
- **Quem decide:** código.
- **Correção proposta:** `progressed` em cada fase de `HERDS` e `ROUNDS`.
- **Teste necessário:** unitário do `TaskProgressWatch` com herd ativo.
- **Já registrado:** novo

### CF-IA-16 — Coleta do pastor × fim do expediente × `EveningGathering`

- **Sistemas:** `ShepherdHerding` (`toPen` sem expediente) × `GoToWorkTargetTask` × `EveningGathering`
- **Estado compartilhado:** `WALK_TARGET`, corda, `HERDS` (persistido).
- **Fluxo:** com o curral definido, a coleta ignora o expediente (`ShepherdHerding.java:306-313`) e anda só por `WorkTargets.setLeadingAnimal` (`ShepherdLead.java:28-47`), que depende da `GoToWorkTargetTask`; ela só roda com `isWorkTime` (`GoToWorkTargetTask.java:55-61`), isto é, antes do tique 10000. Entre 10000 e 11000 `EveningGathering` manda ao sino quem não está encalhado ou em pânico e não tem `WALK_TARGET` (`EveningGathering.java:94-105`); ela não exclui `ShepherdHerding.isHerding` nem `ShepherdRound.isWalking` (compare `IdleWorkers.java:30`).
- **Evidência:** [FATO] caminhos; [HIPÓTESE] efeito (animal arrastado, corda solta, `leash_lost` e retorno a FETCH, `ShepherdHerding.java:383-391`). O comentário "sem expediente" é de antes da Regra 195.
- **Impacto:** coleta parada ao anoitecer, animal na corda.
- **Severidade proposta:** S3
- **Como reproduzir:** iniciar coleta ao tique 9900.
- **Invariante violado:** quem conduz animal não é chamado à reunião.
- **Quem decide:** autor (a coleta continua à noite?) e código.
- **Correção proposta:** `mayGather` excluir quem está em `HERDS`/`ROUNDS`; ou abortar a coleta no fim do expediente.
- **Teste necessário:** GameTest com `world.setTimeOfDay(9990)` e herd em LEAD.
- **Já registrado:** novo

### CF-IA-17 — `PenEscape` × pastor dentro do curral (`ShepherdPenGrace`)

- **Sistemas:** `PenEscape.check` × `ShepherdPenGrace` (Regra 355)
- **Fluxo:** pastor em chão de curral só sai por cerca (`PenEscape.java:202-208`); a graça de 600 tiques vale só com `COLLECT_WOOL` RESERVED/EXECUTING (`ShepherdPenGrace.java:73-79`, `:24`). Abate (`FlockHarvest`) e outras tarefas dentro do curral não têm graça; `ShepherdRound` não entra no curral (visita por fora, `ShepherdRound.java:119-150`).
- **Evidência:** [FATO] a restrição por tipo de tarefa; [HIPÓTESE] o abate dentro do cercado dispara a saída. [FALSO POSITIVO] para a ronda.
- **Impacto:** pastor pulando a cerca no meio do abate ou tosquia que passe de 30 s.
- **Severidade proposta:** S3
- **Como reproduzir:** curral grande com 8 ovelhas e tosquia sequencial.
- **Invariante violado:** quem trabalha dentro do curral não é preso.
- **Quem decide:** código.
- **Correção proposta:** renovar a graça a cada golpe de tosquia.
- **Teste necessário:** estender `ShepherdPenGraceGameTest`.
- **Já registrado:** novo

### CF-IA-18 — Portão: `FencedIn.OPENED` global e fechamento na frente do animal

- **Sistemas:** `FencedIn` × `ShepherdPens.walkThrough` × `PenEscape` (VC-TEST-0001/KF-012)
- **Estado compartilhado:** `FencedIn.OPENED` (mapa estático por portão, `FencedIn.java:73`).
- **Fluxo:** `open` num portão já aberto não renova o prazo (`FencedIn.java:278-284`); `walkThrough` só chama `open` (`ShepherdPens.java:282-284`); `tick` fecha se não há `LivingEntity` na caixa do portão (`FencedIn.java:317-335`), chamado de `StrandedEscape.tick` (`:118`). `closeForDelivery` chama `tick` global (`:296-301`). `PenTether` prende o animal a 2 blocos (`PenTether.java:23-27`).
- **Evidência:** [FATO] ausência de renovação; [HIPÓTESE] como causa da instabilidade (4 hipóteses da ficha; a 1 é vaca com IA ligada, `PenAccessGameTest`). `WalkOverride` não é usado pelo pastor (só `PenEscape`).
- **Impacto:** portão fecha 600 tiques depois da abertura se o animal ainda não está no portão.
- **Severidade proposta:** S3
- **Como reproduzir:** repetir o teste 50 vezes isolado, com e sem IA da vaca.
- **Invariante violado:** portão aberto para entrega fica aberto durante a entrega.
- **Quem decide:** código.
- **Correção proposta:** `open` renovar o prazo se já aberto.
- **Teste necessário:** unitário/GameTest: `open` duas vezes aos 590 tiques e ver o portão aberto aos 700.
- **Já registrado:** VC-TEST-0001

## Cenário 4 — Chunks × IA

### CF-IA-19 — Tarefa reservada por aldeão em chunk descarregado

- **Sistemas:** `TASKS`/`Job` × descarga de chunk
- **Fluxo:** `WorkTime.sample` põe `OFF` e `continue` quando `getEntity` é nulo, sem contar tempo (`WorkTime.java:113-126`); os ofícios devolvem "esperar" (`LumberjackWork.java:350-357`, `BuilderWork.java:261-264`, `FarmerWork.java:293-296`, `TreeFelling.java:71-76`). Só há `CHUNK_LOAD`/`ENTITY_LOAD` registrados (`VillageDetectionHandler.java:140`, `PenLog.java:64`, `SiteSignJanitor.java:78`); nenhum gancho de descarga.
- **Evidência:** [FATO] sem rota de soltura; [NÃO VERIFICADO] que nenhum outro código solte a tarefa (busca por palavra-chave, sem prova negativa total).
- **Impacto:** obra aberta reservada a construtor longe fica parada; as outras ficam paradas para o mesmo recurso.
- **Severidade proposta:** S2
- **Como reproduzir:** reservar tarefa, descarregar o chunk do aldeão, avançar 2 h de jogo.
- **Invariante violado:** tarefa nunca fica presa a aldeão que não pode agir.
- **Quem decide:** código.
- **Correção proposta:** prazo de reserva por tempo de mundo, independente de entidade.
- **Teste necessário:** GameTest com chunk descarregado e tarefa reservada.
- **Já registrado:** VC-BUG-0002

### CF-IA-20 — Colônia atendida, DORMANT e falso abandono

- **Sistemas:** `VillageFocus`, `VillageAdoption`, `ColonyAbandonment` × chunks
- **Fluxo:** `attended` exige jogador na caixa +48 por 1200 tiques (`VillageFocus.java:41,105`, `Colony.java` SETTLE); sem jogador no Overworld nada roda (`VillageDetectionHandler.java:323-325`); `updateLifecycles` só para atendidas e por `shouldTick` do chunk do centro (`VillageAdoption.java:216-240`); `peopleStillHome` usa `world.getEntity` (`:140`), nulo para quem está em chunk descarregado, e o limiar é 3 (`:131`); `dismissIfAbandoned` dispensa todos (`:126`). `judge` com candidatos de cama de chunks carregados (`ColonyAbandonment.java:127-142`).
- **Evidência:** [FATO] código; [HIPÓTESE] falso abandono com caixa de 144 blocos e simulação curta (VC-BUG-0010).
- **Impacto:** vila boa marcada ABANDONED, trabalhadores dispensados e reatribuídos.
- **Severidade proposta:** S3
- **Como reproduzir:** jogador na borda, 3 trabalhadores no lado descarregado.
- **Invariante violado:** abandono só com evidência completa.
- **Quem decide:** código.
- **Correção proposta:** só julgar abandono com todos os chunks da caixa carregados, ou contar `Worker` registrado.
- **Teste necessário:** GameTest com chunks parciais.
- **Já registrado:** VC-BUG-0010

### CF-IA-21 — O que roda e o que para quando o jogador se afasta

- **Sistemas:** `VillageFocus.isWorking` × Brain Vanilla × `PenEscape.isWorking`
- **Fluxo:** tiques de ofício e resgate só rodam com jogador no Overworld (`VillageDetectionHandler.java:323-325`) e colônia atendida (`StrandedEscape.java:133-135`, `WaterRescue.java:51-53`, `PenEscape.java:153-157`). `GoToWorkTargetTask` não olha foco (`GoToWorkTargetTask.java:55-61`): o Brain segue andando ao alvo enquanto a entidade tiquear. Há duas cópias do predicado: `VillageFocus.isWorking` usa `canWork()` (`VillageFocus.java:~145-160`) e `PenEscape.isWorking` usa `isActive() && isAttended` (`PenEscape.java:153-157`); sem jogador (GameTest) ambas liberam. `SimulatedObserver` só liga em ambiente de desenvolvimento (`SimulatedObserver.java:28-30`).
- **Evidência:** [FATO]. `SimulatedObserver` é [FALSO POSITIVO] para produção. A divergência é só ABANDONED (uma bloqueia, a outra não bloqueia por estado).
- **Impacto:** aldeão anda ao alvo sem que o ofício o reavalie; em colônia ABANDONED o resgate do curral ainda roda.
- **Severidade proposta:** S4
- **Como reproduzir:** colônia ABANDONED com aldeão em curral.
- **Invariante violado:** um só predicado de "colônia trabalha".
- **Quem decide:** código.
- **Correção proposta:** unificar em `VillageFocus` (o comentário diz que a cópia é por ciclo ArchUnit).
- **Teste necessário:** GameTest da colônia ABANDONED.
- **Já registrado:** novo

### CF-IA-22 — Obra com lote em chunk descarregado

- **Sistemas:** `BuilderWork` × chunk
- **Fluxo:** o construtor só age depois de existir e estar no expediente (`BuilderWork.java:261-270`) e põe de dentro da zona (`:285-290`); o construtor precisa estar perto, logo o chunk do lote está carregado.
- **Evidência:** [FALSO POSITIVO] para a colocação de blocos; o que sobra é CF-IA-19 (obra parada com construtor descarregado). Leitura de lote em chunk frio pelo planejador pertence ao grupo de Construção.
- **Impacto:** nenhum além de CF-IA-19.
- **Severidade proposta:** S4
- **Como reproduzir:** n/a
- **Invariante violado:** n/a
- **Quem decide:** n/a
- **Correção proposta:** n/a
- **Teste necessário:** n/a
- **Já registrado:** novo (descartado)

## Extras

### CF-IA-23 — Tarefas incompatíveis no mesmo aldeão e destino reescrito por muitos

- **Sistemas:** `IdleRoutine`, `StrayBlocks`, `BuildingUpkeep`, `EveningGathering`, `HomeLeash`, `WaterRescue`, `ClimbOut`, `GoToWorkTargetTask`
- **Estado compartilhado:** `WALK_TARGET`.
- **Fluxo:** escritores: ver tabela de `ia-brain.md` §6. `IdleRoutine` e o que ele chama (`StrayBlocks.tend`) só rodam com `IdleWorkers.isFree` e sem `WALK_TARGET` (`IdleRoutine.java:86-91`, `IdleWorkers.java:24-37`); `BuildingUpkeep` se retira quando o aldeão ganha tarefa (`BuildingUpkeep.java:106-109`) [FALSO POSITIVO]. Sem exclusão: `HomeLeash`, `StrayBlocks` só protegido pelo chamador, `EveningGathering` (herding/ronda, CF-IA-16), `ClimbOut`, `WaterRescue`. [NÃO VERIFICADO] que `Brain.hasMemoryModule` seja "valor presente" (usado como tal em `IdleRoutine.java:90`).
- **Evidência:** [FATO] lista; [HIPÓTESE] oscilação.
- **Impacto:** recálculo de caminho; cancelamentos em sequência (`dropAll` seguido de reatribuição).
- **Severidade proposta:** S3
- **Como reproduzir:** contar mudanças de `WALK_TARGET` por aldeão em 5 min com `VillagerTimeline`.
- **Invariante violado:** um escritor por aldeão.
- **Quem decide:** código.
- **Correção proposta:** um `WalkClaim` único (dono + prioridade) em vez de memória livre.
- **Teste necessário:** unitário do `WalkClaim`.
- **Já registrado:** VC-CONFLICT-0010 (parte)

## Máquina de estados do trabalhador com resgates

Estados medidos em `WorkTime.classify` (`WorkTime.java:197-231`): WORK, WALK, WAIT, BLOCKED, IDLE, STRANDED; mais OFF fora do expediente (`:113-126`).

| De | Para | Quem dispara | arquivo:linha |
|---|---|---|---|
| trabalhando | andando | alvo fora do alcance; `GoToWorkTargetTask.aim` | `GoToWorkTargetTask.java:111-128` |
| andando | esperando | sem destino e sem movimento | `WorkTime.java:230` |
| andando | bloqueado | destino, parado 3 amostras | `WorkTime.java:226-227` |
| andando/bloqueado | encalhado | `WorkStall` 300 tiques, 2ª vez a até 2 blocos | `WorkStall.java:103-108`, `StrandedWorkers.java:103-130` |
| trabalhando | encalhado | mineiro abaixo do caminho | `MinerSteps.java:380` |
| qualquer | em fuga de curral | `PenEscape.check` (exceto quem está em `HERDS`) | `PenEscape.java:182-246` |
| em fuga de curral | encalhado (com ou sem tarefa) | `strandKeepingWork`/`strandNow` | `PenEscape.java:241-245` |
| em fuga de curral | livre | `isOut`, `finish` | `PenEscape.java:279-291,445-457` |
| encalhado | em resgate (subida) | `ClimbOut.pass`, modos STAIRS, TUNNEL, OUTWARD | `StrandedEscape.java:189`, `ClimbOut.java:179-215` |
| em resgate | voltando da mina | `MineReturn.pass` primeiro | `ClimbOut.java:~188` |
| em resgate | no telhado: descida | `RoofDescent.check` | `StrandedEscape.java:151` |
| em resgate | indo para a cama (teleporte) | 5 tentativas, noite sem caminho, desistência | `BedTeleport.java` (`tooManyAttempts`, `land`), `NightHome.java:136`, `ClimbOutward.java:99` |
| encalhado | livre | `isOut` e `mayLeaveAt`, ou `climbGaveUp` | `StrandedEscape.java:156-176` |
| livre | trabalhando | próximo ciclo reatribui | `StrandedWorkers.release` `:295-317` |
| qualquer | na água: margem, depois gelo | `WaterRescue` 200 + 200 tiques (sem estado STRANDED) | `WaterRescue.java:59-100` |
| qualquer longe da cama | indo para a cama | `HomeLeash` a cada 200 tiques | `HomeLeash.java:100-107` |
| com tarefa | ocioso | `IdleWatch`/`TaskProgressWatch` 300 s | `IdleWatch.java:49-55`, `TaskProgressWatch.java:60-75` |
| qualquer | fora do expediente | tique 10000, PANIC, HIDE | `WorkHours.java:57-62` |
| fora do expediente | reunião | 10000–11000 | `EveningGathering.java:57-59` |
| noite | indo para a cama | `NightHome` | `NightHome.java:75-136` |

**Sem saída ou que oscilam:**
1. Pastor em `JUMP_OUT` sem travessia: sem prazo, `PenEscape` o ignora, timers só soltam a tarefa (CF-IA-14). Sem saída.
2. `HomeLeash` e `GoToWorkTargetTask`: o alvo antigo volta ou a cama é apagada (CF-IA-09). Oscila.
3. `WaterRescue` e Brain: navegação disputada sem `WalkOverride` (CF-IA-10). Oscila.
4. Encalhado com tarefa mantida (`strandKeepingWork`) e `ClimbOut.tick` zerando `WALK_TARGET` a cada tique contra a task (CF-IA-13). Oscila.
5. Teleporte à cama, tarefa reatribuída, volta ao mesmo buraco (CF-IA-12). Laço longo, freado só por `PINNED`, `HomeMove` e `RESTING`.
6. Coleta de pastor após o tique 10000 sem `GoToWorkTargetTask` (CF-IA-16). Parada até o dia seguinte.
7. Aldeão congelado em chunk sem tique sai de `WorkStall` mas não de `IdleWatch`/`TaskProgressWatch` (CF-IA-06): tarefa perdida sem causa.

## Tabela-resumo

| ID | Sistemas | Status | Severidade | Já registrado |
|---|---|---|---|---|
| CF-IA-01 | VanillaProfessionGuard × leitores de JOB_SITE | hipótese (efeito) | S4 | novo |
| CF-IA-02 | Guarda de ofício × trades | fato/não verificado | S3 | novo |
| CF-IA-03 | Brain Vanilla (procriação) × GoToWork | hipótese | S3 | novo |
| CF-IA-04 | Pânico × ClimbOut/HomeLeash | fato (ausência), hipótese (efeito) | S3 | novo |
| CF-IA-05 | POIs do mod × job site | falso positivo | S4 | novo |
| CF-IA-06 | WorkStall × WorkRescue × IdleWatch × TaskProgressWatch | fato | S3 | novo |
| CF-IA-07 | WorkStall × cortar árvore | falso positivo (resíduo hipótese) | S4 | novo |
| CF-IA-08 | Resgate × obra/mina | hipótese | S3 | novo |
| CF-IA-09 | HomeLeash × GoToWork | fato | S3 | VC-CONFLICT-0002 |
| CF-IA-10 | WaterRescue × GoToWork | fato/hipótese | S3 | VC-CONFLICT-0010 |
| CF-IA-11 | Regra 372 × teletransportes | fato | S4 | VC-CONFLICT-0009 |
| CF-IA-12 | Laço de teleporte | hipótese | S3 | novo |
| CF-IA-13 | ClimbOut × GoToWork | hipótese | S3 | novo |
| CF-IA-14 | Pastor JUMP_OUT sem prazo e sem socorro | fato | S2 | VC-BUG-0009 |
| CF-IA-15 | Timers 300 s × coleta/ronda | fato/hipótese | S3 | novo |
| CF-IA-16 | Coleta × fim do expediente × reunião | fato/hipótese | S3 | novo |
| CF-IA-17 | PenEscape × pastor no curral | fato/hipótese | S3 | novo |
| CF-IA-18 | Portão global × animal | fato/hipótese | S3 | VC-TEST-0001 |
| CF-IA-19 | Tarefa × chunk descarregado | fato | S2 | VC-BUG-0002 |
| CF-IA-20 | DORMANT/falso abandono | fato/hipótese | S3 | VC-BUG-0010 |
| CF-IA-21 | Foco do jogador × Brain, dois `isWorking` | fato | S4 | novo |
| CF-IA-22 | Obra × chunk descarregado | falso positivo | S4 | novo |
| CF-IA-23 | Muitos escritores de WALK_TARGET | fato/hipótese | S3 | VC-CONFLICT-0010 |
