package com.villagecolony.data.save;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O arquivo da vila estragado volta da cópia de segurança, e nunca vira vila vazia (Regra 812). */
class SaveBackupTest {

    private static final String MARKS = WorkMarksSavedData.KEY + ".dat";
    private static final byte[] BROKEN = {0x1f, (byte) 0x8b, 8, 0, 1};

    @TempDir
    Path world;

    private Path data;
    private Path backup;

    @BeforeEach
    void folders() throws IOException {
        data = Files.createDirectories(world.resolve("data"));
        backup = world.resolve("villagecolony/backup");
    }

    private void write(String file, int value) throws IOException {
        NbtCompound content = new NbtCompound();
        content.putInt("value", value);
        NbtCompound root = new NbtCompound();
        root.put("data", content);
        NbtIo.writeCompressed(root, data.resolve(file));
    }

    private int read(String file) throws IOException {
        return NbtIo.readCompressed(data.resolve(file), NbtSizeTracker.ofUnlimitedBytes()).getCompound("data").getInt("value");
    }

    @Test
    void theBrokenFileComesBackFromTheCopy() throws IOException {
        write(MARKS, 7);
        assertEquals(1, SaveBackup.protect(data, backup));

        Files.write(data.resolve(MARKS), BROKEN);
        assertEquals(List.of(MARKS), SaveBackup.recover(data, backup));

        assertEquals(7, read(MARKS));
        try (var kept = Files.list(backup)) {
            Path broken = kept.filter(file -> file.getFileName().toString().contains("broken")).findFirst().orElseThrow();
            assertArrayEquals(BROKEN, Files.readAllBytes(broken), "o arquivo estragado não foi guardado");
        }
    }

    @Test
    void theBrokenFileNeverReplacesTheGoodCopy() throws IOException {
        write(MARKS, 7);
        SaveBackup.protect(data, backup);
        Files.write(data.resolve(MARKS), BROKEN);

        assertEquals(0, SaveBackup.protect(data, backup));
        SaveBackup.recover(data, backup);
        assertEquals(7, read(MARKS));
    }

    /** Os arquivos do jogo e de outros mods não são nossos. */
    @Test
    void onlyTheModsFilesAreTouched() throws IOException {
        Files.write(data.resolve("raids.dat"), BROKEN);
        write("chunks.dat", 1);

        assertEquals(0, SaveBackup.protect(data, backup));
        assertTrue(SaveBackup.recover(data, backup).isEmpty());
        assertArrayEquals(BROKEN, Files.readAllBytes(data.resolve("raids.dat")));
    }

    /** O arquivo das colônias que abre mas não se lê também volta: a versão do save sem conversão é um caso. */
    @Test
    void theColonyFileThatOpensButDoesNotReadIsBroken() throws IOException {
        NbtCompound root = new NbtCompound();
        root.put("data", ColonySavedData.TYPE.constructor().get().writeNbt(new NbtCompound(), null));
        Path colonies = data.resolve(ColonySavedData.KEY + ".dat");
        NbtIo.writeCompressed(root, colonies);
        assertTrue(SaveBackup.isReadable(colonies));

        NbtCompound withoutData = new NbtCompound();
        withoutData.putInt("DataVersion", 3955);
        NbtIo.writeCompressed(withoutData, colonies);
        assertFalse(SaveBackup.isReadable(colonies));
    }

    /** Se a cópia mais nova também estraga, vale a da sessão anterior. */
    @Test
    void theCopyOfTheSessionBeforeIsTheLastResort() throws IOException {
        write(MARKS, 1);
        SaveBackup.protect(data, backup);
        SaveBackup.rotate(backup);
        write(MARKS, 2);
        SaveBackup.protect(data, backup);
        Files.write(data.resolve(MARKS), BROKEN);
        Files.write(backup.resolve(MARKS), BROKEN);

        assertEquals(List.of(MARKS), SaveBackup.recover(data, backup));
        assertEquals(1, read(MARKS));
    }

    @Test
    void withoutACopyTheBrokenFileStaysWhereItIs() throws IOException {
        Files.write(data.resolve(MARKS), BROKEN);

        assertTrue(SaveBackup.recover(data, backup).isEmpty());
        assertArrayEquals(BROKEN, Files.readAllBytes(data.resolve(MARKS)));
    }
}
