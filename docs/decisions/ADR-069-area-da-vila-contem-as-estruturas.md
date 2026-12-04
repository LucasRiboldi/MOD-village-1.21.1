# ADR-069 — A área da vila contém toda estrutura que nasceu nela

**Estado:** aceita pelo autor em 2026-12-03 (regra "Sim, Regra 413"; opção C). Regra 413. Emenda a ADR-003 (Emenda 6,
o que faz a vila crescer) e a primeira medida da Regra 141. Candidata até o próximo jogo.

## Contexto

O autor pediu: "a área da vila deve incorporar no mínimo todas as estruturas que nasceram na vila, inclusive as do mod",
e lembrou que o sino é o centro (Regra 393), então deveria estar sempre dentro.

No jogo da 0.4.166 de 03-12 (20:55, colônia 1425c560) isso não valeu:

- o sino ficou em 103,106,-427 (`VC_BELL_CENTER`) e a casa grande nasceu em 205,110,-526, a cerca de 140 blocos
  (`VC_BIGHOUSE_SEARCH ... reach=114`);
- `VillageMeasure.measure` procurou a vila gerada no **meio das construções** (a casa grande), não a achou ali e usou o
  tamanho típico em volta dela: `measured at 144x144 [137,-593 -> 280,-450]`. O sino e a vila do jogo ficaram fora até
  as ruas fazerem a caixa crescer.

A mina e a casa do lenhador já cabiam: a casa do mineiro colada no arco (Regra 412) e a do lenhador (Regra 411) são
construções registradas, e a reivindicação de cada uma (Regra 56) faz a caixa crescer. O pátio da mina, porém, só cabia
por causa da casa: sem ela, a boca a 1 bloco da borda deixava 5 blocos do pátio fora.

## Decisão do autor (opção C)

1. **A primeira medida parte do sino.** Com o centro ancorado no sino, a vila gerada é procurada no sino e no meio das
   construções, e a caixa soma as duas, as construções da colônia com a folga de cada uma e o próprio sino. Sem vila
   gerada, o tamanho típico fica em volta do sino. A colônia sem sino ancorado (save antigo) segue medindo pelo meio
   das construções.
2. **O arco e o pátio da mina fazem a vila crescer**, sem folga: o quadrado do pátio (raio 6 em volta do meio do vão,
   Regra 293) e cada peça do arco. O túnel continua sem fazer crescer. A caixa cresce a cada passagem pela boca
   (`MineFurnishing.furnishAndLight`), o que vale para a mina da fundação, a reaberta e a trocada.
3. **A conferência `VC_AREA`** no fim de cada fundação: `VC_AREA colony=<id> box=<caixa> outside=<n> items=[...]
   rule=413`, em INFO quando tudo cabe e em WARN com a lista do que ficou fora (sino, construção, arco e pátio da mina,
   vila gerada que alcança o sino). A conferência olha as colunas; a altura da caixa é a janela das camas.

## Consequências

- `VillageArea` (integração) tem a área da mina, o crescimento por ela e a conferência; `VillageGrowth.byStructure`
  (core) faz a caixa crescer pela área de uma estrutura, sem folga.
- Com a casa grande longe do sino, a caixa da primeira medida fica bem maior (no jogo de 03-12, de x=31 a ~240 em vez
  de 137 a 280). A boca da mina e a casa do lenhador passam a ser procuradas nas bordas dessa caixa.
- A casa grande nascer a 140 blocos do sino (alcance 114 da busca) é outro assunto, anotado no `TODO.md`.
