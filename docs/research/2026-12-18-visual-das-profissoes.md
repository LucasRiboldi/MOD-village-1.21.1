# Visual próprio das profissões — pesquisa e opções (2026-12-18)

> **Escolha do autor, 2026-12-18:** opção B, feita na 0.4.268 (Regra 537, ADR-086). O comportamento com Iris e Sodium,
> em aberto abaixo, foi conferido num cliente de produção isolado. [Imagem](2026-12-18-visual-das-profissoes.png).

Pedido do autor: todo aldeão com profissão do mod deve ter um visual que combine com o ofício. Este documento só
pesquisa e propõe. Nada foi implementado.

Completa [2026-11-20-skins-das-profissoes.md](2026-11-20-skins-das-profissoes.md), que já recomendava a camada no
cliente. O que muda desde então está no §1.

- **Versão:** Minecraft 1.21.1, Yarn 1.21.1+build.3, Fabric API 0.116.15+1.21.1, código do mod na 0.4.267.
- **Fontes:** `-sources.jar` do `.gradle/loom-cache` (Minecraft e Fabric API), `minecraft-client.jar` (texturas),
  código deste repositório e repositórios públicos dos mods citados, lidos em 2026-12-18.
- **Etiquetas:** `[FATO]` foi lido na fonte; `[INFERÊNCIA]` é conclusão a partir de fatos; `[HIPÓTESE]` ainda precisa
  de teste.

## 1. Resposta curta

1. **O cliente já sabe a profissão.** `[FATO]` O painel sobre a cabeça do aldeão usa um pacote que chega uma vez por
   segundo, com o UUID e o ofício de cada trabalhador (`OverlaySync` → `OverlaySnapshotPayload` →
   `ClientOverlayState.professionOf`). A pesquisa de 20-11 contava esse envio como trabalho a fazer. Ele já existe.
2. **A Fabric API já tem o encaixe para a roupa**, sem mixin: `LivingEntityFeatureRendererRegistrationCallback`.
3. **O único ponto que pede mixin é o chapéu.** Em cinco dos sete biomas a roupa do bioma tem algo na cabeça, e ela
   apareceria junto com o chapéu do ofício (§2.3).
4. **A ferramenta já aparece na mão.** `[FATO]` O vanilla desenha o item da mão do aldeão
   (`VillagerHeldItemFeatureRenderer`). O comentário de `WorkerEquipment` diz o contrário e está errado (§6).

## 2. Como o vanilla veste o aldeão

### 2.1 As camadas

`[FATO]` `VillagerEntityRenderer` (construtor) desenha, nesta ordem:

| Ordem | O quê | De onde vem |
|---|---|---|
| 0 | corpo | `textures/entity/villager/villager.png` |
| 1 | item na cabeça | `HeadFeatureRenderer` |
| 2 | roupa do bioma | `type/<bioma>.png`, em `VillagerClothingFeatureRenderer.render` |
| 3 | roupa do ofício | `profession/<ofício>.png`, mesmo método |
| 4 | broche do nível | `profession_level/<nível>.png`, mesmo método |
| 5 | item da mão | `VillagerHeldItemFeatureRenderer` |

`[FATO]` As camadas 3 e 4 só são desenhadas se o ofício não é `NONE` e o aldeão não é bebê. O broche também não sai
para o `NITWIT`. Como a Regra 44 (ADR-029) deixa o trabalhador do mod com ofício `NONE`, hoje ele aparece **só com a
roupa do bioma**.

`[FATO]` O ofício vem de `VillagerData` (bioma, ofício, nível), sincronizado pelo `TrackedData` privado
`VillagerEntity.VILLAGER_DATA`. `VillagerProfession` é um registro com estação de trabalho, itens que o aldeão cata,
blocos secundários e som; não guarda nada de visual. O caminho da textura sai do id do registro
(`VillagerClothingFeatureRenderer.findTexture`).

### 2.2 O molde 64 × 64

`[FATO]` Todas as texturas do aldeão têm 64 × 64. As áreas saem de `VillagerResemblingModel.getModelData`:

