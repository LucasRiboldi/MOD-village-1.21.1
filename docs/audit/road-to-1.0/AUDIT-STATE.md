# AUDIT-STATE — Operação Road to 1.0

> Estado vivo e curto. Sobrescreve, não acumula. Última atualização: 2026-12-01.

| Indicador | Valor |
|---|---|
| Fase atual | **10 concluída, menos o Spark que depende do autor; parada para aprovação** |
| Commit analisado | `5c807933` (`origin/main`, 0.4.155) |
| Branch | `docs/road-to-1.0`, local, sem push |
| Fases concluídas | 0 a 10 (11 de 18), ≈ 61% |
| Arquivos inventariados | 2.711 de 2.711 (100%) |
| Fichas de subsistema | 20 em `modules/` (12 subsistemas + 7 profissões + Zelador dentro de terreno) |
| Tipos de produção revisados por faixa | ≈ 300 de 753 (≈ 40%, estimado pelas fichas) |
| Regras identificadas / rastreadas | 391 / 391: validada 302 (34 com ressalva), substituída 26, sem validação 20, parcial 17, obsoleta 9, contraditória 8, sem evidência 7, duplicada 1, ambígua 1 |
| Descobertas | 100 abertas: 81 confirmadas (código, sonda ou medida), 19 hipóteses, 13 aguardam o autor; S2: 15, S3: 60, S4: 25; S0/S1: 0 |
| Falsos positivos | 2 (VC-CONFLICT-0001, VC-COMPAT-0001), mais 3 itens explicados |
| Testes executados | Sentinela `full` `20261202T021923Z`: tudo PASS (1.308 GameTests, auditoria, PIT 85% no limite); KF-012 isolado 0/20; 77% das baterias inteiras históricas limpas |
| Bloqueadores da 1.0 | ainda não avaliados (fase 15); 12 candidatos S2 no 08, entre eles VC-BUG-0018 (obra parada para sempre), VC-FEATURE-0006 (construções só pela rede de aparecer) e VC-CONFLICT-0012 (fusão) |
| Decisões pendentes do autor | DEC-004, DEC-006 e 12 descobertas marcadas **D** no 08 |

Os três indicadores pedidos são independentes: progresso da **auditoria** ≈ 61%, progresso das **correções** 0%
(a auditoria não corrige nada) e **prontidão para lançamento** ainda não medida.

## Próximo passo

Fase 11, compatibilidade, segurança e publicação: os 12 mixins contra o Minecraft 1.21.1 real (o MCP de código-fonte
voltou a conectar), servidor dedicado e cliente Vanilla, permissões dos comandos, GitHub Actions, dependências,
licenças e o processo de release. Pendente da fase 10: o Spark do autor ([tests/roteiro-spark.md](tests/roteiro-spark.md)).
Antes de começar, pedir "ok" ao autor, com o modelo recomendado (`CLAUDE.md` §0.2.2).
