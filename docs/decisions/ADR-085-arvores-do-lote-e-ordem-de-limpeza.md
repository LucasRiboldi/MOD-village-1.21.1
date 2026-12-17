# ADR-085 — O lenhador derruba o lote antes da obra e limpa a vila sem pedido

**Estado:** decisão do autor em 2026-12-17, opção C da auditoria do jogo da 0.4.248
(`docs/testing/relatorios/jogo-20261217-0047-auditoria.md`). Regras 510 e 511. Emenda as Regras 22 e 457.

## Evidência

No jogo da 0.4.248 (taiga), o lenhador ficou sem pedido depois que o estoque de madeira encheu, com árvores e troncos de
pé dentro da vila. As árvores dos lotes sumiam de uma vez na abertura da obra, sem ninguém as cortar.

## Decisão

1. **O lote espera o lenhador (Regra 511).** Com árvore no lote e lenhador que possa ir, a obra fica guardada em
   `LotFelling` com o mesmo lote e a mesma planta. Nenhum outro lote se procura enquanto isso. As árvores do lote passam à
   frente de qualquer outra, também para quem já tem pedido de madeira.
2. **A espera tem fim.** A obra abre quando não sobra tronco que ele alcance. Sem lenhador disponível, ou com 2.400 tiques
   de expediente sem nenhum tronco a menos, ela abre como antes e a preparação limpa o lote (Regra 22).
3. **A ordem de limpeza (Regra 510).** O lenhador sem pedido recebe uma tarefa de madeira comum, com o mesmo corte bloco a
   bloco e os mesmos guardas de travamento. Ela só vale no lote guardado e dentro da vila, e fecha quando não sobra árvore.
   O teto de madeira da colônia não a segura; a falta de espaço nos baús, sim.
4. **O que fica de pé:** o bosque da vila, as árvores da casa do lenhador e o viveiro em volta do baú dele.
5. **A muda não volta** para o lote nem para o lugar do que a ordem limpou.

## Fora do escopo

- O acampamento da segunda mina: a casa dele depende da boca, e a obra abre como antes.
- O lote guardado não vai para o save: ao reabrir o mundo, a colônia procura de novo.

## Consequências

- A obra em mata começa mais tarde. `VC_LOT_FELLING` registra a espera e o motivo do fim (`felled`, `no_lumberjack`,
  `timeout`); `VC_TREE_ORDER` registra cada ordem. O próximo jogo mede os dois.
- Durante a espera a rua ainda pode ser traçada pelo lote. A conferência da abertura recusa o lote que deixou de servir.
