package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.Cuttings;

import com.villagecolony.fabric.integration.BuildSiteScanner;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionReach;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.service.ConstructionService;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.integration.RoadExtension;
import com.villagecolony.fabric.integration.SweepLog;
import com.villagecolony.fabric.integration.SitePreparation;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Abrir a obra num lote achado: qual planta, virada para onde, sorteada entre
 * as irmãs, e o que o log diz sobre isso — separado de
 * {@link ConstructionPlanner} em 2026-09-24, quando ele passou de 500 linhas.
 * Os comentários vieram junto sem mudança.
 */
final class SiteOpening {

    private SiteOpening() {
    }

    /**
     * Os tamanhos que a varredura precisa testar, sem repetição —
     * 2026-09-09.
     *
     * <p>Cada coluna candidata é testada contra <b>cada</b> tamanho desta
     * lista, e o catálogo do jogo repete muito a pegada: em planície são
     * dezenas de casas com um punhado de tamanhos distintos. Passar a
     * lista crua faria a mesma medida ser refeita dezenas de vezes por
     * coluna, e a varredura tem teto de colunas por passagem — o custo
     * sairia do raio que ela alcança, e não do relógio.
     *
     * <p>Não existia antes porque não fazia falta: até 09-09 a colônia
     * recebia uma casa por estilo, e uma lista de um elemento não tem o
     * que deduplicar. Ela nasce junto com o catálogo inteiro.
     *
     * <p>A ordem se mantém — a de {@code PlanOrdering.mixed}, sem preferência de
     * tamanho (ADR-036) —, e é ela que decide o tamanho do lote. A variedade entra depois, entre as
     * plantas que empatam nesse tamanho; ver {@link #open}.
     */
    static List<ColonyPos> sizesOf(List<Blueprint> plans) {
        // <b>E a pegada girada também</b> — 2026-09-16. A Regra 17 gira a
        // planta para a porta olhar a rua, e numa planta retangular o giro
        // troca os eixos: a 13×11 do arquivo pode precisar de um lote 11×13.
        //
        // Passar só a pegada do arquivo fazia o scanner procurar o lote
        // errado, e o filtro do {@code open} — que hoje compara depois do
        // giro — não acharia planta nenhuma para um lote 13×11 quando
        // todas viram 11×13. A vila deixaria de construir em silêncio.
        //
        // Ambas as orientações entram, e a de origem primeiro: a ordem da
        // lista é que decide.
        List<ColonyPos> sizes = new ArrayList<>();

        for (Blueprint plan : plans) {
            ColonyPos size = plan.size();

            if (!sizes.contains(size)) {
                sizes.add(size);
            }

            ColonyPos turned = new ColonyPos(size.z(), size.y(), size.x());

            if (!sizes.contains(turned)) {
                sizes.add(turned);
            }
        }

        return List.copyOf(sizes);
    }

    /**
     * A medida de cada planta depois de girá-la para cada lado de rua.
     *
     * <p>O scanner recebe essa relação, e não apenas os dois retângulos
     * possíveis. Assim não pode aceitar a orientação de origem e abrir uma
     * obra cuja rotação invada uma lavoura ou estrutura existente.
     */
    static List<BuildSiteScanner.Footprint> footprintsFor(List<Blueprint> plans) {
        List<BuildSiteScanner.Footprint> footprints = new ArrayList<>();

        for (Blueprint plan : plans) {
            for (net.minecraft.util.math.Direction direction
                    : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                Side road = MinecraftTypeAdapter.toSide(direction);
                Blueprint turned = PlanPlacement.turnedToTheRoad(plan, road);

                footprints.add(new BuildSiteScanner.Footprint(turned.size(), direction));
            }
        }

        return List.copyOf(footprints);
    }

