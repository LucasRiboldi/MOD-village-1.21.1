# Como trabalhar com o autor

> Para o agente de IA (Claude Code, Codex ou outro) que chega a este projeto numa máquina nova. Junta o que o agente
> anterior sabia e que não estava no repositório: o jeito de responder, o fluxo de trabalho que o autor espera, as
> restrições dele e as lições técnicas já pagas. As regras do projeto continuam no `CLAUDE.md` da raiz, que vence
> este guia em caso de conflito. Onde parou: `HANDOFF.md`. Estado vivo: `STATE.md`.

## 1. Preparar o ambiente

1. Rode `bash scripts/agent_setup.sh`: ele mostra o que falta. Depois `bash scripts/agent_setup.sh --apply` instala em
   `~/.claude` as regras globais do autor (`config/agent/claude-global/`) e o roteador de modelo
   (`.claude/skills/model-effort-router/`). Arquivo diferente já existente fica como está; `--force` troca e guarda o
   antigo em `.bak-AAAAMMDD`. **Peça licença ao autor antes do `--apply`**: ele mexe em configuração global.
2. Ferramentas: JDK 21, Python 3 (`pip install nbtlib`), Git (no Windows, o Git Bash), GitHub CLI (`gh`). Opcionais:
   `graphify` (grafo do código; `graphify update .` refaz `graphify-out/`, que não é versionado) e o plugin
   `superpowers` do Claude Code (skills de `config/agent/external-skills.txt`).
3. Skills do projeto: `.claude/skills/` (Claude) e `.agents/skills/` (Codex), lidas do próprio repositório.
   `tests/test_agent_setup.py` falha se o `CLAUDE.md` ou o `AGENTS.md` citarem uma skill que não existe.
4. O jogo do autor: TLauncher, mods em `%APPDATA%\.minecraft\mods`, logs em `%APPDATA%\.minecraft\logs`
   (`latest.log`, `villagecolony-actions-*.jsonl`), dados do mundo em `saves/<mundo>/villagecolony/analytics/`.

## 2. Como responder

- **Sempre em português**, em linguagem simples, como para um leigo: sem jargão, diga o que está pronto e o que falta.
- **Comece pelo resultado**, com o sinal de estado junto do texto: 🟢 [OK] verificado, 🔴 [ERRO] falha ou bloqueio,
  🟡 [ATENÇÃO] pendência, 🔵 [INFO] contexto.
- **Espera visível:** ⏳ no começo quando o turno acaba com um processo rodando (build, teste, CI, subagente), dizendo
  qual e o que vem depois. 🏁 quando o resultado chega, sempre com passou ou falhou.
- **Lista de acompanhamento:** em trabalho com etapas ou em paralelo, termine com uma linha numerada por atividade:
  `⏳ N.` em andamento, `✅ N.` ok, `❌ N. (erro)` falha. Detalhe em
  `config/agent/claude-global/topics/lista-de-acompanhamento.md`.
- **Toda decisão vira 3 opções:** 🅰️ intervenção direta, 🅱️ corrigir a causa e verificar, 🅲 solução estrutural, com
  escopo, modelo, esforço e estimativa. Marque exatamente uma com ⭐ (em geral a 🅱️). Pergunte e **espere a escolha**
  (A/B/C) antes de editar comportamento. A pergunta vai sozinha na última linha.
- **Opção sem ambiguidade:** diga o que sai e o que entra no mundo ("além do portão" ou "no lugar do portão"). Se a
  escolhida admitir duas leituras, repita em uma linha o que vai mudar antes de escrever código.
- **Lista de erros enumerada:** todo erro apontado pelo autor ou lido no log vira item numerado. No fim, um placar:
  corrigido e visto em jogo, corrigido e candidato, aberto. Para cada aberto, opções e a pergunta.
- **Proatividade:** ao fechar uma correção, procure sozinho a próxima e traga-a já diagnosticada, com as 3 opções.
  Achar e diagnosticar é livre; editar comportamento espera a escolha.
- **Modelo e esforço:** antes de cada etapa, diga a etapa, o modelo e o esforço recomendados
  (`docs/technical/Modelos-Claude.md`, `docs/technical/Modelos-Codex.md`) e espere o "ok" (`CLAUDE.md` §0.2.2). A troca
  de modelo é manual, feita pelo autor. Quem roteia subagentes segue a skill `model-effort-router`.

## 3. Duas frases com comportamento fixo

- **"commit push":** commite com mensagem no padrão, envie ao GitHub e responda só `commit push realizado`. Se algo
  falhar (build, push recusado, divergência, segredo), não diga a frase: conte o que houve.
- **"relatorio commit":** fechamento de ciclo, nesta ordem: código, testes, README, TODO, `git diff`, commit, push e
  verificação. Nunca diga que passou sem ter rodado. Detalhe em `config/agent/claude-global/topics/relatorio-commit.md`.

## 4. Restrições permanentes do autor

