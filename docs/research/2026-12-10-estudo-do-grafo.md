# Estudo do grafo de ruas — por que ele encolhe (10-12)

Pedido do autor, nota D1 do jogo da 0.4.209 no deserto: "por que ele diminuiu? grafos já conectados não podem diminuir,
só mudar de formato; nós de entrada só somem se a porta deixar de existir; estruturas sem porta nunca deixam de
existir". O autor escolheu G1 C+B e pediu um estudo profundo do sistema antes da correção. Decisão: ADR-078.

## 1. O caminho de uma releitura

A cada 600 tiques (`RoadGraphRefresh.SOON`), ou a cada 6.000 com tudo calmo, a releitura varre a caixa da vila coluna a
coluna e chama `RoadGraphRefresh.publish`:

1. **Entradas** — `StructureFronts.read`: porta de construção da colônia, peça da vila gerada, boca da mina, portão de
   curral (Regra 178), quina de plantação e porta do jogador. São os nós brancos.
2. **Quadrados sujos** — `RoadGraphBuilds.dirty`: quadrados de 16×16 cuja impressão mudou em duas leituras seguidas, ou
   que o mixin de bloco marcou (Regra 319). Na primeira leitura depois de abrir o mundo, todos.
3. **Montagem** — `NeighborhoodRoads.build` → `CityStreets.build`, nesta ordem:
   - o centro da rua (`hubOf`): o sino, ou a coluna livre com chão mais perto dele, até 8 blocos;
   - os 4 braços retos (`arm`), do centro até a borda da área da vila (Regra 444), mais 1 bloco por dia (Regra 442);
   - as ruas paralelas de 24 em 24 (`parallel`, Regra 442);
   - um ramal por entrada (`spur`), da mais perto do centro para a mais longe: em reta até a primeira coluna da rede numa
     das 4 direções, senão ao ponto mais perto da rede.
4. **Ligação** — `CityStreets.link`, a peça que decide tudo. Cada ligação é guardada pelo par de colunas
   `(de, até)` em `NeighborhoodRoutes.byPair`, com estado (planejada, travada, calçada, falhou). A ligação guardada sem
   quadrado sujo é reaproveitada; a nova ou suja é traçada pelo A*, **no máximo 16 por montagem**
   (`ROUTES_PER_BUILD`). A que não tem vez nem traçado guardado vai para a fila (`queued`, Regra 388) e **fica fora da
   rede desta montagem**. No fim, todo par não usado nesta montagem é apagado (`byPair.keySet().retainAll`).
5. **Gravação e uso** — `update` grava o grafo no save e escreve `VC_ROAD_GRAPH`; `publishNetwork` publica as linhas para
   os lotes (frente de rua, Regras 415 e 420), o pastor (Regra 452) e o resto; `growTips`/`claimTips` andam as pontas;
   `PathTrim.unmarked` devolve ao solo o caminho fora do grafo (Regra 242); `offerRepair` passa ao Zelador o que calçar.

## 2. O estado que o grafo carrega

| Estado | Onde | Vive |
|---|---|---|
| ligações por par, estado, montagens iguais | `NeighborhoodRoutes.byPair` | save (`RoadGraphStore.routes`) |
| comprimento e dia de cada braço | `NeighborhoodRoutes.lastEdge`, `lastDay` | save |
| grafo publicado | `RoadGraphStore.graph` | save |
| impressão dos quadrados | `RoadGraphBuilds.PRINTS` | memória |
| fila da última montagem | `RoadGraphBuilds.LAST_QUEUED` | memória |

## 3. O defeito

O par de um ramal depende do ponto de encontro com a rede, e o ponto de encontro depende de tudo o que foi traçado antes
dele (centro, braços, paralelas, ramais mais perto do centro). Qualquer mudança acima muda o par de muitos ramais de uma
vez:

- o centro anda um bloco (a coluna do sino fecha ou abre, Regra 436);
- um braço é traçado de outro jeito (quadrado sujo, chão que mudou);
- uma paralela nasce ou some (entrada nova longe da rua).

Cada ramal com par novo precisa de vez no A*. Com 40 entradas e 16 vezes por montagem, uns 24 ficam na fila, e a fila
fica fora da rede. O par antigo, que ainda passava no chão, é apagado no fim da montagem. O grafo gravado e publicado sai
com metade das entradas soltas, e se refaz em 2 ou 3 releituras.

**Evidência do jogo** (`docs/testing/relatorios/jogo-20261210-0909.md`, G1):

- deserto: `09:29:16 nodes=30 edges=11 … queued=38`, depois de `nodes=43 edges=43 … queued=0`; o mapa de zonas livres
  cai de `graph=406` para `graph=140`; o mesmo às 09:32:38;
- taiga: `09:23:07 nodes=43 edges=44` → `09:23:13 nodes=23 edges=1`, e de volta a 53/56 em um minuto;
- toda queda tem `queued` de 34 a 43; todo grafo cheio tem 0 ou 1.

**Prova em teste:** `DoorLinkStaysTest` monta 24 entradas, fecha a coluna do centro (o centro anda um bloco) e conta as
entradas sem aresta: 11 antes da correção, 0 depois.

## 4. O que o grafo pela metade estraga

Enquanto o grafo parcial vale (até 2 ou 3 releituras):

- **lotes** perdem a frente de rua perto do centro e a busca vai para longe — provável causa de G5 (curral a 96 blocos,
  plantação a 114);
- **sobra**: `PathTrim.unmarked` vê o caminho calçado da entrada solta como fora do grafo e o oferece para voltar ao
  solo (Regra 242 com a espera de 2 dias da Regra 390 segurando);
- **Zelador** recebe outra lista de colunas a calçar e muda de alvo, o que alimenta o deslocamento alto (G3);
- **pontas e pastor** leem uma rede menor.

## 5. A correção (ADR-078, Regra 453)

1. **A ligação da entrada fica** (C, `CityStreets.keptLinkOf`): sem vez para o ramal novo, a entrada usa o ramal guardado
   dela — o par que tem a coluna da entrada numa ponta, traçado, sem coluna fechada. Ele entra na rede e não é apagado.
   A entrada continua contando na fila, e o ramal novo é traçado quando a vez chegar: o grafo só muda de forma.
2. **O grafo só troca inteiro** (B, `RoadGraphHold`): se mesmo assim o grafo novo solta uma entrada que existe e que
   estava ligada no guardado, e ela não falhou com motivo, a montagem não é gravada nem usada (sem sobra, calçada,
   pontas ou rede nova); fica o guardado, com `VC_ROAD_GRAPH_HELD`. A entrada que falhou de verdade (`loose` com motivo)
   ou que sumiu não segura o grafo: segurar por ela o congelaria.

## 6. O que fica aberto

- **O pisca-pisca do deserto** (42 ↔ 43 nós a cada 5 s): uma ligação que alterna. A trava B segura a troca que perde
  porta, mas a causa (provável: centro alternando entre duas colunas, ou quadrado sujo que volta toda leitura) precisa da
  linha `VC_ROAD_GRAPH_HELD` e do `changes=` do próximo jogo.
- **O braço refeito todo dia**: o par do braço é `(centro, ponta)`, e a ponta anda 1 bloco por dia; o braço inteiro passa
  de novo pelo A*. Num chão plano o traçado é o mesmo; num morro pode mudar e puxar os ramais. Crescer o braço só pelo
  pedaço novo é a próxima medida, se o jogo mostrar `VC_ROAD_GRAPH_HELD` na virada do dia.
- **Medida do contrato** da ADR-065: no máximo 3 mudanças de grafo por dia numa vila parada (`changes=`).
