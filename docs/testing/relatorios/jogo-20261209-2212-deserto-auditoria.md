# Auditoria do jogo — 2026-12-09 22:12–22:49 (0.4.199, deserto)

Comparada com a [auditoria da planície da mesma versão](jogo-20261209-2116-auditoria.md), cujos achados vão de A1 a A6.

## 1. Resumo para o jogador

- **Versão:** `villagecolony 0.4.199`, confirmada no carregamento do `latest.log` (22:10:53). Commit `98ef4a9c`.
- **Mundo e vila:** "Novo mundo", colônia `f996847e`, deserto. A sessão vai de 22:12:01 a 22:49:03, com cerca de 4 dias de jogo e 7 notas. O tempo foi trocado com `/time set` 10 vezes e houve um teste à noite (13000 tiques).
- **Balanço:** os problemas são os mesmos nos dois biomas, com três exceções:
  - o Zelador rende o dobro no deserto, onde a rua é nivelada antes de calçar (Regra 441);
  - o construtor do deserto não acha onde ficar de pé (404 vezes);
  - o deserto recebeu grama.
- **Os três achados de maior impacto, válidos nos dois biomas:**
  1. Os mineiros extras não entram na mina: 61 desistências aqui, 79 na planície.
  2. Pontas azuis no meio da vila: 2 notas aqui, 4 na planície.
  3. O Zelador anda mais do que trabalha, mas o modo do deserto (nivelar a linha antes de calçar) rende o dobro do modo da planície.

## 2. Fontes e cobertura

| Fonte | Caminho | Observação |
|---|---|---|
| Log | `%APPDATA%/.minecraft/logs/latest.log` (22:10–22:49) | 7 `VC_BIOME_NOTE`; o grafo foi de 26 para 61 nós |
| Diários | `logs/villagecolony-{actions,blocks,lots}-20261209-221200.jsonl` | mesma sessão |
| Fotos do terreno | `logs/villagecolony-terrain-f996847e-{start,day0..3,last}.json.gz` | — |
| Imagens | nenhuma | — |

Relatórios rodados: `game_report.py --log --journal --out` e `action_report.py`.

### Notas do autor

| Nota | Posição | Classe | Achado |
|---|---|---|---|
| "sinalizador azul… só um em cada canto máximo da vila" ×2 | (-96,64,561), (-154,64,560) | falha, igual à planície | A3 |
| "grafos devem se conectar mais, e serem mais retas" | (-126,69,568) | pedido, ligado à Regra 442 | A3/A7 |
| "colocar tochas nos caminhos da mina que não têm tochas" | (-55,60,544) | pedido, igual à planície | P2 |
| "a mina tem que ser revista e funcionar melhor" | (-55,60,564) | pedido geral | A1 e P1 |
| "por que tem bloco de grama… só no bloco de baixo" | (-86,66,562) | falha, só no deserto | A8 |
| "porque a partir daqui os mineiros não continuaram?" | (-59,49,562) | falha | A1 |

## 3. Profissões: planície contra deserto (VC_TIME v2, mesma versão)

| Profissão | Trabalho planície | Trabalho deserto | Ócio+bloqueio+falhas planície | Ócio+bloqueio+falhas deserto | Leitura |
|---|---|---|---|---|---|
| Construtor | 50,5% | 37,1% | 39% | 53% | deserto pior: 404 vezes "no place to stand" (A9) |
| Carpinteiro | 11,9% | 9,9% | 82% | 71% | sem pedido nos dois |
| Fazendeiro | 69,6% | 58,7% | 4% | 4% | caminhada alta nos dois (26% / 38%) |
| **Zelador** | **2,0%** | **6,2%** | 14% | 43% | anda muito nos dois (84% / 51%) |
| Lenhador | 7,6% | 8,6% | 47% | 23% | no deserto, 68% andando (árvore longe) |
| Pedreiro | 4,6% | 5,6% | 83% | 91% | sem pedido |
| Mineiro | 9,1% | 15,0% | 76% | 69% | só o primeiro mineiro trabalha (A1) |
| Pastor | 14,0% | 6,2% | 52% | 77% | ruim nos dois |
| Fundidor | 2,0% | 10,9% | 95% | 56% | sem pedido |

