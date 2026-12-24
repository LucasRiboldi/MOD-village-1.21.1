package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.DoorPassages;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.world.MineFill;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.VillageFocus;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A escada da fuga é tampada depois que ele sai — N10, 2026-09-24.
 *
 * <p><b>Decisão do autor:</b> <i>"tampar a escada"</i>. A fuga do E47 abre
 * um túnel em degraus no terreno natural, e ele ficava aberto: uma
 * cicatriz no barranco e, pior, um buraco novo para outro aldeão cair — a
 * mesma armadilha de terreno que prendeu o primeiro.
 *
 * <p><b>Com o que saiu dele.</b> Cada vão cavado guarda o item que a
 * picareta tirou dali — pedregulho da pedra, terra da terra, areia da
 * areia. O tampão tira esse item do baú do trabalhador e o assenta de
 * volta. Sem o item no baú, o vão debaixo da terra fecha com a pedra da mina
 * ({@link MineFill}, como a vedação de água) e o da superfície fica aberto.
 *
 * <p><b>Um bloco por passagem</b>, do fundo para cima, como quem joga a
 * terra de volta com a pá. Nunca onde há alguém: o vão ocupado volta para o fim
 * da fila até {@value #PATIENCE} tiques depois da saída. A água que entrou no vão
 * não o deixa aberto (Regra 607).
 */
public final class EscapeBackfill {

    static {
        ServerMemory.register(EscapeBackfill.class, EscapeBackfill::clearAll);
    }

    /** Um vão cavado e o item com que ele se tampa. */
    private record Hole(BlockPos at, Item refill) {
    }

    /** Por quanto tempo o tampão espera quem está parado num vão. */
    private static final int PATIENCE = 24_000;

    /** Um tampão em andamento: os vãos que faltam, o baú de onde sai o material e a hora da primeira passagem. */
    private record Job(UUID workerId, Deque<Hole> holes, ColonyPos chest, AtomicLong since) {
    }

    private static final Map<UUID, List<Hole>> DUG = new HashMap<>();

    private static final List<Job> PENDING = new ArrayList<>();

    private EscapeBackfill() {
    }

    /** Guarda o vão que acabou de sair, e com que item ele volta. */
    static void dug(UUID workerId, BlockPos at, List<net.minecraft.item.ItemStack> drops) {
        Optional<Item> refill = drops.stream()
                .map(net.minecraft.item.ItemStack::getItem)
                .filter(item -> item instanceof BlockItem)
                .findFirst();

        refill.ifPresent(item -> DUG.computeIfAbsent(workerId, id -> new ArrayList<>())
                .add(new Hole(at.toImmutable(), item)));
    }

    /**
     * Ele saiu: começa o tampão, do fundo para cima.
     *
     * <p>Público para o teste de jogo, que cava sem um aldeão de verdade.
     */
    public static void begin(UUID workerId, ColonyPos chest) {
        List<Hole> holes = DUG.remove(workerId);

        if (holes == null || holes.isEmpty() || chest == null) {
            return;
        }

        Deque<Hole> order = new ArrayDeque<>();

        holes.stream()
                .sorted((a, b) -> Integer.compare(a.at().getY(), b.at().getY()))
                .forEach(order::addLast);

        PENDING.add(new Job(workerId, order, chest, new AtomicLong(Long.MIN_VALUE)));
    }

    /** Um bloco por tampão em andamento. Chamado a cada passagem da fuga. */
    public static void tick(ServerWorld world) {
        Iterator<Job> jobs = PENDING.iterator();

        while (jobs.hasNext()) {
            Job job = jobs.next();

            if (!VillageColonyMod.WORKERS.find(job.workerId())
                    .map(worker -> VillageFocus.isWorking(world, worker.colonyId()))
                    .orElse(false)) {
                continue;
            }

            Hole hole = job.holes().pollFirst();

            job.since().compareAndSet(Long.MIN_VALUE, world.getTime());

            if (hole != null && isOccupied(world, hole.at())) {
                if (world.getTime() - job.since().get() < PATIENCE) {
                    job.holes().addLast(hole);
                }
            } else if (hole != null) {
                fill(world, job.chest(), hole, isDeep(world, hole.at()));
            }

            if (job.holes().isEmpty()) {
                jobs.remove();

                VillageColonyMod.LOGGER.info(
                        "Stranded worker {} finished backfilling its escape stairs",
                        job.workerId().toString().substring(0, 8));
            }
        }
    }

    /** Debaixo da terra, onde o vão aberto deixa entrar água e gente. */
    private static boolean isDeep(ServerWorld world, BlockPos at) {
        return world.getTopY(Heightmap.Type.WORLD_SURFACE, at.getX(), at.getZ()) - at.getY() > StrandedEscape.RUBBLE_DEPTH;
    }

    private static boolean isOccupied(ServerWorld world, BlockPos at) {
        return !world.getEntitiesByClass(LivingEntity.class, new Box(at), LivingEntity::isAlive).isEmpty();
    }

    private static void fill(ServerWorld world, ColonyPos chest, Hole hole, boolean deep) {
        BlockState now = world.getBlockState(hole.at());

        if (!(now.isAir() || (deep && now.getBlock() instanceof FluidBlock)) || DoorPassages.keepsClear(world, hole.at())) {
            // Alguém já pôs algo aqui — o jogador, a areia que caiu — ou ali passa gente (Regra 557).
            return;
        }

        if (isOccupied(world, hole.at())) {
            return;
        }

        boolean paid = ChestWithdrawer.withdraw(world, chest, hole.refill(), 1) > 0;

        if (!paid && !deep) {
            return;
        }

        BlockState placed = paid ? Block.getBlockFromItem(hole.refill()).getDefaultState()
                : MineFill.fillAt(world, hole.at());
        world.setBlockState(hole.at(), placed, Block.NOTIFY_ALL);
        EditLedger.mod(world, hole.at(), placed, "tampao_da_fuga"); // Regra 345
    }

    /**
     * Põe em {@code at} um {@code item} tirado do baú — o pilar de quem sobe
     * sem nada no bolso (ver {@link ClimbOut}). Como o tampão da superfície:
     * vão vazio, ninguém nele, e o item precisa estar no baú.
     */
    static boolean placeFromChest(ServerWorld world, UUID workerId, ColonyPos chest, BlockPos at, Item item) {
        fill(world, chest, new Hole(at.toImmutable(), item), false);

        return world.getBlockState(at).isOf(Block.getBlockFromItem(item));
    }

    /** Esquece um trabalhador que saiu do registro. */
    static void forget(UUID workerId) {
        DUG.remove(workerId);
        PENDING.removeIf(job -> job.workerId().equals(workerId));
    }

    /** Esquece tudo. Chamado ao abrir e ao parar o servidor. */
    public static void clearAll() {
        DUG.clear();
        PENDING.clear();
    }
}
