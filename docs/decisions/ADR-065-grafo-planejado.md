# ADR-065 — O grafo planejado: um modo só, árvore que cresce, aresta com estado

**Estado:** aceita pelo autor em 2026-11-26, sobre a pesquisa `docs/research/2026-11-26-grafo-de-um-modo.md` (L4 do jogo
da 0.4.150). Implementação em etapas (§ Ordem), com um jogo do autor entre elas. Substitui a ADR-057. Emenda a ADR-050 (a
trava de 10 dias sai), a ADR-052 (a ponta deixa de andar 1 bloco por dia) e a ADR-043 (o grafo deixa de ser relido do
mundo depois da importação).

## Contexto

O grafo de hoje lê os blocos de caminho do mundo, afina em linhas e remonta a rede a cada leitura. Esses blocos são os
que ele mesmo manda pôr e apagar: é um laço que oscila (estudo de 18-11, §3.1). A ADR-057 abriu três modos para comparar.
As medidas:

- **Bancada de 18-11, 3 dias por bioma:**
  - `atual` muda 16 a 20 vezes por dia, com 7 a 12 partes soltas;
  - `regioes` muda 20 a 22 vezes por dia, com as mesmas partes soltas;
  - `vizinhanca` muda 4 a 11 vezes por dia, sem parte solta, mas com 3 a 8 vezes mais colunas a calçar.
- **Jogo da 0.4.150, no `atual`:**
  - 13 mudanças por dia;
  - de 509 colunas calçadas pelo mod, 266 viraram grama, e de 174 do jogador, 86, sem nenhuma troca no diário dos blocos;
  - o Zelador calçava o que a linha mandava e, quando a linha andava, a limpeza apagava (L1, L2).

O mod RoadArchitect não oscila porque não relê o mundo:
- o nó nasce quando a estrutura é achada;
- cada aresta guarda o traçado e um estado (nova, pronta, falhou);
- tudo fica no save.

## Decisão do autor

1. **Um modo só.** Saem os modos `atual` e `regioes`, a chave `/vc grafo modo` e as cores de aresta por modo. A base é o
   modo `vizinhanca` (`NeighborhoodRoads`): nós semânticos, traçado por A* com custo e o aviso de bloco mudado por mixin.
2. **Nós:**
   - o centro;
   - cada entrada: porta de construção da colônia, peça da vila gerada, boca da mina, portão do curral, quina da plantação
     e porta do jogador (Regra 321);
   - as pontas do §5.
3. **Quem liga a quem: árvore que cresce.** Cada nó novo liga ao ponto mais perto da rede que já existe, e não a outro nó
   solto. Na fundação, as entradas da vila gerada entram pela ordem da distância ao centro. Não há laço planejado; o
   caminho que já existe no mundo, da vila gerada ou do jogador, entra como chão barato no A* e pode virar trecho da rede.
4. **Traçado:**
   - o A* de hoje: plano 1, degrau de 1 bloco +2, caminho existente ×0,3, curva +0,5;
   - proibido: água, construção, degrau maior que 1;
   - com cache de altura do chão por montagem.
5. **Pontas: só por recusa de lote.** Uma ponta nasce ou avança de um lado da caixa só quando a busca de lote fecha a volta
   sem lote daquele lado. Sem recusa, a rede não cresce sozinha.
6. **Estado de cada aresta:**

   | Estado | Quer dizer | Quem muda |
   |---|---|---|
   | `PLANEJADA` | traçado feito, ainda pode mudar | a montagem |
   | `TRAVADA` | traçado igual em 3 leituras seguidas e chão conferido; não muda mais sem evento | a montagem |
   | `CALÇADA` | toda coluna tem caminho no mundo | a leitura do mundo |
   | `FALHOU` | sem traçado, com o motivo: água, construção, sem chão, longe demais | a montagem |
   | `NA_FILA` | ainda não traçada nesta montagem (teto por leitura) | a montagem |

   `NA_FILA` não é falha: o log separa os dois (`loose=` só para `FALHOU`, com o motivo).
7. **Quando o grafo muda: só por evento.**
   - Eventos: construção nova ou demolida, entrada nova ou retirada, bloco mudado no traçado (o aviso do mixin
     `WorldChunkBlockChangeMixin`, que já existe), ou recusa de lote do §5.
   - Fora disso, a leitura do mundo só atualiza o estado: está calçada, ou algo bloqueou.
   - A aresta `TRAVADA` bloqueada volta a `PLANEJADA` e é traçada de novo.
8. **Guardado no save** (`RoadGraphStore`): as arestas, o traçado, o estado e a contagem de leituras iguais. Reabrir o mundo
   não muda o grafo.
