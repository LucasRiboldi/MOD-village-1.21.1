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

## Sessão de 2026-12-01, continuação (fase 3)

- 8 subagentes Sonnet de leitura escreveram 20 fichas em `modules/` (índice em `modules/README.md`).
- O orquestrador conferiu cerca de 30 afirmações no fonte e consolidou o 08: 56 descobertas abertas e 2 falsos positivos.
- O 03 foi corrigido no §5 (PRODUCTION e EXPANSION mortos), no §6 (troca de ofício não ocorre em produção) e no §8
  (`mayBuildOver` é falso positivo como defeito).
- A sessão foi interrompida uma vez pelo limite de uso; o commit parcial `13e84adc` preservou o trabalho.

## Sessão de 2026-12-01, continuação (fase 4)

- Escolha 🅱: catálogo automático (`scripts/audit/rules_catalog.py`) e classificação das 391 regras por 5 subagentes
  de leitura, uma faixa de IDs cada, em `rules/`. A junção e a conferência de forma ficam no `scripts/audit/rules_matrix.py`.
- Resultado no [05](05-BUSINESS-RULES.md): nenhuma regra classificada como não implementada. O problema sistêmico é o
  texto das regras ter ficado para trás do código (VC-DOC-0005), e as regras de rua dependerem do modo (VC-CONFLICT-0011).
- O inventário passou a ignorar datas como "Regra 2026-11-02" (300 regras citadas, antes 302).

## Sessão de 2026-12-01, continuação (fase 5)

- Escolha 🅱. Ferramentas rodadas sem mudar o build: Error Prone/NullAway com `compileJava --rerun` (0 avisos), PMD
  (194 métodos acima de 15 de complexidade cognitiva), SpotBugs (121 avisos, triados por grupo), Checkstyle (38 mil
  avisos, 4 regras úteis) e o CPD novo (`scripts/audit/cpd.init.gradle`, 13 blocos duplicados).
- Pontos quentes por `scripts/audit/hotspots.py`: o pastor, o mineiro e o construtor concentram mudança e complexidade;
  45% dos commits de produção são de correção.
- Resultado no [09](09-TECHNICAL-DEBT.md); o 08 passou a 64 descobertas.

## Sessão de 2026-12-01/02, continuação (fase 6)

- Escolha 🅲: 5 subagentes de leitura (espaço, economia e jogador, IA e navegação, save e dono, ordem do tick) em
  `conflicts/`. Quatro deles pararam no limite de uso e foram retomados pelo `SendMessage`.
- O [07](07-CONFLICT-MATRIX.md) consolida os 15 cenários, a matriz subsistema × subsistema, os estados com duas fontes
  de verdade e a ordem do tick. A severidade do grupo de economia foi normalizada.
- O 08 passou a 81 descobertas. A fusão de colônias e o Brain × resgate concentram os conflitos.

## Sessão de 2026-12-02 (fase 7)

- Escolha 🅲. Dois subagentes modelaram 9 máquinas de estado em `states/`. Um terceiro extraiu do código as fontes de
  cada item cru (`chain-sources.json`).
- O `scripts/audit/chain_sim.py`, novo, cruza as fontes, as receitas do jar 1.21.1 e as estruturas `.nbt`, com a troca
  de bioma. Resultado em `states/cadeias-simulacao.md`.
- O 08 passou a 92 descobertas. O VC-BUG-0015 (`MineStepDown` nulo) caiu como falso positivo. O 03 §8 foi corrigido.

## Sessão de 2026-12-02 (fase 8)

- Escolha 🅲. Primeira Sentinela `full` local completa: tudo PASS, mas o PIT em 85% está no limite exato.
- Três subagentes de leitura escreveram `tests/`: qualidade das asserções, testes que faltam (38 especificações) e
  infraestrutura e instabilidade.
- KF-012: 20 rodadas isoladas num worktree descartável, já removido, deram 0 falhas. Isso combina com interferência,
  mas não prova.
- O 08 passou a 96 descobertas.

