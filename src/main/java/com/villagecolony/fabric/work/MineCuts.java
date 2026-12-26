package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.service.MineRecovery;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.integration.MineLighting;
import com.villagecolony.fabric.integration.MineMouth;
import com.villagecolony.fabric.integration.OreVein;
import com.villagecolony.fabric.integration.RingSweep;
import com.villagecolony.fabric.integration.SnapshotHistory;
import com.villagecolony.fabric.integration.StonePatch;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * A próxima pedra a cortar na mina, na ordem da escada, das salas e da galeria — separado de
 * {@link MineDigging} em 2026-09-24, quando ele passou de 500 linhas. Os
 * comentários vieram junto sem mudança.
 */
public final class MineCuts {

    private static final String STAIR_FLUID = "mine stair fluid";

    private MineCuts() {
    }

    /**
     * A primeira posição desta passagem que valha a picareta.
     *
     * <p>As já abertas são puladas de graça, e as impossíveis contam para
     * a curva da galeria.
     */
    static Optional<BlockPos> nextCut(
            ServerWorld world, UUID workerId, Mine mine, MineArm arm, boolean oneStair) {
        MineFrontier.findTheFrontier(world, mine, arm);

        // De onde ele vem: a pedra só serve se tiver lugar de pé que ele alcance (E1).
        net.minecraft.entity.Entity body = world.getEntity(workerId);
        BlockPos miner = body != null ? body.getBlockPos() : null;

        MineStairCrossing crossing = new MineStairCrossing(world, mine);
        try {
            return nextCut(world, workerId, mine, arm, oneStair, miner, crossing);
        } finally {
            crossing.log();
        }
    }

