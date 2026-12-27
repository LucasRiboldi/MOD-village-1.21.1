package com.villagecolony.fabric.integration;

import com.villagecolony.fabric.integration.SweepState.RoadScan;
import com.villagecolony.fabric.integration.SweepState.Sweep;
import com.villagecolony.fabric.integration.BuildSiteScanner.Site;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.ColonySweepCursor;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.service.ConstructionService;
import com.villagecolony.core.coordination.ScanRefusalReason;
import com.villagecolony.core.coordination.ScanReport;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.HashSet;
import java.util.UUID;

/**
 * Se o chão de um lote está nivelado o bastante para a planta, com a janela de altura e a tolerância em relação à rua — separado de
 * {@link BuildSiteScanner} em 2026-09-24, quando ele passou de 2.000 linhas.
 * Os comentários vieram junto sem mudança.
 */
public final class LotLevel {

    private LotLevel() {
    }

    /**
     * Quanto acima do nível da colônia ainda se procura chão.
     *
     * <p>Apertado, e igual ao {@link BuildSiteScanner#MAX_SLOPE} por coerência: um lote
     * mais alto que isso é morro, não continuação da vila. Se em jogo
     * ficar apertado demais, é uma constante — e o sintoma será claro,
     * "não achou lote" com terreno visivelmente bom em volta.
     *
     * <p>Também é o que mantém a busca fora do céu. A arena do gametest
     * é fechada por barreira oito blocos acima do chão, e uma janela
     * larga para cima encontrava o teto em vez do terreno.
     */
    static final int WINDOW_UP = BuildSiteScanner.MAX_SLOPE;

    /**
     * Quanto abaixo.
     *
     * <p>Mais folgado que para cima por dois motivos: o centro da
     * colônia vem das camas, que ficam no piso das casas, um ou dois
     * blocos acima da rua; e uma vila em encosta se estende morro
     * abaixo, não morro acima.
     */
    static final int WINDOW_DOWN = 8;

    /**
     * Quanto uma coluna do lote pode fugir do nível da rua.
     *
     * <p>Desde 2026-09-30 (decisão do autor) a base fica na altura da rua ou
     * um bloco acima; cada coluna pode estar uma camada abaixo da base, numa
     * lacuna segura que a preparação aterra. Mais que isso é recusado.
     */
    static final int ROAD_LEVEL_TOLERANCE = 0;

    /**
     * Quanto da base precisa estar no nível exato da rua, em por cento.
     *
     * <p><b>Decisão do autor, 2026-09-28:</b> pelo menos metade das colunas
     * precisa ter apoio físico exatamente na altura da rua. A outra metade
     * pode ser uma depressão segura de uma camada, preenchida na reserva com
     * o solo padrão do bioma.
     *
     * <p>A {@link #ROAD_LEVEL_TOLERANCE} é <b>por coluna</b> e nada
     * exigia que as colunas concordassem entre si. Esta é a régua do
     * conjunto.
     *
     */
    static final int LEVEL_BASE_PERCENT = 50;