9. **Zelador e limpeza** (pedidos L1 e L2 do autor):
   - o Zelador só calça aresta `TRAVADA`;
   - a limpeza só devolve ao solo o caminho que a colônia pôs, que está fora de toda aresta há pelo menos 2 dias de jogo;
     nunca o da vila gerada nem o do jogador;
   - toda troca dela vai para o diário dos blocos (Regra 384).
10. **Migração:** na primeira carga de um mundo com o grafo antigo, ele é importado uma vez. A aresta toda calçada entra
    `CALÇADA` e trava; a outra entra `PLANEJADA`. Nada calçado é apagado na troca.
11. **Entrada manual no piso do jogador** (opção B, Regra 482, 14-12-2026). O Marcador de Rua pode formar um ramal
    dentro dos limites da vila. A releitura busca até 32 passos cardinais por piso seco com folga para o aldeão e
    desnível de até um bloco. O caminho deve alcançar um trecho fisicamente ligado ao centro. Vale um tabuleiro
    elevado em terreno seco. A Regra 264 continua vetando água sob o tabuleiro.
    O próprio bloco guarda a entrada. A rede de navegação recebe o ramal calculado, enquanto o plano salvo preserva
    sua função de planejar o calçamento. Um bloqueio tira o ramal da rede. O piso reparado permite refazê-lo.
    A navegação usa a altura do piso publicado para escolher o próximo trecho e aplicar o custo de rua.

## A fonte da verdade

O invariante do `AGENTS.md` diz: "o mundo é a fonte da verdade: não persista estado que o Minecraft já guarda". O
traçado planejado e o estado da aresta são intenção da colônia, que o Minecraft não guarda, então guardá-los cumpre o
invariante. O estado físico (calçado ou não, bloqueado ou não) continua lido do mundo.
As entradas manuais e seus ramais são lidos do mundo pelo §11.

## Consequências

- **Sai:** o afinamento e o que depende dele:
  - `RoadThinning`, `RoadChains`, `RoadRouting`, `RoadMask`, `RoadSquares`, `RoadSettling` e boa parte de `RoadLines`;
  - `RoadRegions` como modo; a impressão digital fica só se servir de evento;
  - a trava de 10 dias (Regras 225 e 306);
  - cerca de 2.000 linhas do núcleo, e os testes de forma (`RoadGeometryPinTest` e vizinhos) saem ou mudam.
- **Regras afetadas:**
  - a emendar: 177 (deixa de ser afinamento), 214, 216, 223 a 225, 229, 230, 306 e 319 a 322;
  - a criar: uma regra por etapa.
- **Contrato, que vira teste e medida:**
  1. Toda entrada está ligada ao centro, ou `FALHOU` com motivo no log.
  2. Nenhuma aresta passa sobre água, através de construção ou com degrau maior que 1.
  3. Numa vila parada, no máximo 3 mudanças de grafo por dia (`changes=`); hoje são 13 a 22.
  4. Nenhum caminho da vila gerada ou do jogador é apagado; nenhuma coluna calçada é apagada antes de 2 dias fora de
     toda aresta.
  5. Reabrir o mundo não muda o grafo.
- **Risco:** é a maior troca do núcleo desde a ADR-043. Por isso as etapas 1 a 3 correm dentro do modo `vizinhanca`, com
  os outros dois modos ainda de pé, e só a etapa 4 os tira.

## Ordem

| Etapa | O quê | Prova |
|---|---|---|
| 1 | Estado por aresta, traçado guardado no save, `NA_FILA` separado de `FALHOU` (dentro do `vizinhanca`) | GameTest que reabre o mundo e o grafo fica igual |
| 2 | O Zelador só calça `TRAVADA`; a limpeza com os 2 dias, sem o caminho do jogador, com diário | GameTest com caminho do jogador que fica |
| 3 | Árvore que cresce no lugar da vizinhança relativa; ponta só por recusa de lote | Teste de propriedade: toda entrada ligada ou com motivo |
| 4 | Migração do mundo antigo; o `vizinhanca` vira o único modo; saem `atual`, `regioes` e a chave | GameTest de mundo antigo carregado |
| 5 | Perfil longo nos 3 biomas contra a bancada de 18-11 | `changes=` ≤ 3 por dia numa vila parada |

Cada etapa sai numa versão própria e espera o jogo do autor antes da seguinte.

## Emenda de 2026-11-27 — a malha de cidade (M1 🅲, jogo da 0.4.151)

Pedido do autor, com a imagem do modo `vizinhanca` mostrando duas linhas lado a lado: "simplificar os nós do grafo modo
vizinhança, e tentar deixar todos em linhas retas, a idea é a menor quantidade de linhas, nunca uma linha próxima da outra
perpendicular (uma ao lado de outra), a busca é que ele seja como as ruas de uma cidade". Escolha: M1 🅲. Troca os itens 3
e 5 da decisão e adianta a etapa 3 para antes da etapa 2.

