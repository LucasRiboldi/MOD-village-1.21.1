# ADR-093 — O chão pronto fica, e a porta é medida no mundo

**Estado.** Opção B escolhida pelo autor em 2026-12-24, sobre a auditoria do jogo da 0.4.304
(`docs/testing/relatorios/jogo-20261224-1617-04304-auditoria.md`), notas 5 e 6. Entregue na 0.4.306. Completa a ADR-063 (plano de
alturas) e a ADR-090 (crônica do terreno).

## Problema

O Zelador levou 223 das 5.925 colunas niveladas para cima e para baixo. O diário de blocos mostra duas causas.

1. **A altura da casa seguia o chão de hoje.** A altura de uma estrutura saía do bloco que está na frente da porta dela. O autor
   cavou um bloco na frente do armazém (752, 65, 387). Na leitura seguinte o armazém "desceu" para 64, e o Zelador baixou mais
   de 30 colunas em volta. Dias depois o autor refez a frente, o armazém "subiu" para 65, e as mesmas colunas subiram.
2. **Obra nova apagava o que estava pronto.** Qualquer mudança de papel a até 12 blocos refazia o alvo do chão livre a partir
   da altura de hoje. A média tinha mudado com o próprio nivelamento, e o alvo novo saía diferente do que acabou de ser feito.

As duas contas de "porta sem caminho" também discordavam: o plano acusou duas portas o jogo inteiro, e a crônica, nenhuma.
As duas portas estavam abertas. Numa (770, 372) o plano leu o beiral do telhado como chão. Na outra (744, 374) um sino tapava a
saída reta, e a leitura escolheu o lado de dentro da casa. A crônica, por sua vez, pulava a porta com os dois lados dentro
da caixa da casa, e não a contava.

## Decisão

- **A altura de cada estrutura com porta é decidida uma vez**, quando ela fica pronta, e guardada em memória. O bloco que o
  jogador põe ou tira na frente da porta muda só aquela coluna.
- **A frente de porta fica no máximo 1 bloco abaixo da soleira**, contados os degraus da casa. Mais fundo que isso ela sobe.
- **A coluna que já chegou ao alvo fica nele** enquanto o papel dela não muda. Obra nova ajusta o chão em volta dela, e só a
  rampa que a obra nova exige mexe na coluna pronta.
- **Uma lista só de portas.** O plano acha as entradas e o caminho de cada uma; a crônica usa a mesma lista e a confere no chão
  medido. O chão debaixo de beiral conta como chão.
- **A fila do Zelador começa pelo que barra a passagem:** porta sem caminho, frente funda demais e degrau de 2 ou mais na linha
  do grafo. Depois vem a ordem de sempre.

## Limites

- A memória vive só com o mundo aberto, como a da Regra 588. Ao reabrir, a primeira leitura decide de novo.
- A crônica continua opcional e só grava. O Zelador usa a leitura do plano, que é feita uma vez por dia e a cada obra.
- A porta com o chão mais de 2 blocos abaixo do piso dela não conta como térrea (Regra 335), e o chão não sobe até ela.
- O chão que o jogador já deixou passável continua dele (Regra 603).

## Alternativas recusadas

- Tirar a altura só do molde da casa: há moldes com e sem degrau, e as casas de outros pacotes não dizem onde fica a rua.
- Travar para sempre toda coluna nivelada: a obra nova ficaria num degrau que ninguém corrige.
- O Zelador ler os quadros da crônica em disco: gasta leitura de arquivo para saber o que o plano já lê do mundo.