    /**
     * A altura em que a casa assenta, se este lote servir.
     *
     * <p>Serve quando todas as colunas dele são chão natural, o desnível
     * cabe em {@link BuildSiteScanner#MAX_SLOPE}, e nada ali é peça de vila ou coisa que
     * o jogador pôs — a Regra 3 vale para escolher lugar tanto quanto
     * para quebrar bloco. Construir por cima da casa de alguém seria a
     * pior forma de desobedecê-la.
     *
     * @return a altura do nível-base mais comum do lote. A casa assenta
     *     sobre esse nível para que a base aceite a tolerância de desnível
     *     sem transformar um bloco elevado em espaço livre
     */
    static Optional<Integer> flatGroundAt(
            ServerWorld world, UUID colonyId, int originX, int originZ, int aroundY,
            int roadY, ColonyPos size) {

        boolean besideOriginal = LotSpacing.tooCloseToOriginal(world, originX, originZ, size);
        if (besideOriginal || LotSpacing.tooClose(colonyId, originX, originZ, size)) {
            refuse(world, colonyId, LotRefusals.Reason.TOO_CLOSE, originX, originZ, size,
                    new BlockPos(originX, aroundY, originZ), besideOriginal ? "original house" : "spacing");

            return Optional.empty();
        }

        // A altura de cada coluna em relação à rua: -1, 0 ou +1. A base é
        // escolhida depois de a pegada inteira passar pelas perguntas.
        int[] offsets = new int[size.x() * size.z()];
        int column = 0;
        // Alguma coluna a dois da rua: o lote só serve aplainado (LotTerraform).
        boolean uneven = false;

        for (int dx = 0; dx < size.x(); dx++) {
            for (int dz = 0; dz < size.z(); dz++) {
                int x = originX + dx;
                int z = originZ + dz;

                // A janela sobe até o corte da terraplanagem: a duna de até MAX_CUT é chão, não teto.
                Optional<BlockPos> found = LotGround.groundInColumn(world, x, z, aroundY, LotTerraform.MAX_CUT);

                if (found.isEmpty()) {
                    refuse(world, colonyId, LotRefusals.Reason.NO_GROUND, originX, originZ, size,
                            new BlockPos(x, aroundY, z), "no ground near y=" + aroundY);

                    return Optional.empty();
                }

                BlockPos ground = found.get();

                // <b>Do mais barato para o mais caro</b> — 2026-09-15. A
                // ordem desta fila é decisão de custo, e não de regra:
                // toda pergunta aqui reprova o lote inteiro, então a
                // resposta final não depende de quem pergunta primeiro —
                // só o preço de chegar nela depende.
                //
                // <b>O que o log do autor mediu:</b> ciclos de 98, 57 e 54
                // ms, acima do tique de 50 ms, com o planejador levando 72
                // ms do pior; 192.448 recusas num ciclo, das quais 126.315
                // pela Regra 3. A Regra 3 era a SEGUNDA pergunta da fila e
                // é a mais cara de todas — {@code isVillageOriginal}
                // consulta o {@code StructureAccessor} —, enquanto a
                // comparação de dois inteiros da Regra 19, que respondeu
                // por 24.350 recusas, era a SEXTA. Toda coluna reprovada
                // pela régua da rua pagava a consulta de estrutura antes
                // de chegar à comparação que a reprovaria de graça.
                //
                // <b>A guarda barata do isVillageOriginal não salvava o
                // caso</b>, e é o que torna a troca valiosa: ela sai cedo
                // quando o bloco não tem referência de estrutura nenhuma,
                // e dentro de uma vila os blocos têm — que é justamente
                // onde a colônia procura lote.
                //
                // <b>O que muda no log</b>, sem nada mudar no jogo: uma
                // coluna reprovável por mais de um motivo passa a ser
                // contada pelo motivo mais barato. Espere a Regra 3 cair e
                // a régua da rua subir. Ver
                // {@code theCheapRefusalAnswersBeforeTheExpensiveOne}.

                // A Regra 19: no nível da rua, e não apenas plano entre
                // si. Um lote inteiro dois blocos acima do caminho é
                // plano e é uma varanda sem escada — a porta da Regra 17
                // daria para o alto de um degrau que ninguém sobe.
                //
                // Primeira da fila por ser a única que não lê o mundo: o
                // chão já está na mão, e a pergunta é a comparação de dois
                // inteiros.
                //
                // <b>Decisão do autor, 2026-09-30:</b> a base fica na altura
                // da rua ou um bloco acima dela, nunca abaixo. Cada coluna
                // pode estar uma abaixo da base escolhida (a lacuna de uma
                // camada de 28-09, aterrada), então o chão lido aqui vai de
                // -1 a +1 em relação à rua.
                //
                // Terraplanagem do lote (Regra 459): a coluna a até LotTerraform.MAX_CUT acima ou
                // MAX_FILL abaixo da rua ainda serve, aplainada até a base na rua; mais longe, é recusada.
                int levelOffset = ground.getY() - roadY;
                if (levelOffset > LotTerraform.MAX_CUT || -levelOffset > LotTerraform.MAX_FILL) {
                    refuse(world, colonyId, LotRefusals.Reason.OFF_ROAD_LEVEL, originX, originZ, size, ground,
                            "offset " + levelOffset + " from street y=" + roadY);
                    VolumeSample.offRoad(levelOffset > 0 ? "+" + levelOffset : String.valueOf(levelOffset));

                    return Optional.empty();
                }
                uneven |= levelOffset < -1 || levelOffset > 1;
                offsets[column++] = levelOffset;

                // Uma leitura de bloco, logo depois da comparação gratuita
                // acima — P1.3, 2026-09-23. Fica antes da Regra 3 e da
                // reserva de rua porque uma cama é sempre peça de vila e a
                // categoria mais específica; conferir aqui, e não junto com
                // {@code NOT_NATURAL_GROUND}, é o que mantém
                // {@code bedAndRoadRefusalsAreIndependent} separando as
                // duas telemetrias em vez de uma engolir a outra.
                if (world.getBlockState(ground).getBlock() instanceof BedBlock) {
                    refuse(world, colonyId, LotRefusals.Reason.BED, originX, originZ, size, ground, "");

                    return Optional.empty();
                }

                // Guarda as alturas para determinar a altura única do piso
                // depois da validação de toda a pegada.
                // <b>E as três do meio ficam na ordem em que sempre
                // estiveram</b>, de propósito. Custam a mesma coisa — uma
                // consulta em memória, uma leitura de bloco, uma leitura
                // de bloco —, então trocá-las não compra desempenho e
                // <b>estraga o diagnóstico</b>: pôr o {@code isLotGround}
                // na frente fez o caminho de terra reservado como estrada
                // passar a ser recusado por "não é solo natural", porque
                // {@code dirt_path} não é cubo inteiro. A recusa continuava
                // certa e o log passava a mentir sobre o motivo. Foi o
                // {@code everyReservedRoadMaterialBlocksTheWholeFootprint}
                // que pegou, na primeira tentativa desta mudança.

                // Consulta em memória, ao registro de obras da colônia.
                if (BlockProtection.isColonyBuilt(ground)) {
                    VolumeSample.colonyBuilt();

                    refuse(world, colonyId, LotRefusals.Reason.OCCUPIED, originX, originZ, size, ground,
                            "colony building on the ground");

                    return Optional.empty();
                }

                // Uma leitura de bloco e uma consulta ao índice de ruas, e
                // a guarda do isPaving sai cedo no caso comum.
                //
                // <b>A reserva é da rua que a colônia calçou</b> — P1.0,
                // 2026-09-17. Era o RoadIndex.isRoadArea, que conta o calçamento
                // original da vila como reserva; numa vila gerada isso é
                // 54,8% das recusas, e o playtest de 42 minutos fechou com
                // 960.672 colunas testadas e zero aprovadas. Ver
                // RoadIndex.isReservedAgainstLots — a Regra 3 continua adiante, e
                // bloco original que não é calçamento segue intocável.
                if (RoadIndex.isReservedAgainstLots(world, colonyId, ground)) {
                    refuse(world, colonyId, LotRefusals.Reason.ROAD, originX, originZ, size, ground, "");

                    return Optional.empty();
                }

                // Uma leitura do bloco que já está na mão.
                if (!LotGround.isLotGround(world, ground)) {
                    refuse(world, colonyId, LotRefusals.Reason.NOT_NATURAL_GROUND, originX, originZ, size, ground, "");
                    VolumeSample.softGround(world, ground);

                    return Optional.empty();
                }

                // A Regra 3, e a pergunta mais cara da fila: por último,
                // depois de as baratas terem tirado o que podiam.
                //
                // <b>Mas o chão do bioma não é peça de vila</b> — P1.3,
                // 2026-09-18, e o número que decidiu veio do jogo. Num
                // mundo só de deserto: 16.016 colunas, <b>zero
                // aprovadas</b>, 69% recusadas aqui — contra 19% na
                // planície. A amostra disse de que eram feitas:
                //
                //   5696 smooth_sandstone; 5403 sand; 1548 chest; 2 oak_log
                //
                // <b>87% é areia e arenito</b>, que no deserto é o terreno
                // em que a vila foi assentada — o gerador inclui o chão na
                // caixa da estrutura. Proibir construir sobre o chão do
                // bioma é proibir a colônia de trabalhar dentro da própria
                // vila, que é literalmente o que o javadoc de
                // {@code isVillageOriginal} diz que não deve acontecer.
                //
                // <b>A Regra 3 continua inteira para o que ela existe.</b>
                // Baú, tronco, porta, cama — peça posta pelo gerador —
                // seguem intocáveis; o que deixa de recusar é o solo
                // natural. É o mesmo movimento de 09-15 em
                // {@code isReservedAgainstLots}, que separou calçamento de
                // reserva e abriu 313 lotes na planície.
                if (BlockProtection.isVillageOriginal(world, ground)
                        && !LotGround.isBiomeGround(world, ground)) {

                    refuse(world, colonyId, LotRefusals.Reason.PROTECTED, originX, originZ, size, ground, "");

                    return Optional.empty();
                }

                // A Regra 22 é aplicada depois que o nível-base comum for
                // conhecido. Conferir a partir do chão de cada coluna faria
                // um degrau isolado parecer apoio e deixaria o bloco dentro
                // da caixa real da obra.
            }
        }

        int columns = size.x() * size.z();

        // A base na altura da rua, e só se ela não servir, um acima —
        // decisão do autor, 2026-09-30. Um acima, a porta fica um degrau
        // acima da rua, que o aldeão sobe; se a frente dela ficar dois abaixo
        // do piso, a abertura da obra põe o degrau (DoorStep).
        OptionalInt base = uneven ? OptionalInt.empty() : baseFor(world, originX, originZ, size, roadY, offsets, 0);

        if (base.isEmpty() && !uneven) {
            base = baseFor(world, originX, originZ, size, roadY, offsets, 1);
        }

        // O lote que não serve como está ainda serve aplainado, com a base
        // exatamente na rua (LotTerraform, fase 1): corte só de chão, aterro só
        // sobre vazio. O estrito vem antes, e o lote que já servia não muda.
        boolean levelled = false;

        if (base.isEmpty() && levels(world, originX, originZ, size, roadY, offsets)) {
            base = OptionalInt.of(roadY);
            levelled = true;
        }

        if (base.isEmpty()) {
            refuse(world, colonyId, LotRefusals.Reason.OFF_ROAD_LEVEL, originX, originZ, size,
                    new BlockPos(originX, roadY, originZ), "no common base at street y=" + roadY);
            VolumeSample.offRoad("unlevelled");

            return Optional.empty();
        }

        int baseY = base.getAsInt();

        // O lote aplainado vale com 2 lados acessíveis ou mais, ligados por fora (Regra 459).
        if (levelled && LotAccess.reachableSides(world, originX, originZ, size.x(), size.z(), baseY) < 2) {
            refuse(world, colonyId, LotRefusals.Reason.OFF_ROAD_LEVEL, originX, originZ, size,
                    new BlockPos(originX, baseY, originZ), "fewer than 2 accessible sides");
            VolumeSample.offRoad("access");

            return Optional.empty();
        }

        // O lote que fica em pedestal ou em buraco é da encosta, e não da vila (Regra 590).
        if (LotAccess.isSteep(world, originX, originZ, size.x(), size.z(), baseY)) {
            refuse(world, colonyId, LotRefusals.Reason.STEEP, originX, originZ, size,
                    new BlockPos(originX, baseY, originZ), "more than a quarter of the sides in steps");

            return Optional.empty();
        }

        // O lote cuja escada não chega ao morro pediria muro (Regra 746).
        if (LotAccess.needsAWall(world, originX, originZ, size.x(), size.z(), baseY)) {
            refuse(world, colonyId, LotRefusals.Reason.STEEP, originX, originZ, size,
                    new BlockPos(originX, baseY, originZ), "a stair of one block per column does not reach the ground around");

            return Optional.empty();
        }

        // A caixa real da obra começa no piso comum, não no chão de cada
        // coluna. Assim, degraus, blocos voando e restos de outra construção
        // dentro da pegada não podem ser confundidos com terreno de apoio.
        int index = 0;

        for (int dx = 0; dx < size.x(); dx++) {
            for (int dz = 0; dz < size.z(); dz++) {
                // No lote aplainado, o chão acima da base é corte, não ocupação:
                // o volume se confere a partir do chão de hoje.
                int from = levelled ? Math.max(baseY, roadY + offsets[index]) + 1 : baseY + 1;
                index++;

                if (!LotClearance.isClearAbove(
                        world,
                        originX + dx,
                        originZ + dz,
                        from,
                        Math.max(size.y(), BuildSiteScanner.VERTICAL_CLEARANCE) + baseY + 1 - from)) {
                    refuse(world, colonyId, LotRefusals.Reason.OCCUPIED, originX, originZ, size,
                            new BlockPos(originX + dx, from, originZ + dz), "volume above y=" + from);

                    return Optional.empty();
                }
            }
        }

        // <b>E a caixa inteira não pode pisar em casa que já existe</b> —
        // 2026-09-19, visto em jogo: uma obra nova nasceu EM CIMA de uma
        // casa pronta, acavalando as duas.
        //
        // <b>Por que as perguntas de cima não pegaram.</b> A Regra 22
        // pergunta {@code isColonyBuilt(ground)} — <b>uma posição por
        // coluna</b>, a do chão encontrado — e a conferência de volume
        // começa <i>acima</i> dela. Um prédio cuja caixa cubra a coluna
        // em outra altura não é visto por nenhuma das duas: nem no ponto
        // do chão, nem na janela que começa depois dele.
        //
        // Aqui a pergunta é caixa contra caixa, que é a forma do que se
        // quer impedir. Uma vez por lote, e não por coluna — é o último
        // portão, e a essa altura só sobrou um candidato.
        ColonyPos floor = new ColonyPos(originX, baseY + 1, originZ);

        ColonyPos ceiling = new ColonyPos(
                originX + size.x() - 1,
                baseY + Math.max(size.y(), BuildSiteScanner.VERTICAL_CLEARANCE),
                originZ + size.z() - 1);

        String overlap = LotClearance.overlapsVillageStructure(world, floor, ceiling) ? "village structure"
                : VillageColonyMod.BUILDINGS.anythingBuiltInside(floor, ceiling) ? "colony building"
                : LotClearance.overlapsFoundationFootprint(floor, ceiling) ? "foundation footprint"
                : LotClearance.overlapsConstructionSite(world, colonyId, floor, ceiling, null) ? "construction site"
                : "";

        if (!overlap.isEmpty()) {
            refuse(world, colonyId, LotRefusals.Reason.OCCUPIED, originX, originZ, size,
                    MinecraftTypeAdapter.toBlockPos(floor), "overlaps " + overlap);

            return Optional.empty();
        }

        // A última pergunta, e a mais cara: se do lote se chega a pé à vila (Regra 542).
        if (!LotReach.reachesTheVillage(world, colonyId, originX, originZ, size.x(), size.z(), baseY)) {
            refuse(world, colonyId, LotRefusals.Reason.NO_WAY, originX, originZ, size,
                    new BlockPos(originX, baseY, originZ), "no dry way to the village");

            return Optional.empty();
        }

        // <b>A pegada inteira passou</b> — 2026-09-17. É o par que
        // faltava ao LotRefusals: ele contava só o que some, e um
        // denominador sem numerador não diz se a vila está apertada ou
        // sem chão nenhum. Ver LotRefusals.accepted.
        LotRefusals.accepted(colonyId, columns);
        LotJournal.tested(world, colonyId, originX, originZ, size, LotJournal.ACCEPTED,
                new BlockPos(originX, baseY, originZ), levelled ? "levelled" : "");

        // O piso fica imediatamente acima do chão que passou em todas as
        // colunas da pegada.
        return Optional.of(baseY + 1);
    }

