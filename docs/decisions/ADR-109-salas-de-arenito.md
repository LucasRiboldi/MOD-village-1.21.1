# ADR-109 — As salas de arenito saem da descida reta da mina do deserto

**Estado.** Aceita. Opção C escolhida pelo autor em 2026-12-29, no ponto 10 de `docs/technical/Alternativas-0.4.343-dez-pontos.md`. Entregue
na 0.4.345 (Regra 782), junto da Regra 783. Completa a ADR-079 (mina circular) e a ADR-076 (rede da mina).

## Problema

No deserto da 0.4.343 havia 903 peças de arenito liso esperando. O Fundidor parou 66 vezes sem arenito, e o Mineiro ia buscá-lo na superfície, a
100 ou 170 blocos. O autor pediu um nível da mina só para o arenito.

## O que foi medido

No mundo salvo desse jogo, em volta da boca da mina (158, 77, 521):

| Lugar | Arenito |
|---|---|
| Primeiro patamar da escadaria, em y 54 | 11% dos blocos |
| Patamares de baixo | perto de zero |
| Rede dos dois lados da descida reta, pés em y 63 a 65 | 76% a 78%, de 1.853 a 2.043 blocos |

O arenito fica logo abaixo do chão e acaba onde a escadaria circular começa. Um nível a mais na escadaria não o alcançaria.

## Decisão

- **De onde sai.** Dos dois lados da descida reta, que já passa pela camada certa. O desenho é o mesmo da rede dos salões (`MineSpine`): corredor
  de até 32 blocos e galerias a cada 6.
- **Em que altura.** No degrau em que as duas redes juntas tocam mais arenito. A conta é feita uma vez, com a descida pronta e o terreno em volta
  carregado, e a rede escolhida fica gravada no mapa da mina.
- **Quando não há.** Com menos de 128 blocos de arenito a mina fica sem sala, e o pedido vai à superfície, como na Regra 643.
- **Segurança.** Quatro blocos de chão por cima da altura livre. A rede não tira degrau, piso nem teto da escada e desvia de salão e bunker. A
  casca e a proteção contra areia e água são as da rede dos salões.
- **Quem cava.** Um Mineiro de cada lado, só com pedido de arenito e só em vila de deserto.

## Alternativas recusadas

- **Encurtar a descida reta para o primeiro patamar cair no arenito.** O melhor caso medido teria 58% de arenito, contra 78% da rede, e mexeria na
  mina de todos os biomas.
- **Alargar a pedreira da superfície.** Não gasta mina, mas rebaixa o terreno que o autor quer plano e fica longe da vila.

## Consequências

- A mina medida ganha cerca de 2.000 blocos de arenito perto da boca. Uma casa grande do deserto pede algumas centenas.
- A rede ocupa até 34 blocos para cada lado da descida e entra na área da mina.
- O registro `VC_MINE_SANDSTONE` diz o degrau, a altura e quanto arenito a rede toca. É o número a conferir no próximo jogo.
