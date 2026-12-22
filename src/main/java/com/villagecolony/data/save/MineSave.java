package com.villagecolony.data.save;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A mina de cada colônia, indo e voltando do disco — Regra 29.
 *
 * <p>Sete campos: a colônia dona, a boca em três coordenadas, o lado da
 * descida, o lado da galeria e a fronteira já cavada. É pouco, e é
 * exatamente o que o mundo <b>não</b> guarda — os túneis abertos ficam
 * onde estão, mas nada neles diz onde a escada começa nem até onde a
 * picareta chegou.
 *
 * <p><b>Por que num arquivo separado.</b> {@code ColonySavedData} já
 * passa das quinhentas linhas que o projeto se impôs, e crescer nele
 * empurrava a dívida para a frente. Serialização de um agregado por
 * arquivo é a forma de o próximo agregado não repetir a conta.
 */
final class MineSave {

    private static final String MINES = "mines";
    private static final String COLONY_ID = "colonyId";
    private static final String ENTRY_X = "entryX";
    private static final String ENTRY_Y = "entryY";
    private static final String ENTRY_Z = "entryZ";
    private static final String DESCENT = "descent";
    private static final String GALLERY = "gallery";
    private static final String CUT = "cut";

    /**
     * A fronteira de cada ramal — 2026-09-04.
     *
     * <p>Chave nova ao lado da antiga, e nao no lugar dela: {@code cut}
     * continua sendo escrito com a fronteira do primeiro ramal, para que
     * um save desta versao lido por uma anterior reabra a mina onde o
     * ramal principal parou em vez de no primeiro degrau.
     */
    private static final String CUTS = "cuts";
    private static final String SHAPE = "shape";

    /**
     * Se o arco da boca já subiu — 2026-09-11.
     *
     * <p>Save sem a chave lê {@code false}: ele preserva uma entrada sem
     * arco em vez de reconstruir uma peça que o mundo não guarda.
     *
     * <p><b>Fora do {@code SHAPE_VERSION} de propósito.</b> A versão de
     * forma existe para fronteira escrita noutra geometria, e o arco não
     * é geometria de túnel: mudar a forma da mina não derruba o arco que
     * está de pé, e zerar este campo ali o faria renascer — justamente o
     * defeito que ele veio consertar.
     */
    private static final String ARCH = "arch";

    /**
     * Degraus da rampa do fundo — ADR-036 item 17. Ausente é zero, a mina que
     * desce: a geometria da descida não muda, e o {@code SHAPE_VERSION} fica.
     */
    private static final String ASCENT = "ascent";

    /**
     * Se o nível tem patamar nas dobras — Regra 254, ADR-053. Ausente é falso: o nível que já estava sendo
     * cavado termina sem patamar. Fora do {@code SHAPE_VERSION}: o patamar vem depois de tudo o que o nível já
     * tinha e não muda a posição de nenhuma célula, e a versão de forma zeraria o cursor.
     */
    private static final String LANDINGS = "landings";

    /** A boca em escada reta (Regra 426); sem a chave, o caracol de antes. */
    private static final String STRAIGHT = "straight";

    /** O desenho do nível (Regra 468); sem a chave, o caracol do save antigo. */
    private static final String FORM = "form";
    private static final String RUN = "run";


    /**
     * Qual geometria de mina escreveu esta fronteira — 2026-08-27.
     *
     * <p>{@code cut} é um indice na ordem de cavar do {@code MineShaft},
     * e essa ordem ja mudou uma vez: o degrau passou de dois blocos para
     * tres, e o primeiro lance de vinte posicoes para trinta. Um numero
     * escrito numa ordem e lido noutra aponta para outro lugar, e a mina
     * retomaria no meio — deixando atras dela justamente os blocos que a
     * mudanca existe para abrir.
     *
     * <p><b>Sobe sempre que {@code positionAt} mudar de ordem.</b> Save
     * de forma diferente volta com a fronteira no zero, e nao com ela
     * traduzida: traduzir exigiria saber todas as formas antigas, e
     * recomecar custa pouco — o ja aberto e pulado de graca, 64 por
     * passagem.
     *
     * <p>Um, e nao zero, para o save anterior a esta chave — onde
     * {@code getInt} devolve zero — cair no ramo do recomeco.
     *
     * <p><b>Quatro desde 2026-09-05</b>, quando a descida virou caracol:
     * quatro lances de cinco girando, em vez de dois lances retos de dez
     * com uma sala em cada patamar. A ordem mudou do indice zero em
     * diante, e um cursor antigo apontaria para dentro da rocha.
     *
     * <p><b>Cinco desde 2026-09-13</b>, quando a rota no limite passou a
     * mudar tambem o rumo da helice. A entrada e o rumo atual sao mantidos;
     * só o cursor reinicia para que a ordem nova seja comparada ao mundo.
     *
     * <p><b>Seis desde 2026-09-22</b>, com caracol de dez degraus,
     * varredura de cinquenta blocos e quatro ramais finitos. A fronteira
     * anterior não corresponde mais à mesma posição física.
     *
     * <p><b>Sete desde 2026-09-27</b>, quando cada degrau passou a ter
     * três pistas de três alturas. A terceira pista desloca os índices de
     * toda escada compartilhada e de cada ramal.
     *
     * <p><b>Oito desde 2026-10-03</b>, com dois lances de cinco degraus e
     * salões de 10 x 10 x 3. Toda fronteira anterior muda de significado.
     *
     * <p><b>Nove desde 2026-10-28</b>, com salões de 9 x 9 x 3. A forma 8 também cobre os salões de 17 da 0.3.96,
     * que mudaram a ordem sem subir a versão: as duas recomeçam do primeiro degrau.
     */
    private static final int SHAPE_VERSION = 9;

