package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.jspecify.annotations.Nullable;

/**
 * Os pontos de onde a escada de um nível tenta descer — decisão do autor de 2026-10-22 ("insistir").
 *
 * <p>Girar a hélice ({@link MineShaft#rerouted()}) só troca o rumo em volta da <b>mesma</b> entrada, num
 * quadrado de lado {@link MineShaft#HELIX_SIDE}. No deserto (0.3.86) as dez hélices bateram na mesma
 * bolsa de água em cinco segundos e a mina se mudou para uma boca que ninguém alcançava. Agora, a cada
 * volta completa ({@link #TURNS} rumos) sem passar do salão, a entrada anda {@link #SHIFT} blocos dentro
 * do nível, até {@link #SHIFTS} vezes. Não é gravado no save, como as hélices de {@link Mine}.
 */
public final class MineStairPoints {

    /** Os rumos de uma hélice: uma volta completa. */
    public static final int TURNS = 4;

    /** Quantos pontos novos a escada tenta antes de culpar a boca. */
    public static final int SHIFTS = 4;

    /** Quanto a entrada anda a cada deslocamento: duas hélices, para sair da bolsa da anterior. */
    public static final int SHIFT = MineShaft.HELIX_SIDE * 2;

    private int shifts;

    /**
     * Quantas vezes o ramal fechou sem uma picareta — E45, 2026-09-16.
     *
     * <p><b>Guarda que o caminho de falha zera não é guarda.</b> O
     * {@code MineArm.blocked} é apagado por {@code finish()} e por
     * {@code restartAt}, isto é, exatamente pelo caminho que o laço
     * percorre — e por isso ele nunca chegou a limite nenhum. Este
     * contador pertence à <b>mina</b>, e não ao braço, porque o braço é
     * solto e reocupado a cada passagem: só o que sobrevive à passagem
     * consegue contá-las.
     *
     * <p>Na mesma tentativa, quem o zera é a picareta tirando bloco do mundo — ver
     * {@link Mine#pickaxeTook()} —, e <b>só</b> ela. É o mesmo dono adotado
     * em 2026-09-11, pelo mesmo motivo: quem prova progresso é o bloco
     * saindo, não o servir da posição.
     *
     * <p>O playtest de 2026-09-16 fez esta conta chegar a 17.518 em
     * trinta e um minutos, com zero pedra quebrada.
     */
    private int turnsWithoutAPickaxe;

    /**
     * Quantas hélices já foram tentadas neste nível — E45, 2026-09-16.
     *
     * <p>Separado de {@link #turnsWithoutAPickaxe} porque conta outra
     * coisa: aquele mede a paciência com <b>este</b> desenho, e este
     * mede quantos desenhos já se tentou antes de culpar a boca. Girar
     * zera o primeiro e incrementa o segundo.
     *
     * <p>Não é gravado no save: uma sessão nova merece tentar de novo, e
     * a mina que renasce do disco pode ter o mundo mudado em volta.
     */
    private int helicesTried;

    /** A entrada antes do primeiro deslocamento: os pontos novos são medidos dela, e não um do outro. */
    private @Nullable ColonyPos firstEntry;

    boolean turnedWithoutAPickaxe() {
        return ++turnsWithoutAPickaxe >= Mine.TURNS_BEFORE_REROUTING;
    }

    void resetTurns() {
        turnsWithoutAPickaxe = 0;
    }

    int turnsWithoutAPickaxe() {
        return turnsWithoutAPickaxe;
    }

    int helicesTried() {
        return helicesTried;
    }

    MineShaft reroute(MineShaft shaft, boolean underground) {
        resetTurns();
        return next(shaft, ++helicesTried, underground);
    }

    /**
     * A escada da partida {@code helicesTried}: o mesmo ponto girado, ou, a cada volta completa, um ponto novo.
     * A rampa só gira — ela já é a saída do fundo. No subsolo ({@code underground}) a escada só gira na mesma
     * entrada: o ponto deslocado ficaria fora do salão, desligado da mina (Regra 422).
     */
    MineShaft next(MineShaft shaft, int helicesTried, boolean underground) {
        if (shaft.isRamp() || underground || helicesTried % TURNS != 0 || shifts >= SHIFTS) {
            return shaft.rerouted();
        }

        if (firstEntry == null) {
            firstEntry = shaft.entry();
        }

        shifts++;

        ColonyPos shifted = shiftedEntry(firstEntry, shifts);
        return shaft.straight() ? MineShaft.opening(shifted, shaft.descent().clockwise())
                : MineShaft.from(shifted, shaft.descent().clockwise());
    }

    int shifts() {
        return shifts;
    }

    /**
     * O ponto do deslocamento {@code shift} (1, 2, 3, 4): {@link #SHIFT} blocos para leste, oeste, sul e
     * norte da entrada original, na mesma altura — um lado por vez, para a bolsa que barrou um não barrar
     * o seguinte.
     */
    static ColonyPos shiftedEntry(ColonyPos origin, int shift) {
        Side side = switch ((shift - 1) % TURNS) {
            case 0 -> Side.EAST;
            case 1 -> Side.WEST;
            case 2 -> Side.SOUTH;
            default -> Side.NORTH;
        };
        int reach = SHIFT * ((shift - 1) / TURNS + 1);

        return new ColonyPos(origin.x() + side.offsetX() * reach, origin.y(), origin.z() + side.offsetZ() * reach);
    }
}
