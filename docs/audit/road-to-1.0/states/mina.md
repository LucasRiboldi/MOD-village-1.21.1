# Máquina de estados — Mina (Mine, mineiro, descida cavada)

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura; nada foi executado.
Etiquetas: [FATO] visto no código com arquivo:linha; [HIPÓTESE] plausível, não provada; [NÃO VERIFICADO] ponto que não consegui fechar.

Escopo: `Mine`/`MineRegistry` (`core/construction`), `MineSave` (`data/save`), `MineDigging`, `MineTrouble`, `MineRestart`, `MineDigLimit`, `MineLease`, `MineClaims`, `MineBottomRetry` e o corpo do mineiro (`MinerWork`, `MinerSteps`, `MinerHands`, `MinerDetours`, `MineStepDown`) em `fabric/work`.

## 1. Máquina da mina (por colônia)

```mermaid
stateDiagram-v2
  [*] --> SemMina
  SemMina --> NivelAberto: MineOpening.open via mineOf (boca nasce)
  SemMina --> RaspaExposta: boca nao pode nascer (exposedStoneFallback)
  NivelAberto --> Escavando: claimArm devolve ramal
  NivelAberto --> TrabalhoLateral: sem ramal livre, WAITING (MineSideWork, DesertQuarry)
  Escavando --> NivelAberto: ramal sem pedra em 64 posicoes (release)
  NivelAberto --> NivelNovo: todos os ramais abertos prontos (DEEPENED)
  NivelNovo --> NivelAberto: restartArmsOn zera cursores
  NivelAberto --> EscadaFechada: ramal 0 fechou antes do salao (BLOCKED)
  EscadaFechada --> NivelAberto: topo, retryTheStair com pausa de 600 tiques
  EscadaFechada --> NivelAberto: abaixo do topo, reroute (gira helice ate 16)
  NivelAberto --> VoltasSemPicareta: 3 voltas sem bloco e nenhum digger
  VoltasSemPicareta --> NivelAberto: reroute ou retryTheStair
  VoltasSemPicareta --> BocaCulpada: helicesTried maior ou igual a 16
  BocaCulpada --> NivelAberto: boca nova, removeOfColony + open
  BocaCulpada --> BocaCulpada: sem boca nova ou nao alcancavel a pe (return sem efeito)
  NivelAberto --> Fundo: mayDeepen falso (EXHAUSTED)
  EscadaFechada --> Fundo: BLOCKED com boca sem esperanca
  Fundo --> Rampa: climbOutAtBottom
  Fundo --> NivelAberto: abandonAtBottom abre boca oposta ou acesso por agua
  Fundo --> Fundo: expand falso, climb falso, abandon falso (defer 600 tiques)
  NivelAberto --> Recomeco: 2 desistencias em 12000 tiques, 8 blocos acima da entrada
  Recomeco --> NivelAberto: MineRestart.restart mesma boca, outro rumo
```

