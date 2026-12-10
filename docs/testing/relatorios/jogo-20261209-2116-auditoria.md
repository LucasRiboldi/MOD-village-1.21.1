# Auditoria do jogo — 2026-12-09 21:16–21:59 (0.4.199, planície)

## 1. Resumo para o jogador

- **Versão:** `villagecolony 0.4.199`, confirmada no carregamento do `latest.log` (21:12:21). Commit `98ef4a9c`, branch `feat/grafo-modo-unico`.
- **Mundo e vila:** "Novo mundo", Overworld, colônia `46a48a51`, planície, centro do grafo em (203, 83, -474). Jogo acelerado e `/time set 1000` duas vezes (21:42 e 21:44): a contagem de dias do plano de alturas recomeçou no meio.
- **Janela:** 21:16:30 (entrada no mundo) até 21:59:19 (saída). Cerca de 8 dias de jogo e 18 notas.
- **Balanço contra o jogo de 08-12:** quase todos os ofícios trabalham mais (o construtor passou de 8,8% para 50,5% de trabalho). Três pontos pioraram ou continuam ruins: o Zelador, o mineiro e o pastor.
- **Os três achados de maior impacto:**
  1. **Os mineiros não entram na mina.** Foram 79 desistências: o mineiro tenta cavar uma descida nova no chão, ao lado da casa dele, e não usa a boca da mina.
  2. **A linha da rua fica com degraus de 1 bloco.** O plano de alturas manda a rua ficar na altura natural do chão, então o Zelador nunca a aplaina. São 8 notas.
  3. **Marcadores azuis de ponta no meio da vila.** A ponta diária da 0.4.199 nasce no fim de braços curtos, perto do sino, e não nos extremos da vila. São 4 notas.
- **Falta aparecer no jogo:** rua paralela vista no chão, deserto (não jogado) e Zelador nivelando o plano.

## 2. Fontes e cobertura

| Fonte | Caminho | Período | Observação |
|---|---|---|---|
| Log do jogo | `%APPDATA%/.minecraft/logs/latest.log` | 21:12–21:59 | sessão única, 18 `VC_BIOME_NOTE`, 105 `VC_ROAD_GRAPH` |
| Diário de ações | `logs/villagecolony-actions-20261209-211635.jsonl` | mesma sessão | 702 linhas do Zelador |
| Diário de blocos e lotes | `logs/villagecolony-blocks-…`, `…-lots-…` | mesma sessão | lidos pelo `game_report.py` |
| Fotos do terreno | `logs/villagecolony-terrain-46a48a51-{start,day0..7,last}.json.gz` | dias 0–7 | grade x-major (`dx*depth+dz`) |
| Retrato `/vc salvar` | `saves/Novo mundo/villagecolony/analytics/snapshot-20261209-215912.txt` | 21:59 | localizado, não usado nos números |
| Imagens | nenhuma anexada e nenhuma em `screenshots/` | — | as notas não têm imagem para comparar |

Relatórios rodados: `game_report.py --log --journal --out` (tempo, tarefas, itens, blocos, lotes, plano, terreno) e `action_report.py`. O `cost_ledger.py` e o `stock_report.py` não entraram nesta análise.

### Notas do autor

| Nota | Horário | Posição | Classe | Achado |
|---|---|---|---|---|
| "pastor ficou travado por um tempo" | 21:21 | 242, 75, -496 | falha | A4 |
| "pastor travado e segurando animal de noite" | 21:25 | 232, 78, -497 | falha | A4 |
| "bloco pisado pode ser retirado pelo zelador… grafo linear no mesmo nível" ×8 | 21:35–21:57 | (203,-389), (202,-389), (195,-489), (233,-462), (203,-462), (197,-464), (167,-414) | falha | A2 |
| "sinalizador azul… só um em cada canto máximo da vila" ×4 | 21:36–21:55 | (199,-473), (202,-504), (202,-506), (236,-474) | falha da 0.4.199 | A3 |
| "a descida deve ser com 3 blocos de acesso" | 21:40 | 145, 77, -428 | pedido novo | P1 |
| "tochas de espaço em espaço na mina" | 21:41 | 145, 65, -430 | pedido novo | P2 |
| "todos caminhos devem ser 3x3" | 21:41 | 145, 65, -429 | pedido novo | P1 |
| "não achei bunker" | 21:44 | 150, 50, -420 | pedido já escolhido, não implementado (ADR-077) | P3 |
| "mineiros não entraram na mina" | 21:44 | 157, 86, -424 | falha | A1 |

### Matriz de cobertura