| Peça | Canto (u, v) | Tamanho em pixels (L × A × P) | Uso no ofício |
|---|---|---|---|
| cabeça | 0, 0 | 8 × 10 × 8 | óculos, tapa-olho, barba |
| chapéu (0,51 maior que a cabeça) | 32, 0 | 8 × 10 × 8 | gorro, capacete, faixa |
| aba do chapéu | 30, 47 | 16 × 16 × 1 | aba larga (fazendeiro, pastor) |
| corpo | 16, 20 | 8 × 12 × 6 | fica embaixo do casaco |
| casaco (0,5 maior que o corpo) | 0, 38 | 8 × 20 × 6 | avental, colete, cinto: **a peça principal** |
| braços | 44, 22 | 4 × 8 × 4 | manga, ombreira |
| antebraços cruzados | 40, 38 | 8 × 4 × 4 | luva, punho |
| pernas | 0, 22 | 4 × 12 × 4 | bota |

`[FATO]` Os dois braços usam o mesmo desenho, e as duas pernas também. Não dá para pôr luva em um braço só.

`[FATO]` O vanilla pinta pouco: o avental do ofício ocupa de 44 a 404 pixels do casaco e deixa a roupa do bioma
aparecer em volta. Só 1 dos 14 ofícios (pescador) pinta a perna. É isso que faz a roupa combinar com todos os biomas.

### 2.3 O problema do chapéu

`[FATO]` Um arquivo `.png.mcmeta` ao lado da textura diz o tipo do chapéu: `none`, `partial` ou `full`
(`VillagerResourceMetadata.HatType`). Se o ofício tem chapéu `full`, o vanilla **esconde a cabeça e o chapéu da roupa do
bioma** (`entityModel.setHatVisible(false)`). Quem decide é o ofício vanilla, e o do trabalhador do mod é sempre `NONE`.

`[FATO]` Pixels pintados na cabeça e no chapéu pela roupa de cada bioma (medido nas texturas):

| Bioma | planície | selva | deserto | savana | neve | pântano | taiga |
|---|---|---|---|---|---|---|---|
| pixels | 0 | 0 | 323 | 64 | 244 | 454 | 46 |

Sem tratar isso, o mineiro do deserto usa capacete **e** turbante. Saídas:

- **sem chapéu no ofício**: só avental, cinto, luva. Funciona em todo bioma, sem mixin;
- **mixin pequeno no cliente**: em `VillagerClothingFeatureRenderer.render`, trocar o resultado da segunda chamada de
  `getHatType` (a do ofício) pelo chapéu do ofício do mod, com `@ModifyExpressionValue` do MixinExtras. Não cancela nem
  copia código. `[HIPÓTESE]` Funciona com Iris e Sodium, que o autor usa; conferir em jogo.

`[FATO]` A camada do mod desenhada depois cobre a do bioma no mesmo lugar: `RenderLayer` usa `LEQUAL_DEPTH_TEST` por
padrão, e o próprio vanilla depende disso para pôr o ofício sobre o bioma.

## 3. Como o cliente sabe a profissão

Todo caminho abaixo parte do mesmo dado: `Worker.profession()`, que mora no servidor.

| Caminho | Como é | Impacto | Veredito |
|---|---|---|---|
| **P1. Pacote que já existe** | `OverlaySnapshotPayload`, a cada 20 tiques, para todos os jogadores com o mod | Zero código de rede. O recém-contratado troca de roupa em até 1 s. O pacote leva todos os trabalhadores do mundo, perto ou longe, mas isso já acontece hoje | ⭐ serve já |
| **P2. Attachment sincronizado** | `AttachmentRegistry.create(id, b -> b.syncWith(codec, AttachmentSyncPredicate.all()))` | `[FATO]` Existe na versão que usamos (`fabric-data-attachment-api-v1` 1.4.7): envia quando o jogador começa a ver o aldeão (`EntityTrackerEntryMixin.startTracking`) e quando o valor muda (`setAttached`). Só vai para quem está perto. Marcado `@ApiStatus.Experimental`. O mod já usa attachments gravados (`HomeDisplays`, `HomeChestMoves`) | bom para a opção estrutural |
| **P3. `TrackedData` novo no aldeão** | mixin em `VillagerEntity.initDataTracker` | Mixin extra em classe comum, e os ids do `DataTracker` dependem da ordem de registro entre mods. `[INFERÊNCIA]` Só traz risco perto do P2 | não |
| **P4. `VillagerProfession` própria** | registrar `villagecolony:miner` etc. | O vanilla desenharia tudo sozinho, mas desfaz a ADR-029. Detalhe abaixo | não |

**Se usar P2**, o attachment não deve ser gravado (sem `persistent`): a profissão já é salva pela colônia, e o mundo não
pode ter duas versões dela. O valor seria posto de novo a cada ciclo, junto com `WorkerEquipment.equip`.

