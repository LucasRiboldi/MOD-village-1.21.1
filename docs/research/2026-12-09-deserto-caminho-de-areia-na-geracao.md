# Vila do deserto gerada com caminho de areia (pesquisa, 2026-12-09)

Pedido do autor: "procurar uma alternativa para a vila do deserto ser gerada com os caminhos feitos com bloco de caminho
do deserto, para que o grafo consiga ser utilizado". Modo FEATURE, Minecraft 1.21.1, Yarn 1.21.1+build.3, Fabric API
0.116.15+1.21.1.

## Fatos

- [FATO] `data/minecraft/worldgen/template_pool/village/desert/streets.json` (jar do cliente 1.21.1): onze peças
  `legacy_single_pool_element`, `projection: terrain_matching`, `processors: {"processors": []}` — a rua do deserto não
  tem processador nenhum. A planície usa `minecraft:street_plains` (regra `rule`: caminho sobre água vira tábua, 10% vira
  grama).
- [FATO] As peças de rua do deserto (`straight_01`, `crossroad_01`, `square_01`...) têm só a camada y=0 de
  `smooth_sandstone` (45 a 66 blocos), mais jigsaw e um arbusto ou terracota.
- [FATO] `town_centers.json`: três praças (`rigid`, sem processador) e três de zumbi (`minecraft:zombie_desert`). A praça
  tem `smooth_sandstone` e `sand` no piso (y=0), e também `smooth_sandstone` acima do piso na `desert_meeting_point_2`
  (borda do poço, y=1). Uma regra simples de troca pegaria a borda do poço.
- [FATO] Fabric API 0.116.15 não tem módulo para alterar pool de estrutura (53 módulos no cache; o único de geração é
  `fabric-biome-api-v1`).
- [FATO] O mod já sobrescreve JSON de geração Vanilla: `data/minecraft/worldgen/structure/village_*.json`
  (`terrain_adaptation: beard_box`, commit af3aa6d3).
- [FATO] `VillageRoad.BIOME_PATHS` contém `smooth_sandstone`: a rua de arenito da peça de rua já é chão do grafo
  (Regra 291). O bloqueio do deserto era a praça (Regra 437 resolveu a passagem, não o calçamento).
- [FATO] `SandPathBlock` é cópia do `DirtPathBlock` (15/16, volta a areia quando coberto); `VillageRoad.isPathBlock` e
  `isPaving` o reconhecem: rua de caminho de areia conta como calçada (`RoadPaving.isAlreadyPaved`).

## Caminhos avaliados (escada de extensão)

1. **Dado (degrau 3): sobrescrever os pools de rua do deserto** com um processor list do mod
   (`villagecolony:street_desert`, regra `smooth_sandstone` → `villagecolony:sand_path`; sobre água fica o arenito, como a
   tábua da planície). Só vale para chunk gerado depois da instalação. Risco: outro mod ou datapack que sobrescreva o
   mesmo pool (rua é pouco disputada; casas são).
2. **Tipo de processador do mod (degrau 2, registro Vanilla)** para a praça: troca só o que está na camada y=0 do molde
   (`StructureTemplate.StructureBlockInfo` original), sem pegar a borda do poço. Pede registro em
   `Registries.STRUCTURE_PROCESSOR` e sobrescrever `town_centers.json` também.
3. **Troca em tempo de jogo (sem geração)**: ao registrar a colônia, a peça de rua (`BlockProtection.isVillageStreet`) e o
   piso da praça trocam arenito liso por caminho de areia, uma vez, anotado no `EditLedger`. Serve para vila já gerada.
4. **Mixin em `SinglePoolElement`/`StructureTemplate`** (degrau 10): descartado — o dado resolve, e mixin novo exige ADR.

## Riscos

- [RISCO] Pool sobrescrito some se outro mod sobrescrever o mesmo arquivo (o último datapack vence).
- [RISCO] Vila já gerada não muda pelo caminho 1 ou 2; só pelo 3.
- [VALIDAÇÃO NECESSÁRIA] GameTest que coloca a peça pelo pool com o processador e confere `sand_path` no piso; bancada do
  deserto (mundo novo) com `VC_ROAD_GRAPH` e o mapa.

## Decisão

- [DECISÃO] Autor, 2026-12-09: opção B — ruas e praça na geração (Regra 438, 0.4.196). Processador próprio
  (`DesertFloorPathProcessor`, registro Vanilla) nos três pools do deserto; a troca roda no `reprocess`, depois da
  projeção `terrain_matching` (`SinglePoolElement.createPlacementData` põe os processadores da peça antes dos da projeção,
  e `StructureTemplate.process` chama todos os `process` antes dos `reprocess`).
