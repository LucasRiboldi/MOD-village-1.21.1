package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.Worker;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.village.VillagerData;
import net.minecraft.village.VillagerProfession;

import java.util.Optional;

/**
 * Aldeão com profissão do mod não tem profissão do Vanilla — decisão do
 * autor, 2026-09-30 (ADR-029).
 *
 * <p>Os dois sistemas corriam em paralelo: o lenhador da colônia podia ser
 * ferreiro do jogo ao mesmo tempo, andar até a bigorna no expediente e
 * segurar a estação de trabalho de outro aldeão. Agora o ofício é um só.
 *
 * <p>Três portas, e é preciso as três:
 *
 * <ul>
 *   <li>{@link #filter}, chamado pelo mixin em
 *       {@code VillagerEntity.setVillagerData}: quando o Vanilla tenta dar
 *       ofício a um trabalhador da colônia, o dado sai sem ofício;</li>
 *   <li>{@link #strip}, chamado pela varredura da colônia: o aldeão que já
 *       tinha ofício do jogo antes de ser contratado perde o ofício e solta
 *       a estação de trabalho;</li>
 *   <li>{@link #tick}, a cada tique: o trabalhador não guarda a estação que o jogo lhe reservou nem anda até ela
 *       (Regra 550). Sem isso ele ia ao alto-forno da casa do ferreiro e acabava no telhado.</li>
 * </ul>
 *
 * <p>Nitwit fica como está: o jogo nunca lhe dá emprego, e a colônia também
 * não ({@code VillagerScanner.canWork}).
 */
public final class VanillaProfessionGuard {

    private VanillaProfessionGuard() {
    }

    /** O dado que o aldeão recebe: sem ofício Vanilla, se ele é da colônia. */
    public static VillagerData filter(VillagerEntity villager, VillagerData data) {
        if (villager.getWorld().isClient() || !blocks(villager, data.getProfession())) {
            return data;
        }

        VillageColonyMod.LOGGER.info("VC_VANILLA_JOB version=1 action=blocked worker={} trade={}",
                villager.getUuid().toString().substring(0, 8), data.getProfession());

        return data.withProfession(VillagerProfession.NONE);
    }

    /**
     * Tira o ofício Vanilla e a estação de quem tem ofício da colônia.
     *
     * @return se o aldeão perdeu alguma coisa agora
     */
    public static boolean strip(VillagerEntity villager) {
        if (!hasColonyProfession(villager)) {
            return false;
        }

        boolean changed = false;
        VillagerProfession vanilla = villager.getVillagerData().getProfession();

        if (vanilla != VillagerProfession.NONE && vanilla != VillagerProfession.NITWIT) {
            villager.setVillagerData(
                    villager.getVillagerData().withProfession(VillagerProfession.NONE));
            changed = true;

            VillageColonyMod.LOGGER.info(
                    "Villager {} leaves the vanilla trade {} — it works for the colony",
                    villager.getUuid(), vanilla);
            VillageColonyMod.LOGGER.info("VC_VANILLA_JOB version=1 action=stripped worker={} trade={}",
                    villager.getUuid().toString().substring(0, 8), vanilla);
        }

        if (villager.getBrain().hasMemoryModule(MemoryModuleType.JOB_SITE)
                && villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.JOB_SITE)
                        .isPresent()) {
            villager.releaseTicketFor(MemoryModuleType.JOB_SITE);
            villager.getBrain().forget(MemoryModuleType.JOB_SITE);
            changed = true;
        }

        if (villager.getBrain().hasMemoryModule(MemoryModuleType.POTENTIAL_JOB_SITE)
                && villager.getBrain()
                        .getOptionalRegisteredMemory(MemoryModuleType.POTENTIAL_JOB_SITE)
                        .isPresent()) {
            villager.releaseTicketFor(MemoryModuleType.POTENTIAL_JOB_SITE);
            villager.getBrain().forget(MemoryModuleType.POTENTIAL_JOB_SITE);
            changed = true;
        }

        return changed;
    }

    /** Regra 550: a vaga de emprego do jogo sai do trabalhador da colônia no tique em que aparece, com a caminhada até ela. */
    public static void tick(net.minecraft.server.world.ServerWorld world) {
        for (Worker worker : java.util.List.copyOf(VillageColonyMod.WORKERS.all())) {
            if (worker.profession().isPresent()
                    && world.getEntity(worker.villagerId()) instanceof VillagerEntity villager) {
                dropJobOffer(villager);
            }
        }
    }

    /** Solta a vaga guardada, com a caminhada até ela; devolve se havia uma. */
    static boolean dropJobOffer(VillagerEntity villager) {
        var brain = villager.getBrain();

        if (!brain.hasMemoryModule(MemoryModuleType.POTENTIAL_JOB_SITE)) {
            return false;
        }

        var site = brain.getOptionalRegisteredMemory(MemoryModuleType.POTENTIAL_JOB_SITE).orElseThrow().pos();

        villager.releaseTicketFor(MemoryModuleType.POTENTIAL_JOB_SITE);
        brain.forget(MemoryModuleType.POTENTIAL_JOB_SITE);
        brain.getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET)
                .filter(target -> target.getLookTarget().getBlockPos().equals(site))
                .ifPresent(target -> brain.forget(MemoryModuleType.WALK_TARGET));

        return true;
    }

    /**
     * Regra 341: todo trabalhador do mod desta colônia, em qualquer lugar do mundo, sem ofício Vanilla. Roda depois de
     * contratar e a cada ciclo: quem pegou o ofício Vanilla antes de ser do mod não fica com a roupa dele.
     *
     * @return quantos perderam alguma coisa agora
     */
    public static int sweep(net.minecraft.server.world.ServerWorld world, java.util.UUID colonyId) {
        int stripped = 0;

        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colonyId)) {
            if (worker.profession().isPresent()
                    && world.getEntity(worker.villagerId()) instanceof VillagerEntity villager && strip(villager)) {
                stripped++;
            }
        }

        return stripped;
    }

    private static boolean blocks(VillagerEntity villager, VillagerProfession profession) {
        return profession != VillagerProfession.NONE
                && profession != VillagerProfession.NITWIT
                && hasColonyProfession(villager);
    }

    private static boolean hasColonyProfession(VillagerEntity villager) {
        Optional<Worker> worker = VillageColonyMod.WORKERS.find(villager.getUuid());

        return worker.flatMap(Worker::profession).isPresent();
    }
}
