# ADR-100 — Folha natural não encosta em construção

**Estado.** Opção B escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.323
(`docs/testing/relatorios/jogo-20261226-0050-04323-taiga-auditoria.md`), notas 1 e 2. Entregue na 0.4.325 (Regra 718).

## Problema

O autor pediu: "a arvore pode crescer mas as folhas nao nascem encosttando na estrutura". No jogo da 0.4.323 havia 83 folhas naturais a até
um bloco de construção. A muda crescia sem olhar em volta, e a casa nova subia ao lado de árvore que já existia.

## Decisão

- **A árvore cresce como no jogo, e a folha que encosta sai no mesmo tique.** Todo bloco que muda já passa por `RoadRegionEvents.changed`.
  A folha que nasceu entra numa fila, conferida no fim do tique. Não há mixin novo.
- **Encostar é estar a um bloco de um bloco de construção, também na diagonal.** Ar, planta, outra folha e chão natural dentro da caixa da
  casa não são construção.
- **A folha que já estava lá sai por varredura,** uma construção por ciclo e colônia, em rodízio.
- **Ficam a folha do jogador e a da planta.** A praça `plains_meeting_point_3` tem uma árvore no molde.
- **Rua não conta.** O pedido fala de estruturas, e a árvore ao lado da rua faz parte da vila.

## Limites

- A folha sai sem deixar muda nem maçã.
- Numa vila grande, a primeira volta da varredura leva um ciclo por construção.
- A parte da vila fora dos chunks carregados fica para quando carregar.

## Alternativas recusadas

- **Impedir a árvore de crescer perto de construção:** o autor disse que a árvore pode crescer.
- **Um mixin no gerador de árvores:** não pegaria a folha de árvore que já existia nem a da casa que sobe depois.
- **Plantar mais longe:** já é assim para as mudas da vila, e não alcança a árvore do mundo.
