# 19 — Cobertura da auditoria

Mostra o que foi **inventariado** (contado por script) e o que foi **revisado** (lido por pessoa ou agente com uma pergunta).
Uma coisa não implica a outra.

## Por fase

| Fase | Estado | Cobertura |
|---|---|---|
| 0 Baseline | feita | git, ferramentas, Sentinela `fast` rodada |
| 1 Inventário | feita | 2.711 de 2.711 arquivos versionados classificados; 784 de 784 arquivos `.java` de produção medidos |
| 2 Arquitetura | feita, nível de fluxo | ver abaixo |
| 3 a 17 | pendentes | — |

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

391 IDs contados e 302 citados no código. **Nenhuma** regra foi rastreada até teste e evidência; isso é a fase 4.
