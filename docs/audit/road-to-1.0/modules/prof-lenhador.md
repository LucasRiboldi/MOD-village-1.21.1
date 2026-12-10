# Ficha — Profissão Lenhador

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Pacotes: `fabric/work` (laço), `fabric/integration` (árvore: forma, colheita, sobras, floresta).
Classes principais: `LumberjackWork`, `TreeChoice`, `TreeFelling`, `TreeClaims`, `TreeMarks`, `TreeHarvester`, `TreeShape`, `TreeSpecies`, `TreeLeftovers`, `TreeScanner`, `TreeNursery`, `LumberjackNursery`, `VillageForest`, `VillageGrove`, `OutskirtsPlanting`, `LeafPaths`, `LumberjackDetours`, `TreeClearing`.
[FATO] Cerca de 25 classes. Maiores: `LumberjackWork` 498 linhas, `TreeChoice` 483, `TreeMarks` 480, `TreeHarvester` 476 (limite 500).

## 2. Objetivo e responsabilidade
Derruba árvore inteira (tronco, copa, sobras) e guarda a madeira no baú dele; planta o viveiro e o bosque da vila para repor.
Produz: toras e folhas/mudas (`TreeFelling.deposit`, `fabric/work/TreeFelling.java:307`) e árvores novas.
Não é dele: limpar a zona de obra (`TreeClearing`, chamado por obra e fundação, não pelo lenhador: `SitePreparation.java:84-87`, `BigHouseFoundation.java:403-404`); plantar a floresta inicial e por população (sistema da colônia, `VillageAdoption.java:376`, `ColonyCycleRunner.java:178`).

## 3. Arquitetura interna
```mermaid
flowchart TD
  CY[ColonyCycleRunner:398 -> LumberjackWork.run:217] --> J[JOBS]
  TK[VillageDetectionHandler:368 -> LumberjackWork.tick:265] --> S[step:327]
  S -->|entre arvores| TC[TreeChoice.startNextTree:110]
  TC --> TH[TreeHarvester.plan:216]
  S -->|encostado| TF[TreeFelling.chop:65]
  TF --> TH2[TreeHarvester.breakOne:313 / finish:349 / TreeLeftovers]
  S -->|preso| LD[LumberjackDetours / giveUp:338]
  CY -->|sem tarefa| LN[LumberjackNursery.plantBatch / OutskirtsPlanting]
```
[FATO] Mesmo desenho do mineiro: despacho por ciclo, trabalho por tique (`LumberjackWork.java:217`, `:265`). Mapa estático `JOBS`, `TreeClaims` (árvore reservada), `TreeMarks` (recusadas e fora de alcance).

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `LumberjackWork.run` (`LumberjackWork.java:217`) | ciclo | cria `Job` por tarefa de madeira em curso; sem trabalho, planta lote (`:241-243`); com trabalho, `VillageGrove.tend` (`:246`) | `JOBS`, mudas |
| `LumberjackWork.tick` (`:265`) | tique | 1 passo por lenhador; 1 busca por tique (`searches`, `:270`) | fecha plano ao fim (`:284`) |
| `TreeChoice.startNextTree` (`TreeChoice.java:110`) | `step` | acha árvore na zona, confere espaço no baú (`:199-207`), monta plano e reserva (`:209-226`) | `TreeClaims.claim`, `TreeMarks.reject` |
| `TreeHarvester.plan` (`TreeHarvester.java:216`) | `startNextTree` | tronco + copa; recusa se `BlockProtection.mayBreak` falha (`:231`, `:258`) ou se grupo sem copa tem mais de 8 troncos (`:254`) | nenhum |
| `TreeFelling.chop` (`TreeFelling.java:65`) | `step` | quebra 1 bloco do plano no tempo do bloco | remove bloco, deposita |
| `TreeFelling.closePlan` (`:216`) | `tick` | termina tronco, remove sobras (`TreeLeftovers`, `:223`), replanta (`:234-241`) | remove blocos, planta |
| `TreeChoice.giveUp` (`:338`) | guardas | devolve a tarefa, marca árvore fora de alcance 1 dia (`:380`, `TreeMarks.java:215-223`) | `WorkerStrikes.gaveUp` |
| `LumberjackNursery.plantBatchIfItIsTime` (`LumberjackNursery.java:190`) | `run` ocioso, `noTreeInReach` | planta até `BATCH=4` mudas (`:182`) a cada 6.000 tiques (`:53`) | põe terra enraizada e muda |
| `LeafPaths.clearOne` (`LeafPaths.java:27`) | `StrandedEscape:98` para todo aldeão | quebra 1 folha natural no próximo nó da rota | remove folha |

