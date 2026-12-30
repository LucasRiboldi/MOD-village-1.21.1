package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.storage.service.StorageRegistry;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestScanner;
import com.villagecolony.fabric.integration.PlayerChests;
import com.villagecolony.fabric.integration.VillageChests;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** O baú que o jogador pôs é dele até ele marcar com a placa (Regra 809, DEC-106). */
public class PlayerChestsGameTest implements FabricGameTest {

    private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
    private static final BlockPos CHEST = FLOOR.up();

    private static Colony villageAround(BlockPos at) {
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(at));
        colony.restoreBounds(new VillageBounds(at.getX() - 6, at.getY() - 4, at.getZ() - 6,
                at.getX() + 6, at.getY() + 4, at.getZ() + 6));
        VillageColonyMod.COLONIES.register(colony);
        return colony;
    }

    /** A mão do jogador: o clique passa pelo evento do jogo, e o bloco aparece no mesmo tique. */
    private static void placeByHand(TestContext context, BlockPos at, net.minecraft.block.Block block) {
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        BlockPos floor = context.getAbsolutePos(at.down());
        UseBlockCallback.EVENT.invoker().interact(player, context.getWorld(), Hand.MAIN_HAND,
                new BlockHitResult(floor.toCenterPos(), Direction.UP, floor, false));
        context.setBlockState(at, block);
    }

    private static void sign(TestContext context, BlockPos at, String word) {
        context.setBlockState(at, Blocks.OAK_SIGN);
        SignBlockEntity sign = context.getBlockEntity(at);
        sign.setText(new SignText().withMessage(1, Text.literal(word)), true);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "player_chests_hand", tickLimit = 40)
    public void theChestPlacedByHandStaysOutUntilTheSignSaysSo(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos barrel = CHEST.add(3, 0, 0);
        context.setBlockState(FLOOR, Blocks.STONE);
        context.setBlockState(barrel.down(), Blocks.STONE);
        Colony colony = villageAround(context.getAbsolutePos(CHEST));
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        ColonyPos at = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        placeByHand(context, CHEST, Blocks.CHEST);
        placeByHand(context, barrel, Blocks.BARREL);

        context.runAtTick(3, () -> {
            try {
                context.assertFalse(VillageChests.around(world, colony, List.of()).contains(at),
                        "Regra 809: a vila usa o baú que o jogador pôs");
                context.assertTrue(PlayerChests.isPlayers(world, context.getAbsolutePos(barrel)),
                        "Regra 809: o barril do jogador não foi reconhecido");

                sign(context, CHEST.add(0, 0, 1), "privado");
                context.assertFalse(VillageChests.around(world, colony, List.of()).contains(at),
                        "Regra 809: placa com outra palavra entregou o baú do jogador");

                sign(context, CHEST.add(0, 0, 1), "Baú da VILA");
                context.assertTrue(VillageChests.around(world, colony, List.of()).contains(at),
                        "Regra 809: a placa com a palavra vila não liberou o baú");

                context.setBlockState(CHEST.add(0, 0, 1), Blocks.AIR);
                context.setBlockState(CHEST, Blocks.AIR);
                context.setBlockState(CHEST, Blocks.CHEST);
                context.assertTrue(VillageChests.around(world, colony, List.of()).contains(at),
                        "o baú que a vila pôs depois, no mesmo lugar, continuou sendo do jogador");
            } finally {
                owned.cleanUp();
                PlayerChests.clearAll();
            }
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "player_chests_adoption", tickLimit = 20)
    public void noWorkerTakesTheChestThatIsThePlayers(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos bed = context.getAbsolutePos(new BlockPos(1, 2, 1));
        BlockPos chest = context.getAbsolutePos(new BlockPos(1, 2, 3));
        StorageRegistry storages = new StorageRegistry();

        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        context.assertTrue(ChestScanner.freeChestBeside(world, bed, storages, Optional.empty()).isPresent(),
                "o cenário não tem baú livre ao lado da cama");

        try {
            PlayerChests.placed(world, chest, Blocks.AIR.getDefaultState(), world.getBlockState(chest));
            context.assertTrue(ChestScanner.freeChestBeside(world, bed, storages, Optional.empty()).isEmpty(),
                    "Regra 809: um trabalhador ficaria com o baú do jogador");

            PlayerChests.clearAll();
            ChestBlockEntity named = (ChestBlockEntity) world.getBlockEntity(chest);
            ItemStack label = new ItemStack(Items.CHEST);
            label.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Meu"));
            named.readComponents(label);
            context.assertTrue(ChestScanner.freeChestBeside(world, bed, storages, Optional.empty()).isEmpty(),
                    "Regra 809: o nome na bigorna não protegeu o baú na adoção");
        } finally {
            PlayerChests.clearAll();
            world.setBlockState(chest, Blocks.AIR.getDefaultState());
        }
        context.complete();
    }
}
