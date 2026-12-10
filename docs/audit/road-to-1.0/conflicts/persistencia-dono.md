# Conflitos de persistência e dono dos estados

Commit `5c807933`. Grupo SAVE. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura de código; nada rodado.
Etiquetas: [FATO] código lido com arquivo:linha; [INFERÊNCIA]; [HIPÓTESE]; [FALSO POSITIVO]; [NÃO VERIFICADO].
Contexto lido antes: `03-ARCHITECTURE-MAP.md` §9, `08-FINDINGS.md`, fichas persistencia, construcao, estoque-logistica, colonia.

## Blocos

### CF-SAVE-01 — Fusão deixa duas obras abertas na mesma colônia; o save colapsa para uma

- **Sistemas:** Colônia (fusão) × Construções × Persistência
- **Estado compartilhado:** `ConstructionService.projects` (obras vivas) e `ConstructionService.pending` (mapa por `colonyId`)
- **Condições:** duas colônias fundem e as duas têm obra aberta (comum: duas vilas em crescimento que se tocam).
- **Fluxo:**
  1. `ColonyMerge.merge` faz `theirProjects.forEach(project -> project.joinColony(to))` sem olhar se `to` já tem obra aberta (`core/coordination/ColonyMerge.java:104-105`).
  2. `ConstructionService.register` é o único guarda de "uma obra por colônia" e só roda na abertura (`ConstructionService.java:133-136`). `joinColony` não passa por ele (`ConstructionProject.java:212-214`).
  3. Em memória: `openOf` devolve a primeira por ordem de inserção (`ConstructionService.java:153-157`). A segunda fica aberta e só vira "a obra" quando a primeira some (`purgeFinished` `:236-242`). Efeito em sessão: atraso, sem queda. [INFERÊNCIA]
  4. No save: `openProjects()` grava todas as abertas (`fabric/event/ServerLifecycleHandler.java:202-214`) sem deduplicar por colônia.
  5. Na carga: `registerPending` usa `pending.put(entry.colonyId(), entry)` (`ConstructionService.java:92-96`). A última entrada da lista vence; a outra some sem log.
  6. A obra perdida já tem `Building` não terminado no registro. Ele fica como lote reservado (`ConstructionResume.java:128-153`) e o reparo pode devolvê-lo na vez do tipo (`BuildingRepairPlanner.java:88-93`).
- **Evidência:** [FATO] 1, 2, 4, 5 no código. Teste de unidade só cobre fusão em que a sobrevivente NÃO tem obra: `ColonyMergeTest.theOpenBuildOfTheAbsorbedColonyKeepsGoingUnderTheSurvivor` (`src/test/.../ColonyMergeTest.java:140-153`). [HIPÓTESE] efeito exato (qual casa se perde) depende da ordem de inserção.
- **Impacto:** casa pela metade some do planejador após reabrir; os blocos ficam no mundo; volta só por reparo, quando for a vez dela.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: duas colônias com `ConstructionProject` aberto cada; `ColonyMerge.merge`; `copyToSavedData`; reabrir e contar `pendingOf`.
- **Invariante violado:** "uma obra aberta por colônia" (`ConstructionService.java:27-31`).
- **Quem decide:** código (defeito).
- **Correção proposta:** na fusão, se `to` já tem obra aberta, manter uma (a com mais peças em pé) e passar a outra a `abandoned`/Building; em `registerPending`, não sobrescrever em silêncio (log + manter a de mais progresso).
- **Teste necessário:** unitário em `ColonyMergeTest` (duas abertas → no máximo uma aberta) + `ConstructionSaveTest` (duas pending da mesma colônia).
- **Já registrado:** novo.

### CF-SAVE-02 — Descartes da retomada que deixam `Building` inacabado sem blocos de pé

