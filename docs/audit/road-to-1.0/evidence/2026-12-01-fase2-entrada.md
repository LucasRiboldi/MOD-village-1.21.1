# Evidência — fase 2: entrada, eventos, mixins e rede

Commit `5c807933`. Levantamento só de leitura feito por subagente sobre o fonte. O orquestrador conferiu por amostra
`ModContent.java:113-121` e `LandPathNodeMakerMixin.java:67-85`. Não houve validação dos alvos contra o JAR do
Minecraft: o `verify-mixin` não rodou, e isso fica para a fase 11.
Caminhos relativos a `src/main/java/com/villagecolony/`.

## Eventos Fabric registrados

| Evento | Onde |
|---|---|
| SERVER_STARTED, BEFORE_SAVE, SERVER_STOPPING | `fabric/event/ServerLifecycleHandler.java:50-52` |
| CHUNK_LOAD, END_SERVER_TICK, END_WORLD_TICK (`SimulatedObserver`) | `fabric/event/VillageDetectionHandler.java:140-142` |
| UseBlockCallback, PlayerBlockBreakEvents.AFTER, END_WORLD_TICK | `fabric/event/PlayerWorldChangeHandler.java:49,50,66` |
| AFTER_DEATH, MOB_CONVERSION | `fabric/event/VillagerLifecycleHandler.java:50-51` |
| SERVER_STARTED, SERVER_STOPPING, END_SERVER_TICK | `fabric/integration/BlockJournal.java:51-53`, `fabric/work/ActionJournal.java:77-79` |
| END_WORLD_TICK | `fabric/integration/EditLedger.java:82`, `ItemFlow.java:55` |
| END_SERVER_TICK | `fabric/integration/MaeSites.java:53` |
| ENTITY_LOAD, SERVER_STOPPED | `fabric/integration/SiteSignJanitor.java:78-79` |
| BLOCK_ENTITY_LOAD, BLOCK_ENTITY_UNLOAD | `fabric/integration/VillageChests.java:124-125` |
| JOIN | `fabric/network/ProfessionPolicyNetworking.java:24` |
| END_SERVER_TICK | `fabric/overlay/OverlaySync.java:23`, `RoadMapSync.java:70` |
| SERVER_STOPPING | `fabric/work/TerrainSnapshot.java:72` |
| SERVER_STARTED, SERVER_STOPPED, END_SERVER_TICK, AFTER_DEATH | `fabric/work/VillageDiary.java:60-67` |
| ENTITY_LOAD, AFTER_DEATH | `fabric/work/PenLog.java:64,69` |
| UseBlockCallback | `fabric/work/BenchPanel.java:32` |
| END_SERVER_TICK | `fabric/work/`: AnalyticsLog:38, BenchPassives:70, BenchUpkeep:65, BoxBeds:32, BuilderHome:45, BuilderPaving:91, GroundKeeper:56, HomeLeash:44, IdleHelps:66, PathPaving:82, ProfessionWatch:39, ReachMap:103, RoadGraphRefresh:104, TemporarySteps:44, ValueGoods:95, VillageHelpers:48; `fabric/world/DesertGround.java:70` |
| END_WORLD_TICK | `fabric/work/`: BlockLedger:65, EveningGathering:57, IdleRoutine:66, KeepLedger:48, LeafPassage:76, PathSupport:46, TerrainReport:40, VillagerDay:59, VillagerMoves:59 |
| CommandRegistrationCallback | `fabric/command/`: BiomeCheck:62, BlockCommand:33, GraphModeCommand:31, MaeCommand:53, SnapshotCommand:83, VillageLogCommand:32 |
| END_SERVER_TICK | `fabric/command/BiomeCheck.java:56`, `SnapshotCommand.java:84` |
| ItemGroupEvents | `fabric/content/ModContent.java:145,156,158` |
| WorldRenderEvents.LAST (cliente) | `client/ConstructionOverlayRenderer:31`, `ProfessionOverlayRenderer:24`, `RoadMapRenderer:30` |
| DISCONNECT (cliente) | `client/network/ClientProfessionPolicies.java:23` |

Não há `ENTITY_UNLOAD` nem `CHUNK_UNLOAD`. O orquestrador conferiu com `grep` em 01-12.

## Mixins

Os dois arquivos JSON declaram `required: true`, `compatibilityLevel JAVA_21` e `defaultRequire: 1`.
Não há `@Overwrite`, `@Redirect` nem `@Accessor`.
**Nenhum teste cita uma classe de mixin pelo nome.** A cobertura vem de forma indireta, pelos GameTests das classes
para as quais os mixins delegam, e pelo ArchUnit `aMixinOnlyDelegates` (`ArchitectureRulesTest.java:103-115`).

