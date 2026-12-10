# Road to 1.0 — Testes: infraestrutura e instabilidade

Commit `5c807933` (auditoria feita com `HEAD` em `47cffa99`; `build.gradle`, `ci.yml` e `test_lab.py` lidos no estado da árvore de trabalho). Só leitura: nenhum Gradle, jogo ou alteração no GitHub foi executado. Dados de rodadas: `reports/test-runs/` (215 diretórios de execução, 05-11 a 01-12; fora do git) e `gh run list -L 40` (24-11 a 01-12).

## 1. Inventário

| Camada | Número | Fonte |
|---|---|---|
| Testes unitários JUnit 5 (`@Test`) | 1.927 em 291 arquivos de `src/test` (mais 35 `@ParameterizedTest`/`@RepeatedTest`/`@TestFactory`, não somados) | `grep -rn "@Test" src/test` |
| Propriedade jqwik (`@Property`) | 4 propriedades em 2 arquivos: `GradePlanProperties` (3), `HiringProperties` (1) | `src/test/java/com/villagecolony/core/` |
| ArchUnit e regras de estrutura | `ArchitectureRulesTest` 18 ocorrências de `@Test`/`ArchRule`; mais `DependencyRuleTest` 5, `ConversionBoundaryTest` 3, `FileSizeRuleTest` 1, `GameTestBatchRuleTest` 1, `GameTestRegistryTest` 1, `ModMetadataTest` 2 | `src/test/java/com/villagecolony/architecture/` |
| GameTests (`@GameTest`) | 1.309 métodos em 338 classes; 338 entradas em `fabric-gametest` de `src/gametest/resources/fabric.mod.json` (CI: "337 de 338 classes" com `gametestAudit=skip`) | `src/gametest/` |
| Python | 35 arquivos `tests/test_*.py`, 219 `def test_` | `python -m unittest discover -s tests` |

`ArchitectureRulesTest` tem 6 `@Test` e 12 outras ocorrências do termo `ArchRule` (campos); não há `@ArchTest`. O total de regras ArchUnit exato é [NÃO VERIFICADO]; o 18 é contagem de texto.

### Tarefas Gradle de teste (`build.gradle`)

| Tarefa | O que é | Observação |
|---|---|---|
| `test` | JUnit Platform, com `fabric-loader-junit`; `finalizedBy jacocoTestReport` | entradas incluem `src/gametest`, `src/main/java`, `src/main/resources` (testes leem fonte) |
| `propertyTest` | `includeEngines 'jqwik'`, sem `fabric-loader-junit` | entra no `check` e no `build` |
| `runGametest` | servidor Fabric de teste; JaCoCo aplicado; `doFirst` apaga `build/gametest/world`; `finalizedBy jacocoGametestReport` | `-PgametestOnly=...` filtra classes |
| `gametestAudit` | não é tarefa: é propriedade `-PgametestAudit=skip|include|only` (padrão `skip`). Só a classe `ConstructionSupplyAuditGameTest` é auditoria | trecho de `processGametestResources` |
| `pitest` | plugin `info.solidsoft.pitest` 1.19.0 | ver abaixo |
| `jacocoTestReport`, `jacocoGametestReport` | relatórios XML+HTML | sem `jacocoTestCoverageVerification`: JaCoCo não tem limiar |
| `check` | depende de `propertyTest`; PMD de complexidade só relatório (`ignoreFailures = true`) | NullAway/Error Prone com `-Werror` no compile |

PIT: `targetClasses = ['com.villagecolony.core.*']`, `targetTests = ['com.villagecolony.core.*']`, exclui `ServerMemoryRegistrationTest`, `threads = 4`, `mutationThreshold = 85`, análise incremental ligada. JaCoCo: nenhum limiar de cobertura configurado.

## 2. Sentinela × CI

Sentinela (`scripts/test_lab.py`, `PROFILES`):

| Perfil | Suites |
|---|---|
| `quick` | `test`, `propertyTest` |
| `fast` | `test`, `propertyTest`, `runGametest --rerun-tasks` |
| `full` | `fast` + `runGametest --rerun-tasks -PgametestAudit=only` + `pitest` |
| `longo` | `scripts/biome_sim.py` (3 dias, 3 biomas) + `scripts/sim_gate.py` contra `docs/testing/sim-baseline.json` |

CI (`.github/workflows/ci.yml`, job único `Build and test`, `ubuntu-latest`, timeout 75 min):