- **Sistemas:** Persistência × Construções (`ConstructionResume`) × Reparo (`BuildingRepairPlanner`)
- **Estado compartilhado:** `BUILDINGS` (caixa `finished=false`) e `pending`
- **Condições:** obra salva com 0 blocos de pé (ou superada) e descartada na carga.
- **Fluxo:**
  1. Das 9 chamadas a `dropPending` em `ConstructionResume.resume`, 8 são descarte e 1 é sucesso (`:295`). Linhas de descarte: `:97, :109, :124, :150, :169, :223, :246, :289`. A ficha diz "9 caminhos de descarte": o correto é 8 + 1 sucesso. [FATO]
  2. Só `:223` remove o `Building` inacabado (`:217-221`). `:246` ("em cima de outra construção") e `:289` ("alvo mudou") não removem.
  3. `LotClearance.overlapsSomethingBuilt` só é chamado em `ConstructionResume.java:238` (grep em todo `src/main`). `BuildingRepairPlanner.open` não o consulta: só `FoundationPreparation.refusal` e só quando `standing.isEmpty()` (`BuildingRepairPlanner.java:128-131`), e `refusal` conta qualquer coluna com colisão como apoiada (`FoundationPreparation.java:80-84`).
  4. Logo, uma obra descartada em `:246` por estar dentro de outra construção pode voltar como reparo na sua vez. [HIPÓTESE; o código permite, não rodei]
- **Evidência:** [FATO] 1-3. [HIPÓTESE] 4. Testes: `ConstructionResumeGameTest` cobre `:169, :109, :289, :150` por nome (`:154, :192, :261, :329`); `:97, :124, :246` sem teste com esse nome [NÃO VERIFICADO por execução].
- **Impacto:** casa-fantasma reaberta sobre construção existente; lote preso sem blocos.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: pending sobre estrutura pronta, 0 de pé, `Building` inacabado registrado; rodar planner até o reparo.
- **Invariante violado:** "retomada e reparo usam a mesma guarda de lote" (a ficha construcao §10 já nota dois caminhos de fechamento; aqui são dois de abertura).
- **Quem decide:** código.
- **Correção proposta:** remover o `Building` inacabado também em `:246`/`:289` quando `standing==0`, ou checar `overlapsSomethingBuilt` no reparo.
- **Teste necessário:** GameTest "pending sobre construção, depois reparo não reabre".
- **Já registrado:** novo.

### CF-SAVE-03 — Pending × obra já aberta (janela da retomada)

- **Sistemas:** Persistência × Construções
- **Condições:** passagem extra de busca de lote abre obra antes do primeiro ciclo da colônia.
- **Fluxo:** `ConstructionService.openOf` ignora `pending` (`:148-157`). `ConstructionResume.resume` checa `openOf` antes de registrar (`:93-99`) e larga o pending com aviso; só então `register` (`:294`). Guardas extras contra abrir por cima: `SiteOpening.java:286`, `SweepCadence.java:63`, `LampPostWork.java:47`, `MaeRequestedWork.java:67` consultam `pendingOf`.
- **Evidência:** [FALSO POSITIVO] para o crash (o `IllegalStateException` do `register`): protegido em `ConstructionResume.java:89-99` (histórico: crash de 07-10 e 08-10). Resíduo [FATO]: a casa com blocos de pé perde a vez para um lote novo quando algo abre antes; ela volta por reparo.
- **Impacto:** atraso na obra salva; sem perda de dados.
- **Severidade proposta:** S4
- **Como reproduzir:** pending + `SiteOpening.open` antes de `resume`.
- **Invariante violado:** nenhum (comportamento documentado).
- **Quem decide:** autor (prioridade da obra salva sobre lote novo).
- **Correção proposta:** nenhuma obrigatória.
- **Teste necessário:** nenhum novo.
- **Já registrado:** hipótese da ficha construcao §10; este bloco fecha o crash como FP.

### CF-SAVE-04 — Obra salva em WAITING_RESOURCES e Building inacabado

- **Sistemas:** Persistência × Construções
- **Fluxo:** o estado vai no save (`ColonySavedData.java:426`) e volta por `readConstructionState` (desconhecido vira BUILDING, `ColonySaveReader.java:226-236`). `ConstructionProject.restore` mantém o estado e as peças adiadas que ainda estão na planta (`ConstructionProject.java:172-200`). O progresso vem do mundo (`ConstructionResume.java:186-201`). Obra sem peça a pôr em WAITING fecha por `BuilderWork.complete` via BUILDING (`BuilderWork.java:426-431`). `WAITING_SINCE`/`BUILDING_SINCE` não vão ao save e a paciência recomeça por escolha documentada (`WaitingWork.java:44-53`).
- **Evidência:** [FALSO POSITIVO] como conflito. Efeito [FATO]: quem abre e fecha o mundo antes do limite de paciência nunca faz a obra desistir. Isso é decisão de produto declarada.
- **Impacto:** nenhum dado perdido; obra "imortal" se o jogador sempre sai cedo.
- **Severidade proposta:** S4
- **Quem decide:** autor.
- **Já registrado:** novo (nota).

