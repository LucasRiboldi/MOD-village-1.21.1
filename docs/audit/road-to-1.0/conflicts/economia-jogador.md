# Conflitos econômicos e com o jogador

Commit `5c807933`. Grupo ECO. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura de código; nada executado.
Etiquetas: [FATO] código lido, [HIPÓTESE], [FALSO POSITIVO], [NÃO VERIFICADO].

---

## Cenário 1 — Estoque × Profissões

### CF-ECO-01 — `ColonySupply.take`/`craft` gasta ingrediente de qualquer ofício, sem reserva

- **Sistemas:** Construtor (`BuilderMaterials`) × Carpinteiro/Pedreiro/Fundidor (estoque e reservas)
- **Estado compartilhado:** inventário dos baús da vila (não há saldo nem reserva em memória, `fabric/integration/ChestInventoryReader.java:275-283`)
- **Condições:** peça da obra ausente dos baús, mas receita fechada com ingredientes que outro ofício guarda (tora, tábua, pedregulho)
- **Fluxo:** `BuilderMaterials.takeMaterial` (`fabric/work/BuilderMaterials.java:97,104`) → `ColonySupply.take` (`fabric/integration/ColonySupply.java:65-77`) → `craft` (`:153-209`) → `makeWhatIsMissing` desce até `RECIPE_DEPTH=2` (`:49,162,233-270`) → `ColonyChests.withdraw` dos ingredientes (`:199-201`) e depósito do produto (`:203`). Nenhuma consulta a `BuildReserve`, `StockRules` ou `StockReserve` (grep em `ColonySupply.java`: zero ocorrências). `StockRules.logsThatMayBeConverted` só é usado na meta (`core/coordination/ColonyGoals.java:415`) e `rawThatMayBeSmelted` só no fundidor (`fabric/work/SmelterWork.java:296,372`).
- **Evidência:** [FATO] ausência de reserva em `take`/`craft`. [HIPÓTESE] o efeito: tora que a obra pede direto (`stripped_*_log`) vira tábua para fabricar uma escada.
- **Impacto:** a obra consome a matéria-prima de outra peça da própria obra; o carpinteiro/fundidor perdem o cru. Não há saldo para auditar.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: baú com 8 toras de carvalho, obra pede `oak_stairs` e 8 `stripped_oak_log`; sem tábua nem escada. Depois de `take`, restam toras para o descasque?
- **Invariante violado:** reserva da obra aberta (P3b, `BuildReserve.java:15-22`; Regra 340 / ADR-062).
- **Quem decide:** código (defeito), com escolha do autor sobre quem tem precedência.
- **Correção proposta:** `craft` de `take` recusa ingrediente com `BuildReserve.buildNeedOf(colony, ing) > contagem - uso`, exceto quando a peça é da própria obra.
- **Teste necessário:** GameTest acima (falha hoje).
- **Já registrado:** VC-CONFLICT-0004 (confirmado e detalhado).

### CF-ECO-02 — Ordem de estoque (`ItemStock`) gasta cru da obra em andamento

- **Sistemas:** `ItemStock` (carpinteiro, pedreiro, fundidor; prioridade PRODUCTION) × Construtor
- **Estado compartilhado:** baús; reserva `StockReserve.of(item)` (`fabric/work/StockReserve.java`)
- **Condições:** obra em `BUILDING` (não `WAITING_RESOURCES`) e item de estoque abaixo da reserva
- **Fluxo:** `openOrders` só cede à obra se `buildWaits` (`fabric/work/ItemStock.java:104-108,130`); `step` idem (`:161`); depois chama `ColonySupply.stockToward` (`:181-182`) → `craft`. `BuildReserve.takenFromTheBuild` só é chamado em `CraftingSteps.java:196` (meta de adiantamento), nunca em `ItemStock`. `takenFromTheBuild` só olha ingrediente direto da receita (`BuildReserve.java:53-59`), não o segundo degrau (tora → tábua → escada).
- **Evidência:** [FATO] ausência da chamada em `ItemStock`. [HIPÓTESE] frequência: depende da reserva por classe (`BlockReserve`).
- **Impacto:** estoque "um pouco de tudo" come a pedra/tábua que a obra ainda vai pôr; a obra cai em `WAITING_RESOURCES` e depois em suprimento por "aparecer" (CF-ECO-13).
- **Severidade proposta:** S2
- **Como reproduzir:** obra `BUILDING` pedindo 40 lajes; baú com 40 pedras; deixar `ItemStock.openOrders` abrir ordem de laje/tijolo; contar pedras.
- **Invariante violado:** a obra aberta reserva o cru que ainda vai pôr (`BuildReserve.java:16`).
- **Quem decide:** código.
- **Correção proposta:** `ItemStock.step` chama `takenFromTheBuild` (e estende a 2 degraus) antes de `stockToward`.
- **Teste necessário:** GameTest `ItemStock` com obra `BUILDING` e cru contado.
- **Já registrado:** novo (parente de VC-CONFLICT-0004).

### CF-ECO-03 — Composteira come folhas e sementes sem olhar a obra e perde o pó de osso

