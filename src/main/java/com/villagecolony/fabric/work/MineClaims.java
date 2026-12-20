package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBranch;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.UUID;

/**
 * Quem está dentro da mina — 2026-08-28.
 *
 * <p><b>A sessão de 2026-08-26, 23:23:08.</b> A colônia tinha dois
 * mineiros, e os dois cavavam a mesma escada. Havia reserva, e ela era
 * da <b>tarefa</b>: o {@code ColonyCycle} abre uma tarefa por recurso
 * pedido, pedregulho e carvão são dois, e cada mineiro pegou a sua. Nada
 * na cadeia falava da mina.
 *
 * <p>E a mina é uma coisa só. O cursor da galeria mora no {@code Mine},
 * a ordem de cavar sai dele, e os dois recebiam <b>a mesma posição na
 * mesma passagem</b>: andavam para o mesmo bloco, um chegava, e os dois
 * escreviam {@code could not reach the stone} no mesmo tique. Pior que
 * trabalho perdido — esse aviso recua o cursor, e ele recuava duas vezes
 * por um bloco.
 *
 * <p>É o problema que o {@link TreeClaims} resolveu do lado do
 * lenhador, e a resposta é a mesma: <b>a coisa disputada é que tem
 * dono</b>. Ali é a árvore, aqui é a mina. A diferença é o que se
 * guarda: árvore é tronco e há muitas, mina é uma por colônia, então a
 * chave é a colônia e o valor é o mineiro.
 *
 * <p><b>E o valor virou quatro mineiros em 2026-09-04</b> — decisão do
 * autor: <i>"mineiros distintos escolhem caminhos de perfuração
 * distintos dentro das minas"</i>. A coisa disputada deixou de ser a
 * mina e passou a ser o <b>ramal</b>: a {@code Mine} tem
 * {@link com.villagecolony.core.construction.model.Mine#ARMS} frentes,
 * cada uma com o cursor dela, e duas frentes diferentes não se
 * atropelam. O raciocínio de cima continua inteiro — dois na
 * <b>mesma</b> frente ainda recuariam o cursor duas vezes por um bloco;
 * o que mudou é que agora há mais de uma frente para repartir.
 *
 * <p><b>A reserva não vaza, e é por construção.</b> Nem todo fim de
 * trabalho passa pelo mesmo lugar — morte, zumbificação, dispensa,
 * tarefa devolvida pelo guarda de travamento —, e uma mina trancada por
 * um aldeão que não existe mais é pior que o defeito que ela conserta.
 * Por isso {@link #retainOnly} roda a cada ciclo com os mineiros que
 * ainda têm trabalho aberto: quem sumiu perde a mina sem precisar
 * avisar.
 *
 * <p><b>O que ela não faz</b> é reservar a pedra de superfície. Aquela
 * busca é por mineiro — cada um tem o seu cursor de espiral —, e dois
 * raspando afloramentos diferentes não se atrapalham. O que é um só é a
 * escada.
 */
public final class MineClaims {

    static {
        ServerMemory.register(MineClaims.class, MineClaims::clearAll);
    }

    /**
     * Os ramais de cada colônia, e o mineiro que está em cada um.
     *
     * <p>Um vetor por colônia, indexado pelo número do ramal, com
     * {@code null} onde não há ninguém. Vetor e não mapa porque o índice
     * <b>é</b> a identidade do ramal: ele diz para que lado a galeria
     * daquele mineiro anda.
     */
    private static final Map<UUID, UUID[]> DIGGERS = new HashMap<>();

    /**
     * Quem acabou de desistir de cada mina, e é recusado uma vez.
     *
     * <p><b>A sessão de 2026-08-29, 04:40.</b> Um mineiro ficou preso num
     * poço a dois blocos abaixo da passarela — oito leituras seguidas em
     * {@code 757, 42, 877}, sem andar um bloco em seis minutos, porque
     * aldeão não sobe dois. E ele <b>segurava a mina</b>: o guarda de
     * travamento devolvia a tarefa, ele a pegava de volta, e o segundo
     * mineiro passou a sessão em {@code waiting for the shaft}. A colônia
     * não recebeu uma pedra.
     *
     * <p>A reserva sozinha não responde isso. Ela impede dois na mesma
     * escada, e não dizia nada sobre <b>rodar a vez</b> quando o de
     * dentro não consegue trabalhar.
     */
    private static final Map<UUID, UUID> STOOD_ASIDE = new HashMap<>();