    private MineSave() {
    }

    static void write(NbtCompound nbt, Collection<Mine> mines) {
        NbtList list = new NbtList();

        for (Mine mine : mines) {
            NbtCompound entry = writeMine(mine);
            if (!mine.retired().isEmpty()) {
                NbtList retired = new NbtList();
                for (Mine.Retired site : mine.retired()) {
                    NbtCompound old = writeMine(site.layout());
                    int[] route = new int[site.exitRoute().size() * 3];
                    int index = 0;
                    for (ColonyPos point : site.exitRoute()) {
                        route[index++] = point.x();
                        route[index++] = point.y();
                        route[index++] = point.z();
                    }
                    old.putIntArray("exitRoute", route);
                    retired.add(old);
                }
                entry.put("retired", retired);
            }
            list.add(entry);
        }
        nbt.put(MINES, list);
    }

    private static NbtCompound writeMine(Mine mine) {
        NbtCompound entry = new NbtCompound();

        entry.putUuid(COLONY_ID, mine.colonyId());
        entry.putUuid("id", mine.id());
        mine.camp().ifPresent(camp -> {
            NbtCompound anchor = new NbtCompound();
            anchor.putUuid("building", camp.buildingId());
            anchor.putInt(ENTRY_X, camp.mouth().x());
            anchor.putInt(ENTRY_Y, camp.mouth().y());
            anchor.putInt(ENTRY_Z, camp.mouth().z());
            anchor.putString(DESCENT, camp.descent().name());
            entry.put("camp", anchor);
        });
        entry.putInt(ENTRY_X, mine.entry().x());
        entry.putInt(ENTRY_Y, mine.entry().y());
        entry.putInt(ENTRY_Z, mine.entry().z());
        entry.putString(DESCENT, mine.shaft().descent().name());
        entry.putString(GALLERY, mine.shaft().gallery().name());
        int[] cuts = mine.cuts();

        entry.putInt(CUT, cuts.length > 0 ? cuts[0] : 0);
        entry.putIntArray(CUTS, cuts);
        entry.putInt(SHAPE, SHAPE_VERSION);
        entry.putBoolean(ARCH, mine.archRaised());
        entry.putInt(ASCENT, mine.shaft().ascent());
        entry.putBoolean(LANDINGS, mine.shaft().landings());
        entry.putBoolean(STRAIGHT, mine.shaft().straight());
        entry.putString(FORM, mine.shaft().form().name());
        entry.putInt(RUN, mine.shaft().run());
        MineGraphSave.write(entry, mine);

        return entry;
    }

    /**
     * As minas do disco, sem as de colônia desconhecida.
     *
     * <p>Mesma regra das casas e dos trabalhadores: mina órfã seria uma
     * escada de dono nenhum, guardada para sempre.
     *
     * <p>É a fronteira do sistema, e por isso desconfia de tudo o que lê.
     * Save anterior a 2026-08-20 não tem a chave e {@code getList}
     * devolve lista vazia — a colônia reabre sem mina e o mineiro abre
     * uma, que é o comportamento de antes desta versão. Entrada sem dono,
     * com lado que não existe ou com fronteira negativa é descartada: uma
     * mina meio lida mandaria o mineiro cavar em lugar nenhum.
     */
    static List<Mine> read(NbtCompound nbt, Set<UUID> knownColonies) {
        List<Mine> found = new ArrayList<>();

        NbtList list = nbt.getList(MINES, NbtElement.COMPOUND_TYPE);

        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);

            if (!entry.containsUuid(COLONY_ID)) {
                continue;
            }

