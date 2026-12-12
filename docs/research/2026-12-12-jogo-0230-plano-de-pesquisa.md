# Plano de pesquisa do jogo da 0.4.230 (deserto, 11-12 a 12-12)

> Para o agente que for corrigir. Nada aqui foi corrigido. Cada item diz o que já é fato, o que falta provar, onde
> olhar, que teste escrever e o que conta como pronto. Evidência: `docs/testing/relatorios/jogo-20261212-0035.md`
> (gerado por `python scripts/game_report.py`) e os logs de `%APPDATA%\.minecraft\logs` (`latest.log` mais o
> `2026-12-11-4.log.gz`; **leia os dois**, a sessão atravessa a rotação do log). Antes de começar, leia
> `docs/agentes/Como-trabalhar-com-o-autor.md`. Etiquetas: `[FATO]` visto no log ou no código, `[HIPÓTESE]` a provar.

## 0. Contexto do jogo

- Mundo "Novo mundo", deserto, colônia `25f22fa3`, mod 0.4.230 (JAR `003E9289`), ~1 h real, dias 0 a 12 do mundo.
- Aos 9 dias: 24 aldeões, 18 com ofício, 19 construções, 28 camas.
- Nota do autor (`VC_BIOME_NOTE`, 00:18, perto de 119,79,576): "por que o mineiro espera carvao ?"
- Tempo por ofício (Regra 51 pede ocioso + bloqueado + encalhado ≤ 15%): construtor 44%, carpinteiro 81%, zelador 31%,
  lenhador 57%, pedreiro 82%, mineiro 57%, pastor 54%, fundidor 91%. Só o fazendeiro cumpre (1%), com 28% de
  deslocamento. `[FATO]` mas medido com a régua v2 em 23 janelas: confira se "sem demanda" (DEC-103a) já está fora da
  conta no `game_report` antes de comparar com a meta.

## P1 — Mineiros esperam o único ramal aberto (nota do autor) 🔴

**[FATO]**
- 3 mineiros (`ac78bd65`, `ee02f2b2`, `71cb65ea`). `ac78bd65` ficou com o ramal a hora toda, minerando `raw_iron` (28 de 64
  às 00:13; MINED 8.130 no diário). `ee02f2b2` (quer `coal`, 0 de 64) e `71cb65ea` (tarefa `COLLECT_STONE coal` aberta
  3.367 s, sem progresso 1.057 s) esperam.
- Linha do log, 439 vezes: `waiting for a branch — the shaft is one branch until the gallery starts, ac78bd65 has it
  — branches 0 reserved by ac78bd65, 1-3 not open yet`. Texto em `MinerReport.waitingFor` (linha ~139).
- `Mine.branchesOpenNow()` (`core/construction/model/Mine.java:235`) devolve 1 quando `shaft.isRamp() || oneDescent`.
  `oneDescent` vem de `keepOneDescent(topLevel)` (linha ~425, Regra 348: "uma descida por arco" no nível do topo).
- A mina esteve só no nível `y=-4`: 13 `VC_MINE_ROUND_END status=complete` e 4 `blocked`; `VC_MINE_SPINE` com
  `branches=5` e 3 espinhas (SUL, OESTE, LESTE); 81 `VC_MINE_STAIR_CHECK`. Nenhum nível abaixo de -4 foi aberto.
- O mineiro `ac78bd65` aparece com `y` de -28 a 67 no diário, então alguém desceu além de -4.

**Por que importa:** com 3 mineiros e 1 ramal, 2 esperam. O pedido de carvão (que o fundidor e o construtor usam) fica
sem dono por uma hora. É a causa direta dos 57% parados do mineiro.

**[HIPÓTESES] a distinguir**
- H1: o nível do topo é de ramal único **por desenho** (Regra 348) e o jogo estava certo; o que falha é o mineiro que
  espera em vez de pegar outra tarefa do ofício (Regra 51: tarefa do ofício → manutenção do ofício → coleta comum).
- H2: `oneDescent` fica ligado mesmo depois de a galeria ter começado (hall `complete` às 00:07:46), então
  `branchesOpenNow` nunca sobe a 4. A mensagem diz "until the gallery starts", e a galeria começou.
- H3: `shaft.isRamp()` é verdadeiro para a escada circular (ADR-079, `MineShaft.Form`) e prende em 1 sempre.

