package com.villagecolony.fabric.work;

import com.villagecolony.fabric.work.BuilderWork.Job;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.integration.SnapshotHistory;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.model.ConstructionOutcome;
import com.villagecolony.core.construction.model.SkipReason;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.BiomeConstructionSupply;
import com.villagecolony.fabric.integration.BiomeBlueprints;
import net.minecraft.block.Block;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Assentar um bloco da planta, e voltar às peças adiadas quando o apoio delas
 * mudou — separado de {@link BuilderWork} em 2026-09-24, quando ele passou de
 * 500 linhas. Os comentários vieram junto sem mudança.
 */
public final class BuilderPlacement {

    private BuilderPlacement() {
    }

    /**
     * Põe um bloco, se houver material e lugar.
     *
     * @return false quando a obra não pode continuar agora
     */
    static boolean placeOne(
            ServerWorld world,
            ConstructionProject project,
            Job job,
            UUID workerId,
            BlueprintBlock block,
            BlockPos target) {

        Optional<Block> material = MinecraftTypeAdapter.toBlock(block.block());

        if (material.isEmpty()) {
            // O jogo não conhece este bloco — datapack que saiu, versão
            // que mudou. Riscar é melhor que travar a obra para sempre.
            VillageColonyMod.LOGGER.warn(
                    "Project {} asks for {}, which this game does not have — skipped",
                    project.id(),
                    block.block());

            project.markPlaced(block);

            return true;
        }

        if (BlockShaping.isNeverPlaced(material.get().getDefaultState())) {
            // A lava da planta não surge sozinha — 2026-09-30. A posição
            // fica vazia e a obra segue.
            VillageColonyMod.LOGGER.info(
                    "Project {} leaves {} empty — lava is never placed by the colony",
                    project.id(),
                    target.toShortString());

            project.markPlaced(block);

            return true;
        }

        boolean irrigation = FarmIrrigation.isIrrigation(project, material.get().getDefaultState());
        if (irrigation && !FarmIrrigation.prepare(world, project)) {
            project.defer(block, ConstructionOutcome.skipped(project.worldPositionOf(block), SkipReason.UNSUPPORTED),
                    supportFingerprint(world, target));
            VillageColonyMod.LOGGER.info("VC_FARM_WATER_WAIT project={} at={} reason=protected_or_unsupported",
                    project.id(), target.toShortString());
            return true;
        }

        // O bloco da planta já está no lugar — 2026-10-03. Com a terra da base
        // sendo construída, terra sobre terra viraria cavar e repor; aqui ela
        // conta como assentada, sem tirar material do baú. Peça de outra madeira também (Regra 262).
        if (acknowledgeExisting(world, project, block, target)) {
            return true;
        }

        if (BuriedPieces.shapePenFloor(world, project, block, target)) {
            project.markPlaced(block);
            laid(world, job, workerId, block, target, "pen floor");
            return true;
        }

        BlockState state = shaped(world, project, block, material.get(), target);

        // A horta surge, sem gastar recurso da vila — decisão do autor, 2026-10-14. Canteiro
        // (farmland), água, caminho e cultivo não têm item de inventário e a cadeia de material
        // falhava ("could not make farmland"), travando a obra nos últimos blocos (playtest
        // hquYC03AAc). Aqui eles são moldados no local, garantindo primeiro o chão de que o
        // canteiro/cultivo precisa — como o enchimento da mina já surgia.
        //
        // Só sobre lugar livre: a Regra 3 continua valendo — bloco posto (planks, peça de vila) não
        // é sobrescrito (BuilderGameTest.farmlandDoesNotReplaceAPlacedBlock).
        boolean mayShapeHere = world.getBlockState(target).isReplaceable()
                || BuriedPieces.mayReplaceGround(world, project.blueprint(), block, target)
                || BlockShaping.tillsTheGround(world, state, target);

        if (mayShapeHere && BlockShaping.isShapedFromTheGround(state) && !BlockShaping.isNeverPlaced(state)) {
            BlockShaping.groundFor(world, state, target);
            world.setBlockState(target, state, Block.NOTIFY_ALL);
            com.villagecolony.fabric.integration.EditLedger.mod(world, target.toImmutable(), state, "obra"); // Regra 345
            com.villagecolony.fabric.integration.PlacedLogs.note(target, state, "build:" + project.blueprint().id());
            project.markPlaced(block);
            com.villagecolony.fabric.integration.Supplies.record(com.villagecolony.core.coordination.SupplyException.SHAPED_GROUND, project.colonyId(),
                    block.block().path(), 1);
            laid(world, job, workerId, block, target, "shaped from the ground");

            return true;
        }

        if (!world.getBlockState(target).isReplaceable()
                && !BuriedPieces.mayReplaceGround(world, project.blueprint(), block, target)
                && !BlockShaping.tillsTheGround(world, state, target)
                && !WayClearing.mayTakeTheSpot(world, project.blueprint(), material.get(), target)) {
            // Já tem coisa ali, e não é planta natural (Regra 416): pode ser peça de
            // vila, pode ser construção do jogador. A Regra 3 manda não
            // mexer, e a obra segue sem este bloco.
            if (WayClearing.isPenWall(project.blueprint(), material.get())) {
                // Cerca de curral nunca é riscada sem estar de pé (Regra 416): espera o estorvo mudar; o fim da obra
                // (Regra 148) e a ronda do pastor cuidam do resto.
                project.defer(block, ConstructionOutcome.skipped(project.worldPositionOf(block), SkipReason.UNSUPPORTED),
                        supportFingerprint(world, target));
                VillageColonyMod.LOGGER.info("VC_PEN_FENCE_GAP version=1 project={} at={} blocked={} rule=416",
                        project.id(), target.toShortString(), world.getBlockState(target).getBlock());

                return true;
            }

            VillageColonyMod.LOGGER.info(
                    "Project {} skips {} — {} is in the way",
                    project.id(),
                    target,
                    world.getBlockState(target).getBlock());

            project.markPlaced(block);

            return true;
        }

        // Cama, porta e baú não ficam de fora por falta de apoio: ganham o chão embaixo (C-02, 2026-10-22).
        if (!state.canPlaceAt(world, target) && FunctionalPieces.isFunctional(state)) {
            if (FunctionalPieces.support(world, target, state)) {
                com.villagecolony.fabric.integration.Supplies.record(com.villagecolony.core.coordination.SupplyException.FOUNDATION_GROUND, project.colonyId(),
                        "ground under " + block.block().path(), 1);
            }
        }

        if (!state.canPlaceAt(world, target) && project.failsForTheLastTime(block)) {
            // Quinta falha ao pôr: a peça é pulada e o erro fica no log — ADR-036 item 6.
            SnapshotHistory.warn(project.colonyId(),
                    "VC_SUPPLY_ERROR version=1 piece={} profession=BUILDER attempts={} reason=placement failed at {}",
                    block.block(), ConstructionProject.PLACEMENT_FAILURES_BEFORE_SKIP, target.toShortString());

            if (FunctionalPieces.isFunctional(state)) {
                FunctionalPieces.missing(block.block(), target, "no way to hold it after five tries");
            }

            project.markPlaced(block);

            return true;
        }

        if (!state.canPlaceAt(world, target)) {
            // Tocha sem parede, porta sem chão. Não é bloco colocado e
            // também não é uma obra que deva acordar outro construtor a
            // cada ciclo: fica pendente até a leitura do apoio mudar.
            ConstructionOutcome.Skipped outcome = ConstructionOutcome.skipped(
                    project.worldPositionOf(block), SkipReason.UNSUPPORTED);
            project.defer(block, outcome, supportFingerprint(world, target));

            VillageColonyMod.LOGGER.info(
                    "Project {} defers {} at {} — nothing holds it",
                    project.id(),
                    block.block(),
                    target.toShortString());

            BuilderWork.finish(job, workerId, "the next piece has no physical support at " + target.toShortString());

            return false;
        }

        if (PottedPlant.isPotted(state)) {
            // <b>O vaso com planta é montado, e pago</b> — 2026-09-19. O
            // bloco não tem item e ninguém o traria; o que a colônia tem
            // é o vaso e a planta, e é deles que ele sai: a cadeia existe
            // dentro da colônia, então ela é usada (ADR-028).
            //
            // Espera pelos dois como esperaria por qualquer material: a
            // Regra 27 continua valendo, só que sobre os ingredientes em
            // vez de sobre um item que não existe.
            if (!BlockShaping.assemblePotted(world, project, job, workerId, block, target, state)) {
                return false;
            }

            return true;
        }

        Optional<Item> taken = BuilderMaterials.takeMaterial(world, project, material.get());

        // Terracota, feno e argila que a vila não tem aparecem no lugar (AppearingPieces).
        if (taken.isEmpty() && AppearingPieces.appears(material.get())) {
            world.setBlockState(target, state, Block.NOTIFY_ALL);
            com.villagecolony.fabric.integration.EditLedger.mod(world, target.toImmutable(), state, "obra"); // Regra 345
            com.villagecolony.fabric.integration.PlacedLogs.note(target, state, "build:" + project.blueprint().id());
            project.markPlaced(block);
            com.villagecolony.fabric.integration.Supplies.record(com.villagecolony.core.coordination.SupplyException.APPEARING_PIECE, project.colonyId(),
                    block.block().path(), 1);
            laid(world, job, workerId, block, target, "appeared");

            return true;
        }

        if (taken.isEmpty()) {
            // Falta de material: a peça espera de lado e a obra segue pelas
            // outras (autor, 2026-10-08 — o celeiro parou 817 blocos por um
            // funil). Volta quando o material chega (reconsiderDeferredPieces).
            // As outras do mesmo material vão junto, sem ele ir a cada uma para nada (Regra 815).
            if (project.hasOtherMaterialThan(block)) {
                int aside = project.deferMaterial(block.block());
                ActionJournal.action(workerId, "SET_ASIDE", block.block().path(), aside, target, "no material");

                VillageColonyMod.LOGGER.info(
                        "Project {} sets {} of {} aside, first at {} — not in the colony chests yet; it goes on"
                                + " with the next piece",
                        project.id(), aside, block.block(), target.toShortString());

                return true;
            }

            // Era a última: o construtor aguarda, e o suprimento a faz aparecer
            // na quarta tentativa (ADR-036 item 6).
            BuilderMaterials.waitForResources(project, job, workerId, block);

            return false;
        }

        // O que se assenta é o que saiu do baú, e não o que a planta
        // pediu: a colônia não inventa matéria. O substituto veste o
        // estado da planta no que os dois tiverem em comum — senão uma
        // viga deitada trocada de espécie sairia em pé.
        BlockState placed = MaterialChoice.isExact(material.get(), taken.get())
                ? state
                : MaterialChoice.dressedLike(state, taken.get());

        world.setBlockState(target, placed, Block.NOTIFY_ALL);
        com.villagecolony.fabric.integration.EditLedger.mod(world, target.toImmutable(), placed, "obra"); // Regra 345
        com.villagecolony.fabric.integration.PlacedLogs.note(target, placed, "build:" + project.blueprint().id());

        BuriedPieces.placeSecondHalf(world, project.blueprint(), block, target, placed);

        project.markPlaced(block);
        laid(world, job, workerId, block, target, "");

        // A única passagem em que uma peça de verdade encosta no mundo,
        // e é por isso que a conta da barreira sai daqui: as outras
        // quatro saídas de placeOne riscam o bloco, e riscado não é
        // assentado. Sem este número o relatório da sessão absolvia a
        // Regra 28 sem ter tido o que medir — o E31.
        return true;
    }

