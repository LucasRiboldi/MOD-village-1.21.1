# Estruturas da colônia

As plantas editadas pelo mod, no formato do **bloco de estrutura** do próprio
Minecraft (`.nbt`). O catálogo profissional usa estruturas Vanilla por bioma;
este diretório guarda apenas recursos próprios do mod.

## Onde isto fica, e por que aqui

`data/villagecolony/structure/<caminho>.nbt` é o caminho de dados do
1.21.1 — pasta `structure`, no singular, como o próprio jogo usa em
`data/minecraft/structure/village/plains/houses/`. Estar aqui faz o
`StructureTemplateManager` do servidor achar o arquivo sozinho, sem
código de carregamento nenhum: o mod pergunta por
`villagecolony:houses/big_house_mod` e o jogo entrega.

É o mesmo caminho por onde um datapack entraria. Quem quiser trocar uma
planta sem recompilar o mod põe um arquivo de mesmo nome num datapack, e
ele vence.

## Como fazer um schema novo

1. No jogo, com um **bloco de estrutura** (`/give @s structure_block`),
   marque a área e salve.
2. O arquivo sai em `saves/<mundo>/generated/minecraft/structure/`.
3. Copie para cá com um nome curto e descritivo.
4. Registre o id em `StructureBlueprintReader`, e some a lista de
   materiais dele com `HouseBillOfMaterialsGameTest` **antes** de mandar
   a colônia construí-lo.

## O que o leitor descarta do arquivo

Ver `StructureBlueprintReader`. Em resumo: o ar não vira bloco a pôr;
blocos de estrutura e de jigsaw do gerador ficam de fora, porque pô-los
deixaria bloco de comando na vila do jogador; e a metade de cima de
porta e cama é descartada, porque quem a completa é o construtor.

## O que há aqui hoje

### `BigHouseMOD` (`big_house_mod.nbt`)

Cópia editada da big house Vanilla usada **somente pela fundação do mod**. A
Vanilla continua existindo e não é modificada. Esta planta mantém exatamente
seis camas e seis baús para os titulares fundacionais `MINER`, `LUMBERJACK`,
`MASON`, `SMELTER`, `SHEPHERD` e `BUILDER`. Agricultor e carpinteiro continuam
profissões completas, com registro, atribuição e tarefas próprias; apenas não
recebem cama ou baú fundacional dentro desta casa e entram no crescimento
normal fora desses conjuntos.

Os dois conjuntos inferiores que bloqueavam a porta e o acesso à escada foram
removidos. A planta também não contém `jigsaw`, `structure_block` ou
`structure_void`, evitando que blocos de gerador apareçam no mundo. A entrada
e a escada ficam livres para os aldeões. A `BigHouseMOD` nasce automaticamente
com cada vila, fica fora da lista de casas e oficinas e não pode ser cancelada
por Tocha das Almas.

---

## O catálogo de estruturas

`data/villagecolony/catalog/vanilla_structures.json` lista os **1.180
ids** de estrutura que o jogo 1.21.1 traz — vilas de cinco biomas,
fortalezas, cidades antigas, câmaras de provação, e o resto.

**Só nomes.** O catálogo não traz conteúdo da Mojang (a exceção do
repositório, `big_house_mod.nbt`, está declarada no `NOTICE`): o jogo já traz as estruturas, e o construtor as lê por id com o mesmo
`StructureBlueprintReader` que lê esta pasta. A lista foi gerada da
pasta `minecraft-assets_structure/`, que fica fora do controle de versão
pelo motivo escrito no `.gitignore`.

É a base para o passo seguinte, que o autor pediu para deixar preparado:
**o construtor escolhendo entre muitas estruturas** em vez de uma só. O
que falta para isso não é a lista — é o critério de escolha (que casa,
para qual vila, em que ordem) e a conta de materiais de cada uma.
