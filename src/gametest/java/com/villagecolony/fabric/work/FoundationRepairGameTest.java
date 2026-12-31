package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.service.ConstructionService;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/** A casa colocada pela fundacao nao vira canteiro profissional. */
public class FoundationRepairGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aPlacedFoundationDoesNotStartARepairProject(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);

        try {
            VillageColonyMod.BUILDINGS.register(foundation(context, colony, origin));

            context.assertTrue(
                    BuildingRepairPlanner.open(context.getWorld(), colony).isEmpty(),
                    "a BigHouseMOD colocada pela fundacao abriu um canteiro de reparo");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).isEmpty(),
                    "a BigHouseMOD virou obra profissional");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aSavedRepairOfThePlacedFoundationIsDropped(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        BlueprintBlock standing = PlanPlacement.blueprintOf(
                context.getWorld(), colony.id(), StructureBlueprintReader.BIG_HOUSE_MOD, origin)
                .orElseThrow(() -> new AssertionError("planta da BigHouseMOD ausente"))
                .blocks().stream()
                .filter(block -> MinecraftTypeAdapter.toBlock(block.block()).isPresent())
                .findFirst()
                .orElseThrow(() -> new AssertionError("planta sem blocos do Minecraft"));
        BlockPos standingAt = new BlockPos(
                origin.x() + standing.offset().x(),
                origin.y() + standing.offset().y(),
                origin.z() + standing.offset().z());
        BlockState before = context.getWorld().getBlockState(standingAt);
        Block expected = MinecraftTypeAdapter.toBlock(standing.block()).orElseThrow();

        try {
            context.getWorld().setBlockState(standingAt, expected.getDefaultState());
            VillageColonyMod.BUILDINGS.register(foundation(context, colony, origin));
            VillageColonyMod.CONSTRUCTIONS.registerPending(new ConstructionService.Pending(
                    UUID.randomUUID(), colony.id(), StructureBlueprintReader.BIG_HOUSE_MOD,
                    origin, ConstructionState.BUILDING));

            ConstructionPlanner.plan(context.getWorld(), colony);

            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.pendingOf(colony.id()).isEmpty(),
                    "o reparo antigo da BigHouseMOD continuou pendente");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).isEmpty(),
                    "o reparo antigo da BigHouseMOD voltou sobre a casa existente");
            context.assertTrue(context.getWorld().getBlockState(standingAt).isOf(expected),
                    "a retomada alterou a casa fundacional");
        } finally {
            context.getWorld().setBlockState(standingAt, before);
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    /**
     * O templo que a colônia acabou de largar não volta pelo reparo —
     * 2026-09-25, decisão do autor depois do playtest.
     *
     * <p>O reparo roda antes do rodízio e reabria a obra abandonada no mesmo
     * segundo: "gives up on plains_temple_4" e "starts repair sweep for
     * plains_temple_4" na mesma origem. Com o templo como última obra
     * tentada, a vez é da casa, e ele espera.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void anAbandonedTempleWaitsForItsTurn(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        ResourceId temple = ResourceId.vanilla("village/plains/houses/plains_temple_4");
        ColonyPos size = StructureBlueprintReader.read(context.getWorld(), temple)
                .orElseThrow(() -> new AssertionError("planta do templo ausente"))
                .size();

        try {
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), temple, origin, new ColonyPos(
                            origin.x() + size.x() - 1,
                            origin.y() + size.y() - 1,
                            origin.z() + size.z() - 1), false));

            context.assertTrue(BuildingRepairPlanner.open(context.getWorld(), colony).isEmpty(),
                    "o templo abandonado voltou pelo reparo na vez da casa");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    /**
     * A obra abandonada que o save trouxe aberta também espera a vez dela —
     * 2026-09-25. O save do autor carregava o templo de z=211, reaberto pelo
     * reparo antigo antes da regra: sem isto a sessão seguinte seguiria
     * levantando o mesmo templo na vez da casa.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aSavedAbandonedTempleWaitsForItsTurnOnLoad(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        ResourceId temple = ResourceId.vanilla("village/plains/houses/plains_temple_4");
        ColonyPos size = StructureBlueprintReader.read(context.getWorld(), temple)
                .orElseThrow(() -> new AssertionError("planta do templo ausente"))
                .size();

        // Um bloco do templo de pé, como no save do autor (cerca de cem):
        // obra salva com zero blocos sobre caixa construída é descartada por
        // outra regra, e o teste passaria sem medir esta.
        BlueprintBlock standing = PlanPlacement.blueprintOf(
                context.getWorld(), colony.id(), temple, origin)
                .orElseThrow(() -> new AssertionError("planta do templo ausente"))
                .blocks().stream()
                .filter(block -> MinecraftTypeAdapter.toBlock(block.block()).isPresent())
                .findFirst()
                .orElseThrow(() -> new AssertionError("planta sem blocos do Minecraft"));
        BlockPos standingAt = new BlockPos(
                origin.x() + standing.offset().x(),
                origin.y() + standing.offset().y(),
                origin.z() + standing.offset().z());
        BlockState before = context.getWorld().getBlockState(standingAt);

        try {
            context.getWorld().setBlockState(standingAt,
                    MinecraftTypeAdapter.toBlock(standing.block()).orElseThrow().getDefaultState());
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), temple, origin, new ColonyPos(
                            origin.x() + size.x() - 1,
                            origin.y() + size.y() - 1,
                            origin.z() + size.z() - 1), false));
            VillageColonyMod.CONSTRUCTIONS.registerPending(new ConstructionService.Pending(
                    UUID.randomUUID(), colony.id(), temple, origin, ConstructionState.BUILDING));

            ConstructionResume.resume(context.getWorld(), colony);

            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.pendingOf(colony.id()).isEmpty(),
                    "a obra salva do templo continuou pendente");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).isEmpty(),
                    "o templo abandonado voltou pela retomada na vez da casa");
        } finally {
            context.getWorld().setBlockState(standingAt, before);
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aCompletedProfessionHouseNeverStartsRepair(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        ColonyPos size = StructureBlueprintReader.read(
                context.getWorld(), StructureBlueprintReader.PLAINS_SMALL_HOUSE)
                .orElseThrow(() -> new AssertionError("planta da casa profissional ausente"))
                .size();

        try {
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), StructureBlueprintReader.PLAINS_SMALL_HOUSE,
                    origin, new ColonyPos(
                            origin.x() + size.x() - 1,
                            origin.y() + size.y() - 1,
                            origin.z() + size.z() - 1), true));

            context.assertTrue(BuildingRepairPlanner.open(context.getWorld(), colony).isEmpty(),
                    "uma casa profissional concluida voltou a abrir obra de reparo");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aSavedRepairOfCompletedProfessionHouseIsDropped(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        ResourceId previousNonHouse = ResourceId.vanilla(
                "village/plains/houses/plains_large_farm_1");
        ResourceId blueprint = StructureBlueprintReader.PLAINS_SMALL_HOUSE;
        ColonyPos size = StructureBlueprintReader.read(
                context.getWorld(), blueprint)
                .orElseThrow(() -> new AssertionError("planta da casa profissional ausente"))
                .size();

        try {
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), blueprint,
                    origin, new ColonyPos(
                            origin.x() + size.x() - 1,
                            origin.y() + size.y() - 1,
                            origin.z() + size.z() - 1), true));
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), previousNonHouse,
                    new ColonyPos(origin.x() + 32, origin.y(), origin.z()),
                    new ColonyPos(origin.x() + 35, origin.y() + 4, origin.z() + 35), true));
            VillageColonyMod.CONSTRUCTIONS.registerPending(new ConstructionService.Pending(
                    UUID.randomUUID(), colony.id(), blueprint,
                    origin, ConstructionState.BUILDING));

            ConstructionResume.resume(context.getWorld(), colony);

            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.pendingOf(colony.id()).isEmpty(),
                    "o reparo salvo de uma casa concluida continuou pendente");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).isEmpty(),
                    "o reparo salvo de uma casa concluida voltou como obra aberta");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    /**
     * O reparo que não assentou nada não volta — 2026-09-22, visto em jogo.
     *
     * <p><b>O laço.</b> O log do autor mostra a mesma casa reabrindo a cada
     * trinta segundos, sempre com a mesma lacuna:
     *
     * <pre>
     * starts repair sweep ... plains_temple_4 — 9 blocks remain
     * finished plains_temple_4 — 0 blocks placed, now colony infrastructure
     * starts repair sweep ... plains_temple_4 — 9 blocks remain
     * </pre>
     *
     * <p>Os nove eram {@code ladder} e {@code wall_torch}, riscados por
     * <i>nothing holds it</i>: {@code BuilderPlacement.placeOne} tem quatro saídas
     * que riscam a peça <b>sem assentar</b>, e o próprio comentário dele diz
     * que "riscado não é assentado". A lista esvazia, a obra é dada por
     * terminada com zero blocos postos, e o reparo compara planta com mundo,
     * reencontra a mesma lacuna e abre tudo de novo — para sempre, gastando a
     * vaga única de obra da colônia. Era por isso que nenhuma construção nova
     * nascia.
     *
     * <p><b>O que esta prova fixa</b> não é "nunca retomar": a obra
     * abandonada ainda pode voltar, mas uma casa concluída não. O que ela
     * proíbe é <b>insistir numa lacuna que
     * não se fecha</b> — uma tentativa que termina sem aumentar o número de
     * blocos de pé não ganha outra.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aRepairThatPlacedNothingIsNotOpenedAgain(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        ResourceId blueprint = StructureBlueprintReader.PLAINS_SMALL_HOUSE;
        ResourceId previousNonHouse = ResourceId.vanilla(
                "village/plains/houses/plains_large_farm_1");
        ColonyPos size = StructureBlueprintReader.read(
                context.getWorld(), blueprint)
                .orElseThrow(() -> new AssertionError("planta da casa profissional ausente"))
                .size();

        try {
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), blueprint,
                    origin, new ColonyPos(
                            origin.x() + size.x() - 1,
                            origin.y() + size.y() - 1,
                            origin.z() + size.z() - 1), false));
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(), colony.id(), previousNonHouse,
                    new ColonyPos(origin.x() + 32, origin.y(), origin.z()),
                    new ColonyPos(origin.x() + 35, origin.y() + 4, origin.z() + 35), true));

            // A base apoiada, para o reparo abrir: sem apoio o lote é solto
            // (ver anAbandonedHouseWithNoBaseFreesItsLot).
            supportBase(context, blueprint, origin);

            Optional<ConstructionProject> first =
                    BuildingRepairPlanner.open(context.getWorld(), colony);

            context.assertTrue(first.isPresent(), "o primeiro reparo não chegou a abrir");

            // Exatamente o que o jogo faz quando a lacuna é escada e tocha de
            // parede: a obra fecha como terminada sem que o mundo mude.
            first.get().moveTo(ConstructionState.COMPLETED);

            // Cada passagem fecha a sua antes da seguinte, como o ciclo da
            // colônia faz. Duas de propósito: a primeira gasta o adiamento de
            // uma rodada que o planejador já tinha, e a segunda é a que o log
            // do jogo mostra reabrindo sem fim.
            BuildingRepairPlanner.open(context.getWorld(), colony)
                    .ifPresent(again -> again.moveTo(ConstructionState.COMPLETED));

            context.assertTrue(
                    BuildingRepairPlanner.open(context.getWorld(), colony).isEmpty(),
                    "o reparo que terminou sem assentar bloco nenhum voltou a abrir");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    /**
     * Casa abandonada sem um bloco de pé, num lote cuja base a trava recusa,
     * solta o lote em vez de virar obra que ninguém pega — playtest de
     * 2026-10-07: a {@code plains_small_house_2} voltou pelo reparo um acima
     * do chão e ficou "AVAILABLE with nobody" até a sessão acabar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void anAbandonedHouseWithNoBaseFreesItsLot(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        Building abandoned = abandonedHouse(context, colony, origin);

        try {
            VillageColonyMod.BUILDINGS.register(abandoned);
            VillageColonyMod.BUILDINGS.register(previousNonHouse(colony, origin));

            context.assertTrue(BuildingRepairPlanner.open(context.getWorld(), colony).isEmpty(),
                    "a casa abandonada sem base virou obra de reparo");
            context.assertTrue(VillageColonyMod.BUILDINGS.ofColony(colony.id()).stream()
                            .noneMatch(building -> building.id().equals(abandoned.id())),
                    "o lote da casa abandonada sem base continuou reservado");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    /** O mesmo na retomada do save: a obra intocada sem base sai e solta o lote. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aSavedUntouchedHouseWithNoBaseIsDroppedAndFreesItsLot(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        Building abandoned = abandonedHouse(context, colony, origin);

        try {
            VillageColonyMod.BUILDINGS.register(abandoned);
            VillageColonyMod.BUILDINGS.register(previousNonHouse(colony, origin));
            VillageColonyMod.CONSTRUCTIONS.registerPending(new ConstructionService.Pending(
                    UUID.randomUUID(), colony.id(), StructureBlueprintReader.PLAINS_SMALL_HOUSE,
                    origin, ConstructionState.BUILDING));

            ConstructionResume.resume(context.getWorld(), colony);

            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.pendingOf(colony.id()).isEmpty(),
                    "a obra salva sem base continuou pendente");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).isEmpty(),
                    "a obra salva sem base voltou aberta");
            context.assertTrue(VillageColonyMod.BUILDINGS.ofColony(colony.id()).stream()
                            .noneMatch(building -> building.id().equals(abandoned.id())),
                    "a retomada largou a obra mas o lote continuou reservado");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    /**
     * A obra do save não entra por cima de uma que já abriu — crash de 07-10 e
     * 08-10: a passagem extra da busca de lote abriu o celeiro antes do ciclo
     * retomar a obra salva, e o registro derrubou o servidor.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "foundation_repair")
    public void aSavedProjectNeverOpensOnTopOfAnOpenOne(TestContext context) {
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(1, 4, 1)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        ConstructionProject open = ConstructionProject.plan(colony.id(),
                PlanPlacement.blueprintOf(context.getWorld(), colony.id(),
                                StructureBlueprintReader.PLAINS_SMALL_HOUSE, origin)
                        .orElseThrow(() -> new AssertionError("planta da casa ausente")),
                origin);

        // A salva com um bloco de pé: sem ele a retomada a largaria antes do
        // registro (sem base), e o teste não mediria nada.
        ColonyPos savedAt = new ColonyPos(origin.x() + 40, origin.y(), origin.z());
        BlueprintBlock piece = PlanPlacement.blueprintOf(
                        context.getWorld(), colony.id(), StructureBlueprintReader.PLAINS_SMALL_HOUSE, savedAt)
                .orElseThrow().blocks().stream()
                .filter(block -> MinecraftTypeAdapter.toBlock(block.block()).isPresent())
                .findFirst().orElseThrow();
        BlockPos pieceAt = new BlockPos(savedAt.x() + piece.offset().x(),
                savedAt.y() + piece.offset().y(), savedAt.z() + piece.offset().z());
        BlockState before = context.getWorld().getBlockState(pieceAt);

        try {
            context.getWorld().setBlockState(pieceAt,
                    MinecraftTypeAdapter.toBlock(piece.block()).orElseThrow().getDefaultState());
            VillageColonyMod.CONSTRUCTIONS.register(open);
            VillageColonyMod.CONSTRUCTIONS.registerPending(new ConstructionService.Pending(
                    UUID.randomUUID(), colony.id(), StructureBlueprintReader.PLAINS_SMALL_HOUSE,
                    savedAt, ConstructionState.BUILDING));

            ConstructionResume.resume(context.getWorld(), colony);

            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.pendingOf(colony.id()).isEmpty(),
                    "a obra salva continuou pendente com outra aberta");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id())
                            .map(project -> project.id().equals(open.id())).orElse(false),
                    "a obra aberta foi trocada pela salva");
        } finally {
            context.getWorld().setBlockState(pieceAt, before);
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        }

        context.complete();
    }

    private static Building abandonedHouse(TestContext context, Colony colony, ColonyPos origin) {
        ColonyPos size = StructureBlueprintReader.read(
                context.getWorld(), StructureBlueprintReader.PLAINS_SMALL_HOUSE)
                .orElseThrow(() -> new AssertionError("planta da casa profissional ausente"))
                .size();

        return new Building(
                UUID.randomUUID(), colony.id(), StructureBlueprintReader.PLAINS_SMALL_HOUSE,
                origin, new ColonyPos(
                        origin.x() + size.x() - 1,
                        origin.y() + size.y() - 1,
                        origin.z() + size.z() - 1), false);
    }

    /** Uma roça pronta longe dali: a última obra tentada não foi casa, então é a vez dela. */
    private static Building previousNonHouse(Colony colony, ColonyPos origin) {
        return new Building(
                UUID.randomUUID(), colony.id(),
                ResourceId.vanilla("village/plains/houses/plains_large_farm_1"),
                new ColonyPos(origin.x() + 32, origin.y(), origin.z()),
                new ColonyPos(origin.x() + 35, origin.y() + 4, origin.z() + 35), true);
    }

    /** Vidro na cota da rua da planta, em toda a pegada: a base apoiada. */
    private static void supportBase(TestContext context, ResourceId id, ColonyPos origin) {
        com.villagecolony.core.construction.model.Blueprint plan = PlanPlacement.blueprintOf(
                context.getWorld(), UUID.randomUUID(), id, origin)
                .orElseThrow(() -> new AssertionError(id + " ausente"));
        int roadY = origin.y() + (plan.hasStreetLayer() ? plan.streetLayer() : 0);

        for (int dx = 0; dx < plan.size().x(); dx++) {
            for (int dz = 0; dz < plan.size().z(); dz++) {
                context.getWorld().setBlockState(
                        new BlockPos(origin.x() + dx, roadY, origin.z() + dz),
                        net.minecraft.block.Blocks.GLASS.getDefaultState());
            }
        }
    }

    private static Building foundation(TestContext context, Colony colony, ColonyPos origin) {
        ColonyPos size = StructureBlueprintReader.read(
                context.getWorld(), StructureBlueprintReader.BIG_HOUSE_MOD)
                .orElseThrow(() -> new AssertionError("planta da BigHouseMOD ausente"))
                .size();

        return new Building(
                UUID.randomUUID(), colony.id(), StructureBlueprintReader.BIG_HOUSE_MOD,
                origin, new ColonyPos(
                        origin.x() + size.x() - 1,
                        origin.y() + size.y() - 1,
                        origin.z() + size.z() - 1), true);
    }
}
