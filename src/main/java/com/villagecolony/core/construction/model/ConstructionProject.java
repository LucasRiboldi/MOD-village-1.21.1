package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Uma obra: este projeto, neste lugar, neste estado.
 *
 * <p>{@link Blueprint} diz o que construir; este diz onde, e quanto já
 * foi feito. O modelo é o de Construction-System.md §"Modelo de
 * Construção", menos {@code rotation} — o MVP levanta a casa como ela
 * está no arquivo, e girar é decisão que só faz sentido quando houver
 * estrada com direção.
 *
 * <p>Modelo de dados: guarda estado e valida o que recebe. Não escolhe
 * onde construir, não lê o mundo e não coloca bloco algum — isso é dos
 * services e da camada fabric. CODE-STANDARDS.md §5.
 *
 * <p><b>O progresso é por posição, e não por contagem.</b> Um contador
 * "faltam 43" não sobrevive ao construtor que pula um bloco porque ele
 * ainda não pode ser posto — a porta antes da parede, a tocha antes do
 * bloco em que ela se apoia. Guardando quais posições já foram feitas, o
 * construtor pode tentar em qualquer ordem e voltar depois.
 */
public final class ConstructionProject {

    private final UUID id;

    private UUID colonyId;

    private final Blueprint blueprint;

    /** O canto do projeto no mundo, somado a toda posição da planta. Não muda: metade da casa ficaria no lugar antigo. */
    private final ColonyPos origin;

    /** As posições do projeto que ainda não foram construídas. */
    private final List<BlueprintBlock> remaining;

    /** Peças da planta que aguardam uma mudança no apoio, para não repetir a tentativa que falhou. Não vai para o save. */
    private final Map<ColonyPos, DeferredPiece> deferred = new LinkedHashMap<>();

    /** Falhas ao pôr antes de a peça ser pulada — ADR-036 item 6. */
    public static final int PLACEMENT_FAILURES_BEFORE_SKIP = 5;

    /** Quantas vezes cada posição foi adiada nesta sessão (não vai para o save). */
    private final Map<ColonyPos, Integer> deferrals = new LinkedHashMap<>();

    private ConstructionState state;

    /** Uma peça parcial e a leitura do mundo que justificou adiá-la. */
    public record DeferredPiece(
            ColonyPos position,
            ResourceId block,
            SkipReason reason,
            String supportFingerprint) {

        public DeferredPiece {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(block, "block");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(supportFingerprint, "supportFingerprint");

            if (supportFingerprint.isBlank()) {
                throw new IllegalArgumentException("supportFingerprint must not be blank");
            }
        }
    }

    private ConstructionProject(
            UUID id, UUID colonyId, Blueprint blueprint, ColonyPos origin) {

        this.id = id;
        this.colonyId = colonyId;
        this.blueprint = blueprint;
        this.origin = origin;
        this.remaining = new ArrayList<>(blueprint.blocks());
        this.state = ConstructionState.PLANNED;
    }

    /** Uma obra recém-decidida, com nada feito ainda. */
    public static ConstructionProject plan(UUID colonyId, Blueprint blueprint, ColonyPos origin) {
        return new ConstructionProject(
                UUID.randomUUID(),
                Objects.requireNonNull(colonyId, "colonyId"),
                Objects.requireNonNull(blueprint, "blueprint"),
                Objects.requireNonNull(origin, "origin"));
    }

    /**
     * Reabre uma construção registrada, riscando o que ainda está de pé.
     *
     * <p>A lista de posições vem da leitura do mundo na camada Fabric;
     * este modelo só aplica a regra de estados e mantém a planta como
     * fonte do que falta. Assim uma tentativa de reparo não duplica
     * material nem volta a colocar blocos que sobreviveram ao abandono.
     */
    public static ConstructionProject repair(
            UUID colonyId,
            Blueprint blueprint,
            ColonyPos origin,
            Set<ColonyPos> standingBlocks) {

        Objects.requireNonNull(standingBlocks, "standingBlocks");

        ConstructionProject project = plan(colonyId, blueprint, origin);
        project.moveTo(ConstructionState.PREPARING);

        for (BlueprintBlock block : blueprint.blocks()) {
            if (standingBlocks.contains(project.worldPositionOf(block))) {
                project.markPlaced(block);
            }
        }

        project.moveTo(ConstructionState.BUILDING);

        return project;
    }