| Passo | CI | Sentinela |
|---|---|---|
| `git diff --check HEAD^1 HEAD` | sim | não |
| `python -m unittest discover -s tests` | sim | não (só o `rule_coverage` e o manifesto de cobertura do Sentinela antes de rodar) |
| `./gradlew build --rerun-tasks` (unit + propertyTest + ArchUnit + Error Prone/NullAway + PMD) | sim | `test` e `propertyTest` sem `build`: não roda Error Prone/NullAway nem `check` completo [NÃO VERIFICADO se `test` já compila com `-Werror`; `compileJava` roda em ambos] |
| `runGametest --rerun-tasks` | sim (1 vez) | `fast`, `full` (1 vez por tentativa; `--repeat N` repete) |
| Auditoria (`-PgametestAudit=only`) | só em PR, `main` e dispatch (2ª execução do servidor) | só em `full` |
| `pitest` | só em PR, `main` e dispatch | só em `full` |
| Simulação longa e `sim_gate` | não | só em `longo` |
| Upload de JaCoCo, PIT, PMD, JARs | sim | artefatos copiados para `reports/test-runs/` |

Repetição de GameTest: o CI roda a bateria 1 vez, mais 1 vez só da auditoria (2 servidores, 1 bateria completa). Como `build --rerun-tasks` não inclui `runGametest`, não há repetição da bateria completa. `.github/workflows/release.yml` existe e não foi lido [NÃO VERIFICADO].

Tempos:
- CI verdes (`gh run list`, 13 sucessos): 18,9 a 58,3 min; mediana ~31,9 min. O comentário do `ci.yml` cita ~32 min para verdes de 25-11. O PIT de PRs falhou em 24–26 min de build no `45945574125` etc. (ver seção 3).
- Sentinela `fast` (223 rodadas locais): `unit` média 35,1 s (máx 126,1), `propertyTest` 5,3 s, `runGametest` média 174,3 s (máx 393,0). Última `fast` em `5c807933`: unit 101,1 s, property 50,5 s, gametest 255,8 s (FAIL).
- `longo`: `sim` 824 s média (2 rodadas); `sim-gate` 1 PASS e 1 FAIL.
- `full` completo nunca terminou localmente: 1 rodada em curso (`20261202T021923Z`, só `unit` 82,7 s e `property` 3,4 s). `gametest-audit` e `mutation` nunca rodaram na Sentinela.

Diferenças de cobertura entre os dois:
- O CI roda o que a Sentinela não roda: testes Python, `git diff --check`, `build` completo (ArchUnit, NullAway, PMD), upload de relatórios.
- A Sentinela roda o que o CI não roda: perfil `longo` (simulação e comparação com a linha de base), `--repeat N`, recorte `--only`/`-PgametestOnly`, métricas de CPU/RAM.
- Ambos rodam `test`, `propertyTest`, `runGametest`, auditoria e PIT (a Sentinela só no `full`).
- `push` em branch não roda CI (só `main`, PR e dispatch). `pitest` e a auditoria não rodam em push de branch, mas rodam na `main`.

## 3. Instabilidade

### 3.1 Método

Parse de 218 `build/gametest-report.xml` em 215 diretórios de rodada (05-11 a 01-12). Chave: método do `testcase`; falha = filho `failure` ou `error`. Há 151 relatórios "de bateria inteira" (≥1.100 casos) e 67 parciais (6 a 1.0xx casos, de `-PgametestOnly`), dos quais 42 têm falha: execuções focadas em teste que já falhava, o que inflaciona a taxa. As duas colunas separam isso.

Relatórios de bateria inteira: 35 com falha, 116 limpos. Distribuição de falhas por bateria: 0 falhas em 116, 1 em 25, 2 em 8, 4 em 2 (`20261112T195607Z`, `20261120T191812Z`). Total de testes que falharam alguma vez: 45; casos de falha somados: 120.

### 3.2 Os 15 mais instáveis

Taxa = falhas / rodadas em que o teste apareceu. "Todas" inclui os 67 relatórios parciais; "Inteira" só os 151.

