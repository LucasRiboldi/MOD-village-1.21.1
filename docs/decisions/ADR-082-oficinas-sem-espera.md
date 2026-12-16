# ADR-082 — Oficinas sem espera

**Estado:** decisão do autor em 2026-12-15, opção C do P4 ("c completo, de todos itens pedidos e profissoes").
Regras 483 a 487. Emenda as Regras 191, 192 e 232 e a DEC-103a.

## Evidência

Jogo da 0.4.243 em 15-12 (`villagecolony-actions-20261215-002405.jsonl`, colônia `57d46a2f`), com o mesmo padrão nos
quatro jogos anteriores, desde 11-12:

- Carpinteiro, pedreiro e fundidor esperaram uma mediana de 517 a 597 tiques entre receber e começar o pedido. A peça
  leva 20. Dos 358 pedidos, 322 começaram no mesmo tique do ciclo. A entrega entre ciclos (`IdleHands`) despachava
  todos os ofícios, menos a oficina. Os outros ofícios começam em até 80 tiques.
- O vaso de flor sem tijolo falhou 52 vezes e o alto-forno sem ferro, 32.
- Só uma ordem de estoque por oficina ficava aberta, e a seguinte nascia no ciclo.
- Terminada a peça da obra, o carpinteiro serrava em tábua as toras restantes. Um único pedido gastou 129.
- A peça entregue à obra contava como pedido sem resultado e levava o pedido da obra à espera da Regra 191.

## Decisão

1. **Começar na hora (Regra 483).** `ColonyCycleRunner.runOngoingWork` abre também o trabalho da oficina. A bancada
   achada vale por 600 tiques, porque os pedidos se encadeiam.
2. **Pedido sem material espera na fila (Regra 484).** Nova trava `CRAFT_INPUT`, par da `SMELT_INPUT`. Em todo ofício,
   menos na obra, o pedido travado deixa passar o de trás. A trava da obra prepara a fundação e continua consultada só
   no primeiro da fila. A ordem de estoque não gasta o material que outro pedido ou a obra espera.
3. **Um pedido por artesão (Regra 485).** Vale para o estoque e para a peça de obra.
4. **A tora não é gasta à toa (Regra 486).** Só o pedido de tábua serra tora, até a quantidade pedida.
5. **Demanda é o que está livre na fila (Regra 487).** O pedido com o colega não conta. Havendo só pedido sem material,
   o estado é bloqueado e continua na Regra 51. O "sem demanda" não serve para esconder falta de insumo.

## Consequências

- Parte do tempo parado pode virar "sem demanda" quando o estoque enche. Só o próximo jogo mede quanto.
- As porcentagens da Regra 51 de carpinteiro, pedreiro, fundidor, pastor e Zelador não se comparam diretamente com as de
  versões anteriores, porque a medição mudou.
- O estoque de peças enche mais depressa e ocupa baú mais cedo. Conferir no jogo o espaço dos baús e o ferro.
