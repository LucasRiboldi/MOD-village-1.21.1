package com.villagecolony.core.construction.model;

import java.util.OptionalInt;

/**
 * O terreno como o traçado de caminho o enxerga — Regra 123. Puro: quem lê o mundo é o lado Fabric.
 */
public interface PathTerrain {

    /**
     * A altura do chão natural da coluna — o y do bloco sólido de cima, em que se pisa — perto de
     * {@code nearY}. Vazio quando a coluna não tem chão que sirva: água, lava, ou fora do que se pode ler.
     */
    OptionalInt groundY(int x, int z, int nearY);

    /** A coluna não pode receber caminho: obra, curral, lote reservado, construção. */
    boolean blocked(int x, int z);

    /**
     * Por que a coluna está bloqueada, para o log da entrada solta: "B" e uma letra do motivo quando quem lê o mundo sabe
     * (Regra 367).
     */
    default String blockedWhy(int x, int z) {
        return "B";
    }

    /**
     * A coluna está dentro da caixa de uma construção. A linha da entrada que nasce ali dentro sai da caixa por essas
     * colunas, e só por elas (Regra 223); nenhuma outra linha as atravessa.
     */
    default boolean insideABuilding(int x, int z) {
        return false;
    }

    /** O calçador calça esta coluna; o chão original da vila que ele recusa é só passagem da linha (Regra 437). */
    default boolean takesPaving(int x, int z) {
        return true;
    }

    /**
     * O caminho pode passar nesta coluna com o piso em {@code floorY}, tirando o que está acima: só árvore e chão
     * natural, e sem morro por cima — Regra 178.
     */
    default boolean canCut(int x, int z, int floorY) {
        return false;
    }

    /** O calçador consegue baixar em um bloco este trecho de encosta (Regra 574). */
    default boolean canCutRoadStep(int x, int z, int floorY) {
        return false;
    }
}
