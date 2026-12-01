# AUDIT-STATE — Operação Road to 1.0

> Estado vivo e curto. Sobrescreve, não acumula. Última atualização: 2026-12-01.

| Indicador | Valor |
|---|---|
| Fase atual | **4 concluída; parada para aprovação do autor** |
| Commit analisado | `5c807933` (`origin/main`, 0.4.155) |
| Branch | `docs/road-to-1.0`, local, sem push |
| Fases concluídas | 0, 1, 2, 3, 4 (5 de 18), ≈ 28% |
| Arquivos inventariados | 2.711 de 2.711 (100%) |
| Fichas de subsistema | 20 em `modules/` (12 subsistemas + 7 profissões + Zelador dentro de terreno) |
| Tipos de produção revisados por faixa | ≈ 300 de 753 (≈ 40%, estimado pelas fichas) |
| Regras identificadas / rastreadas | 391 / 391: validada 302 (34 com ressalva), substituída 26, sem validação 20, parcial 17, obsoleta 9, contraditória 8, sem evidência 7, duplicada 1, ambígua 1 |
| Descobertas | 59 abertas: 47 confirmadas no código, 12 hipóteses, 12 aguardam o autor; S2: 5, S3: 37, S4: 17; S0/S1: 0 |
| Falsos positivos | 2 (VC-CONFLICT-0001, VC-COMPAT-0001), mais 3 itens explicados |
| Testes executados | Sentinela `fast` de 12-01: unit PASS, property PASS, GameTest 1.307 de 1.308 (KF-012) |
| Bloqueadores da 1.0 | ainda não avaliados (fase 15); candidatos S2: VC-BUG-0001, VC-BUG-0002, VC-CONFLICT-0005, VC-CONFLICT-0011, VC-FEATURE-0002 |
| Decisões pendentes do autor | DEC-004, DEC-006 e 12 descobertas marcadas **D** no 08 |

Os três indicadores pedidos são independentes: progresso da **auditoria** ≈ 28%, progresso das **correções** 0%
(a auditoria não corrige nada) e **prontidão para lançamento** ainda não medida.

## Próximo passo

Fase 5, auditoria estática e dívida técnica: rodar as ferramentas que o projeto já tem (PMD, Error Prone/NullAway no
`build`, SpotBugs e Checkstyle por `scripts/audit/static-extra.init.gradle`), a duplicação (PMD CPD) e o ranking de
pontos quentes, cruzando o histórico do git com a complexidade do `classes.csv`. Antes de começar, pedir "ok" ao
autor, com o modelo recomendado (`CLAUDE.md` §0.2.2).