### CF-SAVE-05 — Tarefas não salvas × trabalhador restaurado

- **Sistemas:** Persistência × Tarefas × Trabalhador
- **Fluxo:** `onServerStarted` limpa `TASKS` (`ServerLifecycleHandler.java:72`) e não há `sync` de tarefas (`:283-324`). Os trabalhadores voltam com profissão (`:113-115`). As tarefas são recriadas pelos criadores do ciclo (`ConstructionPlanner`, `CraftsmanRequest`, `ItemStock`, `FurnaceFeed`, `TaskChain` etc.). O estado de execução em memória (`WorkTargets`, `*Work.forget`) também é zerado por `ServerMemory.resetAll` (`:80`).
- **Evidência:** [FALSO POSITIVO] de duplicação: com `TASKS` vazio nada duplica. Resíduo [FATO]: tarefa em curso (ex.: árvore meio cortada) fica sem dono no mundo; `VillageTrees` guarda parte (`WorkMemory.save`, `fabric/work/WorkMemory.java:25-36`).
- **Impacto:** retomada com latência de um ciclo.
- **Severidade proposta:** S4
- **Já registrado:** ficha persistencia §5 (tarefa perdida); sem ID.

### CF-SAVE-06 — Item tirado do baú e "na mão" no instante do save

- **Sistemas:** Persistência × Estoque × Trabalhador
- **Fluxo:** o construtor tira e põe na mesma chamada: `takeMaterial` e `world.setBlockState` em `BuilderPlacement.java:218-262` sem estado entre ticks. Fabricação: `ColonySupply.craft` consome e deposita no mesmo ponto (`ColonySupply.java:195-203`). Ferramenta: `WorkerEquipment` tira do baú e `equipStack` no mesmo ciclo (`fabric/integration/WorkerEquipment.java:296-298`), e a mão persiste no NBT do próprio aldeão (vanilla). Mineiro deposita direto (`MinerHaul`), sem carga em trânsito.
- **Evidência:** [FALSO POSITIVO]: não há item em trânsito entre ticks. Janela residual [HIPÓTESE]: queda entre a gravação do chunk do baú e a do chunk do bloco/aldeão; não verificado.
- **Impacto:** nenhum esperado.
- **Severidade proposta:** S4
- **Já registrado:** novo (nota).

### CF-SAVE-07 — Contadores de suprimento ao reabrir (duplicação de itens?)

- **Sistemas:** Persistência × Estoque
- **Fluxo:** `ConstructionSupplyDispatches.BY_PROJECT` não vai ao save (`ConstructionSupplyDispatches.java:21, 55`) e reabre em zero. A criação é idempotente: `BiomeConstructionSupply.stock` calcula `missing = asked - countIn(chests)` e sai se `<= 0` (`BiomeConstructionSupply.java:330-341`); `stockFor` faz o mesmo (`:266-270`). `ClayOnRequest.stockIfMissing` só cria se não há o item nos baús e respeita teto de 64 (`fabric/work/ClayOnRequest.java:49-84`). `TREE_WAIT_ATTEMPTS` volta do save (`ServerLifecycleHandler.java:93-94`; `BiomeConstructionSupply.java:133-141`). `DemandRetrySave` guarda só as falhas do dia (`TaskProgressWatch.java:87-88`; `core/coordination/DemandRetries.java:38-41`).
- **Evidência:** [FALSO POSITIVO] de duplicação: o teto vem do conteúdo dos baús, não do contador. Efeito [FATO]: reabrir repete a espera de 2 ciclos (`DISPATCHES_BEFORE_STOCKING=2`) antes de reaparecer. Observação: `DemandRetrySave.readNbt` não filtra por colônia conhecida (`DemandRetrySave.java:62-77`); entradas de colônia sumida morrem no virar do dia.
- **Impacto:** nenhum.
- **Severidade proposta:** S4
- **Já registrado:** novo (nota).

### CF-SAVE-08 — Trabalhador salvo cujo aldeão não existe mais

