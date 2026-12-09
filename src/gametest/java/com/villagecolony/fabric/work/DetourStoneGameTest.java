package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.Arena;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Set;
import java.util.UUID;

/**
 * Regra 395 (G2 🅲 do jogo de 12-02): o desvio não termina num telhado — o mineiro subia por degraus de pedregulho até
 * o telhado de uma construção da vila —, e toda pedra que o desvio cria sem sair do baú vai para o log e o diário.
 */
public class DetourStoneGameTest implements FabricGameTest {

    /** A altura do chão de grama das arenas, longe da laje do mundo de teste. */
    private static final int FLOOR = 41;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_stone_roof")
    public void aDetourNeverEndsOnARoof(TestContext context) {
        ServerWorld world = context.getWorld();
        Arena.clear(context, new BlockPos(-3, FLOOR - 3, -3), new BlockPos(11, FLOOR + 8, 11));

        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                world.setBlockState(context.getAbsolutePos(new BlockPos(x, FLOOR, z)),
                        Blocks.GRASS_BLOCK.getDefaultState());
            }
        }

        // Um telhado de tábua a céu aberto, três blocos acima da grama: o desvio só chega lá pondo degraus.
        for (int z = 3; z <= 5; z++) {
            for (int x = 5; x <= 7; x++) {
                world.setBlockState(context.getAbsolutePos(new BlockPos(x, FLOOR + 3, z)),
                        Blocks.OAK_PLANKS.getDefaultState());
            }
        }

        BlockPos feet = context.getAbsolutePos(new BlockPos(1, FLOOR + 1, 4));
        BlockPos onTheRoof = context.getAbsolutePos(new BlockPos(6, FLOOR + 4, 4));

        context.assertTrue(ReachMap.isRoof(world, onTheRoof), "o cenário não montou um telhado");
        context.assertTrue(DetourWalker.plan(world, UUID.randomUUID(), feet, onTheRoof, onTheRoof::equals, Set.of(),
                false).isEmpty(), "Regra 395: o desvio subiu até o telhado");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "detour_stone_ledger")
    public void aStoneWithoutChestIsCreatedAndLogged(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 2, 2));
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(4, 2, 2));
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ChestBlockEntity chest = (ChestBlockEntity) world.getBlockEntity(chestAt);
        chest.setStack(0, new ItemStack(Items.COBBLESTONE, 1));
        ColonyPos chestPos = MinecraftTypeAdapter.toColonyPos(chestAt);
        String system = "teste_" + UUID.randomUUID().toString().substring(0, 6);

        context.assertFalse(StoneCreated.take(world, chestPos, at, UUID.randomUUID(), system),
                "a pedra que saiu do baú foi dada como criada");
        context.assertTrue(chest.getStack(0).isEmpty(), "o pedregulho não saiu do baú");
        context.assertTrue(StoneCreated.take(world, chestPos, at, UUID.randomUUID(), system),
                "o baú vazio não deu a pedra como criada");
        context.assertTrue(StoneCreated.take(world, null, at, UUID.randomUUID(), system),
                "sem baú, a pedra não foi dada como criada");
        context.assertTrue(StoneCreated.created(system) == 2, "Regra 395: o diário não contou as 2 pedras criadas");
        context.complete();
    }
}
