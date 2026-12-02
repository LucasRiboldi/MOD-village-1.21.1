# AUDIT-STATE — Operação Road to 1.0

> Estado vivo e curto. Sobrescreve, não acumula. Última atualização: 2026-12-01.

| Indicador | Valor |
|---|---|
| Fase atual | **12 e 13 concluídas; parada para aprovação** (com o autor: Spark e os roteiros de save e de cliente) |
| Commit analisado | `5c807933` (`origin/main`, 0.4.155) |
| Branch | `docs/road-to-1.0`, local, sem push |
| Fases concluídas | 0 a 13 (14 de 18), ≈ 78% |
| Arquivos inventariados | 2.711 de 2.711 (100%) |
| Fichas de subsistema | 20 em `modules/` (12 subsistemas + 7 profissões + Zelador dentro de terreno) |
| Tipos de produção revisados por faixa | ≈ 300 de 753 (≈ 40%, estimado pelas fichas) |
| Regras identificadas / rastreadas | 391 / 391: validada 302 (34 com ressalva), substituída 26, sem validação 20, parcial 17, obsoleta 9, contraditória 8, sem evidência 7, duplicada 1, ambígua 1 |
| Descobertas | 108 abertas após a revisão independente: 90 confirmadas, 18 hipóteses, 15 aguardam o autor; **S2: 7**, S3: 69, S4: 32; S0/S1: 0; 11 grupos de causa comum |
| Falsos positivos | 5 no 08 (2 da revisão independente: VC-CONFLICT-0011, VC-BUG-0016), mais 3 explicados e 19 da fase 6 |
| Testes executados | Sentinela `full` `20261202T021923Z`: tudo PASS (1.308 GameTests, auditoria, PIT 85% no limite); KF-012 isolado 0/20; 77% das baterias inteiras históricas limpas |
| Bloqueadores da 1.0 | a decidir na fase 15; as 7 S2 que a revisão manteve: VC-BUG-0009, 0018, 0019, VC-CONFLICT-0012, 0018, VC-FEATURE-0007, VC-PERF-0004 |
| Decisões pendentes do autor | DEC-004, DEC-006 e 12 descobertas marcadas **D** no 08 |

Os três indicadores pedidos são independentes: progresso da **auditoria** ≈ 78%, progresso das **correções** 0%
(a auditoria não corrige nada) e **prontidão para lançamento** ainda não medida.

## Próximo passo

Fases 14 a 17: nova avaliação ISO 25010 com a mesma régua da de 13-11, escopo da 1.0 (MUST/SHOULD/COULD/WON'T, com
as decisões do autor que estão pendentes), roadmap até a 1.0.0 e critérios de lançamento. Antes de começar, pedir "ok"
ao autor, com o modelo recomendado (`CLAUDE.md` §0.2.2).
