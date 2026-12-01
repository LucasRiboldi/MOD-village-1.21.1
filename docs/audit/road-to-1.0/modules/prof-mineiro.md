# Ficha — Profissão Mineiro

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Pacotes: `fabric/work` (corpo), `fabric/integration` (boca, pátio, piso, portão), `core/construction/{model,service}` (`Mine`, `MineShaft`, `MineArm`, `MineRegistry`), `data/save/MineSave`.
Classes principais (de ~60 `Mine*`/`Miner*`): `MinerWork`, `MinerSteps`, `MinerHands`, `MinerDetours`, `MineDigging`, `MineCuts`, `MineClaims`, `MineLease`, `MineDigLimit`, `MineReturn`, `MineRestart`, `MineTrouble`, `MineSideWork`, `DesertQuarry`, `SandGathering`, `MineYard`, `MineGate`, `MineFloor`, `MineMouths`, `MineHomePlans`, `MinerHaul`.
[FATO] 9 arquivos de `fabric/work` e 3 de `fabric/integration` com prefixo `Mine`/`Miner` somam mais de 25 classes; classe maior: `MinerHands` 498 linhas, `MinerWork` 494, `MinerSteps` 485 (limite do projeto: 500).

## 2. Objetivo e responsabilidade
Tira pedra (e carvão, minério, areia) do mundo e guarda no baú dele. Abre uma mina por colônia a partir de um arco, desce em escada, abre salão e braços, e segue veios.
Produz: itens para o baú do mineiro (`MinerHaul.deposit`, `fabric/work/MinerHaul.java:80`) e a própria mina (escada, salão, ramais, luz, arco, pátio).
Não é dele: calçar e nivelar o chão da vila (Zelador, Regra 330/364), construir a casa dele (construtor; `MineHomePlans` só diz que falta casa), fundir (fundidor).

## 3. Arquitetura interna
```mermaid
flowchart TD
  CY[ColonyCycleRunner:399 -> MinerWork.run] -->|Job por tarefa COLLECT_STONE| J[JOBS]
  TK[VillageDetectionHandler:363 -> MinerWork.tick] --> ST[MinerSteps.step]
  ST -->|sem alvo| SN[startNextStone -> MineDigging.nextTarget]
  SN --> MC[MineCuts / MineVein / MineSideWork / DesertQuarry / SandGathering]
  ST -->|chegou| MH[MinerHands.mine -> MinerHaul.deposit]
  ST -->|preso| DT[MinerDetours / MineStepDown / giveUp]
  DT --> MR[MineReturn / MineRestart / MineTrouble]
```
[FATO] Despacho por ciclo (`run`), trabalho por tique (`tick`): `MinerWork.java:253`, `:306`. O estado dos trabalhos é um mapa estático `JOBS` (`MinerWork.java:~150`, `LinkedHashMap`), limpo por `clearAll` (`:~490`, registrado em `ServerMemory`).
[FATO] A mina é de colônia (uma), com `ARMS` frentes (ramais) reservadas por mineiro em `MineClaims`.

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `MinerWork.run` (`MinerWork.java:253`) | ciclo `ColonyCycleRunner:399` | cria `Job` para cada tarefa `COLLECT_STONE` reservada ou em execução; registra ócio | `JOBS`, `IdleLog` |
| `MinerWork.tick` (`:306`) | `VillageDetectionHandler:363` | 1 passo por mineiro; 1 busca de alvo por tique no servidor (`SEARCHES_PER_TICK`, `:112`), em rodízio | solta `Job` de tarefa fechada e a reserva do ramal (`:322-330`) |
| `MinerSteps.step` (`MinerSteps.java:64`) | `tick` | máquina de passos (seção 5) | anda, cava |
| `MinerSteps.startNextStone` (`:400`) | `step` | pede alvo, julga, define posição de trabalho | `MineClaims`, `MineMarks` |
| `MineDigging.nextTarget` (`MineDigging.java:130`) | `startNextStone` | reserva ramal, avança nível, expande, cai em trabalho lateral | muda `Mine`; pode abrir mina |
| `MineCuts.nextCut` (`MineCuts.java:45`) | `nextTarget` | até 64 posições por busca (`CUTS_PER_SEARCH`, `MineDigging.java:44`) | `arm.finish()` no fim do ramal |
| `MinerHands.mine` (`MinerHands.java:59`) | `step` | quebra a pedra no tempo do bloco; solta o que segura fluido ou solto acima | remove bloco, sela fluido, põe chão (`:161`, `:167`) |
| `MinerHands.giveUp` (`:433`) | `stuck` | devolve a tarefa à fila, marca a pedra, `WorkerStrikes.gaveUp` | `task.release`, `MineRestart.afterGiveUp` |
| `MinerDetours.tryDetour` (`MinerDetours.java:60`) | `stuck` | desvio cavando e pondo pedregulho; 2 por pedra | muda terreno na montanha |
| `MineReturn.pass` (`MineReturn.java:181`) | encalhado (`StrandedEscape`) | volta pelo rastro da boca | cava/põe bloco só para reencontrar o rastro |
| `MineRestart.restart` (`MineRestart.java:88`) | `afterGiveUp` | refaz a mina na primeira boca depois de 2 desistências em 12.000 tiques (`:36-42`) | apaga e reabre `Mine` |

