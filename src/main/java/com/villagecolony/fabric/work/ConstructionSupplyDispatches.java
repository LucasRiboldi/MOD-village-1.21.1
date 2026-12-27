package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.model.SkipReason;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BiomeConstructionSupply;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.SupplyGapLedger;
import com.villagecolony.fabric.integration.SupplyRoute;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O vigia das peças que travam a obra — Regra 40, ADR-040, e o G2 do autor (2026-10-20): <i>"se
 * não tiver material nos baús, se não tiver rota ou a rota para adquirir travar, registrar o
 * travamento e fazer todos blocos necessários aparecerem no baú do construtor"</i>.
 *
 * <p>Vigia <b>cada</b> peça que trava o construtor — a da vez e as que ele pôs de lado por falta
 * de material —, cada uma com o próprio contador. Travou é passar
 * {@link BiomeConstructionSupply#DISPATCHES_BEFORE_STOCKING} ciclos sem progresso: a peça não
 * aumentou nos baús e a obra não assentou mais dela. A coleta de cana ou areia já reservada ganha
 * dois ciclos adicionais (Regra 578). Rota sem tarefa aberta também conta: ninguém
 * a está executando. Ao travar, tudo o que a obra ainda pede da peça aparece no baú do
 * construtor, e o caso vai para o registro permanente ({@link SupplyGapLedger}).
 *
 * <p>A contagem não é estado do mundo, e não vai para o save.
 */
public final class ConstructionSupplyDispatches {

    /** Dois ciclos adicionais para o fazendeiro ou fundidor já enviado à coleta (Regra 578). */
    private static final int GATHERING_DISPATCHES = BiomeConstructionSupply.DISPATCHES_BEFORE_STOCKING + 2;

    /**
     * O vigia de uma peça.
     *
     * @param misses ciclos seguidos sem progresso
     * @param cycleTick o tique do último ciclo contado, para o mesmo ciclo não contar duas vezes
     * @param progress negativo da quantidade em falta: sobe quando a obra assenta a peça
     * @param limit ciclos que a peça pode esperar pela rota já em execução
     * @param cycles ciclos desde que a peça falta ou desde o último assentado
     * @param stock quanto havia nos baús de cada material da rota no ciclo anterior
     */
    private record Watch(int misses, long cycleTick, int progress, int limit, int cycles, Map<Item, Integer> stock) {
        boolean due() {
            return misses >= limit || cycles >= SupplyArrivals.LONGEST_WAIT;
        }
    }

    /** Peça da planta e material preferido, que muda se a vidraça passa a pedir cerca. */
    private record WatchedMaterial(Item requested, Item preferred) {
    }

    private static final Map<UUID, Map<WatchedMaterial, Watch>> BY_PROJECT = new HashMap<>();

    static {
        ServerMemory.register(ConstructionSupplyDispatches.class, ConstructionSupplyDispatches::clearAll);
    }

    private ConstructionSupplyDispatches() {
    }

    /** Um minuto de ciclos sem progresso permite o suprimento terminal (regra do autor, 2026-10-11). */
    public static boolean fallbackDue(UUID projectId, Item item) {
        return fallbackDue(projectId, item, item);
    }

    static boolean fallbackDue(UUID projectId, Item requested, Item preferred) {
        Watch watch = BY_PROJECT.getOrDefault(projectId, Map.of()).get(new WatchedMaterial(requested, preferred));
        return watch != null && watch.due();
    }

    /** Um item físico no estoque encerra a sequência dele, seja de profissão ou do jogador. */
    public static void delivered(UUID projectId, Item item) {
        Map<WatchedMaterial, Watch> watches = BY_PROJECT.get(projectId);
        if (watches != null) {
            watches.keySet().removeIf(material -> material.requested().equals(item));
            if (watches.isEmpty()) {
                BY_PROJECT.remove(projectId);
            }
        }
    }

    /**
     * Conta um ciclo sem progresso desta peça. Chamadas repetidas no mesmo ciclo não gastam outra
     * tentativa, o que mantém overlay e planejador observadores; peças diferentes não se zeram.
     */
    public static void recordCycleDispatch(UUID projectId, Item item, long cycleTick) {
        Map<WatchedMaterial, Watch> watches = BY_PROJECT.computeIfAbsent(projectId, any -> new HashMap<>());
        recordCycleDispatch(watches, new WatchedMaterial(item, item), cycleTick);
    }

    private static void recordCycleDispatch(
            Map<WatchedMaterial, Watch> watches, WatchedMaterial material, long cycleTick) {
        Watch previous = watches.get(material);
        if (previous != null && previous.cycleTick() == cycleTick) {
            return;
        }

        watches.put(material, previous == null
                ? new Watch(1, cycleTick, Integer.MIN_VALUE, BiomeConstructionSupply.DISPATCHES_BEFORE_STOCKING, 1, Map.of())
                : new Watch(previous.misses() + 1, cycleTick, previous.progress(), previous.limit(),
                        previous.cycles() + 1, previous.stock()));
    }

    /** Torna urgentes, antes da distribuição, as tarefas disponíveis da rota da obra. */
    public static void prioritizeForCycle(ServerWorld world, Colony colony) {
        Set<ResourceType> resources = blockingResources(world, colony.id());
        if (!resources.isEmpty()) {
            VillageColonyMod.TASKS.availableFor(colony.id()).stream()
                    .filter(task -> servesRoute(task, resources))
                    .forEach(task -> task.reprioritize(TaskPriority.CONSTRUCTION_MATERIAL));
        }
    }

    /** Espécie que o pedido genérico de toras deve procurar primeiro (Regra 40). */
    static Optional<ResourceType> preferredLog(ServerWorld world, UUID colonyId) {
        return blockingResources(world, colonyId).stream()
                .filter(type -> type.group() == ResourceGroup.WOOD)
                .findFirst();
    }

    private static Set<ResourceType> blockingResources(ServerWorld world, UUID colonyId) {
        Set<ResourceType> resources = new LinkedHashSet<>();
        VillageColonyMod.CONSTRUCTIONS.openOf(colonyId).ifPresent(project -> {
            for (Block block : blockingBlocks(project)) {
                missingRoute(world, project, block).ifPresent(route -> collectResources(route, resources));
            }
        });
        return resources;
    }

    /** Produção das peças que bloqueiam a obra, pela mesma rota que o despacho prioriza. */
    static Map<ResourceId, ResourceType> productionTargets(ServerWorld world, Colony colony) {
        Map<ResourceId, ResourceType> targets = new HashMap<>();
        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).ifPresent(project -> {
            for (Block block : blockingBlocks(project)) {
                missingRoute(world, project, block).flatMap(route -> MinecraftTypeAdapter.toResourceType(route.item()))
                        .ifPresent(type -> targets.put(MinecraftTypeAdapter.toResourceId(block), type));
            }
        });
        return targets;
    }

    /**
     * Um ciclo da colônia: cada peça que trava a obra avança ou conta um ciclo sem progresso, e a
     * que travou aparece inteira no baú do construtor — G2, 2026-10-20.
     *
     * <p>Rota sem tarefa aberta conta: ninguém a está executando (o sílex da bancada de
     * flecheiro, sem receita e sem fonte, deixou a obra parada a sessão inteira no playtest
     * 0.3.36; a rota de papel sem executor, a 0.3.69 inteira na bancada de biomas).
     */
    public static void renewForCycle(ServerWorld world, Colony colony) {
        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).ifPresent(project -> {
            for (Block block : blockingBlocks(project)) {
                watch(world, project, block);
            }
        });
    }

    /** As peças que travam o construtor agora: a da vez, se a obra espera, e as postas de lado por material. */
    private static Set<Block> blockingBlocks(ConstructionProject project) {
        Set<Block> blocks = new LinkedHashSet<>();

        if (project.state() == ConstructionState.WAITING_RESOURCES) {
            project.nextBlock().map(BlueprintBlock::block).flatMap(MinecraftTypeAdapter::toBlock)
                    .ifPresent(blocks::add);
        }

        for (ConstructionProject.DeferredPiece piece : project.deferredPieces()) {
            if (piece.reason() == SkipReason.WAITING_MATERIAL) {
                MinecraftTypeAdapter.toBlock(piece.block()).ifPresent(blocks::add);
            }
        }

        return blocks;
    }

    private static void watch(ServerWorld world, ConstructionProject project, Block block) {
        List<Item> choices = WindowEquivalent.choicesFor(world, project, block);
        Item requested = block.asItem();

        if (canProvide(world, project, choices)) {
            delivered(project.id(), requested);
            return;
        }

        int remaining = project.remainingMaterials().getOrDefault(MinecraftTypeAdapter.toResourceId(block), 0);
        int progress = -remaining;
        Item preferred = choices.getFirst();
        WatchedMaterial material = new WatchedMaterial(requested, preferred);
        Map<WatchedMaterial, Watch> watches = BY_PROJECT.computeIfAbsent(project.id(), any -> new HashMap<>());
        Watch previous = watches.get(material);

        if (previous != null && progress > previous.progress()) {
            watches.put(material, new Watch(0, world.getTime(), progress, previous.limit(), 0, previous.stock())); // assentou
            return;
        }

        SupplyRoute route = BiomeConstructionSupply.preferredRouteInBiome(world, project.colonyId(), choices);
        Map<Item, Integer> stock = SupplyArrivals.count(world, project, route);
        boolean arriving = previous != null && SupplyArrivals.grew(previous.stock(), stock);

        recordCycleDispatch(watches, material, world.getTime());
        Watch counted = watches.get(material);
        // O material ainda chega: a peça espera por ele, até o teto (Regra 624).
        int misses = arriving ? 0 : counted.misses();
        counted = new Watch(misses, counted.cycleTick(), progress, counted.limit(), counted.cycles(), stock);
        if (!counted.due()) {
            watches.put(material, counted);
            return;
        }

        Set<ResourceType> resources = new LinkedHashSet<>();
        collectResources(route, resources);
        List<Task> tasks = VillageColonyMod.TASKS.ofColony(project.colonyId()).stream()
                .filter(task -> task.isOpen() && servesRoute(task, resources))
                .toList();
        boolean gathering = tasks.stream().anyMatch(task -> task.isHeld()
                && ((task.type() == TaskType.COLLECT_SOIL && task.targetResource() == ResourceType.SUGAR_CANE)
                || (task.type() == TaskType.COLLECT_SURFACE_RESOURCE && task.targetResource() == ResourceType.SAND)));
        int limit = gathering ? GATHERING_DISPATCHES : counted.limit();
        Watch updated = new Watch(counted.misses(), counted.cycleTick(), progress, limit, counted.cycles(), stock);
        watches.put(material, updated);
        if (updated.due() && stockStalled(world, project, preferred, Math.max(1, remaining), route,
                resources, tasks, updated.misses())) {
            delivered(project.id(), requested);
        }
    }

    private static Optional<SupplyRoute> missingRoute(ServerWorld world, ConstructionProject project, Block block) {
        List<Item> choices = WindowEquivalent.choicesFor(world, project, block);
        if (canProvide(world, project, choices)) {
            return Optional.empty();
        }
        SupplyRoute route = BiomeConstructionSupply.preferredRouteInBiome(world, project.colonyId(), choices);
        return route.available() ? Optional.of(route) : Optional.empty();
    }

    private static boolean canProvide(ServerWorld world, ConstructionProject project, List<Item> choices) {
        return choices.stream().anyMatch(item ->
                ColonySupply.canProvide(world, project.colonyId(), project.origin(), item));
    }

    private static boolean servesRoute(Task task, Set<ResourceType> resources) {
        // Regra 40: COLLECT_WOOD usa um pedido genérico, mesmo quando a rota exige uma espécie.
        return task.type().isResourceRequest() && (resources.contains(task.targetResource())
                || (task.type() == TaskType.COLLECT_WOOD && task.targetResource().group() == ResourceGroup.WOOD
                && resources.stream().anyMatch(type -> type.group() == ResourceGroup.WOOD)));
    }

    private static boolean stockStalled(
            ServerWorld world, ConstructionProject project, Item item, int asked, SupplyRoute route,
            Set<ResourceType> resources, List<Task> tasks, int misses) {
        String reason = !route.available() ? SupplyGapLedger.NO_ROUTE
                : tasks.isEmpty() ? SupplyGapLedger.NO_TASK : SupplyGapLedger.STALLED;
        String detail = "project=" + project.id()
                + " route=" + Registries.ITEM.getId(route.item()) + ":" + route.source()
                + " resources=" + resources.stream().limit(12).toList()
                + " blocked=" + (route.available() ? "none" : blockedPath(route))
                + " tasks=" + tasks.stream().limit(8)
                        .map(task -> task.targetResource() + ":" + task.state() + ":" + task.id())
                        .toList();

        if (!BiomeConstructionSupply.stockForConstruction(
                world, project.colonyId(), project.origin(), item, asked, misses, reason, detail)) {
            return false;
        }
        VillageColonyMod.LOGGER.info("Colony {} — {} stalled the construction for {} cycles ({}): it appears"
                        + " in the builder's chest", project.colonyId(), item, misses, reason);
        return true;
    }

    private static String blockedPath(SupplyRoute route) {
        String step = Registries.ITEM.getId(route.item()) + ":" + route.source();
        return route.inputs().isEmpty() ? step : step + ">" + blockedPath(route.inputs().getFirst());
    }

    private static void collectResources(SupplyRoute route, Set<ResourceType> resources) {
        MinecraftTypeAdapter.toResourceType(route.item()).ifPresent(resources::add);
        route.inputs().forEach(input -> collectResources(input, resources));
    }

    static void clearAll() {
        BY_PROJECT.clear();
    }
}