**Por que não P4.** `[FATO]` no código vanilla:

- `LoseJobOnSiteLossTask` tira o ofício de quem está sem estação de trabalho, com nível 1 e experiência 0. É o caso de
  todo trabalhador do mod: a roupa sumiria sozinha, e o cérebro do aldeão seria refeito (`reinitializeBrain`).
- `VillagerTaskListProvider.createCoreTasks` usa o ofício para procurar estação de trabalho.
- `VanillaProfessionGuard.filter` e `strip` (Regras 44 e 341) devolvem para `NONE` qualquer ofício que não seja `NONE`
  ou `NITWIT`. Precisariam de exceção.
- Muito código do jogo e de outros mods entende "ofício diferente de `NONE`" como "aldeão empregado do vanilla".

Seriam quatro remendos para ganhar só o desenho.

## 4. Onde encaixar no cliente

| Encaixe | O que faz | Precisa de |
|---|---|---|
| **Camada pela Fabric API** | `LivingEntityFeatureRendererRegistrationCallback.EVENT`: quando o desenhista é `VillagerEntityRenderer`, registra um `FeatureRenderer` do mod | nada além do entrypoint `client`, que já existe |
| Mixin no desenhista | trocar o chapéu do bioma (§2.3) | ADR: a ADR-004 §3 pede uma para cada alvo novo |
| Trocar o desenhista inteiro | `EntityRendererRegistry` para `EntityType.VILLAGER` | quebra qualquer outro mod que mexa no aldeão; não fazer |
| Só pacote de recursos | trocar `profession/*.png` | não serve: o trabalhador tem ofício `NONE`, e a troca vestiria todos os aldeões vanilla |

`[FATO]` `LivingEntityFeatureRendererRegistrationCallback` é o nome certo na 1.21.1. `FeatureRendererRegistrationCallback`
não existe no `fabric-rendering-v1` desta versão. A camada registrada entra depois das cinco do vanilla
(`EntityRenderersMixin.createEntityRenderer` chama o evento com o desenhista já pronto).

Esboço, para mostrar o tamanho (não compilado):

```java
public final class ProfessionClothingLayer
        extends FeatureRenderer<VillagerEntity, VillagerResemblingModel<VillagerEntity>> {
    @Override
    public void render(/* ... */ VillagerEntity villager /* ... */) {
        String profession = ClientOverlayState.professionOf(villager.getUuid());
        if (profession == null || villager.isBaby() || villager.isInvisible()) {
            return;
        }
        renderModel(getContextModel(), ProfessionClothing.textureOf(profession),
                matrices, vertexConsumers, light, villager, -1);
    }
}
```

**O que acontece com cada coisa:**

- **Bioma:** continua embaixo. O avental fica por cima e o resto da roupa do bioma aparece, como no vanilla.
- **Nível:** não é desenhado, porque o ofício vanilla é `NONE`. Está certo: o trabalhador do mod não troca nem sobe de
  nível.
- **Bebê:** sem roupa de ofício, como no vanilla.
- **Aldeão zumbi:** outro desenhista (`ZombieVillagerEntityRenderer`) e outra pasta de textura. Perde a roupa do ofício
  ao virar zumbi, que é o mesmo de hoje. Só a opção C trata.
- **Desempenho:** uma camada a mais por trabalhador perto do jogador. O aldeão vanilla empregado desenha três (bioma,
  ofício, nível); o do mod passaria de uma para duas.
- **Pacote de recursos de terceiros:** quem quiser redesenha a nossa roupa em `assets/villagecolony/...`.
- **Cliente sem o mod:** continua vendo só a roupa do bioma. Não quebra nada que funcione hoje.

Lugar sugerido das texturas: `assets/villagecolony/textures/entity/villager/profession/<ofício>.png`, o mesmo formato de
pasta do vanilla.

## 5. Como outros mods fazem

