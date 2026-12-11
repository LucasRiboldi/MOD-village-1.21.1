# Pendências que esperam a escolha do autor — 2026-12-10

Fonte: jogos da 0.4.199 na planície (`docs/testing/relatorios/jogo-20261209-2116-auditoria.md`) e no deserto
(`jogo-20261209-2212-deserto-auditoria.md`), mais o código da branch `feat/jogo-0199-dois-biomas` (0.4.204).

Cada item traz o fato, a causa e três caminhos:
- 🅰️ é a intervenção direta;
- 🅱️ corrige a causa e mede o resultado;
- 🅲 é a solução estrutural.

A ⭐ marca a recomendação. Nada foi implementado.

## 1. A8b — grama no piso dos currais no deserto

- **Fato:** 212 `grass_block` postos pela obra no curral de -189..-175, 581..595 (15 × 15). Os moldes `animal_pen`, `large_animal_pen` e `medium_animal_pen_*` têm piso de grama.
- **Causa:** o molde é o mesmo em todo bioma.
- **Limite do jogo:** a ovelha só volta a ter lã comendo grama (o bloco de grama vira terra e depois volta). O camelo, o cavalo e a vaca não precisam de grama.

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Manter | Nada; registra a grama do curral como exceção do deserto | Lã continua | A grama segue destoando do deserto |
| 🅱️ ⭐ Areia, menos no curral de ovelha | No deserto, a obra põe areia onde o molde pede grama. O curral de ovelha (`medium_animal_pen_sheep`) e o curral grande, onde a ovelha pode morar, ficam com uma ilha de grama de 3 × 3 no meio | A vila fica com cara de deserto e a lã continua | Baixo. A ovelha come a ilha mais depressa; medir a lã por dia no `stock_report` |
| 🅲 Paleta por bioma | Uma tabela de troca por bioma para todos os moldes do mod: grama vira areia, carvalho vira acácia ou arenito, e assim por diante | Vale para currais, casas e fazendas | Médio. Mexe em todos os moldes; testar bioma a bioma |

## 2. A4 — pastor segurando o animal à noite

- **Fato:** d7e7f9be ficou 1296 s guiando o animal parado; houve 34 encalhes "fenced in" e 68 tosas.
- **Causa confirmada no código:** a caminhada até o curral (`toPen`) não tem prazo nem expediente, porque o animal só pode ser solto dentro do curral (`ShepherdHerding.java`, Regra 309). Se o caminho até o portão está fechado, ele segura o animal sem fim, inclusive à noite.

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Prazo também até o curral | Depois do prazo (`HerdDeadline`) ou no fim do expediente, ele desiste e solta o animal onde está | Acaba o travamento | O animal fica solto na vila; vai contra a Regra 309 |
| 🅱️ ⭐ Amarrar na cerca | No fim do expediente, ou sem caminho até o portão, ele amarra o animal no mourão de cerca mais perto, com o nó de corda Vanilla, e retoma no dia seguinte | Não solta, não trava, e o expediente é respeitado | Baixo. Precisa de uma cerca a menos de 8 blocos; sem cerca, cai na 🅰️ |
| 🅲 Portão alcançável garantido | O curral nasce com o portão virado para a rua, e o Zelador calça até ele; o pastor só pega o animal se houver caminho até o portão | Ataca a causa da falta de caminho | Médio. Mexe na colocação do curral e no grafo |

## 3. A6 — construtor sem madeira, lenhador parado

- **Fato:** o lenhador ficou parado 100% do tempo, com o motivo "sem tarefa" (`NO_TASK`). O construtor pôs material de lado por falta 169 vezes. Na planície, 91 `oak_log` surgiram sozinhos, em 11 entregas com o aviso "no route delivered it (none in this biome, or one only on paper)".
- **Causa suspeita:** o pedido de tora da obra não vira tarefa do lenhador. Pode ser outra espécie de árvore por perto, nenhuma árvore no alcance, ou o pedido cair numa rota que só existe no papel.

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Investigar primeiro | Uma linha `VC_LUMBER_DEMAND` diz por que cada pedido de tora não virou tarefa (espécie, alcance, árvore, rota) | Separa as hipóteses no próximo jogo | Nenhum no jogo; adia a correção um ciclo |
| 🅱️ ⭐ Qualquer tora serve | O pedido de "tora" da obra aceita qualquer espécie, porque a tábua e o resto são trocáveis (`MaterialChoice`), e o lenhador pega a árvore mais perto. Inclui a linha da 🅰️ | O caso mais provável sai já, e a linha mostra o resto | Baixo. A casa pode sair com madeira misturada onde o molde não fixa a espécie |
| 🅲 Bosque da vila | O lenhador planta e mantém um bosque perto da casa dele, com a espécie que a vila mais usa | Madeira certa, perto e sem acabar | Médio. Mais um lote e mais terreno usado |

