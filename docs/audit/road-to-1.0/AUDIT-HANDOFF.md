# AUDIT-HANDOFF — Operação Road to 1.0

## Sessão de 2026-12-01 (Claude, Opus 5.5)

**Feito:**

- Fase 0: baseline em [01-BASELINE](01-BASELINE.md), com a Sentinela `fast` rodada (`reports/test-runs/20261201T165745Z`).
- Fase 1: script `scripts/audit/inventory.py`, só leitura, que gera `machine-readable/` (`files.csv`, `classes.json`,
  `classes.csv`, `summary.json`). O resumo está em [02](02-PROJECT-INVENTORY.md).
- Fase 2: quatro subagentes só de leitura (Sonnet), com escopos separados (entrada, ciclo e save, trabalhador e tarefa,
  obra, ruas, terreno e estoque). O orquestrador conferiu oito afirmações no fonte. O grafo de pacotes por `jdeps` está
  em `machine-readable/package-graph.json`.
  Os resultados estão em [03](03-ARCHITECTURE-MAP.md), [04](04-DEPENDENCY-MAP.md) e na
  [evidência da entrada](evidence/2026-12-01-fase2-entrada.md).
- O registro de descobertas foi aberto em [08](08-FINDINGS.md), com 25 itens, e as decisões em [20](20-DECISION-REGISTER.md).

**Não feito:** nenhuma alteração em produção, teste ou build. Nenhuma instalação. Nenhum push.

**Limitações:** o graphify está defasado (24-11) e só serviu para orientar. Os relatórios completos dos subagentes de ciclo,
trabalhador e obra não foram copiados por inteiro; o que importa está condensado no 03 e no 08. Eles podem ser refeitos
com os mesmos escopos descritos no 19.

## Como retomar

```bash
git switch docs/road-to-1.0
git fetch && git log --oneline docs/road-to-1.0..origin/main -- src   # código mudou desde 5c807933?
python -I scripts/audit/inventory.py docs/audit/road-to-1.0/machine-readable   # refaz o inventário, se mudou
```

1. Ler `AUDIT-STATE.md`, depois este arquivo, depois o `AUDIT-INDEX.md`.
2. Se `src/` mudou desde `5c807933`: refazer o inventário e conferir as linhas citadas no 03 e no 08 para os arquivos alterados.
3. Seguir para a fase 3, só com "ok" do autor.

**Sugestão para a fase 3:** uma ficha por subsistema dos 12 listados no AUDIT-STATE, em `modules/`. Subagentes só de
leitura por grupo de subsistemas, e o corpo das profissões lido de verdade, que foi o que faltou na fase 2.