| Mod | Aparência | O que aproveitar |
|---|---|---|
| **Villager Workers** (`talhanation/workers`, 1.21.1) | `[FATO]` Uma camada por cima do corpo: `WorkersVillagerProfessionLayer` escolhe `villager_<ofício>_cloth.png` (11 ofícios) e desenha o mesmo modelo com `entityCutoutNoCull`. A entidade é própria do mod | **É a nossa solução**, já usada em jogo. Escolhe por `instanceof`; nós escolhemos pelo pacote |
| **Guard Villagers** (`seymourimadeit/guardvillagers`, 1.21.1) | `[FATO]` Entidade e modelo próprios (`GuardRenderer`), com uma camada que escolhe a textura pelo bioma (`GuardVariantLayer`, `guard_variants/guard_<bioma>.png`) e camada de armadura | variação por bioma numa camada separada |
| **MineColonies** (`ldtteam/minecolonies`) | `[FATO]` Entidade própria. `RenderBipedCitizen.setupMainModelFrom` **troca o modelo 3D inteiro** conforme o ofício e o sexo (`IModelTypeRegistry`, `MaleMinerModel`, `FemaleMinerModel`), com textura por estilo (`minermale1_a/_b/_d/_w.png`) | o melhor resultado visual e o mais caro: dezenas de modelos e texturas |
| **More Villagers, VillagersPlus, More Villager Professions** | `[FATO]` Registram `VillagerProfession` e ponto de interesse, e põem só o PNG em `textures/entity/villager/profession/`, com par em `zombie_villager/`. O VillagersPlus usa `.mcmeta` de chapéu | o formato dos arquivos. O registro em si não serve para nós (§3, P4) |
| **Easy Villagers** (`henkelmax/easy-villagers`, 1.21.1) | `[FATO]` Não cria roupa: `VillagerRendererBase` usa o `VillagerRenderer` vanilla para desenhar o aldeão dentro do bloco | nada; serve de controle |

**Direito de uso:** `[FATO]` o Villager Workers e as imagens do Guard Villagers são "todos os direitos reservados", e o
MineColonies é GPL-3.0 (o nosso mod é MIT). Nenhuma arte pode ser copiada. A ideia de "uma camada por ofício" pode.

## 6. A ferramenta na mão já ajuda

`[FATO]` `WorkerEquipment.equip` põe a ferramenta na mão principal, e `VillagerHeldItemFeatureRenderer` desenha essa mão
na frente dos braços cruzados. O relato do autor de 29-08 ("mineiro e pastor segurando picareta") confirma em jogo. O
comentário da classe ("O que o jogador vê: nada, hoje") só procurou `HeldItemFeatureRenderer`, o dos jogadores, e
precisa ser corrigido.

| Já tem algo na mão | Sem nada na mão |
|---|---|
| lenhador (machado), mineiro (picareta), pastor (tesoura), fazendeiro (enxada), fundidor (pá) | carpinteiro, pedreiro, construtor, Zelador |

Os quatro da direita são os que mais dependem da roupa para serem reconhecidos.

## 7. Arte

### 7.1 Estilo que combina com o vanilla

`[FATO]` medido nas texturas: de 5 a 50 cores por ofício, sombra em blocos de pixel, sem contorno preto, fundo
transparente de verdade (a camada é "recorte": pixel é opaco ou não existe, sem meia transparência).

Regras propostas:

1. Um pixel da textura = um pixel do modelo. Sem arte em alta resolução: as bancadas do mod são 64 × 64 por face, e o
   mesmo nível de detalhe no aldeão destoaria do corpo.
2. De 8 a 16 cores por ofício, com 3 tons por material (luz, meio, sombra).
3. Casaco é a peça principal; a roupa do bioma tem de aparecer em volta.
4. **Cada ofício se reconhece de longe por uma cor e uma silhueta**, não pelo detalhe.
5. Usar a paleta que já existe em `scripts/make_overlay_pixel_art.py`, para a roupa e o ícone do painel conversarem.

### 7.2 Ferramentas

| Ferramenta | Para quê |
|---|---|
| **Python + Pillow** (instalado) | primeira versão por script, como já foi feito nos ícones; gera também a prévia |
| **Blockbench** (grátis) | pintar direto sobre o modelo 3D do aldeão; melhor para o autor ajustar |
| **Aseprite** (pago; LibreSprite é grátis) | retoque fino de pixel e paleta |

Fluxo: script → prévia montada de frente e de costas, nos 7 biomas → o autor aprova → entra no JAR → conferência em jogo.

### 7.3 Esboço por ofício

As cores são ponto de partida, para aprovar na prévia.

