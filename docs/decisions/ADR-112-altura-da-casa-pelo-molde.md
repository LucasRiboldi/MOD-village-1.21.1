# ADR-112 — A altura da casa da vila gerada vem do molde, em uma conta só

**Estado.** Aceita. Escolha do autor de 2026-12-29 (opção C do jogo da 0.4.347). Entregue na 0.4.351 (Regra 797). Completa a ADR-093 (altura
da casa) e as Regras 650, 731 e 743.

## Problema

A mesma pergunta, "em que altura fica a rua desta casa?", tinha duas respostas no código:

- **No nascimento do mundo** (`VillagePieces`), a conta lia o molde da peça: a entrada mais baixa, com o degrau da porta.
- **No plano de alturas do Zelador** (`GradeAnchors`), a conta media o mundo pronto na frente da porta. O que estivesse ali contava como chão.
  No jogo da 0.4.347, duas casas da taiga foram medidas em cima de uma abóbora, e o terreno em volta subiu um bloco.

A Regra 795 tirou da medida os objetos conhecidos. Objeto novo, terra que escorregou ou bloco do jogador voltariam a enganá-la.

## Medição

Um dia simulado em cinco biomas, comparando as duas contas nas casas da vila gerada (63 casas medidas dos dois jeitos):

| Diferença | Casas | O que era |
|---|---|---|
| nenhuma | 56 | |
| mundo um abaixo | 2 | o caminho nasceu um degrau abaixo da porta, e se anda por ele |
| mundo um acima | 5 | três na nevada e uma na planície, em que a casa traz chão próprio na frente da porta, um bloco acima da rua; e uma na savana, em que uma só coluna da rua nasceu um bloco acima, com o resto em volta na altura do molde |

Em mais três casas a medida não achou entrada, e o molde a deu.

## Decisão

- **Uma classe só faz a conta:** `PieceLevels`, em `fabric.integration`. `VillagePieces` e `GradeAnchors` a usam. O piso da peça também tem um
  lugar só, `GeneratedVillages.floorOf`.
- **O molde manda** na casa da vila gerada. A medida do mundo só vale quando dá exatamente um abaixo do molde, que é um degrau andável.
- **A coluna da frente da porta** continua na altura medida. O chão próprio da casa não é rebaixado; só a faixa em volta da caixa segue a rua.
- **A leitura do molde fica guardada** por vila gerada (`ServerMemory`): a peça pronta não muda de lugar.
- **As construções da colônia** continuam medidas no mundo, com a Regra 795.

## Alternativas recusadas

- **Só aumentar a lista de objetos que não são chão.** A lista nunca acaba.
- **O molde sempre, sem o degrau.** Duas casas da taiga teriam o caminho refeito sem precisar.
- **Uma lista só de "coisa posta no chão".** `SmallPieceGround.isPile` e `DoorFronts.isThing` respondem perguntas diferentes: uma diz o que
  desmontar, a outra diz o que não pisar. Juntá-las mudaria o que é desmontado, e nenhum achado pede isso.

## Consequências

- Se o jogador rebaixar ou levantar a entrada de uma casa da vila gerada, o plano continua na altura do molde.
- A casa sem entrada legível no mundo (porta quebrada) passa a ter altura.