| Elemento | Resultado | Base |
|---|---|---|
| Instância, mundo e persistência | funcionou | carregou e salvou; nenhum erro do mod (só avisos de resource packs alheios) |
| Grafo (Regras 436–437) | funcionou | 30 → 93 nós, `loose` vazio, `isolated=0`, `queued=0` no fim |
| Ruas paralelas (Regra 442) | inconclusivo | o grafo cresceu, mas nenhuma nota ou foto confirma a paralela no chão |
| Pontas diárias (Regra 442) | falhou no desenho | A3 |
| Zelador: calçar e nivelar (Regra 441) | falhou em parte | A2, A5 |
| Mineiro e mina | falhou | A1 |
| Pastor | falhou | A4 |
| Lenhador, construtor e madeira | resultado misto | A6 |
| Fazendeiro, pedreiro, fundidor, carpinteiro | funcionou, com ócio por falta de pedido | tabela da seção 3 |
| Deserto (Regras 438–440) | não exercitado | o jogo foi na planície |

## 3. Aldeões e profissões

20 aldeões no diário. Tempo do expediente pelo `VC_TIME v2`. O jogo de 08-12 usava o `VC_TIME v1`: as categorias de lá (walk, idle, blocked) não batem uma a uma com as de agora, então só o trabalho é comparado.

| Profissão | Trabalho antes (08-12) | Trabalho agora | Diferença | Ócio+bloqueio+falhas agora | Maior perda agora | Resultado |
|---|---|---|---|---|---|---|
| Construtor | 8,8% | 50,5% | +41,7 pp | 39% | 169 peças sem material | melhorou |
| Carpinteiro | 3,9% | 11,9% | +8,0 pp | 82% | sem pedido 34% | melhorou, ainda ocioso |
| Fazendeiro | 83,2% | 69,6% | −13,6 pp | 4% | caminhada 26% | estável |
| **Zelador** | 28,9% | **2,0%** | **−26,9 pp** | 14% | **caminhada 84%** | **piorou (A5)** |
| Lenhador | 0,8% | 7,6% | +6,8 pp | 47% | espera de trabalhador 2001 s | melhorou, ainda ocioso |
| Pedreiro | 1,0% | 4,6% | +3,6 pp | 83% | sem pedido 21% | melhorou pouco |
| Mineiro | 0,7% | 9,1% | +8,4 pp | 76% | 79 desistências na descida | falhou (A1) |
| Pastor | 1,0% | 14,0% | +13,0 pp | 52% | guiando parado 1296 s | misto (A4) |
| Fundidor | 0,9% | 2,0% | +1,1 pp | 95% | sem pedido 62% | estável |

Por aldeão, os casos críticos:

| Aldeão | Ofício | Fato |
|---|---|---|
| 912301e8 | mineiro | 1 tarefa fechada, 48 soltas; 2114 blocos minerados antes de travar |
| 5034e619 | mineiro | 0 tarefas fechadas, 36 soltas |
| 31e0eb4d | Zelador | 338 caminhos calçados, 194 blocos nivelados, 62 tarefas postas de lado |
| 5000c121 | Zelador | 35 blocos nivelados, 4477 s em `IDLE PAVING_PENDING` |
| d7e7f9be | pastor | 35 encalhes; 1296 s guiando o animal sem andar |
| 8b08d031 | lenhador | 2001 s esperando trabalhador, com pedido de madeira aberto |

## 4. Achados por prioridade

**A1 — P1 — Os mineiros não entram na mina. Causa PROVÁVEL.** Recorrente: no jogo de 08-12 o mineiro ficou 99% ocioso.
- Fato: 79 vezes "its dug way down stopped — no side lets it dig the next step down from 157, 86, -423", depois "Task back to the queue" (21:29–21:59). O ponto de acesso escolhido fica no chão, ao lado da casa do mineiro (`VC_MINE_HOME` em 154,85,-420). A boca da mina fica em 158,86,-425, e o `VC_MINE_MOUTH` registrou `reached=false walkable=1`. As rondas terminam em `status=blocked` no salão (149,53,-424).
- Esperado: o mineiro desce pela escada que já existe.
- Código: `MinerDetours.java:331` desiste com "mine access at …"; `MineStepDown.java:169` não acha lado para cavar.
- Hipótese a distinguir: o acesso é tirado da casa do mineiro, e não da boca da mina. O `/vc mina grafo ligar` perto do arco mostraria se a boca está ligada à escada.

**A2 — P1 — A rua tem degraus de 1 bloco que nunca são aplainados. Causa CONFIRMADA.**
- Fato: na foto `last`, a linha de caminho em (167,-414) tem alturas 82, 82, 83, 83, 83, 83, 82, e a altura-alvo do plano é igual à altura natural em todas as colunas. O mesmo acontece em (195,-489) e (197,-464).
- Causa: `GradeSurvey.java:240` (`case PATH -> plan.anchor(x, z, natural[x][z])`). A coluna de caminho vira âncora na altura que já tem, então o plano não tira o calombo.
- Notas: as 8 notas "bloco pisado".