- **Sistemas:** Persistência × População × Estoque (baús reservados)
- **Fluxo:** `readWorker` só valida a colônia (`ColonySaveReader.java:301-316`), não a entidade. `onServerStarted` restaura todos (`ServerLifecycleHandler.java:113-115`) e o baú deles se `isRegistered` (`:119-123`). Limpeza só por morte/conversão/abandono (`VillagerLifecycleHandler.java:60-120, 168-169`). O aldeão sumido sem esses eventos fica: `PhantomWorkerLog` mede e documenta que não poda ("ausência não é morte", `fabric/event/PhantomWorkerLog.java:12-37`).
- **Evidência:** [FATO] ausência de poda. Efeito [INFERÊNCIA]: segura vaga de profissão e baú reservado para sempre, e atravessa o save.
- **Impacto:** profissão e baú presos; conta de moradia errada.
- **Severidade proposta:** S3
- **Como reproduzir:** remover o aldeão por comando com o chunk descarregado; reabrir.
- **Invariante violado:** "um titular por vaga" com titular inexistente.
- **Quem decide:** autor (aceitar poda após N ciclos medidos).
- **Correção proposta:** podar só após ausência confirmada em chunk carregado.
- **Teste necessário:** unitário do `PhantomWorkerLog` + GameTest de poda.
- **Já registrado:** `08-FINDINGS` (tabela de falsos positivos, linha "Trabalhador fantasma") só diz que é medido; o risco S3 é novo.

### CF-SAVE-09 — Baú do trabalhador salvo em arquivo à parte e validado só no varredor

- **Sistemas:** Persistência × Estoque × População
- **Fluxo:** `STORAGES` é gravado em `WorkMarksSavedData.workerChests` (`ServerLifecycleHandler.java:312-316`), outro arquivo de `ColonySavedData`. O javadoc do campo diz "Não é persistido" (`VillageColonyMod.java:90-95`). `ColonyChests.nearestFirst` usa as posições direto (`fabric/integration/ColonyChests.java:57-65`). O baú quebrado só sai quando o varredor roda para um empregado (`VillagerScanner.java:190-195`, `ChestSpawner.stillStands` `:192-196`). Chunk descarregado conta como em pé.
- **Evidência:** [FATO]. Efeito [INFERÊNCIA]: janela com baú-fantasma na lista de baús após reabrir se o jogador o quebrou fora da sessão.
- **Impacto:** depósito/retirada falham até o varredor passar.
- **Severidade proposta:** S4
- **Já registrado:** javadoc errado já em `03-ARCHITECTURE-MAP.md` §9; a janela é nova.

### CF-SAVE-10 — Fusão e estados por colônia sem migração

- **Sistemas:** Colônia × Persistência
- **Fluxo:** `ColonyMerge.merge` move trabalhadores, tarefas, obras, pending, prédios e mina (`ColonyMerge.java:98-118`). Não move `ACTIVITY_TRACES` (VC-SAVE-0003), nem `MineClaims.DIGGERS` (`fabric/work/MineClaims.java:69-70, 98-114`), `DemandRetries`, `AdvanceStock`. `MineRegistry.absorb` descarta a mina da absorvida se a sobrevivente já tem uma (`MineRegistry.java:77-82`), enquanto o log diz "kept as it was" (`ColonyMergeTrigger.java:78-80`). A fusão é uma só chamada síncrona no tick (`ColonyMergeTrigger.java:94-111`): um save não vê fusão pela metade.
- **Evidência:** [FATO]. Fusão pela metade em disco: [FALSO POSITIVO]. Resíduo: chaves da colônia absorvida em `MineClaims` voltam do save sem filtro de colônia (`MineClaims.java:116-135`) e ficam para sempre (pequeno).
- **Impacto:** lixo persistente; log enganoso sobre a mina.
- **Severidade proposta:** S4
- **Já registrado:** VC-SAVE-0003 (parcial). Novos: `MineClaims`, `DemandRetries`, texto do log.

### CF-SAVE-11 — Selo de versão sobrescreve save de versão futura (troca de JAR para trás)

- **Sistemas:** Persistência (`SaveMigration`)
- **Fluxo:** `migrate` diz que versão futura "não regride... preservar, nunca truncar" (`SaveMigration.java:55-61`) e só trabalha numa cópia de leitura (`:63`). `writeNbt` sempre faz `SaveMigration.stamp` com `CURRENT=1` (`ColonySavedData.java:476`; `SaveMigration.java:47, 86-88`). Os dados vêm dos tipos lidos, então campos que um JAR mais novo gravou se perdem no primeiro save do JAR antigo, e o selo vira 1. O projeto troca JAR entre versões (CLAUDE.md §0.2.2). `RoadGraphStore` e `MaeWorkStore` já preservam payload de versão futura (`RoadGraphStore.java:33-36`; `MaeWorkStore.java:18-24`).
- **Evidência:** [FATO] do selo. Efeito [INFERÊNCIA]: hoje só existe versão 1, então a perda é de campos novos, não de formato. O defeito é real quando surgir a v2.
- **Impacto:** rollback de JAR apaga campos novos em silêncio.
- **Severidade proposta:** S3 (pré-1.0: S4)
- **Quem decide:** código.
- **Correção proposta:** não selar com `CURRENT` se a lida era maior; ou recusar gravar e avisar.
- **Teste necessário:** `SaveMigrationTest`: ler v2, gravar, conferir selo.
- **Já registrado:** VC-SAVE-0001 trata ausência de versão nos outros 5 estados; este é novo.

