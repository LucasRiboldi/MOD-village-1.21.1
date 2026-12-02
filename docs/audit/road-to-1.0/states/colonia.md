# Máquina de estados — Colônia

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/`. Leitura de código; nada foi rodado.
Fonte prévia: `modules/colonia.md`, `conflicts/persistencia-dono.md`. Aqui só o que é estado e transição.

## Eixos

- `ColonyLifecycle` {ACTIVE, DORMANT}: "o chunk do centro está simulando" (`core/colony/model/Colony.java:435-450`, `isActive`, `canWork`).
- `ColonyState` {STABLE, PRODUCTION, EXPANSION, ABANDONED}. Só STABLE e ABANDONED são produzidos
  (`core/colony/service/ColonyAbandonment.java:93,110`; VC-ARCH-0003). Único `setState` de produção: `fabric/event/VillageAdoption.java:114`.
- Existência: criada por `ColonyService.adopt`, removida só por `colonies.remove(from)` na fusão (`core/coordination/ColonyMerge.java:120`). Não há remoção por abandono.
- Atendida (`Colony.attend`): presença do jogador; filtra quem é sondado, fundido e tem lifecycle atualizado
  (`fabric/event/VillageDetectionHandler.java:422-437`). Não persistida [INFERÊNCIA].

## Diagrama

```mermaid
stateDiagram-v2
  [*] --> DORMANT_STABLE: carga do save (ColonySaveReader:261)
  [*] --> ACTIVE_STABLE: adopt de vila nova (ColonyService:86-107)
  DORMANT_STABLE --> ACTIVE_STABLE: adopt vê a vila / updateLifecycles shouldTick
  ACTIVE_STABLE --> DORMANT_STABLE: updateLifecycles, só se atendida
  ACTIVE_STABLE --> ACTIVE_ABANDONED: judge ABANDONED e menos de 3 trabalhadores na caixa
  ACTIVE_ABANDONED --> ACTIVE_STABLE: 2 sondas seguidas veem a vila (READS_TO_REVIVE=2)
  ACTIVE_ABANDONED --> DORMANT_ABANDONED: updateLifecycles
  DORMANT_ABANDONED --> ACTIVE_ABANDONED: adopt / updateLifecycles
  ACTIVE_STABLE --> [*]: absorvida numa fusão
  ACTIVE_ABANDONED --> [*]: absorvida numa fusão
  DORMANT_STABLE --> [*]: absorvida numa fusão
