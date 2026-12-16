package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A rede de cada parede de salão — Regra 425, ADR-076. */
class MineSpineTest {

    private static final ColonyPos WALL = new ColonyPos(4, 20, 0);

    @Test
    void aFreeWallGetsTheFullCorridorAndAPairOfGalleriesEverySixBlocks() {
        List<MineRound> spine = MineSpine.plan(WALL, Side.EAST, (feet, gallery, row) -> true);

        assertEquals(new MineRound.Gallery(Side.EAST, MineSpine.MAIN_LENGTH), spine.getFirst().galleries().getFirst());
        assertEquals(1 + 5, spine.size(), "corredor e galerias nas fileiras 6, 12, 18, 24 e 30");
        for (int piece = 1; piece < spine.size(); piece++) {
            MineRound branches = spine.get(piece);
            assertEquals(new ColonyPos(WALL.x() + piece * MineSpine.BRANCH_EVERY, WALL.y(), WALL.z()), branches.feet());
            assertEquals(List.of(new MineRound.Gallery(Side.SOUTH, MineSpine.BRANCH_REACH + 1),
                    new MineRound.Gallery(Side.NORTH, MineSpine.BRANCH_REACH + 1)), branches.galleries());
        }
    }

    /** Regra 448: a tocha fica dentro da galeria, presa em rocha que nenhuma peça da espinha cava. */
    @Test
    void everyNetworkTorchHangsInsideOnRockThatStays() {
        List<MineRound> spine = MineSpine.plan(WALL, Side.EAST, (feet, gallery, row) -> true);
        List<MineShaft.WallLight> lights = spine.stream().flatMap(round -> round.lights().stream()).toList();

        assertEquals(5 + 10 * 3, lights.size(), "corredor de 32 com 5 tochas e dez galerias de 17 com 3 cada");
        for (MineShaft.WallLight light : lights) {
            ColonyPos behind = new ColonyPos(light.at().x() + light.wall().offsetX(), light.at().y(),
                    light.at().z() + light.wall().offsetZ());

            assertTrue(spine.stream().anyMatch(round -> round.contains(light.at())), "tocha fora da galeria: " + light);
            assertTrue(spine.stream().noneMatch(round -> round.contains(behind)), "tocha presa em vão: " + light);
        }
    }

    @Test
    void galleriesLeaveThreeBlocksOfRockBetweenThem() {
        List<MineRound> spine = MineSpine.plan(WALL, Side.EAST, (feet, gallery, row) -> true);
        int z = WALL.z() + 5;

        assertTrue(spine.stream().anyMatch(round -> round.contains(new ColonyPos(WALL.x() + 7, WALL.y(), z))));
        assertTrue(spine.stream().anyMatch(round -> round.contains(new ColonyPos(WALL.x() + 11, WALL.y(), z))));
        for (int x = WALL.x() + 8; x <= WALL.x() + 10; x++) {
            ColonyPos rock = new ColonyPos(x, WALL.y(), z);
            assertTrue(spine.stream().noneMatch(round -> round.contains(rock)), "rocha entre galerias em " + rock);
        }
    }

    @Test
    void theCorridorStopsWhereTheCheckRefusesAndTakesOnlyTheGalleriesItReaches() {
        List<MineRound> spine = MineSpine.plan(WALL, Side.EAST,
                (feet, gallery, row) -> gallery.direction() != Side.EAST || row <= 13);

        assertEquals(13, spine.getFirst().galleries().getFirst().length());
        assertEquals(List.of(WALL.x() + 6, WALL.x() + 12),
                spine.stream().skip(1).map(round -> round.feet().x()).toList());
    }

    @Test
    void aShortCorridorIsNoSpine() {
        assertTrue(MineSpine.plan(WALL, Side.EAST,
                (feet, gallery, row) -> row < MineSpine.MIN_MAIN).isEmpty());
    }

    @Test
    void aGalleryThatCannotLeaveTheCorridorIsDropped() {
        List<MineRound> spine = MineSpine.plan(WALL, Side.EAST,
                (feet, gallery, row) -> gallery.direction() != Side.NORTH || row < 2);

        assertTrue(spine.stream().skip(1).allMatch(round -> round.galleries().stream()
                .noneMatch(gallery -> gallery.direction() == Side.NORTH)));
    }

    /** Os pés das peças saem do desenho sem perguntar ao mundo: a parede e um ponto a cada 6 blocos. */
    @Test
    void theFeetOfThePiecesAreTheWallAndEverySixBlocks() {
        for (Side side : Side.values()) {
            List<ColonyPos> feet = MineSpine.pieceFeet(WALL, side);

            assertEquals(MineSpine.plan(WALL, side, (at, gallery, row) -> true).stream().map(MineRound::feet).toList(), feet);
            assertEquals(6, feet.size());
            assertEquals(WALL, feet.getFirst());
            assertEquals(new ColonyPos(WALL.x() + 30 * side.offsetX(), WALL.y(), WALL.z() + 30 * side.offsetZ()),
                    feet.getLast());
        }
    }

    @Test
    void theShortestCorridorHasNoGallery() {
        List<MineRound> spine = MineSpine.plan(WALL, Side.EAST, (feet, gallery, row) -> row <= MineSpine.MIN_MAIN);

        assertEquals(1, spine.size());
        assertEquals(MineSpine.MIN_MAIN, spine.getFirst().galleries().getFirst().length());
    }

    /** A galeria na fileira 6 pede a fileira 7 do corredor: três pistas. */
    @Test
    void aGalleryNeedsTheCorridorOneRowPastIt() {
        assertEquals(1, MineSpine.plan(WALL, Side.EAST,
                (feet, gallery, row) -> gallery.direction() != Side.EAST || row <= 6).size());
        assertEquals(2, MineSpine.plan(WALL, Side.EAST,
                (feet, gallery, row) -> gallery.direction() != Side.EAST || row <= 7).size());
    }
}
