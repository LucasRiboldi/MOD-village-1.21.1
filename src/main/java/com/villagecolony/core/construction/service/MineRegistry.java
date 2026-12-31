package com.villagecolony.core.construction.service;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Registra até duas escavações independentes por colônia, na ordem em que foram abertas. */
public final class MineRegistry {

    private static final int MAX_MINES = 2;

    private final Map<UUID, List<Mine>> colonies = new LinkedHashMap<>();

    /** A lista de {@link #all}, refeita só quando o registro muda (Regra 830). */
    private @Nullable List<Mine> every;

    /** Abre a mina principal, ou devolve a que já existe com a fronteira preservada. */
    public Mine open(UUID colonyId, MineShaft shaft) {
        Objects.requireNonNull(shaft, "shaft");
        return of(colonyId).orElseGet(() -> {
            Mine mine = Mine.open(colonyId, shaft);
            restore(mine);
            return mine;
        });
    }

    /** Abre o segundo local de escavação depois que a obra terminou. */
    public Optional<Mine> openCamp(UUID colonyId, Mine.Camp camp) {
        if (of(colonyId).isEmpty() || inColony(colonyId).size() >= MAX_MINES) {
            return Optional.empty();
        }

        Mine mine = Mine.openCamp(colonyId, camp);
        restore(mine);
        return Optional.of(mine);
    }

    /** Recoloca no registro a mina que o save trouxe, respeitando a ordem e o limite. */
    public void restore(Mine mine) {
        Objects.requireNonNull(mine, "mine");
        every = null;
        List<Mine> sites = colonies.computeIfAbsent(mine.colonyId(), ignored -> new ArrayList<>());

        for (int index = 0; index < sites.size(); index++) {
            if (sites.get(index).id().equals(mine.id())) {
                sites.set(index, mine);
                return;
            }
        }
        if (sites.size() < MAX_MINES) {
            sites.add(mine);
        }
    }

    /** Troca somente a geometria da mina que chegou ao fim, na mesma posição do registro. */
    public Mine replace(Mine mine, MineShaft shaft) {
        return replace(mine, shaft, List.of());
    }

    public Mine replace(Mine mine, MineShaft shaft, List<ColonyPos> exitRoute) {
        List<Mine> sites = colonies.get(mine.colonyId());
        if (sites == null || !sites.contains(mine)) {
            throw new IllegalArgumentException("Mina fora do registro: " + mine.id());
        }

        Mine replacement = mine.replaceShaft(shaft, exitRoute);
        every = null;
        sites.set(sites.indexOf(mine), replacement);
        return replacement;
    }

    /** A primeira mina desta colônia é a principal. */
    public Optional<Mine> of(UUID colonyId) {
        List<Mine> sites = colonies.get(colonyId);
        return sites == null || sites.isEmpty() ? Optional.empty() : Optional.of(sites.getFirst());
    }

    public List<Mine> inColony(UUID colonyId) {
        List<Mine> sites = colonies.get(colonyId);
        return sites == null ? List.of() : List.copyOf(sites);
    }

    public Optional<Mine> byId(UUID id) {
        return colonies.values().stream().flatMap(List::stream).filter(mine -> mine.id().equals(id)).findFirst();
    }

    /** Todas as minas, na mesma ordem usada para restaurá-las. */
    public Collection<Mine> all() {
        List<Mine> known = every;

        if (known == null) {
            known = colonies.values().stream().flatMap(List::stream).toList();
            every = known;
        }

        return known;
    }

    /** A fusão conserva as minas do sobrevivente e preenche vagas com as da colônia absorvida — ADR-007 §8. */
    public boolean absorb(UUID absorbed, UUID survivor) {
        if (absorbed.equals(survivor)) {
            return false;
        }
        every = null;
        List<Mine> theirs = colonies.remove(absorbed);
        if (theirs == null) {
            return false;
        }

        boolean inherited = false;
        for (Mine mine : theirs) {
            if (inColony(survivor).size() >= MAX_MINES) {
                break;
            }
            mine.joinColony(survivor);
            restore(mine);
            inherited = true;
        }
        return inherited;
    }

    public void removeOfColony(UUID colonyId) {
        every = null;
        colonies.remove(colonyId);
    }

    public void clear() {
        every = null;
        colonies.clear();
    }

    public int count() {
        return colonies.values().stream().mapToInt(List::size).sum();
    }
}
