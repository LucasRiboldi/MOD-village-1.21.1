package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.overlay.OverlaySnapshotPayload;
import com.villagecolony.fabric.overlay.OverlaySync;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.VillagerProfession;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Regra 463: o estado e o motivo de cada aldeão chegam ao cliente no retrato da sobreposição. */
public class StateOverlayGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "state_overlay", tickLimit = 20)
    public void theSnapshotCarriesTheStateAndTheReason(TestContext context) {
        UUID id = UUID.randomUUID();

        try {
            ShownState.record(id, "WAIT", "wait:minecraft:oak_planks");
            OverlaySnapshotPayload sent = new OverlaySnapshotPayload(List.of(new OverlaySnapshotPayload.WorkerEntry(
                    id, "CARPENTER", ShownState.stateOf(id), ShownState.reasonOf(id))), List.of());
            RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), context.getWorld().getRegistryManager());

            OverlaySnapshotPayload.CODEC.encode(buffer, sent);
            OverlaySnapshotPayload.WorkerEntry got = OverlaySnapshotPayload.CODEC.decode(buffer).workers().get(0);

            context.assertTrue("WAIT".equals(got.state()) && "wait:minecraft:oak_planks".equals(got.reason()),
                    "Regra 463: o retrato chegou sem o estado ou o motivo: " + got);
            context.assertTrue("OFF".equals(ShownState.stateOf(UUID.randomUUID())),
                    "o aldeão ainda não amostrado não aparece fora do expediente");
            context.assertTrue(com.villagecolony.fabric.command.LegendCommand.legend().getString().contains("encalhado"),
                    "Regra 463: a legenda do /vc não lista o encalhado");
        } finally {
            ShownState.clearAll();
        }

        context.complete();
    }

    /** Regra 537: a roupa do ofício vem deste retrato, e o ofício Vanilla segue vazio (ADR-029). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "state_overlay_clothes", tickLimit = 20)
    public void theSnapshotDressesTheHiredAndUndressesTheDismissed(TestContext context) {
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        UUID id = villager.getUuid();
        Worker worker = VillageColonyMod.WORKERS.register(id, UUID.randomUUID());

        try {
            context.assertTrue(clothesOf(id).isEmpty(), "sem profissão não há roupa de ofício");

            worker.assign(ProfessionType.MINER);
            context.assertTrue(clothesOf(id).filter("MINER"::equals).isPresent(),
                    "Regra 537: o contratado devia chegar ao cliente com o ofício");
            context.assertTrue(villager.getVillagerData().getProfession() == VillagerProfession.NONE,
                    "a roupa não pode dar ofício Vanilla ao trabalhador (ADR-029)");

            worker.unassign();
            context.assertTrue(clothesOf(id).isEmpty(), "o dispensado devia perder a roupa do ofício");
        } finally {
            VillageColonyMod.WORKERS.remove(id);
            villager.discard();
        }

        context.complete();
    }

    private static Optional<String> clothesOf(UUID id) {
        return OverlaySync.snapshot().workers().stream().filter(entry -> entry.id().equals(id))
                .map(OverlaySnapshotPayload.WorkerEntry::profession).findFirst();
    }
}
