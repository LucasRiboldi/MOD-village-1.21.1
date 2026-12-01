# 09 — Análise estática e dívida técnica

**Fase 5 da Operação Road to 1.0.** Data: 2026-12-01. Commit: `5c807933`. Escolha do autor: 🅱, ferramentas existentes
mais duplicação e pontos quentes. O `build.gradle` não foi alterado.

## Como rodar de novo

```bash
./gradlew.bat -I scripts/audit/static-extra.init.gradle -I scripts/audit/cpd.init.gradle \
    compileJava --rerun pmdMain --rerun spotbugsMain checkstyleMain cpdAudit --no-daemon
python -I scripts/audit/hotspots.py
```

Os relatórios saem em `build/reports/{pmd,spotbugs,checkstyle,cpd}/main.xml`, fora do git. O ranking de pontos
quentes sai em `machine-readable/hotspots.csv`. O `cpd.init.gradle` é novo nesta fase: ele roda o CPD do mesmo PMD
7.28.0 do projeto, pela tarefa Ant, e não reprova nada.

## Resultado por ferramenta

| Ferramenta | Configuração | Resultado | Leitura |
|---|---|---|---|
| Error Prone 2.50.0 + NullAway 0.14.2 | do `build.gradle`; recompilado com `--rerun` | **0 avisos, 0 erros** | [FATO] |
| NullAway | só em pacote `@NullMarked`; os 23 pacotes `@NullMarked` são todos do `core` | os 546 tipos de `fabric`, os 17 de `data` e o `client` **não passam por checagem de nulo** | [FATO] VC-DEBT-0006 |
| PMD 7.28.0 | só `CognitiveComplexity`, nível 15 (`config/pmd/complexity.xml`) | 194 métodos acima de 15: 94 em `fabric/work`, 59 em `fabric/integration`, 26 em `core/construction` | [FATO] |
| SpotBugs (init script) | esforço MAX, confiança MEDIUM | 121 avisos: 68 exposição de representação, 18 estilo, 17 sincronização estática, 16 correção, 1 má prática, 1 desempenho | triagem abaixo |
| Checkstyle 10.26.1 (init script) | `sun_checks` padrão, que o projeto não adota | 38.339 avisos, quase todos de estilo que o projeto não segue (13 mil de tamanho de linha, 10 mil de `final` em parâmetro, 9 mil de javadoc) | só 4 regras dizem algo útil (abaixo) |
| CPD (novo) | blocos de 100 tokens ou mais | **13 blocos, 255 linhas** duplicadas, cerca de 0,35% das 72 mil linhas de código | [FATO] duplicação baixa |

## Triagem do SpotBugs

| Grupo | Qtde | Veredito |
|---|---:|---|
| `BC_IMPOSSIBLE_CAST` nos mixins (`ChunkGeneratorMixin:40`, `ItemStackCraftMixin:28`, `VillagerDataMixin:27`, `VillagerEntityMixin:44,50`, `WorldChunkBlockChangeMixin:27`) | 6 | [FALSO POSITIVO] É o padrão `(Target) (Object) this` dos mixins. O SpotBugs não sabe que a classe vira o alvo em tempo de execução |
| `EI_EXPOSE_REP`, `EI_EXPOSE_REP2` | 68 | [INFERÊNCIA] Records e registros que devolvem coleção interna. Risco baixo num mod de servidor de linha única; avaliar só nos registros globais (VC-DEBT-0001) |
| `USO_UNSAFE_STATIC_METHOD_SYNCHRONIZATION` (`ServerMemory:47,64,83`, `ProfessionDemand`, `GradeCrew`, `VillageStructures`) | 17 | [INFERÊNCIA] `synchronized` em método estático num mod que roda na thread do servidor. Mistura de estratégia: parte do estado estático tem trava e a maior parte não |
| `NP_NULL_ON_SOME_PATH` em `MineStepDown:180-215,403` | 7 | [HIPÓTESE] O campo `step` vira `null` em `:191` e `:348`, e é lido depois de chamadas que podem mudar o campo. `MineStepDown` aparece no registro de testes instáveis do CI de 24-11 [NÃO VERIFICADO nesta sessão]. Vale ler na fase 7 |
| `NP_NULL_ON_SOME_PATH` nas telas do Mod Menu (`ProfessionDetailScreen:94`, `ProfessionMenuScreen:45,52`) | 3 | [HIPÓTESE] Lado do cliente, sem NullAway |
| `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` | 15 | não triados um a um, ficam para a fase 7 |
| `URF_UNREAD_FIELD` em `CraftingWork:303` | 1 | [CONFIRMADO] É a guarda de imobilidade morta do artesão (VC-DEBT-0002) |
| `NM_CLASS_NOT_EXCEPTION` em `SupplyException` | 1 | [INFERÊNCIA] O nome sugere exceção, mas é um enum de motivos de suprimento. Só confunde quem lê |

## O que o Checkstyle diz de útil

| Regra | Qtde | Por que importa |
|---|---:|---|
| `UnusedImports` | 870 | [CONFIRMADO] Import sem uso de verdade (ex.: `ArrayList` e `Collections` em `ConstructionReach.java:5-6` só aparecem na linha do import). Sinal de código cortado sem limpar; nenhuma ferramenta do build reprova isso. VC-DEBT-0007 |
| `MagicNumber` | 1.168 | O projeto documenta constantes no javadoc; o número cru no meio do método é o que dificulta mudar uma regra (VC-DOC-0005 mostra constantes que mudaram sem o texto da regra) |
| `ParameterNumber` | 60 | métodos com mais de 7 parâmetros |
| `NeedBraces` | 80 | `if` sem chaves |