| Mixin | Alvo e método | Injeção | Cancela? | Delega a |
|---|---|---|---|---|
| `client/mixin/WorkerNameplateMixin:19,24` | `LivingEntityRenderer.hasLabel` | `@ModifyReturnValue` RETURN | não | `ClientOverlayState.drawsNameOf` |
| `ChunkGeneratorMixin:31` | `ChunkGenerator.generateFeatures` | `@Inject` HEAD | não | `VillageGround.shape` |
| `ChunkGeneratorMixin:45` | `ChunkGenerator.addStructureReferences` | `@WrapOperation` `StructureStart.getBoundingBox` | não | `VillageGround.referenceBox` |
| `FindEntityTaskMixin:21` | `FindEntityTask.create` | `@WrapOperation` | não | `WorkHours::canSocialize` |
| `GatherItemsVillagerTaskMixin:20` | `GatherItemsVillagerTask.shouldRun` | `@WrapOperation` `LookTargetUtil.canSee` | não | `WorkHours.canTalkToCurrentTarget` |
| `HostileSpawnMixin:28` | `HostileEntity.canSpawnInDark` | `@Inject` HEAD, cancelável | **sim**, `setReturnValue(false)` | `ColonyTorches.suppresses` |
| `ItemStackCraftMixin:25` | `ItemStack.onCraftByPlayer` | `@Inject` HEAD | não | `CraftedEnchant.onCrafted` |
| `LandPathNodeMakerMixin:52` | `getNodeType` | `@Inject` RETURN, cancelável | **sim**, só se o custo mudou | `ColonyPathing.forWalker`, `PenFloors.forWalker` |
| `LandPathNodeMakerMixin:67` | `getJumpOnTopNode` | `@Inject` RETURN, cancelável | **sim**, `null` se colide | lógica própria (`:77-85`), em tensão com "mixin só delega" (AGENTS.md) |
| `LandPathNodeMakerMixin:91` | `getStepHeight` em `getSuccessors` | `@WrapOperation` | não | `ColonyPathing.stepFor` |
| `MeetVillagerTaskMixin:21` | `MeetVillagerTask.method_47116` (nome intermediário) | `@WrapOperation` `LivingTargetCache.findFirst` | não | `WorkHours.canSocialize` |
| `MoveToTargetTaskMixin:28` | `MoveToTargetTask.hasFinishedPath` | `@WrapOperation` `findPathTo` | não | `ColonyPathing.legToward` |
| `VillagerDataMixin:25` | `VillagerEntity.setVillagerData` | `@ModifyVariable` HEAD | não | `VanillaProfessionGuard.filter` |
| `VillagerEntityMixin:33` | `VillagerEntity.initBrain` | `@Inject` TAIL | não | `ColonyBrainInitializer.install` |
| `VillagerEntityMixin:42` | `consumeAvailableFood`, `eatForBreeding` | `@Inject` HEAD | não | `VillagerMeals.ate` |
| `VillagerEntityMixin:48` | `loot` | `@Inject` HEAD | não | `VillagerMeals.picksUp` |
| `WorldChunkBlockChangeMixin:23` | `WorldChunk.setBlockState` | `@Inject` RETURN | não | `RoadRegionEvents.changed` |

Pontos para a fase 11:

- `MoveToTargetTaskMixin` atua sobre **todo** `MobEntity`. [HIPÓTESE] O efeito sobre mobs que não são da colônia
  depende de `legToward` devolver o destino original para eles. Isso não foi lido.
- `WorldChunkBlockChangeMixin` roda em **todo** `setBlockState` de chunk. Afeta desempenho e compatibilidade.
- `HostileSpawnMixin` muda o spawn de monstros, um comportamento global e visível para outros mods.

## Rede e comandos

- S2C: `overlay_snapshot`, `road_map`, `profession_policies_sync`. C2S: `profession_policies_request` e
  `profession_policies_update`. A atualização exige `POLICY_PERMISSION_LEVEL`
  (`ProfessionPolicyNetworking.java:33-34`).
- Comandos: `/vc log`, `/vc blocos`, `/vc salvar`, `/vc bioma [nota <texto>]`, `/vc dados`, `/vc grafo modo [modo]`
  (nível 2) e `/vc mae obra|estado|parar|reler|mostrar` (nível 2).
  [HIPÓTESE] Sem `requires`, `/vc salvar` e `/vc blocos` ficam abertos a qualquer jogador num servidor dedicado.
  A fase 11 verifica.
- `fabric.mod.json`: `depends` fabricloader ≥ 0.16.0, fabric-api, minecraft ~1.21.1, java ≥ 21; `suggests` modmenu.