### Tabela de transições (mina)

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| SemMina | mineiro pede alvo e `MINES.of` vazio | NivelAberto | `MineOpening.open` acha boca | cria `Mine`, `MineFurnishing` | `fabric/work/MineDigging.java:419-435`; `fabric/work/MineOpening.java:31` | sim (`MineSave.write`, `data/save/MineSave.java:141-146`) |
| SemMina | boca não nasce | RaspaExposta | `MINES.of` vazio | pedra exposta em volta da vila | `MineDigging.java:133-138,293-301` | não |
| NivelAberto | `claimArm` acha ramal | Escavando | `index < usable`, ramal não pronto, não reservado | grava reserva em `DIGGERS` | `fabric/work/MineClaims.java:178-220`; `MineDigging.java:153-154` | reserva sim (`MineClaims.save`, `MineClaims.java:98-114`); fronteira sim (`cuts`) |
| Escavando | 64 posições sem pedra | NivelAberto | `found` vazio | `MineClaims.release`, `IdleLog` | `MineDigging.java:254-279` | não |
| NivelAberto | nenhum ramal aceita picareta, `advance` = WAITING, há diggers | TrabalhoLateral | `diggersIn > 0` | `MineSideWork`, depois `DesertQuarry` | `MineDigging.java:232-244` | não |
| NivelAberto | todos os ramais abertos prontos | NivelNovo | `everyOpenArmIsDone`, `arm0.cut >= SHARED_BLOCKS`, `mayDeepen` | `restartArmsOn(shaft.deepened())`, diário `mine_level` | `core/construction/model/Mine.java:299-311,321-331,337-353`; `MineDigging.java:159-170` | cursores sim (`cuts`); `helicesTried` não |
| NivelAberto | ramal 0 fechou antes do salão (BLOCKED), nível do topo | NivelAberto | `top` (menos de 2 níveis, `MineDigLimit.ONE_DESCENT_LEVELS`) | `retryTheStair` só se `MineBottomRetry.isDue` | `MineDigging.java:172-177`; `fabric/work/MineTrouble.java:303-313`; `fabric/work/MineBottomRetry.java:21,32-38` | não |
| NivelAberto | BLOCKED abaixo do topo, boca ainda tem esperança | NivelAberto | `!mouthIsHopeless` | `Mine.reroute`: `helicesTried++`, ramais recomeçam | `MineDigging.java:179-184`; `MineTrouble.java:286-296`; `Mine.java:437-442` | não |
| NivelAberto | 3 voltas sem bloco (`turnedWithoutAPickaxe`) e `diggersIn == 0` | VoltasSemPicareta | só quando a volta fechou sem digger | topo: `retryTheStair`; abaixo: `rerouteOrBlameTheMouth` | `MineDigging.java:214-230`; `Mine.java:403-405` | não (`turnsWithoutAPickaxe` fora do save) |
| VoltasSemPicareta | `MineRecovery.recover` = REROUTE | NivelAberto | contagem >= 3 e hélices < 16 | `Mine.reroute` | `core/construction/service/MineRecovery.java:50-56`; `MineTrouble.java:181-206` | não |
| VoltasSemPicareta | EXHAUST_MOUTH e há boca nova alcançável a pé | NivelAberto | `mayOpenNewMouth` ou `expand`; `MineEdge`/`MineSite` acha boca; `walkableFromTheVillage` | `MINES.removeOfColony`, `MineBranches.clear`, `MINES.open` | `MineTrouble.java:209-259`; `MineBranches.java:79-83` | mina nova sim; reserva `MineClaims` não é limpa |
| VoltasSemPicareta | EXHAUST_MOUTH sem boca ou boca não alcançável | BocaCulpada (laço) | `mouth.isEmpty()` ou `!walkable` | só `LOGGER.warn`/`info`; `turnsWithoutAPickaxe` fica >= 3 | `MineTrouble.java:229-243` | não |
| NivelAberto | `mayDeepen` falso, ou BLOCKED com boca sem esperança | Fundo | `EXHAUSTED` ou `BLOCKED` e `mouthIsHopeless` | tenta `expand`, `climbOutAtBottom`, `abandonAtBottom` | `Mine.java:304-306`; `MineDigging.java:186-212` | não |
| Fundo | `climbOutAtBottom` | Rampa | não é rampa e `steps > 0` (teto 384) | `Mine.climbOut` | `MineTrouble.java:321-341,344` | forma da rampa sim (`ASCENT`, `MineSave`) |
| Fundo | `abandonAtBottom` acha boca oposta | NivelAberto | `mayOpenNewMouth`, boca alcançável a pé | `removeOfColony`, `open`, `MineBottomRetry.clear` | `MineTrouble.java:351-415`; `MineDigging.java:198-200` | sim |
| Fundo | tudo falha | Fundo | `MineBottomRetry.isDue` falso ou `abandon` falso | `defer(+600)`, `IdleLog.NO_TARGET`; retorna vazio, **sem trabalho lateral** | `MineDigging.java:186-212`; `MineBottomRetry.java:36-38` | não |
| NivelAberto | 2ª desistência em 12.000 tiques, mineiro 8 ou mais blocos acima da entrada | Recomeco | `STRIKES=2`, `WINDOW=12_000`, `ABOVE=8` | `restart`: apaga e reabre na mesma boca | `fabric/work/MineRestart.java:36-42,53-80,88-110`; chamada em `fabric/work/MinerHands.java:450` | mina nova sim; `STRUCK` não |
| Recomeco | `rememberedMouth` ausente ou fora da superfície | NivelAberto | `mouth.y - entry.y < ABOVE` ou `!atTheSurface` | log e `return false`, mina fica | `MineRestart.java:90-98` | não |
| qualquer | gravar o mundo | disco | `knownColonies` contém a colônia | grava `entry`, `cuts`, `shape`, `arch`, descida, galeria, ascent, landings | `data/save/MineSave.java:141-146` | sim |
| qualquer | ler o mundo | NivelAberto ou descartada | colônia desconhecida, lado inválido, corte negativo: descarta; `SHAPE != 9`: cursores voltam ao primeiro degrau | `Mine.restore`; `archIsUp` se gravado | `MineSave.java:124,172-233` | — |

