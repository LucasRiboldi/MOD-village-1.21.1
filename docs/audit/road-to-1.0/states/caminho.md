# Máquina de estados — Caminho (rua: proposta, traçado, calçada, retirada)

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura; nada executado.
Etiquetas: [FATO] visto no código com arquivo:linha; [HIPÓTESE] plausível, não provada; [NÃO VERIFICADO] não fechei.

Escopo: `PathProposals`, `PlannedPaths`, `PathLinks`, `PathPaving`, `PathTrim`, `RoadGraphBuilds`, `RoadGraphRefresh` (parte de oferta), `RoadLink`/`RoadEdgeState`/`CityStreets`/`NeighborhoodRoads` (modo `vizinhanca`, Regras 388-390), `RoadStability` (modo `atual`), `StreetGrowth`, `RoadIndex` (reserva de lote).

Modo do grafo: `ATUAL` (padrão, `data/save/GraphModeSavedData.java:19,49`), `REGIOES`, `VIZINHANCA`; as Regras 388-390 só valem em `VIZINHANCA` (VC-FEATURE-0002, VC-CONFLICT-0011).

## 1. Máquina da ligação (aresta) no modo `vizinhanca` (`RoadLink`)

```mermaid
stateDiagram-v2
  [*] --> SemLigacao
  SemLigacao --> PLANNED: CityStreets.link traça rota
  SemLigacao --> FAILED: rota nao existe
  SemLigacao --> Fila: orcamento de 16 rotas por montagem acabou (queued)
  Fila --> PLANNED: montagem seguinte
  PLANNED --> PLANNED: mesma rota, reused (sameReads+1)
  PLANNED --> LOCKED: 3 leituras iguais (RoadStability.READS)
  PLANNED --> PLANNED: regiao suja e rota nova (planned do zero)
  LOCKED --> PAVED: toda coluna ja e caminho no mundo
  PAVED --> LOCKED: alguma coluna deixou de ser caminho
  LOCKED --> PLANNED: regiao suja e rota diferente
  FAILED --> PLANNED: bloco mudou perto (nearAny) e rota existe
  FAILED --> FAILED: sem evento de bloco, nunca tenta de novo
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| SemLigacao | `link` stale e orçamento livre | PLANNED | `routed < ROUTES_PER_BUILD (16)`, `StreetRouter.route` acha | `routes.byPair.put` | `core/construction/model/CityStreets.java:210-256`; `NeighborhoodRoads.java:23` | sim (`RoadGraphStore.keepRoutes`, `fabric/work/RoadGraphBuilds.java:94`) |
| SemLigacao | rota não existe | FAILED | `traced` vazio | `RoadLink.failed(reason)` | `CityStreets.java:225-233`; `RoadLink.java:25-27` | sim |
| SemLigacao | orçamento acabou e não há ligação guardada | Fila | `stored == null` | `routes.queued++`, `queuedFronts` | `CityStreets.java:234-241` | `queued` no save das rotas [NÃO VERIFICADO] |
| PLANNED | rota igual | PLANNED / LOCKED | `reads = min(3, sameReads+1)` | estado `LOCKED` na 3ª | `RoadLink.java:29-39`; `RoadStability.java:19` | sim |
| PLANNED/LOCKED | região suja e rota diferente | PLANNED | `stored.columns` em região suja, caminho novo | `RoadLink.planned(path)`: **perde a trava** | `CityStreets.java:218-232` | sim |
| LOCKED | `paved(true)` | PAVED | toda coluna é caminho | — | `RoadLink.java:41-45` | sim |
| PAVED | `paved(false)` | LOCKED | alguma coluna deixou de ser caminho | — | `RoadLink.java:47-49` | sim |
| FAILED | região suja perto do par | PLANNED ou FAILED | `nearAny(from,to)` | nova tentativa de rota | `CityStreets.java:218-219,259-275` | sim |
| FAILED | nenhuma mudança de bloco | FAILED | `stored.state == FAILED` e `!nearAny` | `link = stored` | `CityStreets.java:218,244`; `RoadLink.java:30-33` | sim |
| LOCKED/PAVED | alimentação do calçador | oferta | só `LOCKED` ou `PAVED` chegam a `lockedSteps` (Regra 390) | filtra `toPave` | `fabric/work/RoadGraphBuilds.java:129-147,153-167` | — |
| ARM | refusas de lote do lado crescem a haste | ARM maior | `grows`, 1 vez por dia, dentro do `limit` | `routes.lastEdge`, `lastDay` | `CityStreets.java:118-151`; `fabric/integration/StreetGrowth.java:31-70` | sim (`lastEdge`/`lastDay` nas rotas) |

## 2. Máquina da estabilidade no modo `atual` (`RoadStability`)

```mermaid
stateDiagram-v2
  [*] --> Vista
  Vista --> Vista: mesma aresta na leitura seguinte (reads+1)
  Vista --> Estavel: 3 leituras seguidas
  Vista --> Esquecida: aresta nao aparece numa leitura (memory.seen = now)
  Esquecida --> Vista: reaparece (reads = 1)
  Estavel --> Esquecida: some uma vez
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| Vista | leitura (a cada 600 tiques por colônia ativa) | Estavel | `reads >= READS (3)` | colunas viram `stable` | `core/construction/model/RoadStability.java:31-50` | não (`STABILITY` em memória, `RoadGraphBuilds.java:35`) |
| qualquer | aresta ausente numa leitura | Esquecida | `memory.seen = now` descarta chaves não vistas | contagem some | `RoadStability.java:48` | não |