## 5. Estados
Ciclo de trabalho do mineiro (por `Job`; `Job` em `MinerWork.java:165`):
```mermaid
stateDiagram-v2
  [*] --> SemAlvo: Job criado (MinerWork.run:253)
  SemAlvo --> Buscando: tick, rodizio 1 por tique (MinerWork.java:354)
  Buscando --> SemAlvo: nenhuma pedra em 64 posicoes (MineDigging.java:254)
  Buscando --> Caminhando: alvo e posicao de trabalho (MinerSteps.java:438-483)
  Buscando --> LadoOuPedreira: sem ramal livre (MineDigging.java:243)
  Caminhando --> Cavando: no alcance (MinerSteps.java:135, :245)
  Caminhando --> Desvio: guarda parado/sem aproximar/andou demais (MinerSteps.java:259-284)
  Desvio --> Caminhando: MinerDetours.tryDetour (MinerSteps.java:358)
  Desvio --> DesistiuTarefa: sem desvio (MinerHands.giveUp:433)
  Cavando --> Assentando: bloco saiu, espera cair areia (MinerHands.java:230)
  Assentando --> SemAlvo: MineSettling.waits acaba (MinerSteps.java:96-112)
  Cavando --> SemAlvo: fluido ou solto acima, recusa (MinerHands.java:70-93)
  Cavando --> TaskConcluida: toward >= amount (MinerHands.java:192, finishTask:260)
  Cavando --> BauCheio: chestIsFull (MinerHands.java:212, waitForStorage:285)
  DesistiuTarefa --> Encalhado: abaixo do caminho (MinerSteps.java:379)
  Encalhado --> Retorno: MineReturn.pass (MineReturn.java:181)
  TaskConcluida --> [*]
  BauCheio --> [*]
```
Persistido: `Mine` (boca, descida, fronteira, ramais) via `MineSave`/`MineRegistry`; `Job`, reservas (`MineClaims`), marcas (`MineMarks`), rastro (`MineReturn.TRAILS`) são memória (limpos por `ServerMemory`), com `MineReturn.snapshot/restore` (`:394`, `:407`) para o rastro.
[INFERÊNCIA] O dia do mineiro: dorme fora do expediente (`WorkHours`, `VillageFocus.isWorking` em `MinerWork.java:~318`); no expediente cumpre tarefas do pedido (pedregulho, carvão, minério, areia). A tarefa conclui sozinha ao atingir a quantidade pedida (`MinerHands.java:192`), então "produz" por pedido, não por tempo.
Para quando: quantidade pedida, baú cheio (`:212`), fim do expediente, ou desistência.