- **Sistemas:** `BenchPassives.compost` (fazendeiro) × Construtor / Lenhador (folha), Fazendeiro (semente)
- **Estado compartilhado:** baús da vila
- **Condições:** bancada do fazendeiro presente; ≥7 de qualquer item da tag `LEAVES` ou excesso de semente
- **Fluxo:** `BenchPassives.java:178-207`: varre `Registries.ITEM` por `ItemTags.LEAVES` (`:195`), `withdraw` de todos os múltiplos de 7 (`:199`), `ChestDepositor.deposit(chests.getFirst(), BONE_MEAL, meal)` (`:207`) com retorno ignorado. Sem `BuildReserve`.
- **Evidência:** [FATO] sem reserva e retorno ignorado. [HIPÓTESE] que a planta peça folha como bloco (jardins).
- **Impacto:** folha trazida pelo lenhador some; se o primeiro baú estiver cheio, o pó de osso se perde junto com a folha.
- **Severidade proposta:** S2
- **Como reproduzir:** 14 `oak_leaves` no baú, primeiro baú da lista lotado; rodar `compost`.
- **Invariante violado:** conservação de item (VC-BUG-0005) e reserva da obra.
- **Quem decide:** código.
- **Correção proposta:** descontar `buildNeedOf` e conferir o retorno do depósito antes de retirar.
- **Teste necessário:** GameTest `BenchPassives` com baú de destino cheio.
- **Já registrado:** novo.

### CF-ECO-04 — Fundidor segura areia "pela reserva" e o pedreiro não moi

- **Sistemas:** `SmelterGathers` × `Crusher` (reserva de cru)
- **Estado compartilhado:** areia e pedregulho nos baús
- **Condições:** areia > 0 em baú, mas reservada à obra
- **Fluxo:** o fundidor larga o pedido ("held by the reserve", `fabric/work/SmelterGathers.java:70-79`); o pedreiro só mói se falta areia: `sandShortAhead` soma a areia-bloco e o vidro que a obra pede (`fabric/work/Crusher.java:89-100`) e `askTheMason` roda todo ciclo (`fabric/event/ColonyCycleRunner.java:336`). Se a areia reservada cobre a falta, nada falta; se não cobre, o pedreiro mói.
- **Evidência:** [FALSO POSITIVO]. As duas contas usam o mesmo `buildNeedOf`, então não há impasse; o único atrito é o moer lento.
- **Impacto:** nenhum além de espera.
- **Severidade proposta:** S0
- **Como reproduzir:** n/a
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** nenhum
- **Já registrado:** não aplicável.

---

## Cenário 2 — Trabalhadores × Baús

### CF-ECO-05 — Item perdido quando o baú do ofício enche (e mais três pontos iguais)

- **Sistemas:** Fazendeiro, Pastor, Fazendeiro (composteira) × `ChestDepositor`
- **Estado compartilhado:** baú do trabalhador
- **Condições:** baú do ofício sem lugar
- **Fluxo:** `fabric/work/FarmerChores.java:368-374` e `ShepherdWork.java:365-371` só logam "lost". Lenhador/mineiro/pastor-coleta têm fallback (`PublicChests.store`, `fabric/integration/PublicChests.java:66`). Pontos extras: `FlockHarvest.depositDrops` → `deposit` sem retorno nem log (`fabric/work/FlockHarvest.java:116-121,150-160`); `cookSurplusMeat` retira o cru (`:142`) e deposita o assado ignorando o resto (`:146`); composteira (CF-ECO-03).
- **Evidência:** [FATO].
- **Impacto:** colheita, lã, carne e pó de osso desaparecem; o ofício produziu à toa.
- **Severidade proposta:** S3
- **Como reproduzir:** encher o baú do fazendeiro e rodar `store`.
- **Invariante violado:** conservação de item.
- **Quem decide:** código.
- **Correção proposta:** um único `depositOrStore` com fallback `PublicChests.store` e, sem lugar, não retirar.
- **Teste necessário:** `ProfessionChestOverflowGameTest` estendido por ofício.
- **Já registrado:** VC-BUG-0005 (os três últimos pontos são novos).

### CF-ECO-06 — Dois trabalhadores com o mesmo baú

- **Sistemas:** `ChestScanner`/`HomeChestMoves`/`BedChoice` × `StorageRegistry`
- **Estado compartilhado:** `StorageRegistry`
- **Condições:** troca de cama, adoção, mudança de baú
- **Fluxo:** adoção filtra `storages.isTaken` (`fabric/integration/ChestScanner.java:267`); mover baú idem (`HomeChestMoves.java:103`); troca de cama é sempre em par (`core/coordination/BedPlan.java:164-165`), então o baú segue a cama (`fabric/work/BedChoice.java:268-313`). `StorageRegistry.register` substitui sem checar (`core/storage/service/StorageRegistry.java:42`) e a restauração do save também (`fabric/event/ServerLifecycleHandler.java:121`).
- **Evidência:** [FALSO POSITIVO] no fluxo normal. [HIPÓTESE] residual: save adulterado ou restaurado depois de corrupção registra dois donos.
- **Impacto:** nenhum no uso normal.
- **Severidade proposta:** S1
- **Como reproduzir:** restaurar `WorkMarksSavedData.workerChests` com dois trabalhadores na mesma posição.
- **Invariante violado:** "um trabalhador, um baú" (`WorkerStorage.java:50-53`).
- **Quem decide:** código.
- **Correção proposta:** `restore` usar `isTaken`.
- **Teste necessário:** unitário `StorageRegistry`.
- **Já registrado:** novo (S1).

