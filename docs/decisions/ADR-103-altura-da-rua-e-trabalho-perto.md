# ADR-103 — Altura da rua, roça dividida e trabalho perto

**Estado.** Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.329
(`docs/testing/relatorios/jogo-20261226-0855-04329-savana-auditoria.md`). São três versões. A 0.4.330 entrega as Regras 731 a 733. As
outras partes estão em "Próximas partes".

## Problema

1. **A casa com escada própria nascia cercada.** O mod media a altura da casa pela porta. Sete plantas do jogo têm a porta 2 ou mais blocos
   acima da rua, com a escada dentro da planta, ou um porão abaixo dela. O patamar de 8 blocos da Regra 730 virou um muro de 3 blocos.
2. **O beiral também enganava a medida.** Quatro casas nasciam um bloco alto, porque a primeira coluna livre à frente da porta ficava depois
   da beira do telhado. O teste que percorre todas as plantas achou isso.
3. **A placa subia ao telhado** nas casas com tocha acima da porta.

## Decisão

- **A altura da casa é a do encaixe da rua na planta.** Todas as casas do jogo têm o bloco de encaixe `building_entrance` um acima do chão da
  rua. É o dado que o próprio jogo usa para ligar a casa à rua. A criação do mundo, a obra, o nivelamento e o grafo leem a mesma medida
  (`OwnStairs`).
- **A casa com escada própria tem uma entrada só, o pé da escada.** O chão em volta fica nessa altura, e a escada da planta faz o resto.
- **Um teste percorre todas as plantas de casa do jogo.** Ele confere a altura de nascença e que se chega a pé à porta.
- **O canteiro com água leva o chão reto até 3 blocos da fonte** (Regra 733).

## Limites

- A altura de nascença só vale em mundos novos.
- A `taiga_medium_house_1` erguida pela colônia continua assentada pela porta do porão. A gerada com a vila usa a rua.
- O lado para onde a obra vira ainda é o da porta. Na `savanna_fisher_cottage_1` e na `desert_cartographer_house_1` erguidas pela colônia, a
  escada pode sair de lado para a rua. O grafo chega ao pé dela.

## Próximas partes

- **0.4.331:** roça dividida entre os fazendeiros, pastor fora de caverna sem volta, boca de caverna perto das casas fechada e bunker em cada
  nível da mina.
- **0.4.332:** escolha da obra em pedaços, medida que separa o custo do trabalho dos aldeões e próximo alvo perto do atual.

## Alternativas recusadas

- **Uma lista de casas com a altura escrita à mão:** cobre só as plantas conhecidas e não pega o beiral.
- **Contar os degraus da porta para baixo:** a escada pode virar, e o porão não tem degrau por fora.
