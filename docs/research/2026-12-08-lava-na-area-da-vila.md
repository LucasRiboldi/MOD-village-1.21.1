# Lava na área de nascimento da vila — pesquisa (2026-12-08)

Pedido do autor (jogo da 0.4.184, opção 2): "na area de nascimento da vila em nenhum profundidade ou altura nasce
lava". Modo FEATURE. Versão: Minecraft 1.21.1, Yarn 1.21.1+build.3. Fonte: `minecraft-merged-…-sources.jar` do
`loom-cache` do projeto.

## De onde a lava nasce no Overworld

| Origem | Onde no código | Passo | Escreve em |
|---|---|---|---|
| Aquífero abaixo de y=-54 | `NoiseChunkGenerator.createFluidLevelSampler`: `FluidLevel(-54, LAVA)` para `y < min(-54, seaLevel)` | NOISE | seção do próprio chunk (`ChunkSection.setBlockState` direto) |
| Bolsões de lava do aquífero | `AquiferSampler.Impl.getFluidBlockState`: nível ≤ -10 e `|fluidTypeNoise| > 0.3` vira LAVA | NOISE e CARVERS | idem; no carver via `aquiferSampler.apply` |
| Cavernas escavadas no fundo | `Carver.getState`: `pos.getY() <= config.lavaLevel` devolve LAVA | CARVERS | `chunk.setBlockState` do próprio chunk |
| Lagos de lava | `lake_lava_underground`, `lake_lava_surface` → `LakeFeature` com `Config(fluid=LAVA, barrier=STONE)` | FEATURES | `ChunkRegion`, raio 1 |
| Nascentes de lava | `spring_lava`, `spring_lava_frozen` → `SpringFeature` com `FluidState` LAVA | FEATURES | `ChunkRegion`, raio 1 |
| Estruturas (portal em ruínas) | `StructureStart.place` dentro de `ChunkGenerator.generateFeatures` | FEATURES | `ChunkRegion`, raio 1 |

[FATO] `ChunkGenerationSteps.GENERATION`: NOISE, SURFACE e CARVERS escrevem só no próprio chunk
(`blockStateWriteRadius(0)`); FEATURES escreve num raio de 1 chunk. Todos dependem de `STRUCTURE_STARTS` num raio de 8.
[FATO] As referências de estrutura do chunk (`STRUCTURE_REFERENCES`) vêm antes de NOISE.

## O que é "a área da vila" na geração

[FATO] O projeto já alarga a referência da vila: `ChunkGeneratorMixin` envolve `StructureStart.getBoundingBox` em
`addStructureReferences`, e `VillageGround.referenceBox` devolve as peças da vila mais `REACH` (64 blocos). Um chunk
é da área da vila quando tem referência a uma estrutura da tag `#minecraft:village`
(`StructureAccessor.getStructureStarts(ChunkPos, Predicate)`, como `VillageGround.shape`).
[DECISÃO] A regra da lava usa essa mesma área: peças da vila mais 64 blocos, coluna inteira, do fundo ao céu.

## Pontos de injeção

1. **Fim de `NoiseChunkGenerator.carve`** (chunk em CARVERS). Nessa hora a lava do aquífero (NOISE) e a das cavernas
   (CARVERS) já estão no chunk, e ninguém mais escreve nele antes de FEATURES. Uma varredura por seção
   (`ChunkSection.hasAny`, barata pela paleta) troca LAVA por AR: a caverna fica com a forma, sem a lava.
2. **Começo de `LakeFeature.generate`** quando o fluido é lava e a origem está na área: o lago não nasce (sem buraco).
3. **Fim de `ChunkGenerator.generateFeatures`** (o `ChunkGeneratorMixin` que já existe): varre os 3×3 chunks que o
   passo pode ter escrito e, nos que são da área, troca LAVA por pedra (ardósia abaixo de y=0). Pega nascente, lago que
   vem de fora e portal em ruínas. Cada escrita de vizinho é pega no fim do passo do vizinho, porque o chunk escrito está
   sempre no 3×3 dele.

[RISCO] Só chunks novos. O mundo que já existe guarda a lava que tem.
[RISCO] Lava de fora da área que escorre para dentro depois de gerada não é geração; fica fora da regra (ADR).
[DECISÃO] Descartado `BiomeModifications` (Fabric API): tira a lava do bioma inteiro, não da área.
[VALIDAÇÃO NECESSÁRIA] Prova de unidade da varredura e do teste de área com `ProtoChunk` e referência de vila; prova
em jogo num mundo novo.
