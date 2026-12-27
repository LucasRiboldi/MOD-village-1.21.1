package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import java.util.ArrayList;
import java.util.List;

/**
 * A rede de um salão da mina, por parede — Regra 425, ADR-076.
 *
 * <p>Do meio de cada parede de salão sai um corredor principal 3 x 3 de até {@value #MAIN_LENGTH} blocos, para fora do
 * salão. A cada {@value #BRANCH_EVERY} blocos do corredor saem duas galerias 3 x 3, uma para cada lado, de até
 * {@value #BRANCH_REACH} blocos além da parede do corredor: entre duas galerias ficam 3 blocos de rocha. O desenho é
 * fixo pela posição; o que encosta em escada ou célula planejada é cortado ali ({@link RowCheck}). Cada peça é uma
 * {@link MineRound} gravada no mapa da mina, para todo mineiro da colônia conhecer o mesmo caminho.
 */
public final class MineSpine {

    /** O comprimento do corredor principal. */
    public static final int MAIN_LENGTH = 32;

    /** De quantos em quantos blocos do corredor sai um par de galerias. */
    public static final int BRANCH_EVERY = 6;

    /** Quanto a galeria lateral anda além da parede do corredor. */
    public static final int BRANCH_REACH = 16;

    /** Menos que isto de corredor não é rede: a parede fica sem espinha. */
    public static final int MIN_MAIN = 3;

    /** A galeria lateral começa na pista do corredor: a primeira fileira dela é do corredor. */
    private static final int BRANCH_LENGTH = BRANCH_REACH + 1;

    private MineSpine() {
    }

    /** Se a fileira {@code row} da galeria pode ser aberta: nada de escada perto nem célula de outro desenho. */
    @FunctionalInterface
    public interface RowCheck {
        boolean allows(ColonyPos feet, MineRound.Gallery gallery, int row);
    }

    /**
     * As peças da espinha da parede {@code side}, na ordem de cavar: o corredor e depois os pares de galerias, do salão
     * para fora. Vazio quando o corredor não chega a {@value #MIN_MAIN} blocos.
     */
    public static List<MineRound> plan(ColonyPos wallFeet, Side side, RowCheck allowed) {
        int main = reach(wallFeet, new MineRound.Gallery(side, MAIN_LENGTH), allowed);
        if (main < MIN_MAIN) {
            return List.of();
        }

        List<MineRound> pieces = new ArrayList<>();
        pieces.add(new MineRound(wallFeet, List.of(new MineRound.Gallery(side, main)), false));

        for (int row = BRANCH_EVERY; row + 1 <= main; row += BRANCH_EVERY) {
            ColonyPos feet = new ColonyPos(wallFeet.x() + side.offsetX() * row, wallFeet.y(),
                    wallFeet.z() + side.offsetZ() * row);
            List<MineRound.Gallery> branches = new ArrayList<>();
            for (Side branch : new Side[] {side.clockwise(), side.clockwise().opposite()}) {
                int length = reach(feet, new MineRound.Gallery(branch, BRANCH_LENGTH), allowed);
                if (length >= 2) {
                    branches.add(new MineRound.Gallery(branch, length));
                }
            }
            if (!branches.isEmpty()) {
                pieces.add(new MineRound(feet, branches, false));
            }
        }

        return List.copyOf(pieces);
    }

    /**
     * De onde sai o corredor número {@code generation} desta parede: o primeiro (0), da parede; os seguintes, do fim do
     * corredor inteiro de antes (Regra 606).
     */
    public static ColonyPos startOf(ColonyPos wallFeet, Side side, int generation) {
        int ahead = MAIN_LENGTH * generation;
        return new ColonyPos(wallFeet.x() + side.offsetX() * ahead, wallFeet.y(), wallFeet.z() + side.offsetZ() * ahead);
    }

    /** Os pés das peças de uma espinha: a parede e cada ponto de galeria do corredor, na ordem de cavar. */
    public static List<ColonyPos> pieceFeet(ColonyPos wallFeet, Side side) {
        List<ColonyPos> feet = new ArrayList<>();
        feet.add(wallFeet);
        for (int row = BRANCH_EVERY; row + 1 <= MAIN_LENGTH; row += BRANCH_EVERY) {
            feet.add(new ColonyPos(wallFeet.x() + side.offsetX() * row, wallFeet.y(),
                    wallFeet.z() + side.offsetZ() * row));
        }
        return List.copyOf(feet);
    }

    private static int reach(ColonyPos feet, MineRound.Gallery gallery, RowCheck allowed) {
        int length = 0;
        for (int row = 1; row <= gallery.length() && allowed.allows(feet, gallery, row); row++) {
            length = row;
        }
        return length;
    }
}
