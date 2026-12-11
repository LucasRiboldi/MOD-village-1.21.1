package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyModels;
import com.villagecolony.fabric.integration.MineCamp;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A casa do mineiro surge pronta ao lado da boca da mina na fundação da vila — Regra 260.
 *
 * <p>Quando a {@code BigHouseMOD} acaba de ser posta, a fundação abre a mina pela mesma escolha de boca do mineiro
 * ({@link MineOpening}), com o arco, e põe a casa do mineiro (Regra 175) colada no arco, do mesmo molde
 * ({@link MineCamp}, Regra 412), sem obra e sem material, registrada como {@link Building} terminado — como a
 * {@code BigHouseMOD}. Com a casa registrada, {@link MineHomePlans#isOwed} não abre obra para ela. Sem boca em que o arco
 * e a casa caibam juntos, a mina abre como antes, e o mineiro e o construtor seguem pelo caminho de sempre.
 */
public final class MinerHomeFoundation {

    private MinerHomeFoundation() {
    }

    /**
     * Abre a mina e ergue a casa do mineiro colada no arco (Regra 412); verdadeiro quando a casa foi posta. Só para vila
     * sem mina. A boca só nasce onde o arco e a casa cabem juntos; sem uma assim, a mina abre como antes e a casa fica
     * para a obra ({@link MineHomePlans#isOwed}).
     */
    public static boolean ensure(ServerWorld world, Colony colony) {
        if (VillageColonyMod.MINES.of(colony.id()).isPresent()) {
            return false;
        }

        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        String opener = "foundation of colony " + colony.id();
        List<Blueprint> plans = MineHomePlans.planFor(world, colony);
        Optional<StructureTemplate> camp = plans.isEmpty() ? Optional.empty()
                : MineCamp.templateFor(world, plans.getFirst().id());
        Optional<Mine> mine = camp.flatMap(template -> MineOpening.open(world, colony.id(), center, opener,
                choice -> MineCamp.fits(world, choice.mouth(), MinecraftTypeAdapter.toDirection(choice.side()),
                        template.getSize())));

        if (mine.isEmpty()) {
            VillageColonyMod.LOGGER.info("VC_MINE_HOME colony={}: no mouth where the arch and the miner home fit "
                    + "together on foundation; the miner home stays a construction", colony.id());
            MineOpening.open(world, colony.id(), center, opener);
            return false;
        }

        BlockPos mouth = MinecraftTypeAdapter.toBlockPos(mine.get().shaft().entry());
        Blueprint plan = plans.getFirst();
        Optional<BlockBox> box = MineCamp.placeHouse(world, mouth,
                MinecraftTypeAdapter.toDirection(mine.get().shaft().descent()), camp.get(), colony.id(), plan);

        if (box.isEmpty()) {
            return false;
        }

        Building home = new Building(UUID.randomUUID(), colony.id(), plan.id(),
                new ColonyPos(box.get().getMinX(), box.get().getMinY(), box.get().getMinZ()),
                new ColonyPos(box.get().getMaxX(), box.get().getMaxY(), box.get().getMaxZ()), true);
        VillageColonyMod.BUILDINGS.register(home);
        RoadRegionEvents.buildingPlaced(colony.id());
        VillageColonyMod.LOGGER.info("VC_MINE_HOME colony={}: the miner home {} stands glued to the mine arch at {} "
                + "on foundation", colony.id(), plan.id(), box.get().getMinX() + "," + box.get().getMinY() + ","
                + box.get().getMinZ());
        settleBeds(world, colony);
        // Regra 472: o mineiro começa na casa dele.
        TradeHomeArrival.bring(world, colony, home, com.villagecolony.core.worker.model.ProfessionType.MINER);

        return true;
    }

    /**
     * Regra 405: o mineiro contratado vai para a cama junto da mina na hora, como na fundação (Regra 286), sem esperar
     * a troca do amanhecer. A contratação de outro ofício não mexe nas camas.
     *
     * @return quantos aldeões mudaram de cama
     */
    public static int settleHiredMiners(ServerWorld world, Colony colony,
            java.util.Map<java.util.UUID, com.villagecolony.core.worker.model.ProfessionType> hired) {
        if (!hired.containsValue(com.villagecolony.core.worker.model.ProfessionType.MINER) || colony.bounds().isEmpty()) {
            return 0;
        }

        return BedChoice.reassign(world, colony, colony.bounds().get());
    }

    /** Regra 286: com a casa do mineiro de pé, as camas da vila são reavaliadas já, sem esperar o amanhecer. */
    static void settleBeds(ServerWorld world, Colony colony) {
        colony.bounds().ifPresent(box -> BedChoice.reassign(world, colony, box));
    }

    /**
     * O molde da planta (o mesmo arquivo que o leitor da planta lê) girado {@code turns} quartos de volta, com o canto
     * de menor coordenada em {@code origin}.
     */
    static boolean stamp(ServerWorld world, Blueprint plan, ColonyPos origin, int turns) {
        return stamp(world, plan, origin, turns, "miner_home");
    }

    /** O mesmo molde, com a origem das toras postas no {@code VC_LOG_PLACED}. */
    static boolean stamp(ServerWorld world, Blueprint plan, ColonyPos origin, int turns, String source) {
        Optional<StructureTemplate> template = world.getStructureTemplateManager()
                .getTemplate(MinecraftTypeAdapter.toIdentifier(ColonyModels.sourceFor(plan.id())));

        if (template.isEmpty()) {
            return false;
        }

        BlockPos corner = MinecraftTypeAdapter.toBlockPos(origin).add(pivotShift(template.get().getSize(), turns));
        StructurePlacementData placement = new StructurePlacementData()
                .setRotation(rotationOf(turns))
                .setPosition(BlockPos.ORIGIN)
                .setIgnoreEntities(true)
                .setInitializeMobs(false);

        boolean placed = template.get().place(world, corner, corner, placement,
                Random.create(world.getSeed() ^ corner.asLong()), Block.NOTIFY_ALL);

        if (placed) {
            com.villagecolony.fabric.integration.PlacedLogs.scan(world, template.get().calculateBoundingBox(placement, corner), source);
            com.villagecolony.fabric.integration.DoorPaths.pave(world, template.get().calculateBoundingBox(placement, corner));
        }

        return placed;
    }

    /**
     * O giro do jogo é em volta da origem do molde; a planta girada fica no canto de menor coordenada
     * ({@link Blueprint#rotated}). O desvio leva um ao outro.
     */
    static BlockPos pivotShift(net.minecraft.util.math.Vec3i size, int turns) {
        int maxX = size.getX() - 1;
        int maxZ = size.getZ() - 1;

        return switch (Math.floorMod(turns, 4)) {
            case 1 -> new BlockPos(maxZ, 0, 0);
            case 2 -> new BlockPos(maxX, 0, maxZ);
            case 3 -> new BlockPos(0, 0, maxX);
            default -> BlockPos.ORIGIN;
        };
    }

    private static BlockRotation rotationOf(int turns) {
        return switch (Math.floorMod(turns, 4)) {
            case 1 -> BlockRotation.CLOCKWISE_90;
            case 2 -> BlockRotation.CLOCKWISE_180;
            case 3 -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        };
    }
}
