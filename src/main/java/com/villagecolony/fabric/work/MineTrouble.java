package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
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
import com.villagecolony.fabric.integration.StonePatch;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Quando a mina não deixa trabalhar: pedra inalcançável, veio de água, picareta que não tirou nada, e o rumo novo ou a culpa na boca — separado de
 * {@link MineDigging} em 2026-09-24, quando ele passou de 500 linhas. Os
 * comentários vieram junto sem mudança.
 */
public final class MineTrouble {

    private MineTrouble() {
    }

    /**
     * O mineiro desistiu desta pedra — 2026-08-27.
     *
     * <p>Devolve a posição ao cursor da galeria, quando ela é de lá.
     * Sem isto o cursor passava por cima dela: o mod marchava pela ordem
     * de cavar enquanto o mundo continuava rocha maciça, e três sessões
     * seguidas terminaram com zero blocos e a galeria intacta.
     *
     * <p>Silencioso quando a pedra não era do túnel — veio, areia, ou a
     * posição que o outro mineiro já ultrapassou. Ver
     * {@link MineArm#holdPositionAt}.
     */
    public static void couldNotReach(UUID colonyId, BlockPos stone) {
        VillageColonyMod.MINES.inColony(colonyId).forEach(mine -> {
            ColonyPos at = MinecraftTypeAdapter.toColonyPos(stone);

            // <b>Perguntado aos quatro ramais</b> — 2026-09-04, e sem
            // saber qual foi. O holdPositionAt já se defende: ele só
            // recua o cursor que acabou de entregar <b>esta</b> posição,
            // e os outros três respondem não. Era essa mesma guarda que
            // impedia dois mineiros na mesma escada de recuarem o cursor
            // duas vezes por um bloco.
            boolean kept = false;
            boolean dropped = false;

            for (MineArm arm : mine.arms()) {
                kept |= arm.holdPositionAt(at);

                if (arm.vein().filter(at::equals).isPresent()) {
                    arm.veinExhausted();

                    dropped = true;
                }
            }

            if (kept) {
                VillageColonyMod.LOGGER.info(
                        "The gallery keeps its place at {} — it was not dug",
                        stone.toShortString());
            }

            // <b>E a veia se larga</b> — 2026-09-03. O javadoc acima diz
            // que este método é silencioso quando a pedra é do veio, e
            // era: o cursor do túnel recuava e a veia ficava.
            //
            // Só que a veia mora no Mine, que é da colônia, e o
            // MineVein.followingTheVein roda ANTES do túnel a cada passagem. Um
            // minério que o mineiro não alcançou era servido de volta na
            // passagem seguinte, ao mesmo mineiro e ao que herdasse a
            // escada pelo MineClaims.stepAside — um laço fechado, sem
            // saída, para a colônia inteira.
            //
            // A guarda do MineVein.followingTheVein evita quase todos os casos na
            // entrada; esta é a que fecha o resto, porque nem toda
            // desistência é por falta de lugar: chunk descarregado,
            // caminho que a navegação não traçou, o jogador tapando o
            // buraco. Desistir da veia devolve o mineiro ao túnel, que é
            // contínuo por construção.
            if (dropped) {
                VillageColonyMod.LOGGER.info(
                        "The vein at {} is dropped — the miner could not reach it",
                        stone.toShortString());
            }
        });
    }

    /**
     * A picareta abriu um veio de água, e a galeria vira — 2026-09-03.
     *
     * <p><b>Decisão do autor:</b> <i>"colocar um bloco no lugar para
     * encerrar o fluxo da água e seguir por outro caminho"</i>. O bloco é
     * do {@link MineFlooding}; a outra metade — <i>seguir por outro
     * caminho</i> — é esta.
     *
     * <p>Vai pela mesma porta do bedrock e da pedra sem onde pisar, que é
     * a frase do autor de 2026-08-21: <i>sempre que encontrar uma barreira
     * que impeça de realizar estas ações ele começa a recolher para outro
     * lado</i>. Um lençol de água é exatamente isso — a diferença é que
     * esta barreira <b>persegue</b> quem a ignora, porque escorre.
     *
     * <p><b>Vira na hora, e não depois de oito recusas.</b> O
     * {@code blockedAgain} existe para não virar a galeria por causa de um
     * bloco duro solto no meio do caminho; água não é solta. Insistir na
     * mesma direção é cavar de volta para dentro do lençol, e o preço de
     * errar é a mina inundada.
     */
    public static void flooded(UUID colonyId, UUID workerId, BlockPos at) {
        // Quem alarga o nível não tem ramal para encerrar (Regra 193).
        if (MineClaims.armAlreadyHeld(MineWorkSites.idOf(colonyId, workerId), workerId).isEmpty()) {
            return;
        }

        MineWorkSites.forWorker(colonyId, workerId).ifPresent(mine -> {
            // <b>O ramal de quem cavou</b> — 2026-09-04. A água é do
            // lugar em que a picareta bateu, e só aquele rumo entra nela;
            // encerrar os quatro tiraria três mineiros de frentes que
            // estão secas.
            OptionalInt claimed =
                    MineClaims.claimArm(mine.id(), workerId, mine.branchesOpenNow());

            if (claimed.isEmpty()) {
                return;
            }

            mine.arm(claimed.getAsInt()).finish();

            MineClaims.releaseArm(mine.id(), workerId);

            mine.deepenIfEveryArmIsDone();

            VillageColonyMod.LOGGER.info(
                    "The branch turns away from the water at {}", at.toShortString());
        });
    }