### CF-SAVE-12 — `ServerMemory.resetAll` e fechamento entre mundos

- **Sistemas:** Persistência × todos os estáticos
- **Fluxo:** `onServerStopping` copia, loga, limpa registros e roda `resetAll` sem `try/finally` (`ServerLifecycleHandler.java:242-275`); `resetAll` não isola exceção de um resetter (`core/type/ServerMemory.java:72-80`). `onServerStarted` repete a limpeza (`:69-80`) e só depois restaura (`:86-174`). `onBeforeSave` chama `copyToSavedData` sem proteção (`:227-233`).
- **Evidência:** [FATO] ausência de guardas. Efeito atenuado pela limpeza do início. [HIPÓTESE] eventos entre mundos veem estado antigo.
- **Severidade proposta:** S3 (já registrada)
- **Já registrado:** VC-BUG-0012, VC-SAVE-0002, VC-DEBT-0001. Sem conflito novo.

### CF-SAVE-13 — Dois arquivos de save gravados em momentos diferentes

- **Sistemas:** Persistência
- **Fluxo:** `copyToSavedData` preenche 6 `PersistentState`; o Minecraft grava cada arquivo separado. A ficha diz que colônia, obra e mina ficam juntas "de propósito" (`ColonySavedData`), mas baús (`WorkMarksSavedData`) e memória (`WorkMemorySavedData`) ficam fora. Proteção na leitura: baú só volta se o trabalhador voltou (`ServerLifecycleHandler.java:119-123`).
- **Evidência:** [HIPÓTESE] sobre queda entre gravações; [NÃO VERIFICADO] a ordem de escrita do `PersistentStateManager`. Efeito pior: marcas atrasadas por um autosave.
- **Severidade proposta:** S4
- **Já registrado:** novo (nota).

## Dono de cada estado compartilhado

Legenda: **DUAS FONTES** = mais de uma fonte de verdade; **ESCRITOR FORA DO DONO** = quem escreve não é quem o estado nomeia como dono. Linhas arquivo:linha vêm do código lido; "?" = não verificado.

