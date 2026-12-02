# Testes que faltam para provar as descobertas

Commit `5c807933`. Só especificação: nenhum teste foi escrito, nada foi rodado (Gradle ocupado por outra bateria).
Fonte das descobertas: [08-FINDINGS.md](../08-FINDINGS.md). Fonte dos cenários: `conflicts/*.md` (campo "Teste necessário"),
`states/*.md`, `modules/*.md` §9 e `docs/PATTERNS.md`.

**Legenda.** U = unitário (`src/test`, sem Minecraft). P = propriedade (jqwik). GT = GameTest (`src/gametest`).
Custo: P ≤ 1 h, M meio dia, G ≥ 1 dia. "Falha hoje" = o teste deve ficar vermelho com o código de `5c807933`.
"Caracterização" = o teste passa hoje e congela um comportamento escolhido; vira vermelho se alguém mudar sem decidir.

**Armadilhas do projeto que valem para todo GT daqui** (`docs/PATTERNS.md`, memória do projeto):
- `runCycleNow` adota a arena vizinha: use `ColonyFixture.colonyAt(context, centro)` e `withoutForeignBuildings`, e apague o relatório antigo.
- Aldeão de teste com IA ligada invade o vizinho: `setAiDisabled(true)` e `discard()` no `finally`.
- Relógio global: ao mudar o expediente, use `Arena.holdWorkTime(context, tempo)`; o ciclo da colônia (600 ticks) re-reserva a tarefa que o teste acabou de soltar (KF-001).
- `findPathTo` logo após `spawnEntity` devolve `null`: espere pousar antes de pedir caminho.
- `Map.copyOf`/`Set.copyOf` apagam a ordem; teste de ordem não pode usar `Set.of` como oráculo.
- Teste sem condição possível passa vazio: cada GT daqui deve afirmar que a pré-condição existe (ex.: a obra está mesmo em `WAITING_RESOURCES`) antes da asserção que falha.

---

## S2

### VC-BUG-0001 — Obra recusada depois de nivelar deixa o terreno alterado
- **Existe?** Parcial. `FoundationPreparationGameTest.java:245,252,279` testa só o texto da recusa, nunca o terreno depois. `LotTerraformGameTest` cobre o nivelamento aceito. Nada compara o mundo antes e depois de uma recusa (CF-ESP-03 confirma a ausência).
- **Tipo:** GT.
- **Arena:** chão de terra 24×24 com uma lombada de 2 blocos no lote; vela e tocha soltas no lote; lote que passa no `LotLevel` mas reprova em `FoundationPreparation.refusal` (use o caso `oneAbove` de `FoundationPreparationGameTest:245`). Colônia por `ColonyFixture`, sem obra aberta.
- **Ação:** chamada direta a `SiteOpening.openPlanned(world, colony, site, project, 1, "test")` (package-private: o teste mora em `fabric.work`). Não usar `runCycleNow`.
- **Asserção:** retorno `Optional.empty()` **e** o hash dos blocos da caixa do lote (mais o anel de 1 bloco) é igual ao de antes da chamada, e velas/tochas continuam lá. Falha hoje: `LotClearance.clearLightDecor` e `LotTerraform.level` rodam em `SiteOpening.java:262,267`, antes das recusas `:280,:290`.
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/SiteOpeningRefusalGameTest.java` (novo; vizinho de `StripLotOpeningGameTest`).

### VC-BUG-0002 — Tarefa reservada por aldeão em chunk descarregado fica presa
- **Existe?** Não. `WorkerLossGameTest` cobre aldeão morto, não ausente; `WorkTime.sample` (`:113-125`) só marca `Badge.OFF` quando `world.getEntity` é nulo. Nenhum teste cita descarga (única ocorrência de "unloaded" é `ChestPlacerGameTest`).
- **Tipo:** GT. Descarga real de chunk não é reproduzível na arena; usar `villager.discard()` como "entidade ausente".
- **Arena:** colônia com um fundidor com baú e uma tarefa `SMELT` reservada e iniciada por ele; um segundo fundidor livre.
- **Ação:** `discard()` do aldeão dono; avançar `tickGameTestServer`/`context.runAtTick` por 2 × `TaskProgressWatch.LIMIT` (6.000 ticks = 300 s) com `holdWorkTime`. Não chamar `runCycleNow` (adota vizinho).
- **Asserção:** `VillageColonyMod.TASKS.assignedTo(ownerId).isEmpty()` e a tarefa volta a `OPEN`, de modo que o segundo fundidor a pega. Falha hoje: nada solta (`IdleWatch`, `TaskProgressWatch` e `WorkStall` só varrem aldeão que tica). **[NÃO VERIFICADO]** o prazo certo é decisão: o 08 não diz em quanto tempo a tarefa deve voltar; o teste usa 6.000 ticks como proposta.
- **Custo:** M (G se o autor quiser descarga real com ticket de chunk).
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/AbsentOwnerReleaseGameTest.java`.