Palavras dele, válidas em toda sessão:

> Não descarte alterações locais. Não apague branches. Não sobrescreva decisões do autor. Não execute comandos
> destrutivos. Não execute git reset --hard. Não execute git clean -fd. Não faça push, merge ou publicação sem
> autorização. Não altere configurações globais do ambiente sem autorização. Não exponha informações sensíveis. Não
> modifique mundos reais do jogador durante testes. Utilize ambientes isolados para experimentação.

Autorizações que ele já deu:

- **Merge na `main`** sem perguntar, quando for a próxima ação recomendada: só com CI verde e sem conflito, por merge
  commit (`gh pr merge --merge`), nunca `--force`. Push de outra coisa, release e tag continuam pedindo ordem.
- **Auto-fix em todo PR:** no aplicativo do Claude, ligue logo depois de abrir o PR, sem perguntar. O auto-merge
  continua desligado.
- **Logs do jogo:** ao ouvir "joguei", "entrei no jogo" ou "testei", abra sozinho `%APPDATA%\.minecraft` (logs,
  `crash-reports/`, analytics do mundo, `mods/`) sem pedir anexo. Peça só o que não estiver lá (links do Spark, notas
  de tela).

## 5. Fluxo de trabalho

1. **Uma linha por vez** (ADR-035 §2): branch nova a partir da `main` atualizada (`git fetch`; `git log main..origin/main`),
   volta por PR. Outra branch viva no mesmo sistema: pare e pergunte.
2. **Jogo do autor:** use a skill `vc-log-driven-fix`. Leia primeiro as notas `VC_BIOME_NOTE` e os dados de `/vc dados`,
   `/vc bioma` e `/vc log`. Confirme a versão carregada (`villagecolony 0.4.X` no log) antes de atribuir qualquer
   ganho a uma correção. Rode `game_report.py`, `time_ledger.py`, `action_report.py`, `cost_ledger.py`,
   `stock_report.py` e `terrain_evolution.py` (`CLAUDE.md` §0.4) e mostre ao autor também a saída do `action_report.py`. A cada leitura de log,
   traga opções para os aldeões ficarem mais ativos (Regra 51: parado ≤ 30% por profissão, e ≤ 20% na 1.0). Liste todo bloco que surgiu
   sozinho no `TODO.md`, para buscar o fluxo de fabricação. **Toda avaliação de jogo sai com nota de 0 a 100**
   (`python scripts/playtest_score.py`), medida e comparada com a imediatamente anterior, e diz sempre o que piorou,
   com a causa, mesmo quando a nota sobe (pedido de 26-12).
3. **Antes de mexer em comportamento Vanilla:** skill `minecraft-code-research`; mostre como o Vanilla 1.21.1 faz, com
   arquivo e método (fontes em `.gradle/loom-cache/minecraftMaven/.../*-sources.jar`).
4. **Bug:** hipóteses com arquivo e linha (`superpowers:systematic-debugging`). Depois, um GameTest que falha **pela
   causa certa** (`minecraft-testing`). Depois a correção (`fabric-development`), e o teste passa. Confira por mutação:
   desfaça a correção e veja o teste ficar vermelho.
5. **Verificação:** `./gradlew.bat test`, a bateria inteira (`rm -f build/gametest-report.xml; ./gradlew.bat runGametest -q`,
   resumo em `python scripts/gametest_summary.py`), o Sentinela com o Minecraft fechado (`python scripts/test_lab.py fast`),
   `python -m unittest discover -s tests`. Mudou regra: `python scripts/rules_to_readme.py` e `python scripts/rule_coverage.py`.
6. **Commit:** um por tarefa, com caminhos explícitos (nunca `git commit -a`), formato
   `P0.x: descrição (teste que prova)`, só com teste verde, arquivos com até 500 linhas. O que não foi verificado não
   entra na mensagem como se tivesse sido. Commite a cada marco verificado: trabalho salvo vale mais que economia.
7. **Versão nova:** `./gradlew.bat remapJar`, `bash scripts/install-mod.sh` (um só `village-colony-*.jar` ativo no
   TLauncher; os antigos viram `.jar.disabled`), cópia em `downloads/`, SHA-256 das três cópias iguais. Confira a
   versão instalada antes, para não trocar uma mais nova por um build velho.
8. **Release:** pelo workflow `release.yml` (`gh workflow run release.yml --ref main`), só depois do CI verde da `main`.
   Ele exige a entrada `## [versão]` no `CHANGELOG.md` e `docs/releases/v<versão>.md` com as seções Mudanças,
   Evidências, Playtest e Pendências, sem a palavra "PENDENTE". `python scripts/release_workflow.py fechar-rapido`
   confere antes.
9. **Fim de etapa:** `./gradlew.bat --stop` e encerre os processos de fundo que esta sessão abriu (nunca os de outra
   sessão). Atualize `STATE.md`, `TODO.md`, `HANDOFF.md` e o `Development-Log.md` (`AGENTS.md`).