    /**
     * Uma obra que volta do save.
     *
     * <p>Diferente de {@link #plan}, preserva a identidade e o estado
     * gravados — como {@code Colony.restore} faz com a colônia.
     *
     * <p><b>O que ela não traz de volta é o progresso</b>, e isso é
     * decisão, não esquecimento: quem sabe o que já está construído é o
     * mundo. Quem restaura risca da lista os blocos que já estão de pé,
     * comparando com o que há em cada posição — ver
     * {@code ConstructionResume.resume}.
     *
     * <p>Sai mais barato no save e sai mais <b>certo</b>: uma parede que
     * o jogador derrubou entre uma sessão e outra volta para a lista, e a
     * colônia a levanta de novo. Uma lista de posições gravada teria
     * jurado que ela estava lá.
     */
    public static ConstructionProject restore(
            UUID id,
            UUID colonyId,
            Blueprint blueprint,
            ColonyPos origin,
            ConstructionState state) {

        return restore(id, colonyId, blueprint, origin, state, List.of());
    }

    /**
     * Reabre uma obra preservando somente os adiamentos ainda compatíveis
     * com a planta salva.
     */
    public static ConstructionProject restore(
            UUID id,
            UUID colonyId,
            Blueprint blueprint,
            ColonyPos origin,
            ConstructionState state,
            List<DeferredPiece> deferredPieces) {

        ConstructionProject project = new ConstructionProject(
                Objects.requireNonNull(id, "id"),
                Objects.requireNonNull(colonyId, "colonyId"),
                Objects.requireNonNull(blueprint, "blueprint"),
                Objects.requireNonNull(origin, "origin"));

        project.state = Objects.requireNonNull(state, "state");

        for (DeferredPiece deferred : List.copyOf(
                Objects.requireNonNull(deferredPieces, "deferredPieces"))) {
            boolean stillInBlueprint = project.remaining.stream().anyMatch(block ->
                    project.worldPositionOf(block).equals(deferred.position())
                            && block.block().equals(deferred.block()));

            if (stillInBlueprint) {
                project.deferred.put(deferred.position(), deferred);
            }
        }

        return project;
    }

    public UUID id() {
        return id;
    }

    /**
     * Passa para a colônia que absorveu a sua — ADR-007 §3.
     *
     * <p>Só a fusão chama isto. Os registros guardam o objeto pelo próprio
     * id, e não pelo da colônia, então trocar o dono não desloca nada.
     */
    public void joinColony(UUID colonyId) {
        this.colonyId = Objects.requireNonNull(colonyId, "colonyId");
    }

    public UUID colonyId() {
        return colonyId;
    }

    public Blueprint blueprint() {
        return blueprint;
    }

    public ColonyPos origin() {
        return origin;
    }

    public ConstructionState state() {
        return state;
    }

    /** Se esta posição está na caixa da obra, a mesma de {@link Building#of(ConstructionProject)}. */
    public boolean covers(ColonyPos at) {
        ColonyPos size = blueprint.size();

        return at.x() >= origin.x() && at.x() < origin.x() + size.x()
                && at.y() >= origin.y() && at.y() < origin.y() + size.y()
                && at.z() >= origin.z() && at.z() < origin.z() + size.z();
    }

    /**
     * Move a obra para o estado seguinte.
     *
     * @throws IllegalStateException se o caminho não existe. Estourar é
     *     melhor que ignorar em silêncio: uma obra que ficasse parada
     *     num estado errado nunca mais sairia dele, e ninguém saberia
     *     por quê
     */
    public void moveTo(ConstructionState next) {
        Objects.requireNonNull(next, "next");

        if (!state.canBecome(next)) {
            throw new IllegalStateException("Cannot go from " + state + " to " + next);
        }

        state = next;
    }

    /**
     * Tudo o que a obra pede, do começo ao fim.
     *
     * <p>Não desconta o que já foi posto. Para saber o que ainda falta
     * comprar, use {@link #remainingMaterials}.
     */
    public Map<ResourceId, Integer> materials() {
        return blueprint.materials();
    }

    /**
     * O que ainda falta pôr, contado por tipo de bloco — TASK-032.
     *
     * <p>É esta a lista que vira demanda: pedir de novo o que já está na
     * parede mandaria o lenhador cortar madeira que a casa não vai
     * consumir.
     */
    public Map<ResourceId, Integer> remainingMaterials() {
        return ProjectMaterials.tally(remaining, block -> deferred.get(worldPositionOf(block)), false);
    }

