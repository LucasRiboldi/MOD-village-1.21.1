package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A descida cavada — Regra 336, ADR-061. O mineiro só pisa no degrau já aberto; o próximo, ele cava de pé no último,
 * no formato da escada da mina (Regra 119): {@value #LANES} pistas de largura, à esquerda de quem desce, por
 * {@value #HEADROOM} de altura, um bloco à frente e um abaixo, cortado de cima para baixo. Vai rumo à pedra pelo eixo
 * mais longo; em cima dela, desce em caracol, virando à direita a cada {@value #FLIGHT} degraus. Com degrau cavado,
 * nunca vira à esquerda nem volta, porque ali ficam as pistas abertas. O degrau sem chão embaixo (vão de caverna)
 * ganha piso de pedra, só dentro da montanha (Regra 71). Lado com bloco protegido, líquido ou bloco que segura líquido
 * não se cava: tenta a direita.
 */
final class MineStepDown {

    enum Status { DIGGING, DONE, FAILED }

    static final int LANES = MineShaft.STAIR_LANES;

    static final int HEADROOM = MineShaft.STAIR_HEADROOM;

    static final int FLIGHT = MineShaft.HELIX_SIDE;

    /** A até esta distância na horizontal da pedra, ele desce em caracol em vez de ir na direção dela. */
    static final int ALIGNED = 2;

    /** Até quantos blocos de vão sob o pé contam como a queda até o chão (Regra 455). */
    private static final int SETTLE = 2;

    /** Tiques para pisar no degrau aberto. */
    static final int STEP_TICKS = 100;

    private static final ItemStack LOOT_TOOL = new ItemStack(Items.IRON_PICKAXE);

    /** Um degrau planejado: o lado, onde os pés ficam, as células a abrir (de cima para baixo) e o chão das pistas. */
    private record Step(Direction side, BlockPos next, List<BlockPos> cells, List<BlockPos> floors) {
    }

    private final BlockPos aim;

    private BlockPos feet;

    private Direction side;

    private int inFlight;

    @Nullable
    private Step step;

    @Nullable
    private BlockPos breaking;

    private int progress;

    private int required;

    private int ticksOnStep;

    private int steps;

    private int dug;

    private int placed;

    private String why = "";

    /** A rocha que este degrau pode tirar: nos níveis do topo, só a do desenho da mina (Regra 348). */
    private final Predicate<BlockPos> mayCut;

    /** Se a rocha é travada pelo desenho: o primeiro degrau procura a pista da escada planejada. */
    private final boolean restricted;

    private MineStepDown(BlockPos feet, BlockPos aim, Direction side, Predicate<BlockPos> mayCut, boolean restricted) {
        this.feet = feet.toImmutable();
        this.aim = aim.toImmutable();
        this.side = side;
        this.mayCut = mayCut;
        this.restricted = restricted;
    }

    /**
     * A descida cavada de {@code feet} rumo a {@code aim}, começando por {@code preferred}.
     *
     * @return vazio quando ele já está na altura da pedra ou nenhum lado deixa cavar o degrau
     */
    static Optional<MineStepDown> start(ServerWorld world, BlockPos feet, BlockPos aim, Direction preferred) {
        MineStepDown descent = new MineStepDown(feet, aim,
                preferred.getAxis().isHorizontal() ? preferred : Direction.EAST, cell -> true, false);

        return descent.begin(world);
    }

    /** O mesmo, com cada célula do degrau onde {@code mayCut} deixa (Regra 348). */
    static Optional<MineStepDown> start(ServerWorld world, BlockPos feet, BlockPos aim, Direction preferred,
                                        Predicate<BlockPos> mayCut) {
        MineStepDown descent = new MineStepDown(feet, aim,
                preferred.getAxis().isHorizontal() ? preferred : Direction.EAST, mayCut, true);

        return descent.begin(world);
    }

    private Optional<MineStepDown> begin(ServerWorld world) {
        // Regra 455: o pé que está sobre o vão (na beira da escada aberta) conta do chão onde ele vai pousar.
        for (int fall = 0; fall < SETTLE && world.getBlockState(feet.down()).isAir(); fall++) {
            feet = feet.down();
        }

        if (arrived()) {
            return Optional.empty();
        }

        step = plan(world);

        return step == null ? Optional.empty() : Optional.of(this);
    }

    /** O degrau que ele não alcança andando: o alvo é o próprio pé, fica embaixo dele ou dentro da rocha. */
    static boolean cannotWalkTo(ServerWorld world, BlockPos feet, BlockPos target) {
        boolean underFoot = Math.abs(target.getX() - feet.getX()) <= 1 && Math.abs(target.getZ() - feet.getZ()) <= 1
                && target.getY() <= feet.getY();

        return underFoot || (world.isChunkLoaded(target) && !BuilderApproach.standable(world, target));
    }

    /** O lado de quem desce rumo a {@code aim} a partir de {@code feet}: o eixo mais longo. */
    static Direction heading(BlockPos feet, BlockPos aim, Direction otherwise) {
        int dx = aim.getX() - feet.getX();
        int dz = aim.getZ() - feet.getZ();

        if (Math.max(Math.abs(dx), Math.abs(dz)) <= ALIGNED) {
            return otherwise;
        }

        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx > 0 ? Direction.EAST : Direction.WEST;
        }

        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Um tique: cava a próxima célula do degrau, põe o piso que falta ou leva o mineiro até ele. */
    Status tick(ServerWorld world, VillagerEntity villager, @Nullable ColonyPos chest) {
        if (step == null) {
            if (arrived()) {
                return Status.DONE;
            }

            step = plan(world);

            if (step == null) {
                return fail("no side lets it dig the next step down from " + feet.toShortString());
            }
        }

        for (BlockPos cell : step.cells()) {
            if (!world.getBlockState(cell).isAir()) {
                return dig(world, villager, cell, chest);
            }
        }

        for (BlockPos floor : step.floors()) {
            if (needsFloor(world, floor)) {
                return floor(world, villager, floor, chest);
            }
        }

        if (onTheStep(villager.getBlockPos())) {
            feet = step.next();
            side = step.side();
            inFlight++;
            steps++;
            step = null;
            ticksOnStep = 0;

            return arrived() || MinerWork.isWithinReach(villager, aim) ? Status.DONE : Status.DIGGING;
        }

        if (++ticksOnStep > STEP_TICKS) {
            return fail("it did not step down onto " + step.next().toShortString() + " in " + STEP_TICKS + " ticks");
        }

        WorkTargets.set(villager.getUuid(), step.next(), 0);

        return Status.DIGGING;
    }

    /** De pé no degrau novo, em qualquer das pistas: o degrau conta pela pista de dentro, a de quem guia. */
    private boolean onTheStep(BlockPos at) {
        if (at.getY() != step.next().getY()) {
            return false;
        }

        Direction across = step.side().rotateYCounterclockwise();

        for (int lane = 0; lane < LANES; lane++) {
            if (at.equals(step.next().offset(across, lane))) {
                return true;
            }
        }

        return false;
    }

    private boolean arrived() {
        return feet.getY() <= aim.getY() + 1;
    }

    /** O próximo degrau: rumo à pedra, ou, em cima dela, o caracol; sem saída, os lados à direita, nunca o de volta. */
    @Nullable
    private Step plan(ServerWorld world) {
        boolean aligned = Math.max(Math.abs(aim.getX() - feet.getX()), Math.abs(aim.getZ() - feet.getZ())) <= ALIGNED;

        if (aligned && inFlight >= FLIGHT) {
            side = side.rotateYClockwise();
            inFlight = 0;
        }

        // Com degrau cavado, só em frente ou à direita: à esquerda e para trás ficam as pistas já abertas.
        List<Direction> sides = steps == 0
                ? List.of(heading(feet, aim, side), side, side.rotateYClockwise(), side.getOpposite(),
                        side.rotateYCounterclockwise())
                : heading(feet, aim, side) == side.rotateYClockwise()
                        ? List.of(side.rotateYClockwise(), side)
                        : List.of(side, side.rotateYClockwise());

        // Regra 455: antes de cortar rocha, o primeiro degrau segue a escada já aberta que desce, de qualquer lado.
        if (restricted && steps == 0) {
            for (Direction trying : sides) {
                Optional<Step> open = openStepDown(world, trying);

                if (open.isPresent()) {
                    return open.get();
                }
            }
        }

        for (Direction trying : sides) {
            Optional<Step> candidate = build(world, trying);

            if (candidate.isPresent()) {
                if (trying != side) {
                    inFlight = 0;
                }

                return candidate.get();
            }
        }

        return null;
    }

    private Optional<Step> build(ServerWorld world, Direction toward) {
        Direction across = toward.rotateYCounterclockwise();
        BlockPos down = feet.offset(toward).down();

        if (!restricted || steps > 0) {
            return buildAt(world, toward, down);
        }

        // Regra 348: o primeiro degrau acha a escada do desenho — ele pode estar em qualquer das três pistas, e o
        // primeiro degrau do caracol fica na altura da boca.
        for (BlockPos level : List.of(down, feet.offset(toward))) {
            for (int lane = 0; lane < LANES; lane++) {
                Optional<Step> found = buildAt(world, toward, level.offset(across, -lane));

                if (found.isPresent()) {
                    return found;
                }
            }
        }

        return Optional.empty();
    }

    private Optional<Step> openStepDown(ServerWorld world, Direction toward) {
        Direction across = toward.rotateYCounterclockwise();

        for (int lane = 0; lane < LANES; lane++) {
            BlockPos next = feet.offset(toward).down().offset(across, -lane);

            Optional<Step> found = openStep(world, next, across) ? buildAt(world, toward, next) : Optional.empty();
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    private Optional<Step> buildAt(ServerWorld world, Direction toward, BlockPos next) {
        // As pistas ficam à esquerda de quem desce, como no caracol (Regra 119): a virada à direita entra em rocha nova.
        Direction across = toward.rotateYCounterclockwise();
        List<BlockPos> cells = new ArrayList<>(LANES * HEADROOM);
        List<BlockPos> floors = new ArrayList<>(LANES);
        // Regra 445: o degrau que desce e já está todo aberto é a escada de outro mineiro; descer por ela não corta nada.
        boolean open = restricted && next.getY() < feet.getY() && openStep(world, next, across);

        for (int height = HEADROOM - 1; height >= 0; height--) {
            for (int lane = 0; lane < LANES; lane++) {
                BlockPos cell = next.offset(across, lane).up(height);

                // Regra 348: com a rocha travada, cada célula do degrau é do desenho, até a de ar — senão a escada desvia.
                if (!mayOpen(world, cell) || (restricted && !open && !mayCut.test(cell))) {
                    return Optional.empty();
                }

                cells.add(cell);
            }
        }

        for (int lane = 0; lane < LANES; lane++) {
            BlockPos floor = next.offset(across, lane).down();
            BlockState state = world.getBlockState(floor);

            if (!state.getFluidState().isEmpty() || (lane == 0 && needsFloor(world, floor) && !mayFloor(world, floor))) {
                return Optional.empty();
            }

            floors.add(floor);
        }

        return Optional.of(new Step(toward, next, cells, floors));
    }

    private static boolean openStep(ServerWorld world, BlockPos next, Direction across) {
        for (int height = 0; height < HEADROOM; height++) {
            for (int lane = 0; lane < LANES; lane++) {
                if (!world.getBlockState(next.offset(across, lane).up(height)).isAir()) {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean mayOpen(ServerWorld world, BlockPos cell) {
        if (!world.isChunkLoaded(cell)) {
            return false;
        }

        BlockState state = world.getBlockState(cell);

        if (state.isAir() || state.isOf(Blocks.LIGHT)) { // o bloco de luz é vão (Regra 467)
            return !BlockProtection.isColonyBuilt(cell);
        }

        return state.getFluidState().isEmpty() && BlockProtection.mayBreak(world, cell, state)
                && !MineFlooding.holdsBackFluid(world, cell);
    }

    private static boolean needsFloor(ServerWorld world, BlockPos floor) {
        return !world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP);
    }

    /** Piso só onde o vão é vazio e fica dentro da montanha (Regra 71): ao céu aberto, nenhum bloco. */
    private static boolean mayFloor(ServerWorld world, BlockPos floor) {
        BlockState state = world.getBlockState(floor);

        return !BlockProtection.isColonyBuilt(floor) && state.isReplaceable() && state.getFluidState().isEmpty()
                && floor.getY() < world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, floor.getX(), floor.getZ());
    }

    private Status dig(ServerWorld world, VillagerEntity villager, BlockPos at, @Nullable ColonyPos chest) {
        if (!mayOpen(world, at)) {
            world.setBlockBreakingInfo(villager.getId(), at, -1);
            step = null;
            breaking = null;
            return Status.DIGGING;
        }
        BlockState state = world.getBlockState(at);
        if (state.isOf(Blocks.LIGHT)) { // Regra 467: a luz sai na hora, sem quebrar nem render pedra
            world.setBlockState(at, Blocks.AIR.getDefaultState());
            return Status.DIGGING;
        }
        if (!at.equals(breaking)) {
            breaking = at.toImmutable();
            progress = 0;
            required = BlockBreakTime.ticksFor(world, at, state, villager);
        }

        if (required == BlockBreakTime.NEVER) {
            return fail("it cannot break " + at.toShortString() + " with what it holds");
        }

        progress++;

        if (progress % MinerWork.SWING_INTERVAL == 1) {
            villager.swingHand(Hand.MAIN_HAND);
        }

        if (progress < required) {
            world.setBlockBreakingInfo(villager.getId(), at, progress * MinerWork.BREAKING_STAGES / required);

            return Status.DIGGING;
        }

        world.setBlockBreakingInfo(villager.getId(), at, -1);

        List<ItemStack> drops = Block.getDroppedStacks(state, world, at, null, null, LOOT_TOOL);

        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        world.removeBlock(at, false);
        MineFlooding.seal(world, at);

        for (ItemStack drop : drops) {
            int left = chest == null
                    ? drop.getCount()
                    : ChestDepositor.deposit(world, chest, drop.getItem(), drop.getCount());

            if (left > 0) {
                world.spawnEntity(new ItemEntity(world, villager.getX(), villager.getY() + 0.5, villager.getZ(),
                        new ItemStack(drop.getItem(), left)));
            }
        }

        breaking = null;
        ticksOnStep = 0;
        dug++;

        return Status.DIGGING;
    }

    private Status floor(ServerWorld world, VillagerEntity villager, BlockPos at, @Nullable ColonyPos chest) {
        if (!mayFloor(world, at)) {
            // A pista do lado sem chão ao céu aberto fica como está; a do meio já foi conferida no plano.
            step = new Step(step.side(), step.next(), step.cells(),
                    step.floors().stream().filter(floor -> !floor.equals(at)).toList());

            return Status.DIGGING;
        }

        // A pedra cavada volta como piso; sem ela no baú, a pedra é criada e vai para o diário (A-5, Regra 395).
        StoneCreated.take(world, chest, at, villager.getUuid(), "piso_da_descida");

        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        world.setBlockState(at, Blocks.COBBLESTONE.getDefaultState());
        villager.swingHand(Hand.MAIN_HAND);
        ticksOnStep = 0;
        placed++;

        return Status.DIGGING;
    }

    private Status fail(String reason) {
        why = reason;

        return Status.FAILED;
    }

    /** O degrau planejado agora, para os testes. */
    BlockPos firstStep() {
        return step == null ? feet : step.next();
    }

    String why() {
        return why;
    }

    BlockPos feet() {
        return feet;
    }

    int steps() {
        return steps;
    }

    int dug() {
        return dug;
    }

    int placed() {
        return placed;
    }
}