### CF-ECO-07 — `HomeChestMoves` perde itens ao mover o baú

- **Sistemas:** `HomeChestMoves` × jogador / trabalhador
- **Estado compartilhado:** o baú de casa
- **Condições:** baú com recibo de instalação do mod
- **Fluxo:** copia o NBT (`HomeChestMoves.java:112`), põe o novo, restaura (`:131`), registra (`:133`). Recusa: fora da casa, duplo, sem recibo, nomeado (`:159`), aberto por jogador (`:163`), moldura de terceiro (`:166`).
- **Evidência:** [FALSO POSITIVO]. Item preservado; baú do jogador (sem recibo, nomeado ou aberto) é intocável.
- **Impacto:** nenhum.
- **Severidade proposta:** S0
- **Como reproduzir:** n/a
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** já existe `ChestPlacer`-GameTests (não lidos).
- **Já registrado:** não aplicável.

### CF-ECO-08 — Aldeão adota baú nomeado ou do jogador na mesma sala

- **Sistemas:** `ChestScanner.findFreeChest` × baú do jogador
- **Estado compartilhado:** baú qualquer em linha livre da cama de um aldeão
- **Condições:** jogador guarda coisas em baú na casa de um aldeão sem baú
- **Fluxo:** `findFreeChest` (`ChestScanner.java:227-285`) testa raio, `isTaken`, BigHouse, mesma sala e marca de ofício (`ChestMarker.allows`, `:166-207`); não testa `hasCustomName` (o nome só é lido em `VillageChests.java:187`, `ChestInventories.java:66`, `HomeChestMoves.java:159`). Registrado, o baú sai da lista livre (`VillageChests.java:157-163`), recebe moldura de ofício e participa do alívio (CF-ECO-09).
- **Evidência:** [FATO] ausência do teste de nome. A sala comum com cama vanilla é o caso.
- **Impacto:** o "nome na bigorna" (único opt-out, CF-ECO-16) deixa de proteger neste caso; o jogador acha o baú com moldura e carga de colheita.
- **Severidade proposta:** S2
- **Como reproduzir:** baú nomeado "Meu tesouro" ao lado da cama de um aldeão desempregado recém-contratado.
- **Invariante violado:** "Nomeado pelo jogador: é dele" (`VillageChests.java:187-190`).
- **Quem decide:** código.
- **Correção proposta:** `findFreeChest` ignora baú com nome fora da lista padrão.
- **Teste necessário:** GameTest `ChestScanner` com baú nomeado.
- **Já registrado:** novo.

### CF-ECO-09 — Alívio e "baús cheios" mexem no baú do jogador e inflam a fome de armazém

- **Sistemas:** `ProfessionChestOverflow` × baús livres do jogador × `UrgentPlans`
- **Estado compartilhado:** baús "públicos" (`VillageChests.around`), `FULL`/`NEEDS_STORAGE`
- **Condições:** jogador com baús sem nome dentro da caixa da vila
- **Fluxo:** `publicChestsOf` usa `ColonyChests.nearestFirst` menos os de ofício (`ProfessionChestOverflow.java:172-178`); `spread` mede lotação com esses baús (`:115,132`); `relieve` esvazia os 10 últimos slots de qualquer baú cheio, do jogador inclusive (`:231-235`); `FULL` ≥0,8 marca `needsStorage` (`:100-103`) e `UrgentPlans.of` põe o armazém na frente de tudo (`fabric/work/UrgentPlans.java:43`). `StoragePlans.forColony` só proíbe armazém consecutivo (`fabric/work/StoragePlans.java:35-37`).
- **Evidência:** [FATO] fluxo. [HIPÓTESE] que o baú cheio do jogador mantém `FULL` e gera armazéns alternados com outras obras.
- **Impacto:** itens do jogador reorganizados; a vila constrói armazéns para um depósito que ela não consegue esvaziar.
- **Severidade proposta:** S2
- **Como reproduzir:** 3 baús sem nome lotados na caixa; contar plantas de armazém ao longo de 10 dias.
- **Invariante violado:** baú do jogador é só a opção "sem nome" (VC-FEATURE-0001), mas a lotação dele não é da colônia.
- **Quem decide:** autor (regra de produto) e código.
- **Correção proposta:** `measureFullness` só com baús de ofício e baús que a colônia criou.
- **Teste necessário:** GameTest `measureFullness` com baús de jogador cheios.
- **Já registrado:** novo (parente de VC-FEATURE-0001).

### CF-ECO-10 — Baús cheios impedem o armazém que os alivia