| Ofício | Paleta | Roupa (casaco, braços) | Cabeça | Acessório no cinto | Na mão (já existe) |
|---|---|---|---|---|---|
| **Carpinteiro** | couro `#A8703A`, sombra `#6E4522`, aço `#B8BEC6` | avental de couro claro até o joelho, com bolso | lápis atrás da orelha | serra e esquadro | nada |
| **Pedreiro** | cinza `#8A8A8A`, tijolo `#BA543A`, argamassa `#D6CAB2` | colete cinza com barra cor de tijolo e respingos claros, luva cinza | faixa cor de tijolo | talhadeira e colher de pedreiro | nada |
| **Fundidor** | carvão `#2E2A28`, brasa `#FF9628`, couro `#4A2E1E` | avental longo e escuro com a barra chamuscada e luva grossa | óculos de forja | tenaz | pá |
| **Lenhador** | vermelho `#A33228`, preto `#241A18`, couro `#76502A` | camisa xadrez vermelha e preta com suspensório | gorro de lã | corda enrolada | machado |
| **Fazendeiro** | palha `#D9B848`, jeans `#4A6488`, terra `#7A5230` | jardineira azul com remendo no joelho | chapéu de palha com aba | saco de sementes | enxada |
| **Pastor** | lã `#F4F0E6`, verde musgo `#6A7A44`, cordão `#8A5A34` | colete de lã crua sobre faixa verde | capuz claro, sem aba, para não repetir o do fazendeiro | sino e novelo | tesoura |
| **Construtor** | amarelo `#E0A82C`, azul planta `#3E6EA8`, couro `#76502A` | colete amarelo com faixa clara e cinto largo de ferramentas | capacete amarelo | martelo e planta enrolada | nada |
| **Mineiro** | cinza escuro `#4A4E56`, ferro `#969CA6`, luz `#FFDE50` | macacão escuro sujo de pó, com ombreira de couro | capacete de ferro com lampião | saco de minério | picareta |
| **Zelador** | verde `#4E7A3C`, areia `#C8B078`, terra `#6A4A2C` | túnica verde com avental curto de areia | boina verde | pazinha e molho de chaves | nada |

Dois pares podem se confundir: fundidor e mineiro (ambos escuros) e pastor e fazendeiro (ambos de campo). Por isso a
brasa laranja no primeiro, o lampião no segundo, e abas diferentes no outro par.

## 8. Opções

Os três caminhos usam a mesma camada e as mesmas texturas: dá para começar por A e seguir para B sem jogar nada fora. O
tempo é o meu de trabalho, com as rodadas do Sentinela (cerca de 5 min cada), e não conta a sua aprovação da arte.

### 🅰️ Avental e cinto

- **Escopo:** 9 texturas só com casaco, braços e cinto, sem nada na cabeça. Usa o pacote que já existe.
- **Arquivos:** `client/ProfessionClothingLayer`, `client/ProfessionClothing` (ofício → textura), registro em
  `VillageColonyClient`, 9 PNG, script da arte, teste de unidade.
- **ADR ou mixin:** nenhum dos dois. Regra nova em `docs/RULES.md`.
- **Risco:** baixo. De longe, os ofícios ficam mais parecidos, porque a silhueta não muda.
- **Estimativa:** 30 a 45 min.

### 🅱️ Roupa completa, com chapéu ⭐

- **Escopo:** tudo da A, mais chapéu, capacete ou faixa em cada ofício, e o chapéu do bioma escondido quando o ofício
  cobre a cabeça. Corrige o comentário errado de `WorkerEquipment`. Limpa `ClientOverlayState` ao sair do mundo (hoje
  ninguém chama `clear()`).
- **Arquivos:** os da A, mais `client/mixin/VillagerHatMixin`, `villagecolony.client.mixins.json` e a ADR.
- **ADR ou mixin:** um mixin só de cliente, que troca um valor e não cancela nada. Pede ADR curta, com emenda à
  ADR-004 §3.
- **Risco:** baixo a médio. O ponto a conferir é Iris e Sodium.
- **Estimativa:** 1h a 1h30.

### 🅲 Sistema de aparência

- **Escopo:** tudo da B, mais o dado preso ao aldeão (attachment sincronizado, só para quem está perto), peças 3D
  (lampião, rolo de planta, serra que sai do corpo, por `EntityModelLayerRegistry`), roupa do aldeão zumbi e duas
  variações por ofício.
- **Arquivos:** os da B, mais o attachment em `fabric/`, modelos 3D, 18 ou mais texturas e as de `zombie_villager`.
- **ADR ou mixin:** ADR para o dado sincronizado e para as peças 3D, e o mixin da B também no desenhista do zumbi.
- **Risco:** médio. A API de attachment é marcada como experimental, e peça 3D pode atravessar o corpo em animação.
- **Estimativa:** 4 a 6 h, em etapas.

