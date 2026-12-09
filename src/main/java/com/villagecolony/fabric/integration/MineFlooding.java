package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * A picareta abriu um veio de água — 2026-09-03.
 *
 * <p><b>Decisão do autor:</b> <i>"quando quebrar uma pedra e sair água
 * por ali ele deve rapidamente colocar um bloco no lugar para encerrar o
 * fluxo da água e seguir por outro caminho"</i>.
 *
 * <p>É o que um jogador faz, e pelo mesmo motivo. Sem isto a galeria
 * inunda: a água corre pelo túnel aberto, desce a escada, e a mina passa
 * a ser um lugar onde o aldeão não fica de pé — {@code standable} pede
 * dois blocos livres sobre bloco sólido, e coluna de água não é livre
 * para quem anda. A mina não fica difícil; ela deixa de existir, e o
 * mineiro passa a devolver tarefa em toda passagem.
 *
 * <p>Com lava é pior que perder a mina: {@code BlockBreakTime} não sabe
 * de dano, o aldeão anda até a pedra pelo caminho mais curto, e o
 * caminho mais curto atravessa o que o matou.
 *
 * <p><b>Onde o bloco vai.</b> Não na pedra recém-cavada — isso seria
 * desfazer o trabalho e recomeçá-lo na passagem seguinte, para sempre. Vai
 * <b>na face de onde o líquido vem</b>, que é a mesma escolha do jogador:
 * tapa-se o buraco, e a água que já entrou escorre sozinha por não ter
 * mais nascente.
 *
 * <p><b>E não se lembra de nada.</b> A vedação não é gravada, e é de
 * propósito — a mesma escolha do baú da boca e da frente da galeria, que
 * são lidos do mundo. Se a ordem de cavar voltar a passar por aqui, ele
 * cava a vedação, a água volta, ele veda de novo e a galeria vira de
 * novo: cada volta custa uma picareta e uma curva, e quatro curvas descem
 * um nível. Um laço que se resolve descendo é um laço que se fecha —
 * caro seria o contrário, gravar posição de bloco no save para um caso
 * que o mundo já sabe responder.
 */
public final class MineFlooding {

    // O que se põe no buraco: a pedra do bioma (MineFill — arenito no deserto,
    // pedregulho no resto). Sólida e sem estado a acertar: bloco com orientação
    // ou com apoio traria a discussão que a tocha de parede trouxe em 2026-08-27.

    private MineFlooding() {
    }

    /**
     * Se esta pedra segura líquido — pedido do autor, 2026-09-25: "não deixar
     * o mineiro quebrar o bloco que tem líquido atrás".
     *
     * <p>As seis faces, as mesmas que o {@link #seal} olha depois: a pedra que
     * passa aqui não abre nascente nenhuma. Toda porta por onde uma pedra vira
     * alvo do mineiro pergunta isto antes — o cursor da galeria, o minério da
     * parede, o veio, a pedra de superfície, a areia —, e o {@code MinerHands}
     * pergunta de novo antes da primeira batida, porque a água anda.
     *
     * <p>A vedação continua valendo como rede: areia que cai e líquido que
     * chega depois da escolha ainda passam por ela.
     */
    public static boolean holdsBackFluid(ServerWorld world, BlockPos stone) {
        return fluidBeside(world, stone).isPresent();
    }

    /** O primeiro bloco com líquido encostado nesta pedra, para o log dizer onde ele está (Regra 405). */
    public static java.util.Optional<BlockPos> fluidBeside(ServerWorld world, BlockPos stone) {
        for (Direction face : Direction.values()) {
            if (!world.getFluidState(stone.offset(face)).isEmpty()) {
                return java.util.Optional.of(stone.offset(face));
            }
        }

        return java.util.Optional.empty();
    }

    /** Se esta posição é célula planejada de alguma mina: escada, salão ou ramal, aberta ou por abrir. */
    public static boolean isPassage(BlockPos at) {
        ColonyPos cell = MinecraftTypeAdapter.toColonyPos(at);

        for (com.villagecolony.core.construction.model.Mine mine : VillageColonyMod.MINES.all()) {
            if (mine.plannedCells().contains(cell)
                    || mine.graph().rounds().stream().anyMatch(round -> round.contains(cell))) {
                return true;
            }
        }

        return false;
    }

    /**
     * Tapa as nascentes que a picareta acabou de abrir nesta posição.
     *
     * <p>As seis faces, e só elas: é o que se vê da pedra que saiu. O
     * líquido a dois blocos daqui não entrou por este buraco, e tapá-lo
     * seria o mineiro cimentando o lago inteiro.
     *
     * <p><b>A Regra 3 vale aqui como vale para a picareta</b>, e é o
     * mesmo argumento do {@code OreVein.beside}: o que é da vila gerada e
     * o que é da colônia não se toca. Água dentro do poço da vila é dela.
     *
     * @param dug a posição de onde o bloco saiu
     * @return quantas faces foram tapadas — zero quando não havia líquido
     */
    public static int seal(ServerWorld world, BlockPos dug) {
        int sealed = 0;

        for (Direction face : Direction.values()) {
            BlockPos at = dug.offset(face);

            if (!world.isInBuildLimit(at)) {
                continue;
            }

            if (world.getBlockState(at).getFluidState().isEmpty()) {
                continue;
            }

            if (BlockProtection.isVillageOriginal(world, at)
                    || BlockProtection.isColonyBuilt(at)) {
                continue;
            }

            // A água que entrou na escada ou no salão sai, e a passagem fica aberta: tapar ali fechava a
            // escada de volta. O que tapa a fonte é a face de fora, que não é passagem.
            if (isPassage(at)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
                continue;
            }

            world.setBlockState(at, com.villagecolony.fabric.world.MineFill.fillAt(world, at));

            sealed++;
        }

        if (sealed > 0) {
            VillageColonyMod.LOGGER.info(
                    "The mine sealed {} face(s) at {} — the pick opened a flow",
                    sealed,
                    dug.toShortString());
        }

        return sealed;
    }
}