    /**
     * O lote vira obra aberta.
     *
     * <p>Separado de {@link ConstructionPlanner#plan} em 2026-08-25, quando passou a haver
     * <b>dois</b> caminhos até um lote: a varredura em anéis, e o atalho
     * de quem acabou de calçar a rua e sabe onde nasceu beira nova. O
     * trecho é o mesmo nos dois, e duas cópias dele seriam duas versões
     * da Regra 17.
     */
    static Optional<ConstructionProject> open(
            ServerWorld world, Colony colony, BuildSiteScanner.Site site,
            List<Blueprint> plans, Blueprint blueprint, int builders) {

        // A planta que coube naquele lote — a maior das oferecidas que
        // serviu ali. Decisão do autor de 2026-08-20.
        //
        // <b>E entre as que empatam no tamanho, o sorteio</b> — decisão
        // do autor, 2026-09-09: <i>"criando uma aleatoriedade simples
        // para todas as construções possíveis do bioma"</i>.
        //
        // O sorteio não disputa com a ordem das plantas, e é por isso que
        // ele mora aqui e não na escolha do lote: quem decide o tamanho é
        // a varredura, que testa cada coluna na ordem da lista
        // e já devolve o lote com o tamanho que venceu. O que
        // sobra para sortear são as plantas <b>daquele mesmo tamanho</b>
        // — e em planície são muitas, porque o catálogo do jogo repete a
        // pegada em casas de aparência bem diferente.
        //
        // {@code findFirst} sempre devolvia a mesma, então a colônia
        // levantava a mesma casa a vida inteira: a sessão de 09-09 subiu
        // {@code plains_small_house_1} outra vez, que era a única que a
        // barreira daquele dia deixava passar.
        // <b>Girada ANTES de conferir se cabe</b> — 2026-09-16, e esta
        // ordem é o conserto de um defeito que o autor viu em jogo: <i>"a
        // segunda construção acavalou em cima de uma fazenda da vila,
        // então a verificação do local para construir deve ter dado
        // erro"</i>.
        //
        // <b>O que acontecia.</b> O filtro comparava o tamanho da planta
        // <b>antes</b> do giro, e a Regra 17 girava depois. Numa planta
        // retangular o giro de 90° troca os eixos — ver
        // {@code BlueprintRotationTest}: a casa 13×11 aprovada num lote
        // 13×11 virava 11×13 e ocupava treze blocos de profundidade onde
        // só onze foram verificados.
        //
        // O excedente caía em terreno que ninguém olhou. No log de 03:23
        // caiu na roça: o açougue foi planejado em 2503,63,-3045 e o
        // construtor riscou onze posições de farmland catorze blocos
        // adiante, com a linha "Block{minecraft:farmland} is in the way".
        // A comida da vila virou piso de casa.
        //
        // Girar primeiro faz o filtro ver a pegada que a obra <b>vai</b>
        // ocupar, e não a que ela tinha no arquivo.
        Side road = MinecraftTypeAdapter.toSide(site.doorSide());

        // <b>E o sorteio de 09-09 finalmente tem o que sortear</b> —
        // 2026-09-18. Ele nasceu para acabar com "a colônia levanta a
        // mesma casa a vida inteira", e não acabou: a lista que chega
        // aqui vem do {@code catalogPlans}, que corta as pegadas
        // repetidas <b>antes</b>. Sortear entre plantas de tamanhos todos
        // distintos, filtradas pelo tamanho do lote, é sortear entre uma.
        //
        // As irmãs são pedidas agora, com o lote já achado e a pegada já
        // conhecida — ver PlanPlacement.siblingsOf, e por que ela não
        // encarece a varredura.
        // A deduplicação é por {@code id} e não por {@code distinct()}:
        // Blueprint é classe sem equals, então distinct compararia
        // referência e deixaria a planta oferecida duas vezes no sorteio
        // — com peso dobrado sobre as irmãs.
        List<Blueprint> candidates = new ArrayList<>(plans);
        candidates.add(blueprint);

        if (HousePlans.isHouse(blueprint.id())) {
            candidates.addAll(PlanPlacement.siblingsOf(
                    world, HousePlans.paletteOf(world, colony.center()).style(), site.size()));
        }

        List<Blueprint> fitting = fittingPlans(candidates, road, site.size());
        ColonyPos lot = site.origin();
        ColonyPos midpoint = new ColonyPos(lot.x() + (site.size().x() - 1) / 2, lot.y(),
                lot.z() + (site.size().z() - 1) / 2);
        Side towardCenter = Side.awayFrom(midpoint, colony.center(), road);

        if (HousePlans.isHouse(blueprint.id()) && towardCenter != road) {
            List<Blueprint> facingCenter = fittingPlans(candidates, towardCenter, site.size()).stream()
                    .filter(plan -> PlanPlacement.hasDirectRoadAccess(world, colony.id(), lot, plan, towardCenter))
                    .toList();
            if (!facingCenter.isEmpty()) {
                fitting = facingCenter;
                site = new BuildSiteScanner.Site(lot, MinecraftTypeAdapter.toDirection(towardCenter), site.size());
            }
        }

        if (fitting.isEmpty()) {
            VillageColonyMod.LOGGER.warn(
                    "Refused construction for colony {}: no offered plan matches validated lot {} at {}",
                    colony.id(), site.size(), site.origin());
            return Optional.empty();
        }

        // Estrutura do mod sem arquivo do estilo sai com a madeira e a pedra da vila (Regra 262).
        Blueprint facingTheRoad = com.villagecolony.fabric.integration.BiomeBlueprints.styledAt(
                world, colony.center(), fitting.get(world.getRandom().nextInt(fitting.size())));

        // <b>Quantas concorreram, e é o §11</b> — 2026-09-18. O playtest
        // de 02:25 levantou duas plantas diferentes, e isso <b>não</b>
        // provou que o sorteio entre irmãs funcionou: as duas tinham
        // pegadas diferentes — 517 e 382 blocos —, então a variedade
        // podia ter vindo da lista de tamanhos que já existia antes, pela
        // Regra 25 descendo um degrau. Do lado de fora, "sorteou entre
        // oito" e "só havia uma" eram a mesma linha.
        //
        // A conta vai na linha do {@code planned}, logo abaixo, e não numa
        // segunda linha por obra: é a mesma decisão vista de um outro
        // ângulo, e duas linhas por obra seriam ruído no log de uma
        // sessão longa.
        //
        String drawnFrom = drawnFrom(fitting.size());

        // <b>A camada da rua vai no chão</b> — sessão de jogo de 2026-09-26.
        // O lote diz onde fica o piso; a planta do jogo diz em que camada a
        // rua está, e é ela que desce ao chão. Ver Blueprint.originFor.
        ColonyPos origin = facingTheRoad.originFor(site.origin());
        Blueprint materials = com.villagecolony.fabric.integration.ConstructionPalette.atSite(
                world, colony, facingTheRoad, origin);
        ConstructionProject project = ConstructionProject.plan(colony.id(), materials, origin);

        if (LotFelling.waits(world, colony, project, new LotFelling.Opening(site, project, builders, drawnFrom))) {
            return ConstructionPlanner.silent(colony, IdleReason.ALREADY_OPEN, "the lumberjack fells the trees of the lot first");
        }

        return openPlanned(world, colony, site, project, builders, drawnFrom);
    }

