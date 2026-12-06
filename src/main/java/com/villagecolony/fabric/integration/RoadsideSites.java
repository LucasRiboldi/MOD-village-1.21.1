package com.villagecolony.fabric.integration;

import com.villagecolony.core.coordination.VillageExpansion;
import com.villagecolony.core.colony.model.Colony;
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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * O lote logo ao lado de um trecho de rua, com a porta voltada para ela — separado de
 * {@link BuildSiteScanner} em 2026-09-24, quando ele passou de 2.000 linhas.
 * Os comentários vieram junto sem mudança.
 */
public final class RoadsideSites {

    private RoadsideSites() {
    }

    /**
     * Um lote encostado <b>nestas</b> colunas, sem varrer o raio — E26.
     *
     * <p>Existe por causa de uma conta que a sessão de 2026-08-25 tornou
     * concreta: uma resposta de lote custa dezessete ciclos, oito minutos
     * e meio. Quando a Regra 15 acaba de calçar um trecho, a colônia
     * <b>sabe</b> onde nasceu beira nova — e mandá-la redescobrir isso
     * varrendo o raio inteiro é pagar oito minutos por uma informação
     * que ela tem na mão.
     *
     * <p>Não substitui a varredura: ela continua sendo quem acha lote em
     * vila que ainda tem beira livre, e quem anota as pontas de rua. Isto
     * é o atalho do caso em que a colônia acabou de criar a beira.
     *
     * @param road as colunas recém-calçadas, na ordem em que saíram
     */
    public static Optional<Site> findBeside(
            ServerWorld world, UUID colonyId, ColonyPos center,
            List<ColonyPos> plans, List<ColonyPos> road) {

        return findBesideForFootprints(
                world, colonyId, center, BuildSiteScanner.footprintsForAnyRoadSide(plans), road);
    }

    /** Encontra um lote usando a dimensão válida para o lado da rua. */
    public static Optional<Site> findBesideForFootprints(
            ServerWorld world, UUID colonyId, ColonyPos center,
            List<BuildSiteScanner.Footprint> footprints, List<ColonyPos> road) {

        BlockPos from = MinecraftTypeAdapter.toBlockPos(center);
        LotJournal.searching(colonyId, LotJournal.Search.ROAD_GROWTH, from.getX(), from.getZ());

        for (ColonyPos column : road) {
            Optional<Site> site = siteBesideRoadAt(
                    world, colonyId, from, column.x(), column.z(), from.getY(), footprints);

            if (site.isPresent()) {
                // Achou: a varredura em curso perde o sentido, e o cursor
                // dela sai para a próxima começar limpa.
                SweepState.SWEEPS.remove(colonyId);

                return site;
            }
        }

        return Optional.empty();
    }

    /**
     * Se esta coluna é estrada, o lote livre ao lado dela.
     *
     * <p>Testa as quatro direções na ordem do enum, e a primeira que
     * servir vence. Não há critério melhor no MVP: as quatro são
     * igualmente boas, e escolher por sorteio faria a mesma vila crescer
     * diferente a cada sessão, o que é ruim de depurar.
     */
    static Optional<Site> siteBesideRoadAt(
            ServerWorld world, UUID colonyId, BlockPos center,
            int x, int z, int aroundY, List<BuildSiteScanner.Footprint> footprints) {

        return siteBesideRoadAt(world, colonyId, center, x, z, aroundY, footprints, true);
    }

    /** A busca local usa as mesmas recusas, sem registrar ruas ou pontas — ADR-043. */
    static Optional<Site> siteBesideRoadAt(
            ServerWorld world, UUID colonyId, BlockPos center,
            int x, int z, int aroundY, List<BuildSiteScanner.Footprint> footprints,
            boolean recordRoads) {

        Optional<BlockPos> ground = roadGroundAt(world, colonyId, x, z, aroundY);

        // Material oficial so vira rua quando pertence a ROAD_AREA.
        if (ground.isEmpty() || !RoadIndex.isRoadArea(world, colonyId, ground.get())) {
            return Optional.empty();
        }

        // A Regra 15 pega carona aqui — 2026-08-21. Esta coluna é rua, e
        // esta varredura é a única que passa por todas elas. Perguntar
        // agora se ela é ponta custa algumas leituras nas poucas colunas
        // calçadas; perguntar depois custaria o raio inteiro de novo.
        if (recordRoads) {
            RoadExtension.consider(world, colonyId, ground.get(), center);

            // Esta coluna é rua, e esta varredura é a única que passa por
            // todas elas — o índice se enche exatamente aqui, e de graça.
            Set<Long> building = SweepState.BUILDING.get(colonyId);

            if (building != null) {
                building.add(ColonyRoads.column(x, z));
            }
        }

        // Na vez da borda, só o lote na faixa da borda da vila (Regra 56).
        if (VillageExpansion.isEdgeTurn(colonyId) && VillageColonyMod.COLONIES.find(colonyId)
                .flatMap(Colony::bounds)
                .filter(box -> !VillageExpansion.allowsLotAt(colonyId, box, x, z))
                .isPresent()) {
            return Optional.empty();
        }

        // A altura da rua, que a Regra 19 usa como régua do lote.
        int roadY = ground.get().getY();

        for (BuildSiteScanner.Footprint footprint : footprints) {
            // O lote se mede pela rua dele, e não pelo centro da vila: numa encosta,
            // o morro atrás da rua saía da janela do centro (terraplanagem, fase 1).
            Optional<Site> site = siteFor(
                    world, colonyId, x, z, roadY, roadY, footprint.size(), footprint.doorSide())
                    .filter(found -> footprint.location().test(found.origin(), found.size()));

            if (site.isPresent()) {
                return site;
            }
        }

        return Optional.empty();
    }

