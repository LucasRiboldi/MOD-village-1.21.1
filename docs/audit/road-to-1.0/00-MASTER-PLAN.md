# 00 — Plano mestre da Operação Road to 1.0

**Início:** 2026-12-01 · **Branch:** `docs/road-to-1.0`, criada da `origin/main` `5c807933` · **Escolha do autor:** opção 🅱
(fases 0, 1 e 2, com parada para aprovação) com Opus 5.5 / Alto.

## Precedência

1. `CLAUDE.md` do projeto (inclui o modo temporário §0.2.2: um "ok" do autor por etapa, com modelo e força).
2. `PROJECT_CONSTITUTION.md` 1.2.0 e as ADRs aprovadas em `docs/decisions/`.
3. `docs/RULES.md`: índice único das regras do autor.
4. O pedido da operação, colado pelo autor em 2026-12-01.

Quando o pedido e uma regra acima discordam, vale a regra. O conflito fica registrado no
[20-DECISION-REGISTER](20-DECISION-REGISTER.md).

## O que esta operação aproveita, sem duplicar

| Já existe | Uso aqui |
|---|---|
| `docs/audit/SYSTEM-MAP.md` (06-10) | ponto de partida da arquitetura; as divergências ficam no 03 |
| `docs/audit/PROJECT-RECOVERY-AUDIT.md`, `RECOVERY-ROADMAP.md`, `RULE-RECONCILIATION.md`, `TEST-STRATEGY.md` | base histórica das fases 4, 8 e 16 |
| `PROJECT_AUDIT.md` (28-10) | baseline anterior, com as mesmas etiquetas de evidência |
| `docs/audit/2026-11-13-avaliacao-qualidade.md` | ISO 25010 nota 5,0, portões e cronograma F0–F5 até a 1.0; é o **roadmap existente** e será preservado |
| `scripts/assess/`, `scripts/audit/` | métricas, grafo por bytecode, cobertura, PIT, mixins, NBT, orçamento de tick |
| `scripts/test_lab.py` (Sentinela) | caminho oficial dos testes |
| `graphify-out/` | grafo de 24-11, desatualizado em relação a `5c807933` |

## Fases

| Fase | Documento | Estado |
|---|---|---|
| 0 Baseline | [01-BASELINE](01-BASELINE.md) | nesta sessão |
| 1 Inventário | [02-PROJECT-INVENTORY](02-PROJECT-INVENTORY.md) + `machine-readable/` | nesta sessão |
| 2 Arquitetura | [03-ARCHITECTURE-MAP](03-ARCHITECTURE-MAP.md), [04-DEPENDENCY-MAP](04-DEPENDENCY-MAP.md) | nesta sessão |
| 3 Subsistemas | `modules/` | pendente, depende de "ok" |
| 4 Regras | 05, 06 | pendente |
| 5 Estática e dívida | 09 | pendente |
| 6 Conflitos | 07 | pendente |
| 7 Estados e simulação | `modules/` | pendente |
| 8 Testes e Sentinela | 10 | pendente |
| 9 Persistência | 12 | pendente |
| 10 Desempenho | 11 | pendente |
| 11 Compatibilidade, segurança e publicação | 13, 16 | pendente |
| 12 Registro de descobertas | 08 | aberto desde a fase 1, recebe as descobertas de cada fase |
| 13 Revisão independente | 08 | pendente |
| 14 Qualidade ISO 25010 | 17 | pendente |
| 15 Escopo da 1.0 | 14 | pendente |
| 16 e 17 Roadmap e critérios | 14, 15 | pendente |

Os números de documento seguem a proposta do pedido. Só existe o documento da fase já feita.

## Regras desta operação

- A auditoria não altera código de produção, testes nem o build. Ela escreve só em
  `docs/audit/road-to-1.0/` e em `scripts/audit/inventory.py`.
- Cada fase termina em commit na branch. Push e PR só com pedido do autor.
- Subagentes são só de leitura, com escopos separados. O orquestrador consolida e
  confere o que eles afirmam antes de registrar como [FATO].
- Etiquetas de evidência: [FATO], [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO], [FALSO POSITIVO],
  [CONFIRMADO], [VALIDADO].
