package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Optional;

/**
 * Acha a árvore mais próxima do centro da colônia.
 *
 * <p>Qualquer árvore da tabela de {@link TreeSpecies}, e só o tronco.
 * Tronco descascado e bloco de madeira ficam de fora: são material de
 * construção do jogador, não floresta.
 *
 * <p>Nunca varre o volume do raio. Um raio de 64 em três dimensões são
 * milhões de blocos, e Performance-Rules.md §5 e §6 proíbem esse
 * caminho. Aqui se percorrem colunas, e de cada coluna se olha só a
 * faixa em torno da superfície — o mapa de altura já diz onde ela está.
 *
 * <p>Chunk não carregado é pulado sem forçar carregamento, pela ADR-002
 * e pela lição de 2026-08-07: forçar de dentro do ciclo do servidor
 * trava a thread.
 */
public final class TreeScanner {

    static {
        ServerMemory.register(TreeScanner.class, TreeScanner::clearAll);
    }

    /**
     * Quantas colunas se olha por busca, no máximo.
     *
     * <p>O raio de 64 tem mais de dezesseis mil colunas, e cada uma custa
     * uma consulta de chunk e até vinte e cinco leituras de bloco. Sem
     * teto, uma colônia sem árvore por perto pagaria a varredura inteira
     * a cada ciclo.
     *
     * <p>Mil e vinte e quatro colunas cobrem um quadrado de dezesseis
     * blocos de lado em torno do centro. Era quatro mil até 2026-08-08,
     * quando o jogo do autor engasgou — ver §15.
     *
     * <p>A busca é em espiral a partir do centro, então parar no teto
     * significa "não achei perto", não "não achei". O ciclo seguinte
     * continua de onde este parou — ver {@link #NEXT_CURSOR}.
     */
    private static final int MAX_COLUMNS = 1024;

    /**
     * Em que anel a próxima busca deste centro começa.
     *
     * <p>Mil e vinte e quatro colunas acabam no anel 16, e é só até ali
     * que uma busca alcança. O raio de 64 que ela recebe nunca era
     * atingido: em 2026-08-12 o lenhador da vila de {@code 1109,730}
     * passou a sessão inteira em "looking for a tree" porque a floresta
     * dele começa depois do décimo sexto bloco, e toda busca recomeçava
     * do centro para morrer no mesmo lugar.
     *
     * <p>Guardar onde parou faz o alcance crescer com o tempo sem custar
     * mais por ciclo: cada busca paga as mesmas mil colunas, e o anel
     * seguinte é problema do ciclo seguinte. O cursor guarda a coluna
     * exata, inclusive no meio de um anel, para a passagem seguinte não
     * pagar novamente por colunas que acabou de ler.
     *
     * <p>Em memória e descartável. Perder isto ao reiniciar custa alguns
     * ciclos de busca perto do centro, e nada mais.
     */
    private static final java.util.Map<BlockPos, TreeScanCursor> NEXT_CURSOR =
            new java.util.HashMap<>();

    /**
     * As árvores que a varredura já achou e ainda não deu a ninguém, por centro
     * de busca, da mais perto à mais longe — A-2, 2026-10-02. A reanálise mediu
     * o lenhador 66% do tempo procurando (2,4 min por árvore): cada busca
     * recomeçava do centro e relia as mesmas colunas. Agora uma varredura serve
     * várias árvores, e a próxima sai daqui sem varrer.
     */
    private static final java.util.Map<BlockPos, java.util.ArrayDeque<BlockPos>> INDEX = new java.util.HashMap<>();

    /** Quantas árvores seguintes justificam encerrar cedo uma passagem. */
    private static final int INDEX_BATCH = 16;

    /**
     * Quantos blocos acima e abaixo da superfície se procura tronco.
     *
     * <p>O mapa de altura aponta o topo do que bloqueia movimento — a
     * copa, no caso de uma árvore. O tronco está abaixo dela.
     */
    private static final int SURFACE_MARGIN = 24;

    private TreeScanner() {
    }

    /**
     * O tronco mais próximo do centro, dentro do raio.
     *
     * <p>Devolve vazio quando não há nenhum ao alcance, e isso não é
     * erro: a colônia espera o ciclo seguinte em vez de mandar o
     * trabalhador para o horizonte.
     */
    public static Optional<BlockPos> findNearestLog(
            ServerWorld world, BlockPos center, int radius) {

        return findNearestLog(world, center, radius, log -> true);
    }

