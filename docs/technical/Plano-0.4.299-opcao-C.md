# Plano da opção C do jogo da 0.4.298 (0.4.299 a 0.4.302)

Escolha do autor em 24-12. Causas na [auditoria](../testing/relatorios/jogo-20261224-0109-04298-auditoria.md); arquitetura na
[ADR-091](../decisions/ADR-091-setores-de-trabalho-e-rede-de-estoque.md). Uma versão por vez, cada regra com um teste que falha antes.

| Versão | Notas | Entrega | Estado |
|---|---|---|---|
| 0.4.299 | 3, 4, 5, 8, 15, 17 e as perdas de cama | Arco livre, segunda mina, mina que cresce para os lados, bunker seco e com camas, folga até a noite, cama com um dono (Regras 604 a 610) | Pronta, espera jogo |
| 0.4.300 | 1, 6, 7, 10, 14, 16, 19 e o vai e volta entre rotinas | Setores de 16 × 16 por trabalhador, faixa plana de 3 em volta das estruturas, só caminho na linha do grafo, árvore inteira antes do chão, histórico de terreno garantido, conferência de cada porta | Pronta, espera jogo (Regras 611 a 618) |
| 0.4.301 | Pontos 9 a 14 de 23-12 | Prazo do construtor só parado, segundo construtor a partir de 40 moradores, pastor que segue tosquiando, árvore derrubada de longe após 3 falhas, desvio curto do mineiro, material que só surge se parar de chegar, estoque maior dos artesãos e ajuda no chão, vaga nova pela fila | Pronta, espera jogo (Regras 619 a 626) |
| 0.4.302 | 9, 11, 12, 13, 18 | Rede de estoque por classe, barril de comida, armazém corredor (Regra 433), teto por item (Regra 432), meta de carne e carne na ceia | Pronta, espera jogo (Regras 432, 433 e 627 a 630) |

## Aceite no jogo

- 0.4.299: `VC_BED_LOST` com cama ocupada perto de zero, nenhum bloco no vão do arco, segunda mina aberta ou o motivo no log.
- 0.4.300: menos de 5% das escolhas a até 2 blocos de outro trabalhador; blocos que trocam de mão 4 vezes ou mais abaixo de 200.
- 0.4.301: cada ofício com até 15% de tempo ocioso, bloqueado ou encalhado (Regra 51).
- 0.4.302: nenhum baú de ofício com item alheio depois de um dia; comida abaixo do teto da vila.