O resto (`LineLength`, `FinalParameters`, `Javadoc*`) é estilo Sun que o projeto não adotou e fica fora da dívida.

## Duplicação (CPD)

| Linhas | Onde | Leitura |
|---:|---|---|
| 30 | `DetourWalker.java:293` ↔ `MineStepDown.java:372` | mesma rotina de passo; uma correção num dos lados não chega ao outro |
| 25 | `BuilderWork.java:214` ↔ `CraftingWork.java:233` | laço de tick dos ofícios |
| 21–23 | `CactusPatch`, `ClayPatch`, `SandPatch`, `StonePatch`; `DirtPatch` ↔ `GrassPatch`; `SandNearWater` ↔ `WoodNearby` | família `*Patch` copiada; candidata a uma base comum |
| 22 | `PlayerClearedPlants.java:54` ↔ `PlayerGround.java:60` | dois registros do jogador com o mesmo esqueleto |
| 21 | `RoadIndex.java:421` ↔ `:477` | duplicação dentro da mesma classe |
| 18 | `PathObstacles.java:46` ↔ `TreeClearing.java:205` | |
| 14 | `HerdCandidates.java:22` ↔ `VillageAnimals.java:21` | |
| 11 | `BigHouseFoundation.java:226` ↔ `MaeSites.java:282`; `ProfessionDetailScreen` ↔ `ProfessionMenuScreen` | |

A duplicação é baixa. O padrão que se repete é a família `*Patch` (busca de recurso por bioma).

## Complexidade cognitiva: os 10 piores métodos

| Método | Complexidade |
|---|---:|
| `ShepherdHerding.step` (`:291`) | 65 |
| `MineCuts.nextCut` (`:45`) | 55 |
| `Corridor.plan` (`:146`) | 51 |
| `SitePreparation.clearTrees` (`:109`) | 49 |
| `LotLevel.flatGroundAt` (`:112`) | 49 |
| `ReachMap.step` (`:160`) | 48 |
| `GroundSmoothing.smoothWindow` (`:93`) | 46 |
| `TreeClearing.sweep` (`:109`) | 45 |
| `SmelterAdvance.smeltOnce` (`:73`) | 42 |
| `ChestPlacer.repairSlot` (`:156`) | 42 |

## Pontos quentes (mudança × complexidade)

Medição: `git log -M --numstat -- src/main/java`. **1.075 commits** mexeram em produção, e **479 (45%)** são de correção
(mensagem com `fix`, `P0.`, "corrige", "bug" ou "regressão"). `score` = commits × soma da complexidade ciclomática.

| # | Arquivo | Commits | Correções | Complexidade (soma / maior) | Arquivos de teste que citam |
|---:|---|---:|---:|---|---:|
| 1 | `fabric/work/BuilderWork` | 74 | 29 | 52 / 25 | 15 |
| 2 | `fabric/work/ShepherdHerding` | 28 | 20 | 111 / 48 | 6 |
| 3 | `fabric/work/SurfaceGatheringWork` | 32 | 13 | 95 / 19 | 2 |
| 4 | `fabric/work/RoadGraphRefresh` | 41 | 21 | 74 / 12 | 9 |
| 5 | `fabric/work/MinerWork` | 75 | 36 | 39 / 8 | 13 |
| 6 | `fabric/work/MineDigging` | 67 | 31 | 41 / 19 | 7 |
| 7 | `fabric/work/HousePlans` | 40 | 12 | 65 / 16 | 15 |
| 8 | `fabric/work/FarmerWork` | 42 | 19 | 61 / 16 | 12 |
| 9 | `fabric/work/ShepherdWork` | 34 | 16 | 72 / 17 | 3 |
| 10 | `fabric/event/VillageDetectionHandler` | 93 | 25 | 25 / 5 | 13 |
| 11 | `fabric/work/SmelterWork` | 42 | 17 | 53 / 14 | 5 |
| 12 | `fabric/integration/BuildSiteScanner` | 62 | 16 | 34 / 24 | 18 |
| 13 | `fabric/integration/BiomeConstructionSupply` | 28 | 14 | 75 / 13 | 10 |
| 14 | `fabric/work/ConstructionPlanner` | 75 | 22 | 28 / 13 | 16 |
| 15 | `fabric/work/StrandedEscape` | 28 | 13 | 74 / 11 | 6 |

O ranking completo está em `machine-readable/hotspots.csv`.

**Leitura** [INFERÊNCIA]:

- **O pastor é o ponto mais frágil.** Quatro classes (`ShepherdHerding`, `ShepherdWork`, `ShepherdPens`, `ShepherdFlock`)
  estão entre as 25 primeiras. Juntas somam o método mais complexo do mod (`ShepherdHerding.step`, cognitiva 65), o teste
  instável KF-012 e a fase `JUMP_OUT` sem prazo (VC-BUG-0009), com pouca citação em teste.
- **Mineiro e construtor mudam o tempo todo.** `MinerWork` e `MineDigging` somam 142 commits, 67 deles de correção.
  `BuilderWork` tem 74 commits, 29 de correção.
- **`SurfaceGatheringWork` (3º) é citado por só 2 arquivos de teste**, tem 500 linhas (VC-DEBT-0003) e complexidade 95.
- **O ciclo (`VillageDetectionHandler`, 93 commits) muda muito e é simples**: é ponto de costura, não de lógica.

## O que esta fase não cobriu (era a opção 🅲)

- revisão classe por classe dos 386 estáticos mutáveis;
- código morto além do que as fases 3 e 4 já acharam;
- triagem uma a uma dos 15 `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` e dos 68 `EI_EXPOSE_REP`.