## 2. Máquina do trabalho do mineiro (por Job)

```mermaid
stateDiagram-v2
  [*] --> SemAlvo: Job criado por tarefa COLLECT_STONE
  SemAlvo --> Buscando: tick, 1 busca por tique no servidor
  Buscando --> SemAlvo: nenhum alvo
  Buscando --> Caminhando: alvo e posicao de trabalho
  Caminhando --> Cavando: no alcance
  Caminhando --> Preso: stall 300, lease, descent ou STALL_LIMIT
  Preso --> Desvio: tryDetour (2 por pedra)
  Desvio --> Caminhando: desvio concluido
  Preso --> DescidaCavada: digTheWayDown, alvo inalcancavel a pe
  DescidaCavada --> Caminhando: DONE
  DescidaCavada --> Desistiu: FAILED
  Preso --> Desistiu: sem desvio, MinerHands.giveUp
  Desistiu --> SemAlvo: tarefa devolvida, pedra marcada, MineMarks.refuse
  Desistiu --> Encalhado: abaixo do caminho (strandBelow)
  Cavando --> Assentando: bloco saiu, espera cair areia
  Assentando --> SemAlvo
  Cavando --> BauCheio: chestIsFull
  Cavando --> Concluida: quantidade atingida
  Concluida --> [*]
  BauCheio --> [*]
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| (nenhum) | ciclo da colônia vê tarefa COLLECT_STONE | SemAlvo | tarefa RESERVED ou EXECUTING | `JOBS.computeIfAbsent` | `fabric/work/MinerWork.java:253-269` | não |
| SemAlvo | `tick` com orçamento | Buscando | `SEARCHES_PER_TICK = 1`, rodízio | `MinerSteps.step` | `MinerWork.java:112,354-365` | não |
| Caminhando | guardas de tempo | Preso | `job.stall.stuck`, `lease.outOfTime`, `descent.outOfTimeOnDescent`, `stalled >= STALL_LIMIT` | `stuck` | `fabric/work/MinerSteps.java:259-295,357-358` | não |
| Preso | `MinerDetours.tryDetour` aceita | Desvio | máx. 2 por pedra | cava e põe pedregulho na montanha | `fabric/work/MinerDetours.java:60`; `MinerSteps.java:358-360` | não |
| Preso | `digTheWayDown` (alvo não se anda) | DescidaCavada | `MineStepDown.cannotWalkTo` e `start` devolve passo | `job.stepDown = descent`; zera `stall`, `lease`, `descent`, `stalled` a cada tique | `MinerDetours.java:191-207,228-238` | não |
| DescidaCavada | `tick` devolve DONE | Caminhando | `feet.y <= aim.y + 1` | diário `DUG_STAIRS` | `MinerDetours.java:244-253`; `fabric/work/MineStepDown.java:187-194,277` | não |
| DescidaCavada | `tick` devolve FAILED | Desistiu | sem lado, 100 tiques sem pisar, `BlockBreakTime.NEVER` | `MinerHands.giveUp` | `MineStepDown.java:162-171,197-199,358-360`; `MinerDetours.java:256` | não |
| Preso | sem desvio | Desistiu | — | `task.release`, `MineRestart.afterGiveUp`, `MineMarks.refuse`, `MineDescent.stoppedAt` | `fabric/work/MinerHands.java:433-470` | `MineMarks` não |
| Desistiu | abaixo do caminho | Encalhado | `target.y - villager.y >= CLIMB_OUT_BELOW` | `StrandedWorkers.strandBelow` | `MinerSteps.java:362-381` | não |
| Cavando | bloco sai, quantidade atingida | Concluida | `toward >= amount` | `finishTask` | `MinerHands.java:192,260` | não |
| Cavando | baú cheio | BauCheio | `chestIsFull` | `waitForStorage` | `MinerHands.java:212,285` | não |

## 3. Máquina da descida cavada (`MineStepDown`)

```mermaid
stateDiagram-v2
  [*] --> Planejando: begin (plan nao nulo)
  [*] --> Vazio: begin sem passo (Optional vazio)
  Planejando --> CavaCelula: alguma celula nao e ar
  CavaCelula --> Planejando: celula fica ar (removeBlock)
  CavaCelula --> Replaneja: mayOpen falso (step=null)
  Replaneja --> Planejando: plan acha lado
  Replaneja --> Falhou: plan nulo
  CavaCelula --> Falhou: required = NEVER
  Planejando --> PoePiso: celula vazia, piso falta
  PoePiso --> Planejando: pedregulho posto
  Planejando --> Andando: celulas e pisos prontos
  Andando --> Planejando: de pe no degrau novo, feet = next, step=null
  Andando --> Falhou: 100 tiques sem pisar
  Planejando --> Pronto: arrived (feet.y <= aim.y + 1)
