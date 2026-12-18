# Avaliação técnica do grafo de ruas — 2026-12-17

Avaliação de engenharia de computação e de matemática do grafo da vila: como ele é criado, ligado e atualizado, e o que
ele dá ao mod. Base: código da `main` mais a 0.4.251 (`fix/centro-a-pe`), ADR-065 com as emendas de 27-11 e 09-12, e os
logs de três jogos: 0.4.244 no deserto (cerca de 98 dias, `063e0b48`), 0.4.248 na taiga (7 dias, `6cd10dfe`) e 0.4.250
na taiga (`2c48b10c`, grafo vazio).

## 1. Resumo

| Dimensão | Nota | Por quê |
|---|---|---|
| Modelagem | 7 | Grade 2D com altura, contração em nós e arestas, estado por aresta e plano guardado no save: modelo correto e claro |
| Algoritmos | 6 | A* admissível, mas com heurística fraca e estado sem direção; a árvore gulosa é uma heurística razoável de Steiner |
| Estabilidade | 4 | O grafo ainda muda de 4 a 28 vezes por dia; o contrato da ADR-065 é no máximo 3 |
| Robustez | 4 | O centro é ponto único de falha: o grafo vazio da 0.4.250 veio de uma coluna só |
| Desempenho e medida | 5 | Tetos defensivos bons, mas o custo do grafo não aparece no `VC_COST` |
| Engenharia de software | 6 | Núcleo puro e testado; três arquivos no teto de 500 linhas e muitas regras acumuladas por emenda |
| Valor para o jogo | 7 | Dá forma de cidade, plano de calçamento, rota mais barata e limite para os lotes |

**Nota geral: 5,6 de 10.** O desenho é bom; o ponto fraco é a dinâmica, ou seja, quanto o grafo muda e como ele falha.

## 2. Como o grafo é criado

**Espaço.** O mundo vira uma grade de colunas `(x, z)` com a altura do chão como atributo (`ColonyRoads.column`,
`PathTerrain.groundY`). Vizinhança de 4 direções, métrica de Manhattan e degrau máximo de 1 bloco. As ruas saem retas
de propósito (ADR-065, emenda de 27-11).

**Nós.** O nó central (*hub*) é o chão mais perto do sino (`NeighborhoodRoads.hubOf`; desde a 0.4.251, a semente do
`WalkCenter`, Regra 515). Somam-se as entradas: portas, peças da vila gerada, boca da mina, portão do curral e quinas da
plantação. Depois vêm os cruzamentos e as pontas.

**Malha (`CityStreets.build`).** A montagem segue esta ordem:

1. Quatro braços retos saem do centro nos eixos, cada um num corredor de 2 blocos de cada lado. O braço que não passa
   encurta de 8 em 8 blocos.
2. Ruas paralelas nascem a cada 24 blocos quando uma entrada fica a mais de 12 blocos de toda rua.
3. Cada entrada, da mais perto para a mais longe do centro, liga em reta à linha mais perto. Sem reta, liga ao ponto mais
   perto da rede.
4. Por último, o ramal casa–arco da mina.

**Traçado (`StreetRouter`).** É um A* em 4 direções dentro de uma caixa, com estes custos:

| Termo | Valor |
|---|---|
| passo plano | 1 |
| degrau de 1 bloco | +2 |
| curva | +2 |
| caminho que já existe | ×0,3 |
| coluna que já é da rede | ×0,1 |
| coluna encostada de lado na rede | +4 |

Água, construção e degrau maior que 1 não passam. Teto de 8.000 colunas abertas por ligação; a busca larga (margem 48,
teto 24.000) vale uma vez por dia por entrada.

**Contração (`RoadGraph.from`, `RoadLinesGraph.of`).** O conjunto de colunas vira um grafo de ruas. É nó toda coluna de
grau diferente de 2, o centro e cada entrada. Cada aresta é a cadeia de colunas entre dois nós. É a redução em série
clássica: preserva a topologia e guarda o traçado inteiro em cada aresta.

## 3. Análise matemática

### 3.1 O problema é uma árvore de Steiner retilínea

Ligar o centro e N entradas com o menor custo total, numa grade com obstáculos, é o problema da **árvore de Steiner
retilínea com obstáculos**, que é NP-difícil. O mod usa a heurística gulosa incremental: cada terminal, por ordem de
distância ao centro, liga ao ponto mais perto da rede já feita. É a família de Takahashi–Matsuyama, que no caso métrico
fica a no máximo 2× o ótimo.

Duas escolhas afastam o resultado do ótimo de comprimento, de propósito:

- **os braços fixos nos eixos:** o tronco é imposto, não escolhido;
- **o desconto ×0,1 na rede**, que puxa as ligações a se juntarem.

