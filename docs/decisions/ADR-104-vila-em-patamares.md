# ADR-104 — Morro: menos chão plano à força, e vila em patamares

**Estado.** Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.332
(`docs/testing/relatorios/jogo-20261226-1257-04332-taiga-neve-auditoria.md`). São três ou quatro versões. A 0.4.333 entrega as Regras 742
a 744, e a 0.4.334, as Regras 745 e 746. A última está em "Próximas partes".

## Problema

1. **O lenhador sem árvore ao alcance procurava de novo a cada tique.** Na taiga ele gastou 138 segundos do servidor em 236.
2. **A porta 1 bloco acima do chão prendia o morador.** O aldeão tem 1,95 de altura e o vão da porta tem 2. Ao pular o degrau, a cabeça bate
   na verga. Um morador foi levado à cama sete noites seguidas.
3. **O fazendeiro voltava à planta a que não chegava.** Três deles desistiram da mesma planta 21 vezes em 12 dias.
4. **No morro, o nivelamento cria degrau.** A cada leitura o plano abria alguns degraus de 2 ou mais onde o chão não tinha nenhum. Na leitura
   seguinte eles já eram relevo, e ninguém os desfazia. Dos 600 degraus novos da neve, 490 eram pedidos pelo próprio plano; na taiga, 137 de
   165.
5. **O lote na encosta pedia muro.** A Regra 590 só olha a coluna colada na casa. Mais longe, o morro ficava alto demais para a escada.

## Decisão

- **A busca vazia descansa** (Regra 742). O descanso cresce um tique por busca vazia, até 1 segundo. Depois de 40 buscas vazias seguidas,
  que são a área inteira, ele dura 30 segundos. Achar uma árvore zera a conta. Só o que se repete sem resultado espera.
- **A coluna colada à porta fica na altura do piso** (Regra 743), no plano, na limpeza e na medida. Isso emenda a Regra 652, que aceitava
  um bloco abaixo.
- **A planta fora de alcance sai da lista de todos** (Regra 744) na terceira desistência, de qualquer fazendeiro, por um dia. Cada nova
  desistência soma um dia.
- **O plano não abre degrau novo** (Regra 745, `GradeNewSteps`), no último passo da conta. De cada par de colunas com degrau novo, uma volta
  na direção do chão de hoje, bloco a bloco. O trecho só vale se sobrar menos degrau do que antes, e por isso o muro entre duas casas sem
  espaço (Regra 687) continua. As 3 colunas coladas na construção não mudam. O chão plano de 8 blocos (Regras 708 e 727) encolhe só ali.
- **O lote que pediria muro é recusado** (Regra 746): em mais de um quarto do chão, de 13 a 16 blocos do lote, a escada de um bloco por
  coluna não chega à altura do terreno.
- **O degrau se mede nas quatro direções em que se anda.** Com a diagonal, uma ladeira de 1 em 1 contava como degrau de 2, e a auditoria
  dizia que a taiga tinha piorado quando tinha melhorado.

Nos 12 retratos do chão dos dois jogos, os degraus que cada plano abria caíram de 117 para 3, no pior dia da neve, e de 25 para 4, no pior
da taiga. O total de degraus ficou menor em todos, com até 19% menos blocos mexidos. A conta leva de 1 a 3 ms.

## Alternativas recusadas

- **Descanso fixo de 1 segundo desde a primeira busca vazia:** atrasava quem acabou de cortar e replantar.
- **Encolher só o pátio, sem olhar os degraus:** nos mesmos retratos, cortava blocos mexidos e quase nenhum degrau.
- **Voltar toda coluna de degrau novo ao chão de hoje, sem conferir:** partia em dois o muro da Regra 687.
- **Guardar a planta fora de alcance no save:** o mundo é a fonte da verdade, e a cova pode ter sido aterrada.

## Próximas partes

- **0.4.335:** a vila em morro nasce em patamares.