- **Sistemas:** Metas (`ColonyGoals`) × `ProfessionChestOverflow` × `BiomeConstructionSupply.stock`
- **Estado compartilhado:** espaço nos baús
- **Condições:** vila com baús lotados de itens sem demanda (pedra, folha, semente) e sem tora
- **Fluxo:** a meta é "o guardado + o que cabe" (`ColonyGoals.java:119-135`, `wood = owned + woodRoom`); sem espaço o lenhador não recebe tarefa. O armazém precisa de tábua; se `logs == 0` não há meta de tábua (`:415`). O despacho tenta fazer aparecer a peça, mas `stock` devolve false com "every colony chest is full" (`fabric/integration/BiomeConstructionSupply.java:341-348`); as obras ficam em espera.
- **Evidência:** [HIPÓTESE]: cada elo é [FATO], mas o encadeamento não foi reproduzido; baús com 10 slots reservados (`ProfessionChestOverflow.java:34`) podem destravar.
- **Impacto:** vila parada em espera de armazém com baú cheio de lixo.
- **Severidade proposta:** S2
- **Como reproduzir:** encher todos os baús com cobblestone e folhas, zerar tora, abrir obra de armazém.
- **Invariante violado:** a obra não fica refém do estoque (Regra 148, `BuildClosing`).
- **Quem decide:** código/autor.
- **Correção proposta:** o suprimento de emergência do armazém ignora o teto de compartimentos ou esvazia a pilha mais barata.
- **Teste necessário:** GameTest com baús lotados e obra `storage_small`.
- **Já registrado:** novo.

---

## Cenário 3 — Prioridades × Produção

### CF-ECO-11 — `TaskPriority.SURVIVAL` não é usado por ninguém

- **Sistemas:** `TaskPriority` × Fazendeiro / ColonyCycle
- **Estado compartilhado:** fila de tarefas (`TaskService.availableFor`, `core/task/service/TaskService.java:98`)
- **Condições:** vila com fome
- **Fluxo:** grep de `SURVIVAL`: só a declaração (`core/task/model/TaskPriority.java:26`). Comida é criada com `PRODUCTION` (`fabric/work/FarmRound.java:88`; `ColonyCycle.java:331-332`). A regra da doc "uma colônia com fome não ergue casa" (`TaskPriority.java:10-12`) não está na prioridade.
- **Evidência:** [FATO].
- **Impacto:** a fome só pesa na contratação (Regra 233, `ColonyCycle.java:~395`), não no despacho.
- **Severidade proposta:** S1
- **Como reproduzir:** n/a
- **Invariante violado:** doc de `TaskPriority`.
- **Quem decide:** autor (regra de produto).
- **Correção proposta:** ou apagar o nível, ou usá-lo na comida abaixo de `FOOD_PER_BED`.
- **Teste necessário:** `TaskPriorityTest` + cenário de fome.
- **Já registrado:** novo.

### CF-ECO-12 — Duas escritas de prioridade por ciclo para as mesmas tarefas

- **Sistemas:** `ConstructionSupplyDispatches.prioritizeRoute` × `ColonyCycle.prioritizeOpenRequests` × `SmelterWork` (`ClayOnRequest`)
- **Estado compartilhado:** `Task.priority`
- **Condições:** obra em `WAITING_RESOURCES`; rota passa por recurso intermediário (ex.: tora para tábua)
- **Fluxo:** por ciclo: `prioritizeForCycle` sobe as tarefas da rota a `CONSTRUCTION_MATERIAL` (`fabric/event/ColonyCycleRunner.java:306`; `ConstructionSupplyDispatches.java:211-222`); logo depois `ColonyCycle.run` → `requestMissing` rebaixa a `PRODUCTION` os pedidos acima de `constructionHands` (`ColonyCycle.java:355-363`), e atribui já na linha seguinte (`:195`). Se o recurso da rota não está na demanda da obra, `constructionHands = 0` e a promoção é desfeita. O fundidor usa a prioridade lida no momento para decidir se a argila "surge" (`SmelterWork.java:227-228`; `ClayOnRequest.java:~54`).
- **Evidência:** [HIPÓTESE]: ordem lida, efeito não reproduzido.
- **Impacto:** a promoção da rota não chega à atribuição para o recurso intermediário; a argila surge ou não conforme o ciclo.
- **Severidade proposta:** S2
- **Como reproduzir:** obra esperando `oak_stairs`, tora no baú faltando; ler a prioridade da tarefa de tora na atribuição.
- **Invariante violado:** "Materiais que destravam a obra têm precedência" (`TaskPriority.java:29`).
- **Quem decide:** código.
- **Correção proposta:** um só escritor; `requestMissing` respeita a promoção da rota.
- **Teste necessário:** GameTest que lê `task.priority()` depois de `ColonyCycle.run`.
- **Já registrado:** novo.

### CF-ECO-13 — O despacho cria a peça em 2 ciclos e mascara a cadeia quebrada

- **Sistemas:** `ConstructionSupplyDispatches` × `BiomeConstructionSupply` × Lenhador/Mineiro/Carpinteiro
- **Estado compartilhado:** baú do construtor; `SupplyGapLedger`
- **Condições:** qualquer peça que demore mais de 2 ciclos de 30 s (viagem, árvore longe, `TREE_WAITS_BEFORE_PLANTING=20`)
- **Fluxo:** `renewForCycle` (`ColonyCycleRunner.java:333`) → `watch` conta ciclo sem progresso (`ConstructionSupplyDispatches.java:158-170`) → 2 ciclos (`BiomeConstructionSupply.java:113`) → `stockForConstruction` (`:184`) → `stock` deposita (`:330-350`). A guarda `isNatural` não é consultada (`BiomeConstructionSupply.java:158`; só `NaturalSupplyGameTest`). `BuilderMaterials.supply` também força o surgimento quando `routeExists` (`BuilderMaterials.java:~280`). O progresso zera por qualquer aumento do baú, até do jogador (`:158-166`).
- **Evidência:** [FATO] fluxo e guarda desligada.
- **Impacto:** tora, pedra, terra aparecem em 1 minuto; lenhador e mineiro nunca são cobrados; só o `supply-gaps.jsonl` registra.
- **Severidade proposta:** S3
- **Como reproduzir:** lenhador sem árvore a 100 blocos, obra pedindo tora: tora aparece em ~60 s.
- **Invariante violado:** ADR-028 §5 e ADR-034 §9 ("o natural nunca aparece").
- **Quem decide:** autor (ADR) e código.
- **Correção proposta:** ligar `isNatural` ou emendar a ADR com a lista real.
- **Teste necessário:** GameTest "tora não surge em produção".
- **Já registrado:** VC-CONFLICT-0005 (e VC-CONFLICT-0006 para o item sem origem).

