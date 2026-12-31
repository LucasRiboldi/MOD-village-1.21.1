# ADR-114 — A vila relê só o que mudou

**Estado.** Aceita. Pedido do autor de 2026-12-31, nos jogos da 0.4.355: "lugares que já funcionam e já foram corrigidos não precisam ser lidos
para sempre". Entregue na 0.4.357 (Regras 828, 829 e 830). Emenda a ADR-090, no ponto da rodada de duas passadas.

## Problema

O mod relê a vila inteira, os baús e as próprias listas sem parar, mesmo onde nada mudou. A conta cresce com a vila: mais colunas, mais baús, mais
moradores perguntando. O servidor tem 50 ms por tique, e a vila fica nesse orçamento para sempre.

## Medição

Jogos da 0.4.355, linhas `VC_COST`, em ms por tique no começo e no fim do jogo:

| Trabalho | Deserto | Taiga | O que se repetia |
|---|---|---|---|
| Registro do terreno | 0,70 a 0,79 (pico de 115) | 0,53 a 0,58 | A vila inteira lida duas vezes por quadro, sem parar |
| Fazendeiro | 0,05 a 0,50 | 0,06 a 0,12 | Sem nada a colher, a procura inteira voltava em todo tique |
| Aldeões presos, itens no chão e tempos | 0,11 a 0,40 (pico de 627) | 0,10 a 0,27 | A lista de baús por aldeão, mesmo sem item no chão |
| Mineiro | 0,07 a 0,26 | 0,10 a 0,25 | A mesma escada recalculada a cada passo |
| Ruas | 0,14 a 0,21 | 0,14 a 0,11 | Releitura no intervalo, com o mesmo resultado |
| Ciclo da vila | 0,05 a 0,10 (pico de 521) | 0,05 a 0,09 (pico de 1.046) | A mesma conta de baús para cada morador livre |
| Total | 2,00 | 1,57 | |

O perfil do Spark do terço final dos dois jogos deu as causas. Entre elas, três perguntas curtas feitas milhares de vezes: se um bloco está numa
obra aberta (0,18 a 0,20 ms por tique, com um identificador sorteado a cada pergunta), qual é a lista de todas as minas (0,12) e quais são os baús
da vila (0,21 a 0,29).

## Decisão

- **Quem lê a vila inteira lê tudo uma vez, e depois só o que mudou** (Regra 828). O aviso de bloco mudado, que já existe para as ruas (ADR-042 e
  `WorldChunkBlockChangeMixin`), passa a anotar a coluna em `ColumnChanges`, por leitor. O leitor pega as anotações e relê só essas colunas. Também
  relê a pegada de construção nova, trocada ou tirada, e o pedaço do mapa que entrou ou saiu da memória. Usam isso o registro do terreno
  (`TerrainSurvey`) e a procura de tronco sem copa (`BareTrunks`).
- **Quem não achou nada espera antes de procurar de novo** (Regra 829). O Fazendeiro espera um segundo.
- **A mesma pergunta na mesma procura é feita uma vez** (Regra 830). `ChestCounts` guarda a lista de baús e as respostas só enquanto a procura dura;
  baú mexido no meio joga a conta fora. A lista das minas e a forma da escada ficam prontas e só são refeitas quando mudam.

Nada disso vai para o mundo salvo, e a primeira leitura depois de abrir o mundo é inteira: o mundo continua sendo a fonte da verdade.

## Medição depois

Cinco dias simulados no deserto, mesma semente, com o registro do terreno ligado (`biome_sim.py fixed-desert --days 5 --terrain`), em ms por
tique no terço final. A vila antiga terminou com 20 trabalhadores e a nova com 16, e por isso parte da diferença é do tamanho.

| Trabalho | 0.4.356 | 0.4.357 |
|---|---:|---:|
| Registro do terreno | 0,694 | 0,009 |
| Ruas | 0,130 | 0,101 |
| Mineiro | 0,124 | 0,065 |
| Aldeões presos, itens no chão e tempos | 0,120 | 0,065 |
| Ciclo da vila | 0,053 | 0,048 |
| Fazendeiro | 0,045 | 0,044 |
| Total | 1,42 | 0,58 |

Os picos de 0,5 a 1,4 segundo são da fundação da vila, uma vez por mundo. Depois dela, os maiores ficam entre 150 e 300 ms.

## Alternativas recusadas

- **Ler com intervalo maior.** Divide o peso, mas ele continua crescendo com a vila, e a informação envelhece.
- **Marcar o lugar como pronto e nunca mais ler.** O jogador, o creeper e a água mudam o lugar pronto. Com o aviso de bloco mudado, o lugar pronto
  custa zero e ainda assim é visto quando muda.
- **Ler em outra linha de execução.** O mundo do jogo não pode ser lido fora da linha do servidor sem copiar os pedaços do mapa.

## Consequências

- Ler a vila parada custa zero colunas. Uma leitura nova começa pela caixa trocada: quando a área da vila cresce, a primeira leitura é inteira.
- Mudança que não troca bloco precisa avisar `ColumnChanges` por conta própria, como fazem `TerrainEdits` e `PlayerGround`.
- As demais leituras que seguem por intervalo estão no `TODO.md`.