1. **Ruas principais:** quatro braços retos saem do centro, nos eixos leste, oeste, sul e norte.
   - Cada braço vai até a entrada mais distante que se liga a ele.
   - O braço cresce quando uma volta da busca de lote fecha sem lote: cresce o do lado com mais recusas, até o limite de
     crescimento da vila (Regra 229).
   - Traçado por A* num corredor estreito em volta do eixo. Onde não passa (degrau maior que 1, água, construção), o
     braço para ali, com o motivo.
2. **Ramais:** cada entrada, da mais perto do centro para a mais longe, liga em reta à linha da rede mais perto que está
   na mesma coluna x ou na mesma linha z dela: o ramal perpendicular. Sem reta possível, liga ao ponto mais perto da rede
   (a árvore do item 3).
3. **Traçado de tudo:** a coluna que já é da rede nesta montagem fica quase de graça, e as ligações se juntam; a coluna
   encostada de lado numa linha, sem estar nela, fica cara; a curva fica cara. Nunca duas linhas lado a lado.
4. **Nós:** o centro, as entradas e os cruzamentos.

**Escolhas do executor, ajustáveis pelo jogo:** corredor de 2 blocos de cada lado do eixo; o braço cresce 16 blocos por
volta sem lote; custos: coluna da rede ×0,1, coluna encostada +4, curva +2.

## Emenda de 2026-12-09 — etapa 4 e a rua de cidade

Bancada de 09-12 no modo `vizinhanca` (2 dias, taiga): 42 nós, 1 porta solta sem passagem; 77% do traçado em retas de 8
blocos ou mais, 2 curvas por ligação. O desenho é de pente: ruas retas com ramais em ângulo reto, sem ruas paralelas nem
quarteirões. Na planície e no deserto o grafo nem montou: a releitura desistia inteira quando uma rua conhecida estava num
pedaço do mapa não carregado.

Escolha do autor (L4 9🅰️, depois opção B): ficar com um grafo só, conferir que ele liga toda entrada e que desenha ruas
longas, como as de uma cidade real. Em duas versões:

1. **Etapa 4 (0.4.193, Regra 436):** o planejado é o único grafo; saem os modos `atual` e `regioes`, o comando e a trava de
   dias como trava do grafo (ela segue só para os postes e o verde do mapa). A rua num pedaço não carregado fica de fora da
   leitura, que segue. A porta com a frente dentro da caixa da construção, sem caminho que já saia dela, sai pela caixa; o
   braço encurtado não termina na água (as duas falhas apareceram nos testes ao trocar de modo). O mundo do grafo antigo guarda, na primeira
   leitura, tudo que a colônia calçou (§10), tirando essas colunas da sobra da Regra 390. Sai o afinamento (`RoadThinning`,
   `RoadChains`, `RoadRouting`, `RoadMask`, `RoadSquares`, `RoadTips`, `RoadLinks`, `FarmRingPaths` e a montagem de
   `RoadLines`) e os testes de forma dele.
   Na bancada da 0.4.193, planície e deserto ainda saíam sem grafo: o centro é o sino (coluna sem chão), a falha do braço
   valia pelo ramal da mesma entrada, e sem grafo toda releitura contava como a primeira, refazendo as mesmas 16 ligações
   e deixando o resto na fila. As três foram corrigidas na 0.4.194 (Regra 436).
   Na bancada da 0.4.194 o deserto ainda saía sem grafo: a praça do sino é de arenito liso, que o calçador recusa, e o
   traçado só aceitava como chão o que o calçador calçaria; o centro ficava ilhado. Na 0.4.195 (Regra 437, escolha C do
   autor) o terreno separa as duas perguntas: o chão original da vila fora das construções é passagem da linha, e só o
   que o calçador aceita entra no calçamento; a ligação que passa por ele conta como calçada.
   Na 0.4.196 (Regra 438) a vila do deserto passa a nascer com a rua e o piso da praça em caminho de areia, por um
   processador do mod nos pools Vanilla do deserto: o grafo e o calçamento usam a rua gerada como já calçada.
   Na 0.4.197 (Regras 439 e 440) o Zelador entra na primeira leva, e no deserto todo chão sob a linha vira caminho de
   areia; a coluna que sai da linha volta como arenito.
   Na 0.4.198 (Regra 441) o Zelador nivela entre as vezes de calçar, e no deserto a linha fora da altura é nivelada antes
   da calçada.
