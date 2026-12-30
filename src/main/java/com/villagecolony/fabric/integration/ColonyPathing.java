package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.StreetRoute;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.PathQuestion;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Como o aldeão da colônia escolhe o trajeto — autor, 2026-10-28, depois do jogo da 0.3.104 (4 de 7 teleportes
 * noturnos saíram do meio do lago, e o aldeão cortava pelo gramado). Muda só o custo dos nós da navegação do jogo:
 *
 * <ul>
 *   <li><b>Água:</b> o nó de água custa {@link #WATER_COST} (Regra 278): a busca esgota o chão seco antes de entrar
 *   na água, e só atravessa quando não acha rota seca ao alcance dela.</li>
 *   <li><b>Alçapão em pé ou na altura da cabeça:</b> o nó fica fora do caminho ({@link #uprightTrapdoor}, Regras 276 e
 *   551).</li>
 *   <li><b>Teto baixo sobre tapete ou neve:</b> o nó fica fora do caminho ({@link #hitsTheCeiling}, Regra 805).</li>
 *   <li><b>Folha natural:</b> o nó de folha custa {@link #LEAF_COST} e o aldeão a quebra ao chegar
 *   ({@code LeafPassage}); folha posta ou de obra continua fora do caminho ({@link #naturalLeaves}, Regra 290).</li>
 *   <li><b>Rua:</b> dentro da caixa da vila, o nó andável sem chão de rua embaixo vira {@link #OFF_STREET}, que
 *   custa {@link #OFF_STREET_COST}. A rua ganha sempre que o desvio por ela não passa de cerca de 2 vezes a
 *   linha reta; perto do alvo ele sai da rua normalmente.</li>
 *   <li><b>Trajeto longo:</b> acima de {@link StreetRoute#LONG} blocos ele vai pela rede de ruas, trecho a trecho
 *   ({@link #legToward}, chamado da {@code MoveToTargetTask} do jogo).</li>
 * </ul>
 *
 * <p>Os custos vão no próprio aldeão ({@code MobEntity.setPathfindingPenalty}), na primeira busca dele. Quem não é
 * da colônia anda como no Vanilla.
 */
public final class ColonyPathing {

    /**
     * O custo de cada nó de água fora da mina — Regra 278: água só quando não há caminho seco. Cada nó seco fora da
     * rua também custa ({@link #OFF_STREET_COST}), então o desvio seco paga cerca de 2 por bloco: com 256 ele ganha até
     * uns cem blocos de volta (com 64 a volta e a água quase empatavam). Não é proibição: sem rota seca ao alcance da
     * busca a travessia continua possível.
     */
    public static final float WATER_COST = 256.0F;

    /**
     * O tipo do nó de gramado dentro da vila: o perigo cauteloso, que o Vanilla só usa para dar custo (0 por padrão)
     * e que nenhum bloco da vila produz.
     */
    public static final PathNodeType OFF_STREET = PathNodeType.DAMAGE_CAUTIOUS;

    /** Até quantos blocos acima e abaixo do aldeão se procura o chão do trecho. */
    static final int STAND_SEARCH = 12;

    /** O custo de cada nó fora da rua, dentro da caixa da vila. */
    public static final float OFF_STREET_COST = 1.0F;

    /**
     * O custo do nó de folha natural — Regra 290: a busca prefere o chão livre, e só atravessa a copa quando a volta
     * custa mais que uns oito blocos.
     */
    public static final float LEAF_COST = 8.0F;

    private ColonyPathing() {
    }

    private static boolean isDoor(PathNodeType type) {
        return type == PathNodeType.DOOR_OPEN || type == PathNodeType.WALKABLE_DOOR
                || type == PathNodeType.DOOR_WOOD_CLOSED || type == PathNodeType.DOOR_IRON_CLOSED;
    }

    /**
     * O tipo do nó para este bicho: o mesmo, ou {@link #OFF_STREET} quando é aldeão da colônia, o nó é andável, fica
     * dentro da caixa da vila dele e o chão embaixo não é de rua. Prepara os custos do aldeão na passagem.
     */
    public static PathNodeType forWalker(BlockView world, MobEntity mob, int x, int y, int z, PathNodeType type) {
        if (!(mob instanceof VillagerEntity villager)) {
            return type;
        }
        if (villager.isBaby() && com.villagecolony.fabric.brain.MineArea.blocksEntry(
                villager, new BlockPos(x, y, z))) {
            return PathNodeType.BLOCKED;
        }

        // A guia fica do lado de fora, inclusive quando o aldeão poderia abrir a porta (ADR-004).
        if (isDoor(type) && WorkTargets.isLeadingAnimal(mob.getUuid())) {
            return PathNodeType.BLOCKED;
        }

        Optional<Worker> worker = VillageColonyMod.WORKERS.find(mob.getUuid());

        if (worker.isEmpty()) {
            return type;
        }

        prepare(mob);

        if ((type == PathNodeType.WALKABLE || type == PathNodeType.TRAPDOOR) && hitsTheCeiling(world, new BlockPos(x, y, z), mob.getHeight())) {
            return PathNodeType.BLOCKED;
        }

        if (type == PathNodeType.TRAPDOOR) {
            return uprightTrapdoor(world, x, y, z);
        }

        if (type == PathNodeType.LEAVES) {
            return naturalLeaves(world, x, y, z);
        }

        if (type != PathNodeType.WALKABLE || !insideTheVillage(worker.get(), x, z)) {
            return type;
        }

        BlockPos under = new BlockPos(x, y - 1, z);
        BlockState floor = world.getBlockState(under);

        if (floor.isIn(BlockTags.LEAVES)
                || (isUprightLog(floor) && !(mob.getWorld() instanceof ServerWorld server && isHouseFloor(server, under)))) {
            return PathNodeType.BLOCKED;
        }

        boolean onStreet = VillageRoad.isPathBlock(floor) || StreetSurface.isStreetMaterial(floor)
                || RoadNetwork.markedHeights(worker.get().colonyId(), x, z).contains(y - 1);
        return onStreet ? type : OFF_STREET;
    }

    /**
     * Regra 287: só a tora em pé (tronco de árvore) fica fora do caminho como chão, menos a do piso de casa (Regra 728). A tora deitada é borda de
     * plantação, viga ou piso de obra, e fechava o miolo da plantação grande ao fazendeiro.
     */
    static boolean isUprightLog(BlockState floor) {
        return floor.isIn(BlockTags.LOGS)
                && floor.getOrEmpty(PillarBlock.AXIS).map(axis -> axis == Direction.Axis.Y).orElse(true);
    }

    /** Regra 728: se a tora em pé é piso de uma casa da vila gerada ou da colônia, e não o topo de um tronco. */
    static boolean isHouseFloor(ServerWorld world, BlockPos floor) {
        return BlockProtection.isColonyBuilt(floor) || BlockProtection.isVillageOriginal(world, floor);
    }

    /** Até que altura a peça é chão em que se pisa; a mais alta, como a escada de mão, fica ao lado de quem passa. */
    private static final double UNDERFOOT = 0.5;

    /**
     * Regra 805: se a peça baixa em que ele pisa — tapete, neve, alçapão fechado — ergue a cabeça até o teto. O jogo mede o
     * lugar em blocos inteiros, dava a passagem por livre, e o aldeão parava encostado nela.
     */
    static boolean hitsTheCeiling(BlockView world, BlockPos feet, float height) {
        BlockState state = world.getBlockState(feet);

        if (state.isAir()) {
            return false;
        }

        VoxelShape low = state.getCollisionShape(world, feet);

        if (low.isEmpty() || low.getMax(Direction.Axis.Y) > UNDERFOOT) {
            return false;
        }

        BlockPos over = feet.up(2);
        VoxelShape ceiling = world.getBlockState(over).getCollisionShape(world, over);

        // Sem teto, o mínimo da forma vazia é infinito.
        return low.getMax(Direction.Axis.Y) + height > 2 + ceiling.getMin(Direction.Axis.Y);
    }

    /**
     * Regra 290: o nó com folha nos pés ou na cabeça só entra no caminho se toda folha dele for natural e de fora das
     * obras da colônia — a que o aldeão pode quebrar. Folha posta à mão ou de obra fecha o nó.
     */
    public static PathNodeType naturalLeaves(BlockView world, int x, int y, int z) {
        for (int up = 0; up <= 1; up++) {
            BlockPos at = new BlockPos(x, y + up, z);
            BlockState state = world.getBlockState(at);

            if (state.isIn(BlockTags.LEAVES) && (BlockProtection.isPlayerPlaced(state) || BlockProtection.isColonyBuilt(at))) {
                return PathNodeType.BLOCKED;
            }
        }

        return PathNodeType.LEAVES;
    }

    /**
     * O nó com alçapão aberto (em pé) nos pés ou na cabeça fica fora do caminho (Regra 276), e também o fechado na cabeça
     * ou na metade de cima dos pés (Regra 551): o corpo de 1,95 não passa embaixo. O jogo dá custo 0 ao alçapão, então o
     * aldeão ia por ali e não saía do lugar. O alçapão fechado no chão continua andável.
     */
    public static PathNodeType uprightTrapdoor(BlockView world, int x, int y, int z) {
        for (int up = 0; up <= 1; up++) {
            BlockState state = world.getBlockState(new BlockPos(x, y + up, z));

            if (state.isIn(BlockTags.TRAPDOORS) && state.contains(net.minecraft.block.TrapdoorBlock.OPEN)
                    && (up == 1 || state.get(net.minecraft.block.TrapdoorBlock.OPEN)
                            || state.get(net.minecraft.block.TrapdoorBlock.HALF)
                                    == net.minecraft.block.enums.BlockHalf.TOP)) {
                return PathNodeType.BLOCKED;
            }
        }

        return PathNodeType.TRAPDOOR;
    }

    /**
     * Para onde o aldeão anda agora quando o cérebro do jogo o manda a {@code target}: o próximo trecho pela rede de
     * ruas no trajeto longo ({@link StreetRoute}), de pé no chão da coluna; o próprio destino quando ele não é da
     * colônia, o trajeto é curto, a rua não serve ou o chunk do trecho não está carregado. Sem trecho de rua e com água no
     * meio, ele dá a volta por terra ({@link DryLegs}, Regra 698). A cada trecho percorrido o
     * cérebro pede de novo, e recebe o seguinte.
     */
    public static BlockPos legToward(MobEntity mob, BlockPos target) {
        if (!(mob instanceof VillagerEntity) || !(mob.getWorld() instanceof ServerWorld world)) {
            return target;
        }

        Optional<Worker> worker = VillageColonyMod.WORKERS.find(mob.getUuid());
        if (worker.isEmpty()) {
            return target;
        }
        var colonyId = worker.get().colonyId();
        Optional<Long> next = RoadNetwork.of(colonyId)
                .flatMap(roads -> StreetRoute.nextWaypoint(new HashSet<>(roads.columns()),
                        mob.getBlockX(), mob.getBlockZ(), target.getX(), target.getZ()));

        if (next.isEmpty()) {
            return DryLegs.around(world, mob.getBlockPos(), target).orElse(target);
        }

        int x = ColonyRoads.xOf(next.get());
        int z = ColonyRoads.zOf(next.get());

        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return target;
        }

        Optional<BlockPos> feet = standingOn(world, x, z, mob.getBlockY(), RoadNetwork.markedHeights(colonyId, x, z));
        if (feet.isEmpty()) {
            return target;
        }
        return PathQuestion.reaches(mob, feet.get(), 0) ? feet.get() : target;
    }

    /**
     * Onde se fica de pé nesta coluna, o mais perto da altura {@code aroundY}: chão de rua ou chão natural, e 2 livres
     * em cima (Regras 151 e 160). Pela altura dele e não pelo topo do mundo — a rua debaixo de uma ponte ou de um
     * beiral também é rua. O topo de uma construção (chaminé, muro, telhado) não serve: a coluna coberta por ela não dá
     * trecho.
     */
    static Optional<BlockPos> standingOn(ServerWorld world, int x, int z, int aroundY) {
        return standingOn(world, x, z, aroundY, Set.of());
    }

    /** Regra 482: o piso do ramal tem preferência sobre o solo que passa embaixo dele. */
    private static Optional<BlockPos> standingOn(ServerWorld world, int x, int z, int aroundY, Set<Integer> markedHeights) {
        BlockPos fallback = null;
        for (int step = 0; step <= 2 * STAND_SEARCH; step++) {
            // 0, -1, +1, -2, +2...: o chão mais perto da altura dele ganha.
            int y = aroundY + (step % 2 == 0 ? step / 2 : -(step + 1) / 2);
            BlockPos feet = new BlockPos(x, y, z);
            BlockState floor = world.getBlockState(feet.down());

            boolean marked = markedHeights.contains(y - 1);
            if ((marked || (fallback == null && isLegGround(floor))) && !floor.getCollisionShape(world, feet.down()).isEmpty()
                    && world.getBlockState(feet).getCollisionShape(world, feet).isEmpty()
                    && world.getBlockState(feet.up()).getCollisionShape(world, feet.up()).isEmpty()) {
                if (marked || markedHeights.isEmpty()) {
                    return Optional.of(feet);
                }
                fallback = feet;
            }
        }

        return Optional.ofNullable(fallback);
    }

    /** Chão em que o trecho da rede pode parar: rua, caminho ou chão natural. */
    static boolean isLegGround(BlockState floor) {
        return VillageRoad.isPathBlock(floor) || StreetSurface.isStreetMaterial(floor)
                || SiteSurroundings.isNaturalGround(floor);
    }

    /** Os custos do aldeão da colônia; só escreve quando ainda não estão lá. */
    static void prepare(MobEntity mob) {
        if (mob.getPathfindingPenalty(PathNodeType.WATER) != WATER_COST) {
            mob.setPathfindingPenalty(PathNodeType.WATER, WATER_COST);
        }

        if (mob.getPathfindingPenalty(OFF_STREET) != OFF_STREET_COST) {
            mob.setPathfindingPenalty(OFF_STREET, OFF_STREET_COST);
        }

        if (mob.getPathfindingPenalty(PathNodeType.LEAVES) != LEAF_COST) {
            mob.setPathfindingPenalty(PathNodeType.LEAVES, LEAF_COST);
        }

        // O caminho pode passar por cima da cerca; o pulo para isso é só no obstáculo (VillagerMoves).
        if (mob.getNavigation() instanceof net.minecraft.entity.ai.pathing.MobNavigation walking) {
            walking.setCanWalkOverFences(true);
        }
    }

    /** O degrau que o caminho do aldeão da colônia sobe de um nó para o outro (o Vanilla, 1 para o aldeão). */
    public static final float STEP = 2.0f;

    /**
     * A altura de passo que o construtor de caminho do jogo usa para este bicho: {@link #STEP} para o aldeão da
     * colônia (o caminho aceita subir 2 blocos e o topo da cerca; o controle de movimento do jogo pula sempre que o
     * próximo nó fica acima do passo do corpo, que não muda) e para o golem de ferro (Regra 500; a cerca segue fechada
     * para ele); a do jogo para os outros.
     */
    public static float stepFor(MobEntity mob, float vanilla) {
        return mob instanceof IronGolemEntity
                || (mob instanceof VillagerEntity && VillageColonyMod.WORKERS.find(mob.getUuid()).isPresent())
                ? Math.max(vanilla, STEP) : vanilla;
    }

    /**
     * O espaço que o golem varre ao pular de {@code fromY} para um nó 2 blocos acima, na coluna de onde ele sai; vazio
     * quando não é pulo de golem. Do bicho largo o jogo só confere 1 bloco acima da cabeça (Regra 500).
     *
     * @param toX e {@code toZ} a coluna do nó de chegada, vizinha da de saída no rumo {@code direction}
     */
    public static Optional<Box> golemJump(MobEntity mob, int toX, int fromY, int toZ, Direction direction, PathNode to) {
        if (!(mob instanceof IronGolemEntity) || to.y - fromY < STEP) {
            return Optional.empty();
        }

        // O corpo de 1,4 fica no centro de 2 × 2 colunas, e o nó é a de menor x e z.
        double x = toX - direction.getOffsetX() + 1.0;
        double z = toZ - direction.getOffsetZ() + 1.0;
        double half = mob.getWidth() / 2.0;

        return Optional.of(new Box(x - half, fromY + 1.0, z - half, x + half, to.y + mob.getHeight(), z + half));
    }

    private static boolean insideTheVillage(Worker worker, int x, int z) {
        return VillageColonyMod.COLONIES.find(worker.colonyId())
                .flatMap(Colony::bounds)
                .filter(box -> inside(box, x, z))
                .isPresent();
    }

    private static boolean inside(VillageBounds box, int x, int z) {
        return x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ();
    }
}