## 5. Estados
Ciclo de trabalho (por `Job`, `LumberjackWork.java:143`):
```mermaid
stateDiagram-v2
  [*] --> EntreArvores: Job criado (LumberjackWork.run:232)
  EntreArvores --> Buscando: plan==null ou index>=blocos (LumberjackWork.java:199, :365)
  Buscando --> EntreArvores: nenhuma arvore, plano recusado (TreeChoice.java:223)
  Buscando --> TarefaCheia: sem espaco no bau (TreeChoice.java:203-206)
  Buscando --> TarefaFechada: sem arvore e ja coletou (TreeFelling.noTreeInReach:139-147)
  Buscando --> Andando: plano reservado, walkTo (TreeChoice.java:226-240)
  Andando --> Cortando: touches, encostado (LumberjackWork.java:393, TreeChoice.touches:462)
  Andando --> Desvio: parado ou sem chegar (LumberjackWork.java:379-386)
  Desvio --> Andando: LumberjackDetours.tryDetour
  Desvio --> Desistiu: sem desvio (TreeChoice.giveUp:338)
  Andando --> Desistiu: stalled > stallLimit ou 600 sem aproximar (LumberjackWork.java:388, TreeChoice.java:265)
  Cortando --> Cortando: bloco a bloco (TreeFelling.java:105)
  Cortando --> EntreArvores: ultimo tronco, sobras e replantio (TreeFelling.closePlan:216, TreeChoice.java:117-135)
  TarefaCheia --> [*]
  TarefaFechada --> [*]
  Desistiu --> [*]
```
Persistido: nada próprio (o plano é memória; árvore e muda são do mundo). `TreeMarks` e `TreeClaims` são memória, limpos em `clearAll` (`LumberjackWork.java:462-467`).
[INFERÊNCIA] O dia: no expediente cumpre tarefas `COLLECT_WOOD` com `ResourceGroup.WOOD` (`LumberjackWork.java:421-423`); sem tarefa, planta (Regra 127).
Para quando: baú cheio, sem árvore madura ao alcance (fecha concluída, Regra 120), tarefa cumprida, fim do expediente.

## 6. Entradas e saídas
Lê: tarefas de madeira, mundo (blocos, tags `LOGS`/`LEAVES`), `ResourceSearches` (zona de 32 em 32 blocos, Regra 198), `TreeMarks`, baús (`ColonyChests`, `PublicChests`).
Escreve: remove troncos, folhas e sobras; põe terra enraizada e mudas (`TreeNursery.plant`); itens no baú (ou público quando não cabe, `TreeFelling.java:229`).

## 7. Dependências
De: `BlockProtection`, `TreeShape`/`TreeSpecies`, `ResourceSearches`, `WorkStall`, `DetourPlanner`, `ColonyChests`.
Dependem dele: obra (madeira), fundidor (lenha como combustível), carpinteiro, `VillageGrove` (mudas), Regra 189 (sem ofício vira lenhador sob pedido) [NÃO VERIFICADO no corpo].

## 8. Regras
| Regra | Título curto | Citada em |
|---|---|---|
| 3 / 3-e1 | proteção de estrutura ao cortar | `TreeHarvester.java:41`, `:142`; `TreeShape.java:208-211` |
| 7, 36 | planta onde cortou; viveiro | `TreeFelling.java:234-241`; `LumberjackNursery.java:17-19` |
| 22, 290 | tudo na zona da obra sai | `TreeClearing.java:22-29` (é da obra, não do lenhador) |
| 48 | folhas abrem passagem | `LeafPaths.java:11` |
| 118, 154, 354 | bosque dobrado no deserto; perto da vila | `VillageGrove` [NÃO VERIFICADO linha] |
| 120 | tarefa fecha concluída ao esvaziar | `TreeFelling.java:139-168` |
| 198, 189 | árvore em faixas de 32; mais perto | `TreeChoice.java:143-158` (`ResourceSearches.zonedBox`) |
| 277, 324 | só derruba encostado, tira folha | `TreeChoice.touches:462`; `TrunkStand.clear` (`LumberjackWork.java:399`) |
| 365, 385 | viveiro a céu aberto; muda com espaço | `TreeNursery.java:113`, `:206-218`; `LumberjackNursery.java:305` |
| 378 | sobras da árvore | `TreeLeftovers.java:17`, `TreeHarvester.java:389` |