    /**
     * O tronco mais próximo que quem procura aceita.
     *
     * <p>O filtro existe porque a colônia passou a ter vários lenhadores
     * ao mesmo tempo. A busca parte sempre do centro e é determinística,
     * então sem filtro os cinco lenhadores recebem a mesma árvore, quatro
     * deles chegam num tronco que já caiu e o jogador vê meia vila em
     * volta de um toco. Quem chama diz quais troncos já estão tomados; a
     * espiral simplesmente continua.
     *
     * <p>Recusado não conta para o teto de colunas de propósito: a coluna
     * foi olhada e custou o mesmo. Um lenhador cercado de árvores tomadas
     * desiste no mesmo lugar em que desistiria se não houvesse árvore
     * nenhuma, e tenta de novo depois.
     */
    public static Optional<BlockPos> findNearestLog(
            ServerWorld world,
            BlockPos center,
            int radius,
            java.util.function.Predicate<BlockPos> accepts) {

        // O índice primeiro — A-2: a árvore que a varredura anterior já viu,
        // conferida agora (ainda tronco, ainda aceita).
        java.util.ArrayDeque<BlockPos> known = INDEX.get(center);

        while (known != null && !known.isEmpty()) {
            BlockPos log = known.pollFirst();

            if (isStillALog(world, log) && accepts.test(log)) {
                return Optional.of(log);
            }
        }

        int columns = 0;
        BlockPos first = null;
        TreeScanCursor cursor = NEXT_CURSOR.getOrDefault(center, TreeScanCursor.start());

        if (cursor.ring() > radius) {
            cursor = TreeScanCursor.start();
        }

        while (cursor.ring() <= radius && columns < MAX_COLUMNS) {
            TreeScanCursor.Offset offset = cursor.offset();
            cursor = cursor.advance();
            columns++;

            Optional<BlockPos> log = logInColumn(
                    world, center.getX() + offset.dx(), center.getZ() + offset.dz());

            if (log.isEmpty() || !accepts.test(log.get())) {
                continue;
            }

            if (first == null) {
                first = log.get();
                continue;
            }

            java.util.ArrayDeque<BlockPos> index =
                    INDEX.computeIfAbsent(center.toImmutable(), c -> new java.util.ArrayDeque<>());

            index.addLast(log.get());

            if (index.size() >= INDEX_BATCH) {
                NEXT_CURSOR.put(center.toImmutable(), cursor);

                return Optional.of(first);
            }
        }

        if (cursor.ring() <= radius) {
            NEXT_CURSOR.put(center.toImmutable(), cursor);

            return Optional.ofNullable(first);
        }

        // Varreu até a borda do raio. Recomeçar do centro é o certo: a
        // floresta cresce, e a muda replantada perto volta a ser árvore antes
        // de a busca dar a volta inteira de novo.
        NEXT_CURSOR.remove(center);

        return Optional.ofNullable(first);
    }

    /**
     * A árvore mais perto de {@code from}, a até {@code reach} colunas, vista agora — Regra 741: a lista da colônia aprende uma
     * árvore por busca, a partir do centro, e a que está ao lado do lenhador podia não estar nela.
     */
    public static Optional<BlockPos> beside(
            ServerWorld world, BlockPos from, int reach, java.util.function.Predicate<BlockPos> accepts) {

        for (TreeScanCursor cursor = TreeScanCursor.start(); cursor.ring() <= reach; cursor = cursor.advance()) {
            TreeScanCursor.Offset offset = cursor.offset();
            Optional<BlockPos> log = logInColumn(world, from.getX() + offset.dx(), from.getZ() + offset.dz()).filter(accepts);

            if (log.isPresent()) {
                return log;
            }
        }

        return Optional.empty();
    }

    /** Se ainda há tronco aqui — a árvore do índice pode ter sido derrubada. */
    private static boolean isStillALog(ServerWorld world, BlockPos log) {
        WorldChunk chunk = world.getChunkManager().getWorldChunk(log.getX() >> 4, log.getZ() >> 4);

        return chunk != null && TreeSpecies.isLog(chunk.getBlockState(log));
    }

    /** Esquece os cursores, junto com o resto do estado em memória. */
    public static void clearAll() {
        NEXT_CURSOR.clear();
        INDEX.clear();
    }

    /** O tronco mais baixo desta coluna, se houver. */
    private static Optional<BlockPos> logInColumn(ServerWorld world, int x, int z) {
        WorldChunk chunk = world.getChunkManager().getWorldChunk(x >> 4, z >> 4);

        if (chunk == null) {
            return Optional.empty();
        }

        int surface = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, x & 15, z & 15);

        int top = Math.min(surface + 1, world.getTopY() - 1);
        int bottom = Math.max(surface - SURFACE_MARGIN, world.getBottomY());

        for (int y = bottom; y <= top; y++) {
            BlockPos pos = new BlockPos(x, y, z);

            if (TreeSpecies.isLog(chunk.getBlockState(pos))) {
                return hasNaturalLeaves(world, pos) || TreeShape.isLeftover(world, pos) ? Optional.of(pos) : Optional.empty();
            }
        }

        return Optional.empty();
    }

    /** Até onde, do alto do tronco, a folha natural precisa estar. */
    static final int LEAF_REACH = 3;

    /** O tronco mais alto que se sobe procurando a copa. */
    private static final int TRUNK_LIMIT = 32;

    /**
     * Se este tronco é de árvore: há folha natural (que não foi posta) perto do alto dele — Regra 256. O tronco sem folha
     * é peça de obra, como o topo do portão da mina que o lenhador derrubou no jogo da 0.4.57 ("1 logs and 0 leaves").
     * O tronco pendurado no ar também é (Regra 498).
     */
    static boolean hasNaturalLeaves(ServerWorld world, BlockPos log) {
        BlockPos.Mutable top = log.mutableCopy();

        for (int climbed = 0; climbed < TRUNK_LIMIT && TreeSpecies.isLog(world.getBlockState(top.up())); climbed++) {
            top.move(0, 1, 0);
        }

        for (BlockPos near : BlockPos.iterate(top.add(-LEAF_REACH, -1, -LEAF_REACH),
                top.add(LEAF_REACH, LEAF_REACH, LEAF_REACH))) {
            net.minecraft.block.BlockState state = world.getBlockState(near);

            if (state.getBlock() instanceof net.minecraft.block.LeavesBlock
                    && !state.get(net.minecraft.block.LeavesBlock.PERSISTENT)) {
                return true;
            }
        }

        return false;
    }
}