    /** Peça resolvida pelas mãos dele, posta ou moldada: é o sinal de trabalho e zera o prazo da tarefa (Regras 50 e 814). */
    private static void laid(ServerWorld world, Job job, UUID workerId, BlueprintBlock block, BlockPos target, String how) {
        ActionJournal.action(workerId, "PLACED", block.block().path(), 1, target, how);
        job.placed++;
        TaskProgressWatch.progressed(job.task);

        if (world.getEntity(workerId) instanceof VillagerEntity builder) {
            builder.swingHand(Hand.MAIN_HAND);
        }
    }

    /** Dá baixa na peça presente, inclusive madeira equivalente (Regra 262). */
    static boolean acknowledgeExisting(ServerWorld world, ConstructionProject project, BlueprintBlock piece,
                                       BlockPos target) {
        Optional<Block> existing = existingMaterial(world, piece.block(), target);
        if (existing.isEmpty()) {
            return false;
        }
        if (project.markPlaced(piece)) {
            ConstructionSupplyDispatches.delivered(project.id(), existing.get().asItem());
        }
        return true;
    }

    private static Optional<Block> existingMaterial(ServerWorld world, ResourceId piece, BlockPos target) {
        if (!world.isChunkLoaded(target)) {
            return Optional.empty();
        }
        return MinecraftTypeAdapter.toBlock(piece)
                .filter(block -> BiomeBlueprints.sameRole(world.getBlockState(target), block));
    }