## 3. Máquina da fila de calçada (`PathLinks`, `PathPaving`)

```mermaid
stateDiagram-v2
  [*] --> SemPlano
  SemPlano --> PlanoAberto: RoadGraphRefresh.offerRepair, ate 64 passos
  PlanoAberto --> PlanoAberto: novas ofertas ignoradas enquanto nao termina
  PlanoAberto --> Calcando: Zelador livre (nextPaver)
  Calcando --> PlanoAberto: 8 passos ou Zelador ocupado (endTurn)
  Calcando --> PlanoAberto: passo recusado (skipStep), plan.next+1
  PlanoAberto --> SemPlano: plan.done
  PlanoAberto --> PlanoAberto: sem Zelador livre (espera)
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| SemPlano | `offerRepair` com passos | PlanoAberto | `planOf` vazio; passos não recusados, não calçados | `PathLinks.PLANS.put`; `PathProposals.planned`; `PlannedPaths.read` | `fabric/work/PathLinks.java:42-47`; `fabric/work/RoadGraphRefresh.java:447-474`; `fabric/integration/PathProposals.java:46-51` | não |
| PlanoAberto | nova oferta | PlanoAberto | `planOf` ainda não terminado | **ignorada**; ninguém chama `PathLinks.drop` | `PathLinks.java:42-45,54-56` | — |
| PlanoAberto | `pass` a cada 10 tiques | Calcando | colônia ativa e atendida; `nextPaver` acha `GROUNDSKEEPER` sem tarefa, em expediente, livre | `TURNS.put` | `fabric/work/PathPaving.java:49,96-136,325-349`; `fabric/work/IdleWorkers.java:24-37` | não |
| Calcando | longe do passo por 600 tiques | PlanoAberto | `turn.walked > GIVE_UP_AFTER` | `skipStep`: `RoadRegionEvents.refused`, `plan.next++` | `PathPaving.java:164-177,222-230` | recusa em memória |
| Calcando | passo sobre água | PlanoAberto | `isOverWater` | `skipStep` | `PathPaving.java:184-187,217-220` | — |
| Calcando | `layStep` falha (sem chão, `blocked`, fora de `MAX_FILL`/`MAX_CUT`) | PlanoAberto | `WorldPathTerrain.blocked` etc. | `skipStep` | `PathPaving.java:197-199,254-265` | — |
| Calcando | `pave` válido | PlanoAberto | valida tudo antes da 1ª escrita | corta o topo, limpa 2 blocos acima, `setBlockState`, `RoadIndex.remember`, `markLaid`, `EditLedger` | `PathPaving.java:272-322` | `markLaid` sim (`RoadGraphStore`, Regra 390) |
| Calcando | 8 passos feitos ou plano pronto | PlanoAberto/SemPlano | `STEPS_PER_TURN` | `endTurn` | `PathPaving.java:52,206-213` | — |

## 4. Máquina da retirada (`PathTrim`)

```mermaid
stateDiagram-v2
  [*] --> Excedente: RoadGraphRefresh.offer (coluna sem marca no grafo)
  Excedente --> EmEspera: SINCE primeiro dia visto
  EmEspera --> Vencida: 2 dias (waitDays)
  EmEspera --> [*]: coluna sai do excedente (retainAll apaga o relogio)
  Vencida --> Andando: Zelador livre ou pass
  Andando --> Removida: apply, volta ao solo
  Andando --> Desistida: 1200 tiques sem chegar (GAVE_UP)
  Desistida --> Excedente: proxima offer apaga GAVE_UP
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| (nenhum) | `offer` com excedente | Excedente | colunas sem marca (`unmarked`), pontas aposentadas | `SURPLUS.put`; `SINCE.retainAll`; **`GAVE_UP.remove`** | `fabric/work/PathTrim.java:96-109,126-134`; `fabric/work/RoadGraphRefresh.java:405-410` | não |
| Excedente | `isDue` | EmEspera/Vencida | bloco é caminho; fora de prédio; não é original da vila (`keep`); posto pela colônia (`laidByTheColony`, Regra 390); não está em `GAVE_UP` | `SINCE.computeIfAbsent(hoje)` | `PathTrim.java:227-239,115-120` | `roadLaid` sim; resto não |
| Vencida | `pass`/`work` | Andando | `today - since >= 2` | `TARGET.put`, `WorkTargets.set` | `PathTrim.java:137-151,157-193` | não |
| Andando | `apply` | Removida | alvo ainda devido | `setBlockState(foundationGround)`; `EditLedger` "limpeza" | `PathTrim.java:242-257` | mundo |
| Andando | 1200 tiques sem alcançar | Desistida | `target.walked() > GIVE_UP_AFTER` | `GAVE_UP.add` | `PathTrim.java:46,175-181` | não |
| qualquer | `cover` | caminho coberto | até `MAX_COVERED = 1024` | cobertura `coverPath`; acima do teto **descarta em silêncio** | `PathTrim.java:63,79-85,196-206,245-246` | não |