    /** Até quantos blocos da obra o chão vai à altura do plano quando ela abre (Regra 616). */
    static final int PLAN_MARGIN = 12;

    /** A obra já escolhida ocupa a vaga do construtor; é o que a Regra 213 reaproveita. */
    static Optional<ConstructionProject> openPlanned(ServerWorld world, Colony colony, BuildSiteScanner.Site site,
                                                     ConstructionProject project, int builders, String drawnFrom) {
        // A vaga de obra é única, e a obra do save que ainda não renasceu
        // também a ocupa: quem chega aqui sem passar pela retomada não abre.
        if (VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).isPresent()
                || VillageColonyMod.CONSTRUCTIONS.pendingOf(colony.id()).isPresent()) {
            VillageColonyMod.LOGGER.warn(
                    "Refused construction for colony {}: a project is already open or waits to resume",
                    colony.id());
            return Optional.empty();
        }

        // Vela e tocha soltas saem com a obra (Regra 212).
        com.villagecolony.fabric.integration.LotClearance.clearLightDecor(world, project.origin(), project.blueprint().size());

        // O lote aceito aplainado é aplainado agora, antes da trava da base
        // (terraplanagem, fase 1); o lote que já era plano não muda.
        java.util.Map<net.minecraft.item.Item, Integer> cut = new java.util.LinkedHashMap<>();
        com.villagecolony.fabric.integration.LotTerraform.level(world, project, cut);
        Cuttings.keep(world, colony.id(), MinecraftTypeAdapter.toBlockPos(project.origin()), cut);

