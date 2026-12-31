# ADR-097 — A cama do filho na vila inteira

**Estado:** decisão do autor em 2026-12-25, opção C da auditoria do segundo jogo da 0.4.312. Regra 696. Aplica a ADR-004
e completa a Regra 464. Emendada pela ADR-115: o filho só nasce com cama sobrando para todos, e no máximo dois por dia.

## Evidência

- A vila da savana foi de 17 para 20 moradores entre os dias 8 e 35, com comida sobrando no baú
  ([auditoria](../testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md)).
- No fim, o save tinha quatro camas livres na vila, todas a cerca de 70 blocos do centro, onde os casais se encontram.
- No código do Minecraft 1.21.1, `VillagerBreedTask.getReachableHome` procura a cama do filho com raio 48 a partir da mãe.
  Sem cama, o casal solta as partículas de raiva e gasta a tentativa.
- As casas que a colônia constrói ficam na borda da vila, cada vez mais longe do sino.

## Decisão

1. **Um mixin novo**, `VillagerBreedTaskMixin`, muda o retorno de `getReachableHome`, e só quando a busca do jogo não achou
   cama. Nada é cancelado. O nascimento, a idade, a comida e a devolução da cama seguem no código do jogo.
2. **A decisão mora em `ChildBeds`**, que o mixin alcança pela ponte `ChildBedSearch` (ADR-004 §4, Regra 3). Vale a cama
   livre da vila mais perto da mãe, a até 150 blocos.
3. **Só cama a que se chega a pé.** A medida é a mesma da troca de camas (`ReachMap`), guardada por 2 minutos para cada
   vila, porque o casal tenta de novo a cada poucos segundos.
4. **A cama sai reservada**, como a busca do jogo a reserva. Dois casais não ficam com a mesma.
5. **Fora da regra:** quem não é da colônia e as camas do bunker.

## Recusado

- **Levar o casal para perto da cama livre.** Muda a rotina de dois moradores para resolver uma conta de distância.
- **Aumentar o raio do jogo para todos.** Mudaria também a vila que não é colônia.
- **Construir casas mais perto do sino.** O lote perto já é o preferido; a vila cresce para fora quando ele acaba.

## Consequências

- O filho nasce perto dos pais e anda até a cama dele à noite. A Regra 74 o aproxima do trabalho depois.
- Mais moradores pedem mais comida e mais casas. O limite continua sendo o número de camas.
- Falta ver em jogo: a linha `VC_CHILD_BED` e o número de moradores acompanhando o de camas.
