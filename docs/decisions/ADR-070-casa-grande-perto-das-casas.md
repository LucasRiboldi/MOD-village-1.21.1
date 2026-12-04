# ADR-070 — A casa grande nasce perto das casas da vila

**Estado:** aceita pelo autor em 2026-12-03 (opção C). Regra 414. Emenda a Regra 91 (casa fundadora: plano exato
primeiro, decisão de 2026-10-20) e a busca da Regra 338. Candidata até o próximo jogo.

## Contexto

No jogo da 0.4.166 de 03-12 (colônia 1425c560), a casa grande nasceu em 205,110,-526, a cerca de 105 blocos do meio
das 9 casas da vila (105,104,-417; `VC_BIGHOUSE_SEARCH ... reach=114`), sem aplainar nem cortar mato. Em 18 fundações
dos logs de 24-11 a 03-12 a distância mediana foi de ~42 blocos, e 6 passaram de 60 (109, 89, 81, 78, 65, 62).

A causa está na ordem de `FoundationLotSearch.candidates`: fora da altura das casas por último (Regra 338), depois o
desnível (plano exato antes de 1 ou 2), depois o mato, e só então a distância. Um lote plano e limpo a 100 blocos
vencia um lote a 10 blocos com 1 de desnível ou uma árvore. A busca não escrevia no diário dos lotes, então não havia
como saber se existia lote mais perto.

## Decisão do autor (opção C)

1. **Perto vence plano.** Depois da faixa de altura (Regra 338), a ordem é a faixa de distância do meio das casas, de
   16 em 16 anéis. Na mesma faixa continuam valendo, nessa ordem, plano exato, menor desnível, sem mato e mais perto.
2. **A busca vai ao diário dos lotes** (Regra 407) como `BIG_HOUSE`: as 500 primeiras recusas (as mais perto), o lote
   aceito e o separado por água (`CUT_OFF_BY_WATER`). A escolha sai em `VC_BIGHOUSE_LOT colony ring band spread
   clearing offLevel tested cutOff rule=414`.

## Consequências

- Mais casas grandes nascem com o chão aplainado (até 2 blocos) ou com árvore cortada perto da vila.
- As perguntas de segurança do lote saíram para `BigHouseLotCheck`, que devolve o motivo da recusa; `BigHouseFoundation`
  delega a elas.
- No próximo jogo, `lot_report.py` mostra as recusas mais perto da casa grande e `VC_BIGHOUSE_LOT` a distância
  escolhida.