    /** Materiais da primeira camada ainda executável, incluindo peças à espera de material. */
    public Map<ResourceId, Integer> currentLayerMaterials() {
        return ProjectMaterials.tally(remaining, block -> deferred.get(worldPositionOf(block)), true);
    }

    /** Quantos blocos ainda faltam. */
    public int remainingCount() {
        return remaining.size();
    }

    /** As posições que faltam, na ordem do projeto. Somente leitura. */
    public List<BlueprintBlock> remaining() {
        return List.copyOf(remaining);
    }

    /** As peças que esperam uma mudança física, na ordem em que foram adiadas. */
    public List<DeferredPiece> deferredPieces() {
        return List.copyOf(deferred.values());
    }

    /**
     * Guarda uma peça sem apoio para que ela não seja confundida com
     * progresso e não reserve outro construtor sem uma mudança no mundo.
     */
    public void defer(
            BlueprintBlock block,
            ConstructionOutcome.Skipped outcome,
            String supportFingerprint) {

        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(outcome, "outcome");

        if (!remaining.contains(block)) {
            throw new IllegalArgumentException("Cannot defer a block outside the remaining project");
        }

        ColonyPos position = worldPositionOf(block);

        if (!position.equals(outcome.position())) {
            throw new IllegalArgumentException("Deferred position does not match the project block");
        }

        deferred.put(position, new DeferredPiece(
                position, block.block(), outcome.skipReason(), supportFingerprint));
        deferrals.merge(position, 1, Integer::sum);
    }

    /** Peça de lado esperando material ({@link SkipReason}); não conta como falha ao pôr. */
    public void deferForMaterial(BlueprintBlock block) {
        if (!remaining.contains(Objects.requireNonNull(block, "block"))) {
            throw new IllegalArgumentException("Cannot defer a block outside the remaining project");
        }
        ColonyPos position = worldPositionOf(block);
        deferred.put(position, new DeferredPiece(position, block.block(), SkipReason.WAITING_MATERIAL, "material"));
    }

    /** Regra 815: esta e todas as outras do mesmo material esperam de lado juntas. Devolve quantas. */
    public int deferMaterial(ResourceId material) {
        List<BlueprintBlock> missing = remaining.stream()
                .filter(piece -> piece.block().equals(material) && !deferred.containsKey(worldPositionOf(piece))).toList();
        missing.forEach(this::deferForMaterial);
        return missing.size();
    }

    /** Se há peça de outro material a pôr, fora as que esperam de lado. */
    public boolean hasOtherMaterialThan(BlueprintBlock block) {
        return remaining.stream().anyMatch(other -> !other.block().equals(block.block())
                && !deferred.containsKey(worldPositionOf(other)));
    }

    /** Quantas vezes a peça desta posição já foi posta de lado. */
    public int deferralsAt(ColonyPos position) {
        return deferrals.getOrDefault(position, 0);
    }

    /** Se esta falha ao pôr é a quinta: a peça é pulada — ADR-036 item 6. */
    public boolean failsForTheLastTime(BlueprintBlock block) {
        return deferrals.getOrDefault(worldPositionOf(block), 0) + 1 >= PLACEMENT_FAILURES_BEFORE_SKIP;
    }

    /** Recoloca a peça na fila quando a leitura de apoio não é mais a que falhou. */
    public boolean retryIfSupportChanged(DeferredPiece piece, String supportFingerprint) {
        Objects.requireNonNull(piece, "piece");
        Objects.requireNonNull(supportFingerprint, "supportFingerprint");

        DeferredPiece current = deferred.get(piece.position());

        if (current == null
                || !piece.equals(current)
                || current.supportFingerprint().equals(supportFingerprint)) {
            return false;
        }

        deferred.remove(piece.position());

        return true;
    }

    /**
     * Recoloca a peça na fila porque quem conhece o mundo decidiu que ela já
     * pode ser assentada (a regra de apoio mudou, ou o material chegou).
     *
     * @return se a peça estava adiada e saiu da espera
     */
    public boolean retry(DeferredPiece piece) {
        Objects.requireNonNull(piece, "piece");

        DeferredPiece current = deferred.get(piece.position());

        if (!piece.equals(current)) {
            return false;
        }

        deferred.remove(piece.position());

        return true;
    }

