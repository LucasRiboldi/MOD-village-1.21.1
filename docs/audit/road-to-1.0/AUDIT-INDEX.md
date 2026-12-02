# AUDIT-INDEX — Operação Road to 1.0

| Quero… | Onde |
|---|---|
| **ler o resultado da auditoria** | [21-FINAL-REPORT](21-FINAL-REPORT.md) |
| saber onde a auditoria está | [AUDIT-STATE](AUDIT-STATE.md) |
| retomar o trabalho | [AUDIT-HANDOFF](AUDIT-HANDOFF.md) |
| ver o plano e a precedência | [00-MASTER-PLAN](00-MASTER-PLAN.md) |
| ver versões, testes e estado do git | [01-BASELINE](01-BASELINE.md) |
| ver contagens de arquivos e classes | [02-PROJECT-INVENTORY](02-PROJECT-INVENTORY.md), [`machine-readable/`](machine-readable/) |
| entender o fluxo do mod | [03-ARCHITECTURE-MAP](03-ARCHITECTURE-MAP.md) |
| ver dependências e o ciclo de pacotes | [04-DEPENDENCY-MAP](04-DEPENDENCY-MAP.md) |
| ver eventos, mixins e comandos | [evidence/2026-12-01-fase2-entrada.md](evidence/2026-12-01-fase2-entrada.md) |
| ver um subsistema por dentro | [modules/](modules/README.md) |
| ver as regras e sua situação | [05-BUSINESS-RULES](05-BUSINESS-RULES.md), [rules/](rules/) |
| ver regra → código → teste | [06-TRACEABILITY-MATRIX](06-TRACEABILITY-MATRIX.md), `machine-readable/rules-matrix.csv` |
| ver dívida técnica, ferramentas e pontos quentes | [09-TECHNICAL-DEBT](09-TECHNICAL-DEBT.md), `machine-readable/hotspots.csv` |
| ver conflitos entre sistemas e dono dos estados | [07-CONFLICT-MATRIX](07-CONFLICT-MATRIX.md), [conflicts/](conflicts/) |
| ver máquinas de estado e a simulação das cadeias | [states/](states/README.md) |
| ver testes, cobertura, instabilidade e testes que faltam | [10-TEST-COVERAGE](10-TEST-COVERAGE.md), [tests/](tests/) |
| ver riscos do save, sondas e roteiro de reabrir | [12-SAVE-INTEGRITY](12-SAVE-INTEGRITY.md), `scripts/audit/check-save-integrity.sh`, [tests/roteiro-save.md](tests/roteiro-save.md) |
| ver desempenho, orçamento e o roteiro do Spark | [11-PERFORMANCE](11-PERFORMANCE.md), [tests/roteiro-spark.md](tests/roteiro-spark.md), `scripts/audit/jfr_hotspots.py` |
| ver compatibilidade e mixins | [13-COMPATIBILITY](13-COMPATIBILITY.md), [evidence/2026-12-02-mixins-1211.md](evidence/2026-12-02-mixins-1211.md), [tests/roteiro-cliente.md](tests/roteiro-cliente.md) |
| ver segurança, supply chain, licenças e release | [16-SECURITY](16-SECURITY.md) |
| ver a revisão independente e os grupos de causa | [review/revisao-independente.md](review/revisao-independente.md); 08 § Grupos de causa comum |
| ver a nota de qualidade e o painel de métricas | [17-QUALITY-ASSESSMENT](17-QUALITY-ASSESSMENT.md) |
| ver escopo, roadmap e caminho crítico | [14-RELEASE-ROADMAP](14-RELEASE-ROADMAP.md) |
| ver os critérios de lançamento | [15-RELEASE-CRITERIA](15-RELEASE-CRITERIA.md) |
| ver as decisões que o autor precisa tomar | [20-DECISION-REGISTER](20-DECISION-REGISTER.md) § Decisões de produto |
| ver os problemas encontrados | [08-FINDINGS](08-FINDINGS.md) |
| ver o que foi conferido na fase 3 | [evidence/2026-12-01-fase3-notas.md](evidence/2026-12-01-fase3-notas.md) |
| ver o que foi e o que não foi lido | [19-AUDIT-COVERAGE](19-AUDIT-COVERAGE.md) |
| ver decisões e conflitos de instrução | [20-DECISION-REGISTER](20-DECISION-REGISTER.md) |

## Dados estruturados

| Arquivo | Conteúdo | Gerado por |
|---|---|---|
| `machine-readable/files.csv` | todo arquivo versionado, com categoria e linhas | `scripts/audit/inventory.py` |
| `machine-readable/classes.json` | tipos de produção: métricas, dependências, testes e regras citadas. **Não é versionado (1,3 MB); gere com o script** | idem |
| `machine-readable/classes.csv` | o mesmo, achatado | idem |
| `machine-readable/summary.json` | totais | idem |
| `machine-readable/package-graph.json` | grafo de pacotes por bytecode | `jdeps` + `scripts/audit/arch_graph.py` |
| `machine-readable/chain-sources.json` | fontes de cada item cru por ofício e bioma, receitas por ofício, mecanismos de aparecer | leitura do código (fase 7) |
| `machine-readable/chain-simulation-*.json` | simulação das cadeias por bioma e estrutura | `scripts/audit/chain_sim.py` |
| `machine-readable/rules.csv` | catálogo das regras com citações | `scripts/audit/rules_catalog.py` |
| `machine-readable/rules-matrix.csv` | classificação por leitura, regra → código → teste | `scripts/audit/rules_matrix.py` |

## Documentos anteriores que continuam valendo

`docs/RULES.md` (regras), `docs/decisions/` (66 ADRs), `PROJECT_CONSTITUTION.md`,
`docs/audit/2026-11-13-avaliacao-qualidade.md` (ISO 25010 e o cronograma F0–F5) e
`docs/audit/RULE-RECONCILIATION.md`, `TEST-STRATEGY.md`, `RECOVERY-ROADMAP.md` (históricos, base das fases 4, 8 e 16).
O `docs/audit/SYSTEM-MAP.md` foi **superado** pelo 03 nos pontos listados no 03 §10.