| # | Teste (`Classe.método`, minúsculo no relatório) | Todas (falhas/rodadas) | Inteira (falhas/rodadas) | KF |
|---|---|---|---|---|
| 1 | `groundpickupgametest.workercollectswhilewalkingpast` | 19/203 (9,4%) | 1/151 (0,7%) | KF-011 |
| 2 | `penaccessgametest.animalswalkinthrougheachofthefourgates` | 15/207 (7,2%) | 6/151 (4,0%) | KF-012 |
| 3 | `pentethergametest.theanimalwalksfromasideledgethroughthegate` | 11/54 (20,4%) | 0/40 (0,0%) | sem KF |
| 4 | `shepherdroundgametest.theshepherdsetsasideastrayhecannotreach` | 6/84 (7,1%) | 6/83 (7,2%) | sem KF |
| 5 | `shepherdgametest.theshepherdshearsoverthefencewithoutgoingin` | 5/163 (3,1%) | 4/111 (3,6%) | KF-015 |
| 6 | `shepherdgametest.theshepherdonlyshearsafterreachingthesheep` | 5/52 (9,6%) | 1/40 (2,5%) | sem KF |
| 7 | `pentethergametest.waitingatthegatereplacestheoldfetchdestination` | 5/55 (9,1%) | 0/40 (0,0%) | sem KF |
| 8 | `penaccessgametest.atiedanimalgoestothepen` | 3/207 (1,4%) | 3/151 (2,0%) | sem KF |
| 9 | `shepherdroundgametest.ananimalinsideaknownpenisnotastray` | 3/84 (3,6%) | 3/83 (3,6%) | sem KF |
| 10 | `pentethergametest.startingentryclearstheshepherdspreviousdestination` | 3/55 (5,5%) | 0/40 (0,0%) | sem KF |
| 11 | `minergametest.anarchtheownerbrokeisnotraisedagain` | 2/203 (1,0%) | 1/151 (0,7%) | sem KF |
| 12 | `minergametest.theminemouthgetsthegateandnochest` | 2/203 (1,0%) | 1/151 (0,7%) | sem KF |
| 13 | `minergametest.theminemouthgetsthegatecenteredonit` | 2/203 (1,0%) | 1/151 (0,7%) | sem KF |
| 14 | `shepherdpensgametest.eachspeciesgetsitsownpen` | 2/167 (1,2%) | 0/115 (0,0%) | KF-013 |
| 15 | `shepherdgametest.thewoolleavesthesheepandthesheepstays` | 2/215 (0,9%) | 2/151 (1,3%) | sem KF |

Leitura:
- Em bateria inteira, o topo real é `shepherdroundgametest.theshepherdsetsasideastrayhecannotreach` (7,2%), `penaccessgametest.animalswalkinthrougheachofthefourgates` (4,0%), `shepherdgametest.theshepherdshearsoverthefencewithoutgoingin` (3,6%) e `shepherdroundgametest.ananimalinsideaknownpenisnotastray` (3,6%).
- Tudo no topo é pastor, cercado ou animal. `PenTetherGameTest` aparece só nos relatórios parciais, ou seja, é um teste que foi sendo depurado, não que cai na bateria inteira.
- Outros com 1 falha em bateria inteira: `villagerrulesgametest.thejumpcheckstheceiling` (2/147), `biomeblueprintsgametest.thetaigalargepenhassprucefencesandtheoakonestillstands` (2/127, KF-014), `entrancesatthedoorgametest.thestepinfrontofthedoorisnotofferedforpaving` (2/132), `bedteleportgametest.fiveattemptsintheplacesendthevillagertobed` (1/151), `roadrulesgametest.anoldfarmringleavesthegraphandtheground` (1/138), `buildergametest.theprojectthatranoutofmaterialwakeswhenthechestisfilled` (1/203, KF-016).
- Mensagens típicas: "a vaca não entrou andando pelo portão", "o desgarrado não é candidato", "a ovelha do cercado continua lanuda: o pastor não tosquiou de fora", "a terra recolhida deve chegar ao baú". São falhas de comportamento em tempo limitado, não de montagem do cenário.

### 3.3 Cruzamento com `STATE.md` e `known-failures.md`

`STATE.md` (seção "Instáveis declarados") lista cinco:

| STATE.md | Taxa declarada | Taxa medida aqui (bateria inteira) |
|---|---|---|
| `GroundPickupGameTest.workerCollectsWhileWalkingPast` (KF-011) | 23% das baterias inteiras (histórico local) | 0,7% (1/151); 9,4% (19/203) contando parciais. Caiu muito desde o registro, ou a medição anterior era de outro período. |
| `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates` (KF-012) | 12% | 4,0% (6/151). Última `fast` em `5c807933` falhou nele. |
| `ShepherdPensGameTest.eachSpeciesGetsItsOwnPen` (KF-013) | 1 em 3 baterias de 13-11 | 0/115 em bateria inteira (2/167 contando parciais). Provavelmente resolvido. |
| `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands` (KF-014) | 1 em 3 baterias de 13-11 | 2/127 (1,6%). |
| `LumberjackGameTest.theStallGuardReturnsTheTaskAndForgetsTheTree` (KF-004) | caiu no CI da `main` | 0 falhas nos 151 relatórios locais. |

