# ADR-098 — O primeiro nível da mina abre inteiro

**Estado.** Opção C escolhida pelo autor em 2026-12-25, sobre a auditoria do jogo da 0.4.318
(`docs/testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md`), nota 8. Entregue na 0.4.319. Emenda a ADR-096 (mina ao fundo
primeiro), a ADR-079 (mina circular) e a ADR-077 (bunker). Emendada pela ADR-103: o salão principal de todo nível abre no caminho.

## Problema

No deserto, a escada passou direto pelo primeiro nível com salões, em y 46, e o bunker nasceu em y -2. Duas causas:

1. A ADR-096 abria um nível só quando ele era de bunker, e só o salão principal.
2. A vez do bunker (1º, 4º, 7º nível) contava o patamar sem salões da Regra 465. O primeiro nível com salões era o segundo da conta.

## Decisão

- **O primeiro nível com salões abre os quatro salões, e o bunker nasce no principal, antes de a escada seguir (Regra 702).** O mineiro
  ganha lugar para dormir e trabalho perto da superfície desde o começo.
- **Dali em diante vale a ADR-096:** a escada vai direto ao fundo, e só o salão principal dos níveis de bunker abre no caminho.
- **O patamar sem salões não conta** na vez do bunker.

## Limites

- A mina chega ao fundo mais tarde: antes dela vêm quatro salões.
- Na mina de um mundo já começado, os níveis já passados ficam como estão.
- Se o chunk da parede do bunker não estiver carregado, ele nasce quando estiver, como antes.

## Alternativas recusadas

- **Abrir inteiros todos os níveis de bunker:** a descida voltaria a demorar, que é o defeito da ADR-096. A pergunta foi feita ao autor.
- **Só corrigir a conta do bunker:** o primeiro nível teria a sala, sem os salões que a nota pediu.
