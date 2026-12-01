# 08 — Registro central de descobertas

**Aberto na fase 1.** Commit analisado: `5c807933`. Os IDs são permanentes, e uma descoberta descartada continua na
lista como falso positivo.

Este registro é **preliminar**. As descobertas vêm do inventário e da recuperação arquitetural, que leram o código mas
não reproduziram nada em jogo. Os campos completos do formulário da fase 12 (reprodução, correção proposta, teste,
critério de aceitação, marco) são preenchidos quando a fase dona de cada item a investigar. Severidade (S0–S4) e
prioridade (P0–P4) são **propostas** e passam pela revisão independente da fase 13.

Legenda de estado: **C** = confirmado no código; **H** = hipótese sobre o efeito; **D** = aguarda decisão do autor.
Caminhos relativos a `src/main/java/com/villagecolony/`.

| ID | Título | Subsistema | S | P | Estado | Evidência | Fase dona |
|---|---|---|---|---|---|---|---|
| VC-BUG-0001 | Obra recusada depois de nivelar deixa o terreno alterado sem obra | Construção × Terreno | S2 | P1 | C no código; H na frequência | `fabric/work/SiteOpening.java:267` (`LotTerraform.level`) roda antes das recusas `:280`, `:290` e do registro `:293` | 6 |
| VC-BUG-0002 | Tarefa reservada por aldeão em chunk descarregado fica presa | Tarefas | S2 | P1 | C (não há `ENTITY_UNLOAD`/`CHUNK_UNLOAD`); H no impacto | `grep` em 01-12; `WorkTime.java:113-125` trata como OFF | 7 |
| VC-BUG-0003 | `Task.release` lança exceção sobre tarefa que já não está segura, com 4 guardas soltando por critérios diferentes | Tarefas | S2 | P2 | C no lançamento; H no caminho | `core/task/model/Task.java:234-239`; comentário em `FarmerWork.java:249` | 6 |
| VC-CONFLICT-0001 | `mayBuildOver` não protege obra aberta, só infraestrutura terminada | Ruas × Construção | S2 | P2 | C no código; H no efeito (calçada sobre coluna de obra) | `fabric/integration/BlockProtection.java:96-100`; `isColonyBuilt` (`:138`) inclui `isOpenSite` e `mayBuildOver` não | 6 |
| VC-CONFLICT-0002 | `HomeLeash` solta as tarefas mas mantém `WorkTargets`, e a tarefa do Brain pode reescrever o alvo antigo | IA × Recuperação | S3 | P2 | C no código; H no efeito | `HomeLeash.java:103-106`; `GoToWorkTargetTask` `keepRunning` | 6 |
| VC-CONFLICT-0003 | O mineiro escreve terreno (`MineYard`, `MineFloor`, `MineGate`, `MinerHands`), e a Regra 364 diz "só o Zelador e a obra nova" | Mineiro × Terreno | S3 | P2 | C, **D**: a regra precisa ser lida pelo autor (a mina é exceção?) | `MineYard:68,109,135,153`; `docs/RULES.md` linha da Regra 364 | 4 |
| VC-CONFLICT-0004 | Sem reserva de item: `ColonySupply.take` pode craftar consumindo o que outro ofício conta como estoque | Estoque | S3 | P2 | H | `ChestInventoryReader:283` ("não vira reserva"); `ColonySupply.craft` | 6 |
| VC-FEATURE-0001 | A colônia usa baús **do jogador** dentro da caixa da vila | Estoque × Jogador | S3 | P1 | C, **D**: comportamento de produto | `VillageChests.around` via `ColonyChests.nearestFirst` | 15 |
| VC-SAVE-0001 | 5 dos 6 `PersistentState` não têm versão de esquema nem teste de migração | Persistência | S3 | P1 | C | só `SaveMigration.CURRENT=1` no `ColonySavedData`; `MineSave` descarta a mina se `SHAPE_VERSION != 9` | 9 |
| VC-SAVE-0002 | `onServerStopping` sem `try/finally`: uma exceção na cópia pula a limpeza dos registros | Persistência | S3 | P2 | C no código; H no efeito (troca de mundo no mesmo processo) | `fabric/event/ServerLifecycleHandler.java:242-275` | 9 |
| VC-SAVE-0003 | A fusão não move `ACTIVITY_TRACES`, então o histórico da colônia absorvida some no próximo carregamento | Persistência × Fusão | S4 | P3 | C | `core/coordination/ColonyMerge.java` sem referência; `ActivityTraceSave.java:120` | 9 |
| VC-PERF-0001 | Mais de 30 handlers de tick em `fabric/work` rodam fora do `CycleCost`, sem medição de custo | Desempenho | S3 | P1 | H | lista em `evidence/2026-12-01-fase2-entrada.md` | 10 |
| VC-PERF-0002 | `WorldChunkBlockChangeMixin` roda em todo `setBlockState` de chunk | Desempenho × Compatibilidade | S3 | P2 | H no custo | `fabric/mixin/WorldChunkBlockChangeMixin.java:23` | 10 |
| VC-COMPAT-0001 | `MoveToTargetTaskMixin` age sobre todo `MobEntity`, não só sobre trabalhadores | Compatibilidade | S2 | P1 | H (depende de `ColonyPathing.legToward`) | `fabric/mixin/MoveToTargetTaskMixin.java:28-33` | 11 |
| VC-COMPAT-0002 | `HostileSpawnMixin` muda o spawn global de monstros | Compatibilidade | S3 | P2 | C | `fabric/mixin/HostileSpawnMixin.java:28-33` | 11 |
| VC-ARCH-0001 | Um ciclo de 10 pacotes, com raiz e `fabric.*`, sustentado por 8 registros estáticos globais | Arquitetura | S4 | P3 | C | [04-DEPENDENCY-MAP](04-DEPENDENCY-MAP.md) | 5 |
| VC-ARCH-0002 | `LandPathNodeMakerMixin.getJumpOnTopNode` tem lógica própria, e a regra diz que o mixin só delega | Arquitetura | S4 | P3 | C | `fabric/mixin/LandPathNodeMakerMixin.java:77-85`; AGENTS.md "Invariantes" | 5 |
| VC-ARCH-0003 | `ColonyState.PRODUCTION` e `EXPANSION` não são atribuídos por nenhum `setState` | Colônia | S4 | P3 | C no `setState`; H em código morto (falta ler `ColonyAbandonment.judge`) | único `setState`: `fabric/event/VillageAdoption.java:114` | 5 |
| VC-DEBT-0001 | 386 campos estáticos mutáveis, limpos pelo `ServerMemory` (219 classes inscritas) | Arquitetura × Persistência | S3 | P2 | C na contagem; H no risco | inventário §3; `core/type/ServerMemory.java:38-85` | 5, 9 |
| VC-SEC-0001 | `/vc salvar` e `/vc blocos` sem nível de permissão | Segurança | S3 | P2 | H | `fabric/command/SnapshotCommand.java:88`, `BlockCommand.java:37` | 11 |
| VC-TEST-0001 | GameTest instável `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates` (KF-012) | Testes | S3 | P1 | C: falhou em 15 de 218 relatórios locais e na Sentinela `20261201T165745Z` | `reports/test-runs/*/…/gametest-report.xml` | 8 |
| VC-TEST-0002 | Nenhum teste cita as 12 classes de mixin pelo nome; a cobertura é só indireta | Testes | S3 | P2 | C na citação; H na lacuna | [evidência](evidence/2026-12-01-fase2-entrada.md) | 8 |
| VC-DOC-0001 | `SYSTEM-MAP.md` de 06-10 desatualizado em 9 pontos; o `CLAUDE.md` diz "oito profissões" e o enum tem 9; comentários dizem "5 minutos" de atenção, mas a constante não existe | Documentação | S4 | P2 | C | [03 §10](03-ARCHITECTURE-MAP.md) | 14 doc |
| VC-DOC-0002 | O javadoc de `VillageColonyMod.STORAGES` diz "não é persistido", mas é | Documentação | S4 | P2 | C | `VillageColonyMod.java:90-94` × `ServerLifecycleHandler.java:119-123, 312-316` | 9 |
| VC-DOC-0003 | `docs/RULES.md` não tem a Regra 387; os IDs vão de 1 a 392 com essa lacuna | Regras | S4 | P2 | C | contagem do inventário §5 | 4 |

## Falsos positivos e itens já conhecidos

| Suspeita | Por que não entra como descoberta nova |
|---|---|
| Trabalhador fantasma, removido sem morte | Já é conhecido e medido de propósito por `fabric/event/PhantomWorkerLog.java`; a decisão "ausência não é morte" está no próprio javadoc |
| "Um subagente não achou `PhantomWorkerLog`" | A classe existe em `fabric/event/`; o subagente procurou em `fabric/work` |
| `ChestTransfer` perde item quando o segundo depósito falha | Risco baixo: os itens saíram dos mesmos baús, então há espaço para voltar, salvo se outro processo encheu os baús no mesmo tick. Fica [INFERÊNCIA], sem ID |

## Contagem

| | Total |
|---|---:|
| Descobertas registradas | 25 |
| Confirmadas no código (C, total ou parcial) | 21 |
| Só hipótese (H) | 4 |
| Aguardam decisão do autor (D) | 2 |
| S0 ou S1 | **0** |
