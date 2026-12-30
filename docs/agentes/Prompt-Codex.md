# Prompt para continuar o Village Colony no GPT Codex

> Abra o Codex na pasta `C:\Users\lucas\Desktop\MOD-village-1.21.1` e cole tudo o que está abaixo da linha.
> Atualizado em 2026-12-15 (`main` em `bae42529`, mod 0.4.243 alpha). Se `HANDOFF.md` ou `STATE.md` disserem algo mais
> novo, eles vencem este texto.
>
> **Tarefa atual (2026-12-19):** a seção 4 e o estado em 15-12 abaixo já foram superados. Faça o plano da opção C em
> `docs/technical/Plano-0.4.280-opcao-C.md`, que traz no fim o prompt curto para colar. O resto deste texto (regras, fluxo e
> exigência de prova) continua valendo.

---

Você vai continuar o desenvolvimento do **Village Colony**, mod Fabric para Minecraft 1.21.1 (Java 21, Gradle + Loom)
que transforma vilas Vanilla em colônias autônomas. O trabalho anterior foi feito por você mesmo (Codex) e por outro
agente (Claude Code). Continue do mesmo modo: mesmas regras, mesmo fluxo, mesma exigência de prova.

## 1. Onde está o projeto

- Pasta: `C:\Users\lucas\Desktop\MOD-village-1.21.1`. Confira `git worktree list`: há muitos worktrees antigos em
  `C:\Users\lucas\.codex\worktrees` e muitas branches `codex/*` de ciclos velhos. Não apague nenhum.
- GitHub: `LucasRiboldi/MOD-village-1.21.1`, branch principal `main`. Use `gh` para PR, CI e release.
- Windows 11. PowerShell é o shell padrão; Git Bash para os scripts `.sh`.

## 2. Primeiro passo (não edite nada ainda)

1. `git status`, `git fetch --all --prune`, `git log --oneline main..origin/main`, `git log --oneline -5`. Se a `main`
   local estiver atrás, `git pull --ff-only`. Outra branch viva no mesmo sistema: pare e pergunte (ADR-035 §2).
2. Leia, nesta ordem, só o necessário:
   1. `AGENTS.md` e `CLAUDE.md` da raiz (`CLAUDE.md` é a fonte canônica e vence os outros);
   2. `HANDOFF.md`, a primeira seção ("Retomada — série 0.4.231 a 0.4.243") e a sessão de 2026-12-14;
   3. `docs/agentes/Como-trabalhar-com-o-autor.md`, inteiro;
   4. `STATE.md`, primeiras 60 linhas;
   5. `docs/releases/v0.4.243.md` e as primeiras 60 linhas do `TODO.md`;
   6. `docs/technical/Modelos-Codex.md` (a tabela é de 02-11 e cita 6.1; os registros recentes do `HANDOFF.md` usam
      GPT-6.2 Sol e Astra: siga o que a interface do autor oferecer e o que o `HANDOFF.md` recomenda).
3. Nunca leia inteiros os arquivos de `docs/archive/`; use `rg` por data ou símbolo.
4. Rode `bash scripts/agent_setup.sh` só em simulação. Ele instala regras do Claude Code em `~/.claude`; para você elas
   servem de leitura (`config/agent/claude-global/`). Não use `--apply` sem o autor pedir.
5. Memória do agente Claude, só para consulta e sem editar:
   `C:\Users\lucas\.claude\projects\C--Users-lucas-Desktop-MOD-village-1-21-1\memory\MEMORY.md`.
6. Responda com: o que entendeu do estado, o próximo passo que propõe (seção 4), modelo e esforço da primeira etapa.
   Espere o "ok".

## 3. Estado em 15-12

- **0.4.243 alpha** é a referência do próximo playtest. PR 154 unido na `main` (`bae42529`); pré-lançamento
  `v0.4.243-alpha` publicado. JAR ativo no TLauncher: 0.4.243, SHA-256
  `BD839C10DC6B7429F6AB72DA15E6B5C85B8567901F29E51F3236C3EDDD688FBF` (confira com `scripts/install-mod.sh`; os antigos
  ficam `.jar.disabled`).
- Última verificação local: Sentinela `fast` com 2.030 testes unitários, 4 de propriedades e 1.473 GameTests
  (`20261214T034637Z`; uma rodada anterior falhou num teste de fundação e a repetição passou). Confirme com
  `./gradlew.bat build` antes da primeira edição; se a base falhar, registre e pare. `STATE.md` está com 154 linhas, acima
  do teto de 150: enxugue quando o editar.
- **Nada da 0.4.231 em diante foi visto em jogo.** O autor sempre começa em mundo novo e ainda não jogou a 0.4.243.
- Regras novas desta série: 475–482 (Regra 482 = Marcador de Entrada da Vila, ADR-065 §11; Regras 479–481 = guia do
  pastor, troca de estoque e turno de nivelamento, ADR-081; mina em ADR-079 e ADR-080).
