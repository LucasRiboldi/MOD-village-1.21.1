# Máquina de estados — Pedidos e reservas de material

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura; nada executado.
Etiquetas: [FATO] visto no código com arquivo:linha; [HIPÓTESE] plausível, não provada; [NÃO VERIFICADO] não fechei.

Escopo: `MaterialRequests`, `ConstructionSupplyDispatches` (`DISPATCHES_BEFORE_STOCKING = 2`), `BiomeConstructionSupply` (`ATTEMPTS_BEFORE_STOCKING = 4`), `CraftsmanRequest`, `ItemStock.openOrders`, `TaskProgressWatch`/`DemandRetries`/`DemandRetrySave`, `BuildReserve`, `ClayOnRequest`, `SupplyGapLedger`.

Verdade física: o saldo está nos baús do mundo (`ColonyChests.countIn`); todos os mapas abaixo são memória do servidor, limpos por `ServerMemory.register`. Só `DemandRetries` e `TREE_WAIT_ATTEMPTS` têm save.

## 1. Vigia do suprimento da obra (`ConstructionSupplyDispatches.Watch`, por obra e por item)

```mermaid
stateDiagram-v2
  [*] --> SemVigia
  SemVigia --> Contando: obra espera material, 1o ciclo (misses=1)
  Contando --> Contando: ciclo sem progresso, misses+1
  Contando --> SemVigia: canProvide verdadeiro (delivered)
  Contando --> Contando: progresso maior que o anterior (misses volta a 0)
  Contando --> FalhaDevida: misses maior ou igual a 2
  FalhaDevida --> SemVigia: stockForConstruction deposita (delivered)
  FalhaDevida --> FalhaDevida: baus cheios (deposito falha, repete todo ciclo)
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| SemVigia | `renewForCycle`, obra WAITING_RESOURCES ou com peça adiada WAITING_MATERIAL | Contando | só a obra aberta da colônia | `recordCycleDispatch` cria `Watch(1, tick, MIN_VALUE)` | `fabric/work/ConstructionSupplyDispatches.java:117-123,126-141,160-170,90-99` | não |
| Contando | algum baú tem o item, ou dá para fabricar | SemVigia | `ColonySupply.canProvide` para qualquer escolha | `delivered` remove a vigia | `ConstructionSupplyDispatches.java:152-156,76-84`; `fabric/integration/ColonySupply.java:135-141` | não |
| Contando | contagem do baú menos o restante da obra subiu | Contando (zerada) | `progress > previous.progress` | `Watch(0, now, progress)` | `ConstructionSupplyDispatches.java:158-166` | não |
| Contando | ciclo sem progresso | Contando | mesmo `cycleTick` não conta duas vezes | `misses+1` | `ConstructionSupplyDispatches.java:90-99,168-170` | não |
| Contando | `misses >= 2` | FalhaDevida | `DISPATCHES_BEFORE_STOCKING` | log "it appears in the builder's chest", rota e motivo (`NO_ROUTE`/`STALLED`/`NO_TASK`) | `ConstructionSupplyDispatches.java:172-182`; `fabric/integration/BiomeConstructionSupply.java:113` | não |
| FalhaDevida | `stockForConstruction` verdadeiro | SemVigia | baú do construtor tem lugar | **cria o item no baú** (`SupplyGapLedger.report`) | `ConstructionSupplyDispatches.java:184-186`; `BiomeConstructionSupply.java:212-217,330-355` | itens no mundo |
| FalhaDevida | todos os baús cheios | FalhaDevida | `deposit` devolve tudo | log por ciclo; a obra continua esperando | `BiomeConstructionSupply.java:341-349` | — |
| qualquer | `prioritizeForCycle` | tarefas de recurso da rota sobem a `CONSTRUCTION_MATERIAL` | só obra WAITING_RESOURCES | `task.reprioritize` | `ConstructionSupplyDispatches.java:103-107,211-222` | não |

## 2. Ordem de estoque do ofício (`ItemStock`, tarefa `CRAFT_*` com recurso nominal `DIRT`)

```mermaid
stateDiagram-v2
  [*] --> SemOrdem
  SemOrdem --> OrdemAberta: openOrders cria tarefa (familia livre, obra nao espera)
  OrdemAberta --> Fabricando: CraftingWork.step chama ItemStock.step
  Fabricando --> OrdemAberta: ColonySupply.stockToward fez 1 item
  Fabricando --> Cumprida: reserva atingida
  Fabricando --> Cancelada: obra entrou em WAITING_RESOURCES
  Fabricando --> Pulada: nao conseguiu fazer (SKIPPED 72000 tiques)
  Cumprida --> SemOrdem
  Cancelada --> SemOrdem
  Pulada --> SemOrdem
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| SemOrdem | `openOrders` no ciclo | OrdemAberta | família sem tarefa aberta, `!buildWaits`, há capaz do ofício, `next` acha item | `TASKS.create(... StockReserve.of(item))`, `ORDERS.put` | `fabric/work/ItemStock.java:116-145,198-226`; chamada em `fabric/event/ColonyCycleRunner.java:375` | não (tarefas e `ORDERS` só em memória) |
| OrdemAberta | obra espera material | Cancelada | `buildWaits` | `ORDERS.remove`, `CraftingWork.finish` | `ItemStock.java:104-108,161-166` | não |
| OrdemAberta | baú já tem a reserva | Cumprida | `countIn >= reserve` | `ORDERS.remove`, `finish` | `ItemStock.java:170-177` | não |
| OrdemAberta | `stockToward` falha | Pulada | `!made` | `SKIPPED.put(item, now)` por 72.000 tiques | `ItemStock.java:179-190,80` | não |
| OrdemAberta | `stockToward` fez | OrdemAberta | — | `job.crafted++`, **fabricação instantânea no baú** | `ItemStock.java:192-194` | itens no mundo |
| SemOrdem | tarefa fecha sem passar por `step` | SemOrdem | tarefa não aberta | `ORDERS.keySet().removeIf` | `ItemStock.java:119` | — |