    /** A recusa conta no resumo do dia (Regra 375) e vai para o diário com a coluna e o detalhe (Regra 407). */
    private static void refuse(ServerWorld world, UUID colonyId, LotRefusals.Reason reason, int originX, int originZ,
                               ColonyPos size, BlockPos at, String detail) {
        LotRefusals.refusedAt(colonyId, reason, originX, originZ);
        LotJournal.tested(world, colonyId, originX, originZ, size, reason.name(), at, detail);
    }

    /** Se cada coluna pode ser levada à base na rua (LotTerraform.columnLevels). */
    private static boolean levels(
            ServerWorld world, int originX, int originZ, ColonyPos size, int roadY, int[] offsets) {
        int index = 0;

        for (int dx = 0; dx < size.x(); dx++) {
            for (int dz = 0; dz < size.z(); dz++) {
                if (!LotTerraform.columnLevels(world, originX + dx, originZ + dz, roadY + offsets[index++], roadY)) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * A base {@code roadY + lift}, se ela servir: pelo menos metade das
     * colunas já apoia nela, e cada outra está uma camada abaixo, numa lacuna
     * que a preparação aterra — a régua de 28-09 medida a partir da base.
     */
    private static OptionalInt baseFor(
            ServerWorld world, int originX, int originZ, ColonyPos size, int roadY,
            int[] offsets, int lift) {

        int supported = 0;
        int baseY = roadY + lift;

        for (int dx = 0; dx < size.x(); dx++) {
            for (int dz = 0; dz < size.z(); dz++) {
                int below = offsets[dx * size.z() + dz] - lift;

                if (below == 0) {
                    supported++;
                } else if (below != -1
                        || !FoundationPreparation.isFillableBaseGap(
                                world, new BlockPos(originX + dx, baseY, originZ + dz))) {
                    return OptionalInt.empty();
                }
            }
        }

        return supported * 100 < offsets.length * LEVEL_BASE_PERCENT
                ? OptionalInt.empty()
                : OptionalInt.of(baseY);
    }
}
