# ADR-094 — Onde o frio não entra

**Estado.** Opção B escolhida pelo autor em 2026-12-25, sobre a auditoria do jogo da 0.4.308
(`docs/testing/relatorios/jogo-20261225-0002-04308-auditoria.md`), notas 2, 3 e 5. Entregue na 0.4.310. Substitui a escolha 2 de
2026-12-09, que protegia só a água da plantação e não chegou a ser feita.

## Problema

Na planície nevada o autor pediu três coisas: curral e fazenda grande sem gelo e sem neve, a tocha da colônia aquecendo por igual
tudo o que ilumina, e nenhuma neve dentro das casas. No mundo salvo, 10 dos 16 poços das fazendas grandes estavam congelados, havia 108
camadas de neve nelas e 79 no curral, e 11 casas tinham neve sob o telhado.

O jogo congela a água e assenta a neve onde a luz de bloco é menor que 10 (`ServerWorld.tickIceAndSnow`, `Biome.canSetIce` e
`Biome.canSetSnow`). A tocha da colônia ilumina longe por meio de oito pontos de luz, e entre eles a luz fica fraca. O gelo e a neve saíam
em manchas.

## Decisão

- **Uma pergunta só, `WarmGround.isWarm`.** Um lugar é aquecido quando está na coluna de um curral ou de uma plantação da colônia, ou a
  até 24 blocos de uma tocha da colônia: os 10 do anel de luz mais os 14 que um bloco de luz 15 alcança.
- **Mixin `ServerWorldFrostMixin`.** No tique de gelo e neve, o "sim" do jogo vira "não" onde o lugar é aquecido. O mixin só pergunta
  depois que o jogo já respondeu que sim, e a decisão mora fora dele (ADR-004 §4). Nada muda nos outros lugares do mundo.
- **O que já estava gelado derrete.** A cada minuto de jogo, um lugar por vez, a camada de neve e o gelo comum a céu aberto saem dos
  lugares aquecidos.
- **A casa pronta fica sem neve sob o telhado.** A limpeza acontece ao fechar a obra e, nas casas de pé, na mesma volta do degelo. A neve
  que o molde da casa pede fica, lida da planta na orientação em que a casa está.
- **Nenhuma luz é acrescentada.** O bloco de luz no vão de um degrau já parou o mineiro uma vez (ADR-079).

## Limites

- A neve e o gelo que o jogador pôs ficam, enquanto o diário de edições se lembra deles: desde que o mundo abriu.
- Bloco de neve, gelo compactado e gelo azul não derretem: são peça de casa na vila nevada.
- O lago congelado a até 24 blocos de uma tocha vira água, e quem andava por cima dele dá a volta.
- As casas que nasceram com a vila não passam pela limpeza de dentro; a planta delas não está no registro de obras.

## Alternativas recusadas

- Mais blocos de luz entre os pontos do anel: apagaria a noite da vila e voltaria ao problema da ADR-079.
- Trocar o bioma das colunas: muda a cor da grama, a chuva e os animais.
- Só limpar, sem barrar: a neve voltaria a cada nevasca, e a limpeza não teria fim.