```

PRODUCTION e EXPANSION não aparecem: só o leitor do save e testes as produzem.

## Tabela de transições

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| (nada) | chunk com cama carrega | fila `pending` | teto 256, descarta cama conhecida | só memória | `fabric/event/VillageDetectionHandler.java:242,270,284-296` | não |
| (nada) | `detectAround` acha aglomerado sem dono | ACTIVE+STABLE | `ColonyIdentity.ownerOf` vazio (4 perguntas) | cria colônia, `BigHouseFoundation.ensure`, baús, animais, árvores, mede caixa | `fabric/event/VillageAdoption.java:261,286,321-324,368`; `core/coordination/ColonyIdentity.java:69` | sim |
| qualquer | `adopt` acha colônia a 64 do centro | ACTIVE (mesmo estado) | `findNearest` ≤ `DUPLICATE_DISTANCE` | `observe`, força ACTIVE | `core/colony/service/ColonyService.java:86-107` | lifecycle não |
| (save) | `onServerStarted` | DORMANT | sempre | restaura estado, centro, caixa | `data/save/ColonySaveReader.java:261` | estado sim, lifecycle não |
| ACTIVE | `updateLifecycles` vê `!shouldTick` | DORMANT | só colônia atendida | log | `fabric/event/VillageAdoption.java:216-240`; chamado em `VillageDetectionHandler.java:426` | não |
| DORMANT | `updateLifecycles` vê `shouldTick` | ACTIVE | só atendida | log | idem | não |
| STABLE | sonda não vê vila | ABANDONED | `isActive`, atendida, `peopleStillHome` < 3 | `ColonyStateLog`, `dismissColony` (solta todo trabalhador) | `VillageAdoption.java:61-93,105-126,134-146`; `core/colony/service/ColonyAbandonment.java:73-110`; `fabric/event/VillagerLifecycleHandler.java:102-125` | estado sim |
| ABANDONED | sonda vê vila (1ª vez) | ABANDONED | contador `REVIVAL_READS` | só memória | `ColonyAbandonment.java:86-90` | não |
| ABANDONED | sonda vê vila (2ª seguida) | STABLE | `reads >= 2` | log; `registerVillagers` volta a contratar | `ColonyAbandonment.java:90-93`; `VillagerRegistration.java:113` | estado sim |
| ABANDONED | sonda não vê | ABANDONED | zera `REVIVAL_READS` | nenhum | `ColonyAbandonment.java:99-105` | não |
| par de colônias | `shouldMerge` | uma sobrevive | só se uma das duas atendida; sobrevive quem tem mais trabalhadores, depois mais camas, depois menor id | move trabalhadores, tarefas, obras, `Pending`, construções, mina; `RoadNetwork.merge`; remove a absorvida | `fabric/event/ColonyMergeTrigger.java:67-135`; `core/coordination/ColonyMerge.java:46-125` | sim (resultado) |
| ACTIVE (centro) | carrega mundo com obra salva | `Pending` | `registerPending` | obra sem proteção até `resume` | `fabric/event/ServerLifecycleHandler.java:131` | sim |

Ordem do ciclo longo (600 ticks): detecção por jogadores, `updateLifecycles`, `detectFromColonyCenters`, fusão, ciclos das colônias
(`VillageDetectionHandler.java:401-440`).

## Riscos de progresso

| tipo | descrição | arquivo:linha | fato/hipótese | ID do 08 |
|---|---|---|---|---|
| inalcançável | `PRODUCTION` e `EXPANSION` nunca são produzidos | `ColonyAbandonment.java:93,110`; `ColonySaveReader.java:355-361` | [FATO] | VC-ARCH-0003 |
| oscilação | falso abandono: `peopleStillHome` usa `world.getEntity`, nulo em chunk descarregado; ABANDONED dispensa todos e revive em 2 sondas, e o ofício pode mudar | `VillageAdoption.java:134-146`; `VillagerLifecycleHandler.java:118-125`; `ColonyAbandonment.java:158-159` | [FATO] no código, [HIPÓTESE] no efeito | VC-BUG-0010, VC-BUG-0011 |
| sem validação | a detecção roda em todo mundo com jogador e a colônia não guarda dimensão | `VillageDetectionHandler.java:401-404` | [FATO] / [HIPÓTESE] efeito | VC-BUG-0006 |
| sem validação | fusão não reconcilia `ColonyState` da absorvida; o sobrevivente (escolhido por contagem de trabalhadores) pode ser o ABANDONED quando ambos têm 0 trabalhadores, e os trabalhadores e obras da absorvida passam a uma colônia que não planeja | `ColonyMerge.java:46-57,81-125`; `ColonyAbandonment.java:174-176` | [FATO] ausência; [HIPÓTESE] empate em 0 | novo |
| sem saída | colônia ABANDONED não planeja (`plansConstruction`), então `ConstructionResume.resume` (que roda dentro de `plan`) não roda: `Pending` e obra aberta ficam congelados, o lote fica protegido, até a vila voltar | `fabric/event/ColonyCycleRunner.java:271`; `fabric/work/ConstructionPlanner.java:260` | [FATO] encadeamento; [HIPÓTESE] efeito | novo |
| espera sem prazo | `updateLifecycles` e a sonda só tratam colônia atendida; colônia ACTIVE sem jogador nunca vira DORMANT e fica com `isActive` verdadeiro, sem sonda e sem abandono, até alguém voltar | `VillageDetectionHandler.java:422-437`; `VillageAdoption.java:61-72` | [FATO] | novo (S4, só estado velho) |
| sem validação | fusão não migra grafo salvo, rotas, `MineClaims`, `DemandRetries`, `AdvanceStock`; `Pending` da absorvida é descartado se a sobrevivente já tem um | `ColonyMerge.java:105-118` | [FATO] | VC-CONFLICT-0012, VC-CONFLICT-0013, VC-SAVE-0003 |
| espera sem prazo | lifecycle DORMANT na carga: colônia só vira ACTIVE por `adopt` (precisa de chunk com cama carregado e jogador perto) ou `updateLifecycles` (precisa ser atendida); colônia cujo centro está fora da simulação mas com jogador na borda (+48) fica DORMANT e congelada | `ColonySaveReader.java:261`; `VillageFocus.java:46-79` | [HIPÓTESE] | novo |