**Onde olhar:** `Mine.java:235-247` e `keepOneDescent`; `MineBranches.java`; `MineClaims.otherDiggerIn` e
`MineClaims.branches`; `MinerWork.java` (498 linhas, no teto: extraia antes de crescer); `MinerReport.java`;
quem chama `keepOneDescent` (`grep -rn keepOneDescent src/main`).

**Provar:** reproduza num GameTest com 3 mineiros no nível do topo depois de `VC_MINE_ROUND_END complete`. Veja se
`branchesOpenNow()` é 1 ou 4 e se o segundo mineiro recebe ramal.

**Testes a escrever** (`src/gametest/java/com/villagecolony/fabric/work/`, ao lado de `MineDescentLeaseGameTest` e
`MineBranches*`): `MinerWaitsForTheOnlyBranchGameTest` (dois mineiros, um ramal: o segundo não fica 60 s parado).
Unitário em `core`: `Mine.branchesOpenNow()` com `oneDescent` e galeria começada. Rode primeiro e veja falhar.

**Pronto quando:** no próximo jogo, `time_ledger.py` mostra o mineiro abaixo de 40% parado e nenhuma linha `waiting for
a branch` passa de 5 min seguidos.

## P2 — Bosque do lenhador quase vazio no deserto 🟠

**[FATO]**
- `VC_LUMBER_HOME` na fundação: `1 of 17 grove trees` (23:32:16); depois, 31 linhas `0 of 17`.
- A muda semanal rodou: `VC_GROVE_SAPLING colony=25f22fa3 day=7: no safe place around the home` (23:52:53, no
  `.gz`). **Correção de uma leitura anterior:** o `latest.log` sozinho não mostra isso; só o `.gz`.
- Casa do lenhador em (134, 62, 630). Espécie do bioma deserto pela `VillageBiomes.forestSpeciesAt`.

**[HIPÓTESES]**
- H1: no deserto a espécie (acácia ou arbusto) tem copa maior ou chão que `VillageForest.groveSaplingGround` recusa
  (areia não é `DIRT`; o código só troca por `ROOTED_DIRT` depois de achar o chão).
- H2: `LumberjackHomeFoundation.grovePlaces(house, canopy)` devolve poucos lugares no deserto (espaçamento 8 vs. a
  borda da vila).
- H3: os 17 lugares existem mas `clearOfTrees` recusa por folhas ou troncos de árvore natural.

**Onde olhar:** `fabric/work/LumberjackGroveSapling.java` (plantOne, clearOfTrees), `LumberjackHomeFoundation.java`
(grovePlaces, plantGrove), `LumberjackGrove.java` (TREES=17, spacingFor, canopyOf), `fabric/integration/VillageForest.java`
(`groveSaplingGround`, `canPlantGroveAt`), `VillageBiomes.forestSpeciesAt`.

**Provar:** adicione ao `VC_GROVE_SAPLING` e ao `VC_LUMBER_HOME` o motivo da recusa por lugar (contagem por motivo:
`ground`, `trees`, `leaves`, `no_places`). Rode um GameTest no bioma deserto com `fillbiome` (limite 32.768 blocos e
chunk forçado, nota no guia §7).

**Testes:** estenda `LumberjackHomeGameTest` (447 linhas, perto do teto; prefira arquivo novo
`LumberjackGroveDesertGameTest`): bosque no deserto com 17 de 17 e muda semanal que acha lugar.

**Pronto quando:** deserto com pelo menos 12 de 17 árvores e `VC_GROVE_SAPLING ... a sapling at`.

## P3 — Lenhador: não chega à árvore e morreu afogado 🟠

**[FATO]** trabalho 4,5%, andando 38%, falha de navegação 20% (1.615 s). 8 tarefas `COLLECT_WOOD` com
`got no closer to the tree for N work ticks` (`TreeChoice.java:284`), 1 `has not moved a block`, 1 `worker stranded`.
`b6dd3cc4` (LUMBERJACK) morreu: `drown em 102, 61, 573`. `97957728` ficou 3.402 s sem cama.

**[HIPÓTESES]** árvore escolhida do outro lado de água ou de duna; o ramal de `TreeChoice` não pede caminho antes de
escolher; o afogamento é de um caminho que entra em água rasa (o deserto tem rio e oásis).

**Onde olhar:** `work/TreeChoice.java`, `LumberjackWork` (procure `grep -rn "COLLECT_WOOD" src/main`),
`StrandedWorkers.java`, `ClimbOut`. Item já aberto no TODO: "lenhador não chega à árvore (72% do tempo de tarefa perdido)".