## 4. Mina — tochas, largura 3 e corredores 3 × 3

- **Já existe:**
  - escada de 3 de largura e 3 de altura (`MineShaft.STAIR_LANES = 3`, `STAIR_HEADROOM = 3`, Regra 426);
  - rede de corredores 3 × 3 de até 32 blocos, com galerias 3 × 3 de até 16 blocos (Regra 425).
- **Por que o autor não viu:** só um mineiro trabalhava (A1, corrigido na 0.4.202), e só o eixo da rede foi aberto (`VC_MINE_SPINE main=32 branches=5`).
- **Falta de verdade:** as tochas estão só na escada e no salão, a cada 6 blocos (Regra 353, `MineLighting.light`). A nota em -55,60,544 cai no eixo da rede, que não tem tocha.

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Tocha no corredor | A cada 6 blocos de corredor e galeria da rede, uma tocha na parede, como na escada | Resolve a nota | Baixo |
| 🅱️ ⭐ Tochas na rede + conferir a largura no jogo | A 🅰️, mais uma linha `VC_MINE_SHAPE` por nível, com a largura real da escada e dos corredores abertos e as tochas postas | Prova no próximo jogo que o 3 × 3 está lá, já com vários mineiros | Baixo |
| 🅲 Mina inteira revista | Tochas, um quarto a cada 30 blocos de descida (M4) e o bunker (ADR-077) juntos | Fecha os pedidos da mina de uma vez | Alto. Três regras numa versão |

## 5. Blocos que surgem sozinhos

- **Fato:**
  - planície: `oak_log` ×91, `stonecutter`, `blast_furnace` e `clay_ball` ×4;
  - deserto: `white_wool` ×48, `torch` ×6, `smoker`, `smithing_table`, `blast_furnace` e `stonecutter`.
- **Causa:** a reserva cobre o que nenhuma profissão consegue fazer (Regras 342 e 343).

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Só a madeira | Junta com o item 3 | Some a maior parte (91 toras) | Lã, tocha e bancadas continuam surgindo |
| 🅱️ ⭐ Receita para cada um | Para cada bloco que surge, uma profissão com a receita Vanilla: o carpinteiro faz bancadas (pedra lisa, ferro e tábua do baú), o fundidor faz tochas (carvão + graveto), e a lã sai da tosa entregue ao baú | Cada bloco passa a ter origem | Médio. Uma regra por bloco; o `stock_report` mostra o que sobra |
| 🅲 Mercado | A vila troca o que sobra pelo que falta com um mercador Vanilla | Fecha qualquer falta | Alto. Sistema novo |

## 6. Calçada mais lenta com o revezamento do Zelador

- **Fato:** na bancada da 0.4.198, o Zelador nivelou 19 colunas por dia (antes 0) e calçou 40 (antes ~78). No jogo do deserto, calçou 86 e nivelou 48 por dia.
- **Mudança recente:** a Regra 443 (0.4.200) leva a todo bioma a espera da linha pelo nivelamento.

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Medir antes | Nada; o próximo jogo mostra calçar/nivelar por dia com a 0.4.200 | Decide com número | Nenhum |
| 🅱️ ⭐ Revezamento pela fila | O revezamento de 8 calçadas e 4 nivelamentos passa a seguir a fila: mais nivelamento enquanto a linha espera, mais calçada quando não espera | Nenhuma das duas fica parada | Baixo |
| 🅲 Segundo Zelador | Vila grande ganha o segundo Zelador (um calça, outro nivela) | Dobra o ritmo | Médio. Mexe na contratação (Regra 439) |

## 7. Teste instável `MineRoundGameTest` no GitHub

- **Fato:** caiu nas PRs #145 e #146 só na bateria inteira; isolado passa (3/3 e 104/104).

| Opção | O que muda | Efeito | Risco |
|---|---|---|---|
| 🅰️ Rodar de novo | Relança o job que falhou | Libera a PR | O problema continua |
| 🅱️ ⭐ Isolar o teste | Lote próprio, arena fechada e relógio fixo; o mesmo diagnóstico dos instáveis de 14-11 | Some a queda | Baixo |
| 🅲 Separar os testes da mina | A bateria da mina roda num servidor próprio no CI | Evita qualquer vizinho | Médio. Mexe no CI (exige pedido explícito) |