## 5. Riscos de progresso

| tipo | descrição | arquivo:linha | [FATO]/[HIPÓTESE] | ID do 08 |
|---|---|---|---|---|
| estado sem saída | `PathLinks.drop` não tem chamador: um plano só some quando termina. Plano preso (sem Zelador livre) nunca é refeito: as ofertas novas são ignoradas (`planOf` ainda vivo), e quando o Zelador vem ele calça passos do grafo antigo. `layStep` valida chão, não valida se o grafo ainda quer o passo. | `fabric/work/PathLinks.java:42-45,54-56`; `fabric/work/PathPaving.java:254-265` | [FATO] no `drop` sem chamador; [HIPÓTESE] no efeito | novo (S3) |
| fome | Só o `GROUNDSKEEPER` calça (`PAVERS`) e precisa estar sem tarefa atribuída, em expediente, fora de ronda e de outras ajudas. Sem Zelador na vila ou com Zelador sempre ocupado, nenhuma rua é calçada; o traçado fica "valendo até calçar" (Regra 214) e `PlannedPaths` guarda 60 leituras. | `fabric/work/PathPaving.java:49,325-349`; `fabric/work/IdleWorkers.java:24-37`; `core/construction/model/PlannedPaths.java:20-33` | [FATO] no desenho; [HIPÓTESE] na frequência | novo (S3) |
| oscilação | No modo `atual`, `RoadStability` descarta a contagem de qualquer aresta que não aparece numa leitura. Uma aresta que alterna entre dois traçados nunca chega a 3 leituras iguais e nunca é calçada. | `core/construction/model/RoadStability.java:35-48` | [FATO] no mecanismo; [HIPÓTESE] na ocorrência | novo (S3) |
| oscilação | No modo `vizinhanca`, uma ligação travada que cai em região suja é re-roteada; se o caminho novo difere do guardado, volta a `PLANNED` e perde a trava, e o calçar só recomeça depois de 3 leituras. A própria calçada altera blocos na região (eventos do mixin), o que pode sujar a região de novo. | `core/construction/model/CityStreets.java:217-232`; `core/construction/model/RoadLink.java:21-23` | [HIPÓTESE] | novo (S3) |
| estado sem saída | Ligação `FAILED` só é tentada de novo quando um bloco muda perto (`nearAny`); não há tentativa por tempo. Num mundo parado, a porta solta continua solta. | `core/construction/model/CityStreets.java:218-219,259-275`; `RoadLink.java:30-33` | [FATO] | novo (S4) |
| laço sem progresso | `PathTrim.offer` apaga `GAVE_UP` a cada oferta; um bloco inalcançável é tentado de novo a cada releitura: o Zelador anda até 1.200 tiques, desiste, e a oferta seguinte o manda de novo. | `fabric/work/PathTrim.java:46,126-134,175-181` | [FATO] no mecanismo; [HIPÓTESE] na ocorrência | novo (S3) |
| fome | O relógio de dois dias da retirada (`SINCE`) é apagado por `retainAll` quando a coluna sai do excedente; um excedente que entra e sai a cada leitura nunca vence. | `fabric/work/PathTrim.java:130-132,238` | [HIPÓTESE] | novo (S4) |
| perda de dados | `PathTrim.cover` descarta em silêncio acima de 1.024 colunas cobertas. | `fabric/work/PathTrim.java:63,79-85` | [FATO] | novo (S4) |
| transição sem validação | `pave` quebra o bloco de cima e o ar acima antes de `setBlockState`; se este falhar, a coluna fica alterada sem calçada. | `fabric/work/PathPaving.java:297-316` | [HIPÓTESE] | novo (S4) |
| espera sem prazo | O `FAILED` de uma ligação e as recusas de coluna (`RoadRegionEvents.refused`, Regra 295) saem da busca e só voltam por evento; não existe expurgo por idade. | `fabric/work/PathPaving.java:222-224` | [HIPÓTESE] | novo (S4) |
| estado sem saída | A trava de 10 dias (Regras 225, 306) e o trecho verde (234) só existem em `atual`; as 388-390 só em `vizinhanca`. A etapa 4 da ADR-065 ("só `vizinhanca`") apagaria a trava. | `fabric/work/RoadGraphBuilds.java:54-65` | [FATO] no 08 | VC-CONFLICT-0011 |
| estado sem saída | O padrão do mundo é `atual`, que as Regras 388-391 não cobrem. | `data/save/GraphModeSavedData.java:19,49` | [FATO] no 08 | VC-FEATURE-0002 |
| espera sem prazo | Lote sobre linha planejada e ainda não calçada: a reserva só vale para calçamento posto. | `fabric/integration/RoadIndex.java:477-479` | [FATO] no 08 | VC-CONFLICT-0014 |
| perda de dados | A fusão não migra o grafo salvo, rotas, `laid`, `PathProposals`. | `core/coordination/ColonyMerge.java` | [FATO] no 08 | VC-CONFLICT-0013 |
| estado inalcançável | `GraphModeSavedData` e `RoadGraphSave` sem versão de esquema para o formato das rotas. | `data/save/RoadGraphSave.java:23` | [FATO] no 08 | VC-SAVE-0001 |