**Testes:** `LumberjackDetoursGameTest` existe; acrescente um caso com água entre o lenhador e a árvore mais perto, e
um com a árvore só alcançável por areia solta. Afogamento: GameTest que fecha um lago raso e vê o lenhador não entrar.

## P4 — Oficios sem demanda: carpinteiro, pedreiro, fundidor 🟠

**[FATO]** carpinteiro 81% parado (32% sem demanda), pedreiro 82% (76% ocioso), fundidor 91% (54% sem demanda).
`SMELT_MATERIAL`: 14 soltas, 11 por `no free raw for the furnace — its supply order is open`.
`CRAFT_STONE_MATERIAL` 395 tarefas, 348 feitas; ou seja, a vila fabrica muito, mas o ofício fica à espera.

**Pesquisa:** a Regra 51 (cadeia: tarefa do ofício → manutenção do próprio ofício → coleta comum permitida) existe
para isto. Descobrir qual passo da cadeia falta em cada um dos três: o que seria "manutenção" do pedreiro,
carpinteiro e fundidor sem invadir outro ofício (regra de 02-11)? `docs/research/2026-10-08-tempo-ocioso.md`
tem a análise e as alternativas.

**Onde olhar:** `core/worker/service/ProfessionAssigner.java`, o ciclo de tarefas de cada ofício em `fabric/work/` (`grep -rln "Idle"
src/main/java/com/villagecolony/fabric/work`), `scripts/time_ledger.py` e `scripts/game_report.py` (a régua v2).

**Decisão do autor necessária** antes de implementar: o que cada um faz quando não há pedido. Traga 3 opções.

## P5 — Zelador e pastor 🟡

- Zelador: trabalho 6%, andando 63% (deslocamento 63%, limite 15%). `[FATO]`. Item do TODO: "trabalho caiu de 18–47% para
  2–10% desde a 0.4.199 — medição v2 ou perda real". **Pesquisa:** rode o mesmo mundo com a régua v1 (se ainda existir
  em `time_ledger.py`) para separar medição de perda real. Veja `docs/testing/relatorios/jogo-20261209-*`.
- Pastor: 54% parado, 31% andando, `COLLECT_WOOL` 7 tarefas e nenhuma feita (`no sheep with wool within the radius`),
  `FALHA DE NAVEGAÇÃO` 241 s. Itens do TODO: `fenced in` 823×, `BLOCKED HERD_PHASE=LEAD`.

## P6 — Aldeões sem cama 🟡

`[FATO]`: `ac78bd65` (MINER) 6.297 s, `97957728` (LUMBERJACK) 3.402 s, `ee02f2b2` (MINER) 434 s sem cama; 24 aldeões
para 28 camas. **Pesquisa:** por que há cama sobrando e aldeão sem cama (`Homes.java`, `BedChoice.java`,
`TradeHomeArrival.java`, Regra 472: a cama do titular fica na casa do ofício; se a cama de lá foi tomada por outro?).
Cruze com `VC_TRADE_HOME` (23:32:15 e 23:32:16, os dois titulares começaram em casa).

## P7 — Construtor e telemetria 🟡

`VC_SUPPLY_ERROR`: `smooth_sandstone` (BUILDER, `gap=STALLED reason=no route delivered it`, 2×) e `lantern`
(`placement failed at 117, 74, 568`, 5 tentativas). O construtor: 44% parado. Veja o item "construtor larga a tarefa por
esperou sem trabalhar" do TODO. Também: o jogador refez 1× em (226, 62, 663) o que o mundo desfez (achado nº 1 do
relatório; `EditLedger`, Regra 334): confirme se é o Zelador ou o preenchimento da mina desfazendo o chão do jogador.

## P8 — Itens da 0.4.230 ainda sem conferir no jogo

Regras 467 (mina sem luz dentro), 469 e 470 (cru da obra, reserva 32) e a escadaria a pé (0.4.227). Receita em
`STATE.md` (O que o próximo jogo precisa mostrar). Conferido: 472 (`VC_TRADE_HOME` nos dois) e 471 (nenhuma recusa
de base). **Falta:** contar `SET_ASIDE no material` de pedregulho e tora, `CRAFTED cobble for the build`, e se há
`light` dentro de `MineVolume`.

## P9 — Instáveis de teste (não esquecer)