    private MineClaims() {
    }

    /** Quem cava cada ramal, para o save — ADR-039 C. */
    static net.minecraft.nbt.NbtCompound save() {
        net.minecraft.nbt.NbtCompound nbt = new net.minecraft.nbt.NbtCompound();

        DIGGERS.forEach((colony, taken) -> {
            net.minecraft.nbt.NbtCompound arms = new net.minecraft.nbt.NbtCompound();

            for (int index = 0; index < taken.length; index++) {
                if (taken[index] != null) {
                    arms.putUuid(Integer.toString(index), taken[index]);
                }
            }

            nbt.put(colony.toString(), arms);
        });

        return nbt;
    }

    static void load(net.minecraft.nbt.NbtCompound nbt) {
        for (String key : nbt.getKeys()) {
            UUID colony = com.villagecolony.fabric.integration.WorkMemoryKeys.uuid(key);

            if (colony == null) {
                continue;
            }

            UUID[] taken = new UUID[Mine.ARMS];
            net.minecraft.nbt.NbtCompound arms = nbt.getCompound(key);

            for (int index = 0; index < taken.length; index++) {
                if (arms.containsUuid(Integer.toString(index))) {
                    taken[index] = arms.getUuid(Integer.toString(index));
                }
            }

            DIGGERS.put(colony, taken);
        }
    }

    /**
     * Se este mineiro pode cavar a mina desta colônia agora.
     *
     * <p>Pergunta e reserva na mesma passagem: mina livre fica sendo
     * dele, e mina com dono só responde sim para o dono. É perguntado
     * uma vez por pedra, e não uma vez por mina — uma reserva que não se
     * renovasse expulsaria o dono na segunda pedra dele.
     */
    public static OptionalInt claimArm(UUID colonyId, UUID workerId, int usable) {
        return claimArm(colonyId, workerId, usable, index -> true);
    }

    /**
     * O mesmo, sabendo quais ramais ainda aceitam picareta — 2026-09-05.
     *
     * <p><b>Sem esta pergunta a mina trava de vez.</b> A reserva entregava
     * o primeiro compartimento <b>livre</b>, e "livre" não é "serve":
     * ramal acabado continua livre. Com o ramal 0 encerrado, todo mineiro
     * pegava o 0, o {@code nextTarget} via {@code isDone} e largava, e a
     * passagem seguinte dava o 0 de novo. Os outros três nunca eram
     * cavados — e como a mina só desce quando <b>todos</b> acabam, ela
     * também nunca descia.
     *
     * <p>A linha que mostrou isso é de 2026-09-05, e só existe porque
     * aquele caminho tinha acabado de deixar de ser mudo:
     *
     * <pre>
     * no miner branch work: branch 0 is done, and the others are not
     *   — waiting for them to finish to go deeper
     * </pre>
     *
     * <p><b>E o ramal do próprio dono também é conferido.</b> Ele acaba
     * enquanto está reservado, e sem soltá-lo aqui o dono ficaria preso
     * nele — que é a mesma trava, com um mineiro só.
     */
    static OptionalInt claimArm(
            UUID colonyId, UUID workerId, int usable, IntPredicate open) {
        return claimArm(colonyId, workerId, usable, open, new int[] {0, 1, 2, 3});
    }

    /** O mesmo, oferecendo os ramais livres nesta ordem — ADR-039 D3, ver {@link MineOreHeading}. */
    static OptionalInt claimArm(
            UUID colonyId, UUID workerId, int usable, IntPredicate open, int[] order) {

        UUID[] taken = DIGGERS.computeIfAbsent(colonyId, id -> new UUID[Mine.ARMS]);

        for (int index = 0; index < taken.length; index++) {
            if (workerId.equals(taken[index])) {
                if (open.test(index)) {
                    // Já é dele, e continua sendo: um mineiro que trocasse
                    // de ramal a cada passagem deixaria quatro túneis pela
                    // metade em vez de abrir um.
                    return OptionalInt.of(index);
                }

                // O dele acabou. Larga agora e procura outro na mesma
                // passagem, em vez de voltar de mãos vazias.
                taken[index] = null;
            }
        }

        if (workerId.equals(STOOD_ASIDE.get(colonyId))) {
            // Ele acabou de desistir desta mina: a vez é de outro, se
            // houver outro. Uma recusa e só — mineiro sozinho numa vila
            // não pode ser punido para sempre por um poço, e a passagem
            // seguinte devolve a mina a ele.
            STOOD_ASIDE.remove(colonyId);

            return OptionalInt.empty();
        }

        // <b>Só os ramais que já podem ser repartidos</b>: enquanto o
        // poço não está aberto, o único é o primeiro. Ver
        // Mine.branchesOpenNow.
        for (int index : order) {
            if (index < Math.min(usable, taken.length) && taken[index] == null && open.test(index)) {
                taken[index] = workerId;

                return OptionalInt.of(index);
            }
        }

        return OptionalInt.empty();
    }