O ganho é legibilidade (ruas retas, desenho de pente). Pelos números da emenda de 09-12, o pente traça 77% em retas de
8 blocos ou mais. É uma troca consciente e certa para um jogo: ninguém mede o comprimento total, todos veem a forma.

### 3.2 O A* é admissível, mas fraco

A heurística é `h = 0,1 × Manhattan` (`StreetRouter.estimate`). Como o passo mais barato custa 0,1 (coluna da rede),
`h` nunca passa do custo real: é **admissível e consistente**, e o A* acha o caminho ótimo no espaço de estados que usa.

Fora da rede, porém, cada passo custa pelo menos 1, e `h` estima só 10% disso. O A* vira quase um Dijkstra e abre perto
da área inteira da caixa. É por isso que existem os tetos de 8.000 e 24.000 e o motivo `exhausted`.

Dois desvios do modelo exato:

- **Curva sem direção no estado.** O custo de curva depende da direção de chegada, mas o estado guarda só a coluna (o
  `heading` fica num mapa por coluna). Com custo de curva, o estado correto é o par (coluna, direção). Do jeito atual,
  a otimalidade não é garantida: uma chegada mais cara, mas com a direção certa, pode ser descartada.
- **Altura como efeito colateral.** A altura de cada coluna fica a da melhor chegada. Em terraços, duas chegadas em
  alturas diferentes viram uma só.

Os dois raramente mudam o resultado numa vila, mas explicam traçados com uma curva a mais.

### 3.3 Estabilidade: um laço com realimentação

O ciclo do grafo é fechado:

```text
grafo → plano de calçar → Zelador põe caminho → leitura do mundo → grafo
```

Sem amortecimento, um laço assim oscila. Foi a medida que levou à ADR-065: 13 a 22 mudanças por dia. Os amortecedores de
hoje são:

| Amortecedor | Onde | Efeito |
|---|---|---|
| traçado guardado por par, refeito só com bloco mudado perto | `NeighborhoodRoutes.byPair`, Regra 388 | memória: não retraça o que não mudou |
| 3 leituras iguais para travar | `RoadStability.READS` | histerese na entrada |
| 2 dias fora da linha antes de limpar o calçado | `RoadSettling`, Regras 390 e 514 | histerese na saída |
| montagem incompleta não substitui a guardada | `RoadGraphHold`, Regra 453 | não publica estado parcial |
| busca larga uma vez por dia | `NeighborhoodRoutes.takeWideSearch` | limita o custo da tentativa |

**Medido nos jogos** (contagem `changes=` por dia, Regra 317; o "dia" é aproximado pela volta do contador a zero):

| Jogo | Montagens publicadas | Nós (mín/mediana/máx) | Mudanças no dia (mediana dos picos) | Dias com mais de 3 | Montagens seguradas |
|---|---|---|---|---|---|
| 0.4.244, deserto | 605 | 18 / 123 / 263 | 8 | 76 de 98 | 365 (38% das 970) |
| 0.4.248, taiga | 100 | 19 / 38 / 49 | 13 | 6 de 7 | 0 |
| 0.4.250, taiga | 0 | — | — | — | — (8 vazias) |

O contrato 3 da ADR-065 ("numa vila parada, no máximo 3 mudanças por dia") não é cumprido. Ressalva: as vilas medidas
estavam crescendo, não paradas. Mesmo assim, 8 por dia de mediana mostra que a releitura ainda move o grafo sem evento.
Um sinal mais forte: no deserto, 38% das montagens ficaram seguradas pela Regra 453. A fila de ligações (16 traçados por
montagem, uma ligação entre partes por releitura) não acompanha uma vila de 100+ nós.

### 3.4 Topologia: árvore sem redundância

A ADR-065 escolheu árvore (item 3: "não há laço planejado"). Numa árvore, existe um só caminho entre dois nós, e a
remoção de qualquer aresta desliga uma subárvore. Duas consequências medidas:

- **Ponto único de falha no centro.** Se o centro fica ilhado, `NeighborhoodRoads.build` devolve grafo vazio
  (`columns.size() <= 1`) e **toda** a rede some. Foi o jogo da 0.4.250: o sino sob o telhado do poço isolou uma coluna
  e zerou o grafo, o alcance e a mina. A 0.4.251 tirou essa causa, mas a estrutura segue "tudo ou nada".
- **Portas soltas persistentes.** No jogo da 0.4.248, duas portas ficaram `closed` as 100 montagens. Numa árvore, a
  porta sem passagem até a rede não tem segunda chance por outro ramo.

## 4. Como o grafo é atualizado

- **Relógio:** a releitura roda a cada 6.000 tiques (5 min), ou 600 (30 s) com ligação ou calçada pendente
  (`RoadGraphRefresh.EVERY`, `SOON`).
- **Varredura fatiada:** 2.048 colunas por tique dentro da caixa da vila, com teto de 6.000 colunas no índice de ruas
  (`RoadNetwork.MAX_COLUMNS`).
