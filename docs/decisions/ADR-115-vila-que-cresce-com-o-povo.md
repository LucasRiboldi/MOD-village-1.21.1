# ADR-115 — A vila cresce no ritmo das camas e do povo

**Estado.** Aceita. Opção B do autor de 2026-12-31, nos jogos da 0.4.355 no deserto e na taiga. Entregue na 0.4.358 (Regras 831 a 838). Emenda a
ADR-097, no ponto da cama do filho, e a ADR-096, na divisão dos níveis entre os mineiros.

## Problema

Nos dois jogos nasceram de 3,2 a 3,5 aldeões por dia, e a vila fez de 1,4 a 2,7 camas por dia. No fim havia 90 camas para cada 100 moradores e
metade do povo sem ofício. Currais e plantações seguiam o número de obras, e não o de moradores. Na mina, os quatro Mineiros do deserto cavaram o
mesmo andar. O armazém guardava botão, vidro e muda no mesmo baú. As galinhas soltas da taiga sumiram, e o mod não registrava quem as matou.

## Decisão

1. **Filho só com cama sobrando para todos, crianças incluídas, e no máximo dois por dia** (Regra 832). A resposta sai no mesmo ponto da ADR-097, a
   busca de cama do namoro: sem cama, o jogo já não faz o filho. A cama que o jogo reservou é devolvida, e o casal espera cinco minutos: o
   namoro do jogo gasta a comida dos dois mesmo sem filho. Não há mixin
   novo, e nada é cancelado (ADR-004).
2. **Um curral grande e uma plantação grande para cada 20 moradores** (Regra 833), no lugar de um curral a cada 20 obras e uma plantação a cada 10.
3. **Um tipo de item por baú do armazém** (Regra 834). O baú é do tipo que ocupa mais espaços nele. O item fora do tipo vai para o baú certo; sem
   baú do tipo, ocupa um vazio; sem vazio, fica onde está.
4. **O armazém pequeno tem telhado de duas águas** (Regra 835), de escada, sem sair do lote de 6 por 7. No deserto ele ganha uma mureta, como as
   casas de lá.
5. **Cada ajudante da mina cava um andar só dele** (Regra 837). Um Mineiro continua só na escadaria (Regra 692).
6. **O golem da vila ataca raposa, lobo e urso** (Regra 831), e a morte do rebanho solto diz quem matou (Regra 836). O alvo é dado de fora: os
   objetivos do golem do jogo não mudam.
7. **Uma ronda ao mato por semana sai mesmo com a roça cheia** (Regra 838).

## Alternativas recusadas

- **Segurar a idade de procriar de todos na reunião da vila.** A reunião é a cada 30 segundos e o namoro acontece todo de uma vez no fim do expediente:
  cinco ou seis casais teriam filho entre duas reuniões.
- **Mineiro com andar fixo.** Com menos Mineiros do que andares, um andar com minério ficaria sem ninguém. O andar é de quem está nele, e o próximo
  Mineiro escolhe outro.
- **Dar ao golem um objetivo novo.** Pede mexer em `targetSelector`, que é do jogo. `setTarget` basta, e o combate é o do jogo.

## Consequências

- A vila cresce mais devagar no começo e não acumula gente sem cama. O rodízio de obras continua fazendo casa até ter seis camas a mais do que
  adultos, e por isso a regra do nascimento não trava a vila.
- O curral adicional continua a mais de 100 blocos dos outros e a até 10 de uma casa (Regra 374). Vila pequena em área pode não ter esse lote.
- A raposa e o lobo que passam perto da vila morrem. O domado, o com nome, o na corda, o montado e o filhote ficam em paz.