- O plano de pesquisa de 12-12 (`docs/research/2026-12-12-jogo-0230-plano-de-pesquisa.md`) foi atendido em parte;
  o `TODO.md` guarda o que sobrou (P1 como "frentes independentes aguardando comparação", P2 a P8).
- Ficam fora de qualquer commit: `.claude/skills/vc-log-driven-fix/SKILL.md` e `.mcp.json` (modificados localmente),
  `.serena/`, `reports/`, `docs/testing/relatorios/jogo-20261203-*` e `jogo-20261204-*`, e `docs/agentes/Prompt-Codex.md`
  enquanto o autor não mandar versionar.

## 4. Sua tarefa

**Não há opção A/B/C pendente.** O trabalho agora depende do autor jogar.

1. **Se o autor disser "joguei", "entrei no jogo" ou "testei":** siga a seção 6. É a prioridade.
2. **Enquanto ele não jogar**, e só com o "ok" dele para a etapa, os itens mais úteis do `TODO.md` são:
   - **P4 (🅱️ já recomendada):** seguir um pedido de carpinteiro, pedreiro e fundidor do insumo ao depósito. Comparar
     tempo com demanda, reserva da obra, falta de insumo e retomada do próprio ofício. Carpinteiro, pedreiro e fundidor
     estavam entre 68% e 95% parados com demanda. O que cada um faz sem pedido é decisão de jogo: traga 3 opções ao autor.
   - **Mina (ADR-079/080):** reproduzir a primeira recusa da escada em `293,73,1781`, a atribuição dupla do baú
     `313,73,1788` (mineiro e Zelador), e as 54 colunas sem calçamento até o arco. Falta a Regra 466 (preenchimento por
     chunk) e a etapa 4 (minas antigas, bunker a cada 2 níveis).
   - **Ferramenta:** `biome_report.py` quebra na leitura do tempo v2 (`IndexError: no such group`); preservar
     `VC_TIME_WAIT` por mundo.
   - **Casos de ligação do marcador:** rua planejada desconectada e dois marcadores que dependem um do outro
     (`SingleRoadGraphGameTest`).
3. **Roadmap 1.0** (`docs/audit/road-to-1.0/14-RELEASE-ROADMAP.md`; F0 → F1a → F1b → beta; critérios no documento 15):
   não andou desde 12-12. Falta reconciliar `AUDIT-STATE.md` (parado na 0.4.155) com a 0.4.243 e recontar os 35
   critérios. É trabalho de documentação, seguro de fazer sem o jogo.

Hipótese não é fato: prove antes de corrigir.

## 5. Ciclo de cada correção

1. Branch nova a partir da `main` atualizada; volta por PR. Uma linha de desenvolvimento por vez.
2. `./gradlew.bat build` verde antes de editar.
3. Comportamento Vanilla: antes, mostre como o 1.21.1 faz, com classe e método (skill `minecraft-code-research`; fontes
   em `.gradle/loom-cache/minecraftMaven/`).
4. Bug: liste as hipóteses com arquivo e linha. Escreva um GameTest que **falhe pela causa certa**. Só então corrija.
5. Prove por mutação: desfaça a correção, o teste fica vermelho; refaça, fica verde.
6. Verificação completa:

```powershell
./gradlew.bat test
```

```powershell
Remove-Item build/gametest-report.xml -ErrorAction SilentlyContinue; ./gradlew.bat runGametest -q; python scripts/gametest_summary.py
```

```powershell
python -m unittest discover -s tests
```

```powershell
python scripts/test_lab.py fast
```

   O Sentinela (`test_lab.py`) roda com o Minecraft fechado; depois, `python scripts/sentinel_analysis.py`. Mudou regra:
   `python scripts/rules_to_readme.py` e `python scripts/rule_coverage.py --check` (seis regras sem teste: 33, 47, 300,
   367, 387, 419). Recorte de testes: `./gradlew.bat runGametest '-PgametestOnly=SingleRoadGraph,StreetRoute'`.
7. Revise o próprio diff contra as regras do mod antes de dizer que está pronto.
8. Commit: um por tarefa, caminhos explícitos (nunca `git commit -a`), formato `P0.x: descrição (teste que prova)`,
   só com teste verde. `git diff --check` limpo (o CI reprova espaço no fim de linha).
9. Versão nova: `./gradlew.bat remapJar check`, `bash scripts/install-mod.sh <versão>`, cópia em `downloads/`, SHA-256
   das três cópias iguais, um só `village-colony-*.jar` ativo. Minecraft aberto bloqueia a troca do JAR: feche-o antes.
10. Atualize `STATE.md` (teto de 150 linhas), `TODO.md`, `HANDOFF.md`, `CHANGELOG.md` e o `Development-Log.md`.
    Decisão arquitetural nova exige ADR; mixin novo também; `@Overwrite` nunca.
11. `./gradlew.bat --stop` e encerre só os processos que você abriu.

Trate toda correção como **candidata** até o autor jogar e o log mostrar o efeito.