    /**
     * Qual ramal já é deste mineiro, sem reservar nenhum.
     *
     * <p>Par do {@link #claimArm}, e existe pelo mesmo motivo que o
     * {@link #heldByOther}: aquele responde e toma na mesma passagem, e
     * quem só quer saber por onde o aldeão volta tiraria a última frente
     * livre de quem ia cavar nela.
     */
    static OptionalInt armAlreadyHeld(UUID colonyId, UUID workerId) {
        UUID[] taken = DIGGERS.get(colonyId);

        if (taken == null) {
            return OptionalInt.empty();
        }

        for (int index = 0; index < taken.length; index++) {
            if (workerId.equals(taken[index])) {
                return OptionalInt.of(index);
            }
        }

        return OptionalInt.empty();
    }

    /** Este mineiro larga o ramal em que estiver desta colônia. */
    static void releaseArm(UUID colonyId, UUID workerId) {
        UUID[] taken = DIGGERS.get(colonyId);

        if (taken == null) {
            return;
        }

        for (int index = 0; index < taken.length; index++) {
            if (workerId.equals(taken[index])) {
                taken[index] = null;
            }
        }
    }

    /**
     * Este mineiro desistiu da mina, e cede a vez.
     *
     * <p>Chamado pelo guarda de travamento, e não pelo fim normal do
     * trabalho: quem termina a pedra continua sendo o dono da escada.
     */
    static void stepAside(UUID colonyId, UUID workerId) {
        release(workerId);

        STOOD_ASIDE.put(colonyId, workerId);
    }