### CF-ECO-14 — Laço de dependência entre ofícios (construtor, carpinteiro, lenhador, fundidor, pedreiro)

- **Sistemas:** `SupplyRoutes`, `CraftsmanRequest`, `FurnaceFeed`, `Crusher`
- **Estado compartilhado:** grafo de receitas e tarefas
- **Condições:** construtor espera tábua, carpinteiro espera tora, lenhador sem árvore; fundidor espera areia do pedreiro, pedreiro espera pedra lisa do fundidor
- **Fluxo:** `SupplyRoutes` corta ciclo por `visiting` (`fabric/integration/SupplyRoutes.java:34-36`) e profundidade 5 (`:16,30`). No nível de item o grafo é acíclico: mineiro → {pedreiro (areia, `Crusher.java:117`), fundidor (pedra, vidro)}; pedreiro não alimenta fundidor com pedra lisa; vidro só pede areia. A fornalha não usa combustível (`SmelterWork.java:50,306,459`). O fim do laço "obra espera → lenhador sem árvore" é a surgimento de CF-ECO-13.
- **Evidência:** [FALSO POSITIVO] para laço entre ofícios; o que existe é espera até o surgimento forçado (CF-ECO-13).
- **Impacto:** nenhum laço permanente; espera de 1 minuto.
- **Severidade proposta:** S1
- **Como reproduzir:** n/a
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** unitário que percorre `SupplyRoutes` sobre todos os itens de planta e garante `CYCLE` ausente em rota disponível (ver "Cadeias produtivas").
- **Já registrado:** não aplicável.

### CF-ECO-15 — Pedido ou reserva que nunca se libera (`MaterialRequests`, `DemandRetries`, `CraftsmanRequest`)

- **Sistemas:** `MaterialRequests`, `DemandRetries`, `CraftsmanRequest`
- **Estado compartilhado:** mapas em memória
- **Condições:** obra encerrada ou pedido sem executor
- **Fluxo:** `MaterialRequests` só observa (`fabric/work/MaterialRequests.java:17-20`), tem LRU de 256 (`:25-32`) e `clear` (`:48`). `CraftsmanRequest` recusa pedido sem executor (`fabric/work/CraftsmanRequest.java:126-133`) e abre um pedido por família (`:113-117`); `CraftingSteps.produceForWork` percorre todas as peças da família (`CraftingSteps.java:114-152`), então um pedido preso não bloqueia as demais. `DemandRetries` guarda contador por dia e não tem remoção (`core/coordination/DemandRetries.java:15-29`), só `restore`.
- **Evidência:** [FALSO POSITIVO] para reserva presa; [FATO] que `DemandRetries` só cresce com o número de chaves (`DemandKey`).
- **Impacto:** vazamento pequeno.
- **Severidade proposta:** S1
- **Como reproduzir:** n/a
- **Invariante violado:** nenhum relevante
- **Quem decide:** código
- **Correção proposta:** podar `DemandRetries` com `day` antigo.
- **Teste necessário:** unitário de poda.
- **Já registrado:** novo (S1).

---

## Cenário 4 — Jogador × Colônia

### CF-ECO-16 — Baús do jogador usados pela colônia

- **Sistemas:** `VillageChests`, `PublicChests`, `ColonyGoals` × jogador
- **Estado compartilhado:** baús sem nome dentro da caixa da vila
- **Condições:** jogador guarda em baú sem nome (ou com nome padrão) na vila
- **Fluxo:** `VillageChests.around` (`VillageChests.java:151-193`) só exclui nome, cama privada, ofício, BigHouse; `ColonySupply.take`/`craft` retiram deles (`ColonySupply.java:66-77`); `PublicChests.store` deposita sem teto de compartimentos (`PublicChests.java:66`); a meta de colheita soma o espaço deles (`ColonyGoals.java:119-135`: "colhe até os baús encherem").
- **Evidência:** [FATO].
- **Impacto:** itens do jogador somem na obra; o lenhador enche o baú dele de tora.
- **Severidade proposta:** S3
- **Como reproduzir:** baú sem nome com diamante e 64 tábuas na vila; observar `VC_FLOW`.
- **Invariante violado:** expectativa do jogador sobre posse (`VillageChests.java:16-17`).
- **Quem decide:** autor (Regras 45, 143, 243).
- **Correção proposta:** marca por jogador ou lista de baús aceitos; aviso na ajuda.
- **Teste necessário:** GameTest de opt-out.
- **Já registrado:** VC-FEATURE-0001.

