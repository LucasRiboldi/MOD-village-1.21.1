# ADR-071 — O mapa de zonas livres escolhe o lote

**Estado:** aceita pelo autor em 2026-12-04 (opção B), com atualização aprovada em 2026-12-05. Regra 415. Emenda a busca da Regra 17 (lote na beira da rua),
que passa a ser a reserva. Candidata até o próximo jogo.

## Contexto

No jogo da 0.4.167 (colônia 8b34ba8f), com `/vc lotes ligar`, o autor viu o quadrado branco testando lotes em cima das
linhas do grafo e encostados em estruturas: *"se o quadrado possui na sua borda ou interno uma linha do grafo, ali já se
sabe que não pode construir, se já tem uma estrutura ali também não pode"*. Pediu uma varredura em paralelo que leia a
vila toda e marque as zonas livres, para a busca do lote passar só por elas.

A busca pela beira das ruas testou 40.492 lotes e aceitou 2. A foto do terreno da mesma vila (Regra 361) mostrou, com a
folga de 3 blocos das construções e desnível até 3: 118 lotes livres de 15x15 (34 a até 4 blocos de um caminho) e 2.354
de 7x7 (594 perto de caminho). Havia lugar; a busca é que gastava as tentativas onde já se sabia que não cabia.

## Decisão do autor (opção B)

1. **Uma leitura em paralelo.** A primeira busca inicia o `FreeZoneMap`, que continua a ler a caixa da vila em rodadas
   de até 2.048 colunas por segundo de jogo. Guarda a altura do chão e a causa do bloqueio de cada coluna, como água,
   rua, construção, falta de chão ou chunk descarregado. Árvores removíveis entram entre os terrenos disponíveis.
   Madeira e folhas protegidas bloqueiam a busca.
2. **As marcas por cima.** Lida a caixa, numa cópia entram as linhas do grafo, cada construção e a obra aberta com a
   folga da Regra 124 e as caixas das peças da vila gerada. A cópia é selada numa tabela de somas (`FreeGround`): saber
   se um retângulo inteiro está livre custa 4 leituras.
3. **A busca pelos livres.** `FreeZoneSearch` pede ao mapa os retângulos livres de cada planta e lado de porta, com
   desnível até 3 e a porta, pelo meio, de frente para uma rua ou linha do grafo a até 3 blocos de chão livre. As plantas
   com a mesma largura, profundidade e lado de porta compartilham a busca. Os filtros de posição da planta e da borda
   vêm antes do limite de 16 candidatos. A altura das plantas compatíveis ainda é conferida no mundo
   (`LotLevel.flatGroundAt`). O diário dos lotes grava a origem como `FREE_MAP`.
4. **A reserva.** Sem mapa pronto ou sem lote nele, a busca pela beira das ruas continua como antes.
5. **Só memória.** Quando a caixa muda, a interseção é reaproveitada. O mapa relê as colunas editadas e as de chunks
   que entram ou saem. A releitura diária cobre alterações fora do diário. As marcas comparam as coordenadas do grafo,
   reservas de caminhos, construções e obra, inclusive quando a quantidade permanece igual. Uma alteração de tronco
   ou folha marca a própria coluna e as quatro vizinhas imediatas para releitura. Mudanças só na distância de uma folha
   ao tronco não alteram a classificação.
6. **À vista.** `VC_FREE_MAP` registra as causas das colunas bloqueadas, os lotes aceitos e o motivo da busca de reserva.
   Em `/vc lotes ligar`, a grade até 24 blocos do jogador usa ciano para chão livre, verde-lima para árvores removíveis
   e laranja para madeira ou folhas protegidas. As faíscas mostram uma amostra das últimas colunas lidas e a barra de
   ação mostra o progresso da caixa inteira.
7. **Antes de abrir a obra.** A proteção da obra só começa depois da conferência final da vegetação no volume (Regra 22).
   A limpeza tira tronco e copa de árvores naturais. `VC_LOT_TREES` informa quantas árvores e blocos saíram ou registra
   o motivo e a posição do bloqueio.

## Consequências

- Nenhum lote testado pela busca nova cobre linha do grafo ou entra na folga de uma construção.
- Durante a primeira leitura, a busca pela beira continua disponível. Uma caixa de aproximadamente 22.000 colunas leva
  cerca de 11 rodadas quando as colunas estão carregadas.
- Custo medido no GameTest: 21 ms para 2.115 colunas na primeira leitura, a frio. O `VC_FREE_MAP ... ms=` do jogo diz o
  custo real.
- A nota do lote decide entre os candidatos; a vez da borda (Regra 56) filtra pela rua do candidato, como na busca antiga.