Não estão em `STATE.md` e deveriam entrar como candidatos a "instável declarado": `shepherdroundgametest.theshepherdsetsasideastrayhecannotreach` (7,2%, o mais alto em bateria inteira), `shepherdroundgametest.ananimalinsideaknownpenisnotastray` (3,6%), `penaccessgametest.atiedanimalgoestothepen` (2,0%), `shepherdgametest.thewoolleavesthesheepandthesheepstays` (1,3%). `KF-015` (tosquia por vizinhança de lotes) existe em `known-failures.md` mas não está na tabela do `STATE.md`; o teste dele aparece em 5.
Outros KF-* em `docs/behavioral-tests/known-failures.md`: KF-016 (builder, 1 queda no CI), KF-010/009/008 (mineiro e pastor, uma queda cada), KF-007/006/005 (cai em bateria inteira, ABERTO nas notas de 21–22-10), KF-003, KF-002. Não verifiquei o status final de KF-005 a KF-010 [NÃO VERIFICADO].

A taxa de bateria inteira "limpa" é 116/151 = 76,8%: uma em cada 4,3 baterias locais traz pelo menos um vermelho. Na Sentinela `fast` a suite `gametest` foi FAIL em 82 de 223 rodadas (36,8%), incluindo runs focadas e rodadas com código em edição, então não é taxa de flakiness pura.

### 3.4 CI recente (`gh run list -L 40`, 24-11 a 01-12)

Conclusões: 23 `failure`, 13 `success`, 4 `cancelled` (as canceladas são `cancel-in-progress` do `concurrency`).

Causas, para as rodadas lidas com `gh run view --log-failed`:

| Run | Data / ramo | Causa |
|---|---|---|
| `46684546600` | 01-12 `docs/jogo-0155-drlab8` | `Check whitespace` (`git diff --check`): espaço no fim de linha em `docs/testing/relatorios/jogo-20261127-1409.md` |
| `46684126386` | 01-12 mesmo ramo | idem |
| `45945574125` | 27-11 `ci/tempo-do-pit` PR | `:pitest` reprovado: "Mutation score of 84 is below threshold of 85" (26 min 35 s) |
| `45942000952` | 27-11 mesmo PR | `:pitest`: "Mutation score of 83 is below threshold of 85" (25 min) |
| `45940842140` | 27-11 `main` push | `:pitest` reprovado (24 min 3 s); o placar não foi lido nas linhas filtradas [NÃO VERIFICADO] |
| `45935980964` | 27-11 `fix/areia-que-cai` PR | `Check whitespace`: `docs/testing/relatorios/jogo-20261125-1320.md` |
| `45539066485` | 25-11 `fix/pulo-grande-todo-tique` PR | `:test`: `GameTestRegistryTest > everyGameTestClassIsRegisteredAndEveryEntryExists()` (`AssertionFailedError` em `GameTestRegistryTest.java:45`); 1.886 testes, 1 falho |
| `45538913634` | 25-11 mesmo PR | `Check whitespace`: `Development-Log.md:12676: new blank line at EOF`, saída 2 |
| `45523594767` | 25-11 mesmo PR | `:runGametest`: "2 required tests failed" |
| `45514293359` | 24-11 mesmo PR | `:runGametest`: "1 required tests failed" |
| `45505456028`, `45503264287`, `45499414598` | 24-11 `main` e outros | `:runGametest`: 2, 2 e 4 testes obrigatórios falharam |

Nomes dos testes que derrubaram `45523594767`, `45514293359`, `45505456028`, `45503264287` e `45499414598`: [NÃO VERIFICADO]. O log filtrado do `gh run view --log-failed` não imprime o nome do teste nas linhas que pude isolar em 3 tentativas de filtro; o `actions/upload-artifact` de falha guarda `build/gametest-report.xml`, que não foi baixado (nada que altere o GitHub, mas baixar artefato exige pedido explícito).

Resumo das 14 falhas listadas: 4 foram verificação de espaços em branco de documento, 3 foram o limiar do PIT (84/83 contra 85, mais a `main` sem placar lido), 1 foi o `GameTestRegistryTest` e 5 foram `runGametest` com 1 a 4 testes obrigatórios vermelhos, sem nome lido. Nenhuma falha de GameTest de comportamento com nome verificado nesta amostra. O `ci.yml` registra que o PIT do PR #114 foi cancelado aos 45 min e que o timeout subiu para 75; a ligação entre isso e o ramo `ci/tempo-do-pit` é inferência [NÃO VERIFICADO].

## 4. Ordem e paralelismo

