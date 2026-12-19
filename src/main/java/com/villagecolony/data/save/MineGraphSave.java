package com.villagecolony.data.save;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineAnnex;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineGraph.StairShift;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Geometria escolhida para as rondas e a ligação da descida com a rampa (ADR-042). */
final class MineGraphSave {
    private MineGraphSave() {
    }

    static void write(NbtCompound entry, Mine mine) {
        NbtList rounds = new NbtList();
        for (MineRound round : mine.graph().rounds()) {
            NbtCompound saved = position(round.feet());
            saved.putBoolean("closed", round.closed());
            NbtList galleries = new NbtList();
            for (MineRound.Gallery gallery : round.galleries()) {
                NbtCompound branch = new NbtCompound();
                branch.putString("direction", gallery.direction().name());
                branch.putInt("length", gallery.length());
                if (gallery.shape() != MineRound.Shape.STRAIGHT) {
                    branch.putString("shape", gallery.shape().name());
                }
                galleries.add(branch);
            }
            saved.put("galleries", galleries);
            rounds.add(saved);
        }
        if (!rounds.isEmpty()) {
            entry.put("rounds", rounds);
        }
        NbtList stages = new NbtList();
        for (MineShaft stage : mine.graph().previousStages()) {
            stages.add(writeStage(stage));
        }
        if (!stages.isEmpty()) {
            entry.put("stairStages", stages);
        }
        NbtList shifts = new NbtList();
        for (StairShift shift : mine.graph().stairShifts()) {
            NbtCompound saved = position(shift.first());
            saved.putString("lanes", shift.lanes().name());
            saved.putInt("offset", shift.offset());
            shifts.add(saved);
        }
        if (!shifts.isEmpty()) {
            entry.put("stairShifts", shifts);
        }
        mine.graph().rampSource().ifPresent(source -> entry.put("rampSource", writeStage(source)));
        NbtList bunkers = new NbtList();
        for (MineBunker bunker : mine.graph().bunkers()) {
            NbtCompound saved = position(bunker.wall());
            saved.putString("side", bunker.side().name());
            saved.putString("plan", bunker.plan().name());
            bunkers.add(saved);
        }
        if (!bunkers.isEmpty()) {
            entry.put("bunkers", bunkers);
        }
        NbtList annexes = new NbtList();
        for (MineAnnex annex : mine.graph().annexes()) {
            NbtCompound saved = new NbtCompound();
            saved.put("min", position(annex.min()));
            saved.put("max", position(annex.max()));
            annexes.add(saved);
        }
        if (!annexes.isEmpty()) {
            entry.put("annexes", annexes);
        }
    }

    static void read(NbtCompound entry, Mine mine) {
        NbtList rounds = entry.getList("rounds", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < rounds.size(); index++) {
            NbtCompound saved = rounds.getCompound(index);
            NbtList galleries = saved.getList("galleries", NbtElement.COMPOUND_TYPE);
            List<MineRound.Gallery> branches = new ArrayList<>();
            for (int branch = 0; branch < galleries.size(); branch++) {
                NbtCompound gallery = galleries.getCompound(branch);
                int length = gallery.getInt("length");
                MineRound.Shape shape = shapeNamed(gallery.getString("shape"));
                if (shape != null && length >= shape.minLength() && length <= MineRound.MAX_LENGTH) {
                    MineSave.sideNamed(gallery.getString("direction"))
                            .ifPresent(side -> branches.add(new MineRound.Gallery(side, length, shape)));
                }
            }
            mine.graph().recordRound(new MineRound(position(saved), branches, saved.getBoolean("closed")));
        }

        NbtList stages = entry.getList("stairStages", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < stages.size(); index++) {
            readStage(stages.getCompound(index)).ifPresent(mine.graph()::recordStage);
        }
        NbtList shifts = entry.getList("stairShifts", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < shifts.size(); index++) {
            NbtCompound saved = shifts.getCompound(index);
            int offset = saved.getInt("offset");
            if (offset != 0 && offset >= -2 && offset <= 2) {
                MineSave.sideNamed(saved.getString("lanes"))
                        .ifPresent(side -> mine.graph().recordShift(new StairShift(position(saved), side, offset)));
            }
        }
        NbtList bunkers = entry.getList("bunkers", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < bunkers.size(); index++) {
            NbtCompound saved = bunkers.getCompound(index);
            String name = saved.contains("plan") ? saved.getString("plan") : MineBunker.Plan.ROOM_V1.name();
            for (MineBunker.Plan plan : MineBunker.Plan.values()) {
                if (plan.name().equals(name)) {
                    MineSave.sideNamed(saved.getString("side"))
                            .ifPresent(side -> mine.graph().recordBunker(new MineBunker(position(saved), side, plan)));
                    break;
                }
            }
        }
        NbtList annexes = entry.getList("annexes", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < annexes.size(); index++) {
            ColonyPos min = position(annexes.getCompound(index).getCompound("min"));
            ColonyPos max = position(annexes.getCompound(index).getCompound("max"));
            if (min.x() <= max.x() && min.y() <= max.y() && min.z() <= max.z()) {
                mine.graph().recordAnnex(new MineAnnex(min, max));
            }
        }
        if (mine.shaft().isRamp() && entry.contains("rampSource", NbtElement.COMPOUND_TYPE)) {
            readStage(entry.getCompound("rampSource")).ifPresent(mine.graph()::recordRampSource);
        }
    }

    private static NbtCompound writeStage(MineShaft stage) {
        NbtCompound saved = position(stage.entry());
        saved.putString("descent", stage.descent().name());
        saved.putString("gallery", stage.gallery().name());
        saved.putBoolean("landings", stage.landings());
        saved.putBoolean("straight", stage.straight());
        saved.putString("form", stage.form().name());
        saved.putInt("run", stage.run());
        return saved;
    }

    private static Optional<MineShaft> readStage(NbtCompound saved) {
        return MineSave.sideNamed(saved.getString("descent")).map(descent -> {
            Side gallery = MineSave.sideNamed(saved.getString("gallery")).orElse(descent);
            return new MineShaft(position(saved), descent, gallery, 0, saved.getBoolean("landings"),
                    saved.getBoolean("straight"), MineSave.formOf(saved.getString("form")),
                    Math.max(0, saved.getInt("run")));
        });
    }

    private static MineRound.@org.jspecify.annotations.Nullable Shape shapeNamed(String name) {
        for (MineRound.Shape shape : MineRound.Shape.values()) {
            if (shape.name().equals(name)) {
                return shape;
            }
        }
        return name.isEmpty() ? MineRound.Shape.STRAIGHT : null;
    }

    private static NbtCompound position(ColonyPos position) {
        NbtCompound saved = new NbtCompound();
        saved.putInt("x", position.x());
        saved.putInt("y", position.y());
        saved.putInt("z", position.z());
        return saved;
    }

    private static ColonyPos position(NbtCompound saved) {
        return new ColonyPos(saved.getInt("x"), saved.getInt("y"), saved.getInt("z"));
    }
}
