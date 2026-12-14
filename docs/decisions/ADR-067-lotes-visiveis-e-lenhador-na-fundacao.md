# ADR-067 — Escolha de lotes à vista e o lenhador nascendo com a vila

**Estado:** aceita pelo autor em 2026-12-03 (jogo da 0.4.164: "a1 e lenhador, b-a"). Regras 407 a 410. Substitui a
Regra 387. Candidata até o próximo jogo.

## Contexto

No jogo de 03-12 na 0.4.164 (colônia 1c3218f1, planície), o autor anotou três coisas:

1. "construção nascendo muito longe da vila";
2. "precisa criar uma ferramenta que anota todos os motivos de cada espaço recusado de construção, anotando o porquê
   exatamente, local, tamanho, bloco";
3. "centenas de espaços mais perto da vila para construir, deve ser identificado se as buscas partem do centro, das
   áreas ao redor das linhas de grafo".

A obra longe era a casa do lenhador da Regra 387: uma árvore solta a 129 blocos da cama dele fez a vila abrir a casa a
82 blocos do centro, do lado oposto ao bosque que o próprio lenhador plantou. Ele cortou essa árvore em dois minutos, e
a casa ficou parada por falta de tora.

O registro de lotes da Regra 375 (`VC_LOT_REFUSALS`) dá só a conta por motivo e cinco exemplos por dia: sem tamanho,
sem bloco, sem a coluna que reprovou e sem dizer qual busca testava o lote nem de onde ela partiu.

## Decisão do autor

1. **O diário dos lotes** (Regra 407). Cada lote testado vira uma linha em
   `logs/villagecolony-lots-<sessão>.jsonl`: a busca (`VILLAGE_ROADS`, `VILLAGE_RINGS`, `ROAD_GROWTH`, `MINER_HOME`,
   `FARMER_HOME`, `LUMBERJACK_HOME`, `STRIP`), o ponto de partida, o canto e o tamanho do lote, o desfecho
   (`ACCEPTED` ou o motivo), a coluna que decidiu, o bloco dela e o detalhe (desnível, o que ocupa). O mesmo lote com o
   mesmo desfecho sai uma vez por dia de jogo, e o arquivo para em 100.000 linhas por sessão. `scripts/lot_report.py`,
   também dentro do `game_report.py`, faz a lista de problemas: as recusas mais perto do centro primeiro, os motivos
   por faixa de distância e por bloco, e de onde cada busca partiu.
2. **O sinalizador** (Regra 408). `/vc lotes ligar` e `/vc lotes desligar` mostram, só para quem ligou, as últimas
   tentativas da vila mais perto. O contorno branco marca o último teste e a origem da busca. Cada coluna mostra a
   recusa mais recente, os aceitos aparecem em verde e as marcas expiram após 300 tiques. Faíscas mostram uma amostra da
   leitura atual e a barra de ação mostra o progresso do mapa (ADR-071).
3. **A casa do lenhador nasce com a vila** (Regra 409). Na fundação, depois da mina, a casa do lenhador
   (`majest_lumberjack`, com cama e baú) é posta pronta dentro da caixa, perto da borda do lado mais longe da boca da
   mina, e registrada como construção terminada, como a casa do mineiro (Regra 260). Doze árvores nascem em volta dela,
   dentro e fora da caixa, no espaçamento mínimo em que as copas não se tocam entre si nem tocam a casa. As camas são
   reavaliadas na hora, e o lenhador dorme ali. A casa nasce apenas na fundação. Desde a candidata 0.4.179, o lote precisa comportar o bosque em solo seco. Em areia seca, só o bloco sob a árvore recebe terra enraizada. A cada cinco minutos de servidor, o ciclo tenta recuperar o bosque vazio de casas existentes. No bosque parcial, conta as colunas com árvores ou mudas e ocupa as vagas seguras com mudas até a meta da Regra 473.
4. **O lenhador corta primeiro o bosque dele** (Regra 410). Com a casa do lenhador de pé, a busca de árvore começa no
   bosque em volta dela; só procura longe quando o bosque não tem árvore madura.
5. **A Regra 387 sai.** A casa pedida por árvore longe é substituída pela casa da fundação.

## Consequências

- A ADR-034 §9 já aceita peça posta de uma vez na fundação; a casa do lenhador e o bosque entram na mesma exceção.
- Vila já fundada não ganha a casa do lenhador (escolha A1 do autor); a obra parada da 387 fica como casa comum.
- O diário custa uma linha por lote novo; o teto por sessão evita arquivo sem fim.