    /**
     * Onde vai este bloco, no mundo.
     *
     * <p>A soma que transforma projeto em obra. Mora aqui e em nenhum
     * outro lugar: espalhada pelos chamadores, uma casa acabaria com
     * metade dos blocos deslocados.
     */
    public ColonyPos worldPositionOf(BlueprintBlock block) {
        Objects.requireNonNull(block, "block");

        return new ColonyPos(
                origin.x() + block.offset().x(),
                origin.y() + block.offset().y(),
                origin.z() + block.offset().z());
    }

    /**
     * Risca um bloco da lista.
     *
     * @return true se ele ainda estava por fazer. False para bloco que
     *     já tinha sido posto — chamar duas vezes é possível quando o
     *     construtor repete um passo, e não pode contar duas
     */
    public boolean markPlaced(BlueprintBlock block) {
        Objects.requireNonNull(block, "block");

        boolean placed = remaining.remove(block);

        if (placed) {
            deferred.remove(worldPositionOf(block));
        }

        return placed;
    }

    /** Se não falta mais nada a pôr. */
    public boolean isFinished() {
        return remaining.isEmpty();
    }

    /**
     * Se esta obra sai da frente para dar lugar ao alvo de hoje.
     *
     * <p>Duas condições, e as duas importam. A planta precisa ser
     * <b>outra</b> que não o alvo atual da colônia, e não pode haver um
     * único bloco de pé. Sem bloco posto nada se perde ao abandoná-la, e
     * o que se ganha é a colônia voltando a construir: quem planeja não
     * abre obra nova enquanto houver uma aberta.
     *
     * <p>Com bloco de pé é o contrário. Casa pela metade é do jogador, e
     * abandoná-la deixaria um esqueleto no mundo com o lote ocupado —
     * essa continua de onde parou, seja qual for o alvo.
     *
     * <p><b>O alvo vem de fora, e é o ponto desta assinatura.</b> Ele já
     * foi escrito fixo aqui dentro duas vezes, e nas duas envelheceu: a
     * Regra 13 fez da cabana o alvo em 2026-08-15, e a Regra 24 devolveu
     * a casa do jogo às vilas de planície em 2026-08-19. Uma obra não
     * tem como saber o que a colônia dela constrói hoje — quem sabe é a
     * colônia, e por isso ela é quem responde.
     */
    public boolean isSupersededBy(ResourceId target) {
        Objects.requireNonNull(target, "target");

        return !hasBuiltAnything() && !blueprint.id().equals(target);
    }

    /**
     * Se alguma peça que não é chão já foi assentada — 2026-09-26.
     *
     * <p>Desde a camada da rua ({@link Blueprint#isBuried}), a terra da
     * fundação é dada por assentada ao abrir a obra. Contar o que falta contra
     * o total da planta dizia "já construiu" para uma obra que só tinha chão:
     * ela deixava de ceder lugar e, largada, prendia o lote.
     */
    public boolean hasBuiltAnything() {
        long pieces = blueprint.blocks().stream().filter(block -> !blueprint.isBuried(block)).count();
        long left = remaining.stream().filter(block -> !blueprint.isBuried(block)).count();

        return left < pieces;
    }

    /**
     * O primeiro bloco que ainda falta, se falta algum.
     *
     * <p>Quem constrói pode pular este e tentar outro: um bloco que
     * ainda não pode ser posto — a tocha antes da parede — continua na
     * lista para a próxima passagem.
     */
    public Optional<BlueprintBlock> nextBlock() {
        return nextBlock(position -> true);
    }

    /** A primeira peça que se pode pôr agora e que está livre: o outro construtor não foi pôr esta (Regra 620). */
    public Optional<BlueprintBlock> nextBlock(java.util.function.Predicate<ColonyPos> free) {
        return remaining.stream().filter(block -> free.test(worldPositionOf(block)))
                .filter(block -> !deferred.containsKey(worldPositionOf(block)))
                .findFirst();
    }

    @Override
    public String toString() {
        return "ConstructionProject[id=" + id
                + ", colony=" + colonyId
                + ", blueprint=" + blueprint.id()
                + ", origin=" + origin
                + ", state=" + state
                + ", remaining=" + remaining.size()
                + ", deferred=" + deferred.size()
                + "]";
    }
}
