# ADR-078 — O grafo não encolhe: a entrada só perde a ligação quando some

**Estado:** aceita pelo autor em 2026-12-10 (G1, opções C e B, jogo da 0.4.209). Regra 453. Emenda a ADR-065 (§6 e §7) e
a Regra 388. Estudo: `docs/research/2026-12-10-estudo-do-grafo.md`.

## Contexto

No jogo da 0.4.209 o grafo do deserto caiu de 43 arestas para 11 a cada virada de dia e se refez em seguida; o da taiga
caiu de 44 para 1 no meio do dia. O autor anotou: "grafos já conectados não podem diminuir, só mudar de formato; nós de
entrada só somem se a porta deixar de existir; estruturas sem porta nunca deixam de existir".

A causa (estudo §3): a ligação é guardada pelo par `(entrada, ponto de encontro)`. Quando o centro, um braço ou uma
paralela muda, o ponto de encontro de muitos ramais muda junto; os pares novos esperam a vez do A* (16 por montagem), a
espera fica fora da rede, e o par antigo é apagado. O grafo gravado e usado por lotes, sobra, Zelador, pontas e pastor
sai pela metade.

## Decisão

1. **Uma entrada que existe não perde a ligação por esperar a vez.** Sem vez para o ramal novo, ela fica com o ramal
   guardado dela, se ele ainda passa (traçado, sem coluna fechada). O ramal novo vem quando a vez chegar: o grafo muda de
   forma, não de tamanho.
2. **O grafo só troca inteiro.** A montagem que ainda solta uma entrada que existe e estava ligada, sem falha com motivo,
   não é gravada nem usada; vale o grafo guardado (`VC_ROAD_GRAPH_HELD`).
3. **O que tira uma ligação:** a entrada sumir (a porta deixou de existir, a construção foi demolida) ou a passagem
   fechar de verdade (falha com motivo, ADR-065 §6). A construção sem porta nunca sai do grafo pelos nós dela que não
   são porta: continua obstáculo, como hoje.

## Emenda de 13-12-2026 — ponta na borda (Regra 454)

Se o eixo de um braço falhar, a montagem tenta pontos na mesma altura longitudinal, até dois blocos para os lados. Se o comprimento pedido ultrapassar a caixa da vila, a montagem confere a própria borda durante o recuo. Uma ligação encurtada que ainda alcance a borda pode dar uma ponta de crescimento. Um fim solto no interior continua sujeito à poda.

## Consequências

- O grafo publicado não cai mais pela metade; lotes, sobra e Zelador leem sempre um grafo inteiro.
- A troca pode atrasar 2 ou 3 releituras (30 a 90 s) depois de uma mudança grande: o que a vila vê é o grafo anterior.
- Risco: a falha que não deixa motivo seguraria o grafo para sempre. Por isso só a entrada na fila segura, e a linha
  `VC_ROAD_GRAPH_HELD` diz quantas e qual.
- Aberto (estudo §6): o pisca-pisca de uma aresta no deserto e o braço refeito a cada dia.