            UUID colonyId = entry.getUuid(COLONY_ID);

            if (!knownColonies.contains(colonyId)) {
                continue;
            }

            readMine(entry, colonyId).ifPresent(mine -> {
                NbtList retired = entry.getList("retired", NbtElement.COMPOUND_TYPE);
                for (int site = 0; site < retired.size(); site++) {
                    NbtCompound old = retired.getCompound(site);
                    int[] route = old.getIntArray("exitRoute");
                    if (route.length == 0 || route.length % 3 != 0) {
                        continue;
                    }
                    List<ColonyPos> points = new ArrayList<>();
                    for (int index = 0; index < route.length; index += 3) {
                        points.add(new ColonyPos(route[index], route[index + 1], route[index + 2]));
                    }
                    readMine(old, colonyId).filter(layout -> layout.id().equals(mine.id()))
                            .ifPresent(layout -> mine.restoreRetired(new Mine.Retired(layout, points)));
                }
                found.add(mine);
            });
        }

        return found;
    }

    private static Optional<Mine> readMine(NbtCompound entry, UUID colonyId) {
        Optional<Side> descent = sideNamed(entry.getString(DESCENT));
        Optional<Side> gallery = sideNamed(entry.getString(GALLERY));

        if (descent.isEmpty() || gallery.isEmpty()) {
            return Optional.empty();
        }

        // Save anterior a 2026-09-04 nao tem a chave dos ramais, e
        // getIntArray devolve vetor vazio: a mina volta com o ramal
        // principal na fronteira antiga e os outros tres no primeiro
        // degrau. Nenhum deles aponta para lugar errado — sao rumos
        // que ninguem cavou ainda.
        int[] cuts = entry.contains(CUTS)
                ? entry.getIntArray(CUTS)
                : new int[] {entry.getInt(CUT)};

        if (entry.getInt(SHAPE) != SHAPE_VERSION) {
            // Fronteira escrita noutra geometria. Ver SHAPE: a mina
            // volta inteira, so que do primeiro degrau.
            cuts = new int[0];
        }

        // <b>A chave antiga tambem e conferida</b>, e nao so a nova:
        // esta e a fronteira do sistema, e ela desconfia de tudo o
        // que le. Uma entrada com "cut" negativo escapava por aqui
        // desde que o vetor "cuts" passou a ter a preferencia — o
        // campo corrompido deixava de ser lido, e nao de existir.
        boolean negative = entry.getInt(CUT) < 0;

        for (int cut : cuts) {
            negative |= cut < 0;
        }

        if (negative) {
            return Optional.empty();
        }

        ColonyPos entrance = new ColonyPos(
                entry.getInt(ENTRY_X),
                entry.getInt(ENTRY_Y),
                entry.getInt(ENTRY_Z));

        NbtCompound anchor = entry.getCompound("camp");
        UUID id = entry.containsUuid("id") ? entry.getUuid("id") : colonyId;
        Mine.Camp camp = anchor.containsUuid("building")
                ? sideNamed(anchor.getString(DESCENT)).map(side -> new Mine.Camp(anchor.getUuid("building"),
                        new ColonyPos(anchor.getInt(ENTRY_X), anchor.getInt(ENTRY_Y), anchor.getInt(ENTRY_Z)),
                        side)).orElse(null)
                : null;
        Mine mine = Mine.restore(
                colonyId, id, camp,
                new MineShaft(entrance, descent.get(), gallery.get(), Math.max(0, entry.getInt(ASCENT)),
                        entry.getBoolean(LANDINGS), entry.getBoolean(STRAIGHT), formOf(entry.getString(FORM)),
                        Math.max(0, entry.getInt(RUN))),
                cuts);

        // Sem chave, getBoolean devolve falso e a abertura permanece
        // sem arco; não se infere uma construção que o mundo não prova.
        if (entry.getBoolean(ARCH)) {
            mine.archIsUp();
        }

        // As chaves "network" e "networkHub" de saves anteriores à Regra 119 ficam no disco e não são
        // lidas: a rede de corredores (ADR-042) saiu do mod.

        MineGraphSave.read(entry, mine);
        return Optional.of(mine);
    }

    static Optional<Side> sideNamed(String name) {
        for (Side side : Side.values()) {
            if (side.name().equals(name)) {
                return Optional.of(side);
            }
        }

        return Optional.empty();
    }

    /** O desenho gravado; nome vazio ou desconhecido é o caracol (save anterior à Regra 468). */
    static MineShaft.Form formOf(String name) {
        for (MineShaft.Form form : MineShaft.Form.values()) {
            if (form.name().equals(name)) {
                return form;
            }
        }
        return MineShaft.Form.HELIX;
    }
}