### VC-BUG-0009 — `JUMP_OUT` do pastor sem prazo
- **Existe?** Parcial. `PenTetherGameTest.java:193` só observa que a fase `JUMP_OUT` acontece. Nenhum teste monta cerca sem travessia (`FencedIn.isVaultable`). `PenEscape.java:185` pula quem conduz (`isHerding`).
- **Tipo:** GT (molde: `PenTetherGameTest.java:60-90`, que monta `ShepherdHerding.Herd` à mão).
- **Arena:** curral 5×5 de cerca alta (muro de 3 blocos livres acima, nenhuma travessia vaultável) com portão fechado; pastor com IA desligada **dentro** do curral; vaca fora.
- **Ação:** `herd.phase = JUMP_OUT`, `herd.pen = pen`; chamar `ShepherdHerding.step(world, shepherdId, herd)` a cada tick por 600 ticks (`context.runAtEveryTick` ou laço em `tickLimit = 700`).
- **Asserção:** em ≤ 600 ticks `ShepherdHerding.isHerding(shepherdId)` é falso (abortou) **ou** o pastor está fora de `pen.reach()`. Falha hoje: `step` devolve `!cross(...)` para sempre (`ShepherdHerding.java:302-304`) e `ShepherdDelivery.cross` só tenta a cada 80 ticks sem teto.
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/ShepherdJumpOutDeadlineGameTest.java`. Usar `batchId` próprio (não dividir lote com `PenAccessGameTest`: KF-012 / VC-TEST-0001).

### VC-BUG-0018 — Obra em `WAITING_RESOURCES` nunca sai; colônia para de construir
- **Existe?** Parcial. `WaitingWorkPatienceTest` (U, 2 métodos) cobre só o relógio; `MaePatienceGameTest` e `BuildProgressGameTest` não enchem os baús. Nenhum teste esgota o "aparecer".
- **Tipo:** GT.
- **Arena:** colônia com baú de construtor **cheio** de pedra (todas as 27 casas, itens que a obra não usa) e baú comunitário cheio; obra aberta em `WAITING_RESOURCES` pedindo um item sem rota física (ex.: `minecraft:stone_bricks` no deserto, ver VC-FEATURE-0006).
- **Ação:** chamar `ConstructionSupplyDispatches` (a passada do ciclo) `DISPATCHES_BEFORE_STOCKING + 3` vezes; depois `WaitingWork.stalledFor`/avanço do relógio de `PatienceClock` além do limite e `WaitingWork.giveUpIfStalled(world, colony, project)`.
- **Asserção:** primeiro a pré-condição (`state == WAITING_RESOURCES`, baús sem espaço). Depois: após o prazo, `giveUpIfStalled == true` **ou** `CONSTRUCTIONS.openOf(colony)` está vazio **ou** um ofício liberou espaço. Falha hoje: `stock` devolve `false` (`BiomeConstructionSupply.java:341-349`) e `giveUpIfStalled` termina em `return false` (`WaitingWork.java:150-192`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/WaitingWithFullChestsGameTest.java`.

### VC-BUG-0019 — Recusa do `SiteOpening` não é guardada
- **Existe?** Não para este caso. `LotRefusalsDayTest` (U) cobre o relatório do dia das recusas do scanner; `LotTypeRefusalsGameTest` cobre recusa por tipo. Nenhum cobre a recusa pós-nivelamento.
- **Tipo:** GT (reaproveita a montagem de VC-BUG-0001).
- **Arena:** a mesma do VC-BUG-0001, com um único lote candidato.
- **Ação:** chamar o planejador (`ConstructionPlanner` pelo caminho que `StripLotOpeningGameTest.java:42` usa) duas vezes seguidas com o mesmo lote.
- **Asserção:** na 2ª chamada o lote **não** é escolhido de novo (nenhum `LotTerraform.level` roda: contagem de entradas do `EditLedger`/`BlockJournal` não cresce) e o motivo aparece em `LotRefusals`. Falha hoje: nada lembra a recusa (`SiteOpening.java:262-291`, `RoadIndex.java:243-257`).
- **Custo:** M.
- **Arquivo:** o mesmo `SiteOpeningRefusalGameTest.java` do VC-BUG-0001 (segundo método).

### VC-CONFLICT-0005 — "O natural nunca aparece" não está ligado
- **Existe?** Parcial e enganoso. `NaturalSupplyGameTest.java:20-32` testa só a função pura `isNatural`; nenhum teste liga a função ao despacho. O comentário de `BiomeConstructionSupply.stock` (`:~327`) diz "Natureza também, desde 2026-10-03", ou seja, o comportamento pode ser escolhido: **decisão do autor (D)**.
- **Tipo:** GT; **caracterização** do comportamento atual, e vira teste de falha se o autor mantiver a ADR-028 §5 / ADR-034 §9.
- **Arena:** obra `WAITING_RESOURCES` pedindo um item para o qual `isNatural(item)` é verdadeiro (um da lista de `NaturalSupplyGameTest:24`) sem rota no bioma; baús com espaço.
- **Ação:** `ConstructionSupplyDispatches` `DISPATCHES_BEFORE_STOCKING + 1` vezes.
- **Asserção (ADR vale):** `ColonyChests.countIn(chests, itemNatural) == 0`. Falha hoje (o item aparece). **Asserção (autor aceita o aparecer):** a mesma linha com `> 0` e um comentário com a ADR nova.
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/gametest/NaturalSupplyGameTest.java` (novo método ao lado).

### VC-CONFLICT-0011 — Regras de rua dependem do modo
- **Existe?** Não. `RoadGraphModeTest` (U) só testa `parse` e cor. `GraphStabilityTest` cobre a trava de 10 dias só no modo atual. `VC-TEST-0003`: nenhum teste compara os modos.
- **Tipo:** U de caracterização (matriz modo × regra), em `fabric.work` porque `RoadGraphBuilds.build` é package-private (`RoadGraphBuilds.java:53`).
- **Arena:** nenhum mundo: monta `RoadGraphBuilds.Input` com um `previous` e uma aresta que muda de traçado, com `today` a 3 dias da última leitura.
- **Ação:** `RoadGraphBuilds.build(mode, in)` para `ATUAL`, `REGIOES`, `VIZINHANCA` com a mesma entrada.
- **Asserção:** `ATUAL` mantém a aresta antiga (trava 225/306; passa hoje). Para `VIZINHANCA` o teste afirma o que a ADR-065 etapa 4 decidir: se a trava deve valer, falha hoje porque o ramo `VIZINHANCA` não a aplica (`RoadGraphBuilds.java:53`). Tabela de quem aplica cada regra (225, 306, 234, 388–390) congelada como `assertEquals(Set.of(...), rulesApplied(mode))`.
- **Custo:** M.
- **Arquivo:** `src/test/java/com/villagecolony/fabric/work/RoadGraphModeRulesTest.java`.

### VC-CONFLICT-0012 — Fusão deixa duas obras abertas
- **Existe?** Parcial. `ColonyMergeTest.java:139-153` (`theOpenBuildOfTheAbsorbedColonyKeepsGoingUnderTheSurvivor`) só cobre **uma** obra aberta (a da absorvida). O caso das duas abertas não existe (CF-ESP-11, CF-SAVE-01).
- **Tipo:** U.
- **Arena:** `ColonyMergeTest` existente: `small` e `big`, cada uma com `ConstructionProject.plan(...)` registrado com `register`.
- **Ação:** `merge(small, big)`.
- **Asserção:** `constructions.all().stream().filter(p -> p.state().isOpen() && p.colonyId().equals(big.id())).count() <= 1`. Falha hoje: `ColonyMerge.java:103-104` troca só o dono e a contagem é 2. Segundo método: `copyToSavedData` → recarregar → nenhuma obra aberta some em silêncio (`pendingOf` + `openOf` somam 2). A decisão de qual obra sobrevive é do autor; o teste aceita "uma fecha, a outra segue" desde que a soma de abertas seja ≤ 1 e a outra apareça no log de fusão.
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/core/coordination/ColonyMergeTest.java` (+ um caso em `ConstructionSaveTest`).

