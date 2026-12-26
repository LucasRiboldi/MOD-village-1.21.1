# ADR-104 — Morro: menos chão plano à força, e vila em patamares

**Estado.** Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.332
(`docs/testing/relatorios/jogo-20261226-1257-04332-taiga-neve-auditoria.md`). São três ou quatro versões. A 0.4.333 entrega as Regras 742
a 744. As outras estão em "Próximas partes".

## Problema

1. **O lenhador sem árvore ao alcance procurava de novo a cada tique.** Na taiga ele gastou 138 segundos do servidor em 236.
2. **A porta 1 bloco acima do chão prendia o morador.** O aldeão tem 1,95 de altura e o vão da porta tem 2. Ao pular o degrau, a cabeça bate
   na verga. Um morador foi levado à cama sete noites seguidas.
3. **O fazendeiro voltava à planta a que não chegava.** Três deles desistiram da mesma planta 21 vezes em 12 dias.
4. **No morro, o nivelamento mexe em muito chão para ganhar pouco.**

## Decisão

- **A busca vazia descansa** (Regra 742). O descanso cresce um tique por busca vazia, até 1 segundo. Depois de 40 buscas vazias seguidas,
  que são a área inteira, ele dura 30 segundos. Achar uma árvore zera a conta. Só o que se repete sem resultado espera.
- **A coluna colada à porta fica na altura do piso** (Regra 743), no plano, na limpeza e na medida. Isso emenda a Regra 652, que aceitava
  um bloco abaixo.
- **A planta fora de alcance sai da lista de todos** (Regra 744) na terceira desistência, de qualquer fazendeiro, por um dia. Cada nova
  desistência soma um dia.

## Alternativas recusadas

- **Descanso fixo de 1 segundo desde a primeira busca vazia:** atrasava quem acabou de cortar e replantar.
- **Guardar a planta fora de alcance no save:** o mundo é a fonte da verdade, e a cova pode ter sido aterrada.

## Próximas partes

- **0.4.334:** o nivelamento gasta menos chão na encosta, e o lote que pediria muro é recusado.
- **0.4.335:** a vila em morro nasce em patamares.
