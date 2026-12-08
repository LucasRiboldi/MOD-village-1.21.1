# ADR-072 — O lote livre abre a própria rua

**Estado:** aceita pelo autor em 2026-12-08 (opção B). Regra 420. Emenda a Regra 415 (ADR-071) e, por ela, a busca da
Regra 17. Candidata até o próximo jogo.

## Contexto

No jogo da 0.4.184 (08-12, taiga, colônia 7e6bb4cf) a vila parou depois da primeira hora: 9 obras em 2 h 45, 11
construções para 48 aldeões, 21 deles sem ofício. Quase todos os ofícios ficaram de 85% a 99% parados, porque sem obra
ninguém pede material ("no build is asking" 1.103 vezes). A busca de lote não achou resposta das 01h às 03h ("no
building work: still sweeping" 133 vezes, "no lot for a farm" 132 vezes).

O mapa de zonas livres (Regra 415) marcava 12.435 colunas livres, mas respondeu `no_candidates` 882 vezes: ele só aceita
o retângulo cuja porta dá, a até 3 blocos, para uma rua ou linha do grafo. A beira das ruas já estava ocupada, e a rua
cresceu 136 vezes para uma faixa onde nenhum lote cabia. A folga de 3 blocos entre construções (Regra 124), a recusa
mais contada, é só a primeira pergunta feita a cada lote, não a trava.

O grafo de ruas no modo 3 (ADR-065, Regra 389) já traça um ramal de cada entrada até a linha mais perto: em reta até
64 blocos ou pelo chão até o ponto mais perto da rede (`CityStreets.spur`).

## Decisão do autor (opção B)

1. **Duas passadas no mapa, antes da beira da rua.** A primeira continua a da Regra 415: porta de frente para uma rua a
   até 3 blocos. Sem candidato nela, a segunda aceita o retângulo livre cuja frente da porta chega a uma coluna de rua ou
   do grafo andando até **32 passos** pelo chão.
2. **Pelo chão.** A distância é medida uma vez por mapa selado, a partir de todas as colunas de rua e do grafo, só por
   colunas onde se pode construir (livre ou árvore removível) e com degrau de até 1 bloco entre vizinhas, como o ramal.
3. **A rua vem com a casa.** O lote não traça o caminho: a porta nova entra no grafo e o modo 3 abre o ramal até a rede.
4. **O nível é o do lote.** O lote longe não precisa estar na altura da rua; a conferência no mundo usa o chão do
   próprio lote (a mediana do mapa) no lugar da altura da rua. A nota prefere perto do centro e caminho curto.
5. **Telemetria.** `VC_FREE_MAP` diz `reach=road` ou `reach=far` e a distância (`steps=`); o diário grava a origem
   `FREE_MAP_FAR`.

## Consequências

- A vila cresce para o chão livre entre e atrás das ruas, sem depender de a rua chegar antes.
- A beira das ruas segue como reserva quando o mapa não está pronto.
- Risco: ramais novos mudam o desenho da vila; um ramal que o A* não consegue traçar deixa a porta solta, como hoje
  (`loose=` no `VC_ROAD_GRAPH`).

## Verificação

- `FreeGroundTest`: rua cheia, retângulo livre a 20 passos pelo chão é candidato; a 40 não; degrau de 2 corta o caminho.
- `FreeZoneFarLotGameTest`: com a beira da rua tomada, a busca acha o lote livre longe e grava `FREE_MAP_FAR`.
- Próximo jogo: obras durante todo o tempo, `reach=far` no `VC_FREE_MAP` e os ramais no `VC_ROAD_GRAPH`.