    /**
     * A mina girou em falso: troca a hélice, ou a boca — E45, 2026-09-16.
     *
     * <p><b>A decisão do autor, 2026-09-16:</b> girar primeiro, mudar a
     * boca só quando as quatro hélices falharem. Girar é barato e reusa
     * {@code MineShaft.rerouted()}, que já existe para o fundo da mina;
     * trocar a boca abandona o poço iniciado, e isso se paga só depois de
     * o rumo estar descartado.
     *
     * <p><b>O laço que isto fecha.</b> Com a boca emparedada, o ramal
     * fechava em oito recusas, era solto, e a passagem seguinte o servia
     * no mesmo cursor: 17.518 vezes em trinta e um minutos, dez por
     * segundo, sem uma pedra sair do mundo. Nenhum guarda pegava porque
     * todos eram zerados pelo próprio caminho de falha — ver
     * {@code Mine.turnsWithoutAPickaxe}.
     *
     * <p><b>E sem boca nova a mina fica onde está.</b> Esquecer a mina
     * sem ter onde recriá-la deixaria a colônia sem mina nenhuma e sem
     * nada dizendo por quê; o mineiro cai no {@code exposedStone}, que é
     * a rede de segurança que já existe, e a passagem seguinte tenta de
     * novo.
     */
    static void rerouteOrBlameTheMouth(
            ServerWorld world, UUID colonyId, Mine mine, BlockPos center) {

        // A decisão é pura e mora em MineRecovery — decisão 3B,
        // 2026-09-24. Este método só executa o efeito que ela escolheu:
        // MineDigging é quem tem o ServerWorld e a MineSite, não quem
        // decide se ainda vale girar a hélice.
        MineRecovery.Decision decision = MineRecovery.recover(mine);

        if (decision == MineRecovery.Decision.NO_ACTION) {
            // O guarda que chama este método já testou turnedWithoutAPickaxe(),
            // então isto nunca deveria acontecer — mas nada aqui edita o
            // mundo, e uma decisão inesperada não pode travar a mina.
            return;
        }

        if (decision == MineRecovery.Decision.REROUTE) {
            MineShaft before = mine.shaft();

            mine.reroute();

            VillageColonyMod.LOGGER.info(
                    "Mine {} turned in place {} times without a pickaxe — turning the helix"
                            + " from {} to {} (helix {} of {})",
                    colonyId,
                    Mine.TURNS_BEFORE_REROUTING,
                    before.descent(),
                    mine.shaft().descent(),
                    mine.helicesTried(),
                    Mine.HELICES_BEFORE_BLAMING_THE_MOUTH);

            return;
        }

        // Antes de culpar a boca, um ramal novo; boca nova só quando nada mais resta (Regra 182).
        if (!MineBranches.mayOpenNewMouth(mine.id())
                && (MineBranches.expand(world, colonyId, mine) || !MineBranches.mayOpenNewMouth(mine.id()))) {
            return;
        }

        if (mine.camp().isPresent()) {
            return;
        }
        Side descent = MineCuts.sideOf(colonyId);

        // Com a caixa medida, a boca nova também nasce na faixa da borda, longe da
        // velha (Regra 53); sem caixa, a busca em volta do centro de sempre.
        Optional<MineEdge.Choice> edge = MineEdge.inside(
                world, colonyId, center, MinecraftTypeAdapter.toBlockPos(mine.entry()));

        if (edge.isPresent()) {
            descent = edge.get().side();
        }

        Optional<BlockPos> mouth = edge.isPresent()
                ? Optional.of(edge.get().mouth())
                : MineEdge.boxOf(colonyId).isPresent() ? Optional.empty() : MineSite.mouthOf(world, center, descent);

        if (mouth.isEmpty()) {
            VillageColonyMod.LOGGER.warn(
                    "Mine {} tried all {} helices and found no better mouth within {} blocks"
                            + " of {} — the old mine stays",
                    colonyId,
                    Mine.HELICES_BEFORE_BLAMING_THE_MOUTH,
                    MineSite.distance(),
                    center.toShortString());

            return;
        }

        if (!walkableFromTheVillage(world, colonyId, mouth.get())) {
            return;
        }

        VillageColonyMod.LOGGER.info(
                "Mine {} tried all {} helices without a pickaxe — the mouth is the problem,"
                        + " and the mine starts over at {}",
                colonyId,
                Mine.HELICES_BEFORE_BLAMING_THE_MOUTH,
                mouth.get().toShortString());

        MineBranches.clear(mine.id());

        Mine replacement = VillageColonyMod.MINES.replace(
                mine,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth.get()), descent));

        MineFurnishing.furnishAndLight(world, replacement);
    }

    /**
     * Se a boca nova se alcança a pé desde a vila ({@link ReachMap#reachesOnFoot}) — decisão do autor de
     * 2026-10-22: no deserto a mina se mudou para uma boca na duna cuja entrada ninguém alcançava, e os
     * dois mineiros passaram a sessão encalhados. Sem alcance, a mina fica onde está.
     */
    static boolean walkableFromTheVillage(ServerWorld world, UUID colonyId, BlockPos mouth) {
        boolean walkable = VillageColonyMod.COLONIES.find(colonyId)
                .map(colony -> ReachMap.reachesOnFoot(world, colony, mouth))
                .orElse(true);

        if (!walkable) {
            VillageColonyMod.LOGGER.info(
                    "Mine {} keeps its place — the new mouth at {} cannot be reached on foot from the village",
                    colonyId.toString().substring(0, 8), mouth.toShortString());
        }

        return walkable;
    }

    /**
     * A escada do nível fechou antes do salão — ADR-037 M1: gira a hélice em
     * vez de contar o nível como feito. Esgotadas as hélices, quem chama trata
     * como fundo.
     */
    public static void rerouteBlockedStair(UUID colonyId, Mine mine) {
        MineShaft before = mine.shaft();

        mine.reroute();

        VillageColonyMod.LOGGER.info(
                "Mine {} closed its stair before the hall — turning the helix from {} to {} (helix {} of {})"
                        + " instead of going one level deeper",
                colonyId.toString().substring(0, 8), before.descent(), mine.shaft().descent(),
                mine.helicesTried(), Mine.HELICES_BEFORE_BLAMING_THE_MOUTH);
    }

    /**
     * A escada do topo fechou antes do salão — Regra 348: a mina não gira a escada nem abre outra; a cada
     * {@link MineBottomRetry#RETRY_TICKS} tiques os ramais recomeçam na mesma escada, que sai dos três blocos sob o
     * arco.
     */
    static void retryTheStair(UUID colonyId, Mine mine, long now) {
        if (!MineBottomRetry.isDue(mine.id(), now)) {
            return;
        }

        MineBottomRetry.defer(mine.id(), now);
        mine.retryTheStair();

        VillageColonyMod.LOGGER.info("Mine {} closed its stair before the hall — it keeps its one stair under the arch"
                        + " and tries it again", colonyId.toString().substring(0, 8));
    }

    /**
     * No fundo do mundo a mina não para: anda para longe do centro da vila e
     * sobe em rampa até a altura do centro — ADR-036 item 17.
     *
     * @return se virou rampa; a rampa já feita, ou sem altura para subir, não
     */
    public static boolean climbOutAtBottom(UUID colonyId, Mine mine, BlockPos center) {
        if (mine.camp().isPresent() || mine.shaft().isRamp()) {
            return false;
        }

        ColonyPos floor = mine.shaft().hallFloor();
        int steps = Math.min(MAX_RAMP_STEPS, center.getY() - floor.y());

        if (steps <= 0) {
            return false;
        }

        Side away = Side.awayFrom(MinecraftTypeAdapter.toColonyPos(center), floor, mine.shaft().descent());

        mine.climbOut(floor, away, steps);

        VillageColonyMod.LOGGER.info("Mine {} reached the world bottom and climbs out {} — a ramp of {} steps from {}",
                colonyId, away, steps, MinecraftTypeAdapter.toBlockPos(floor).toShortString());

        return true;
    }

    /** O teto da rampa: a altura do mundo inteiro, de rocha-mãe ao céu. */
    static final int MAX_RAMP_STEPS = 384;

    /**
     * O fundo não reaproveita a mesma abertura: em vila fundada na água,
     * tenta antes a descida selada; nos demais casos o ciclo começa no lado
     * oposto da vila — ou, depois da rampa, no lado para onde ela subiu.
     */
    public static boolean abandonAtBottom(
            ServerWorld world, UUID colonyId, Mine mine, BlockPos center) {

        if (mine.camp().isPresent() || !MineBranches.mayOpenNewMouth(mine.id())) {
            return false;
        }

        Side opposite = mine.shaft().isRamp() ? mine.shaft().descent() : mine.shaft().descent().opposite();

        Optional<VillageBounds> box = MineEdge.boxOf(colonyId);
        Optional<WaterMineAccess.Route> waterAccess = WaterMineAccess.find(world, center, opposite)
                .filter(route -> box.isEmpty() || MineEdge.nearTheEdge(box.get(), route.entry()));
        if (waterAccess.isPresent() && walkableFromTheVillage(world, colonyId, waterAccess.get().entry())
                && waterAccess.get().place(world)) {
            MineBranches.clear(mine.id());

            Mine replacement = VillageColonyMod.MINES.replace(
                    mine,
                    MineShaft.from(
                            MinecraftTypeAdapter.toColonyPos(waterAccess.get().entry()), opposite));

            // A concha já é a entrada: não erguer arco ou mobília dentro dela.
            MineFurnishing.lightMine(world, replacement);

            VillageColonyMod.LOGGER.info(
                    "Mine {} reached the world bottom and opened sealed water access from {} to {}",
                    colonyId,
                    MinecraftTypeAdapter.toBlockPos(mine.entry()).toShortString(),
                    waterAccess.get().entry().toShortString());
            return true;
        }

        // Dentro da vila, morro e longe da água (ADR-038 P3b), longe da mina velha.
        Optional<MineEdge.Choice> edge = MineEdge.inside(
                world, colonyId, center, MinecraftTypeAdapter.toBlockPos(mine.entry()));

        if (edge.isPresent()) {
            opposite = edge.get().side();
        }

        Optional<BlockPos> mouth = edge.isPresent()
                ? Optional.of(edge.get().mouth())
                : box.isPresent() ? Optional.empty() : MineSite.mouthOnSide(world, center, opposite);

        if (mouth.isEmpty() || !walkableFromTheVillage(world, colonyId, mouth.get())) {
            return false;
        }

        MineBranches.clear(mine.id());

        Mine replacement = VillageColonyMod.MINES.replace(
                mine,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth.get()), opposite));

        MineFurnishing.furnishAndLight(world, replacement);

        VillageColonyMod.LOGGER.info(
                "Mine {} reached the world bottom and moved from {} to opposite mouth {}",
                colonyId,
                MinecraftTypeAdapter.toBlockPos(mine.entry()).toShortString(),
                mouth.get().toShortString());
        return true;
    }

    /**
     * A picareta tirou um bloco: a curva deste ramal recomeça —
     * 2026-09-11.
     *
     * <p><b>Irmã do {@link #flooded}, e pelo mesmo motivo</b>: quem sabe
     * que o bloco saiu do mundo é o {@code MinerWork}, e quem guarda a
     * contagem é o braço. O que muda em relação ao que havia antes é
     * <i>quando</i> a conta volta a zero — era ao servir a pedra, e
     * passa a ser ao quebrá-la.
     *
     * <p>A distinção é o conserto inteiro. Servir é uma aposta: o
     * cursor escolhe a posição e só depois se descobre se o mineiro
     * chega nela. Zerar na aposta apagava justamente a prova que a curva
     * existe para juntar — a de que esta frente não está rendendo —, e
     * bastava uma pedra nova sem marca por passagem para a contagem
     * nunca passar de zero. Quebrar não é aposta: é o ramal rendendo, e
     * aí a curva deve mesmo recomeçar.
     *
     * <p>Sem reserva de ramal, como o {@link MineDigging#armOf}: quem acabou de
     * cavar já tem o seu, e pedir outro tiraria a última frente livre de
     * quem ia cavar nela.
     */
    public static void pickaxeTook(UUID colonyId, UUID workerId) {
        // Quem alarga o nível não tem ramal: a pedra dele não prova que a escada se cava (Regra 193).
        if (MineClaims.armAlreadyHeld(MineWorkSites.idOf(colonyId, workerId), workerId).isEmpty()) {
            return;
        }

        MineDigging.armOf(colonyId, workerId).ifPresent(MineArm::digging);

        // <b>E a mina inteira sai da desconfiança</b> — E45, 2026-09-16.
        // O contador do braço é apagado por finish() e por restartAt, que
        // é justamente o caminho do laço; o da mina só sai daqui, porque
        // só aqui houve prova de que o desenho se cava. Ver
        // Mine.turnsWithoutAPickaxe.
        MineWorkSites.forWorker(colonyId, workerId).ifPresent(Mine::pickaxeTook);
        MineBranches.dug(MineWorkSites.idOf(colonyId, workerId));
    }
}