- **Eventos:** o bloco mudado no traçado marca o par como sujo (mixin de mudança de bloco, Regra 388). Pedem releitura
  imediata só dois lugares: o comando MAE e a fusão de colônias.
- **Persistência:** `RoadGraphStore` / `RoadGraphSave`, com versão, carga do formato antigo e testes de ida e volta.
  Reabrir o mundo não muda o grafo (contrato 5).

A ADR-065 (item 7) pedia "o grafo muda só por evento". Na prática, o modelo é **híbrido**: a releitura periódica remonta
tudo, e o cache por par evita retraçar o que não mudou. Isso funciona, mas a remontagem inteira refaz decisões de
ordem (qual porta liga primeiro, qual braço cresce), e é daí que vêm as mudanças sem evento.

## 5. O que o grafo dá ao mod

| Uso | Onde | Efeito no jogo |
|---|---|---|
| Plano de calçamento | `RoadLines.toPave`, `PathLinks`, Zelador (Regra 330) | o Zelador sabe o que calçar; mediana de 54 a 235 colunas a calçar por montagem |
| Limpeza do que sobra | `PathTrim`, Regras 390 e 514 | 750 a 920 colunas de caminho fora da linha voltam a relva |
| Navegação mais barata | `ColonyPathing.OFF_STREET`, mixin do construtor de caminho | o aldeão prefere a rua: o gramado da vila custa +1 por nó |
| Limite dos lotes | recusa `ROAD` na busca de lote | 764 lotes recusados por cair na rua no jogo da 0.4.250 |
| Crescimento da vila | pontas dos braços, Regras 442 e 444 | a vila anda 1 bloco por dia por lado |
| Alcance e partida a pé | `RoadNetwork`, `WalkCenter` | o mapa de alcance prefere partir da rua |
| Ramal casa–arco da mina | Regra 386 | o mineiro tem caminho calçado até a boca |
| Visão para o jogador | marcadores, `RoadMapSync`, `/vc grafos` | depuração e leitura do plano |

O valor é real e atravessa o mod: profissões (Zelador), construção (lotes), navegação e mina dependem dele. Isso também
explica por que uma falha do grafo derruba vários sistemas de uma vez, como no jogo da 0.4.250.

## 6. Engenharia de software

**Bom:**

- O núcleo do traçado é puro (`core/construction/model`: `CityStreets`, `StreetRouter`, `NeighborhoodRoads`,
  `RoadGraph`), sem Minecraft, testável por unidade. O mundo entra por uma interface (`PathTerrain`).
- O estado estático de `RoadGraphRefresh` é registrado em `ServerMemory`.
- O log é rico (`VC_ROAD_GRAPH`, `VC_ROAD_GRAPH_EMPTY` com motivo por porta, `VC_ROAD_GRAPH_HELD`), e foi ele que
  permitiu achar a causa de hoje em minutos.
- 47 arquivos de teste citam o grafo.

**A melhorar:**

- **Tamanho e acúmulo.** Cerca de 60 arquivos e 10.600 linhas; `RoadGraphRefresh` e `CityStreets` estão exatamente no
  teto de 500 linhas e `RoadIndex` em 498. São 186 linhas de `docs/RULES.md` que falam de grafo, rua ou caminho. Cada
  jogo acrescentou uma regra de exceção (praça de arenito, telhado, rio, lomba), e o comportamento é difícil de prever
  sem rodar.
- **Sem medida de custo.** O `VC_COST` mede detecção, população, planejador e trabalhadores, mas não o grafo. Não dá para
  dizer quanto a releitura e o A* custam por tique.
- **Contrato sem teste.** A ADR-065 previa um teste de propriedade ("toda entrada ligada ou com motivo"); não há teste
  de propriedade do grafo (os de propriedade existentes são `GradePlanProperties` e `HiringProperties`). O contrato 3
  (mudanças por dia) só é conferido pelo `sim_gate.py`, fora da bateria comum.

## 7. Conclusões

1. **A forma é boa.** Árvore de Steiner gulosa com tronco em eixos dá ruas de cidade legíveis, e o modelo com estado por
   aresta e plano no save é o certo (ADR-065).
2. **A dinâmica ainda não está domada.** O grafo muda de 4 a 28 vezes por dia e, numa vila grande, 38% das montagens
   ficam seguradas. A causa provável é a remontagem inteira a cada releitura, que refaz decisões de ordem.
3. **A falha é tudo ou nada.** Um centro ilhado zera a rede e, junto, o alcance, a cama e a mina. A Regra 515 tirou a
   causa de hoje; a estrutura continua frágil.
4. **Falta medir.** Sem custo no `VC_COST` e sem teste de propriedade do contrato, cada melhoria depende de um jogo do
   autor para ser julgada.