## 9. Testes
Unitários: `TreeChoiceTest`, `TreeMarksTest`, `TreeScanCursorTest`, `LumberjackNurseryTargetTest`.
GameTests: `LumberjackGameTest` (2.585 linhas), `TreeFellingGameTest`, `TreeNearestGameTest`, `TreeChoiceSpeciesGameTest`, `TreeClearingGameTest`, `TreeLeftoversGameTest`, `TreeReplantingGameTest`, `TreeNurseryGameTest`, `VillageForestGameTest`, `LeafPathsGameTest`, `LumberjackDetoursGameTest`, `LumberjackSearchGameTest`, `TreeAndLeafGameTest`.
Não coberto [INFERÊNCIA]: nenhum teste nomeia a recusa por `BARE_TRUNK_LIMIT` com tronco do jogador (o javadoc cita `aTallBareTrunkIsStillNotATree`, `TreeHarvester.java:142-143`); espaçamento da Regra 385 em `VillageForest`.

## 10. Riscos, problemas e conflitos
1. **Proteção de árvore: confirmado.** [FATO] `BlockProtection` não responde por tronco: o próprio javadoc diz (`TreeHarvester.java:133-141`). A defesa do tronco do jogador é só o tamanho: grupo **sem copa com até 8 troncos** (`BARE_TRUNK_LIMIT`, `:145`, teste `:254`) é cortado. Uma cabana pequena de toras do jogador, sem folha e com até 8 troncos conectados, vira "toco de floresta". S3, ligada a Regra 3 (candidato a descoberta nova).
2. **Violação da regra temporária de 02-11: não há no lenhador.** [FATO] Ele só corta, repõe muda e planta (Regra 127, ofício fixo). `TreeClearing` é da obra. Ressalva: `LeafPaths` quebra folha para **todo** aldeão de qualquer profissão (`LeafPaths.java:16-22`, chamado por `StrandedEscape.java:98`) — é desbloqueio de rota, não tarefa, mas é a atividade "tirar folha" que o lenhador faz (Regra 324) [INFERÊNCIA, S4].
3. `VillageForest.plantOne` gera árvore madura na hora (`SaplingGenerator.generate`, `VillageForest.java:208`), tira cobertura natural (`:204`), e não chama `TreeNursery.hasRoom` (grep sem acerto em `VillageForest.java`); só exige 12 blocos entre árvores plantadas (`:65`, `:342`). A Regra 385 fala em "viveiro e bosque" [HIPÓTESE de divergência]; raios 48–56 (`:56-57`) não conferem com o anel de 64 da Regra 385 em `LumberjackNursery` (`EDGE = SEARCH_RADIUS = 64`, `LumberjackWork.java:83`; `INNER_EDGE=48`, `LumberjackNursery.java:72`) [FATO nos números].
4. `LumberjackWork.java` 498 e `TreeChoice.java` 483, `TreeMarks.java` 480: perto do limite de 500 [FATO].
5. Quando a tarefa é fechada por falta de árvore (`closeEmptied`, `TreeFelling.java:154-168`) com `collected==0` a tarefa não fecha e volta `SEARCHED` (`:150`): o lenhador fica no estado Buscando indefinidamente enquanto durar o expediente [INFERÊNCIA]; é o "ócio" medido por `reportIdle`/`LumberjackReport`.
6. `TreeMarks.markUnreachable` (`TreeChoice.java:380`, 1 dia) só vale com `index==0`; árvore recusada no meio do corte nunca é marcada e pode ser reescolhida [INFERÊNCIA].
7. Orçamento de busca é por tique no servidor (`LumberjackWork.java:270`), não por colônia [FATO].
8. Ócio: `LumberjackReport.reportIdle` (`LumberjackWork.java:244`) e plantio. Encalhe: `WorkStall` (`:379`), `stallLimit` (`TreeChoice.java:65`, `WorkRescue.LIMIT=1200`), `NO_CLOSER=600` (`:265`).

## 11. Limitações desta ficha
Não li o corpo de `TreeScanner`, `TreeShape`, `TreeMarks`, `VillageGrove` (só chamadas e cabeçalho), `LumberjackDetours`, `TrunkStand`, `LumberjackReport`, nem `OutskirtsPlanting`. Não conferi a Regra 189 (sem ofício vira lenhador) no código.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `python scripts/time_ledger.py`: lenhador com ocioso+bloqueado+encalhado ≤ 15% (Regra 51).
2. GameTest que prove que tronco de jogador sem copa com até 8 troncos não é cortado, ou decisão do autor registrada em ADR de que é aceito (risco 1).
3. `VillageForestGameTest` e `TreeNurseryGameTest` verdes, com caso de espaço da Regra 385.
4. Nenhum `LumberjackWork`/`TreeChoice`/`TreeMarks` acima de 500 linhas em `FileSizeRuleTest`.
5. Linha `VC_LOG_PLACED` (Regra 281) cobre todo tronco que o mod põe, inclusive de `VillageForest`.