`CraftsmanRequest` (pedido da obra à família): `askForWhatTheWorkIsWaitingOn` (obra WAITING_RESOURCES) e `askBeforeTheWorkWaits` (obra BUILDING) varrem `remainingMaterials` e chamam `askTheCraftsmanFor` (`fabric/work/CraftsmanRequest.java:73-91`); cria **uma** tarefa `CRAFT_*` com recurso nominal `COBBLESTONE` por família, e nenhuma se já há uma aberta daquela família (`:113-117`), se o baú já tem o restante (`:121-124`), se não há capaz (`:126-133`) ou se `canProvide` é falso (`:135-141`). A tarefa não carrega a peça pedida; quem escolhe é `CraftingSteps.produceForWork` (`fabric/work/CraftingWork.java:376-380`).

## 3. Vigia de progresso da tarefa e reintentos (`TaskProgressWatch`, `DemandRetries`)

```mermaid
stateDiagram-v2
  [*] --> Sem tarefa
  Sem tarefa --> Vigiando: aldeao com tarefa atribuida
  Vigiando --> Vigiando: progresso (progressed zera)
  Vigiando --> Liberada: LIMIT_SECONDS sem progresso
  Liberada --> Vigiando: dropAll, attempts do dia +1
  Liberada --> Abastecida: 2a falha do dia, tarefa nao e BUILD nem CONSTRUCTION_MATERIAL
  Abastecida --> Vigiando: item aparece no bau do aldeao
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| Vigiando | `LIMIT_SECONDS` sem `progressed` | Liberada | só a primeira tarefa do aldeão (`getFirst`) | `recordFailure(DemandKey, dia)`, `WorkerJobs.dropAll` | `fabric/work/TaskProgressWatch.java:49-75` | contagem sim (`DemandRetrySave`, `data/save/DemandRetrySave.java:42-56`) |
| Liberada | `attempts >= 2` | Abastecida | tarefa não é `BUILD` nem `CONSTRUCTION_MATERIAL`; baú do aldeão e item conhecidos | **cria o item** no baú dele (`WAITED_TOO_LONG`) | `TaskProgressWatch.java:66,95-112` | itens no mundo |
| qualquer | novo dia | contagem reinicia | `entry.day != day` | `new Entry(day, 1)` | `core/coordination/DemandRetries.java:18-29` | sim |
| qualquer | recarregar mundo | contagem volta | só entradas do dia corrente são salvas | `restore` | `TaskProgressWatch.java:87-93`; `DemandRetrySave.java:58-75` | sim |

## 4. Reservas e criações sem origem

| componente | regra | arquivo:linha |
|---|---|---|
| `BuildReserve.takenFromTheBuild` | uma peça de ofício não pode consumir o cru de que a obra aberta precisa: recusa se o baú, descontado o ingrediente, ficar abaixo da necessidade | `fabric/work/BuildReserve.java:39-62` |
| `ClayOnRequest.stockIfMissing` | só `forBuild`: deposita até 16 de argila, areia ou cacto quando falta; teto de 64 **só para argila** | `fabric/work/ClayOnRequest.java:49-84` (teto `:66-72`) |
| `BiomeConstructionSupply.stockFor` | traz de outro baú antes de criar; cria a diferença no baú do ofício ou no mais próximo com lugar | `fabric/integration/BiomeConstructionSupply.java:263-303` |
| `BiomeConstructionSupply.isNatural` | "o natural nunca aparece" existe como predicado | `BiomeConstructionSupply.java:158-188` |
| `SupplyGapLedger.report`/`record` | grava aviso e linha em `supply-gaps.jsonl` | `fabric/integration/SupplyGapLedger.java:59-92` |
| `MaterialRequests` | registro por obra do último pedido (LRU de 256) para diagnóstico | `fabric/work/MaterialRequests.java:25-54` |
| `BiomeConstructionSupply.treeWaitReached` | 20 esperas sem árvore mandam plantar; as contas voltam do save | `BiomeConstructionSupply.java:116-143` |

## 5. Riscos de progresso

| tipo | descrição | arquivo:linha | [FATO]/[HIPÓTESE] | ID do 08 |
|---|---|---|---|---|
| deadlock | Obra em WAITING_RESOURCES nunca é abandonada: `giveUpIfStalled` devolve `false` em todos os caminhos (a "paciência" só tenta acordar). A colônia só abre uma obra por vez (`register` lança se já há aberta). Se o item não existe nem aparece (`stockForConstruction` falha porque todos os baús estão cheios), a colônia para de crescer. | `fabric/work/WaitingWork.java:150-192`; `core/construction/service/ConstructionService.java:130-138`; `BiomeConstructionSupply.java:341-349` | [FATO] no código; [HIPÓTESE] na ocorrência (exige baús cheios) | novo |
| fome | `ItemStock.openOrders` não abre nem mantém ordem nenhuma enquanto a obra espera (`buildWaits`), e cancela as em curso. Com obra em WAITING_RESOURCES longa, todas as famílias de estoque (madeira, pedra, metal) ficam sem ordem. | `ItemStock.java:104-108,130,161-166` | [FATO] | VC-CONFLICT-0017 (lado oposto) |
| oscilação | O dado de progresso (`contagem do baú menos restante`) mistura o que outro ofício deposita ou consome do mesmo item: um depósito alheio conta como entrega e zera `misses`, adiando a falha devida. | `ConstructionSupplyDispatches.java:158-166` | [HIPÓTESE] | novo |
| espera sem prazo | `BY_PROJECT` só perde entrada em `delivered` e `clearAll`; obra cancelada ou concluída com vigia aberta deixa a entrada até fechar o mundo. | `ConstructionSupplyDispatches.java:60,76-84,239-241` | [FATO] | novo (S4) |
| laço sem progresso | `FalhaDevida` com baús cheios repete a tentativa e o log todo ciclo, sem recuo. | `ConstructionSupplyDispatches.java:172-186`; `BiomeConstructionSupply.java:341-349` | [FATO] | novo (S4) |
| transição sem validação | Areia e cacto aparecem sem teto: o limite lê só argila. | `fabric/work/ClayOnRequest.java:66` | [FATO] | VC-BUG-0016 |
| transição sem validação | A proteção "o natural nunca aparece" existe (`isNatural`) mas `stock` não a chama no caminho de obra. | `BiomeConstructionSupply.java:158-188,330-355` | [FATO] | VC-CONFLICT-0005 |
| transição sem validação | Em `CraftsmanRequest`, a tarefa de família não carrega a peça; vários itens da mesma família, pedidos pela obra, dependem de `produceForWork` escolher a ordem. Uma tarefa por família impede pedidos paralelos. | `CraftsmanRequest.java:113-117,143-151` | [HIPÓTESE] | novo (S4) |
| espera sem prazo | `SKIPPED` vale 72.000 tiques e não persiste: ao recarregar, itens que falhavam voltam a ser tentados e falham de novo. | `ItemStock.java:80,185,95-101` | [HIPÓTESE] | novo (S4) |
| dado errado | `SupplyGapLedger.report` passa `reason` para `gap=` e `why` para `reason=` no aviso `VC_SUPPLY_ERROR` (5 marcadores, argumentos fora de ordem). | `fabric/integration/SupplyGapLedger.java:61-62` | [FATO] | novo (S4) |
| fome | `DemandRetries` guarda uma entrada por (colônia, tarefa, recurso) e só grava o dia corrente; o contador reinicia por dia e a segunda falha só abastece `PRODUCTION`, nunca obra. | `core/coordination/DemandRetries.java:12-29`; `TaskProgressWatch.java:66,95-98` | [FATO] | novo (S4) |
| estado inalcançável | Fusão: `BY_PROJECT`, `ORDERS`, `DemandRetries` e `AdvanceStock` não migram para a colônia sobrevivente. | (ver conflito) | [FATO] no 08 | VC-CONFLICT-0013 |
| item criado sem origem | Fabricação instantânea no baú (`stockToward`, `craft`) e criação em `stockFor`/`stock`/`ClayOnRequest`/`supplyMissing`. | `ItemStock.java:180-182`; `TaskProgressWatch.java:106`; `ClayOnRequest.java:73-80` | [FATO] | VC-CONFLICT-0006 |
