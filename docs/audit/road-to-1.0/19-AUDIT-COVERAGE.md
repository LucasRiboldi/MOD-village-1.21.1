# 19 — Cobertura da auditoria

Mostra o que foi **inventariado** (contado por script) e o que foi **revisado** (lido por pessoa ou agente com uma pergunta).
Uma coisa não implica a outra.

## Por fase

| Fase | Estado | Cobertura |
|---|---|---|
| 0 Baseline | feita | git, ferramentas, Sentinela `fast` rodada |
| 1 Inventário | feita | 2.711 de 2.711 arquivos versionados classificados; 784 de 784 arquivos `.java` de produção medidos |
| 2 Arquitetura | feita, nível de fluxo | ver abaixo |
| 3 Subsistemas | feita | 20 fichas; corpo das profissões lido; conferência por amostra de cerca de 30 afirmações no fonte (`evidence/2026-12-01-fase3-notas.md`) |
| 4 Regras | feita | 391 de 391 regras classificadas por leitura (5 subagentes) e conferência por amostra de cerca de 10 linhas; matriz em `machine-readable/rules-matrix.csv` |
| 5 Estática e dívida | feita | Error Prone/NullAway recompilado, PMD, SpotBugs, Checkstyle e CPD sobre os 784 arquivos de produção; triagem do SpotBugs por grupo; pontos quentes sobre 1.075 commits |
| 6 Conflitos | feita | 79 blocos em 5 grupos (15 cenários obrigatórios), dono de 22 estados, ordem dos 39 handlers de tick; 12 afirmações conferidas no fonte |
| 7 Estados e simulação | feita | 9 máquinas de estado em `states/`; simulação estática das cadeias sobre 34 estruturas, 5 biomas e 1.249 receitas, em 4 cenários; cerca de 8 afirmações conferidas no fonte |
| 8 Testes e Sentinela | feita | Sentinela `full` rodada; cerca de 63 testes lidos nos 15 pontos quentes; 218 relatórios locais e 14 logs de CI lidos; 38 testes que faltam especificados; KF-012 isolado 20 vezes |
| 9 Persistência | feita | 6 sondas de save escritas e rodadas duas vezes (worktree e repositório principal), 4 defeitos confirmados; roteiro de 8 cenários de reabrir para o autor |
| 10 Desempenho | feita, menos o Spark | log do jogo da 0.4.155 (118 `VC_COST`, 219 avisos de atraso, tempo por ofício); simulação de 2 biomas com JFR (20 mil amostras do servidor); escala acima de 14 aldeões **não medida** |
| 11 Compatibilidade, segurança, publicação | feita | 17 injeções conferidas por `javap` (2 repetidas pelo orquestrador); servidor dedicado medido pela simulação; workflows, dependências, licenças e releases lidos (`gh` só leitura); cliente com roteiro para o autor |
| 12 e 13 Consolidação e revisão independente | feitas | revisor Opus sem participação anterior conferiu no código as 17 S2 e uma amostra sorteada (semente 20261202) de 20 das 52 S3 confirmadas: 18 confirmadas, 17 em parte, 2 falso positivo; 11 grupos de causa comum |
| 14 a 17 Qualidade, escopo, roadmap, critérios | feitas | ISO 25010 com a régua de 13-11; MoSCoW; F0–F5 preservado; 30 critérios; relatório final de 30 itens |

## Fase 2: o que foi lido

| Área | Revisão | Arquivos lidos, por faixa |
|---|---|---|
| Entrada, eventos, mixins, rede, comandos | completa para os pontos de entrada | `VillageColonyMod`, `VillageColonyClient`, os 12 mixins, os 2 JSON de mixin, `fabric.mod.json`, 6 comandos, 5 payloads, cerca de 70 linhas de registro de evento |
| Ciclo e persistência | completa para o fluxo; parcial para o conteúdo | `VillageDetectionHandler`, `ColonyCycleRunner`, `VillageAdoption`, `ColonyMergeTrigger`, `ColonyMerge`, `ServerLifecycleHandler`, os 6 `PersistentState`, `SaveMigration`, `ColonySaveReader` |
| Trabalhador e tarefa | despacho e estados; o corpo de cada `*Work` não foi lido | `ProfessionType`, `ProfessionAssigner`, `VillagerRegistration`, `Task`, `TaskService`, `WorkAssignment`, `ColonyBrainInitializer`, `GoToWorkTargetTask`, 13 mecanismos de recuperação |
| Obra, ruas, terreno, estoque | fluxo e autoridade; algoritmos não lidos | `ConstructionPlanner`, `LotSeeking`, `SiteOpening`, `ConstructionResume`, `BuilderWork`, `BuilderPlacement`, `RoadGraphRefresh`, `RoadGraphBuilds`, `PathPaving`, `GroundKeeper`, `GroundSmoothing`, `BlockProtection`, `ColonyChests`, `ColonySupply` |

**Revisados nesta sessão:** cerca de 90 dos 753 tipos de produção, lidos por faixa e não inteiros, o que dá ≈ 12%.
O número é estimado a partir das listas dos subagentes. A lista por arquivo entra no `classes.json` na fase 3.

**Não lidos nesta sessão:** algoritmos de `GradeSurvey`/`GradePlan`, `HousePlans`, `RoadGraphMigration`, `RoadShape`,
`StructureFronts`, `ColonyAbandonment.judge`, `ColonyPathing.legToward` e o corpo das profissões
(`MinerWork`, `ShepherdHerding`, `FarmerWork` e as outras).

## Testes

Nesta sessão os testes foram **executados** (Sentinela `fast`), não **auditados**. A qualidade das asserções e dos
cenários é a fase 8.

## Regras

391 IDs, 300 citados no código. Fase 4: as 391 rastreadas até código e teste, por leitura da cláusula principal; ver [05](05-BUSINESS-RULES.md).

## Fase 3: o que foi lido

Oito subagentes só de leitura, com escopos separados, escreveram 20 fichas em `modules/`. Pelas listas das fichas,
foram lidos por faixa cerca de 300 dos 753 tipos de produção (≈ 40%, estimado). Cada ficha diz na seção 11 o que
**não** leu. Os maiores buracos que restam:

- corpo de `BuilderPlacement`, `BuildSiteScanner`, `LotLevel` e `StructureBlueprintReader`;
- algoritmos de ruas (`RoadLines`, `RoadRegions`, `NeighborhoodRoads`, `RoadShape`, `StructureFronts`);
- `ShepherdPens`, `PenEscape`, `FencedIn` por inteiro;
- telas do cliente e Mod Menu;
- comparação das chaves de tradução entre `en_us`, `pt_br` e `pt_pt`.

O orquestrador conferiu no fonte cerca de 30 afirmações. Elas aparecem como **C\*** no 08.