    /**
     * O chão da coluna, para saber se ela é rua: na janela do centro, ou na superfície dela se esta
     * cai na altura da caixa da vila — deserto jogado, 2026-10-20: a vila na encosta da duna tinha
     * ruas de y63 a y72, a janela do centro (+2) só via as de baixo, à beira d'água, e a colônia
     * ficou 2,8 dias sem lote aprovado. A rua de cima continua medindo o lote pela altura dela.
     */
    static Optional<BlockPos> roadGroundAt(ServerWorld world, UUID colonyId, int x, int z, int aroundY) {
        Optional<BlockPos> near = LotGround.groundInColumn(world, x, z, aroundY);

        if (near.isPresent() && RoadIndex.isRoadArea(world, colonyId, near.get())) {
            return near;
        }

        WorldChunk chunk = world.getChunkManager().getWorldChunk(x >> 4, z >> 4);
        Optional<com.villagecolony.core.colony.model.VillageBounds> box =
                VillageColonyMod.COLONIES.find(colonyId).flatMap(Colony::bounds);

        if (chunk == null || box.isEmpty()) {
            return near;
        }

        BlockPos surface = new BlockPos(x, chunk.sampleHeightmap(
                net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);

        return surface.getY() >= box.get().minY() && surface.getY() <= box.get().maxY()
                ? Optional.of(surface)
                : near;
    }

    /** O lote desta planta ao lado desta rua, se houver. */
    static Optional<Site> siteFor(
            ServerWorld world, UUID colonyId, int x, int z, int aroundY, int roadY,
            ColonyPos size, Direction doorSide) {

        for (Direction side : Direction.Type.HORIZONTAL) {
            if (side.getOpposite() != doorSide) {
                continue;
            }

            for (int setback : SETBACKS) {
                Optional<Site> site = siteAt(world, colonyId, x, z, aroundY, roadY, size, side, setback);

                if (site.isPresent()) {
                    return site;
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Quantos blocos o lote pode ficar recuado da rua — autor, 2026-10-12: <i>"tem vários
     * espaços visivelmente vazios para construção, mas o sistema não os identifica"</i>. A beira
     * das ruas de uma vila gerada já tem as casas dela; o lote recuado ganha um caminho até a rua.
     */
    static final int[] SETBACKS = {0, 3};

    private static Optional<Site> siteAt(
            ServerWorld world, UUID colonyId, int x, int z, int aroundY, int roadY,
            ColonyPos size, Direction side, int setback) {

        List<ColonyPos> path = new ArrayList<>();

        for (int step = 1; step <= setback; step++) {
            Optional<BlockPos> ground = LotGround.groundInColumn(
                    world, x + side.getOffsetX() * step, z + side.getOffsetZ() * step, aroundY);

            if (ground.isEmpty() || Math.abs(ground.get().getY() - roadY) > 1
                    || !LotGround.isNaturalGround(world.getBlockState(ground.get()))
                    || !world.getBlockState(ground.get().up()).isReplaceable()
                    || BlockProtection.isColonyBuilt(ground.get())) {
                return Optional.empty();
            }

            path.add(MinecraftTypeAdapter.toColonyPos(ground.get()));
        }

        {
            // O lote começa no bloco seguinte à estrada (decisão 1), ou depois do recuo.
            int lotX = x + side.getOffsetX() * (1 + setback);
            int lotZ = z + side.getOffsetZ() * (1 + setback);

            // A casa se estende para longe da estrada, e não por cima
            // dela: partindo da beira, o canto do lote recua meia casa
            // nos eixos que não são o da direção.
            int baseX = side.getOffsetX() < 0 ? lotX - size.x() + 1 : lotX;
            int baseZ = side.getOffsetZ() < 0 ? lotZ - size.z() + 1 : lotZ;

            // <b>Alternativas antes de recusar</b> — pedido do autor,
            // 2026-09-30. Cada coluna de rua tinha um só candidato, ancorado
            // numa ponta, e metade das recusas da sessão das 02:45 foi a rua
            // dobrando para dentro dele. Agora a pegada também desliza ao
            // longo da rua, sem se afastar dela (a porta continua na rua, a
            // Regra 17); a posição de sempre continua sendo a primeira.
            boolean roadRunsAlongX = side.getOffsetX() == 0;
            int along = roadRunsAlongX ? size.x() : size.z();

            for (int slide : slidesFor(along)) {
                int originX = baseX + (roadRunsAlongX ? slide : 0);
                int originZ = baseZ + (roadRunsAlongX ? 0 : slide);

                Optional<Integer> floor = LotLevel.flatGroundAt(
                        world, colonyId, originX, originZ, aroundY, roadY, size);

                if (floor.isPresent()) {
                    // A rua fica do lado oposto àquele para onde o lote
                    // cresceu: `side` aponta da rua para o lote, e a porta
                    // olha de volta para ela.
                    return Optional.of(new Site(
                            new ColonyPos(originX, floor.get(), originZ),
                            side.getOpposite(),
                            size,
                            path));
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Onde a pegada começa ao longo da rua, relativa à coluna: ancorada nela
     * (a posição de sempre), na outra ponta e no meio.
     */
    private static int[] slidesFor(int along) {
        int end = -(along - 1);
        int middle = end / 2;

        if (end == 0) {
            return new int[] {0};
        }

        return middle == 0 || middle == end
                ? new int[] {0, end}
                : new int[] {0, end, middle};
    }
}