### VC-CONFLICT-0017 — `ItemStock` come o cru da obra em `BUILDING`
- **Existe?** Parcial. `BuildReserveGameTest.java:37-43` cobre o caminho `CraftingSteps.java:196` (laje com 10 e 30 pedregulhos), mas não passa por `ItemStock`. `ItemStockGameTest` (4 métodos) nunca abre obra.
- **Tipo:** GT.
- **Arena:** colônia com carpinteiro/pedreiro com baú; obra em `BUILDING` com blueprint que pede 40 `cobblestone` ainda por pôr; baú com exatamente 40 pedregulhos; peça de estoque (laje de pedregulho) abaixo da reserva `StockReserve`.
- **Ação:** `ItemStock.openOrders(world, colony)` e depois `ItemStock.step` até a ordem fechar (padrão de `ItemStockGameTest.java:85`, `tickLimit = 400`).
- **Asserção:** pré-condição `project.state() == BUILDING`. Depois `ColonyChests.countIn(chests, COBBLESTONE) >= 40` (a obra não perde). Falha hoje: só `buildWaits` (`WAITING_RESOURCES`) cede a bancada (`ItemStock.java:104-108,130,161`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/ItemStockGameTest.java` (novo método).

### VC-CONFLICT-0018 — Baú nomeado é adotado; alívio mexe em baú do jogador
- **Existe?** Não. `ProfessionChestOverflowGameTest` (8 métodos) nunca nomeia baú; `VillageChestsGameTest` cobre o nome do lado do `VillageChests`, não do `ChestScanner`.
- **Tipo:** GT, dois métodos.
- **Arena (a):** cama de aldeão sem ofício, baú simples a 2 blocos na mesma sala, `setCustomName("Meu tesouro")` (usar `BlockEntity.setCustomName` via `ChestBlockEntity`).
- **Ação (a):** `ChestScanner.freeChestFor(world, villager, storages, Optional.empty())`.
- **Asserção (a):** `Optional.empty()`. Falha hoje: `findFreeChest` (`ChestScanner.java:227-285`) não testa o nome.
- **Arena (b):** baú nomeado cheio (27 slots) dentro da caixa da vila, e um baú de ofício.
- **Ação (b):** `ProfessionChestOverflow.relieve(world, villageChests, ...)` e `measureFullness`.
- **Asserção (b):** o inventário do baú nomeado é idêntico (hash dos 27 slots) e ele não conta em `measureFullness`. Falha hoje se o baú entrar em `publicChestsOf` (`ProfessionChestOverflow.java:172-178`). Baú **sem** nome do jogador fica fora do teste: é VC-FEATURE-0001 (D).
- **Custo:** M (dois métodos).
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/integration/ChestScannerNamedChestGameTest.java` e `fabric/event/ProfessionChestOverflowGameTest.java`.

### VC-FEATURE-0002 — Modo de ruas padrão é `atual`
- **Existe?** Não. Ninguém afirma o padrão: `GraphModeSavedData.java:19` (`mode = ATUAL`) não tem teste (`RoadGraphModeTest` não cita a classe de save).
- **Tipo:** U de caracterização (D).
- **Arena:** nenhuma; `GraphModeSavedData.readNbt(new NbtCompound(), null)` (ou o construtor via factory do `TYPE_DATA`).
- **Ação:** ler um save vazio e um save com `mode = "vizinhanca"`.
- **Asserção:** `mode() == ATUAL` hoje (caracterização; deixa o padrão deliberado). Se o autor decidir `VIZINHANCA` na ADR-065 etapa 4, o mesmo teste vira `== VIZINHANCA` e **falha hoje**. Segundo caso: round-trip grava e lê cada um dos 3 modos.
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/data/save/GraphModeSavedDataTest.java` (novo).

### VC-FEATURE-0006 — 9 de 34 construções só param em pé pelo "aparecer"
- **Existe?** Parcial, e não pega. `StructureCoverageGameTest.java:159-212` (`orphans.isEmpty()`) e `ConstructionSupplyAuditGameTest.java:54-82` (`audit.unclassified().isEmpty()`) contam o "aparecer" como produtor; por isso passam. A simulação física só existe como script (`scripts/audit/chain_sim.py`) e JSON em `machine-readable/`.
- **Tipo:** GT (reaproveita o laço de `StructureCoverageGameTest`) ou U lendo o JSON de plantas.
- **Arena:** a de `StructureCoverageGameTest`; sem blocos.
- **Ação:** para cada planta × bioma, `walkTheChain` com o conjunto de mecanismos "aparecer" **desligado** (`ClayOnRequest`, `BiomeConstructionSupply.stock`, `BuildClosing.finishBySurging` etc., lista em `states/cadeias-fontes.md`).
- **Asserção:** `orphansWithoutSurging.isEmpty()`. Falha hoje com 9 plantas (11 no deserto). Para o autor aceitar o "aparecer" a lista congelada vira `assertEquals(EXPECTED_NINE, orphans)` (caracterização).
- **Custo:** G.
- **Arquivo:** `src/gametest/java/com/villagecolony/gametest/StructureCoverageGameTest.java` (novo método `withoutSurging`).

---

## S3 confirmadas

### VC-BUG-0003 — `Task.release` lança sobre tarefa já solta
- **Existe?** Parcial. `TaskTest.java:110-130` cobre a soltura normal; não achei `assertThrows`. Nenhum chamador lança hoje; o risco é soltar duas vezes (`SmelterWork.finish` em 9 pontos; `MinerHands:286,447`).
- **Tipo:** U de caracterização + GT.
- **Ação/asserção (U):** `task.release(); assertThrows(IllegalStateException.class, task::release)` (congela o contrato `Task.java:234-239`).
- **Ação/asserção (GT):** fundidor com tarefa; chamar `SmelterWork.finish` duas vezes no mesmo passo; asserção: nenhuma exceção sobe e a tarefa fica `OPEN` uma vez só. Falha hoje se algum ramo chamar `release` sobre tarefa já solta; senão vira regressão.
- **Custo:** P (U) / M (GT).
- **Arquivo:** `src/test/java/com/villagecolony/core/task/model/TaskTest.java`; `src/gametest/java/com/villagecolony/fabric/work/SmelterReleaseGameTest.java` (existe; novo método).

### VC-BUG-0004 — Ordem das capacidades muda entre execuções
- **Existe?** Não. `ProfessionRegistryTest.java:32` (`capabilitiesMatchTheDesign`) compara conjuntos, não ordem.
- **Tipo:** U (ou P, mas a propriedade é "ordem de declaração preservada").
- **Montagem:** `ProfessionRegistry.of(SHEPHERD)` (declara `COLLECT_WOOL, CRAFT_TEXTILE`) e `FUNDIDOR` (3 capacidades).
- **Ação:** `new ArrayList<>(profession.capabilities())`.
- **Asserção:** `assertEquals(List.of(COLLECT_WOOL, CRAFT_TEXTILE), lista)`. Falha hoje de forma intermitente: `Set.copyOf` (`Profession.java:56`) não garante ordem, e o `Set.of` de `ProfessionRegistry:59` também. Para provar a intermitência, rodar o teste em JVMs com `-Djdk.internal.misc.CDS`/`-XX:hashSeed` distintas é inviável: a asserção de ordem declarada basta, e ela falha em ~50 % das JVMs.
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/core/worker/service/ProfessionRegistryTest.java`.

### VC-BUG-0005 — Item perdido quando o baú enche (colheita, tosquia, abate)
- **Existe?** Não. `ChestSlotCapGameTest`/`MinerOverflowGameTest` cobrem o mineiro. Nenhum teste enche o baú do fazendeiro ou do pastor.
- **Tipo:** GT.
- **Arena:** fazendeiro com baú cheio (27 slots de pedra, nenhum vaga); campo com trigo maduro; 2º baú comunitário com espaço.
- **Ação:** o passo de colheita (`FarmerChores`, caminho `:368-374`) até a coleta terminar.
- **Asserção:** soma dos itens de trigo no mundo + baús **igual** ao colhido (nenhum perdido). Falha hoje: `leftOver > 0` só loga (`FarmerChores.java:368-374`). Repetir para `ShepherdWork:365-371` (tosquia), `FlockHarvest:116-147` (abate).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/FullChestNoLossGameTest.java`.

### VC-BUG-0006 — Colônia não guarda a dimensão
- **Existe?** Não.
- **Tipo:** GT.
- **Arena:** o GameTest roda no Overworld; criar no Nether um `ServerWorld` é caro. Alternativa barata: **U** que afirma `Colony` com campo de dimensão (não existe).
- **Ação (GT):** `VillageAdoption.detectAround(netherWorld, pos)` com 3 camas; asserção: nenhuma colônia nova é criada no Nether (ou, se for aceita, `colony.dimension() == nether`). Falha hoje: sem guarda (`VillageDetectionHandler.java:401-404`) e `Colony` sem campo.
- **Custo:** G (acesso ao Nether no GameTest); **[NÃO VERIFICADO]** se `TestContext` consegue trocar de dimensão; fallback U com `Colony.dimension()`.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/event/VillageDimensionGameTest.java`.

### VC-BUG-0007 — Construtor teletransporta qualquer ser vivo, inclusive o jogador
- **Existe?** Parcial. `BuilderShoveGameTest.java:18-40` empurra um **aldeão**; nenhum teste usa jogador.
- **Tipo:** GT.
- **Arena:** a de `BuilderShoveGameTest` (chão de pedra 3×3, folga ao lado) com `context.createMockPlayer`/`FakePlayer` em vez do aldeão.
- **Ação:** `BuilderApproach.shoveOutOf(world, target)`.
- **Asserção:** `false` (o jogador não é movido) e posição do jogador igual à de antes. Falha hoje: `getEntitiesByClass(LivingEntity)` + `requestTeleport` (`BuilderApproach.java:84-99`).
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/BuilderShoveGameTest.java`.

### VC-BUG-0008 — Ronda do fazendeiro fica fora do `TaskService`
- **Existe?** Parcial. `FarmRoundGameTest.java:27,103` cobre o trigo no curral e o fazendeiro sem tarefa, não a liberação.
- **Tipo:** GT.
- **Arena:** fazendeiro com ronda ativa (`FarmRound.start`), colônia com `WorkHours` fora do expediente.
- **Ação:** chamar o caminho das guardas (`WorkerJobs.dropAll(farmerId)` e `TASKS.assignedTo`).
- **Asserção:** `FarmRound` não deixa `Task` reservada que `TASKS` não vê: `TASKS.find(round.id())` tem de existir **ou** `dropAll` cancela a ronda (`ROUNDS` vazio). Falha hoje: só `FarmRound.end` cancela (`FarmRound.java:103`).
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/FarmRoundGameTest.java`.

### VC-BUG-0016 — Areia e cacto sem teto de estoque
- **Existe?** Parcial. `ClayOnRequestGameTest.java:88-101` prova que areia e cacto **aparecem**; `:69` prova o teto só do barro.
- **Tipo:** GT (baixo custo: chamada direta, molde do `:69`).
- **Arena:** um baú `own` vazio.
- **Ação:** repetir 10 vezes: `ClayOnRequest.stockIfMissing(...)` e depois esvaziar o baú de areia (`SURGE = 16`).
- **Asserção:** soma de areia criada ≤ `ClayOnRequest.STORED_CEILING` (64) por colônia, ou o contador `Supplies.sessionCount(colony, SURFACE_ON_REQUEST)` para. Falha hoje: `stored = clay ? storedClay : 0` (`ClayOnRequest.java:66`) nunca freia: 160 criadas.
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/ClayOnRequestGameTest.java`.

### VC-BUG-0020 — Mina no fundo sem boca nova: mineiro sem alvo
- **Existe?** Parcial. `MineBottomRetryTest` (U) cobre o relógio; `MineStallForensicGameTest` e `MineRampGameTest` não montam mina no fundo sem alvo lateral.
- **Tipo:** GT.
- **Arena:** mina já no nível mínimo do mundo (altura `world.getBottomY()+1` na arena, ou `Mine.LevelAdvance.EXHAUSTED` forçado), boca oposta indisponível, pedra visível numa lateral.
- **Ação:** `MineDigging` por 200 ticks.
- **Asserção:** o mineiro abre ao menos 1 bloco no trabalho lateral (`MineSideWork`/`DesertQuarry`) em vez de só registrar `IdleReason.NO_TARGET`. Falha hoje: o ramo `EXHAUSTED/BLOCKED` devolve `Optional.empty()` (`MineDigging.java:186-212`), enquanto o trabalho lateral só existe no ramo WAITING (`:232-244`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/MineBottomSideWorkGameTest.java`.

### VC-BUG-0021 — `reserveOne` só tenta a primeira tarefa da capacidade
- **Existe?** Não. `WorkAssignmentTest` (30+ métodos) nunca recusa a primeira tarefa e oferece a segunda.
- **Tipo:** U.
- **Montagem:** `WorkAssignmentTest.setUp` existente: 1 lenhador, duas tarefas `COLLECT_WOOD` (A mais antiga, B mais nova), `canReserveTask = (w, t) -> t != A`.
- **Ação:** `WorkAssignment.assign(...)` com a sobrecarga que aceita o `BiPredicate` (`:142`).
- **Asserção:** o lenhador reserva B (`B.executor() == lenhador`). Falha hoje: `nextFor` devolve A, `canReserveTask` recusa, retorna `false` (`WorkAssignment.java:322-334`).
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/core/coordination/WorkAssignmentTest.java`.

### VC-BUG-0022 — Resgates sem saída (`ClimbOut` OUTWARD, `WaterRescue`)
- **Existe?** Parcial. `ClimbOutwardGameTest`, `ClimbOutGameTest`, `WaterRescueGameTest` cobrem o caso feliz; nenhum prende o aldeão sem saída.
- **Tipo:** GT.
- **Arena:** (a) aldeão num poço de 4 de fundo, parede lisa, sem cama nem centro (`boxed in`); (b) aldeão num lago de 20 blocos sem margem a 8 blocos, 6 gelos já postos.
- **Ação:** o tick de `ClimbOut`/`WaterRescue` por 2.400 ticks.
- **Asserção:** em ≤ 2.400 ticks o aldeão está fora (`isTouchingWater() == false` e `y` acima do poço) ou o resgate terminou com teletransporte. Falha hoje: sem prazo (`ClimbOutward.java:77-88`, `WaterRescue.java:93-104`).
- **Custo:** M. Cuidado: IA desligada e arena fechada (planejador acha caminho fora do cenário).
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/RescueDeadlineGameTest.java`.

### VC-CONFLICT-0002 — `HomeLeash` solta a tarefa e mantém `WorkTargets`
- **Existe?** Parcial. `HomeLeashGameTest` existe; não afirma o destino depois da soltura.
- **Tipo:** GT (também fecha CF-TICK-01 e CF-IA-09).
- **Arena:** fazendeiro a 60 blocos da cama com tarefa reservada e `WorkTargets` ativo; `Brain` ligado.
- **Ação:** avançar até `tick % 200 == 50`, mais 3 ticks.
- **Asserção:** `WorkTargets.of(id)` está vazio **e** o `WALK_TARGET` aponta para a cama. Falha hoje: o `GoToWorkTargetTask` reescreve o alvo antigo (`HomeLeash.java:103-105`, `GoToWorkTargetTask.aim:111-136`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/HomeLeashGameTest.java`.

### VC-CONFLICT-0003 — Regra 364 não cita a mina (D)
- **Existe?** Não: é decisão de texto, não de código. Teste de **caracterização** do inventário de escritores de superfície.
- **Tipo:** U de arquitetura (padrão `ArchitectureRulesTest`).
- **Ação:** varrer os fontes de `fabric/work` por `setBlockState` fora de `GroundKeeper`/obra nova e comparar com uma lista aceita (`MineYard`, `MineGate:205`, `MineFlooding:126,130`, `WaterMineAccess:127-138`, `MineSettling:92`, `MineStepDown:379,415`).
- **Asserção:** o conjunto de arquivos escritores é igual à lista congelada; escritor novo derruba o teste até a Regra 364 ser emendada (ou o autor aprovar). Passa hoje; é o tipo "congela a decisão".
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/architecture/SurfaceWritersRuleTest.java`.

### VC-CONFLICT-0006 — Itens e blocos criados sem origem física (D)
- **Existe?** Parcial. `ClayOnRequestGameTest`, `BenchPassivesGameTest` provam que o item aparece; nenhum congela a lista.
- **Tipo:** U de caracterização com a lista de "surgidores".
- **Ação:** usar `SupplyException` (enum de mecanismos, `Supplies.record`) como inventário.
- **Asserção:** `Set.copyOf(SupplyException.values())` == lista congelada (inclui `CLAY_ON_REQUEST`, `SURFACE_ON_REQUEST`, `WAITED_TOO_LONG`, …). Novo mecanismo de "aparecer" sem ADR derruba o teste. Passa hoje.
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/core/coordination/SupplyExceptionTest.java` (existe; novo método).

### VC-CONFLICT-0010 — `WALK_TARGET` escrito sem guarda; resgate na água sem `WalkOverride`
- **Existe?** Parcial. `WaterRescueGameTest` cobre o resgate sem `Brain`.
- **Tipo:** GT (fecha CF-TICK-03 e CF-IA-10).
- **Arena:** aldeão no lago com `WorkTargets` do outro lado, `Brain` ligado.
- **Ação:** 200 ticks de `WaterRescue.tick`.
- **Asserção:** o aldeão chega à margem da saída do resgate (não à do trabalho): distância à margem ≤ 2 em 200 ticks. Falha hoje: `startMovingTo` perde para o `MoveToTarget` do `Brain` (`WaterRescue.java:99`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/WaterRescueGameTest.java`.

### VC-CONFLICT-0013 — Fusão não migra grafo, rotas, `laid`, mina da absorvida
- **Existe?** Parcial. `ColonyMergeTest.java:155-180` confere só a mina herdada; nenhum teste cita `RoadGraph` (CF-ESP-12).
- **Tipo:** U (`RoadGraphStore`, `MineRegistry`) + GT para `MineMouths`.
- **Montagem (U):** duas colônias, a absorvida com 3 arestas no `RoadGraphStore` e 2 em `laid`; sobrevivente com grafo vazio.
- **Ação:** `ColonyMerge.merge(...)`.
- **Asserção:** `roadGraphs.of(survivor)` tem as 3 arestas (ou o log diz "dropped", mas o grafo não some em silêncio). Falha hoje: `ColonyMerge.java:81-125` não toca o `RoadGraphStore`. Segundo caso (`MineRegistry.absorb`, `:77-87`): sobrevivente com mina, absorvida com mina: asserção de que a boca da absorvida ainda é guardada por `MineMouths.KNOWN` (falha hoje: o log diz "kept" e a guarda some).
- **Custo:** M.
- **Arquivo:** `src/test/java/com/villagecolony/core/coordination/ColonyMergeTest.java` e `src/test/java/com/villagecolony/data/save/RoadGraphStoreTest.java`.

### VC-CONFLICT-0014 — Lote aceito sobre rua planejada e ainda não calçada
- **Existe?** Não. `LotEdgeGameTest`, `RoadRulesGameTest` cobrem rua calçada.
- **Tipo:** GT (CF-ESP-04).
- **Arena:** grama plana; linha do grafo publicada (`RoadIndex.plan`) sobre ela, sem bloco de calçada; lote candidato cruzando a linha.
- **Ação:** `BuildSiteScanner` (a varredura de lote) uma vez.
- **Asserção:** o lote que cruza a linha planejada é recusado (motivo no `LotRefusals`). Falha hoje: a reserva só vale para calçamento já posto (`RoadIndex.java:477-479`, `LotLevel.java:248`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/integration/PlannedRoadLotGameTest.java`.

### VC-CONFLICT-0019 — Quatro relógios soltam por critérios diferentes
- **Existe?** Parcial. `IdleWatchGameTest.java:18-70` (3 métodos) cobre `IdleWatch`; nenhum cobre aldeão congelado.
- **Tipo:** GT (CF-IA-06).
- **Arena:** aldeão com IA desligada fora do raio de simulação (ou `setAiDisabled(true)`) com tarefa reservada.
- **Ação:** avançar 6.000 ticks.
- **Asserção:** a tarefa **continua** dele (o relógio não solta aldeão sem tick) **ou** o contrato é "solta, mas por `WorkStall`": uma só fonte de soltura (contar `TASK_RELEASED` no `ActionJournal` == 1). Falha hoje: `IdleWatch:40-55` e `TaskProgressWatch:49-75` soltam de aldeão congelado; só `WorkStall:89` o pula.
- **Custo:** M. Decidir antes qual das duas asserções vale.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/IdleWatchGameTest.java`.

### VC-CONFLICT-0021 — `ClimbOut`/`HomeLeash` mexem no destino em pânico
- **Existe?** Não (CF-IA-04).
- **Tipo:** GT.
- **Arena:** aldeão encalhado em `CLIMBS`; `Activity.PANIC` forçado via `brain.doExclusively(Activity.PANIC)`; zumbi fora do raio.
- **Ação:** `ClimbOut.tick` e `HomeLeash.pass` por 40 ticks.
- **Asserção:** `WALK_TARGET` de fuga (memória `AVOID_TARGET`) não é sobrescrito: a posição final está mais longe do zumbi que a inicial. Falha hoje (`ClimbOut.java:154-170`, `HomeLeash.java:80-94`).
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/ClimbOutGameTest.java` (método `climbingVillagerStillFleesInPanic`).

### VC-CONFLICT-0023 — `TaskProgressWatch.supplyMissing` deposita item sem origem
- **Existe?** Não. `IdleWatchGameTest` não cobre `TaskProgressWatch`.
- **Tipo:** GT.
- **Arena:** fundidor com baú e tarefa de ferro sem estoque; `RETRIES` com 1 falha anterior.
- **Ação:** segunda falha de `TaskProgressWatch` (passar `LIMIT_SECONDS` com `WorkTime` parado).
- **Asserção (decisão D):** ou `ChestDepositor` **não** recebe o item (baú com 0 de ferro) ou a criação passa por `SupplyException` com ADR. Falha hoje: `supplyMissing` deposita `task.amount()` (`TaskProgressWatch.java:66,95-111`) e registra `WAITED_TOO_LONG`. Caracterização: `Supplies.sessionCount(colony, WAITED_TOO_LONG) == 1`.
- **Custo:** M.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/work/TaskProgressWatchGameTest.java` (novo).

### VC-FEATURE-0001 — Colônia saca nos baús do jogador (D)
- **Existe?** Parcial. `VillageChestRuleTest` (U) cobre `mayTake` pelo nome; `VillageChestsGameTest` cobre o escopo. Ninguém afirma que um baú **sem** nome do jogador é sacado.
- **Tipo:** GT de caracterização.
- **Arena:** baú sem nome com 10 tábuas dentro da caixa da vila; obra pedindo tábuas.
- **Ação:** `ColonySupply.take`.
- **Asserção:** o baú perde as tábuas (hoje) — congela a Regra 45/143/243. Se o autor decidir "baú de jogador é intocável sem marca", o teste vira "não perde" e **falha hoje**.
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/gametest/VillageChestsGameTest.java`.

### VC-FEATURE-0003 — Fundidor funde de baú para baú, sem fornalha (D)
- **Existe?** Sim, e prova o oposto do que o 08 critica: `SmelterGameTest`, `SmeltInputGameTest`, `FurnaceFeedGameTest`, `FurnaceReachGameTest`, `SmelterChainGameTest`, `SmelterAdvanceGameTest`. Falta o teste que congela o atalho.
- **Tipo:** GT de caracterização.
- **Arena:** fundidor com baú com 8 minério de ferro, **sem fornalha** no raio, sem combustível.
- **Ação:** `SmelterWork` até a tarefa fechar.
- **Asserção:** o baú tem 8 lingotes e nenhum combustível foi gasto (`SmelterWork.java:306-311,459`). Passa hoje. Se o autor exigir fornalha, vira o oposto e falha.
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/gametest/SmelterGameTest.java`.

### VC-SAVE-0001 — Cinco `PersistentState` sem versão de esquema
- **Existe?** Parcial. `WorkMarksSavedDataTest` e `ProfessionPolicySavedDataTest` testam round-trip; `SaveMigrationTest` só o `ColonySavedData`. Nenhum teste de versão nos cinco.
- **Tipo:** U (propriedade jqwik para o round-trip com campos extras).
- **Ação:** para `WorkMarks`, `WorkMemory`, `DemandRetry`, `ProfessionPolicy`, `GraphMode`: gravar com `nbt.putInt("version", 99)` e campo desconhecido, ler, regravar.
- **Asserção:** o campo `version` existe no NBT gravado e o valor 99 sobrevive à regravação (preservar, nunca truncar, como a `SaveMigration`). Falha hoje: nenhum grava versão (`MineSave.java:203-207` vs os cinco).
- **Custo:** M.
- **Arquivo:** `src/test/java/com/villagecolony/data/save/SavedDataVersionTest.java` (novo; parametrizado).

### VC-SAVE-0004 — `writeNbt` grava `saveVersion = 1` sobre save de versão futura
- **Existe?** Parcial e não pega. `SaveMigrationTest.java:74` (`futureVersionIsLeftUntouched`) cobre `migrate`, não a regravação por `ColonySavedData.writeNbt` (`:476`) → `SaveMigration.stamp` (`:86-88`), que sobrescreve.
- **Tipo:** U.
- **Ação:** ler NBT com `saveVersion = 2` e campo futuro; passar por `ColonySavedData.readNbt` e `writeNbt`.
- **Asserção:** `nbt.getInt("saveVersion") == 2` e o campo futuro continua. Falha hoje: o selo vira 1 e o campo é descartado.
- **Custo:** P.
- **Arquivo:** `src/test/java/com/villagecolony/data/save/SaveMigrationTest.java` (ou `ColonySavedDataTest`).

### VC-DEBT-0004 — `EditLedger` cobre ~12 de 85 escritores
- **Existe?** Parcial. `EditLedgerGameTest` e `BlockLedgerGameTest` cobrem os escritores registrados.
- **Tipo:** U de arquitetura.
- **Ação:** varrer `src/main` por `setBlockState`/`breakBlock`/`removeBlock` e comparar com os que passam por `EditLedger`/`BlockLedger`.
- **Asserção:** `unlogged.isEmpty()` com lista de isenções explícita. Falha hoje com ~73 arquivos fora. Quem aceitar a dívida congela a lista (caracterização) e o teste só acusa **novos** escritores.
- **Custo:** M.
- **Arquivo:** `src/test/java/com/villagecolony/architecture/EditLedgerCoverageTest.java`.

### VC-DEBT-0011 — Planos de caminho sem fim (`PathLinks.drop`, `PathTrim.offer`, `RoadStability`)
- **Existe?** Parcial. `PathPavingTest`, `PathTrimKeeperGameTest`, `RoadStabilityTest` existem; nenhum afirma o fim do laço.
- **Tipo:** U (sem Minecraft se `PathTrim` aceitar relógio injetado; senão GT).
- **Ação:** `PathTrim.offer` repetido em 2.000 passos de 1 tick com o mesmo trecho que falha.
- **Asserção:** o estado `GAVE_UP` não é zerado por uma nova oferta antes do prazo: `giveUpsCount` cresce no máximo 1 por janela de 1.200 ticks. Falha hoje: `PathTrim.java:133,175-181` zera. Segundo: `PathLinks.drop` sem chamador: teste de arquitetura (grep) de que alguém o chama quando o mundo muda debaixo do trecho (`PathLinks.java:42-56`).
- **Custo:** M.
- **Arquivo:** `src/test/java/com/villagecolony/fabric/work/PathTrimTest.java` (novo).

### VC-SEC-0001 — `/vc salvar`, `blocos`, `log`, `bioma`, `dados` sem permissão (D)
- **Existe?** Parcial. `SnapshotCommandGameTest`, `BiomeCheckCommandGameTest`, `VillageLogCommandGameTest` rodam o comando com origem de teste (nível alto); nenhum afirma o nível exigido.
- **Tipo:** GT (ou U sobre o `CommandNode`).
- **Ação:** montar o `CommandDispatcher`, executar `/vc salvar` com origem de **nível 0**.
- **Asserção (decisão D):** `CommandSyntaxException` (sem permissão) **ou**, se o autor mantiver o comando livre, `assertTrue(node.canUse(level0Source))` congelado (caracterização). Falha hoje se a decisão for exigir nível 2: `SnapshotCommand.java:88-89`, `BlockCommand.java:37-38`, `BiomeCheck.java:63-69` não pedem permissão.
- **Custo:** P.
- **Arquivo:** `src/gametest/java/com/villagecolony/fabric/event/SnapshotCommandGameTest.java` (novo método) e `BiomeCheckCommandGameTest.java`.

---

## Tabela-resumo

| ID | tipo | custo | arquivo sugerido | já existe teste parcial? |
|---|---|---|---|---|
| VC-BUG-0001 | GT | M | `src/gametest/.../fabric/work/SiteOpeningRefusalGameTest.java` | parcial (`FoundationPreparationGameTest:245`) |
| VC-BUG-0002 | GT | M | `src/gametest/.../fabric/work/AbsentOwnerReleaseGameTest.java` | não |
| VC-BUG-0009 | GT | M | `src/gametest/.../fabric/work/ShepherdJumpOutDeadlineGameTest.java` | parcial (`PenTetherGameTest:193`) |
| VC-BUG-0018 | GT | M | `src/gametest/.../fabric/work/WaitingWithFullChestsGameTest.java` | parcial (`WaitingWorkPatienceTest`) |
| VC-BUG-0019 | GT | M | `SiteOpeningRefusalGameTest.java` | não |
| VC-CONFLICT-0005 | GT (caracterização) | P | `src/gametest/.../gametest/NaturalSupplyGameTest.java` | parcial (`isNatural` puro) |
| VC-CONFLICT-0011 | U (caracterização) | M | `src/test/.../fabric/work/RoadGraphModeRulesTest.java` | não |
| VC-CONFLICT-0012 | U | P | `src/test/.../core/coordination/ColonyMergeTest.java` | parcial (`:139`, só uma obra) |
| VC-CONFLICT-0017 | GT | M | `src/gametest/.../fabric/work/ItemStockGameTest.java` | parcial (`BuildReserveGameTest`) |
| VC-CONFLICT-0018 | GT | M | `ChestScannerNamedChestGameTest.java`; `ProfessionChestOverflowGameTest.java` | não |
| VC-FEATURE-0002 | U (caracterização) | P | `src/test/.../data/save/GraphModeSavedDataTest.java` | não |
| VC-FEATURE-0006 | GT | G | `src/gametest/.../gametest/StructureCoverageGameTest.java` | parcial (passa porque conta o "aparecer") |
| VC-BUG-0003 | U + GT | P / M | `TaskTest.java`; `SmelterReleaseGameTest.java` | parcial (`TaskTest:110`) |
| VC-BUG-0004 | U | P | `ProfessionRegistryTest.java` | parcial (conjunto, não ordem) |
| VC-BUG-0005 | GT | M | `src/gametest/.../fabric/work/FullChestNoLossGameTest.java` | não |
| VC-BUG-0006 | GT (ou U) | G | `src/gametest/.../fabric/event/VillageDimensionGameTest.java` | não |
| VC-BUG-0007 | GT | P | `BuilderShoveGameTest.java` | parcial (só aldeão) |
| VC-BUG-0008 | GT | P | `FarmRoundGameTest.java` | parcial |
| VC-BUG-0016 | GT | P | `ClayOnRequestGameTest.java` | parcial (`:69` só barro) |
| VC-BUG-0020 | GT | M | `src/gametest/.../fabric/work/MineBottomSideWorkGameTest.java` | parcial (`MineBottomRetryTest`) |
| VC-BUG-0021 | U | P | `WorkAssignmentTest.java` | não |
| VC-BUG-0022 | GT | M | `src/gametest/.../fabric/work/RescueDeadlineGameTest.java` | parcial (casos felizes) |
| VC-CONFLICT-0002 | GT | M | `HomeLeashGameTest.java` | parcial |
| VC-CONFLICT-0003 | U (caracterização, D) | P | `src/test/.../architecture/SurfaceWritersRuleTest.java` | não |
| VC-CONFLICT-0006 | U (caracterização, D) | P | `SupplyExceptionTest.java` | parcial |
| VC-CONFLICT-0010 | GT | M | `WaterRescueGameTest.java` | parcial (sem `Brain`) |
| VC-CONFLICT-0013 | U + GT | M | `ColonyMergeTest.java`; `RoadGraphStoreTest.java` | parcial (`:155-180` só a mina) |
| VC-CONFLICT-0014 | GT | M | `src/gametest/.../fabric/integration/PlannedRoadLotGameTest.java` | não |
| VC-CONFLICT-0019 | GT | M | `IdleWatchGameTest.java` | parcial (`:18-70`) |
| VC-CONFLICT-0021 | GT | M | `ClimbOutGameTest.java` | não |
| VC-CONFLICT-0023 | GT | M | `src/gametest/.../fabric/work/TaskProgressWatchGameTest.java` | não |
| VC-FEATURE-0001 | GT (caracterização, D) | P | `VillageChestsGameTest.java` | parcial (`VillageChestRuleTest`) |
| VC-FEATURE-0003 | GT (caracterização, D) | P | `SmelterGameTest.java` | parcial (6 testes do fundidor) |
| VC-SAVE-0001 | U (propriedade) | M | `src/test/.../data/save/SavedDataVersionTest.java` | parcial (round-trip) |
| VC-SAVE-0004 | U | P | `SaveMigrationTest.java` | parcial (`:74`, só `migrate`) |
| VC-DEBT-0004 | U (arquitetura) | M | `src/test/.../architecture/EditLedgerCoverageTest.java` | parcial (`EditLedgerGameTest`) |
| VC-DEBT-0011 | U | M | `src/test/.../fabric/work/PathTrimTest.java` | parcial (`PathPavingTest`, `RoadStabilityTest`) |
| VC-SEC-0001 | GT (D) | P | `SnapshotCommandGameTest.java`; `BiomeCheckCommandGameTest.java` | parcial (rodam o comando sem checar nível) |

## Não verificado

- Prazo certo de liberação da tarefa de aldeão ausente (VC-BUG-0002): o 08 não fixa; o teste usa 6.000 ticks como proposta.
- Se `TestContext` troca de dimensão (VC-BUG-0006): não conferi; o fallback é unitário sobre um campo `dimension` que ainda não existe.
- Nomes exatos de métodos package-private citados (`SiteOpening.openPlanned`, `RoadGraphBuilds.build`, `ItemStock.step`, `SmelterWork.finish`) foram lidos nas assinaturas, mas nenhum teste foi compilado.
- A lista de escritores de VC-CONFLICT-0003 e VC-DEBT-0004 vem das fichas, não de varredura nova.
- Nenhum teste foi rodado para provar que "falha hoje": a afirmação vem da leitura do código em `5c807933`.
