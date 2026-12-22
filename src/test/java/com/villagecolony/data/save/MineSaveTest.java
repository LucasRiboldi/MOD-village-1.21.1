package com.villagecolony.data.save;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.ColonyLifecycle;
import com.villagecolony.core.colony.model.ColonyState;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A mina atravessa o fechar do mundo — 2026-08-20.
 *
 * <p>O mundo guarda os túneis; ninguém guardava a mina. Reabrindo o save,
 * o mineiro reprocurava a boca — e achava outra, alguns blocos abaixo,
 * porque a de ontem tinha sido cavada — e recomeçava a fronteira do
 * primeiro degrau, revarrendo índice por índice tudo o que já estava
 * aberto. Custava pouco no primeiro dia e crescia com a profundidade.
 *
 * <p>Round-trip puro, como {@link ConstructionSaveTest}: toca NBT e não
 * precisa de servidor.
 */
class MineSaveTest {

    private static final ColonyPos CENTER = new ColonyPos(0, 64, 0);

    private static final ColonyPos MOUTH = new ColonyPos(40, 63, -8);

    private static ColonySavedData empty() {
        return ColonySavedData.TYPE.constructor().get();
    }

    private static ColonySavedData roundTrip(ColonySavedData data) {
        NbtCompound nbt = data.writeNbt(new NbtCompound(), null);

        return ColonySavedData.TYPE.deserializer().apply(nbt, null);
    }

    private static Colony colonyAt(UUID id) {
        return Colony.restore(id, CENTER, ColonyState.STABLE, ColonyLifecycle.ACTIVE);
    }

    private static ColonySavedData savedWith(Colony colony, Mine mine) {
        ColonySavedData data = empty();

        data.sync(
                List.of(colony),
                List.of(),
                List.of(),
                List.of(),
                List.of(mine));

        return data;
    }

    @Test
    void twoMovesKeepTheirOldExitsAndSheltersOutsideTheActiveMine() {
        UUID colonyId = UUID.randomUUID();
        ColonyPos secondMouth = new ColonyPos(190, 63, -8);
        ColonyPos thirdMouth = new ColonyPos(340, 63, -8);
        Mine first = Mine.open(colonyId, MineShaft.opening(MOUTH, Side.EAST));
        MineBunker firstShelter = new MineBunker(first.shaft().positionAt(8), Side.EAST);
        first.graph().recordBunker(firstShelter);
        Mine second = first.replaceShaft(MineShaft.opening(secondMouth, Side.EAST), List.of(MOUTH));
        List<ColonyPos> secondExit = List.of(secondMouth, second.shaft().positionAt(12));
        Mine third = second.replaceShaft(MineShaft.opening(thirdMouth, Side.EAST), secondExit);

        List<Mine> active = roundTrip(savedWith(colonyAt(colonyId), third)).mines();
        assertEquals(1, active.size());
        Mine restored = active.getFirst();
        assertEquals(thirdMouth, restored.entry());
        assertTrue(restored.graph().bunkers().isEmpty());
        assertEquals(List.of(List.of(MOUTH), secondExit), restored.retired().stream().map(Mine.Retired::exitRoute).toList());
        assertEquals(List.of(firstShelter), List.copyOf(restored.retired().getFirst().layout().graph().bunkers()));
        assertTrue(restored.retired().stream().allMatch(site -> site.layout().retired().isEmpty()));
    }

    @Test
    void shiftedStairKeepsTheRouteAndItsFloorAcrossLevelsAndReload() {
        UUID colonyId = UUID.randomUUID();
        MineShaft shaft = MineShaft.from(MOUTH, Side.EAST);
        Mine mine = Mine.open(colonyId, shaft);
        int panel = MineShaft.STAIR_STEP_BLOCKS;
        ColonyPos first = shaft.positionAt(panel);
        MineGraph.StairShift shift = new MineGraph.StairShift(first, Side.NORTH, -1);
        mine.graph().recordShift(shift);
        for (int level = 0; level < 3; level++) {
            mine.arms().forEach(MineArm::finish);
            assertEquals(Mine.LevelAdvance.DEEPENED, mine.advanceIfEveryArmIsDone());
        }

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().getFirst();
        assertEquals(List.of(shift), List.copyOf(back.graph().stairShifts()));
        for (int index = panel; index < 2 * panel; index++) {
            ColonyPos original = shaft.positionAt(index);
            ColonyPos shifted = new ColonyPos(original.x(), original.y(), original.z() + 1);
            assertEquals(shifted, back.graph().positionAt(shaft, index));
            assertTrue(back.graph().shiftedCells().contains(shifted));
        }
        assertTrue(back.graph().stairFloors().contains(new ColonyPos(first.x(), first.y() - 1, first.z() + 1)));
    }

