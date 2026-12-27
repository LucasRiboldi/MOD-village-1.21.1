# ADR-104 — Morro: menos chão plano à força, e vila em patamares

**Estado.** Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.332
(`docs/testing/relatorios/jogo-20261226-1257-04332-taiga-neve-auditoria.md`). São três ou quatro versões. A 0.4.333 entrega as Regras 742
a 744, a 0.4.334, as Regras 745 e 746, e a 0.4.335, a Regra 747.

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

## Patamares na criação do mundo (0.4.335, Regra 747)

A vila em morro nascia com cada casa na altura do pedaço de chão embaixo dela. Duas casas vizinhas ficavam 1, 2 ou 3 blocos fora de altura,
e o nivelamento passava os dias tentando ligar uma à outra.

- **Faixas de 4 em 4 blocos** (`VillageTerraces`). Antes de assentar as peças, o chão da vila é arredondado para a faixa mais perto. Quem
  decide a faixa é a média do terreno em volta, e um calombo não vira patamar. As faixas começam na altura em que já há mais chão pronto.
- **A casa assenta no patamar dela.** Se as vizinhas não deixam, vale o outro patamar a até 4 blocos do pedido. Sem nenhum, a altura mais
  perto do pedido.
- **Entre duas faixas, o próprio chão desce de 1 em 1.** Não há bloco de escada: o autor pediu, em 21-10, movimentação natural e sem escada
  fixa. As ruas seguem o chão, como já seguiam.
- **Limites:** nenhuma coluna anda mais de 4 blocos por causa da faixa, e a margem da água fica natural. O chão seco e a casa sobre ele não
  descem abaixo da água do mar. A vila com menos de 4 blocos de desnível nasce como antes.
- **Os lotes novos não mudaram.** O piso do lote já é o da rua (Regra 459), e a rua agora fica no patamar.

Medida em 36 morros sorteados para cada uma das duas vilas do jogo, com ladeira de até 1 bloco a cada 2: as casas vizinhas na mesma altura
passaram de 13 a 51% para 24 a 100%. O preço: até 26% mais terra mexida na criação, e os degraus de 2 ou mais blocos, por vila, foram de 16
para 17,5 em média.

As duas vilas do jogo da 0.4.332 foram geradas de novo no servidor de teste, com a mesma semente. Na neve, as alturas de porta caíram de 8
para 5, e os pares de casas vizinhas na mesma altura passaram de 3 em 7 para 6 em 7. Na taiga, quase plana, o chão plano perto das casas
passou de 62% para 76%, e as vizinhas ficaram como estavam (12 em 12 antes, 12 em 13 agora). Nas mesmas colunas da neve, os degraus de 2 ou
mais foram de 443 para 425. Os patamares igualam as casas; quem segura o barranco são as Regras 742 a 746.

## Alternativas recusadas

- **Prender a casa ao patamar permitido mais perto, sem limite:** numa fila de casas coladas, todas desciam para o patamar da primeira, e o
  alto do morro era cortado em 20 blocos.
- **Arredondar só o chão, sem prender a casa:** ela continuava caindo no meio da rampa. As vizinhas na mesma altura iam só de 13 para 19%.
- **Bloco de escada entre as faixas:** contraria o pedido de 21-10.

- **Descanso fixo de 1 segundo desde a primeira busca vazia:** atrasava quem acabou de cortar e replantar.
- **Encolher só o pátio, sem olhar os degraus:** nos mesmos retratos, cortava blocos mexidos e quase nenhum degrau.
- **Voltar toda coluna de degrau novo ao chão de hoje, sem conferir:** partia em dois o muro da Regra 687.
- **Guardar a planta fora de alcance no save:** o mundo é a fonte da verdade, e a cova pode ter sido aterrada.
