package com.villagecolony.fabric.work;

import com.villagecolony.fabric.overlay.OverlaySnapshotPayload;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.List;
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
}
