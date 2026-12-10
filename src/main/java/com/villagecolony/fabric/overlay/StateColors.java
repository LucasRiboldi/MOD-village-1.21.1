package com.villagecolony.fabric.overlay;

import java.util.List;

/**
 * A cor do nome do aldeão por estado — Regra 463: uma cor para cada estado do {@code time_ledger} e duas para fora
 * do expediente. Usada pelo desenho sobre a cabeça e pela legenda de {@code /vc legenda}.
 */
public final class StateColors {

    /** Um estado, a cor dele e o nome na legenda. */
    public record Entry(String state, int color, String label) {
    }

    /** Todos os estados, na ordem da legenda. */
    public static final List<Entry> LEGEND = List.of(
            new Entry("WORK", 0xFF55FF55, "trabalhando"),
            new Entry("WALK", 0xFF55AAFF, "caminhando"),
            new Entry("WAIT", 0xFFFFFF55, "esperando"),
            new Entry("BLOCKED", 0xFFFFA020, "bloqueado"),
            new Entry("IDLE", 0xFFFFFFFF, "à toa"),
            new Entry("STRANDED", 0xFFFF4040, "encalhado"),
            new Entry("SLEEP", 0xFFAA77FF, "dormindo"),
            new Entry("OFF", 0xFFA0A0A0, "fora do expediente"),
            new Entry("DAY_OFF", 0xFF55FFFF, "de folga"));

    /** A cor da linha do motivo, embaixo do nome. */
    public static final int REASON = 0xFFD0D0D0;

    private StateColors() {
    }

    /** A cor deste estado; estado desconhecido fica cinza, como fora do expediente. */
    public static int colorOf(String state) {
        return LEGEND.stream().filter(entry -> entry.state().equals(state)).mapToInt(Entry::color).findFirst()
                .orElse(0xFFA0A0A0);
    }
}