### CF-ECO-17 — "Bloco do jogador nunca é quebrado" só vale para folha

- **Sistemas:** `BlockProtection` × Construção/Zelador/Mina/Lenhador × construções do jogador
- **Estado compartilhado:** blocos do mundo
- **Condições:** estrutura do jogador fora da vila original e fora de obra da colônia
- **Fluxo:** `isPlayerPlaced` só testa folha `PERSISTENT` (`BlockProtection.java:249-251`; javadoc `:35-41`: "o mod não tem como saber"). `mayBreak` (`:59-64`), `mayDigOut` (`:81-85`) e `mayBuildOver` (`:96-100`) usam esse teste e são chamados por ~30 pontos (`SitePreparation`, `SiteSmoothing`, `WorldPathTerrain`, `FarmPlots`, `GroundSmoothing`…).
- **Evidência:** [FATO] limitação; [NÃO VERIFICADO] se a escolha de lote impede qualquer lote sobre bloco artificial do jogador.
- **Impacto:** cabana ou muro do jogador dentro do lote planejado pode ser limpo.
- **Severidade proposta:** S3
- **Como reproduzir:** muro de tábuas do jogador dentro da pegada de um lote livre.
- **Invariante violado:** "nunca destruir bloco colocado pelo jogador" (`BlockProtection.java:20-23`).
- **Quem decide:** código/autor.
- **Correção proposta:** o lote recusa pegada com bloco artificial fora de `StreetSurface` e `BUILDINGS`.
- **Teste necessário:** GameTest de lote sobre estrutura do jogador.
- **Já registrado:** novo.

### CF-ECO-18 — `PlayerGround` e `PlayerClearedPlants`

- **Sistemas:** `PlayerGround`, `PlayerClearedPlants` × Zelador, nivelamento, `TreeNursery`
- **Estado compartilhado:** conjunto de colunas no save (`WorkMarksSavedData`)
- **Condições:** jogador quebrou chão natural, árvore, muda ou flor
- **Fluxo:** `broke`/`placed` marcam coluna (`PlayerGround.java:34-45`); `isMarked` é consultado por 8 pontos de nivelamento (`SiteSmoothing:164`, `UnderPieceFill:151`, `DoorClearing:84`, `GradeSurvey:313`, `GroundSmoothing:187,362`, `PathPaving:280`, `PathSupport:76`). `PlayerClearedPlants.observe` (`:35`) barra o plantio. Teto 16384 colunas cada (`PlayerGround.java:26,71`; `PlayerClearedPlants.java:27,65`); a mais velha sai.
- **Evidência:** [FALSO POSITIVO] no uso normal. [FATO] residual: depois de 16384 marcas a mais antiga é esquecida e a coluna volta a ser nivelável.
- **Impacto:** escavação grande do jogador perde proteção.
- **Severidade proposta:** S1
- **Como reproduzir:** quebrar 16385 colunas.
- **Invariante violado:** "fica marcada para sempre" (`PlayerGround.java` javadoc).
- **Quem decide:** autor.
- **Correção proposta:** teto maior ou marca por região.
- **Teste necessário:** unitário do teto.
- **Já registrado:** novo (S1).

### CF-ECO-19 — Aldeão do jogador adotado e despido do ofício vanilla

- **Sistemas:** `VillagerScanner` / `VanillaProfessionGuard` × jogador (trading hall)
- **Estado compartilhado:** `VillagerEntity` dentro da caixa da colônia
- **Condições:** aldeão adulto não-nitwit na caixa
- **Fluxo:** registra todo vivo (`fabric/integration/VillagerScanner.java:155-158`); `VanillaProfessionGuard.strip` troca a profissão por `NONE` e solta o `JOB_SITE` (`fabric/integration/VanillaProfessionGuard.java:~50-80`) quando ele recebe ofício da colônia; `hiring` o torna empregável (`:150-152`, `canWork` `:332`).
- **Evidência:** [FATO]. [HIPÓTESE] que o aldeão sem ofício vanilla não abra mais as trocas (comportamento vanilla).
- **Impacto:** o aldeão de troca do jogador vira lenhador e perde as trocas.
- **Severidade proposta:** S3
- **Como reproduzir:** bibliotecário preso numa cela dentro da caixa.
- **Invariante violado:** respeito ao comportamento vanilla (`VillagerScanner.java:~315`).
- **Quem decide:** autor.
- **Correção proposta:** ignorar aldeão com nome, preso ou com trocas de nível ≥2.
- **Teste necessário:** GameTest de aldeão com trocas.
- **Já registrado:** VC-FEATURE-0004 (a perda do ofício vanilla é um detalhe novo).

### CF-ECO-20 — Construtor empurra o jogador (e animais) para outro bloco

- **Sistemas:** `BuilderWork`/`BuilderApproach.shoveOutOf` × jogador, gado domado
- **Estado compartilhado:** espaço do bloco alvo
- **Condições:** qualquer `LivingEntity` viva parada onde o bloco vai; obra insiste 60 tiques
- **Fluxo:** `BuilderWork.java:366-373` (`SHOVE_AFTER=60`, `:109`) → `shoveOutOf` filtra `LivingEntity::isAlive` (`BuilderApproach.java:80-98`) → `requestTeleport` (`:94`).
- **Evidência:** [FATO].
- **Impacto:** o jogador é teleportado sem aviso, inclusive para fora de uma parede ou sobre buraco; cão domado também.
- **Severidade proposta:** S3
- **Como reproduzir:** ficar parado no vão de uma porta em obra.
- **Invariante violado:** o jogador nunca é movido pela colônia.
- **Quem decide:** código.
- **Correção proposta:** excluir `PlayerEntity` e `TameableEntity`; adiar a peça.
- **Teste necessário:** GameTest com mock player.
- **Já registrado:** VC-BUG-0007.