    /** A espera pelo ramal conta como pausa enquanto um dono avança (Regra 577). */
    static boolean waitingForAdvancingBranch(UUID workerId, long now) {
        if (!MinerSteps.waitingForBranch(workerId)) {
            return false;
        }
        MinerWork.Job job = MinerWork.JOBS.get(workerId);
        UUID[] taken = DIGGERS.get(MinerWork.mineIdOf(job));
        if (taken == null) {
            return false;
        }
        int usable = MinerWork.mineOf(job).map(Mine::branchesOpenNow).orElse(Mine.ARMS);
        for (int index = 0; index < Math.min(usable, taken.length); index++) {
            UUID owner = taken[index];
            if (owner != null && VillagerStuck.advancing(owner, now)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Se a mina desta colônia está com <b>outro</b> mineiro.
     *
     * <p>Pergunta sem reservar, que é o que {@link TreeClaims#claim} não sabe
     * fazer: claim responde e toma na mesma passagem, e quem só quer
     * saber se vale a pena tentar não pode pagar esse efeito.
     *
     * <p>Existe por causa do impasse de 2026-09-04. O orçamento de
     * buscas do tique é um para a colônia inteira, e quem chega primeiro
     * o gasta — inclusive quem vai ser recusado no portão da escada sem
     * varrer nada. O dono ficava sem passagem, e é a passagem dele que
     * solta a mina quando ele não acha pedra. Ver
     * {@code MinerSteps.startNextStone}.
     */
    static boolean heldByOther(UUID colonyId, UUID workerId, int usable) {
        UUID[] taken = DIGGERS.get(colonyId);

        if (taken == null) {
            return false;
        }

        boolean full = true;

        // <b>Só os ramais que já podem ser repartidos contam</b> —
        // 2026-09-04, e a falta disto reabriu o impasse do mesmo dia por
        // uma passagem. Enquanto o poço é rocha, o único ramal
        // repartível é o primeiro: olhar os quatro compartimentos fazia o
        // vetor parecer com vaga, o barrado deixava de ser barrado, e ele
        // voltava a gastar a busca do tique antes de quem cava — para ser
        // recusado logo depois no portão. Ver Mine.branchesOpenNow.
        for (int index = 0; index < Math.min(usable, taken.length); index++) {
            if (workerId.equals(taken[index])) {
                return false;
            }

            full &= taken[index] != null;
        }

        // E quem já tem ramal fora da faixa repartível continua com ele.
        for (int index = Math.min(usable, taken.length); index < taken.length; index++) {
            if (workerId.equals(taken[index])) {
                return false;
            }
        }

        return full;
    }

    /**
     * Alguém que está na mina desta colônia e não é este mineiro.
     *
     * <p>É o que o relatório precisa dizer a quem ficou de fora: com
     * quatro ramais, quem espera espera porque <b>todos</b> estão
     * ocupados, e nomear um deles basta para o log ter onde começar.
     */
    public static Optional<UUID> otherDiggerIn(UUID colonyId, UUID workerId) {
        UUID[] taken = DIGGERS.get(colonyId);

        if (taken == null) {
            return Optional.empty();
        }

        for (UUID digger : taken) {
            if (digger != null && !digger.equals(workerId)) {
                return Optional.of(digger);
            }
        }

        return Optional.empty();
    }

    /**
     * Alguém que está em algum ramal desta colônia, se alguém está.
     *
     * <p>Sobreviveu à troca de 2026-09-04 porque a pergunta sobreviveu:
     * <i>a mina está em uso?</i>. Qual dos quatro ramais é quem responde
     * já não importa a quem pergunta isso.
     */
    public static Optional<UUID> diggerIn(UUID colonyId) {
        UUID[] taken = DIGGERS.get(colonyId);

        if (taken == null) {
            return Optional.empty();
        }

        return Arrays.stream(taken).filter(digger -> digger != null).findFirst();
    }

    /**
     * O estado de cada ramal, numa frase — E2: "0 reserved by cc99a53b, 1-3 not open yet".
     * Ramais seguidos no mesmo estado viram um intervalo.
     */
    public static String branches(UUID colonyId, Mine mine) {
        UUID[] taken = DIGGERS.get(colonyId);
        String[] states = new String[Mine.ARMS];

        for (int index = 0; index < Mine.ARMS; index++) {
            states[index] = describe(mine, index, taken == null ? null : taken[index]);
        }

        StringBuilder text = new StringBuilder("branches ");
        int from = 0;

        for (int index = 1; index <= Mine.ARMS; index++) {
            if (index < Mine.ARMS && states[index].equals(states[from])) {
                continue;
            }

            text.append(from == index - 1 ? String.valueOf(from) : from + "-" + (index - 1))
                    .append(' ').append(states[from]).append(index < Mine.ARMS ? ", " : "");
            from = index;
        }

        return text.toString();
    }

    private static String describe(
            Mine mine, int index,
            @org.jspecify.annotations.Nullable UUID holder) {

        if (holder != null && MineBranch.of(mine, index, true)
                == MineBranch.RESERVED) {
            return "reserved by " + holder.toString().substring(0, 8);
        }

        return MineBranch.of(mine, index, holder != null).name()
                .toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
    }

    /** Quantos mineiros estão nos ramais desta colônia. */
    public static int diggersIn(UUID colonyId) {
        UUID[] taken = DIGGERS.get(colonyId);

        if (taken == null) {
            return 0;
        }

        return (int) Arrays.stream(taken).filter(digger -> digger != null).count();
    }

    /** Este mineiro sai do ramal em que estiver, em qualquer colônia. */
    static void release(UUID workerId) {
        for (UUID[] taken : DIGGERS.values()) {
            for (int index = 0; index < taken.length; index++) {
                if (workerId.equals(taken[index])) {
                    taken[index] = null;
                }
            }
        }
    }

    /**
     * Só quem ainda tem trabalho aberto continua dono de mina.
     *
     * <p>A conferência que impede a reserva de vazar. Roda uma vez por
     * ciclo, com as chaves do registro de trabalhos do
     * {@link MinerWork}.
     */
    static void retainOnly(Set<UUID> working) {
        for (UUID[] taken : DIGGERS.values()) {
            for (int index = 0; index < taken.length; index++) {
                if (taken[index] != null && !working.contains(taken[index])) {
                    taken[index] = null;
                }
            }
        }

        STOOD_ASIDE.values().retainAll(working);
    }

    /** Esvazia o registro. Chamado ao parar o servidor. */
    public static void clearAll() {
        DIGGERS.clear();
        STOOD_ASIDE.clear();
    }
}
