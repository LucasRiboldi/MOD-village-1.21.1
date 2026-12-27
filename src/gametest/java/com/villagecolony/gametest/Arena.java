package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkClock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.Clearable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.biome.Biome;

/**
 * Montagem de terreno que vários GameTests copiavam — ADR-035 §7.
 *
 * <p>Pública para servir também aos testes que moram no pacote da classe
 * testada ({@code fabric.work}, {@code fabric.event}...). Só entra aqui o que
 * já existia repetido e idêntico; helper de um teste só fica no teste.
 */
public final class Arena {

    /** A largura do campo em volta do lote: até onde a escolha do lote olha. */
    private static final int FIELD = 18;

    private Arena() {
    }

    /**
     * Força (ou solta) os chunks que cobrem o retângulo entre os dois cantos
     * relativos. O cenário que atravessa a borda do chunk não pode depender
     * de o vizinho estar carregado.
     */
    public static void forceChunks(TestContext context, BlockPos lowCorner, BlockPos highCorner, boolean force) {
        BlockPos low = context.getAbsolutePos(lowCorner);
        BlockPos high = context.getAbsolutePos(highCorner);

        for (int cx = Math.min(low.getX(), high.getX()) >> 4; cx <= Math.max(low.getX(), high.getX()) >> 4; cx++) {
            for (int cz = Math.min(low.getZ(), high.getZ()) >> 4; cz <= Math.max(low.getZ(), high.getZ()) >> 4;
                    cz++) {
                context.getWorld().setChunkForced(cx, cz, force);
            }
        }
    }

    /**
     * Se o mundo atualiza todas estas entidades agora; o pedaço parado é recarregado na hora.
     *
     * <p>O fim de qualquer lote solta todos os pedaços forçados do mundo ({@code TestRunContext}), e forçar de novo
     * não o devolve no mesmo tique: medido na bateria, o bicho fica até 200 tiques parado no meio do passo, sem
     * envelhecer. Prazo de teste que conta esses tiques acusa de preso quem só não foi atualizado. O pedaço só
     * atualiza entidade com os vizinhos a 2 pedaços prontos, por isso todos são carregados aqui.
     */
    public static boolean alive(TestContext context, Entity... entities) {
        boolean all = true;
        for (Entity entity : entities) {
            all &= awake(context.getWorld(), entity.getBlockPos());
        }
        return all;
    }

    /** Segura acesos, até o fim do teste, os pedaços da estrutura vazia de 8×8 que outro lote pode soltar. */
    public static void holdGround(TestContext context) {
        context.runAtEveryTick(() -> {
            forceChunks(context, BlockPos.ORIGIN, new BlockPos(7, 0, 7), true);
            awake(context.getWorld(), context.getAbsolutePos(BlockPos.ORIGIN));
            awake(context.getWorld(), context.getAbsolutePos(new BlockPos(7, 0, 7)));
        });
    }