### CF-ECO-21 — Tronco do jogador (até 8, sem copa) é cortado

- **Sistemas:** `TreeHarvester` × jogador
- **Estado compartilhado:** troncos
- **Condições:** grupo de tronco sem copa viva com ≤8 troncos fora de vila/obra
- **Fluxo:** `TreeHarvester.java:133-145` e `:254` (`BARE_TRUNK_LIMIT=8`); `BlockProtection` não distingue tronco (`:20-41`).
- **Evidência:** [FATO].
- **Impacto:** poste de tora ou torre pequena do jogador é lenha.
- **Severidade proposta:** S3
- **Como reproduzir:** 4 toras empilhadas num campo.
- **Invariante violado:** Regra 3.
- **Quem decide:** autor (limite escolhido).
- **Correção proposta:** exigir contato com `dirt`/`grass`/folha viva antes de colher.
- **Teste necessário:** `aTallBareTrunkIsStillNotATree` simétrico para 4 toras sobre pedra.
- **Já registrado:** VC-FEATURE-0005.

---

## Extras

### CF-ECO-22 — Areia produzida por três vias, uma sem teto

- **Sistemas:** `Crusher` (pedreiro) × `SurfaceGatheringWork` (fundidor) × `ClayOnRequest`
- **Estado compartilhado:** areia nos baús
- **Condições:** pedido de obra com fundidor
- **Fluxo:** o britador diz que vem primeiro (`Crusher.java` javadoc; `askTheMason` `:58`); o fundidor coleta no deserto ou à beira d'água (`BiomeConstructionSupply.java:431-445`); `ClayOnRequest` deposita 16 de areia/cacto no baú do fundidor quando o baú tem 0 (`ClayOnRequest.java:36,62-72`) e o teto só vale para argila (`stored = clay ? storedClay : 0`, `:66`; javadoc "cada um com o seu teto"). `SmelterWork.java:227` chama antes da busca.
- **Evidência:** [FATO] ausência de teto para areia e cacto; o britador passa a perder a vez toda vez que o baú zera.
- **Impacto:** areia aparece sem limite enquanto houver pedido de obra; o britador fica sem uso.
- **Severidade proposta:** S2
- **Como reproduzir:** obra pedindo 200 vidros, baú sem areia: contar `VC_SUPPLY` `SURFACE_ON_REQUEST`.
- **Invariante violado:** Regra 381 ("cada um com o seu teto") e prioridade do britador (Regra 311).
- **Quem decide:** autor.
- **Correção proposta:** teto de areia/cacto guardado, ou ordem: britador primeiro.
- **Teste necessário:** GameTest `ClayOnRequest` com areia.
- **Já registrado:** novo (parente de VC-CONFLICT-0006).

---

## Cadeias produtivas

Fonte: `core/worker/service/ProfessionRegistry.java:35-52`; produção por `typeFor` (`core/coordination/ColonyCycle.java:~420-437`); rota por `SupplyRoutes.inBiome` (`fabric/integration/SupplyRoutes.java:21-82`) e `BiomeConstructionSupply.directSourceInBiome` (`:368`, `isVillageWood :399`, `isMineResource :414`, `isSurfaceResource :431`). A fornalha é uma conversão baú→baú sem combustível (`SmelterWork.java:306,459`).

| Recurso | Produtor | De quê | Laço / lacuna |
|---|---|---|---|
| Tora | Lenhador | árvore em pé | só a espécie do bioma (`isVillageWood`); no deserto só com árvore ao alcance (`:411`). Outra espécie: sem produtor, surge (CF-ECO-13) |
| Tábua, escada, laje de madeira | Carpinteiro | tora | meta `ColonyGoals`; também `ColonySupply.craft` instantâneo do construtor (CF-ECO-01) |
| Tora descascada | Carpinteiro (`CraftingSteps.strip`) | tora | `SupplyRoutes.java:45-55` |
| Pedregulho, arenito, carvão, ferro cru, calcita | Mineiro | rocha | só a pedra da paleta + carvão, ferro, calcita (`isMineResource`) |
| Granito, diorito, andesito, deepslate, tuff, cobre, quartzo | **nenhum** | n/a | fora de `ResourceType`; `NO_ROUTE` → surge; `isNatural` os considera natureza (tag `BASE_STONE_OVERWORLD`) e a guarda está desligada |
| Pedra, pedra lisa, arenito liso | Fundidor | pedregulho/arenito (`SupplyRoutes:70-76`) | reserva `rawThatMayBeSmelted` |
| Tijolo de pedra, laje, arenito cortado | Pedreiro | pedra | `CraftFamily.MASONRY` |
| Areia | Fundidor (superfície), Pedreiro (britador), surge (`ClayOnRequest`) | deserto/água, pedregulho 2:1 duas vezes | CF-ECO-22 |
| Vidro, vidraça | Fundidor (`CraftFamily.METAL` contém "glass") | areia | depende de areia (acíclico) |
| Argila, tijolo, terracota | Fundidor (superfície/fornalha) | argila no alcance | surge sob pedido (Regras 301/308, teto 64) e terracota "aparece" (`AppearingPieces.java:23-32`); `STOCKED_AFTER_MISSES` repete a lista (`BuilderMaterials.java:70`) |
| Lã branca | Pastor | ovelha | cores: corante surge (`DropIngredients.java:41`) |
| Trigo, batata, cenoura, beterraba | Fazendeiro | plantação | meta por cama (`FOOD_PER_BED=8`) |
| Feno | Fazendeiro (`CRAFT_FARM`) | trigo | aparece mesmo assim (`AppearingPieces`) |
| Terra, flor, grama | Fazendeiro / Fundidor | solo / superfície | `SOIL_GATHERED`/`SURFACE_GATHERED` |
| Lanterna, corrente, funil, trilho | Fundidor (`CRAFT_METAL`) | ferro cru (mineiro) → lingote (fundidor) | rota "no papel": surge depois de 4 faltas (`BuilderMaterials.java:61-70`) |
| Gelo, neve | Fundidor só em bioma nevado (`isSurfaceResource :438`) | n/a | aparece sempre (`AppearingPieces`) |
| Linha, osso, couro, pena, corante, drops de bicho | **nenhum ofício** | n/a | surgem por `DropIngredients.isAutomatic` |

