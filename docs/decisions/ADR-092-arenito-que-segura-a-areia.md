# ADR-092 — Arenito que segura a areia da vila

**Estado.** Opção B escolhida pelo autor em 2026-12-24, sobre a auditoria do jogo da 0.4.302
(`docs/testing/relatorios/jogo-20261224-1405-04302-auditoria.md`), notas 1 e 2. Entregue na 0.4.304.

## Problema

O autor pediu várias camadas de arenito abaixo do primeiro bloco de areia do chão da vila, para que cavar não abra
buracos. O mod já firmava duas camadas (Regra 92), mas só trocava areia por arenito: a areia sobre um vão continuava solta. A
varredura leva cerca de um minuto e se repete a cada dia de jogo, então a coluna que o nivelamento cortava ficava
solta até a volta seguinte.

A casa sem chão tem a mesma raiz. O piso das casas do deserto é de areia no molde do Minecraft (32 das 56 colunas da casa
da nota). Com um buraco embaixo, o piso cai. A rotina que enche o vão sob as casas (Regra 304) pula a coluna sem piso, e a
casa ficava aberta para sempre.

## Decisão

- Sob a areia da superfície, em toda a área da vila, há **três** camadas de arenito. Elas entram no lugar de areia e
  também no lugar de vão seco.
- A coluna que o nivelamento corta ou aterra é firmada na mesma hora.
- O piso de areia que caiu numa casa gerada volta em arenito. O vão de até 7 blocos embaixo dele é enchido; sobre um buraco
  mais fundo entram só as três camadas, que não caem.
- Este arenito é aterro de vila: **surge sem origem física**, como o chão do bioma da Regra 21 e da Regra 304 (exceção
  `FOUNDATION_GROUND` da ADR-034). Ninguém o recolhe para estoque.

## Limites

- A passagem da mina, a água e o vão ocupado por alguém não recebem bloco.
- Na coluna em que o jogador mexeu, só a areia que já existe vira arenito. O buraco dele fica.
- O fundo do buraco não é enchido: caverna e ravina continuam existindo embaixo da vila.

## Alternativas recusadas

- Trocar toda a areia do molde das casas por arenito na geração: muda a aparência das casas do jogo e não segura a areia
  das ruas e dos quintais.
- Encher o buraco inteiro: gasta milhares de blocos e fecha a caverna que o jogador pode querer.
- Fazer o Zelador buscar o arenito no baú: o chão cairia enquanto a vila não tivesse arenito, que é o problema da nota.
