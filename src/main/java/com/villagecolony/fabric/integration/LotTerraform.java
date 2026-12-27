package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A terraplanagem do lote — fase 1 do plano do autor (15-10), aplicada em 2026-10-20.
 *
 * <p>O plano manda <b>não afrouxar</b> o critério da obra e <b>preparar o terreno</b>. A casa pronta
 * continua com a base exatamente no nível da rua (Regra 19); o que muda é que um lote de chão
 * irregular, com cada coluna a até {@link #MAX_CUT} blocos acima ou {@link #MAX_FILL} abaixo da rua, é aceito como aplainável
 * ({@link LotLevel}) e aplainado aqui, na abertura da obra, antes de a preparação de fundação
 * conferir a base: o que sobra acima da base é cortado, e o que falta abaixo é aterrado com o chão
 * do bioma. A fase 2 é a vila inteira (a montanha em subida de 1 em 1).
 *
 * <p>Só se corta o chão do bioma — nunca peça da vila gerada, obra da colônia ou fluido — e só se
 * aterra sobre ar ou planta. Na bancada da floresta, 81% das recusas de lote eram relevo (52% fora
 * da janela vertical, 29% fora do nível da rua).
 */
public final class LotTerraform {

    /**
     * Quanto chão acima da rua uma coluna pode ter e ainda ser cortada (Regra 459): até 8, só o chão do bioma. O
     * lote aplainado precisa de 2 lados acessíveis ({@link LotAccess}).
     */
    static final int MAX_CUT = 8;

    /** Quanto abaixo da rua uma coluna pode estar e ainda ser aterrada, com o chão do bioma (Regras 111 e 459). */
    static final int MAX_FILL = 4;

    /** Corredor da obra e transição de um bloco por coluna até a encosta (Regra 131). */
    static final int RING = 6;

    private LotTerraform() {
    }

    /**
     * Se a coluna com chão em {@code groundY} pode ser levada a {@code baseY}: o que se corta é chão
     * do bioma que o jogador não pôs e tem base embaixo (Regra 771), o que se aterra é vazio.
     */
    static boolean columnLevels(ServerWorld world, int x, int z, int groundY, int baseY) {
        if (groundY - baseY > MAX_CUT || baseY - groundY > MAX_FILL) {
            return false;
        }

        for (int y = baseY + 1; y <= groundY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(pos);

            if (!LotGround.isBiomeGround(world, pos) || !state.getFluidState().isEmpty()
                    || BlockProtection.isColonyBuilt(pos) || EditLedger.isPlayers(pos) || besideFluid(world, pos)) {
                return false;
            }
        }

        if (groundY > baseY && !hasBase(world, new BlockPos(x, baseY, z))) {
            return false;
        }

        for (int y = groundY + 1; y <= baseY; y++) {
            BlockState state = world.getBlockState(new BlockPos(x, y, z));

            if (!LotGround.isNothing(state) || !state.getFluidState().isEmpty()) {
                return false;
            }
        }

        return true;
    }

    /** Se, tirado o chão de cima, sobra a base ou um vão que a {@link FoundationPreparation} aterra. */
    private static boolean hasBase(ServerWorld world, BlockPos base) {
        return !world.getBlockState(base).getCollisionShape(world, base).isEmpty()
                || FoundationPreparation.fillableDepth(world, base).isPresent();
    }

    /**
     * Quanto chão há acima de {@code ground} até o céu, se todo ele pode ser cortado — o corredor que
     * corta degraus na encosta (Regra 70, autor 2026-10-22). Corta-se o que o lote cortaria
     * ({@link #columnLevels}): chão do bioma, sem fluido nem fluido ao lado, sem obra da colônia nem
     * peça da vila gerada; ar e planta no meio passam.
     *
     * @return quantos blocos há acima, 0 se nenhum; vazio se a coluna não deixa ou passa de {@code maxCut}
     */
    public static OptionalInt cutAbove(ServerWorld world, BlockPos ground, int maxCut) {
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ground.getX(), ground.getZ()) - 1;
        int depth = top - ground.getY();

        if (depth <= 0) {
            return OptionalInt.of(0);
        }

        if (depth > maxCut) {
            return OptionalInt.empty();
        }

        for (int y = ground.getY() + 1; y <= top; y++) {
            BlockPos pos = new BlockPos(ground.getX(), y, ground.getZ());
            BlockState state = world.getBlockState(pos);

            if (LotGround.isNothing(state) && state.getFluidState().isEmpty()) {
                continue;
            }

            if (!LotGround.isBiomeGround(world, pos) || !state.getFluidState().isEmpty()
                    || BlockProtection.isColonyBuilt(pos) || besideFluid(world, pos)
                    || (!LotGround.isNaturalGround(state) && BlockProtection.isVillageOriginal(world, pos))) {
                return OptionalInt.empty();
            }
        }

        return OptionalInt.of(depth);
    }

    /**
     * Se o bloco encosta em água ou lava: cortá-lo abriria o lote para o fluido — na bancada da taiga,
     * o lote aplainado à beira do oceano frio deixou o construtor 76% bloqueado.
     */
    private static boolean besideFluid(ServerWorld world, BlockPos pos) {
        for (net.minecraft.util.math.Direction side : net.minecraft.util.math.Direction.values()) {
            if (side != net.minecraft.util.math.Direction.DOWN && !world.getFluidState(pos.offset(side)).isEmpty()) {
                return true;
            }
        }

        return false;
    }

    /**
     * Aplaina a pegada da obra até a base — a cota da rua da planta, a mesma que
     * {@link FoundationPreparation} confere logo depois.
     *
     * @return quantos blocos foram cortados ou aterrados
     */
    public static int level(ServerWorld world, ConstructionProject project) {
        return level(world, project, new java.util.HashMap<>());
    }

    /**
     * O mesmo, anotando em {@code taken} o que se cortou, item por item, para quem chama guardar — nada que a
     * colônia corta some (R-059 do estudo v2, Regra 110).
     */
    public static int level(ServerWorld world, ConstructionProject project, java.util.Map<Item, Integer> taken) {
        Blueprint blueprint = project.blueprint();

        if (!blueprint.hasStreetLayer()) {
            return 0;
        }

        int baseY = project.origin().y() + blueprint.streetLayer();
        int[] filled = new int[1];
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, project.colonyId(), project.origin());
        int moved = levelFootprint(world, project.origin().x(), project.origin().z(),
                blueprint.size().x(), blueprint.size().z(), baseY, taken, filled, chests);

        // O aterro é chão que surge: uma linha por lote, com o total (Regra 111).
        Supplies.record(com.villagecolony.core.coordination.SupplyException.FOUNDATION_GROUND, project.colonyId(),
                "lot fill", filled[0]);

        if (moved > 0) {
            moved += cutRing(world, project.origin().x(), project.origin().z(),
                    blueprint.size().x(), blueprint.size().z(), baseY, taken, chests);
        }

        if (moved > 0) {
            VillageColonyMod.LOGGER.info("Colony {} levelled the lot of {} at {} — {} blocks cut or filled",
                    project.colonyId(), blueprint.id(), project.origin(), moved);
            // Medida do jogo da 0.4.84 (lote em pedestal ou em buraco, com muro em volta): o degrau entre a base e o chão.
            VillageColonyMod.LOGGER.info("VC_LOT_EDGE colony={} blueprint={} base={} {}",
                    project.colonyId().toString().substring(0, 8), blueprint.id(), baseY,
                    edgeReport(world, project.origin().x(), project.origin().z(), blueprint.size().x(), blueprint.size().z(), baseY));
        }

        return moved;
    }

    /**
     * O degrau em volta do lote: para cada coluna do anel a 1, 2 e 3 blocos da pegada, a diferença entre o chão dela e a
     * base. Diz o maior degrau, quantas colunas do anel de 1 bloco passam de 1 de diferença e onde fica o maior.
     */
    static String edgeReport(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY) {
        int worst = 0;
        int steep = 0;
        BlockPos worstAt = null;

        for (int ring = 1; ring <= 3; ring++) {
            for (int x = originX - ring; x < originX + sizeX + ring; x++) {
                for (int z = originZ - ring; z < originZ + sizeZ + ring; z++) {
                    boolean onRing = x == originX - ring || x == originX + sizeX + ring - 1
                            || z == originZ - ring || z == originZ + sizeZ + ring - 1;
                    if (!onRing || !world.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }
                    int ground = groundNear(world, x, z, baseY);
                    int step = Math.abs(ground - (baseY - 1));
                    if (ring == 1 && step > 1) {
                        steep++;
                    }
                    if (step > worst) {
                        worst = step;
                        worstAt = new BlockPos(x, ground, z);
                    }
                }
            }
        }

        return "maxStep=" + worst + " steepRing1=" + steep + " worstAt=" + (worstAt == null ? "-" : worstAt.toShortString());
    }

    /** O chão da coluna perto da base: o primeiro bloco sólido, sem folha, de 8 acima a 8 abaixo dela. */
    private static int groundNear(ServerWorld world, int x, int z, int baseY) {
        BlockPos.Mutable at = new BlockPos.Mutable(x, baseY + 8, z);
        for (; at.getY() >= baseY - 8; at.move(0, -1, 0)) {
            BlockState state = world.getBlockState(at);
            if (!state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES) && !state.getCollisionShape(world, at).isEmpty()) {
                return at.getY();
            }
        }
        return baseY - 9;
    }

    /** O corredor e a rampa da Regra 131: base junto da casa, subida de um bloco por coluna. */
    static int cutRing(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY) {
        return cutRing(world, originX, originZ, sizeX, sizeZ, baseY, new java.util.HashMap<>(), List.of());
    }

    /** @param chests para onde vai a árvore que estava no chão cortado (Regra 615) */
    static int cutRing(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY,
            java.util.Map<Item, Integer> taken, List<ColonyPos> chests) {
        int[] filled = new int[1];
        int moved = 0;

        for (int dx = -RING; dx < sizeX + RING; dx++) {
            for (int dz = -RING; dz < sizeZ + RING; dz++) {
                if (dx >= 0 && dx < sizeX && dz >= 0 && dz < sizeZ) {
                    continue;
                }

                int x = originX + dx;
                int z = originZ + dz;
                int fromX = dx < 0 ? -dx : Math.max(0, dx - sizeX + 1);
                int fromZ = dz < 0 ? -dz : Math.max(0, dz - sizeZ + 1);
                int target = baseY + Math.max(fromX, fromZ) - 1;
                Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, baseY, MAX_CUT);
                BlockPos support = new BlockPos(x, target - 1, z);

                if (ground.isEmpty() || ground.get().getY() <= target || PlayerGround.isMarked(x, z) // Regra 334
                        || VillageRoad.isPaving(world, ground.get())
                        || !world.getBlockState(support).isSideSolidFullSquare(world, support,
                                net.minecraft.util.math.Direction.UP)
                        || !columnLevels(world, x, z, ground.get().getY(), target)
                        || touchesTheVillage(world, x, z, ground.get().getY(), target)) {
                    continue;
                }

                fellTree(world, ground.get(), chests);

                BlockState surface = world.getBlockState(ground.get());
                BlockState displaced = world.getBlockState(new BlockPos(x, target, z));
                moved += levelColumn(world, x, z, ground.get().getY(), target, taken, filled);
                put(world, new BlockPos(x, target, z), surface);
                Item surfaceItem = surface.getBlock().asItem();
                if (surfaceItem != Items.AIR) {
                    taken.computeIfPresent(surfaceItem, (item, count) -> count == 1 ? null : count - 1);
                }
                Item displacedItem = displaced.getBlock().asItem();
                if (displacedItem != Items.AIR) {
                    taken.merge(displacedItem, 1, Integer::sum);
                }
            }
        }

        return moved;
    }

    /**
     * Se o corte desta coluna levaria peça da vila gerada que não é solo natural — a parede de arenito
     * liso das casas do deserto conta como chão do bioma, e o corredor não foi validado com o lote.
     */
    private static boolean touchesTheVillage(ServerWorld world, int x, int z, int groundY, int baseY) {
        for (int y = baseY + 1; y <= groundY; y++) {
            BlockPos pos = new BlockPos(x, y, z);

            if (!LotGround.isNaturalGround(world.getBlockState(pos)) && BlockProtection.isVillageOriginal(world, pos)) {
                return true;
            }
        }

        return false;
    }

    /** Aplaina cada coluna da pegada que pode ser levada à base; a que não pode fica como está. */
    static int levelFootprint(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY) {
        return levelFootprint(world, originX, originZ, sizeX, sizeZ, baseY, new java.util.HashMap<>());
    }

    static int levelFootprint(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY,
            java.util.Map<Item, Integer> taken) {
        return levelFootprint(world, originX, originZ, sizeX, sizeZ, baseY, taken, new int[1], List.of());
    }

    /** O mesmo, contando em {@code filled[0]} quantos blocos de chão o aterro pôs (Regra 111). */
    static int levelFootprint(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY,
            java.util.Map<Item, Integer> taken, int[] filled, List<ColonyPos> chests) {
        int moved = 0;

        for (int dx = 0; dx < sizeX; dx++) {
            for (int dz = 0; dz < sizeZ; dz++) {
                int x = originX + dx;
                int z = originZ + dz;
                Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, baseY, MAX_CUT);

                if (ground.isEmpty() || ground.get().getY() == baseY
                        || !columnLevels(world, x, z, ground.get().getY(), baseY)) {
                    continue;
                }

                fellTree(world, ground.get(), chests);
                moved += levelColumn(world, x, z, ground.get().getY(), baseY, taken, filled);
            }
        }

        return moved;
    }

    /** A árvore apoiada neste chão sai inteira, tronco e copa, antes de ele mudar de altura (Regra 615). */
    private static void fellTree(ServerWorld world, BlockPos ground, List<ColonyPos> chests) {
        if (TreeClearing.isTree(world.getBlockState(ground.up()))) {
            TreeClearing.growthAbove(world, ground.getX(), ground.getZ(), ground.getY(), chests);
        }
    }

    /** Troca o bloco e o assina no diário como {@code lote}: sem isso ele saía como mod sem autor (Regra 771). */
    private static void put(ServerWorld world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state, Block.NOTIFY_ALL);
        EditLedger.mod(world, pos, state, "lote");
    }

    private static int levelColumn(ServerWorld world, int x, int z, int groundY, int baseY,
            java.util.Map<Item, Integer> taken, int[] filled) {
        int moved = 0;

        // A planta de cima da coluna cortada sairia flutuando: vai junto.
        BlockPos plant = new BlockPos(x, groundY + 1, z);

        if (groundY > baseY && LotGround.isNothing(world.getBlockState(plant)) && !world.getBlockState(plant).isAir()) {
            put(world, plant, Blocks.AIR.getDefaultState());
        }

        for (int y = groundY; y > baseY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState cut = world.getBlockState(pos);
            Item item = cut.getBlock().asItem();

            if (item != Items.AIR && !LotGround.isNothing(cut)) {
                taken.merge(item, 1, Integer::sum);
            }

            put(world, pos, Blocks.AIR.getDefaultState());
            moved++;
        }

        for (int y = groundY + 1; y <= baseY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            put(world, pos, VillageBiomes.foundationGroundAt(world, pos).getDefaultState());
            moved++;
            filled[0]++;
        }

        return moved;
    }
}