`VillageMealsGameTest.supperLeavesAPairOfTheFlocksFood`, `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands`,
`StripLotOpeningGameTest`, `ShepherdLooseFlockGameTest`. Receita da `ColonyVillagers.afterHolding` (PR #150) vale para
os que perdem aldeão; leia a causa em cada um antes de repetir a receita (`gametest-aldeao-anda-para-o-vizinho`).

## Ordem sugerida e escolha do autor

O autor decidiu (12-12) que a escolha da opção e o desenvolvimento ficam com outro agente de IA. **Quem assume escolhe
entre as três e implementa:** 🅰️ só o mineiro pega outra tarefa quando espera ramal; 🅱️ ⭐ corrigir a causa do ramal
único e o bosque (P1 e P2); 🅲 a 🅱️ mais Regra 51 nos artesãos (P4). Registre a opção escolhida e o motivo no
`HANDOFF.md`. A decisão de jogo do P4 (o que o artesão faz sem pedido) continua do autor; push, merge e release seguem
as regras do `CLAUDE.md`.

## Retomada do roadmap 1.0

Roadmap aprovado (DEC-006): `docs/audit/road-to-1.0/14-RELEASE-ROADMAP.md`. Critérios: `15-RELEASE-CRITERIA.md`
(3 de 35 verdes em 12-02). Caminho crítico: **F0 → F1a → F1b → beta 0.5.0 → F2 → candidata 0.9.0 → F5 → 1.0.0**;
F3 (servidor) e F4 (experiência) correm em paralelo, uma linha por sistema (ADR-035 §2).

| Fase | Onde estamos (conferir antes de agir) |
|---|---|
| F0 Sinal limpo | feito em parte: DEC-006 aprovada; **abertos no `TODO.md`:** registrar a DEC-006 no `20-DECISION-REGISTER.md`, emendas das Regras 364, 372, 346, ADR-034 §9 e da regra de 02-11 (VC-DOC-0005), Sentinela igual ao CI (VC-TEST-0005) |
| F1a Medir certo | `VC_TIME v2` e régua nova entraram (PR #121, "em revisão" no `STATE.md`). **Falta:** registro persistente da geração assistida (DEC-102) e dos resgates (DEC-104 P0/104a), testes de caracterização das S2 (os 6 baratos) e a **linha de base de cada ofício**: este jogo da 0.4.230 é uma candidata a linha de base, **se** o autor aceitar. |
| F1b A vila trabalha | os achados P1, P3, P4, P5 acima são trabalho desta fase (G3, pastor, resgate local, fornalha DEC-108, corte da base ao topo DEC-109) |
| F2 em diante | não começar antes do beta (2 playtests em 2 biomas com todo ofício < 40% parado) |

**Pesquisa de roadmap a fazer antes de qualquer correção de fluxo:**
1. Reconciliar `AUDIT-STATE.md` (fase "auditoria concluída", 12-01, 0.4.155) com o estado real (0.4.230): quais das 7
   descobertas S2 (VC-BUG-0009, 0018, 0019; VC-CONFLICT-0012, 0018; VC-FEATURE-0007; VC-PERF-0004) foram resolvidas
   pelas regras 160 a 474. Use `docs/audit/road-to-1.0/08-FINDINGS.md` e `06-TRACEABILITY-MATRIX.md`.
2. Recontar os 35 critérios do `15-RELEASE-CRITERIA.md` com o que existe hoje (CI, release, `docs/releases/`).
3. Dizer ao autor, em linguagem simples, onde a vila está entre F1a e a beta, e quantos playtests faltam.
4. As escolhas do autor de 10-12 (A8b, M4, J3, H5, E3, N23) entram como correção ou Regra 51, não como escopo novo.
5. Congelamento de regra nova: confirme em `14` §Escopo se vale uma lista fechada; se sim, as Regras 469–474 (de 11-12)
   precisam estar nela.

## Como começar (receita)

```text
git fetch && git switch -c fix/<tema> origin/main
python scripts/game_report.py                      # relatório do último jogo (lê logs em %APPDATA%)
python scripts/time_ledger.py   # com PYTHONIOENCODING=utf-8
./gradlew.bat build                                # linha de base verde antes de editar
```
Teste que falha pela causa certa → correção mínima → mutação → bateria inteira → `python scripts/test_lab.py fast`
com o Minecraft fechado → commit `P0.x: ... (teste)` → `remapJar` + `bash scripts/install-mod.sh`.