        // O lote aprovado tem de passar na trava que vai reservar a obra: se
        // as duas réguas discordarem, a obra nasceria sem ninguém que a pegue
        // (playtest de 2026-10-07). Ver BuildSiteGate.
        Optional<String> unbuildable =
                com.villagecolony.fabric.integration.FoundationPreparation.refusal(world, project);

        if (unbuildable.isPresent()) {
            VillageColonyMod.LOGGER.warn(
                    "Refused construction for colony {}: {} at {} passed the lot scan but {}",
                    colony.id(), project.blueprint().id(), project.origin(), unbuildable.get());
            return Optional.empty();
        }

        if (!SitePreparation.prepareTreesForOpening(world, project)) {
            return Optional.empty();
        }

        VillageColonyMod.CONSTRUCTIONS.register(project);
        com.villagecolony.core.coordination.VillageExpansion.buildOpened(colony.id());
        pavePathTo(world, colony.id(), site);

        // Lote um acima da rua: a porta não pode ficar dois degraus acima de
        // quem chega — decisão do autor, 2026-09-30. Ver DoorStep.
        com.villagecolony.fabric.integration.DoorStep.placeIfNeeded(world, site);

        // E o que é chão não vira obra: fundação enterrada e a terra do
        // quintal já estão lá. Ver BuriedPieces.
        BuriedPieces.markHeldByTheGround(world, project);

        // PREPARING deixou de passar em branco em 2026-08-19. O lote é
        // escolhido sem bloco sólido dentro (Regra 22), mas grama alta e
        // flor não reprovam lote nenhum — e o miolo da planta não põe
        // bloco, então elas ficariam dentro da casa para sempre. Quem as
        // tira é a preparação.
        project.moveTo(ConstructionState.PREPARING);

        SitePreparation.clear(world, project);

        // O chão em volta vai direto à altura do plano da vila (Regra 616); sem plano, é suavizado a partir da altura da rua
        // até o terreno (Regras 131 e 297).
        if (GradeWork.applyAround(world, colony, project, PLAN_MARGIN, Integer.MAX_VALUE).isEmpty()) {
            com.villagecolony.fabric.integration.SiteSurroundings.level(world, project);
        }

        project.moveTo(ConstructionState.BUILDING);

        ConstructionPlanner.ensureTask(colony, project);

        IdleLog.clear(colony.id(), ConstructionPlanner.SUBJECT);

        // <b>E a linha diz de onde o lote foi medido</b> — E46, 2026-09-16.
        // A obra que nasce aqui pode ser largada no ciclo seguinte pelo
        // guarda de alcance, e o log não permitia saber por quê: ele dizia
        // onde a casa ficava, e não a que distância do centro ela estava
        // nem por qual régua. Duas obras morreram assim no playtest de
        // 21:41, planejadas e abandonadas em trinta segundos, e descobrir
        // que o índice de ruas não tem teto de raio custou ler o scanner
        // inteiro.
        //
        // As duas contas saem juntas de propósito: é a divergência entre
        // elas que condena a obra, e vê-las lado a lado torna o defeito
        // legível na hora. Ver ConstructionReach.isOutOfReach, que usa a
        // euclidiana, e BuildSiteScanner, que varre em quadrado.
        VillageColonyMod.LOGGER.info(
                "Colony {} planned {} at {} — {} blocks, {} builders,"
                        + " drawn from {}."
                        + " Measured from {}: {} blocks square, {} blocks straight,"
                        + " and the radius is {}",
                colony.id(),
                project.blueprint().id(),
                project.origin(),
                project.blueprint().blockCount(),
                builders,
                drawnFrom,
                colony.center(),
                squareDistance(project.origin(), colony.center()),
                straightDistance(project.origin(), colony.center()),
                ConstructionPlanner.searchRadius(colony));