## 6. Entradas e saídas
Lê: tarefa `COLLECT_STONE` (`MinerWork.java:260`), `Mine` (`MINES`), `STORAGES` do aldeão, blocos do mundo, `BlockProtection` (`MineCuts.java:105-107`), ledger do relógio.
Escreve: blocos (pedra tirada, `removeBlock` `MinerHands.java:132`; chão `MineFloor.patch` `:167`; selagem `MineFlooding.seal` `:161`; arco `MineGate.raise` via `MineMouth.java:189`; pátio `MineYard.layOnce` `MineFurnishing.java:88`; luz `MineLighting`), itens no baú (`MinerHaul`), save da mina.

## 7. Dependências
De: tarefas, `core/construction` (`Mine`), `BlockProtection`, `WorkTargets`, `DetourPlanner`/`DetourWalker`, `StrandedWorkers`, `ChestDepositor`/`PublicChests`.
Dependem dele: obra (pedregulho), fundidor (minério, areia, carvão), `MineHomePlans` (casa do mineiro), grafo de ruas (nó sob o arco, Regra 302).

## 8. Regras
| Regra | Título curto | Citada em |
|---|---|---|
| 29, 53 | descer em escada; boca só na borda da caixa | `MinerWork.java:56-60`; `MineDigging.java:288-292` |
| 70 | forma do caminho (corredor) | não citada nas classes `Mine*` (só `Corridor`/`WorkPath`) [NÃO VERIFICADO no corredor] |
| 71 | mineiro não constrói fora da montanha | `MineStepDown.java:38` |
| 119, 137 | mina em caracol; escada recomeça do topo | `MineRestart.java:107`, `MinerHands.java:~124` |
| 193 | quem espera ramal alarga o nível | `MineSideWork.java:22` |
| 236 | pedreira de superfície no deserto | `DesertQuarry.java:23` |
| 260, 266, 211 | casa do mineiro | `MinerHomeFoundation.java:30`, `MineHomePlans.java:17-37` |
| 293, 302 | pátio de pedra e nó sob o arco | `MineYard.java:16-20` |
| 336 | descida cavada | `MineStepDown.java:33` |
| 348 | uma descida por arco (2 níveis) | `MineDigLimit.java:17-20`, `MineDigging.java:143-144` |
| 353 | tochas da colônia na mina | `MineLighting` [NÃO VERIFICADO linha] |
| 356/359 | boca aberta e arco | `MineMouths.java:17`, `MineStairClearing.java:24` |

## 9. Testes
Unitários: `MineClaimsTest`, `MineMarksTest`, `MineLeaseTest`, `MineDigLimitTest`, `MinerLegTest`, `MinerReachTest`, `MineReturnTest`, `MineShaftTest`, `MineRegistryTest`, `MineSaveTest`, `MineHomePlansTest` (23 linhas).
GameTests: `MinerGameTest` (6.014 linhas), `MineStepDownGameTest`, `MineReturnGameTest`, `MineDescentLeaseGameTest`, `MineYardGameTest`, `MineFloorGameTest`, `MineLeaseGameTest`, `MinerOverflowGameTest`.
Não coberto [INFERÊNCIA]: ciclo completo de um dia com expediente real; `MineSideWork` só como GameTest indireto (não há `MineSideWork*Test`); `MineRestart` sem teste nomeado.