```

Veredito `step` nulo (SpotBugs `MineStepDown.java:180-215,403`): ver seção 5, linha MS-1.

## 4. Riscos de progresso

| tipo | descrição | arquivo:linha | [FATO]/[HIPÓTESE] | ID do 08 |
|---|---|---|---|---|
| falso positivo | `step` nulo em `MineStepDown`: não há leitura depois da atribuição nula. As três atribuições `null` (`:191`, `:348`, e a de `begin` `:131-133`) são seguidas de `return` ou de saída por `Optional.empty`; `tick` reconstrói `step` em `:162-171` antes de ler; `floor()` só roda a partir de `tick` com `step` já verificado e lê `step.side()` antes de reatribuir (`:403-404`). | `fabric/work/MineStepDown.java:131-133,162-171,186-194,343-350,400-404` | [FATO] falso positivo | VC-BUG-0015 (descartar) |
| estado sem saída | Mina em `Fundo` com boca sem esperança e sem boca nova: `nextTarget` devolve vazio e **não cai em `MineSideWork` nem `DesertQuarry`** (o trabalho lateral só existe no ramo `WAITING`). O mineiro fica sem alvo, só com `IdleLog`, tentando a cada 600 tiques. | `fabric/work/MineDigging.java:186-212` contra `:232-244` | [FATO] no código; [HIPÓTESE] na frequência | novo |
| laço sem progresso | `rerouteOrBlameTheMouth` com EXHAUST_MOUTH e sem boca nova (ou não alcançável): retorna sem efeito, `turnsWithoutAPickaxe` continua >= 3, e a cada nova busca refaz `MineEdge`/`MineSite`/`ReachMap` e loga, sem `MineBottomRetry` aqui. | `fabric/work/MineTrouble.java:209-243`; `core/construction/service/MineRecovery.java:50-56` | [FATO] | novo |
| oscilação | `helicesTried` e `turnsWithoutAPickaxe` não entram no `MineSave`: depois de salvar e recarregar, a contagem de 16 hélices recomeça do zero, e a mina que já culpava a boca volta a girar a escada. | `data/save/MineSave.java:141-146` (nenhum campo) contra `core/construction/model/Mine.java:120,133,450-452` | [FATO] ausência no save; [HIPÓTESE] no efeito | VC-SAVE-0001 (parcial) |
| fome | Cada tentativa de `MineRestart` apaga a mina inteira e recomeça do primeiro degrau, sem teto de recomeços por dia: se a descida falha sempre no mesmo ponto, o ciclo "2 desistências, recomeça" se repete. | `fabric/work/MineRestart.java:36-42,53-80,100-102` | [HIPÓTESE] | novo |
| espera sem prazo | Durante `MineStepDown` os relógios `stall`, `lease`, `descent` e `stalled` são zerados a cada tique; só o limite de 100 tiques por degrau (`ticksOnStep`, também zerado em cada bloco cavado e piso posto) protege. O total é finito (a descida só vai para baixo, até `arrived`), mas um degrau cuja rocha se reabre (areia ou cascalho caindo na célula já cavada) só acaba quando a coluna acaba. | `fabric/work/MinerDetours.java:232-238`; `fabric/work/MineStepDown.java:197,394,417` | [HIPÓTESE] | novo |
| transição sem validação | `MineRestart.restart` apaga a mina (`removeOfColony`) e abre outra sem limpar `MineClaims` (`DIGGERS`) nem `MineMarks`; reservas de ramal ficam apontando para a mina antiga. | `fabric/work/MineRestart.java:100-105`; `fabric/work/MineClaims.java:75,247-259` | [HIPÓTESE] | VC-BUG-0013 (parcial: atomicidade) |
| transição sem validação | A perda de atomicidade de `restart` (apaga e abre em dois passos) não tem rede: `MINES.open` é `computeIfAbsent`, então não falha, mas se `furnishAndLight` lançar, a mina nova já existe sem arco. | `fabric/work/MineRestart.java:100-105`; `core/construction/service/MineRegistry.java:39-44` | [HIPÓTESE] | VC-BUG-0013 |
| inalcançável | `STOOD_ASIDE` guarda um só mineiro por colônia; `stepAside` de um segundo sobrescreve o primeiro. Quem foi sobrescrito não perde a vez. Efeito pequeno. | `fabric/work/MineClaims.java:92,198-206,267-271` | [FATO] no código; [HIPÓTESE] no efeito | novo (S4) |
| fusão | Colônia absorvida: `MineRegistry.absorb` move a mina, mas `MineClaims`, `MineMouths.KNOWN` e `STRUCK` não migram. | `core/construction/service/MineRegistry.java:77-88` | [FATO] | VC-CONFLICT-0013 |
| espera sem prazo | A guarda `STRUCK` é por colônia e zera quando o mineiro desistente está a menos de 8 blocos da entrada: um mineiro que desiste sempre perto do topo nunca dispara o recomeço. | `fabric/work/MineRestart.java:62-65` | [HIPÓTESE] | novo (S4) |
| fome | Orçamento global de 1 busca por tique para todas as colônias: N mineiros sem alvo disputam uma busca. O rodízio mitiga. | `fabric/work/MinerWork.java:112,354-365` | [HIPÓTESE] | fichas (prof-mineiro §10.3) |

## 5. Anotações de verificação

- MS-1 (SpotBugs): confirmado falso positivo. Evidência: `step` é lido em `tick` só depois de `:162-171`, e `dig` (`:343-350`) devolve `Status.DIGGING` logo após `step = null`; o próximo `tick` replaneja.
- Máquina da mina sem estado inalcançável aparente: todos os estados têm entrada e saída, exceto `Fundo` (sem saída garantida, ver risco acima) e `BocaCulpada` (laço).
- Não li o corpo de `MineVein`, `MineSideWork`, `MineEdge`, `MineSite`, `MineBranches.expand`: [NÃO VERIFICADO] se `expand` pode devolver `true` sem progresso.