    private static boolean awake(ServerWorld world, BlockPos at) {
        if (world.shouldTickEntity(at)) {
            return true;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
            }
        }
        return false;
    }

    /**
     * Esvazia a caixa entre os dois cantos relativos: ar em todo bloco, conteúdo de baú apagado antes (nada cai
     * no chão) e toda entidade que não é jogador removida.
     *
     * <p>Todo lote reaproveita as mesmas posições do mundo, e o jogo só limpa a caixa da estrutura com folga de
     * 3 blocos dos lados e 20 acima ({@code StructureTestUtil.clearArea}). Com a estrutura vazia de 8×8×8, o que
     * um teste põe acima de y 27 ou além de x/z 10 fica para o lote seguinte. O teste cujo cenário passa dessa
     * caixa chama isto antes de montar, senão herda os blocos de quem rodou antes no mesmo lugar.
     */
    public static void clear(TestContext context, BlockPos lowCorner, BlockPos highCorner) {
        ServerWorld world = context.getWorld();
        BlockPos low = context.getAbsolutePos(lowCorner);
        BlockPos high = context.getAbsolutePos(highCorner);
        BlockPos min = new BlockPos(Math.min(low.getX(), high.getX()), Math.min(low.getY(), high.getY()),
                Math.min(low.getZ(), high.getZ()));
        BlockPos max = new BlockPos(Math.max(low.getX(), high.getX()), Math.max(low.getY(), high.getY()),
                Math.max(low.getZ(), high.getZ()));

        for (BlockPos pos : BlockPos.iterate(min, max)) {
            Clearable.clear(world.getBlockEntity(pos));
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        world.getEntitiesByClass(Entity.class, new Box(min.getX(), min.getY(), min.getZ(), max.getX() + 1,
                max.getY() + 1, max.getZ() + 1), entity -> !(entity instanceof PlayerEntity))
                .forEach(Entity::discard);
    }

    /** Um piso quadrado de {@code size} × {@code size} a partir de (0, y, 0). */
    public static void floor(TestContext context, int size, int y, BlockState block) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                context.setBlockState(new BlockPos(x, y, z), block);
            }
        }
    }

    /**
     * O campo em volta da plataforma do teste, só o anel de fora dos dois cantos relativos. A plataforma pequena no ar é, para a
     * escolha do lote, um morro que nenhuma escada alcança (Regra 746).
     */
    public static void field(TestContext context, BlockPos lowCorner, BlockPos highCorner, BlockState block) {
        for (BlockPos pos : BlockPos.iterate(lowCorner.add(-FIELD, 0, -FIELD), highCorner.add(FIELD, 0, FIELD))) {
            if (pos.getX() < lowCorner.getX() || pos.getX() > highCorner.getX() || pos.getZ() < lowCorner.getZ()
                    || pos.getZ() > highCorner.getZ()) {
                context.getWorld().setBlockState(context.getAbsolutePos(pos), block, Block.NOTIFY_LISTENERS);
            }
        }
    }

    /** Ajusta o bioma até quatro blocos de distância da posição absoluta. */
    public static void biomeAround(ServerWorld world, BlockPos at, RegistryKey<Biome> biome) {
        BlockPos from = at.add(-4, -4, -4);
        BlockPos to = at.add(4, 4, 4);
        // Os quatro cantos: a caixa que cruza dois limites de chunk toca quatro, e o comando recusa o que não está carregado.
        for (BlockPos corner : new BlockPos[] {from, to, new BlockPos(from.getX(), 0, to.getZ()), new BlockPos(to.getX(), 0, from.getZ())}) {
            world.getChunk(corner);
        }
        world.getServer().getCommandManager().executeWithPrefix(world.getServer().getCommandSource().withSilent(),
                "fillbiome " + from.getX() + " " + from.getY() + " " + from.getZ() + " "
                        + to.getX() + " " + to.getY() + " " + to.getZ() + " " + biome.getValue());
    }

    /**
     * Põe a hora do mundo no expediente e a segura nele até o fim do teste.
     *
     * <p>Os lotes rodam juntos num mundo só, e o relógio é de todos: o teste que acerta a hora só no início perde
     * o expediente quando outro lote a muda, e o trabalhador para no meio (o mineiro do
     * {@code MineStepDownGameTest} ficava na boca). A cada tique fora do expediente a hora volta a
     * {@code timeOfDay}, e cada reposição sai no log como {@code VC_TEST_CLOCK_RESET}, com o teste e a hora
     * achada, para mostrar quem mexe no relógio dos outros. Teste que precisa da noite muda e devolve a hora no
     * mesmo tique, e por isso não briga com este.
     */
    public static void holdWorkTime(TestContext context, long timeOfDay) {
        String test = StackWalker.getInstance().walk(frames -> frames.skip(1).findFirst()
                .map(frame -> frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1)
                        + "." + frame.getMethodName()).orElse("?"));
        context.getWorld().setTimeOfDay(timeOfDay);
        context.runAtEveryTick(() -> {
            long found = context.getWorld().getTimeOfDay();
            if (!WorkClock.isWorkTime(found)) {
                VillageColonyMod.LOGGER.info("VC_TEST_CLOCK_RESET test={} tick={} found={}", test,
                        context.getWorld().getTime(), found % 24_000);
                context.getWorld().setTimeOfDay(timeOfDay);
            }
        });
    }
}
