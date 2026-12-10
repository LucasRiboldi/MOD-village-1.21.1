# 06 — Matriz de rastreabilidade

**Fase 4.** Commit: `5c807933`.

A matriz completa, uma linha por regra, está em [`machine-readable/rules-matrix.csv`](machine-readable/rules-matrix.csv):

```text
id | class | reservation | title | sections | state | adrs | code | test | note | prod_classes | tests
REGRA → classe → ADR → seção do RULES.md → CÓDIGO (arquivo:linha) → TESTE (arquivo:linha) → observação
```

As colunas `code` e `test` vêm da leitura (as tabelas em [rules/](rules/)). As colunas `prod_classes` e `tests` vêm da
contagem de citações (`rules.csv`). Os caminhos usam prefixos curtos. O prefixo depende da faixa: `M:`, `C/` ou
`main/java/com/villagecolony/` para produção; `G:`, `TG/` ou `gametest/...` para GameTest; `T:` ou `TU/` para unitário.
A legenda de cada faixa está no topo do arquivo correspondente.

## Para regenerar

```bash
python -I scripts/audit/inventory.py docs/audit/road-to-1.0/machine-readable   # gera classes.json
python -I scripts/audit/rules_catalog.py docs/audit/road-to-1.0/machine-readable
python -I scripts/audit/rules_matrix.py                                         # sai 1 se a forma estiver errada
```

## Cobertura por citação, sem leitura

| Medida | Regras |
|---|---:|
| Citadas em produção | 300 |
| Citadas em teste | 299 |
| Sem citação em produção nem em teste | 70 |
| Que aparecem em mais de uma seção do RULES.md | 15 |

Uma regra sem citação pode estar implementada. Na leitura, nenhuma das 391 foi classificada como `nao-implementada`;
as sem citação foram achadas pela coluna "Implementação" ou pelo nome da classe. Sete ficaram `sem-evidencia`.

## Relação com o `docs/testing/regras-e-testes.md`

O `scripts/rule_coverage.py` já gera um mapa regra → teste: 290 regras citadas, 85 só pela classe, 2 sem teste e 14
fora de vigor. A diferença para esta matriz é que aqui cada linha teve **a asserção lida**. Por isso a matriz acha
`sem-validacao` (20) e `parcial` (17) onde o mapa antigo vê "cita".