        com.google.gson.JsonObject planned = new com.google.gson.JsonObject();
        planned.addProperty("building", project.blueprint().id().toString());
        planned.addProperty("origin", project.origin().toString());
        planned.addProperty("fromCenter", straightDistance(project.origin(), colony.center()));
        VillageDiary.event(colony.id(), "build_planned", planned);
        com.villagecolony.core.coordination.TaskLoopGuard.clear(colony.id());

        return Optional.of(project);
    }

    /**
     * De quantas plantas saiu a escolha, dito para quem lê o log.
     *
     * <p><b>Lista vazia não é "sorteou entre zero".</b> É o caminho de
     * reserva — nenhuma planta coube na pegada do lote e vale a que veio
     * de fora. Imprimir {@code 0} ali faria um caminho <b>diferente</b>
     * parecer um sorteio degenerado, que é justamente o tipo de silêncio
     * que este log existe para desfazer.
     *
     * <p><b>Visível ao pacote para o teste, e é o motivo de existir
     * separada.</b> A linha do {@code planned} <b>não sai na bateria de
     * jogo</b> — medido em 2026-09-18, zero ocorrências com e sem esta
     * mudança: os gametests montam o projeto sem passar pelo
     * {@code open}. Deixar a formatação embutida no {@code LOGGER.info}
     * seria deixá-la sem nenhuma verificação possível, e esta base já
     * pagou o preço de um trecho que nada exercitava.
     */
    static String drawnFrom(int fitting) {
        return fitting == 0
                ? "no plan matched the validated lot"
                : fitting + " of that footprint";
    }

    /**
     * As plantas que ainda cabem depois do giro para a rua.
     *
     * <p>O lote ja foi varrido com esta pegada. Uma planta diferente nao pode
     * entrar como reserva, pois ocuparia colunas que a varredura nunca viu.
     */
    static List<Blueprint> fittingPlans(
            List<Blueprint> candidates, Side road, ColonyPos footprint) {
        Set<ResourceId> seen = new HashSet<>();

        return candidates.stream()
                .filter(plan -> seen.add(plan.id()))
                .map(plan -> PlanPlacement.turnedToTheRoad(plan, road))
                .filter(plan -> plan.size().equals(footprint))
                .toList();
    }

    /**
     * A distância em quadrado, que é como a varredura mede — E46.
     *
     * <p>Chebyshev: o lado do menor quadrado centrado em {@code centre}
     * que contém {@code origin}. É a conta dos anéis do
     * {@code BuildSiteScanner} e a do {@link ConstructionDemand#withinTheFarmersReach}.
     */
    static int squareDistance(ColonyPos origin, ColonyPos centre) {
        return Math.max(
                Math.abs(origin.x() - centre.x()),
                Math.abs(origin.z() - centre.z()));
    }

    /**
     * A distância em linha reta, que é como o guarda de alcance mede — E46.
     *
     * <p>Euclidiana, arredondada: a conta do
     * {@code ConstructionReach.isOutOfReach}. Quando ela passa do raio e
     * a {@link #squareDistance} não passa, a obra nasce condenada.
     */
    static int straightDistance(ColonyPos origin, ColonyPos centre) {
        long dx = (long) origin.x() - centre.x();
        long dz = (long) origin.z() - centre.z();

        return (int) Math.round(Math.sqrt((double) (dx * dx + dz * dz)));
    }

    /** O caminho do lote recuado até a rua (RoadsideSites.SETBACKS): o chão vira o caminho natural dele. */
    private static void pavePathTo(ServerWorld world, java.util.UUID colonyId, BuildSiteScanner.Site site) {
        CorridorCut.cut(world, colonyId, site.path());

        // O caminho do lote recuado é pedido ao grafo: quem calça é o aldeão (Regra 214).
        for (ColonyPos cell : site.path()) {
            com.villagecolony.fabric.integration.PathProposals.add(colonyId, MinecraftTypeAdapter.toBlockPos(cell));
            com.villagecolony.fabric.integration.RoadIndex.remember(colonyId, MinecraftTypeAdapter.toBlockPos(cell));
        }
    }
}