**Por que B:** a cabeça é o que mais se vê de longe e de cima, e é onde o ofício fica claro. Custa um mixin pequeno. A C
resolve um problema de rede que hoje não existe: o pacote do painel já entrega o dado.

## 9. Como testar

| Teste | Prova | Falha antes da correção? |
|---|---|---|
| Unidade: todo `ProfessionType` tem PNG de 64 × 64, sem meia transparência (modelo: `OverlaySpritesTest`) | nenhuma profissão fica sem roupa, nem uma futura | sim |
| Unidade: textura com pixel na área do chapéu está marcada como "cobre a cabeça" (B e C) | o chapéu do bioma não vaza | sim |
| GameTest de servidor: contratado entra no pacote com o ofício, demitido sai, e o `VillagerData` continua `NONE` | o dado chega e a ADR-029 segue de pé. Pede separar em `OverlaySync` a montagem do pacote | não: é guarda do que já funciona |
| GameTest de servidor (C): o attachment acompanha a profissão | o dado preso ao aldeão não fica velho | sim |
| Conferência visual: 9 ofícios × 7 biomas, de frente, de costas, dormindo e bebê, com e sem Iris | a aparência | só o olho do autor decide |

`[FATO]` O `fabric-gametest-api-v1` desta versão roda no servidor e não vê desenho, e o módulo de teste de cliente da
Fabric não está entre as dependências. A parte visual depende de prévia e de jogo.

## 10. Skills por fase

| Fase | Skill |
|---|---|
| Confirmar vanilla e o alvo do mixin | `minecraft-code-research` (com o MCP `minecraft-modding` para validar o mixin) |
| Conferir que a ADR-029 e a IA não mudam | `minecraft-villager-systems` |
| Desenhar texturas, pastas e `.mcmeta` | `minecraft-resource-pack` |
| Escrever a camada, o mixin e o attachment | `fabric-development` |
| Escrever os testes | `minecraft-testing` |
| Medir, se a C for escolhida | `minecraft-performance-profiling` |

`minecraft-modding` (a skill) é geral e cobre várias plataformas; para este trabalho as específicas acima bastam.

## 11. Fontes

**Minecraft 1.21.1 (Yarn):** `VillagerEntityRenderer`, `VillagerClothingFeatureRenderer`,
`VillagerHeldItemFeatureRenderer`, `VillagerResemblingModel`, `ZombieVillagerEntityRenderer`, `FeatureRenderer`,
`RenderLayer`, `VillagerEntity`, `VillagerData`, `VillagerProfession`, `VillagerTaskListProvider`,
`LoseJobOnSiteLossTask`.

**Fabric API 0.116.15:** `LivingEntityFeatureRendererRegistrationCallback`, `EntityRenderersMixin`,
`EntityModelLayerRegistry`, `AttachmentRegistry.Builder.syncWith`, `AttachmentSyncPredicate`, `AttachmentTargetsMixin`,
`EntityTrackerEntryMixin`.

**Mod:** `OverlaySync`, `OverlaySnapshotPayload`, `ClientOverlayState`, `ProfessionOverlayRenderer`,
`WorkerNameplateMixin`, `VanillaProfessionGuard`, `WorkerEquipment`, `ProfessionRegistry`, `ProfessionType`; ADR-004,
ADR-029, ADR-054; Regras 44, 341 e 499 (o clérigo é ofício vanilla, com a roupa vanilla, e fica como está).

**Outros mods:** [talhanation/workers](https://github.com/talhanation/workers/tree/1.21.1),
[seymourimadeit/guardvillagers](https://github.com/seymourimadeit/guardvillagers/tree/1.21.1),
[ldtteam/minecolonies](https://github.com/ldtteam/minecolonies),
[henkelmax/easy-villagers](https://github.com/henkelmax/easy-villagers/tree/1.21.1),
[samedifferent/morevillagers](https://github.com/samedifferent/morevillagers),
[finallion/VillagersPlus](https://github.com/finallion/VillagersPlus),
[junaidsultanxyz/more-villager-professions](https://github.com/junaidsultanxyz/more-villager-professions),
[Palladium: Custom Villager Professions](https://github.com/ThreeTAG/Palladium/wiki/Custom-Villager-Professions).

**Não verificado:** o comportamento com Iris e Sodium; o esboço do §4 não foi compilado; as cores do §7.3 não foram
desenhadas; as ferramentas Blockbench e Aseprite são citadas por conhecimento geral, não foram testadas aqui.