2. **Ruas paralelas e pontas (0.4.199, Regra 442):** a cada 24 blocos ao longo de cada rua principal nasce uma rua reta
   paralela, formando quarteirões, e cada porta liga à rua mais perto. Pedido do autor no mesmo dia: cada lado do quadrado
   da vila tem uma ponta que cresce 1 bloco por dia para fora, sempre, dando continuidade à vila. Isso troca o §5 (ponta só
   por recusa de lote) e volta ao ritmo da ADR-052.
   **Escolhas do executor, ajustáveis pelo jogo:** a paralela nasce sob demanda, quando uma entrada fica a mais de 12
   blocos (meio quarteirão) de toda rua, e só vai do braço que a cruza até a entrada mais distante que fica com ela; a
   malha inteira de 24 em 24 dobraria o calçamento de um Zelador só. A ponta é a do braço: anda 1 bloco por dia com
   entrada na colônia, e o impulso de 16 da volta sem lote (emenda de 27-11) continua somado a ela.

## Emenda de 2026-12-17 — robustez e medida (opção B da avaliação)

A avaliação de 17-12 (`docs/audit/2026-12-17-avaliacao-grafo.md`, nota 5,6) achou três fraquezas: o grafo é tudo ou nada
no centro, a fila de 16 ligações por montagem não acompanha vila grande (38% das montagens seguradas no jogo da 0.4.244),
e o A* guardava só a coluna, embora a curva dependa da direção de chegada. Escolha do autor: opção B, em uma versão
(0.4.252).

1. **Centro fora da ilha (Regra 516).** A rua nasce na coluna com chão mais perto do centro de onde se andam a pé pelo
   menos 32 colunas. Sem nenhuma assim, fica a mais perto, como antes.
2. **Fila que acelera (Regra 517).** A montagem que deixou fila dobra a vez da seguinte, até 48.
3. **A* com direção (Regra 518).** O estado é a coluna com a direção de chegada, e o teto conta colunas abertas. Com o
   custo cobrado certo, a rua que já existe a 1 bloco do eixo puxava o braço para fora dele. Por isso o item 4 da decisão
   ganha uma ordem: a reta exata primeiro, depois o corredor e o desvio largo, e o braço e a paralela partem já andando
   rumo à ponta. O ramal da porta mantém a curva de graça na partida (item 3: o caminho que já existe entra como chão
   barato).
4. **Medida.** A linha `VC_COST_ROADS` dá o custo de cada montagem. O contrato (§ Consequências, itens 1 e 2, mais a peça
   única) vira o teste de propriedade `RoadGraphContractProperties`. O contrato 3 (mudanças por dia) segue no `sim_gate.py`.


## Emenda de 2026-12-18 — a rede simples (opção B do jogo da 0.4.252)

Pedido do autor depois do jogo na taiga: os nós colados de um canto da vila (sete num quadrado de 13 blocos) deviam ser no
máximo dois, sem ruas paralelas a poucos blocos, cada porta ligada à linha mais perto e as ruas o mais retas possível.

- **Regra 522:** depois da malha e antes de as colunas virarem nós, `RoadSimplify` passa quatro vezes sobre a rede: o
  ramal da porta liga à linha a até 4 blocos se encurta 2; o trecho com outra volta quase tão curta sai; o trecho que
  corre colado a outra linha sai dela por uma reta, sem alongar a volta entre as pontas; o quadrado cheio de 2 por 2
  perde uma coluna. A entrada, a ponta do braço e o centro nunca saem; a mudança que soltaria uma parte da rede é
  desfeita. Medido na rede salva do jogo: o canto da imagem foi de 7 para 2 nós, e os pares de nós a até 4 blocos de 29
  para 15 (os que sobram são porta ao lado de cruzamento, porque toda porta é nó pela Regra 214).
- **Regra 523:** o grafo é amarelo no mapa: a aresta em `0xFFFF00` e o cruzamento em amarelo-ouro `0xFFC000`.
- A distância mínima entre ruas paralelas de 12 blocos (meia quadra) que o autor citou continua só na malha nova
  (`CityStreets`); a simplificação age até 4 blocos, para não apagar quadra de verdade.

## Emenda de 2026-12-20 — novas tentativas após falha

A Regra 575 aplica a opção B do item 4 do plano da 0.4.280. A busca anota em memória a coluna recusada mais perto da chegada.
Um quadrado marcado leva a conferir essa coluna. Só uma mudança no chão observado nela libera outra busca no mesmo dia.
Cada ligação, inclusive os desvios da ponta, volta a tentar no próximo dia para cobrir alterações fora do ponto observado.
A primeira tentativa da sessão recompõe essa observação. O save continua guardando o estado e o motivo da falha (§8).