**Produção do Zelador por dia de jogo:**

| Bioma | Dias | Calçou | Nivelou | Calçou por dia | Nivelou por dia | "path unreachable" |
|---|---|---|---|---|---|---|
| Planície | ~8 | 338 | 229 | ~42 | ~29 | 36 |
| Deserto | ~4 | 344 | 192 | ~86 | ~48 | 23 |

O deserto é o único bioma em que a linha fora da altura espera o nivelamento antes da calçada (Regra 441). Lá o Zelador rendeu o dobro nas duas tarefas.

## 4. Achados

**A1 — P1 — Só o primeiro mineiro trabalha; os outros não descem. Causa PROVÁVEL. Igual nos dois biomas.**
- Deserto: 903a1e5b minerou 4947 blocos; 6dd485b6 e 5603e13e não fecharam nenhuma tarefa. São 58 vezes "mine access at -72, 68, 563: its dug way down stopped — no side lets it dig the next step down", com a boca da mina em -73,68,565 (`VC_MINE_MOUTH reached=false walkable=10`).
- Planície: o mesmo padrão, em 157,86,-423.
- Hipótese: o mineiro sem ramal tenta cavar a própria descida a partir da beira da boca (`MineStepDown.java:169`, desistência em `MinerDetours.java:331`) em vez de usar a escada que o primeiro já abriu. A nota "a partir daqui os mineiros não continuaram" (-59,49,562) fica no fundo, perto do salão.
- Observação que separa as hipóteses: com `/vc mina grafo ligar`, ver se a escada aberta pelo primeiro mineiro está ligada à boca.

**A3 — P1 — Pontas azuis no meio da vila. Causa CONFIRMADA. Igual nos dois biomas.**
- A ponta da Regra 442 é o fim de cada braço, que só vai até a porta mais distante daquele lado.
- Pedido do autor: uma ponta por lado, no extremo da vila, de onde ela cresce. Ele quer também ruas mais ligadas e mais retas.

**A2/A5 — P1 — Rua com degrau e Zelador andando. Causa CONFIRMADA para o degrau (`GradeSurvey.java:240`, a rua fica na altura natural do chão). Vale nos dois biomas, com rendimento diferente.**
- O deserto mostra que nivelar a linha antes de calçar dobra o que o Zelador entrega.

**A8 — P2 — Grama no deserto. Causa PROVÁVEL. Só no deserto.**
- 212 `grass_block` postos pela obra (`mod:obra`, a maioria em volta de -188,588 y64) e 22 pelo preparo do entorno (`mod:entorno_obra`, `SiteSmoothing.resurface`), inclusive o ponto da nota, em -86,65,562.
- Hipótese: o molde usado traz grama, e o preparo copia para o topo novo a grama que estava no topo antigo.

**A9 — P2 — Construtor sem lugar para ficar de pé. Causa SUSPEITA. Só no deserto.**
- 404 vezes "SET_ASIDE: no place to stand within reach can be walked to", contra 6 na planície. Os pontos ficam em volta de -90..-85, 547..549.

**Pedidos repetidos nos dois biomas:** tochas na mina e revisão da mina. Descida e corredores 3×3 foram pedidos na planície.

## 5. Placar

| Situação | Itens |
|---|---|
| Confirmado em jogo | grafo sem porta solta (deserto 61 nós, planície 93); caminho de areia no deserto, sem nota contra |
| Confirmado melhor no deserto | nivelar a linha antes de calçar (Regra 441): o dobro de rendimento |
| Aberto nos dois biomas | A1 mineiro, A3 pontas, A2/A5 degrau e Zelador, pastor, pedidos da mina |
| Aberto só no deserto | A8 grama, A9 construtor |

## 6. Próxima decisão

A escolha do autor é tratar os dois biomas do mesmo jeito. O primeiro alvo é A2/A5, porque o deserto já mostra o caminho que funciona. As três opções estão na resposta do chat.