    /** A boca, os dois lados e a fronteira — os quatro que o mundo não diz. */
    @Test
    void theMineSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.restore(
                colonyId,
                MineShaft.from(MOUTH, Side.EAST).rerouted(),
                437);

        List<Mine> read = roundTrip(savedWith(colonyAt(colonyId), mine)).mines();

        assertEquals(1, read.size());

        Mine back = read.get(0);

        assertEquals(colonyId, back.colonyId());
        assertEquals(MOUTH, back.entry());
        assertEquals(mine.shaft().descent(), back.shaft().descent());
        assertEquals(mine.shaft().gallery(), back.shaft().gallery());
        assertEquals(437, back.arm(0).cut());
    }

    @Test
    void bothMinesKeepTheirIdentityAndCampThroughTheSave() {
        UUID colonyId = UUID.randomUUID();
        Mine primary = Mine.restore(colonyId, MineShaft.from(MOUTH, Side.EAST), 17);
        Mine.Camp camp = new Mine.Camp(UUID.randomUUID(), new ColonyPos(-40, 62, 8), Side.WEST);
        Mine secondary = Mine.restore(colonyId, camp.buildingId(), camp, MineShaft.from(camp.mouth(), camp.descent()),
                new int[] {42, 0, 0, 0});
        ColonySavedData data = empty();
        data.sync(List.of(colonyAt(colonyId)), List.of(), List.of(), List.of(), List.of(primary, secondary));

        List<Mine> mines = roundTrip(data).mines();

        assertEquals(2, mines.size());
        assertEquals(colonyId, mines.getFirst().id());
        assertEquals(17, mines.getFirst().arm(0).cut());
        assertEquals(camp.buildingId(), mines.getLast().id());
        assertEquals(camp, mines.getLast().camp().orElseThrow());
        assertEquals(42, mines.getLast().arm(0).cut());
    }

    /** A rampa de subida do fundo atravessa o save (ADR-036 17). */
    /** O formato do nível volta do save: com patamar e sem ele (Regra 254). */
    @Test
    void theLandingShapeSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();
        Mine landed = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));
        Mine old = Mine.open(colonyId, new MineShaft(MOUTH, Side.EAST, Side.WEST));

        assertEquals(true, roundTrip(savedWith(colonyAt(colonyId), landed)).mines().get(0).shaft().landings());
        assertEquals(false, roundTrip(savedWith(colonyAt(colonyId), old)).mines().get(0).shaft().landings());
    }

    @Test
    void theRampSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));

        mine.climbOut(new ColonyPos(40, -40, -8), Side.SOUTH, 33);

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().get(0);

        assertEquals(mine.shaft(), back.shaft());
        assertEquals(33, back.shaft().ascent());
        assertEquals(mine.graph().rampSource().orElseThrow(), back.graph().rampSource().orElseThrow());
    }

    @Test
    void anUnfinishedRoundKeepsItsSurveyedDirectionsAfterReload() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));
        MineRound round = new MineRound(new ColonyPos(38, 45, -8), List.of(
                new MineRound.Gallery(Side.EAST, 18, MineRound.Shape.DOWN_RIGHT),
                new MineRound.Gallery(Side.WEST, 12, MineRound.Shape.TURN_LEFT),
                new MineRound.Gallery(Side.SOUTH, 6)), false);
        mine.graph().recordRound(round);

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().getFirst();

        assertEquals(round, back.graph().roundAt(round.feet()).orElseThrow());
    }

    /** Regra 426: a boca em escada reta volta reta, como nível de agora e como escada guardada do nível de baixo. */
    @Test
    void theStraightMouthSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();
        MineShaft mouth = MineShaft.opening(new ColonyPos(10, 70, 10), Side.WEST);
        Mine atTheMouth = Mine.open(colonyId, mouth);
        Mine below = Mine.restore(colonyId, mouth.deepened(), 0);
        below.graph().recordStage(mouth);

        assertEquals(mouth, roundTrip(savedWith(colonyAt(colonyId), atTheMouth)).mines().getFirst().shaft());
        Mine back = roundTrip(savedWith(colonyAt(colonyId), below)).mines().getFirst();
        assertEquals(mouth, back.graph().stairTo(mouth.deepened().entry()).orElseThrow());
        assertEquals(false, back.shaft().straight());
    }

    /** Regra 425: a rede inteira de uma parede, várias peças no mesmo piso, volta igual depois de salvar. */
    @Test
    void theBunkerSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.open(colonyId, MineShaft.from(new ColonyPos(0, 60, 0), Side.NORTH));
        com.villagecolony.core.construction.model.MineBunker bunker =
                new com.villagecolony.core.construction.model.MineBunker(new ColonyPos(4, 24, -8), Side.WEST);
        mine.graph().recordBunker(bunker);
        NbtCompound saved = new NbtCompound();
        MineGraphSave.write(saved, mine);
        assertEquals(bunker.plan().name(), saved.getList("bunkers", NbtElement.COMPOUND_TYPE)
                .getCompound(0).getString("plan"));

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().getFirst();

        assertEquals(List.of(bunker), List.copyOf(back.graph().bunkers()));
        assertTrue(bunker.shell().stream().allMatch(back.graph()::protectsBunker));
    }

    /** Regra 558: o trecho de estrutura absorvido volta igual, e a caixa estragada no arquivo é ignorada. */
    @Test
    void theAbsorbedStructureSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.open(colonyId, MineShaft.from(new ColonyPos(0, 60, 0), Side.NORTH));
        var annex = new com.villagecolony.core.construction.model.MineAnnex(
                new ColonyPos(-4, 12, 7), new ColonyPos(3, 15, 9));
        NbtCompound empty = new NbtCompound();
        MineGraphSave.write(empty, mine);
        assertEquals(false, empty.contains("annexes"));
        mine.graph().recordAnnex(annex);

        assertEquals(List.of(annex), List.copyOf(roundTrip(savedWith(colonyAt(colonyId), mine)).mines().getFirst()
                .graph().annexes()));

        NbtCompound broken = new NbtCompound();
        MineGraphSave.write(broken, mine);
        for (String axis : List.of("x", "y", "z")) {
            NbtCompound one = broken.copy();
            one.getList("annexes", NbtElement.COMPOUND_TYPE).getCompound(0).getCompound("min").putInt(axis, 99);
            Mine back = Mine.open(colonyId, MineShaft.from(new ColonyPos(0, 60, 0), Side.NORTH));
            MineGraphSave.read(one, back);
            assertTrue(back.graph().annexes().isEmpty(), axis);
        }
    }

    @Test
    void theWholeSpineOfAWallSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.open(colonyId, MineShaft.from(new ColonyPos(0, 60, 0), Side.NORTH));
        List<MineRound> spine = com.villagecolony.core.construction.model.MineSpine.plan(
                new ColonyPos(40, 30, 0), Side.EAST, (feet, gallery, row) -> true);
        spine.forEach(mine.graph()::recordRound);

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().getFirst();

        assertEquals(spine.size(), back.graph().rounds().size());
        for (MineRound piece : spine) {
            assertEquals(piece, back.graph().roundAt(piece.feet()).orElseThrow());
        }
    }

    @Test
    void allThreeStairsKeepTheirShapeAndFloorsAfterReload() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.open(colonyId, new MineShaft(MOUTH, Side.EAST, Side.WEST));
        for (int level = 0; level < 3; level++) {
            mine.arms().forEach(MineArm::finish);
            assertEquals(Mine.LevelAdvance.DEEPENED, mine.advanceIfEveryArmIsDone());
        }

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().getFirst();

        assertEquals(3, back.graph().previousStages().size());
        assertEquals(List.copyOf(mine.graph().previousStages()), List.copyOf(back.graph().previousStages()));
        assertEquals(mine.graph().stairFloors(), back.graph().stairFloors());
        assertFalse(back.graph().previousStages().iterator().next().landings());
        assertTrue(back.graph().stairTo(back.entry()).orElseThrow().landings());
    }

    /**
     * O arco erguido continua erguido depois do disco — 2026-09-11.
     *
     * <p>É o campo que distingue <i>"o jogador derrubou"</i> de <i>"ainda
     * não construí"</i>, e ele só serve se atravessar o save: um
     * sinalizador que zera no reinício faria o arco voltar no dia
     * seguinte, que é metade do defeito que o autor relatou.
     */
    @Test
    void theRaisedArchSurvivesTheRoundTrip() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));

        mine.archIsUp();

        List<Mine> read = roundTrip(savedWith(colonyAt(colonyId), mine)).mines();

        assertEquals(1, read.size());
        assertTrue(read.get(0).archRaised(), "a mina esqueceu que o arco dela já subiu");
    }

    /**
     * Mina que nunca ergueu arco volta do disco sem ele — 2026-09-11.
     *
     * <p>O outro lado, e é o que mantém o conserto que a chamada repetida
     * de {@code furnishAndLight} existe para fazer: save anterior ao arco
     * não tem a chave, {@code getBoolean} devolve falso, e a boca ganha o
     * dela na primeira passagem em vez de ficar sem para sempre.
     */
    @Test
    void aMineThatNeverRaisedAnArchComesBackWithout() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));

        List<Mine> read = roundTrip(savedWith(colonyAt(colonyId), mine)).mines();

        assertEquals(1, read.size());
        assertFalse(
                read.get(0).archRaised(),
                "mina sem arco voltou dizendo que já tinha um, e nunca ganhará o dela");
    }

    /**
     * O rumo da galeria continua no disco.
     *
     * <p>Chamava-se <i>a galeria virada continua virada</i>, e o motivo
     * era este: sem gravar o lado, a mina reabria apontada para a lava
     * que já a tinha feito virar, e o mineiro batia oito vezes na mesma
     * barreira para virar de novo.
     *
     * <p><b>Desde 2026-09-04 o rumo gravado é o do primeiro ramal</b>, e
     * os outros três saem dele girando — não há mais uma curva a
     * preservar, há quatro rumos a reconstruir. A propriedade que
     * importa é a mesma: o que o disco devolve aponta para onde a mina
     * apontava.
     */
    @Test
    void theTurnedGalleryComesBackTurned() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));

        Side straight = mine.shaft().gallery();

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().get(0);

        assertEquals(straight, back.shaft().gallery());

        // E os quatro ramais renascem apontando para os quatro lados.
        for (int index = 0; index < Mine.ARMS; index++) {
            assertEquals(
                    mine.arm(index).shaft().gallery(),
                    back.arm(index).shaft().gallery(),
                    "o ramal " + index + " reabriu para outro lado");
        }
    }

    /**
     * A sessão seguinte cava adiante, e não de novo.
     *
     * <p>A propriedade que motivou tudo, afirmada onde ela se prova: a
     * posição que sai depois de reabrir é a que vem <b>depois</b> da
     * última olhada ontem.
     */
    @Test
    void theMinerPicksUpWhereTheSessionEnded() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.open(colonyId, MineShaft.from(MOUTH, Side.EAST));

        ColonyPos last = null;

        for (int i = 0; i < 60; i++) {
            last = mine.arm(0).nextPosition();
        }

        Mine back = roundTrip(savedWith(colonyAt(colonyId), mine)).mines().get(0);

        assertEquals(60, back.arm(0).cut());
        assertEquals(mine.shaft().positionAt(59), last);
        assertEquals(mine.shaft().positionAt(60), back.arm(0).nextPosition());
    }

    /** Mina de colônia que não voltou é escada de dono nenhum. */
    @Test
    void aMineOfAnUnknownColonyIsDropped() {
        Mine orphan = Mine.open(UUID.randomUUID(), MineShaft.from(MOUTH, Side.EAST));

        ColonySavedData data = empty();

        data.sync(List.of(), List.of(), List.of(), List.of(), List.of(orphan));

        assertTrue(roundTrip(data).mines().isEmpty());
    }

    /**
     * Save de antes desta versão abre sem mina, e ninguém quebra.
     *
     * <p>A colônia volta sem escada e o mineiro abre uma na sessão
     * seguinte — que é exatamente o que esta versão fazia toda vez.
     */
    @Test
    void anOlderSaveSimplyHasNoMine() {
        UUID colonyId = UUID.randomUUID();

        ColonySavedData data = empty();

        data.sync(List.of(colonyAt(colonyId)), List.of());

        NbtCompound nbt = data.writeNbt(new NbtCompound(), null);

        nbt.remove("mines");

        assertTrue(ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().isEmpty());
    }

    /**
     * Mina de antes da escada de três volta do começo — 2026-08-27.
     *
     * <p>A fronteira é um índice na ordem de cavar, e a ordem mudou: o
     * degrau passou de dois blocos para três, e o primeiro lance de vinte
     * posições para trinta. Um {@code cut} escrito na ordem antiga aponta
     * para outro lugar na nova, e a mina retomaria no meio — deixando
     * atrás dela exatamente os blocos de cabeça que este ciclo existe
     * para abrir.
     *
     * <p>Voltar do começo é barato e conserta: já aberto é pulado de
     * graça, 64 por passagem, e o que passa a ser cavado é só o que
     * faltava. A boca e os dois lados ficam — eles não dependem da ordem.
     */
    @Test
    void aMineFromBeforeTheTallerStairStartsOver() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.restore(colonyId, MineShaft.from(MOUTH, Side.EAST), 437);

        NbtCompound nbt = savedWith(colonyAt(colonyId), mine)
                .writeNbt(new NbtCompound(), null);

        nbt.getList("mines", NbtElement.COMPOUND_TYPE).getCompound(0).remove("shape");

        Mine back = ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().get(0);

        assertEquals(0, back.arm(0).cut());
        assertEquals(MOUTH, back.entry());
        assertEquals(mine.shaft().gallery(), back.shaft().gallery());
    }

    /**
     * A forma 8 era a dos salões de 10, e a 0.3.96 os fez de 17 sem subir a versão: o cursor de uma mina gravada
     * na forma 8 aponta para outra posição física. Na forma atual, ela recomeça do primeiro degrau.
     */
    @Test
    void aMineFromShapeEightStartsOver() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.restore(colonyId, MineShaft.from(MOUTH, Side.EAST), 437);

        NbtCompound nbt = savedWith(colonyAt(colonyId), mine)
                .writeNbt(new NbtCompound(), null);

        nbt.getList("mines", NbtElement.COMPOUND_TYPE).getCompound(0).putInt("shape", 8);

        Mine back = ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().get(0);

        assertEquals(0, back.arm(0).cut(), "o cursor da forma 8 devia voltar ao primeiro degrau");
        assertEquals(MOUTH, back.entry());
    }

    @Test
    void aMineFromShapeFiveRestartsItsCursorAndKeepsItsMouthAndArch() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.restore(colonyId, MineShaft.from(MOUTH, Side.EAST), 437);
        mine.archIsUp();

        NbtCompound nbt = savedWith(colonyAt(colonyId), mine)
                .writeNbt(new NbtCompound(), null);
        nbt.getList("mines", NbtElement.COMPOUND_TYPE)
                .getCompound(0)
                .putInt("shape", 5);

        Mine back = ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().get(0);

        assertEquals(MOUTH, back.entry(), "a migração moveu a boca da mina");
        assertEquals(Side.EAST, back.shaft().descent(), "a orientação salva foi descartada");
        assertEquals(0, back.arm(0).cut(), "o cursor v5 foi usado numa ordem geométrica nova");
        assertTrue(back.archRaised(), "a migração esqueceu o arco já construído");
    }

    @Test
    void aMineFromShapeSixRestartsEveryCursorAndKeepsItsRouteAndArch() {
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.restore(
                colonyId,
                MineShaft.from(MOUTH, Side.EAST).rerouted(),
                new int[] {17, 29, 41, 53});
        mine.archIsUp();

        NbtCompound nbt = savedWith(colonyAt(colonyId), mine)
                .writeNbt(new NbtCompound(), null);
        nbt.getList("mines", NbtElement.COMPOUND_TYPE)
                .getCompound(0)
                .putInt("shape", 6);

        Mine back = ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().get(0);

        assertEquals(MOUTH, back.entry());
        assertEquals(mine.shaft().descent(), back.shaft().descent());
        assertEquals(mine.shaft().gallery(), back.shaft().gallery());
        assertEquals(0, back.arm(0).cut());
        assertEquals(0, back.arm(1).cut());
        assertEquals(0, back.arm(2).cut());
        assertEquals(0, back.arm(3).cut());
        assertTrue(back.archRaised());
    }

    /** A mina desta versão retoma onde parou, e não do começo. */
    @Test
    void aMineOfThisShapeKeepsItsFrontier() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.restore(colonyId, MineShaft.from(MOUTH, Side.EAST), 437);

        assertEquals(
                437,
                roundTrip(savedWith(colonyAt(colonyId), mine)).mines().get(0).arm(0).cut());
    }

    /**
     * Entrada estragada é descartada inteira, e não meio lida.
     *
     * <p>Um lado que não existe viraria mina apontada para lugar nenhum,
     * e uma fronteira negativa mandaria o mineiro cavar antes do primeiro
     * degrau. A fronteira do sistema recusa as duas.
     */
    @Test
    void aCorruptEntryIsRefused() {
        UUID colonyId = UUID.randomUUID();

        Mine mine = Mine.restore(colonyId, MineShaft.from(MOUTH, Side.EAST), 12);

        NbtCompound nbt = savedWith(colonyAt(colonyId), mine)
                .writeNbt(new NbtCompound(), null);

        NbtList mines = nbt.getList("mines", NbtElement.COMPOUND_TYPE);

        mines.getCompound(0).putString("gallery", "UPWARDS");

        assertTrue(ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().isEmpty());

        mines.getCompound(0).putString("gallery", Side.WEST.name());
        mines.getCompound(0).putInt("cut", -3);

        assertTrue(ColonySavedData.TYPE.deserializer().apply(nbt, null).mines().isEmpty());
    }
}
