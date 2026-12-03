package com.villagecolony.gametest;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.work.DetourWalker;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * O desvio que cava e põe bloco, andando de verdade no mundo — ADR-025, fase 2.
 *
 * <p>O aldeão vai de passo em passo por teleporte, sem IA: a arena da bateria
 * não garante o cérebro andando (a mesma ressalva do
 * {@code StrandedEscapeGameTest}). O que se mede é o que o desvio faz no mundo —
 * o que abre, o que põe, de onde tira o pedregulho e quando se recusa.
 */
public class DetourWalkerGameTest implements FabricGameTest {

    private static void stoneBox(TestContext context) {
        for (int x = 0; x <= 10; x++) {
            for (int y = 1; y <= 6; y++) {
                for (int z = 0; z <= 4; z++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.STONE.getDefaultState());
                }
            }
        }
    }

    private static VillagerEntity minerAt(TestContext context, BlockPos feet) {
        context.setBlockState(feet, Blocks.AIR.getDefaultState());
        context.setBlockState(feet.up(), Blocks.AIR.getDefaultState());

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, feet);
        villager.setAiDisabled(true);
        villager.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));

        return villager;
    }

    /** Leva o aldeão para onde o desvio o mandou andar, e devolve o estado do tique. */
    private static DetourWalker.Status step(
            TestContext context, VillagerEntity villager, DetourWalker walker, ColonyPos chest) {

        DetourWalker.Status status = walker.tick(context.getWorld(), villager, chest);

        Optional<BlockPos> walkTo = WorkTargets.of(villager.getUuid());

        // Um passo por vez, como o desvio anda: só o vizinho. Longe do destino
        // (caiu, foi empurrado), o teleporte esconderia justamente a falha.
        if (walkTo.isPresent() && !walkTo.get().equals(villager.getBlockPos())
                && walkTo.get().isWithinDistance(villager.getBlockPos(), 1.8)) {
            villager.refreshPositionAndAngles(
                    walkTo.get().getX() + 0.5, walkTo.get().getY(), walkTo.get().getZ() + 0.5, 0, 0);
        }

        return status;
    }

    private static void runToTheEnd(
            TestContext context, VillagerEntity villager, DetourWalker walker, ColonyPos chest,
            java.util.function.Consumer<DetourWalker.Status> check) {

        DetourWalker.Status[] last = {DetourWalker.Status.WALKING};

        context.runAtEveryTick(() -> {
            if (last[0] == DetourWalker.Status.WALKING) {
                last[0] = step(context, villager, walker, chest);

                if (last[0] != DetourWalker.Status.WALKING) {
                    WorkTargets.clear(villager.getUuid());
                    check.accept(last[0]);
                    context.complete();
                }
            }
        });
    }

    /** Emparedado a cinco blocos da pedra: ele abre o túnel até ter a pedra ao alcance. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 400)
    public void aWalledInMinerDigsUntilTheStoneIsInReach(TestContext context) {
        stoneBox(context);

        VillagerEntity villager = minerAt(context, new BlockPos(2, 2, 2));
        BlockPos stone = context.getAbsolutePos(new BlockPos(7, 3, 2));
        Predicate<BlockPos> inReach = feet -> !feet.equals(stone)
                && feet.getSquaredDistance(stone.getX(), stone.getY() + 0.5, stone.getZ()) <= 16;

        DetourWalker walker = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                villager.getBlockPos(), stone, inReach, Set.of(stone), false).orElseThrow();

        runToTheEnd(context, villager, walker, null, status -> {
            context.assertTrue(status == DetourWalker.Status.DONE, "o desvio parou: " + walker.why());
            context.assertTrue(walker.dug() > 0, "não cavou nada");
            context.assertTrue(inReach.test(villager.getBlockPos()),
                    "terminou fora do alcance da pedra: " + villager.getBlockPos().toShortString());
            context.assertTrue(context.getWorld().getBlockState(stone).isOf(Blocks.STONE),
                    "o desvio quebrou a pedra que era trabalho da picareta");
        });
    }

    /** Um vão de dois no corredor: a ponte sai do pedregulho do baú dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 400)
    public void aGapIsBridgedWithCobblestoneFromTheChest(TestContext context) {
        ColonyPos chest = corridorWithAGap(context);
        ((ChestBlockEntity) context.getWorld().getBlockEntity(MinecraftTypeAdapter.toBlockPos(chest)))
                .setStack(0, new ItemStack(Items.COBBLESTONE, 5));

        VillagerEntity villager = minerAt(context, new BlockPos(1, 3, 2));
        BlockPos end = context.getAbsolutePos(new BlockPos(7, 3, 2));

        DetourWalker walker = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                villager.getBlockPos(), end, end::equals, Set.of(), false).orElseThrow();

        runToTheEnd(context, villager, walker, chest, status -> {
            context.assertTrue(status == DetourWalker.Status.DONE, "o desvio parou: " + walker.why());
            context.assertTrue(walker.placed() == 2, "pôs " + walker.placed() + " blocos, o vão tinha 2;"
                    + " caminho " + walker.path() + "; terminou em " + villager.getBlockPos().toShortString());
            context.expectBlock(Blocks.COBBLESTONE, new BlockPos(4, 2, 2));
            context.expectBlock(Blocks.COBBLESTONE, new BlockPos(5, 2, 2));

            ChestBlockEntity box = (ChestBlockEntity) context.getWorld()
                    .getBlockEntity(MinecraftTypeAdapter.toBlockPos(chest));
            context.assertTrue(box.getStack(0).getCount() == 3,
                    "o baú devia ter dado dois pedregulhos: sobrou " + box.getStack(0).getCount());
        });
    }

    /**
     * Sem pedregulho no baú a pedra é criada, e a ponte sai — A-5, decisão do
     * autor de 2026-10-02: "ele sempre pode criar pedra para ajudar a se
     * locomover". Até então o desvio parava com "no cobblestone in its chest".
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 400)
    public void withoutCobblestoneTheStoneIsCreatedAndTheBridgeIsBuilt(TestContext context) {
        ColonyPos chest = corridorWithAGap(context);

        VillagerEntity villager = minerAt(context, new BlockPos(1, 3, 2));
        BlockPos end = context.getAbsolutePos(new BlockPos(7, 3, 2));

        DetourWalker walker = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                villager.getBlockPos(), end, end::equals, Set.of(), false).orElseThrow();

        runToTheEnd(context, villager, walker, chest, status -> {
            context.assertTrue(status == DetourWalker.Status.DONE, "não atravessou: " + walker.why() + "; caminho "
                    + walker.path() + "; terminou em " + villager.getBlockPos().toShortString());
            context.expectBlock(Blocks.COBBLESTONE, new BlockPos(4, 2, 2));
        });
    }

    /**
     * Água que chega depois do plano: o passo é perguntado de novo, a pedra
     * encostada nela fica, e o desvio para em vez de abrir a nascente.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 400)
    public void waterThatArrivesAfterThePlanStopsTheDetour(TestContext context) {
        stoneBox(context);

        VillagerEntity villager = minerAt(context, new BlockPos(2, 2, 2));
        BlockPos end = context.getAbsolutePos(new BlockPos(5, 2, 2));

        DetourWalker walker = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                villager.getBlockPos(), end, end::equals, Set.of(), false).orElseThrow();

        // O plano foi feito em rocha seca; agora há água encostada no primeiro passo.
        context.setBlockState(new BlockPos(3, 4, 2), Blocks.WATER.getDefaultState());

        runToTheEnd(context, villager, walker, null, status -> {
            context.assertTrue(status == DetourWalker.Status.FAILED, "seguiu cavando junto da água");
            context.expectBlock(Blocks.STONE, new BlockPos(3, 3, 2));
        });
    }

    /**
     * Ele mesmo na beira do bloco onde vai o degrau — sessão de 2026-09-26:
     * "something stood in -412, 39, 3570 for 100 ticks" com o mineiro em
     * -411, 39, 3570. O corpo dele (0,6 de largura) invadia a célula do degrau
     * e o bloco nunca podia ser posto.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 300)
    public void itsOwnBodyDoesNotBlockTheStepItPlaces(TestContext context) {
        for (int x = 0; x <= 4; x++) {
            for (int y = 2; y <= 7; y++) {
                for (int z = 1; z <= 3; z++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.BEDROCK.getDefaultState());
                }
            }
        }

        // Ele em (1,3,2); o degrau vai em (2,3,2) e ele sobe para (2,4,2).
        for (BlockPos open : new BlockPos[] {new BlockPos(1, 3, 2), new BlockPos(1, 4, 2), new BlockPos(1, 5, 2),
                new BlockPos(2, 3, 2), new BlockPos(2, 4, 2), new BlockPos(2, 5, 2)}) {
            context.setBlockState(open, Blocks.AIR.getDefaultState());
        }

        BlockPos chestAt = new BlockPos(1, 2, 5);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        ((ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(chestAt)))
                .setStack(0, new ItemStack(Items.COBBLESTONE, 3));

        VillagerEntity villager = minerAt(context, new BlockPos(1, 3, 2));
        BlockPos feet = context.getAbsolutePos(new BlockPos(1, 3, 2));
        villager.refreshPositionAndAngles(feet.getX() + 0.95, feet.getY(), feet.getZ() + 0.5, 0, 0);

        BlockPos up = context.getAbsolutePos(new BlockPos(2, 4, 2));

        DetourWalker walker = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                feet, up, up::equals, Set.of(), false).orElseThrow();

        runToTheEnd(context, villager, walker, chest, status -> {
            context.assertTrue(status == DetourWalker.Status.DONE, "o desvio parou: " + walker.why());
            context.assertTrue(walker.placed() == 1, "pôs " + walker.placed() + " blocos, era 1");
        });
    }

    /**
     * Ele sai do caminho — caiu, foi empurrado — e o desvio replaneja de onde
     * ele está, em vez de esperar 100 tiques pelo passo que ficou para trás.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 300)
    public void aMinerKnockedOffThePathIsReplannedFromWhereHeIs(TestContext context) {
        // Chão de grama: um piso artificial suspenso a céu aberto é telhado, e o desvio não termina nele (Regra 395).
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
            }
        }

        VillagerEntity villager = minerAt(context, new BlockPos(1, 2, 1));
        BlockPos end = context.getAbsolutePos(new BlockPos(6, 2, 1));

        Optional<DetourWalker> planned = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                villager.getBlockPos(), end, end::equals, Set.of(), false);

        // A estrutura do GameTest tem 8 blocos: a borda (x = 8) é sólida.
        context.assertTrue(planned.isPresent(), "o cenário não tem caminho");

        DetourWalker walker = planned.get();

        // Antes do primeiro passo, ele vai parar quatro blocos ao lado do caminho.
        BlockPos pushed = context.getAbsolutePos(new BlockPos(1, 2, 5));
        villager.refreshPositionAndAngles(pushed.getX() + 0.5, pushed.getY(), pushed.getZ() + 0.5, 0, 0);

        runToTheEnd(context, villager, walker, null, status -> {
            context.assertTrue(status == DetourWalker.Status.DONE,
                    "o desvio não replanejou de onde ele estava: " + walker.why());
            context.assertTrue(villager.getBlockPos().equals(end),
                    "terminou em " + villager.getBlockPos().toShortString());
        });
    }

    /**
     * A rota já estava na superfície quando ele cai dois blocos em um poço.
     * O replanejamento não espera o passo antigo: põe dois degraus com o
     * pedregulho do baú e devolve o mineiro à rota de cima.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_walker", tickLimit = 400)
    public void aMinerWhoFallsTwoBlocksBuildsStepsBackToTheSurface(TestContext context) {
        for (int x = 0; x <= 6; x++) {
            for (int y = 2; y <= 7; y++) {
                for (int z = 1; z <= 3; z++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.BEDROCK.getDefaultState());
                }
            }
        }

        // Corredor de superfície em y = 5 e poço fechado dois blocos abaixo.
        for (int x = 1; x <= 5; x++) {
            context.setBlockState(new BlockPos(x, 5, 2), Blocks.AIR.getDefaultState());
            context.setBlockState(new BlockPos(x, 6, 2), Blocks.AIR.getDefaultState());
        }

        for (BlockPos open : new BlockPos[] {
                new BlockPos(1, 3, 2), new BlockPos(1, 4, 2),
                new BlockPos(2, 3, 2), new BlockPos(2, 4, 2), new BlockPos(2, 5, 2),
                new BlockPos(3, 4, 2), new BlockPos(3, 5, 2), new BlockPos(3, 6, 2)}) {
            context.setBlockState(open, Blocks.AIR.getDefaultState());
        }

        // Impede o atalho baixo: atravessa-se uma tocha, mas ela não vira piso.
        context.setBlockState(new BlockPos(3, 3, 2), Blocks.TORCH.getDefaultState());

        BlockPos chestAt = new BlockPos(1, 2, 5);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        ((ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(chestAt)))
                .setStack(0, new ItemStack(Items.COBBLESTONE, 3));

        VillagerEntity villager = minerAt(context, new BlockPos(1, 5, 2));
        BlockPos surfaceEnd = context.getAbsolutePos(new BlockPos(5, 5, 2));
        DetourWalker walker = DetourWalker.plan(context.getWorld(), villager.getUuid(),
                villager.getBlockPos(), surfaceEnd, surfaceEnd::equals, Set.of(), false).orElseThrow();

        BlockPos fallen = context.getAbsolutePos(new BlockPos(1, 3, 2));
        villager.refreshPositionAndAngles(fallen.getX() + 0.5, fallen.getY(), fallen.getZ() + 0.5, 0, 0);

        runToTheEnd(context, villager, walker, chest, status -> {
            context.assertTrue(status == DetourWalker.Status.DONE,
                    "o mineiro não voltou do poço: " + walker.why());
            context.assertTrue(walker.placed() == 2,
                    "pôs " + walker.placed() + " blocos, a subida de dois exige 2");
            context.expectBlock(Blocks.COBBLESTONE, new BlockPos(2, 3, 2));
            context.expectBlock(Blocks.COBBLESTONE, new BlockPos(3, 4, 2));
            context.assertTrue(villager.getBlockPos().equals(surfaceEnd),
                    "terminou fora da superfície: " + villager.getBlockPos().toShortString());

            ChestBlockEntity box = (ChestBlockEntity) context.getWorld()
                    .getBlockEntity(MinecraftTypeAdapter.toBlockPos(chest));
            context.assertTrue(box.getStack(0).getCount() == 1,
                    "o baú deveria ter fornecido dois pedregulhos: sobrou " + box.getStack(0).getCount());
        });
    }

    /**
     * Corredor em x 1..7 a y = 3, tudo em bedrock: chão, paredes e teto. Em x 4
     * e 5 o chão some num poço de dois blocos — fundo demais para descer e
     * subir de novo, e a bedrock não deixa cavar em volta. O baú fica fora.
     *
     * <p>A primeira versão tinha chão de pedra e poço raso, e o planejador
     * achou o caminho mais barato que ela não previa: desceu no poço e andou
     * pelo chão do mundo, logo abaixo da arena.
     */
    private static ColonyPos corridorWithAGap(TestContext context) {
        for (int x = 0; x <= 8; x++) {
            for (int y = 0; y <= 5; y++) {
                for (int z = 1; z <= 3; z++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.BEDROCK.getDefaultState());
                }
            }
        }

        for (int x = 1; x <= 7; x++) {
            context.setBlockState(new BlockPos(x, 3, 2), Blocks.AIR.getDefaultState());
            context.setBlockState(new BlockPos(x, 4, 2), Blocks.AIR.getDefaultState());
        }

        for (int x = 4; x <= 5; x++) {
            context.setBlockState(new BlockPos(x, 2, 2), Blocks.AIR.getDefaultState());
            context.setBlockState(new BlockPos(x, 1, 2), Blocks.AIR.getDefaultState());
        }

        BlockPos chest = new BlockPos(1, 2, 5);
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());

        return MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest));
    }
}
