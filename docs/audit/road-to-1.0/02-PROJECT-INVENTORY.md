# 02 — Inventário do projeto

**Fase 1 da Operação Road to 1.0.** Data: 2026-12-01. Commit: `5c807933` (`origin/main`).
Gerado por `python -I scripts/audit/inventory.py docs/audit/road-to-1.0/machine-readable`.
Os dados estão em [`machine-readable/`](machine-readable/): `files.csv`, `classes.json` (não versionado, regenerável),
`classes.csv` e `summary.json`.

> **Inventário não é auditoria.** Este documento conta e classifica. Um arquivo
> listado aqui foi *inventariado*, não *revisado*. A revisão semântica fica
> registrada em [`19-AUDIT-COVERAGE.md`](19-AUDIT-COVERAGE.md).

## 1. Arquivos versionados

Total: **2.711** arquivos (`git ls-files`). [FATO]

| Categoria | Arquivos | Linhas |
|---|---:|---:|
| Java de produção (`src/main/java`) | 784 | 127.155 |
| GameTest (`src/gametest`) | 344 | 71.595 |
| Documentação viva | 337 | 57.076 |
| Teste unitário e de propriedade (`src/test`, `tests/`) | 334 | 42.108 |
| Documentação histórica (`docs/archive`) | 294 | 58.867 |
| Agentes e skills (`.claude`, `.codex`, `.agents`) | 290 | 54.294 |
| Scripts (`scripts/`, `Sentinela/`) | 88 | 13.151 |
| Estruturas `.nbt` | 75 | 1.070 |
| Recursos JSON | 68 | 2.392 |
| Imagens | 67 | 17.989 |
| Configuração (Gradle, propriedades) | 14 | 14.038 |
| CI e hooks (`.github`) | 3 | 235 |
| Traduções | 3 | 285 |
| Outros | 10 | 654 |

A classificação de cada arquivo está em `files.csv`. A regra de classificação é
a função `categorize` do script.

## 2. Código de produção

| Medida | Valor |
|---|---:|
| Arquivos `.java` | 784, sendo 31 `package-info` |
| Tipos de topo | 753: 675 classes, 38 records, 36 enums, 4 interfaces |
| Pacotes | 42 |
| Linhas físicas | 127.155 |
| Linhas de código, sem comentário nem linha vazia | 72.198 |
| Métodos com corpo (régua do `java_metrics.py`) | 4.893 |
| Mixins | 12 |

**Por camada:**

| Camada | Tipos | Linhas | Linhas de código | Importam Minecraft |
|---|---:|---:|---:|---:|
| `core` | 176 | 23.273 | 11.760 | 0 |
| `data` | 17 | 2.930 | 1.807 | 17 |
| `fabric` | 546 | 99.537 | 57.737 | 490 |
| raiz e `client` | 14 | 1.228 | 817 | 7 |

[FATO] Nenhum tipo do `core` importa Minecraft, Fabric ou Mojang. A regra de
camadas da AGENTS.md vale no nível de import. A conferência por bytecode, que
também pega o uso sem import, está no [04-DEPENDENCY-MAP](04-DEPENDENCY-MAP.md).

**Pacotes mais povoados:** `fabric.work` 302, `fabric.integration` 175,
`core.construction.model` 69, `core.coordination` 40, `fabric.event` 20,
`data.save` 18.

### 2.1 Comparação com as medições anteriores

| Medição | Arquivos de produção | Linhas | Fonte |
|---|---:|---:|---|
| 2026-10-06 | 375 | 66.214 | `docs/audit/SYSTEM-MAP.md` §1 |
| Auditoria citada no pedido | ≈556 classes | ≈97 mil | [NÃO VERIFICADO] o documento de origem não foi localizado |
| **2026-12-01** | **784** | **127.155** | este inventário |

[FATO] A produção dobrou em oito semanas: 375 para 784 arquivos e 66 mil para
127 mil linhas. O `SYSTEM-MAP.md` de 06-10 está desatualizado em tamanho,
pontos de entrada e mixins: ele registra 2 mixins, e hoje são 12.

## 3. Sinais de concentração

São indícios para as fases 5 e 6, não defeitos confirmados.

**Mais dependidos (fan-in, dependências internas por import e por nome no mesmo pacote):**

