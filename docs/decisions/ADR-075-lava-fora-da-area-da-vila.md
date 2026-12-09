# ADR-075 — Lava não nasce na área da vila

**Estado:** aceita pelo autor em 2026-12-08 (opção 2 da regra da lava). Regra 424. Candidata até o próximo jogo num
mundo novo.

## Contexto

Pedido do autor no jogo da 0.4.184 (08-12): "na area de nascimento da vila em nenhum profundidade ou altura nasce lava".
Opção 2: impedir na geração do mundo, com mixin, e não limpar depois.

A pesquisa (`docs/research/2026-12-08-lava-na-area-da-vila.md`) achou quatro origens de lava no Overworld do 1.21.1:

1. o aquífero, que enche de lava todo oco abaixo de y=-54 e alguns bolsões fundos (passo NOISE);
2. as cavernas escavadas abaixo do `lavaLevel` do carver e o aquífero lido por elas (passo CARVERS);
3. os lagos de lava (`lake_lava_underground`, `lake_lava_surface`) e as nascentes (`spring_lava`, `spring_lava_frozen`)
   (passo FEATURES, que escreve num raio de 1 chunk);
4. estruturas com lava, como o portal em ruínas (também no FEATURES).

## Decisão

**Área.** A área da vila na geração é a que o mod já usa para moldar o chão (ADR-043, `VillageGround`): o chunk com
referência a uma estrutura da tag `#minecraft:village`, ou seja, as peças mais `VillageGround.REACH` (64 blocos). A
regra vale para a coluna inteira, do fundo ao céu.

**Três injeções, a decisão em `VillageLava` (ADR-004 Regra 3):**

1. `NoiseChunkGenerator.carve`, no fim: a lava do aquífero e das cavernas do chunk da área vira ar. A caverna fica com a
   forma; só a lava some. Depois desse ponto só a decoração escreve no chunk.
2. `LakeFeature.generate`, no começo: o lago de lava com origem na área não nasce. Trocar a lava depois deixaria uma cova
   no chão. É a pergunta "este lago nasce?", como em `HostileSpawnMixin` (ADR-004 Regras 1 e 2). O fluido é lido com uma
   sorte à parte, para os lagos que nascem seguirem a mesma sorte do Minecraft.
3. `ChunkGenerator.generateFeatures`, no fim (o `ChunkGeneratorMixin` que já existe): nos 3×3 chunks que o passo pode
   ter escrito, os da área trocam lava por pedra (ardósia abaixo de y=0). Pega a nascente, a borda do lago que vem de
   fora e a estrutura. Toda escrita de um vizinho cai num chunk do 3×3 dele, então é pega no fim do passo do vizinho.

Cada troca é registrada em `VC_LAVA chunk= step= removed= rule=424`.

## Alternativas descartadas

- **`BiomeModifications` da Fabric API** (degrau 4 da escada de extensão): tira a lava do bioma inteiro, não da área.
- **Só os lagos e as nascentes:** deixa a lava funda do aquífero, que o pedido ("nenhuma profundidade") proíbe.
- **Limpar a lava depois, no mundo pronto:** o autor escolheu a geração (opção 2), e a limpeza mexeria em chunks já
  vistos pelo jogador.

## Consequências

- Só chunks novos. O mundo já gerado guarda a lava que tem.
- A lava que nasce fora da área e escorre para dentro depois de gerada não é geração; fica fora da regra.
- O fundo da área tem cavernas secas abaixo de y=-54, onde antes havia lava.
- Custo: a varredura só lê o chunk da área, e cada seção sem lava sai pela paleta (`ChunkSection.hasAny`).

## Verificação

`VillageLavaGameTest`: a lava funda de um chunk da vila vira ar e a de fora fica; a lava da decoração vira a rocha da
altura; o lago de lava não nasce num chunk da vila. Com a regra desligada, os testes do fundo e do lago falham.
