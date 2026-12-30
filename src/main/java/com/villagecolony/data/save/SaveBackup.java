package com.villagecolony.data.save;

import com.villagecolony.VillageColonyMod;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * A cópia de segurança do que a vila grava no mundo — Regra 812. O jogo escreve por cima do arquivo, e a gravação cortada
 * no meio (queda de luz, disco cheio) estraga o arquivo inteiro; ao abrir o mundo, ele registra o erro, começa um registro
 * vazio e grava o vazio por cima. Aqui cada arquivo que se lê bem ganha uma cópia, e o que não se lê volta dela antes de o
 * jogo olhar. O arquivo estragado fica guardado ao lado da cópia. Só toca nos arquivos do mod.
 */
public final class SaveBackup {

    private static final String OURS = "villagecolony_*.dat";
    private static final String PREVIOUS = ".previous";

    private SaveBackup() {
    }

    /**
     * Copia cada arquivo bom que mudou desde a última cópia.
     *
     * @return quantos foram copiados
     */
    public static int protect(Path data, Path backup) {
        int copied = 0;

        for (Path file : ours(data)) {
            Path copy = backup.resolve(file.getFileName());
            try {
                if (Files.exists(copy) && Files.getLastModifiedTime(copy).equals(Files.getLastModifiedTime(file))) {
                    continue;
                }
                if (!isReadable(file)) {
                    VillageColonyMod.LOGGER.error("VC_SAVE_BACKUP result=unreadable file={} — a cópia anterior foi mantida", file);
                    continue;
                }
                replace(file, copy);
                copied++;
            } catch (IOException failure) {
                VillageColonyMod.LOGGER.error("VC_SAVE_BACKUP result=failed file={}", file, failure);
            }
        }

        return copied;
    }

    /** As cópias da sessão que passou viram a segunda linha: o último recurso de {@link #recover}. */
    public static void rotate(Path backup) {
        for (Path copy : ours(backup)) {
            try {
                if (isReadable(copy)) {
                    replace(copy, previousOf(copy));
                }
            } catch (IOException failure) {
                VillageColonyMod.LOGGER.error("VC_SAVE_BACKUP result=failed file={}", copy, failure);
            }
        }
    }

    /**
     * Devolve da cópia cada arquivo que não se lê. Sem cópia boa, o arquivo fica como está, e o registro avisa.
     *
     * @return os arquivos devolvidos
     */
    public static List<String> recover(Path data, Path backup) {
        List<String> recovered = new ArrayList<>();

        for (Path file : ours(data)) {
            if (isReadable(file)) {
                continue;
            }

            String name = file.getFileName().toString();
            Path copy = backup.resolve(name);
            Path source = isReadable(copy) ? copy : previousOf(copy);
            try {
                replace(file, backup.resolve(name + ".broken-" + Files.getLastModifiedTime(file).toMillis()));
                if (!isReadable(source)) {
                    VillageColonyMod.LOGGER.error("VC_SAVE_BACKUP result=lost file={} — estragado e sem cópia boa", file);
                    continue;
                }
                replace(source, file);
                recovered.add(name);
                VillageColonyMod.LOGGER.warn("VC_SAVE_BACKUP result=recovered file={} from={}", file, source.getFileName());
            } catch (IOException failure) {
                VillageColonyMod.LOGGER.error("VC_SAVE_BACKUP result=failed file={}", file, failure);
            }
        }

        return recovered;
    }

    /** Se o jogo consegue abrir este arquivo, e, no das colônias, se o mod consegue ler o que há nele. */
    static boolean isReadable(Path file) {
        if (!Files.isRegularFile(file)) {
            return false;
        }

        try {
            NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
            if (!root.contains("data", NbtElement.COMPOUND_TYPE)) {
                return false;
            }
            return !file.getFileName().toString().startsWith(ColonySavedData.KEY + ".dat")
                    || ColonySavedData.TYPE.deserializer().apply(root.getCompound("data"), null) != null;
        } catch (IOException | RuntimeException broken) {
            return false;
        }
    }

    private static List<Path> ours(Path folder) {
        List<Path> files = new ArrayList<>();
        if (Files.isDirectory(folder)) {
            try (DirectoryStream<Path> found = Files.newDirectoryStream(folder, OURS)) {
                found.forEach(files::add);
            } catch (IOException failure) {
                VillageColonyMod.LOGGER.error("VC_SAVE_BACKUP result=failed folder={}", folder, failure);
            }
        }
        return files;
    }

    private static Path previousOf(Path copy) {
        return copy.resolveSibling(copy.getFileName() + PREVIOUS);
    }

    /** Copia por um arquivo temporário e troca de uma vez: a cópia cortada no meio nunca toma o lugar da boa. */
    private static void replace(Path from, Path to) throws IOException {
        Files.createDirectories(to.getParent());
        Path partial = to.resolveSibling(to.getFileName() + ".tmp");
        Files.copy(from, partial, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        Files.move(partial, to, StandardCopyOption.REPLACE_EXISTING);
    }
}
