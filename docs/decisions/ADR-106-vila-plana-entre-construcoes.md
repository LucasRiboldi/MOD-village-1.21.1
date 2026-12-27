# ADR-106 — O chão é plano de uma construção até a próxima, com escadaria no meio do vão

**Estado.** Aceita. Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.336
(`docs/testing/relatorios/jogo-20261226-1902-04336-taiga-auditoria.md`). Entregue na 0.4.340 (Regras 765 e 766).

## Problema

O autor pediu, nas notas 1 a 3: "todos blocos acima da base de uma estrutura ate a proxima estrutura devem ser retirado para um acesso
livre de toda area" e "tentar que toda vila fique mais plana e acessivel por escadaria".

O nivelamento cuidava de cada construção em separado. O chão ficava reto até 8 blocos dela (Regra 708) e em degraus até 16 (Regra 685).
Daí em diante valia o terreno. Entre duas casas a 30 blocos uma da outra sobrava um calombo que ninguém tinha a tarefa de tirar.

## Decisão

- **O vão tem dona.** Vão é o chão entre duas construções a até 48 blocos uma da outra. Cada coluna dele é da construção mais perto e vai à
  altura dela (`GradeOwners`, Regra 765). O que está acima sai, e a baixada é aterrada.
- **A escadaria é do próprio chão.** Onde as duas alturas são diferentes, o encontro fica no meio do vão, em degraus de 1 bloco com piso de
  2 colunas. Não há bloco de escada: o autor recusou a escada fixa em 21-10, e um degrau de 1 bloco já se sobe andando.
- **Fora da vila nada muda.** Do lado de fora das construções continuam os 16 blocos da Regra 685.
- **O vão já nasce plano** (`VillageAprons`, Regra 766). Na criação do mundo ficam de fora a água e o terreno a mais de 6 blocos da
  altura da casa, para o morro não virar cratera de uma vez. O Zelador faz o resto durante o jogo.
- **Entre duas partes da vila em alturas diferentes, o chão de fora passa de uma à outra aos poucos** (`VillageBlend`). Antes a altura
  trocava numa coluna só.
- Continuam a valer a árvore, o chão feito pelo jogador, a frente das portas e a água com parede (Regras 589, 650, 652 e 725).

## Medidas

Plano do Zelador, calculado sobre as fotos de terreno dos jogos. A coluna "reto" é a parte do vão na altura da construção mais perto.

| Vila | Reto antes | Reto depois | Acima da base | Blocos mexidos |
|---|---:|---:|---:|---:|
| Taiga da 0.4.336, início | 59% | 91% | 26% para 5% | 7.641 para 17.507 |
| Taiga da 0.4.332, início | 48% | 70% | 19% depois | 17.222 depois |
| Neve da 0.4.332, morro, início | 22% | 27% | 20% depois | 28.684 para 63.383 |

Refazer o plano sobre o chão já pronto não mexe em nenhuma coluna. O cálculo leva de 13 a 90 ms.

Chão de nascença, com a mesma semente, em mundos simulados com e sem a Regra 766. Degrau é o par de colunas vizinhas com 2 blocos ou mais
de diferença, na vila e em volta dela.

| Bioma | Vão reto | Acima da base | Degraus |
|---|---:|---:|---:|
| Taiga | 58% para 76% | 14% para 9% | 325 para 140 |
| Planície nevada | 58% para 92% | 10% para 4% | 1.041 para 583 |
| Planície | 83% para 92% | 11% para 2% | 54 para 21 |
| Savana | 80% para 93% | 12% para 5% | 413 para 253 |

A primeira versão deixava a planície com 72 degraus, contra 54 de antes. O chão entre as casas e uma roça mais alta trocava de altura numa
coluna só; a transição do `VillageBlend` corrigiu isso. O cálculo na criação do mundo continua em cerca de 7 segundos.

## Alternativas recusadas

- **Só cortar, sem aterrar.** A baixada entre duas casas continuaria a ser um buraco a contornar.
- **Limite de 5 blocos por coluna no corte do Zelador.** O plano avançava um pouco por vez e nunca terminava: o chão pronto voltava a ser
  obra.
- **Dobrar só a faixa reta, de 8 para 16 blocos.** O calombo do meio do vão continuaria lá.
- **Blocos de escada.** Recusada pelo autor em 21-10 (Regra 75).

## Consequências

- O Zelador tem mais ou menos o dobro de blocos a mexer na vila plana. A parte que já nasce pronta compensa parte disso.
- A construção nova muda o chão pronto do vão que ela cria (emenda à Regra 651).
- No morro alto a vila continua em patamares (ADR-104). O ganho ali é pequeno.
- O próximo jogo confirma se o Zelador dá conta do trabalho e se a vila parece natural.
