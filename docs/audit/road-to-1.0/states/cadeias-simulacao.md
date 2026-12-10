# Cadeias produtivas: a vila consegue os materiais sozinha?

**Fase 7 (🅲).** Commit `5c807933`. Simulação estática: o jogo não foi rodado.

## Método

```bash
python -I scripts/audit/chain_sim.py - 5 fisico     # planejador: só fonte física e receita
python -I scripts/audit/chain_sim.py - 5 aparecer   # também os itens que um mecanismo específico faz aparecer
python -I scripts/audit/chain_sim.py - 2 fisico     # sensibilidade: profundidade de execução (ColonySupply.RECIPE_DEPTH)
```

Entradas:

1. **De onde vem cada item cru**, por ofício e por bioma: `machine-readable/chain-sources.json`. São 104 fontes diretas
   e 27 mecanismos de "aparecer", extraídos do código por leitura. O detalhe está em
   [cadeias-fontes.md](cadeias-fontes.md).
2. **O que cada ofício pode fabricar.** O carpinteiro faz o padrão e o pedreiro faz pedra (incluindo o cortador).
   O fundidor funde, em qualquer receita de fundição, sem fornalha e sem combustível, e também fabrica vidro e metal na
   bancada. O pastor faz lã e corante; o fazendeiro, papel e pão. Entram ainda o britador do pedreiro
   (pedregulho → cascalho → areia) e o descasque de tora.
3. **Receitas e tags do Minecraft 1.21.1**, lidas do jar `minecraft-merged` do Loom (1.249 receitas). Entram também as
   receitas do próprio mod.
4. **As 34 estruturas `.nbt`** do mod. A troca de madeira e pedra do `BiomeBlockSwap` é aplicada às estruturas
   genéricas.

Saída: `machine-readable/chain-simulation-<modo>-depth<N>.json`, com cada estrutura, o bloco que falta, a quantidade e
o mecanismo específico que o faz aparecer.

**A rede genérica.** Sete mecanismos fazem aparecer **qualquer** item: `BiomeConstructionSupply.stockForConstruction`,
`stockIfUnobtainable`, `stockFor`, `stockAfterEmptySearches`, `BuildClosing.finishBySurging`, `UnreachablePieces.surge`
e `ModBenchBonus.grantExtra`. Com eles, toda obra termina. A pergunta que importa é **o que só termina por causa dela**.
O relatório separa essa rede dos mecanismos específicos.

## Resultado principal (profundidade 5, só rota física)

| Bioma | Itens que a vila consegue | Estruturas | Feitas só com rota física | Precisam de um "aparecer" específico | Precisam da rede genérica |
|---|---:|---:|---:|---:|---:|
| planície | 425 | 34 | 23 | 2 | **9** |
| deserto | 291 | 34 | 22 | 1 | **11** |
| savana | 425 | 34 | 23 | 2 | **9** |
| neve | 431 | 34 | 23 | 2 | **9** |
| taiga | 425 | 34 | 23 | 2 | **9** |

[INFERÊNCIA] **Cerca de dois terços das construções** (23 de 34) podem sair só do trabalho dos ofícios. O resto depende
de item que nenhum ofício produz.

## O que não tem rota em nenhum bioma

| Estrutura | Itens sem rota | Leitura |
|---|---|---|
| `barn_majest` (celeiro) | tijolo de tufo (148), ladrilho de deepslate e suas escadas e lajes (187), glowstone (4) | o mineiro não devolve deepslate nem tufo como fonte; o celeiro só fica de pé pela rede genérica |
| `storage_majest` (armazém genérico) | deepslate polido, em tijolos e em ladrilhos (cerca de 140), diorito polido (24) | idem |
| `storage_majest` de bioma | estante cinzelada (1); no deserto também pote decorado (4) e porta de selva (1) | |
| 6 currais médios | caldeirão com água (2–4), flores (allium, azure bluet), lama | o caldeirão com água precisa de balde com água, que nenhum ofício enche |
| `mine_entrance` | pedregulho musgoso (16), andesito polido (4) | a Regra 155 diz que este modelo virou o antigo (`mine_arch` é o atual) e a fase 4 a marcou obsoleta; [INFERÊNCIA] talvez não seja usado |

## Só no deserto

| Estrutura | Falta | Por quê |
|---|---|---|
| **`houses/big_house_mod` (a BigHouseMOD)** | tijolo de pedra (35) | no deserto o mineiro devolve arenito, não pedregulho; a troca de bioma só cobre a família do pedregulho, e o tijolo de pedra fica sem rota. **A casa central da vila só fica de pé no deserto pela rede genérica** |
| 6 currais médios | terra grossa e flores do lugar (dente-de-leão, papoula, centáurea, margarida) | a regra de bioma fecha terra e flores no deserto (`BiomeConstructionSupply.java:392-393`) |
| `mine_entrance` | tijolo de pedra (48) | idem |

## Sensibilidade: profundidade 2

A execução (`ColonySupply.RECIPE_DEPTH = 2`) fabrica no máximo dois níveis de receita na hora de pegar o material.
O planejador aceita cinco (`SupplyRoutes`). Com profundidade 2:

- planície, savana, neve e taiga **pouco mudam**: 20 estruturas feitas só com rota física, contra 23;
- **o deserto desaba** para 1 estrutura (cerca, tocha e tábua viram rotas de 3 níveis: tora → tábua → graveto → cerca).
  Nas outras regiões o graveto sai do bambu em 1 nível.

[HIPÓTESE] Na prática, o estoque prévio (`ItemStock`, `CraftsmanRequest`) guarda tábua e graveto antes da obra, e isso
encurta a cadeia. Então a profundidade 2 é um limite pessimista. A **diferença entre o planejador (5) e a execução (2)**,
porém, é real: o planejador pode aceitar uma rota que a execução não completa de uma vez. Isso fica para medir em jogo.

## Limites desta simulação

- Não simula **quantidade** nem **vazão**: diz se o item pode ser feito, não se é feito a tempo.
- A troca de terracota e de "material de pé no lugar" (`ConstructionPalette`) não foi aplicada.
- O que o mineiro devolve além de carvão, ferro cru, calcita e a pedra da paleta é [INFERÊNCIA] (drop Vanilla de quem a
  picareta abre). Se a mina chegar ao deepslate, o deepslate pode ter rota física; o simulador não sabe a profundidade
  da mina.
- No deserto, o carvalho só conta quando há árvore ao alcance (`WorldEvidence.woodNearby`). O simulador dá o carvalho como
  sempre disponível no deserto.
- As fontes vêm de leitura do código. Os padrões de nome que imitam o `CraftFamily` são aproximados (o código decide em
  ordem: exceções, têxtil, fazenda, metal, alvenaria, senão madeira).