## Sessão de 2026-12-02 (fase 9)

- Escolha 🅲. Seis sondas de save em `scripts/audit/probes/save/`, rodadas por `scripts/audit/check-save-integrity.sh`:
  quatro defeitos confirmados (versão futura, fusão com duas obras, `resetAll`, estados sem versão que apagam em
  silêncio). Nenhuma duplicação de item.
- Roteiro de 8 cenários de reabrir o mundo para o autor jogar: `tests/roteiro-save.md`.
- O worktree do subagente foi removido. A branch `worktree-agent-ab4d71aecd342b409`, criada pela ferramenta e sem
  commits, ficou como estava.

## Sessão de 2026-12-02 (fase 10)

- Escolha 🅲. O `latest.log` do autor (0.4.155) passou pelo `cost_ledger`, `time_ledger` e `game_report`. A simulação de
  planície e deserto (`biome_sim.py --days 2`) rodou sob o JFR, e o `scripts/audit/jfr_hotspots.py`, novo, agrupa as
  amostras.
- Resultado no [11](11-PERFORMANCE.md): o ciclo longo estoura 50 ms no jogo real; o `RoadGraphRefresh` é o maior
  custo fora da medição; 8 de 9 ofícios violam a Regra 51; os 219 avisos de atraso não se explicam pelo ciclo.
- Pendente: o Spark do autor.

## Sessão de 2026-12-02 (fase 11)

- Escolha 🅲. Os 17 alvos de mixin existem no 1.21.1 (`javap`); o MCP deu 4 falsos positivos. O servidor dedicado roda.
  O cliente ficou com roteiro para o autor.
- Segurança e publicação no [16](16-SECURITY.md): a `v0.4.155-alpha` foi criada fora do `release.yml`, com o CI
  vermelho (VC-REL-0001); a origem das texturas e das estruturas `majest_` não está documentada (VC-LIC-0001).
- O 08 passou a 108 descobertas.

## Sessão de 2026-12-02 (fases 12 e 13)

- Escolha 🅱. Um revisor independente (subagente Opus sem participação anterior) conferiu no código 37 descobertas.
  Derrubou duas (VC-CONFLICT-0011: a ADR-065 decide tirar a trava; VC-BUG-0016: a areia só aparece com o baú vazio),
  rebaixou 16 e acrescentou duas (VC-COMPAT-0005, VC-CONFLICT-0025). Restam 7 descobertas S2.
- O 08 ganhou a coluna de veredito da revisão nas 37 linhas e a seção "Grupos de causa comum" (G1 a G11).

## Sessão de 2026-12-02 (fases 14 a 17)

- Escolha 🅲. ISO 25010 com a régua de 13-11: média ponderada **4,7** (era 5,0). Escopo MoSCoW e roadmap F0–F5
  preservado, com caminho crítico. 35 critérios de lançamento depois das decisões de 12-02 (3 verdes). 11 decisões de produto para o autor.
  Relatório final em 30 itens.
- **A auditoria terminou.** O próximo trabalho é de correção e começa pelas decisões do autor.

## Como retomar

```bash
git switch docs/road-to-1.0
git fetch && git log --oneline docs/road-to-1.0..origin/main -- src   # código mudou desde 5c807933?
python -I scripts/audit/inventory.py docs/audit/road-to-1.0/machine-readable   # refaz o inventário, se mudou
```

1. Ler `AUDIT-STATE.md`, depois este arquivo, depois o `AUDIT-INDEX.md`.
2. Se `src/` mudou desde `5c807933`: refazer o inventário e conferir as linhas citadas no 03 e no 08 para os arquivos alterados.
3. A auditoria terminou: o próximo passo é a correção (F0 e F1 do 14), depois das decisões do autor.

**Para a correção:** cada descoberta tem o teste especificado em `tests/testes-que-faltam.md`. Comece pelo teste de
caracterização, confirme que falha pelo motivo certo, corrija, rode a Sentinela e refaça a medida com o script da
auditoria correspondente.