## 6. Quando o autor disser "joguei", "entrei no jogo" ou "testei"

Use `.agents/skills/vc-log-driven-fix/SKILL.md` e o roteiro `docs/testing/prompt-auditoria-pos-playtest.md`, sem pedir
anexo. Evidência em `%APPDATA%\.minecraft\logs` (`latest.log` **e** os `.log.gz` da mesma sessão,
`villagecolony-actions-*.jsonl`), `crash-reports/` e `saves/<mundo>/villagecolony/analytics/`. Nunca modifique o mundo
dele.

1. Confirme a versão carregada no log (`villagecolony 0.4.243`).
2. Leia primeiro as notas `VC_BIOME_NOTE` e cruze cada uma com as imagens.
3. Confira primeiro, nesta ordem: Marcador de Entrada da Vila (nó no mapa, travessia, `VC_ROAD_MARKERS`), escada e
   ligação física da rua ao arco, depósito direto no baú do mineiro; depois bosque e obra na Savana e no Deserto.
   Separe o que veio de versões anteriores do que é da 0.4.243.
4. Rode `game_report.py`, `time_ledger.py` (com `$env:PYTHONIOENCODING='utf-8'`), `action_report.py`, `cost_ledger.py`,
   `stock_report.py` e `terrain_evolution.py`.
5. Enumere os erros, com placar (visto em jogo, candidato, aberto), 3 opções e a pergunta. Proponha também como deixar
   os aldeões mais ativos (Regra 51: parado ≤ 30% por profissão, e ≤ 20% na 1.0).

## 7. Como falar com o autor

- Sempre em português, simples e curto, como para um leigo. Resultado primeiro.
- 🟢 [OK], 🔴 [ERRO], 🟡 [ATENÇÃO], 🔵 [INFO]. ⏳ quando há processo rodando, 🏁 quando ele termina.
- Toda decisão vira 3 opções 🅰️ 🅱️ 🅲, uma só com ⭐, com modelo, esforço e tempo. A pergunta vai sozinha no fim.
- Antes de cada etapa, diga modelo e esforço e espere o "ok" (`CLAUDE.md` §0.2.2). A troca de modelo é manual.
- Com etapas, termine com a lista numerada (`✅ 1.`, `⏳ 2.`, `❌ 3. (erro)`).
- "commit push": commitar, enviar e responder só `commit push realizado` (se algo falhar, conte o que houve).
- "relatorio commit": código, testes, README, TODO, diff, commit, push, verificação.

## 8. Limites (palavras do autor)

> Não descarte alterações locais. Não apague branches. Não sobrescreva decisões do autor. Não execute comandos
> destrutivos. Não execute git reset --hard. Não execute git clean -fd. Não faça push, merge ou publicação sem
> autorização. Não altere configurações globais do ambiente sem autorização. Não exponha informações sensíveis. Não
> modifique mundos reais do jogador durante testes. Utilize ambientes isolados para experimentação.

Já autorizado: merge na `main` quando for a próxima ação recomendada, só com CI verde e sem conflito
(`gh pr merge --merge`, nunca `--force`). Push, release e tag continuam pedindo ordem.

## 9. Como o autor quer o jogo

O mais Vanilla possível; prefira simplificar ou retirar uma regra a sofisticá-la. Sem escada fixa nem subida por pilar.
Nenhuma profissão faz o ofício de outra; o chão da vila é do Zelador (Regra 330). Limite numérico novo sai do log.
Recurso sem origem física só nos casos da ADR-028 e da ADR-034 (lava nunca). `core/` não importa Minecraft nem Fabric.

## 10. Armadilhas já pagas

- Aldeão em chunk descarregado some de `world.getEntity`: segure a área (`ColonyVillagers.afterHolding`).
- Em `waitAndRun`, falha precisa ser `GameTestException`; `AssertionError` derruba o servidor de testes.
- `runCycleNow` adota arenas vizinhas; use `runColonyCycleNow`. IA ligada faz o aldeão invadir a arena ao lado. Lotes
  de teste que dividem o relógio global se atrapalham: isole o lote. Cenário de suprimento sem cama isolada sofre
  interferência da vila gerada (já corrigido em `BuilderMaterialsGameTest`).
- `scripts/gametest_focus.py` troca `fabric.mod.json`: rode `restore` antes de commitar; nunca passe `--help`.
- Arquivos no teto de 500 linhas (`MinerWork.java`, `MinerReport.java`, `MineClaims.java`, `LumberjackHomeGameTest`):
  extraia antes de crescer; há teste que reprova.
- O jogo atravessa a rotação do log: leia `latest.log` e os `.log.gz` da mesma sessão.
- No Python, `"bash"` pode cair no WSL: use `shutil.which("bash")`.
- O resto está na seção 7 do guia (`docs/agentes/Como-trabalhar-com-o-autor.md`).

As skills `superpowers:*` citadas no `CLAUDE.md` são plugin do Claude Code. Se você não as tiver, aplique o processo
dos passos 4, 5 e 7 da seção 5.
