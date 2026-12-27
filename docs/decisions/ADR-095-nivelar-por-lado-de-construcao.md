# ADR-095 — Nivelar por lado de construção

**Estado.** Opção B escolhida pelo autor em 2026-12-25, sobre a auditoria do jogo da 0.4.312
(`docs/testing/relatorios/jogo-20261225-1057-04312-auditoria.md`), notas 5 a 10 e 13. Entregue na 0.4.313 (o plano) e na 0.4.314
(o registro). Emenda a ADR-063 (plano de alturas) e a ADR-091 (setores).

## Problema

1. **O plano trabalhava onde ninguém mora.** 86% das colunas pendentes ficavam a 17 blocos ou mais de qualquer construção.
2. **O plano cavava o chão colado nas casas.** Quando duas construções ficavam mais longe em altura que em passos, a faixa em
   volta das duas ia para o meio (Regra 587). Sete casas perderam chão na altura da base.
3. **Terminar o plano deixaria os lados piores.** Dos 160 lados de construção, 58 tinham paredão no fim do jogo, e 67 teriam se
   todo o plano fosse cumprido.
4. **O plano e a limpeza da porta discordavam** da segunda coluna de fora da porta: um subia, a outra tirava.
5. **O mesmo lugar era refeito.** O plano era lido todo dia, e a zona de trabalho era um quadrado do mundo, sem relação com as casas.

## Decisão

O plano de sempre (ADR-063) continua a propor a altura de cada coluna. Um passo final (`GradeSides`) decide o que vale.

- **Até onde (Regra 685):** só a até 16 blocos de uma construção. Mais longe, só a rua do grafo ainda perde degrau, um bloco por
  coluna. O corte e o aterro terminam rentes ao chão de fora.
- **A base inteira (Regra 686):** a faixa colada na construção fica na altura da entrada dela, nos quatro lados, e nenhuma vizinha a
  muda. A partir dela o chão sobe ou desce no máximo um bloco por coluna, na largura inteira do lado. A rua que encosta na casa fica a
  no máximo um bloco da base, para continuar lisa.
- **Quando a escada não cabe (Regra 687):** as duas bases ficam inteiras, cada uma desce ou sobe em degraus até o meio do vão, e a
  diferença que sobra vira um muro ali. O paredão do terreno que 16 blocos de escada não vencem fica como é.
- **A frente da porta (Regra 688):** as duas primeiras colunas de fora de cada porta térrea nunca passam da soleira, no plano como na
  limpeza.

Na segunda parte, o trabalho segue os mesmos lados.

- **Um trabalhador por lado (Regra 689):** `GradeSideJobs` guarda na memória do servidor quem está em cada lado. Ele fica até acabar, e
  o lado de quem para de render fica livre depois de 2.400 tiques.
- **Descanso de três dias (Regra 690):** `LevelledSides` guarda o dia em que cada lado ficou pronto, e `LevelledSidesSavedData` o grava
  num arquivo próprio do mundo. O lado que descansa nem entra na fila do dia.
- **Reabrir e mostrar (Regra 691):** a construção que nasce, muda ou termina reabre os lados a até 16 blocos dela. A mesma mensagem que
  leva o grafo das ruas ao cliente leva os quadrados coloridos.

A chave de um lado é o retângulo da construção, a altura da entrada e a face. Se um deles muda, o lado é outro e é avaliado de novo.

## Limites

- Onde duas construções estão a uma coluna uma da outra, a coluna é das duas e fica na altura da mais baixa.
- O chão do jogador, a boca da mina e o que o nivelamento não pode mexer continuam como antes, e podem deixar um degrau ao lado.
- O muro no meio do vão não é construído: é o degrau que o próprio chão faz.
- Um estrago no chão de um lado pronto espera até três dias, menos na frente de porta e na rua.
- O arquivo dos lados pode ser perdido sem estragar nada: eles são só avaliados de novo.

## Alternativas recusadas

- **Só limitar a 16 blocos e proteger a faixa (opção A):** o quadrado de trabalho e a repetição ficariam.
- **Escrever um plano novo no lugar da ADR-063:** jogaria fora o alisamento, os patamares e as proteções que já funcionam em jogo.

## Emenda de 2026-12-25 — o chão reto em volta da casa (Regra 708)

O autor escolheu a opção C da auditoria do jogo da 0.4.318
(`docs/testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md`). Pelo terceiro jogo seguido ele tirou à mão os degraus perto das casas: 2.035 colunas, 87% delas com um
bloco só. O plano fazia o degrau começar na quarta coluna.

> Emenda de 2026-12-26 (ADR-102, Regra 727): na encosta a faixa também é de 8 blocos e só encolhe o que a escada precisa para caber.

A faixa plana de cada lado passa de 3 para 8 blocos, na altura da entrada. Na encosta ela encolhe um bloco para cada bloco de desnível
acima de 3, até o mínimo de 3, para não abrir um barranco. A escada de um bloco por coluna começa onde a faixa acaba.

**O que custa.** Medido nos quadros do jogo da 0.4.318, os degraus a 4 a 8 blocos das bases caem de 2.797 para 1.460 colunas, e o
trabalho do plano sobe de cerca de 1.160 para 4.900 blocos. A vila moveu de 1.500 a 2.700 por dia naquele jogo, ou seja, de 2 a 4 dias.
A leitura seguinte do plano mexe em 5 colunas, e antes mexia em 17: a faixa não anda sozinha.

**Alternativa recusada:** plano só onde já é quase plano. Na encosta o autor tira os mesmos degraus.

## Emenda de 2026-12-25 — o chão mantido segura o terreno ao lado (Regra 709)

No jogo da 0.4.318 (`docs/testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md`), 317 das 742 colunas pendentes formavam uma vala única, de até 15 blocos, atrás do
chão que o autor nivelou à mão ao lado de uma casa. O plano não mexe no chão do jogador, e por isso a faixa da casa parava nele. O
terreno de trás ficava solto da casa e era cortado em degraus a partir do vale do rio. Quem nivela descia ao vale por causa desses pedidos.

A coluna em que se anda e que o plano não mexe passa a ser ponto de partida dos degraus de 1, como já eram a construção e o chão de fora.

**Medida refeita.** Os números da emenda da Regra 708 foram contados sem tirar do plano o chão do jogador. Com ele fora, como no jogo,
no terreno do começo e do fim da sessão:

| | 0.4.318 | 0.4.321 | 0.4.322 |
|---|---|---|---|
| Blocos a mover | 3.609 / 3.656 | 7.555 / 8.029 | 4.305 / 4.351 |
| Paredes novas ao lado do chão mantido | 147 / 190 | 321 / 419 | 25 / 26 |
| Colunas com degrau a 4 a 8 blocos das casas | 2.710 / 2.850 | 1.329 / 1.250 | 1.580 / 1.624 |

A 0.4.321 sozinha aumentava a vala. As duas regras valem juntas.