| Tipo | Dependentes |
|---|---:|
| `VillageColonyMod` | 320 |
| `core.type.ColonyPos` | 255 |
| `core.type.ServerMemory` | 213 |
| `core.colony.model.Colony` | 197 |
| `fabric.adapter.MinecraftTypeAdapter` | 193 |
| `core.worker.model.ProfessionType` | 88 |
| `core.worker.model.Worker` | 83 |
| `fabric.integration.BlockProtection` | 68 |
| `fabric.integration.ColonyChests` | 66 |

[INFERÊNCIA] `VillageColonyMod` e `ServerMemory` têm mais de 200 dependentes.
Isso sugere que boa parte do estado do servidor passa por pontos estáticos
globais. A fase 2 confirma o que cada um guarda.

**Que mais dependem de outros (fan-out):** `VillageDetectionHandler` 65,
`VillagerRegistration` 60, `ColonyCycleRunner` 57, `CraftingWork` 43,
`MinerHands` 43, `MinerSteps` 40, `BuilderWork` 39.

**Maior complexidade ciclomática por método.** É aproximada, sem AST:

| Tipo | Maior método | Soma da classe |
|---|---:|---:|
| `fabric.work.ShepherdHerding` | 48 | 111 |
| `fabric.work.GroundSmoothing` | 33 | 89 |
| `fabric.work.MineCuts` | 32 | 38 |
| `fabric.work.BuilderPlacement` | 30 | 57 |
| `core.worker.service.ProfessionAssigner` | 29 | 53 |
| `fabric.integration.LotLevel` | 29 | 40 |
| `fabric.integration.TreeClearing` | 29 | 58 |

Ao todo, 179 tipos têm algum método acima de 10 e 23 tipos têm algum método
acima de 20.

**Tamanho:** nenhum arquivo passa de 500 linhas, e o maior tem exatamente 500.
Outros 73 arquivos têm mais de 400. [INFERÊNCIA] A regra de 500 linhas é cumprida
dividindo classes em famílias como `MinerWork`, `MinerSteps` e `MinerHands`.
A fase 5 avalia se essa divisão separa responsabilidades ou só reparte o código.

**Estado estático mutável:** 386 campos em produção. Os que mais concentram são
`ModContent` 10, `StrandedWorkers` 9, `SweepState` 8, `PathTrim` 8,
`VillageExpansion` 7 e `WorkTime` 7. Isso é relevante para a fase 9: estado
estático que sobrevive à troca de mundo no mesmo processo.

## 4. Testes por referência de nome

[INFERÊNCIA] Para cada tipo, o inventário conta os arquivos de teste que citam o
nome simples. É só um indício. A cobertura real vem do JaCoCo, na fase 8.

- 116 tipos de produção não são citados por nenhum teste.
  Por pacote: `fabric.work` 40, `fabric.integration` 22, `fabric.mixin` 11,
  `data.save` 7, `fabric.content` 7, `client` 5 e `fabric.command` 5.
- Destes, 45 têm mais de 60 linhas de código. A lista está no
  `classes.json`, campos `unit_tests` e `gametests` iguais a 0.
- Os 7 de `data.save` incluem `ColonySaveReader`, `RoadIndexSave` e
  `RoadRoutesSave`. Podem ser exercitados indiretamente pelo
  `ColonySavedData`. A confirmação fica para a fase 9.

## 5. Regras citadas no código

- `docs/RULES.md` lista **391** IDs distintos, de 1 a 392. [FATO] Falta a
  **Regra 387** na tabela.
- O código de produção cita **300** IDs, e todo ID citado existe na tabela. (Na fase 4 o leitor passou a ignorar datas como "Regra 2026-11-02", que antes contavam como regras; a contagem anterior era 302.)
- **91** regras da tabela não aparecem em nenhum comentário de produção. Isso
  não quer dizer que não estejam implementadas. A rastreabilidade é a fase 4.

## 6. Fora do git, mas no disco

[FATO] `build/libs/` guarda cerca de 250 JARs antigos, da 0.3.58 até a 0.4.155.
Não estão versionados e não afetam o repositório. Ocupam disco e confundem a
busca pelo JAR atual. Ficam registrados para a fase 11.

## 7. Limitações deste inventário

- Não há análise por AST. Tipos, métodos e complexidade usam a mesma régua
  regex das avaliações anteriores (`scripts/assess/java_metrics.py`), o que
  permite comparar com elas.
- Dependência interna conta apenas import de classe do mod e nome de classe do
  mesmo pacote. Não pega reflexão, JSON de mixin nem entrypoint. O bytecode
  (jdeps) confere isso no 04.
- Métodos sem corpo, de interfaces e abstratos, e construtores não entram na
  contagem de métodos.
- Testes não foram inventariados por método, só por arquivo.
