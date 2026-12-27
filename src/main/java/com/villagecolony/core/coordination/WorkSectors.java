package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Quem trabalha em cada pedaço da vila — Regra 611, ADR-091. O chão é dividido em setores de {@value #SIDE} por {@value #SIDE}
 * blocos, e cada um é de um trabalhador por atividade. Cada ofício continua dono da própria fila: aqui só se diz se o
 * ponto está livre para este trabalhador. No nivelamento perto das construções, a zona é o lado de uma construção (Regra 689),
 * e daqui valem só a distância entre os trabalhadores e a rua longe delas.
 *
 * <p>Vive na memória do servidor e não vai para o save: a tabela se refaz sozinha em um ciclo.
 */
public final class WorkSectors {

    /** O lado de um setor, em blocos. */
    public static final int SIDE = 16;

    /** A menor distância entre dois trabalhadores da mesma atividade, em blocos. */
    public static final int SPACING = 6;

    /** Quanto o setor continua com quem parou de render nele, em tiques. */
    public static final int PATIENCE = 2_400;

    /** O que se faz no setor: dois trabalhadores só disputam o lugar na mesma atividade. */
    public enum Craft {
        GRADE,
        TREES
    }

    private record Place(UUID colony, Craft craft) {
    }

    private record Claim(int x, int z, long until) {

        boolean covers(int atX, int atZ) {
            return Math.floorDiv(x, SIDE) == Math.floorDiv(atX, SIDE) && Math.floorDiv(z, SIDE) == Math.floorDiv(atZ, SIDE);
        }

        boolean isBeside(int atX, int atZ) {
            return Math.max(Math.abs(x - atX), Math.abs(z - atZ)) < SPACING;
        }
    }

    private static final Map<Place, Map<UUID, Claim>> CLAIMS = new HashMap<>();

    static {
        ServerMemory.register(WorkSectors.class, CLAIMS::clear);
    }

    private WorkSectors() {
    }

    /** Este trabalhador trabalha agora neste ponto: o setor é dele, e o de antes fica livre. */
    public static void claim(UUID colony, Craft craft, UUID worker, int x, int z, long now) {
        CLAIMS.computeIfAbsent(new Place(colony, craft), ignored -> new HashMap<>())
                .put(worker, new Claim(x, z, now + PATIENCE));
    }

    /** O trabalhador largou a atividade. */
    public static void release(UUID colony, Craft craft, UUID worker) {
        Map<UUID, Claim> claims = CLAIMS.get(new Place(colony, craft));

        if (claims != null) {
            claims.remove(worker);
        }
    }

    /** Se o ponto fica no setor deste trabalhador, longe de quem estiver nele também. */
    public static boolean isMine(UUID colony, Craft craft, UUID worker, int x, int z, long now) {
        Claim claim = live(colony, craft, now).get(worker);

        return claim != null && claim.covers(x, z) && isApart(colony, craft, worker, x, z, now);
    }

    /** Se o setor do ponto não é de outro, e nenhum outro trabalha a menos de {@value #SPACING} blocos dele. */
    public static boolean isFree(UUID colony, Craft craft, UUID worker, int x, int z, long now) {
        return noOther(colony, craft, worker, now, claim -> claim.covers(x, z) || claim.isBeside(x, z));
    }

    /** Se nenhum outro trabalha a menos de {@value #SPACING} blocos do ponto, mesmo dentro do setor de alguém. */
    public static boolean isApart(UUID colony, Craft craft, UUID worker, int x, int z, long now) {
        return noOther(colony, craft, worker, now, claim -> claim.isBeside(x, z));
    }

    /** Se nenhum outro trabalhador tem setor nesta atividade agora. */
    public static boolean isAlone(UUID colony, Craft craft, UUID worker, long now) {
        return noOther(colony, craft, worker, now, claim -> true);
    }

    private static boolean noOther(UUID colony, Craft craft, UUID worker, long now, Predicate<Claim> clashes) {
        return live(colony, craft, now).entrySet().stream()
                .noneMatch(entry -> !entry.getKey().equals(worker) && clashes.test(entry.getValue()));
    }

    /** As reservas que ainda valem; a vencida sai aqui. */
    private static Map<UUID, Claim> live(UUID colony, Craft craft, long now) {
        Map<UUID, Claim> claims = CLAIMS.getOrDefault(new Place(colony, craft), new HashMap<>());
        claims.values().removeIf(claim -> now >= claim.until());

        return claims;
    }
}