- **Lotes.** Há 862 `batchId` distintos para 1.309 `@GameTest`; nenhum teste sem `batchId` (0 em `defaultBatch`) e 712 lotes com 1 teste só. Os maiores: `work_materials` (19), `worker_equipment` (16), `builder_materials` (15), `road_extension` (13). O próprio comentário de `GameTestBatchRuleTest.java` diz que "os testes de um lote rodam juntos no mesmo mundo". O vanilla 1.21.1 executa os testes de um lote em paralelo no mesmo servidor; não abri a fonte Yarn para citar a classe [NÃO VERIFICADO na fonte]. A memória do projeto ("lotes rodam em paralelo", `flaky-gametests-2026-11-14`) confirma.
- **Isolamento do estado global.** `GameTestBatchRuleTest` obriga que qualquer teste cujo corpo chame `setTimeOfDay`, `.clearAll()`, `shorten…To(`, `WORKERS.clear` ou `COLONIES.clear` rode em `batchId` próprio. Limite declarado no javadoc: lê só o corpo do método anotado; o que um auxiliar faz por ele não é visto.
- **`ServerMemory.resetAll`.** É chamado só em `ServerLifecycleHandler.java:80` e `:274` (início e fim do servidor). **Não é chamado entre GameTests**; `grep` em `src/gametest` por `ServerMemory` e `resetAll` não acha nada. Cada teste limpa o que precisa por conta própria: 53 arquivos de `src/gametest` chamam `.clearAll()`. Os `clearAll()` estáticos estão em `ColonyAbandonment`, `ColonyEdits`, `AdvanceStock` e outros de `core`. A memória estática entre baterias é limpa por novo mundo (`doFirst { delete build/gametest/world }`) e por lote único.
- **Relógio global.** 27 arquivos e 100 ocorrências de `setTimeOfDay` em `src/gametest`. A regra acima os isola em lote próprio, mas o mundo é o mesmo: um lote com `setTimeOfDay` altera a hora para os lotes seguintes se não restaurar [NÃO VERIFICADO se há restauração]. A memória `gametest-relogio-global-e-relatorio-velho` e o PR `fix/relogio-global-gametests` (25-11, verde) tratam do tema.
- **Gradle:** `org.gradle.parallel=true` em `gradle.properties`; relevante para a Sentinela só se tarefas rodarem juntas (a Sentinela chama uma por vez, sequencial). `threads = 4` no PIT.
- **Teste que depende de ordem entre arenas:** `KF-006` documenta que acrescentar classes mudou o arranjo das arenas e fez um teste cair. O vizinho é a hipótese de causa (`runCycleNow`, baús vizinhos). O registro continua ABERTO nas notas lidas.

## 5. Cobertura PIT e JaCoCo dos relatórios locais

- **PIT:** não há `build/reports/pitest` em nenhum diretório de `reports/test-runs/`. Nenhum dado local. O CI mediu 83–84% (< 85) nas rodadas `45942000952` e `45945574125` de 27-11 e o placar era 88% em 30-09 (comentário do `ci.yml`). Placar do último PIT verde: [NÃO VERIFICADO].
- **JaCoCo da bateria de GameTest** (`reports/test-runs/20261201T165745Z/artifacts/attempt-01-gametest/build/reports/jacoco/gametest/jacocoGametestReport.xml`, commit `5c807933`):
  - Instruções 81,4% (181.486 cobertas, 41.620 perdidas); ramos 68,6% (17.825 e 8.150); linhas 81,2% (32.063 e 7.439); métodos 85,0% (6.332 e 1.119); classes 978 cobertas e 64 perdidas.
  - Por pacote (linhas): `core` 85,0%, `fabric` 82,1%, `data` 57,5%.
- **JaCoCo só dos unitários** (`reports/test-runs/20261126T204416Z/artifacts/attempt-01-unit/build/reports/jacoco/test/jacocoTestReport.xml`): linhas 27,1% (10.625 cobertas, 28.519 perdidas), ramos 20,1%. Os unitários mal tocam `fabric`, como o comentário do `build.gradle` já diz.
- Sem limiar JaCoCo configurado; o único limiar numérico em teste é o PIT em 85%.

## 6. Pontos abertos

- Nomes dos GameTests que derrubaram as 5 rodadas de 24–25-11 do CI: [NÃO VERIFICADO].
- Placar do PIT na `main` (`45940842140`): [NÃO VERIFICADO].
- Número exato de regras ArchUnit e status final de KF-005 a KF-010: [NÃO VERIFICADO].
- Restauração do relógio (`setTimeOfDay`) ao fim dos lotes: [NÃO VERIFICADO].
- `release.yml` não lido.
- Classe Yarn que paraleliza lotes: [NÃO VERIFICADO na fonte].