    private static Optional<BlockPos> nextCut(ServerWorld world, UUID workerId, Mine mine, MineArm arm, boolean oneStair,
            @org.jspecify.annotations.Nullable BlockPos miner, MineStairCrossing crossing) {
        boolean verifiedExit = mine.graph().rampSource().isPresent();
        for (int look = 0; look < MineDigging.CUTS_PER_SEARCH; look++) {
            // Regra 423: a escada vem antes de tudo — o conserto e o patamar da dobra que o lance já passou.
            Optional<BlockPos> stair = MineStairKeeper.next(world, mine, arm);
            if (stair.isPresent()) {
                return stair;
            }
            Optional<BlockPos> round = MineRounds.next(world, mine, arm);
            if (round.isPresent()) {
                return round;
            }
            if (arm.reachedTheEndOfTheArm()) {
                // <b>O teto de raio do autor</b> — 2026-09-04: "o mineiro
                // deve priorizar o perímetro da vila". Ver MineShaft.ARM.
                //
                // O ramal acaba aqui, e não vira: virar era o jeito de um
                // cursor só visitar os quatro rumos em sequência. Agora
                // cada rumo é de um mineiro, e quem troca é ele.
                arm.finish();

                break;
            }

            int cursor = arm.cut();
            BlockPos at = MinecraftTypeAdapter.toBlockPos(arm.nextPosition());
            if (verifiedExit && !MineExit.panelIsSafe(world, arm.shaft(),
                    cursor - cursor % MineShaft.STAIR_STEP_BLOCKS)) {
                arm.holdPosition();
                return Optional.empty();
            }

            if (!verifiedExit && MineMouth.isPortalBlock(
                    MinecraftTypeAdapter.toBlockPos(mine.entry()),
                    MinecraftTypeAdapter.toDirection(mine.shaft().descent()),
                    at)) {
                continue;
            }

            if (MineRoute.protects(mine, at) || WaterMineAccess.protects(world, mine, at)) {
                // A escada selada é passagem, não frente de escavação. A
                // mesma exclusão também entra no recuo e no veio.
                continue;
            }

            if (!world.isInBuildLimit(at)) {
                arm.finish();

                break;
            }

            BlockState state = world.getBlockState(at);

            boolean floodedStair = oneStair && MineGraph.isStairCut(arm.shaft(), cursor)
                    && !state.getFluidState().isEmpty();
            if (!floodedStair && MineRock.isOpenSpace(world, at, state)) {
                // Já aberto, ou água e lava. Nenhum dos dois se cava.
                //
                // <b>E a tocha da própria mina</b> — 2026-08-28. Uma
                // posição com luz é espaço aberto, não rocha: sem isto
                // o mineiro cavaria a luz que acabou de pôr, que é o
                // defeito do lampião no primeiro degrau de 08-27 de
                // volta pela porta da frente.
                //
                // <b>E o degrau que o jogador construiu</b> — 2026-09-05.
                // A lista mora no isOpenSpace, que é a mesma que o
                // isStillClosed usa: recuo do cursor e escolha do alvo
                // não podem discordar.
                //
                // O vão que já era caverna ganha a casca antes de o mineiro seguir (Regra 748).
                crossing.close(arm.shaft(), cursor, at);
                continue;
            }

            if (state.getHardness(world, at) < 0
                    || BlockProtection.isVillageOriginal(world, at)
                    || BlockProtection.isColonyBuilt(at)) {

                // Bedrock, casa da vila, casa da colônia. A Regra 3 e o impossível, pela mesma porta.
                if (hitUndiggable(arm, workerId, "something it cannot dig")) {
                    break;
                }

                continue;
            }

            boolean sealedStair = false;
            if (floodedStair || MineFlooding.holdsBackFluid(world, at)) {
                // <b>Pedra que segura líquido fica</b> — pedido do autor,
                // 2026-09-25: "não deixar o mineiro quebrar o bloco que tem
                // líquido atrás". Conta para a curva como o bedrock: a
                // galeria contorna a nascente em vez de abri-la.
                if (oneStair && (MineGraph.isStairCut(arm.shaft(), cursor)
                        || arm.cut() <= arm.shaft().carved() + arm.shaft().landingBlocks())) {
                    // Regras 421 e 423: a escada única não desvia de lado; veda a nascente e segue, só espera o que
                    // não seca.
                    sealedStair = MineStairSeal.dryUp(world, mine, at);
                }
                if (sealedStair) {
                    state = world.getBlockState(at);
                } else if (oneStair && (MineGraph.isStairCut(arm.shaft(), cursor)
                        || arm.cut() <= arm.shaft().carved() + arm.shaft().landingBlocks())) {
                    arm.holdPosition();
                    MineStairBypass.waitAt(world, mine, arm.shaft(), cursor, at);
                    // Regra 405: o log diz qual líquido e onde.
                    String fluid = (floodedStair ? Optional.of(at) : MineFlooding.fluidBeside(world, at))
                            .map(source -> net.minecraft.registry.Registries.FLUID
                                    .getId(world.getFluidState(source).getFluid()).getPath() + " at " + source.toShortString())
                            .orElse("fluid");
                    if (IdleLog.record(mine.colonyId(), STAIR_FLUID, IdleReason.NO_TARGET,
                            "the only stair is waiting at " + at.toShortString() + " (holds back " + fluid + ")")) {
                        ActionJournal.action(workerId, "STAIR_BLOCKED", "stone", 0, at, "holds back " + fluid);
                        SnapshotHistory.remember(mine.colonyId(), "VC_MINE_STAIR_BLOCKED tick=" + world.getTime()
                                + " at=" + at.toShortString() + " reason=fluid source=" + fluid.replace(' ', '_'));
                    }
                    return Optional.empty();
                }
                if (!sealedStair) {
                    if (hitUndiggable(arm, workerId, "stone that holds back water or lava")) {
                        break;
                    }

                    continue;
                }
            }

            if (sealedStair && MineRock.isOpenSpace(world, at, state)) {
                // A vedação tirou a água da própria escada: a célula já está aberta.
                continue;
            }

            IdleLog.clear(mine.colonyId(), STAIR_FLUID);
            if (MineVein.nowhereToStand(world, at)) {
                // Abre o lugar de pé ao lado e volta a esta pedra — ADR-038 P6.
                Optional<BlockPos> room = MineVein.roomBeside(world, mine, at);

                if (room.isPresent()) {
                    arm.holdPosition();

                    return room;
                }

                // <b>Emparedada: não há vizinho onde um aldeão caiba</b> —
                // 2026-09-02. O approachTo devolve a própria pedra quando
                // não acha lugar de ficar de pé, e o javadoc dele
                // delegava o caso ao guarda de travamento. A sessão das
                // 21:44 mostrou o preço: seis vezes a mesma frase — "the
                // place to stand is the stone itself (no free neighbour
                // to stand on)" —, dois minutos de expediente cada, e
                // zero pedra em dezessete minutos.
                //
                // Impossível de trabalhar é impossível, e vai pela mesma
                // porta do bedrock: conta para a curva, e a galeria
                // contorna o vão em vez de mirar para dentro dele.
                if (verifiedExit) {
                    arm.holdPosition();
                    return Optional.empty();
                }
                if (hitUndiggable(arm, workerId, "stone with nowhere to stand")) {
                    break;
                }

                continue;
            }

            // <b>Lugar de pé só acima do degrau dele, e ele ao lado</b> — E1,
            // 2026-10-08: caverna embaixo da galeria, o único lugar de pé em cima
            // da rocha. Vai pela porta da pedra inalcançável, que conta para a curva.
            boolean tooHigh = MiningTarget.quick(world, at, miner).rejection()
                    == MiningTarget.Rejection.TOO_HIGH;

            // Regra 348: o que tem solto pendurado em cima fica fora da escolha até o solto sair; a marca de recusa
            // não basta, porque cavar a pedra vizinha a apaga (MineMarks.dug).
            if (tooHigh || MineMarks.isOutOfReach(world, at) || MineSettling.looseAbove(world, at)) {
                // <b>Já cobrou o preço e não foi alcançada</b> — E44,
                // 2026-09-10. Um mineiro andou os 2.400 tiques de
                // expediente até aqui e não chegou; enquanto o prazo
                // corre, a picareta vai adiante em vez de o ramal inteiro
                // parar nesta pedra e os dois mineiros se revezarem nela.
                //
                // <b>Conta para a curva</b>, e é a defesa que a lição de
                // 2026-08-27 exige: se a galeria toda for inalcançável,
                // pular uma a uma marcharia pela ordem de cavar com o
                // mundo intacto, que é exatamente o defeito que o
                // MineTrouble.couldNotReach existe para impedir. Contando, o ramal
                // acaba depois de MineDigging.BLOCKED_BEFORE_TURNING recusas e a mina
                // desce um nível — que é resposta, e não marcha.
                if (verifiedExit) {
                    arm.holdPosition();
                    return Optional.empty();
                }
                if (hitUndiggable(arm, workerId, "stone it cannot reach")) {
                    break;
                }

                continue;
            }

            // <b>E aqui NÃO se zera a curva</b> — 2026-09-11. Esta linha
            // era {@code arm.digging()}, e ela zerava a contagem de
            // recusas ao <i>servir</i> a pedra, não ao quebrá-la. É a
            // razão de a curva nunca virar: o cursor pulava as marcadas
            // contando 1, 2, 3, achava a primeira sem marca, zerava, e o
            // mineiro ia falhar nela. Na passagem seguinte a conta
            // recomeçava do zero, e assim para sempre — a sessão de
            // 2026-09-11 às 00:04 mostrou nove desistências em oito
            // minutos sem um único "went one level deeper", e a colônia
            // respondendo "no miner branch work" cinco vezes.
            //
            // Quem zera agora é a picareta, de dentro do MinerWork,
            // quando o bloco de verdade sai do mundo. Ver MineTrouble.pickaxeTook.

            // O minério da parede vem antes da parede — 2026-08-21. Um
            // túnel de dois blocos de altura mostra o que está colado
            // nele, e passar direto era o mineiro trazendo pedregulho de
            // uma galeria cheia de carvão.
            Optional<BlockPos> ore = OreVein.isOre(state)
                    ? Optional.of(at)
                    : OreVein.beside(world, at);
            ore = ore.filter(candidate -> MineRock.isDiggableRock(world, mine, candidate));

            // <b>E o minério da parede também precisa ter onde se ficar de
            // pé</b> — 2026-09-03. A guarda de emparedada acima conferia a
            // posição do túnel e devolvia <b>outro bloco</b>: o minério
            // colado nela, que nunca passou por conferência nenhuma. A
            // colônia mira o carvão dentro da rocha, o approachTo devolve
            // "o próprio minério", o mineiro anda para dentro da parede, e
            // dois minutos depois o guarda de travamento devolve a tarefa.
            //
            // É exatamente o defeito que 09-02 fechou, vazando pela porta
            // do minério — e pela pior delas, porque é o minério que
            // justifica a galeria existir.
            //
            // Sem lugar de onde bater, a parede vale mais que o minério
            // atrás dela: devolve-se a posição do túnel, que já passou pela
            // guarda. O veio NÃO é lembrado — lembrar um minério
            // inalcançável é o que faz o MineVein.followingTheVein reservi-lo para
            // sempre. Aberto o túnel, a passagem seguinte o reencontra, e
            // aí com lugar de onde bater.
            // <b>E a marca do minério da parede vale aqui</b> — 2026-09-15.
            // O autor viu em jogo: <i>"os mineiros estavam parados no fundo
            // da mina em local que não chegaram escavando"</i>, e o log
            // mostrou a mesma pedra servida três vezes em dois minutos —
            // 665,32,-2866, com 6.000 tiques de castigo já escritos na
            // primeira desistência, e o mineiro demitido do ofício na
            // terceira.
            //
            // O furo era de porta, não de marca: a guarda do E44 acima
            // pergunta pelo `at`, que é a posição do TÚNEL. O minério
            // colado nela sai por esta linha, e só passava pelo
            // MineVein.nowhereToStand — de modo que o giveUp escrevia a marca e
            // ninguém a lia. Enquanto o prazo corre, a picareta vai
            // adiante, como já vai para a posição do túnel.
            //
            // Devolve o `at` em vez de pular a passagem inteira: a parede
            // ainda vale a picareta, e abri-la é justamente o que dá ao
            // minério um lado de onde se alcance — a mesma saída que o
            // ramo do `nowhereToStand` escolhe, e pelo mesmo motivo.
            if (ore.isEmpty()
                    || (!ore.get().equals(at)
                            && (MineVein.nowhereToStand(world, ore.get())
                                    || MineFlooding.holdsBackFluid(world, ore.get())
                                    || MineMarks.isOutOfReach(world, ore.get())))) {

                return Optional.of(at);
            }

            MineVein.startVein(arm, MinecraftTypeAdapter.toColonyPos(ore.get()));

            if (!ore.get().equals(at)) {
                // A posição do túnel não foi cavada, e não pode ser
                // perdida: sem isto o cursor passaria por cima dela e o
                // túnel ficaria com um bloco no meio para sempre.
                arm.holdPosition();
            }

            return ore;
        }

        return Optional.empty();
    }

