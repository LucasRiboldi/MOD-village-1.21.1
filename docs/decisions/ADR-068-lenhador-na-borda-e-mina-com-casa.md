# ADR-068 — A casa do lenhador na borda da vila e a mina nascendo com a casa do mineiro

**Estado:** aceita pelo autor em 2026-12-03 (jogo da 0.4.165; escolhas "1" com regra própria e "2b"; números aprovados
no mesmo dia). Regras 411 e 412. Troca o lote "dentro da caixa" da Regra 409 (ADR-067). Candidata até o próximo jogo.

## Contexto

No jogo de 03-12 na 0.4.165 (mundo novo, duas vilas de planície), a casa do lenhador da Regra 409 não nasceu em
nenhuma das duas. O diário dos lotes da Regra 407 mostrou a causa:

- vila f0f9a449: 1.421 lotes testados a partir de um só ponto, 8 blocos para dentro da borda norte, num raio de 24
  blocos; todos recusados — água (661), escada de casa da vila (592), peça da vila (107), chão protegido (30);
- vila 6493f64e: 7 lotes aceitos a 5–10 blocos **fora** da borda oeste, todos descartados pelo filtro "inteiro dentro
  da caixa".

O autor também pediu que o arco da mina e a casa do mineiro nasçam juntos, no mesmo nível, colados. No mesmo jogo, a
casa do mineiro ficou 3 blocos abaixo e a ~10 blocos da boca (f0f9a449) e 7 abaixo e a ~12 (6493f64e): ela é posta no
lote que `MineHomeSiteSearch` acha em 24 blocos de raio, onde o chão servir.

## Decisão do autor

1. **A casa do lenhador na borda** (Regra 411). "Só procurar das extremidades da vila para fora, pode encostar na
   borda e pode ir para fora também, se não tiver lugar na borda ou até 10 blocos para fora ao redor da vila, começa
   testando mais espaços para dentro da vila, mas nunca no centro ou perto das estruturas da vila existentes."
   Números aprovados:
   - faixa da borda: da beira da caixa até **10 blocos** para fora, em anéis de 2 em 2 blocos, cada anel a começar
     pelo meio do lado mais longe da boca da mina;
   - sem lote na faixa, para dentro em anéis de 3 em 3 blocos, até **a metade do caminho para o centro** (um quarto
     do lado mais curto da caixa);
   - nunca no retângulo do centro (metade do caminho até a borda de cada lado);
   - no mínimo **4 blocos** de qualquer peça da vila (casa, rua, poço), pela caixa das peças de `StructureStart`.
2. **Arco e casa do mineiro num molde só** (Regra 412, opção 2B). Um molde `mine_camp` por estilo de vila, montado por
   script a partir de `mine_arch.nbt` e de `miner_house.nbt`: a casa grudada no lado direito do arco (o oposto ao baú),
   com o piso no nível do chão do arco e a porta virada para quem chega; o chão debaixo da casa é cortado ou aterrado
   até esse nível. A boca só nasce onde o conjunto cabe. As peças do arco continuam nas mesmas posições em relação à
   boca, reconhecidas como hoje e com a madeira da vila (Regra 262). Sem lugar para o conjunto na fundação, a casa
   volta a ser obra, como antes.

## Consequências

- `EdgeLotSearch` (integração) faz a busca da borda; `LumberjackHomeFoundation` parte do meio do lado mais longe da
  mina, na própria borda. A busca inteira tem teto de 20.000 colunas e escreve `VC_EDGE_LOT`.
- A casa do lenhador pode ficar fora da caixa da vila. O bosque continua em volta dela (Regra 409).
- Colunas em chunk descarregado são puladas (`LotGround.groundInColumn`), sem forçar carregamento.
- `MineCamp` (integração) dá a caixa da casa, confere se ela cabe e a põe recortando o molde `mine_camp` (`StructurePlacementData.setBoundingBox`); `MineEdge.inside` e `MineOpening.open` recebem a exigência da fundação. O caracol da escada vira para o lado do baú, e a casa fica a 2 colunas da primeira pista; o pátio da mina (Regra 293) é posto antes da casa e não derruba bloco da colônia.
- "Lado direito" na proposta de 03-12 era do desenho visto de cima; para quem entra na mina, a casa fica à esquerda, oposta ao baú, como no desenho aprovado.

## Emenda de 2026-12-04 — segunda mina e moradia na divisa

Ao alcançar 26 construções concluídas, a vila pode pôr na fila de obra um segundo conjunto de arco e casa de mineiro feito com o molde `mine_camp`. A regra também vale para vilas de saves anteriores. A busca usa uma entrada alcançável na divisa, fora dos lotes ocupados. Se o terreno não comportar a fundação ou fechar a passagem, o lote é recusado e a fila pode tentar outro.

A fileira completa de piso sob o arco, inclusive sob o vão, fica sólida. A segunda mina abre depois de o conjunto ficar pronto. A cama do canteiro é reservada ao mineiro que trabalha nessa entrada. Essa frente conserva as próprias escadas, braços de escavação e boca de superfície (Regra 419).

## Emenda de 2026-12-05 — canteiro da casa e frente da porta

A casa pronta da fundação usa a mesma preparação de canteiro de uma obra comum (Regra 22). Depois de aplainar e limpar o
terreno, o molde só é posto com o espaço acima do piso livre. O lote do primeiro e do segundo arco exige um bloco de
apoio seco no nível do piso e dois blocos livres diante da porta. Para obter essa passagem, a terraplanagem comum
pode cortar até um bloco de solo natural que esteja à frente (Regras 412 e 419).