    /**
     * Reconhece peças prontas e reabre as que podem ser colocadas.
     *
     * <p>Para apoios, a assinatura cobre o alvo e os seis vizinhos que
     * {@link BlockState#canPlaceAt} consulta, sem gravar o mundo no core.
     */
    public static void reconsiderDeferredPieces(ServerWorld world, ConstructionProject project) {
        // Grama, relva alta e flores surgem sozinhas, sem o construtor ir até elas (Regra 55).
        GrowingPieces.appear(world, project);

        Optional<BlueprintBlock> next = project.nextBlock();
        while (next.isPresent() && acknowledgeExisting(world, project, next.get(),
                MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(next.get())))) {
            next = project.nextBlock();
        }

        // Sem mais nada a pôr, as peças que esperam material voltam todas: a
        // obra passa a esperar por elas como antes.
        boolean nothingElse = next.isEmpty();

        for (ConstructionProject.DeferredPiece piece : project.deferredPieces()) {
            BlockPos target = MinecraftTypeAdapter.toBlockPos(piece.position());

            Optional<Block> existing = existingMaterial(world, piece.block(), target);
            if (existing.isPresent()) {
                project.remaining().stream().filter(block -> project.worldPositionOf(block).equals(piece.position()))
                        .findFirst().ifPresent(project::markPlaced);
                ConstructionSupplyDispatches.delivered(project.id(), existing.get().asItem());
                continue;
            }

            if (piece.reason() == SkipReason.WAITING_MATERIAL) {
                if ((nothingElse || BuilderMaterials.isInTheChests(world, project, piece.block()))
                        && project.retry(piece)) {
                    VillageColonyMod.LOGGER.info("Project {} retries {} at {} — {}",
                            project.id(), piece.block(), target.toShortString(),
                            nothingElse ? "nothing else is left to place" : "the material arrived");
                }

                continue;
            }

            // Sem mais nada a pôr, a peça de lado por alcance também volta — playtest
            // de 11-10: a última escada do telhado ficou de lado 25 minutos, sem tarefa
            // de obra. A de lado por apoio não: sem mudança no apoio ela falharia igual.
            // E a que já ficou de lado vezes demais surge no lugar — autor, 2026-10-20: tentada para
            // sempre, a última peça inalcançável segurava a obra aberta (UnreachablePieces).
            boolean retryReach = nothingElse && piece.reason() == SkipReason.UNREACHABLE
                    && !UnreachablePieces.isCoolingDown(world, project);

            if (retryReach && UnreachablePieces.isDue(project, piece)) {
                UnreachablePieces.surge(world, project, piece);

                continue;
            }

            if (retryReach && project.retry(piece)) {
                VillageColonyMod.LOGGER.info("Project {} retries {} at {} — nothing else is left to place",
                        project.id(), piece.block(), target.toShortString());

                continue;
            }

            if (project.retryIfSupportChanged(piece, supportFingerprint(world, target))) {
                VillageColonyMod.LOGGER.info(
                        "Project {} retries {} at {} after its support changed",
                        project.id(),
                        piece.block(),
                        target.toShortString());

                continue;
            }

            // <b>E quando ela já cabe</b> — 2026-09-25, visto em jogo. As nove
            // peças do templo foram adiadas por uma versão que não apoiava a
            // peça de parede na parede que existe; a vizinhança delas nunca ia
            // mudar, e a obra ficou aberta por três sessões. A pergunta é a
            // mesma que o construtor faz ao assentar — ver shaped.
            if (piece.reason() != SkipReason.UNREACHABLE
                    && fitsNow(world, project, piece, target) && project.retry(piece)) {
                VillageColonyMod.LOGGER.info(
                        "Project {} retries {} at {} — it fits against the wall now",
                        project.id(),
                        piece.block(),
                        target.toShortString());
            }
        }
    }

    /**
     * O estado que o construtor assenta neste lugar: eixo, metade e formato
     * da planta (ADR-036 19), a direção dela, a cama pela cabeceira, e a peça
     * de parede apoiada na parede que existe.
     */
    static BlockState shaped(
            ServerWorld world,
            ConstructionProject project,
            BlueprintBlock block,
            Block material,
            BlockPos target) {

        BlockState planned = BlockShaping.withPlanStates(block, material.getDefaultState());
        BlockState state = BlockShaping.bedFacing(world, target, BlockShaping.facing(project, block, planned));

        return BlockShaping.leanOnAWall(world, target, state);
    }

    /** Se a peça adiada já se sustenta no lugar dela. */
    private static boolean fitsNow(
            ServerWorld world,
            ConstructionProject project,
            ConstructionProject.DeferredPiece piece,
            BlockPos target) {

        Optional<BlueprintBlock> block = project.remaining().stream()
                .filter(candidate -> candidate.block().equals(piece.block())
                        && project.worldPositionOf(candidate).equals(piece.position()))
                .findFirst();

        Optional<Block> material = MinecraftTypeAdapter.toBlock(piece.block());

        if (material.isPresent() && FarmIrrigation.isIrrigation(project, material.get().getDefaultState())) {
            return FarmIrrigation.prepare(world, project);
        }
        return block.isPresent()
                && material.isPresent()
                && world.getBlockState(target).isReplaceable()
                && shaped(world, project, block.get(), material.get(), target).canPlaceAt(world, target);
    }

    /** Uma representação estável do alvo e de cada bloco que pode apoiá-lo. */
    static String supportFingerprint(ServerWorld world, BlockPos target) {
        StringBuilder fingerprint = new StringBuilder(
                world.getBlockState(target).toString());

        for (Direction direction : Direction.values()) {
            fingerprint.append('|')
                    .append(direction.getName())
                    .append('=')
                    .append(world.getBlockState(target.offset(direction)));
        }

        return fingerprint.toString();
    }
}