    /**
     * O cursor achou uma pedra impossível de cavar ou de alcançar: conta para a curva do ramal e diz
     * se ele deve <b>parar</b> ({@code true}, o ramal vira/desce) ou seguir para a próxima posição
     * ({@code false}). Extraído dos quatro ramos idênticos de {@link #nextCut} em 2026-10-15 (F3 do
     * plano), sem mudar a contagem: bedrock, fluido retido, emparedada e inalcançável vão todos pela
     * mesma porta — a defesa de 2026-08-27, que acaba o ramal após {@link MineDigging#BLOCKED_BEFORE_TURNING}
     * recusas em vez de marchar pela ordem de cavar com o mundo intacto.
     */
    private static boolean hitUndiggable(MineArm arm, UUID workerId, String reason) {
        if (arm.blockedAgain(MineDigging.BLOCKED_BEFORE_TURNING)) {
            VillageColonyMod.LOGGER.info("Miner {} hit {} - the branch ends here", workerId, reason);

            return true;
        }

        return false;
    }

    /**
     * Para que lado esta colônia abre a mina.
     *
     * <p>Sai do identificador da colônia, e é de propósito: duas colônias
     * vizinhas cavam para lados diferentes. Desde que a mina é gravada
     * isto virou redundância — e continua valendo a pena: save perdido, a
     * mina nova abre para o mesmo lado da antiga.
     */
    static Side sideOf(UUID colonyId) {
        // Tabela escrita à mão, e não Side.values(): reordenar o enum não
        // pode mudar o lado da mina de uma colônia que já existe.
        return switch (Math.floorMod(colonyId.hashCode(), 4)) {
            case 0 -> Side.NORTH;
            case 1 -> Side.SOUTH;
            case 2 -> Side.EAST;
            default -> Side.WEST;
        };
    }
}