| # | Estado | Quem cria | Quem lê | Quem modifica | Quem remove | Quem persiste | Quem valida | Fonte de verdade final | Duas fontes? |
|---|---|---|---|---|---|---|---|---|---|
| 1 | COLONIES (`VillageColonyMod.java:70`) | `VillageAdoption.java:321` (`adopt`) | quase tudo | `ColonyService`, `ColonyMerge` (`:120`), `Colony.observe/measure/setState` | `VillageAdoption.java:332`, fusão, `clear` no ciclo de vida | `ColonySavedData` via `copyToSavedData` (`ServerLifecycleHandler.java:287`) | `ColonyIdentity.ownerOf`, `ColonyAbandonment.judge` | o registro em memória; o mundo (aldeões e camas) só reconfirma | Não (mas a colônia não guarda a dimensão, VC-BUG-0006) |
| 2 | WORKERS (`:82`) | `VillagerScanner.java:157` (`register`) | quase tudo | profissão por `VillagerRegistration:171`, `VacancyEnforcer`, `VillagerScanner:151`; fusão `ColonyMerge:99` | `VillagerLifecycleHandler.java:168`, `dismissColony` | `ColonySavedData` | `PhantomWorkerLog` só mede; `VanillaProfessionGuard` mantém a profissão vanilla em NONE | `WORKERS` para profissão; a entidade para existência | **DUAS FONTES**: registro × entidade viva; sem poda (CF-SAVE-08) |
| 3 | STORAGES (`:95`) | `ChestSpawner.java:103`, `ChestScanner:103`, `BedChoice.java:313`, restore `ServerLifecycleHandler.java:121` | profissões, `ColonyChests.java:61` | `HomeMove.java:146,151`, `BedChoice` | `VillagerRegistration.java:309`, `HomeMove`, `VillagerLifecycleHandler.java:169`, `VillagerScanner.java:194` | `WorkMarksSavedData.workerChests` (`ServerLifecycleHandler.java:312`) | `ChestSpawner.stillStands` (só no varredor) | o bloco do baú no mundo | **DUAS FONTES**: posição no registro × baú no mundo; javadoc diz "não persistido" (`:90`) (CF-SAVE-09) |
| 4 | TASKS (`:116`) | `ConstructionPlanner`, `CraftsmanRequest`, `Crusher`, `FurnaceFeed`, `ItemStock`, `SmelterGathers`, `TaskChain` | `*Work`, `TaskProgressWatch` | `TaskService`, `ColonyMerge:102` (`joinColony`) | `purgeClosed`, `releaseAllOf` (`VillagerLifecycleHandler.forget`) | ninguém (limpa em `:72`, `:266`) | `TaskProgressWatch` | memória da sessão | Não. Só `DemandRetries` guarda um pedaço |
| 5 | CONSTRUCTIONS (`:129`) | `SiteOpening.java:293`, `BuildingRepairPlanner.java:143`, `LampPostWork.java:65`, `ConstructionResume.java:294` | `BuilderWork`, `BlockProtection:157`, `LotClearance:110` | `ConstructionProject` (estado, peças), fusão `ColonyMerge:104` | `purgeFinished`, `forget`, `removeOfColony`, `dropPending` | `ColonySavedData` só identidade/lugar/estado (`ServerLifecycleHandler.java:198-217`) | `ConstructionResume` (8 descartes), `FoundationPreparation.refusal` | o mundo para progresso; registro para identidade | **DUAS FONTES**: `pending` × `projects` (`openOf` ignora pending); javadoc "não persistido" errado (`:124`); **ESCRITOR FORA DO DONO**: `ColonyMerge` pula `register` (CF-SAVE-01) |
| 6 | BUILDINGS (`:143`) | `BuilderWork.java:437`, `BuildClosing.java:118`, `BigHouseFoundation.java:125`, `MinerHomeFoundation.java:95`, `SiteOpening` (inacabado) | `BlockProtection`, `HousePlans`, `VillageChests` | `BuildingRegistry.reassign` (fusão) | `ConstructionResume.java:221`, `BuildingRepairPlanner.java:133`, `ConstructionCancellation:101`, `WaitingWork:401`, `StuckPieces:64`, `UnsupportedClosing:39` | `ColonySavedData` | `ConstructionResume`, `BuildingRepairPlanner` | caixa no registro; blocos no mundo | **DUAS FONTES**: caixa registrada × blocos do mundo; **ESCRITOR FORA DO DONO**: 8 classes removem (CF-SAVE-02) |
| 7 | MINES (`:153`) | `MineOpening.java:79`, `MineBranches.java:167-169`, `MineRestart.java:100-102`, `MineTrouble.java:252,365,400` | mineiro, `MineClaims` | `Mine` (cortes), `MineRegistry.absorb` | `removeOfColony` (4 arquivos) | `ColonySavedData` via `MineSave` (cortes zerados se `SHAPE` difere, `MineSave.java:203-207`) | `MineSave.read` | registro (boca, cortes); túneis no mundo | **DUAS FONTES**: registro × túneis; **ESCRITOR FORA DO DONO**: remove+abre sem atomicidade (VC-BUG-0013) |
| 8 | ACTIVITY_TRACES (`:162`) | `ActivityTraceRegistry` | `/vc` (`VillageLogCommand:71`) | `StrandedWorkers:230,306`, `WorkerStrikes:74,119` | `clear` | `ColonySavedData` via `ActivityTraceSave` | nenhum | registro | Não; **não migra na fusão** (VC-SAVE-0003) |
| 9 | WorkTargets (`fabric/brain/WorkTargets.java:70`) | ~104 chamadores `set` | `GoToWorkTargetTask.java:59,112` | mesmos | `clear` em `forget`, `dismissExtraWorkers` | ninguém | nenhum | memória | **DUAS FONTES** com o Brain (alvo da colônia × `WALK_TARGET`); VC-CONFLICT-0002 |
| 10 | Memória `WALK_TARGET` do Brain | `GoToWorkTargetTask.aim` (`:112-129`) | tasks vanilla | `BuildingUpkeep:95,114`, `EveningGathering:95`, `HomeLeash:105`, `IdleRoutine:128`, `StrayBlocks:212`, vanilla | `GoToWorkTargetTask.finishRunning` (`:100`), vanilla | ninguém [HIPÓTESE: tipo sem codec no vanilla; não verifiquei no fonte] | `WalkOverride` | Brain | **ESCRITOR FORA DO DONO**: 5+ escritores além do dono (VC-CONFLICT-0010) |
| 11 | HOME / cama do trabalhador | vanilla; `VillageFoundation.java:285-287` | `Homes.java:25`, `ChestSpawner:80`, `BedTeleport:99` | `HomeMove`, `BuilderHome:119-122`, `BedChoice`, `PenLift:91-92` | `BuilderHome`, `PenLift` (esquecem HOME e soltam o ticket) | NBT do aldeão + POI do chunk (vanilla) | nenhum do mod | Brain.HOME + ticket do POI | **DUAS FONTES** (HOME × POI) e **o baú** (`STORAGES`) amarrado a ela; escritores do mod e do vanilla |
| 12 | RoadGraph / RoadGraphStore (`data/save/RoadGraphStore.java`) | `RoadGraphRefresh.java:322-376` (`update`) | `RoadMapSync:122`, `LampPostSites:60` | `settle`, `keepRoutes`, `markLaid` (`PathPaving:319`) | descarte na leitura por colônia desconhecida (`RoadGraphSave.read`) | próprio `ColonySavedData` (vive no saved data, sem cópia em memória) | `versionSupported` (`:33`), revalidação física (ADR-043) | payload no save | Não; mas é a única peça sem o par memória+`sync` |
| 13 | RoadIndex / ColonyRoads | `RoadNetwork.indexIfMissing` (`:64`) | busca de lote | `RoadNetwork.publish/merge` (`:161,183`) | `ClearAll` | `ColonySavedData` via `RoadIndexSave`, `SweepPersistence` | releitura por coluna | índice × mundo | **DUAS FONTES**: índice legado × grafo (VC-CONFLICT-0011 trata os modos) |
| 14 | PathProposals / PlannedPaths | `PathProposals.add` (`RoadPaving:112`, `BuilderPaving:145`, `SiteOpening:436`); `PlannedPaths.read` (`RoadGraphRefresh:355,464`) | `RoadGraphRefresh` | idem | `drain`, expiram em 60 releituras (`PlannedPaths.java:KEEP_READS`) | ninguém (só as ligações do grafo em `NeighborhoodRoutes`) | `finished.test` | grafo persistido | Pedido pendente perde-se ao reabrir; o grafo o recria |
| 15 | GradePlan | `GradeSurvey` (puro, por levantamento) | `GradeWork`, `GradeHoles` | ninguém (recalculado) | descartado | ninguém | `GradePlan.Conflict` | o mundo | Não |
| 16 | PlayerGround / PlayerClearedPlants | `PlayerWorldChangeHandler.java:52,54,116` | Zelador, nivelamentos | idem; teto 16.384 colunas (`PlayerGround.java:MAX_COLUMNS`) | marca mais velha sai ao estourar o teto | `WorkMarksSavedData` | nenhum | marcas | Não; Regra 334 "para sempre" contradiz o teto (S4) |
| 17 | Conteúdo dos baús | jogador, profissões, `ColonySupply.appear/craft`, `BiomeConstructionSupply.stock` | `ColonyChests`, `ChestInventoryReader` | `ChestDepositor/Withdrawer`, `PublicChests.store`, jogador | os mesmos | chunk (vanilla) | `VillageChestRule.mayTake` | o inventário do baú | **ESCRITOR FORA DO DONO**: o jogador também usa (VC-FEATURE-0001); criação sem origem (VC-CONFLICT-0005/0006) |
| 18 | Blocos do mundo | vanilla, jogador, `SiteOpening`, calçador, Zelador, mineiro | todos | construtor, Zelador, mineiro, lenhador, `StrayBlocks`, `BenchUpkeep`… | idem | chunk | `BlockProtection` | o mundo | **ESCRITOR FORA DO DONO**: Regra 364 vs mineiro e outros (VC-CONFLICT-0003/0007) |
| 19 | GraphModeSavedData | `GraphModeSavedData.get` | `RoadGraphRefresh:376`, `RoadMapSync:129`, `GraphModeCommand:47` | `GraphModeCommand.set` (`:74-86`) | n/a | ela mesma, sem versão | `RoadGraphMode.parse` (desconhecido volta a ATUAL) | o saved data | Não; grafo salvo foi montado noutro modo até a releitura |
| 20 | ProfessionPolicy | `ProfessionPolicySavedData.get` | `VillagerRegistration:171`, `VillagerScanner:151`, `FarmerWork:178`, `ResourceSearches` | `ProfessionPolicyNetworking:40` | n/a | ela mesma, sem versão | `ProfessionPolicySet` | o saved data | Não; mudar a política não reatribui quem já tem função [HIPÓTESE, não verifiquei] |
| 21 | VillageFocus / atenção | calculado, sem estado (`VillageFocus.java:50,98`) | `ColonyCycleRunner`, `VillageDetectionHandler:437` | n/a | n/a | n/a | n/a | posição do jogador no tick | Não. Comentários "5 minutos" velhos (03 §10) |
| 22 | MineMarks / WorkMemory | `MineMarks` (recusas); `WorkMemory.save` agrega 7 memórias | mineiro, pastor, fazendeiro, lenhador | os próprios módulos | `MineClaims.retainOnly` por ciclo; `FarmOwners` revalida contra `WORKERS` | `WorkMarksSavedData`, `WorkMemorySavedData`, sem versão | `WorkMemoryKeys.uuid` | memórias | Não; chaves de colônia absorvida não migram (CF-SAVE-10) |