## 10. Riscos, problemas e conflitos
1. **Escrita de terreno pelo mineiro (arco, pátio disco r=6 que corta árvore, chão `MineFloor`, desvio com pedregulho) × Regra 364 "só o Zelador e a obra nova"** — já é `VC-CONFLICT-0003` [FATO] (`MineFurnishing.java:88`, `MinerHands.java:167`, `MinerDetours.java:60`). A decisão D está com o autor.
2. **Violação da regra temporária de 02-11 (nenhuma profissão executa atividade de outra): NÃO encontrada em atividade de outro ofício.** [FATO] O mineiro só cava, junta pedra/areia e carrega para o baú dele. Pontos de fronteira: pôr arco/pátio/luz (é obra de construtor/Zelador, mas feito "pela mina", Regra 256/293/353 [FATO nas Regras]) e **pedreira de areia no deserto** (`DesertQuarry`, `MineDigging.java:243-244`), que é coleta de superfície, mas em nome do mineiro (Regra 236, exceção declarada à 53).
3. **Orçamento de busca global de 1 por tique** (`MinerWork.java:112`): com N mineiros em N colônias, quem tem alvo anda, quem não tem disputa 1 busca [INFERÊNCIA]; rodízio mitiga (`:354`).
4. **`MinerSteps.java` 485 e `MinerHands.java` 498 linhas, `MinerWork.java` 494**: a 6 linhas do limite de 500 [FATO]; qualquer acréscimo quebra `FileSizeRuleTest`.
5. **Comentário velho**: `MineLease.java:21` e `MinerWork.java:~118` falam em 2.400 tiques; a constante é `WorkRescue.LIMIT = 1_200` (`core/coordination/WorkRescue.java:23`) [FATO] — dívida de comentário, Regra 0.5.
6. **`MineRestart.restart` apaga a `Mine` e reabre** (`MineRestart.java:100-102`): se o save cair entre os dois passos [HIPÓTESE] a mina pode sumir; não há `try`/atomicidade lida. S3, [NÃO VERIFICADO].
7. **`MineSave` descarta a mina se a forma (`SHAPE_`) mudar** — `VC-SAVE-0001`.
8. Mineiro é **isento das 3 desistências** que dispensam o ofício (`03-ARCHITECTURE-MAP.md §6`), logo pode ficar para sempre na tarefa e depende de `MineRestart` e do encalhe para sair [INFERÊNCIA].
9. Ócio: `reportIdle` registra `NO_WORKER` ou `NO_TASK` (`MinerWork.java:292-300`); no nível sem ramal livre cai em `MineSideWork` (6 anéis, `:30`) e só então em `DesertQuarry`; fora disso espera ("every open branch is taken", `MineDigging.java:232-238`) [FATO].
10. Encalhe: guardas `WorkStall.LIMIT=300` (`WorkStall.java:58`), `MineLease` (`:71`, `:123`), `STALL_LIMIT=1200`; encalhado abaixo do caminho vai a `StrandedWorkers.strandBelow` (`MinerSteps.java:379-382`) e `MineReturn` (retentativa a cada 30 passagens, `MineReturn.java:77`).

## 11. Limitações desta ficha
Não li o corpo de `MineVein`, `MineMarks`, `MineEntrance` (467 l.), `MineBranches`, `MineStepDown` além do cabeçalho, `MinerLeg`, `MineLighting`, `MineSettling`. Não confirmei Regra 70 (corredor) no código do mineiro. Não rodei testes nem o jogo.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `python scripts/time_ledger.py` num playtest: mineiro com ocioso+bloqueado+encalhado ≤ 15% (Regra 51).
2. `./gradlew test` sem `FileSizeRuleTest` falhando com `MinerSteps`, `MinerHands`, `MinerWork` ≤ 500 linhas.
3. GameTest `MineReturnGameTest` e `MineStepDownGameTest` verdes na Sentinela (`scripts/test_lab.py`).
4. Linha `VC_BLOCKS`/`VC_PLAYER_UNDO` sem bloco do mineiro fora da montanha e da boca, conforme Regras 71 e 364 (decisão do autor sobre `VC-CONFLICT-0003`).
5. Salvar e recarregar o mundo mantém a mina (`MineSaveTest` e uma checagem em jogo).