## 6. Como o autor quer o jogo

- **O mais Vanilla possível:** prefira a solução simples, inclusive ignorar ou retirar uma regra, a sofisticá-la.
- **Movimentação natural:** nada de escada fixa nem subida por pilar.
- **Nenhuma profissão faz atividade de outra**, nem como alternativa ociosa ou ajuda de obra. O chão da vila é do
  Zelador (Regra 330).
- **O log decide a constante:** um limite numérico novo sai da distribuição do log do jogo, não de um palpite.
- **Recurso sem origem física** só nos casos da ADR-028 e da ADR-034 (lava nunca).

## 7. Lições técnicas já pagas

Testes (GameTest):

- Vila de teste longe de todo jogador descarrega sozinha; aldeão levado a pedaço não carregado some de
  `world.getEntity`. Segure a área antes (`ColonyVillagers.afterHolding`). Erro dentro de `waitAndRun` precisa ser
  `GameTestException`: um `AssertionError` ali derruba o servidor de testes.
- `runCycleNow` roda a detecção de vila e adota as camas das arenas vizinhas como colônia nova: teste que só precisa
  do ciclo usa `runColonyCycleNow`, e teste de detecção usa `batchId` próprio.
- Aldeão com IA ligada por muitos tiques anda até a arena vizinha: desligue a IA e limpe o que o teste criou.
- Construção registrada por um teste fica no `BUILDINGS` global e pesa no teste vizinho; filtre pela colônia.
- `findPathTo` no mesmo tique do `spawnEntity` dá `null`: espere uns 5 tiques. A busca em curso devolve o caminho
  anterior.
- Pathfinding que cava e põe acha rota fora do cenário: feche a arena com bedrock.
- Terreno inaproveitável se marca com vidro; pedra é sólida e vira base de aterro.
- `fillbiome` tem limite de 32.768 blocos, e o bioma volta se o pedaço não estiver forçado.
- Teste que copia o predicado de produção valida a cópia. Teste com condição impossível passa sem medir nada; só a
  mutação mostra.
- Unitário não tem tags (`Bootstrap` dá registro, não tag); família por tag se testa em GameTest.
- `scripts/gametest_focus.py` troca `src/gametest/resources/fabric.mod.json`: rode `restore` antes de commitar, nunca
  foque duas vezes sem restaurar e nunca passe `--help` (vira nome de classe).
- Relatório de GameTest velho engana: apague `build/gametest-report.xml` antes de rodar.

Código e diagnóstico:

- Chave de `HashMap` `Comparable` por um campo que o `equals` ignora some do mapa.
- `isReplaceable()` não separa "o jogador quebrou" de "ainda não construí": ar é substituível.
- Punir um item numa lista de N vira rodízio; meça o defeito em movimento, não em repouso.
- "no task open" pode ser trabalhador sem baú: confira `Registered N storages` ao carregar.
- Lento não é travado: monte a linha do tempo do log antes de declarar impasse.
- A frase que o caminho suspeito escreveria e não escreveu derruba o mecanismo; e assinatura numérica casa no meio de
  outro número ("0 survived" casa em "30 survived").
- As classes de `work/` são package-private de propósito; não mova para subpacotes.

Simulação (`scripts/biome_sim.py`):

- Uma rodada não prova piora: o mesmo código deu 16, 20 e 21 aldeões na taiga. Rode duas ou três vezes, compare com
  `scripts/sim_compare.py` e procure quem ficou preso com `scripts/pinned_report.py`. Passo a passo em
  `docs/testing/continuidade-0.4.343.md`.
- Prazo que recomeça a cada troca de alvo nunca vence: quem está preso longe troca de alvo para sempre (Regra 775).
- Resgate pela cama pode devolver o morador à mesma armadilha, se a cama fica ao lado dela.

Ambiente Windows:

- No Python, `subprocess` com `"bash"` pode cair no WSL: use `shutil.which("bash")`.
- `time_ledger.py` precisa de `PYTHONIOENCODING=utf-8`; `action_report.py` não lê `.gz`.
- `git worktree remove --force` falha com "Filename too long" numa cópia onde o Gradle rodou. Confira que não há
  atalhos dentro dela, apague a pasta pelo Python com o prefixo `\\?\` e rode `git worktree prune`.
- Parar uma tarefa de fundo não mata o laço de N rodadas nem o Gradle: não edite `src/` com rodada viva.
- Entregar o JAR no chat não instala: só `scripts/install-mod.sh` põe na pasta de mods.

## 8. Onde está o resto

Decisões do jogo: `docs/RULES.md` (uma regra por linha, com data) e `docs/decisions/` (ADRs). Cada jogo analisado:
`docs/testing/relatorios/`. Histórico de sessões: `docs/archive/technical/Development-Log.md` (só `grep`). Instáveis:
`docs/behavioral-tests/known-failures.md` e `TODO.md`.
