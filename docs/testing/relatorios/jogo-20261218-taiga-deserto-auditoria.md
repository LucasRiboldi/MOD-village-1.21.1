# Auditoria do jogo da 0.4.252 — taiga e deserto, 2026-12-18

Sessão das 07:41 às 08:25, `villagecolony 0.4.252` no `latest.log` (JAR `A408EC6A`). Dois mundos novos: taiga (colônia
`3f864c1e`, sino em -2585,87,141) e deserto (colônia `cc6ee212`, sino em 738,65,778). Relatório numérico completo:
[jogo-20261218-0825.md](jogo-20261218-0825.md).

## Notas do autor

| # | Nota | Tipo | Achado |
|---|---|---|---|
| N1 | Grafo em amarelo | pedido novo | A aresta planejada usa `RoadMapSync.PLANNED_EDGE = 0xA040FF` (roxo) e o cruzamento `JUNCTION = 0xFF30FF`. |
| N2 | Na taiga, nós colados ligando-se entre si (imagem): no máximo 2 nós ali; ruas retas e contínuas, sem paralelas próximas, cada nó ligado à linha mais próxima, fechando circuito | defeito de forma + pedido novo | Na última releitura da taiga havia 53 nós e 57 arestas: mais arestas que nós, ou seja, laços pequenos. Os quadrados da imagem são cruzamentos (magenta). |
| N3 | Na taiga, as árvores a até 20 blocos do centro devem ser cortadas pelo lenhador | pedido novo | Hoje só se corta árvore dentro de lote (Regras 22 e 511, `VC_LOT_FELLING`). Nenhuma regra limpa o miolo. |
| N4 | No deserto, uma estrutura nasceu dentro da água (`VC_BIOME_NOTE` 804,60,848) | defeito | É a casa do lenhador (`colony/desert/majest_lumberjack`), posta na fundação em 799,57,842, no fundo do mar. |
| N5 | O deserto nasceu como ilha, e muitas áreas livres são recusadas | investigação | O relevo é mesmo uma ilha (ver abaixo). As recusas se concentram no miolo. |
| N6 | No deserto, o caminho sem grafo por cima não virou arenito | defeito | Só 2 trocas no jogo todo. `VC_KEEPER … trimmed=0` em todos os dias, com `offLine=1393`. |

## Achados com evidência

### A1 — 🔴 A montagem do grafo custa meio segundo (desempenho)

`VC_COST_ROADS`: 444 montagens, mediana de 486 ms, p95 de 1.204 ms e máximo de 2.026 ms, no Server thread, com até
17 montagens por minuto. Uma `Can't keep up! … 4117ms` às 07:54:25. Não há medida anterior, porque a linha nasceu na
0.4.252. A suspeita mais forte é o A\* com direção da Regra 518: ele tem quatro estados por coluna e até três caixas por
ligação. Falta medir a 0.4.251 com a mesma linha para confirmar.

### A2 — 🔴 Casa do ofício posta na água (N4)

`VC_LUMBER_HOME … majest_lumberjack stands at ColonyPos[x=799, y=57, z=842] on foundation`. A foto do terreno
(`villagecolony-terrain-cc6ee212-last.json.gz`) mostra água em toda a área de 790..815 × 838..857. O lenhador
`3dcb808b` ficou preso em 800,58,845 e foi teleportado duas vezes (07:56:11 e 07:58:24).

**Causa:** `EdgeLotSearch.siteAround` (fabric/integration) aceita a coluna quando o chão é natural e o bloco de cima é
substituível. A água é substituível, e a areia do fundo do mar é chão natural. Nem `RoadsideSites`, nem `LotLevel`,
nem `LotGround` olham fluido. Só o mapa de zonas livres marca `WATER` (Regra 415), e a busca da borda não passa por ele.
Afeta a casa do lenhador e a do mineiro, que nascem na fundação pela mesma busca.

### A3 — 🟠 O Zelador do deserto quase nunca troca o caminho (N6)

O deserto teve 1 Zelador para 24 aldeões, com `toPave` entre 150 e 200 o jogo todo. No diário dele há 157 `PAVED`,
45 `SET_ASIDE path unreachable` e só 2 `LEVELLED the path beside the line`. A troca da Regra 514 só ganha vez ao fim
de cada vez de calçar (`KeeperShift.pavingTurnEnded`). Com a fila de calçar sempre cheia, a janela quase não abre. A
taiga, com 2 Zeladores, fez 639 trocas (`mod:limpeza`).

### A4 — 🟡 A ilha do deserto e as recusas (N5)

A foto do início mostra areia entre Y 61 e 62, de 3 a 4 blocos abaixo do sino, cercada de água ao sul, a leste e a
oeste, e dunas acima de Y 73 ao norte. O mapa livre: `free=7922 water=3781 noGround=15963` de 33.127 colunas. O
`noGround` é o mar fundo e as dunas fora da janela de ±8, e não a ilha.

As recusas contadas por tentativa ficam no miolo: `TOO_CLOSE=77060@736,777…`, `NOT_NATURAL_GROUND=43643@735,768…` e
`ROAD=12328@731,768…`, todas a até 10 blocos do sino. A busca volta sempre ao mesmo pedaço já ocupado. `lots_ok=17245`
e 17 construções mostram que a ilha recebe obra.

`EVIDÊNCIA_INSUFICIENTE` para dizer quais áreas livres o autor viu recusadas. O mapa de lotes (`/vc lotes`) na área,
com print, separa "recusa certa" (rua, água, borda) de "recusa errada".

### A5 — 🟡 Forma do grafo na taiga (N2)

O braço reto da Regra 518 funcionou: a imagem mostra linhas retas. Os nós colados vêm de três fontes:

- toda entrada é nó (Regra 214);
- cada porta liga a própria ponta à linha;
- o traçado prefere seguir o caminho da vila gerada (`ON_PATH ×0.3`), que na taiga é largo.

Duas ligações vizinhas a 2 ou 3 blocos viram paralelas com cruzamentos a cada poucos blocos. Nenhuma regra funde nós
próximos nem proíbe paralela a menos de meia quadra (`CityStreets.BLOCK = 24`).

## O que melhorou

- O grafo nasceu nos dois mundos já na primeira releitura: só 1 `VC_ROAD_GRAPH_EMPTY` no jogo.
- `VC_ROAD_GRAPH_HELD` caiu para 5 em 444 montagens, contra 38% no jogo da 0.4.244 (Regra 517).
- `VC_ROAD_HUB_MOVED` não apareceu: nenhum centro era ilha (Regra 516 sem efeito neste jogo).
- `VC_WALK_CENTER` no chão ao lado do sino nos dois mundos (Regra 515).