## Estados com mais de uma fonte de verdade (resumo)

WORKERS (registro × entidade), STORAGES (posição × baú), CONSTRUCTIONS (`pending` × `projects`), BUILDINGS (caixa × blocos), MINES (registro × túneis), WorkTargets × WALK_TARGET, HOME × POI × baú, RoadIndex × grafo.
Escritor fora do dono: CONSTRUCTIONS (fusão), BUILDINGS (8 removedores), MINES (remove+abre), WALK_TARGET (5+), baús (jogador), blocos (Regra 364).

## Resumo

| ID | Sistemas | Status | Severidade | Já registrado |
|---|---|---|---|---|
| CF-SAVE-01 | Colônia × Construções × Persistência | Confirmado no código; efeito [HIPÓTESE] | S3 | novo |
| CF-SAVE-02 | Persistência × Construções × Reparo | Código confirmado; reabertura [HIPÓTESE] | S3 | novo |
| CF-SAVE-03 | Persistência × Construções | Falso positivo (crash); resíduo S4 | S4 | hipótese da ficha construcao |
| CF-SAVE-04 | Persistência × Construções | Falso positivo; decisão do autor | S4 | novo (nota) |
| CF-SAVE-05 | Persistência × Tarefas | Falso positivo | S4 | ficha persistencia |
| CF-SAVE-06 | Persistência × Estoque | Falso positivo | S4 | novo (nota) |
| CF-SAVE-07 | Persistência × Estoque | Falso positivo | S4 | novo (nota) |
| CF-SAVE-08 | Persistência × População × Estoque | Confirmado (poda ausente de propósito) | S3 | parcial (PhantomWorkerLog) |
| CF-SAVE-09 | Persistência × Estoque × População | Confirmado, janela [INFERÊNCIA] | S4 | parcial (javadoc) |
| CF-SAVE-10 | Colônia × Persistência | Confirmado; fusão pela metade é FP | S4 | VC-SAVE-0003 (parcial) |
| CF-SAVE-11 | Persistência (`SaveMigration`) | Confirmado no código | S3 | novo |
| CF-SAVE-12 | Persistência × estáticos | Confirmado | S3 | VC-BUG-0012, VC-SAVE-0002, VC-DEBT-0001 |
| CF-SAVE-13 | Persistência | [HIPÓTESE] | S4 | novo (nota) |

## Unknowns

- Se `WALK_TARGET` é persistido pelo vanilla (afirmo que não, sem ler o fonte).
- Ordem de escrita dos arquivos do `PersistentStateManager` e se um crash pode separar `ColonySavedData` de `WorkMarksSavedData`.
- Se o reparo realmente reabre uma obra descartada em `ConstructionResume.java:246`; sem GameTest.
- Quais testes cobrem `ConstructionResume.java:97, :124, :246` (só nomes lidos).
- Se mudar a política de profissão reatribui trabalhadores existentes.
- Conteúdo de `MaeWorkStore.requests` por colônia e se a fusão o afeta.
- `commit` real do HEAD é `75fcf13a`; o cabeçalho usa `5c807933` como pedido.