**Laços:** nenhum no grafo de itens; `SupplyRoutes` corta ciclo (`:34-36`) e profundidade (`:16,30`). **Sem produtor:** itens de drop e corante, rochas fora da paleta (granito, diorito, andesito, deepslate, tuff), cobre, quartzo, redstone, lápis, madeira de espécie estranha ao bioma. Todos dependem do suprimento por surgimento, sem a guarda `isNatural`.

---

## Resumo

| ID | Sistemas | Status | Severidade | Já registrado |
|---|---|---|---|---|
| CF-ECO-01 | Construtor × reserva (`ColonySupply.take`) | confirmado [FATO] | S3 | VC-CONFLICT-0004 |
| CF-ECO-02 | `ItemStock` × obra em andamento | confirmado (código); frequência [HIPÓTESE] | S2 | novo |
| CF-ECO-03 | Composteira × obra, perda de pó de osso | confirmado [FATO] | S2 | novo |
| CF-ECO-04 | Fundidor × Britador (reserva de areia) | falso positivo | S0 | n/a |
| CF-ECO-05 | Ofícios × baú cheio (perda) | confirmado [FATO] | S3 | VC-BUG-0005 (+3 pontos novos) |
| CF-ECO-06 | Dois trabalhadores, um baú | falso positivo (residual S1) | S1 | novo |
| CF-ECO-07 | `HomeChestMoves` perde item | falso positivo | S0 | n/a |
| CF-ECO-08 | Adoção de baú nomeado/do jogador | confirmado [FATO] | S2 | novo |
| CF-ECO-09 | Alívio e fome de armazém × baús do jogador | [FATO] fluxo, efeito [HIPÓTESE] | S2 | novo |
| CF-ECO-10 | Baús cheios × armazém | [HIPÓTESE] | S2 | novo |
| CF-ECO-11 | `SURVIVAL` sem uso | confirmado [FATO] | S1 | novo |
| CF-ECO-12 | Dupla escrita de prioridade | [HIPÓTESE] | S2 | novo |
| CF-ECO-13 | Despacho em 2 ciclos mascara a cadeia | confirmado [FATO] | S3 | VC-CONFLICT-0005/0006 |
| CF-ECO-14 | Laço entre ofícios | falso positivo | S1 | n/a |
| CF-ECO-15 | Reserva/pedido que não libera | falso positivo (+ vazamento S1) | S1 | novo |
| CF-ECO-16 | Baús do jogador usados | confirmado [FATO] | S3 | VC-FEATURE-0001 |
| CF-ECO-17 | Proteção de bloco do jogador só em folha | [FATO] limitação; lote [NÃO VERIFICADO] | S3 | novo |
| CF-ECO-18 | `PlayerGround`/`PlayerClearedPlants` | falso positivo (teto 16384 S1) | S1 | novo |
| CF-ECO-19 | Aldeão do jogador adotado/despido | confirmado [FATO] | S3 | VC-FEATURE-0004 |
| CF-ECO-20 | Construtor teleporta o jogador | confirmado [FATO] | S3 | VC-BUG-0007 |
| CF-ECO-21 | Tronco do jogador ≤8 | confirmado [FATO] | S3 | VC-FEATURE-0005 |
| CF-ECO-22 | Areia por três vias sem teto | confirmado [FATO] | S2 | novo |

## Unknowns

- [NÃO VERIFICADO] a escolha de lote recusa pegada com bloco artificial do jogador (CF-ECO-17).
- [NÃO VERIFICADO] `ChestPlacer`/`ChestSpawner` por inteiro; `ChestMarker` colocar moldura em baú do jogador (CF-ECO-08).
- [NÃO VERIFICADO] se o aldeão com `NONE` abre as trocas (CF-ECO-19) e se a mina quebra granito/andesito em passagem.
- Linhas com `~` são aproximadas.