**A3 — P1 — Pontas azuis no meio da vila. Causa CONFIRMADA. É regressão da 0.4.199.**
- Fato: as notas caem no fim de braços curtos: (199,-473) fica 4 blocos a oeste do centro, (236,-474) 33 a leste, (202,-504/-506) cerca de 30 ao norte.
- Causa: na Regra 442, a ponta é o fim do braço, que só vai até a porta mais distante daquele lado mais 1 bloco por dia. Um lado sem porta tem um toco perto do sino.
- O autor espera: uma ponta por lado, no extremo da vila ou do grafo, de onde ela cresce.

**A4 — P2 — Pastor travado segurando o animal à noite. Causa SUSPEITA.**
- Fato: 45 encalhes "fenced in", 11 vezes "could not reach the sheep", e d7e7f9be passou 1296 s guiando o animal parado (21:21 e 21:25, perto de 232–242,-497).
- Falta confirmar: se ele guiava fora do expediente. O diário por horário de jogo mostraria.

**A5 — P1 — Zelador anda e quase não nivela. Causa PROVÁVEL. Regressão candidata da 0.4.198.**
- Fato: trabalho de 2,0% contra 84,2% de caminhada (VC_TIME). 36 tarefas postas de lado por "path unreachable" e 27 por "terrain changed or protected". Em 8 dias, 229 blocos nivelados; o plano ficou com 5.293 colunas a mexer.
- Hipótese: a janela do revezamento manda o Zelador até colunas do plano que ele não alcança, e ele desiste no caminho. A nota em (233,-462) é chão natural fora da linha, sem alvo no plano.
- Esse ponto se junta ao A2.

**A6 — P2 — Construtor sem madeira enquanto o lenhador espera. Causa SUSPEITA.**
- Fato: 169 vezes "SET_ASIDE: no material" no construtor. Dois lenhadores esperaram trabalhador por 670 s e 2001 s.
- Suprimento excepcional: 91 `oak_log` surgiram em 8 entregas, além de `stonecutter` ×1, `blast_furnace` ×1 e `clay_ball` ×4.

**Pedidos novos (não são defeito):**
- **P1:** descida da mina com 3 blocos de largura.
- **P1:** corredores 3×3. Muda a Regra 70 (corredor de 1 bloco).
- **P2:** tochas de espaço em espaço na mina.
- **P3:** bunker. Já escolhido (ADR-077, M4-C), ainda não implementado.

### Placar

| Situação | Itens |
|---|---|
| Resolvido e confirmado em jogo | grafo sem porta solta e com a fila zerada (Regras 436–437) |
| Candidato, sem prova em jogo | ruas paralelas (442), deserto (438–441) |
| Aberto | A1, A2, A3, A4, A5, A6 e os pedidos P1–P3 |

## 5. Comparação e efeito das correções

| Cenário | Correção e versão | Antes | Depois | Veredito |
|---|---|---|---|---|
| Grafo planejado ligando toda porta | Regras 436–437 (0.4.193–0.4.195) | sem grafo na bancada | 93 nós, 0 soltas | melhorou |
| Zelador revezando calçar e nivelar | Regra 441 (0.4.198) | 28,9% de trabalho (08-12) | 2,0%, com 84% andando | piorou, atribuição provável |
| Ponta de cada lado | Regra 442 (0.4.199) | só no dia sem lote | toco perto do sino | piorou no desenho (A3) |
| Ruas paralelas | Regra 442 (0.4.199) | — | sem evidência no chão | inconclusivo |
| Mineiro | — | 99% ocioso | 76% ocioso, 79 desistências | estável, ruim |

## 6. Próxima decisão

O primeiro alvo é o par A2 + A5: tem mais notas e é regressão da versão atual. As opções e a recomendação estão na resposta do chat.

## 7. Próximo playtest

- **Linha da rua:** ande numa rua reta com calombo, como (167,83,-414), por 2 dias. Esperado: os blocos ficam no mesmo nível. Falha: o calombo continua.
- **Pontas:** use `/vc grafo` perto de cada borda. Esperado: uma ponta azul por lado, só na borda da vila. Falha: ponta perto do sino.
- **Mineiro:** use `/vc mina grafo ligar` perto do arco (158,86,-425) e acompanhe um mineiro do amanhecer em diante. Esperado: ele desce pela escada. Falha: no log, "dug way down stopped" a partir da casa.
- **Pastor:** veja o pastor ao anoitecer. Esperado: ele solta o animal e vai dormir. Falha: segue segurando o animal parado.
- **Deserto:** abra uma vila de deserto para conferir as Regras 438–441, que ainda não foram jogadas.
- **Guardar:** uma `/vc bioma nota` por ponto e um `/vc salvar` perto do sino no fim.
