package com.villagecolony.client;

import com.villagecolony.core.worker.model.ProfessionType;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 537: toda profissão do mod tem roupa própria, com algo na cabeça, no molde do aldeão. */
class ProfessionClothingTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/villagecolony");

    /** As faces das peças de {@code VillagerResemblingModel} que a roupa pode pintar: u, v, largura, altura. */
    private static final int[][] MODEL_FACES = {
        {8, 0, 16, 8}, {0, 8, 32, 10},
        {40, 0, 16, 8}, {32, 8, 32, 10},
        {31, 47, 32, 1}, {30, 48, 34, 16},
        {22, 20, 16, 6}, {16, 26, 28, 12},
        {6, 38, 16, 6}, {0, 44, 28, 20},
        {48, 22, 8, 4}, {44, 26, 16, 8},
        {44, 38, 16, 4}, {40, 42, 24, 4},
        {4, 22, 8, 4}, {0, 26, 16, 12},
    };

    @Test
    void everyProfessionHasItsClothes() throws IOException {
        for (ProfessionType profession : ProfessionType.values()) {
            BufferedImage clothes = read(profession);

            assertEquals(64, clothes.getWidth(), profession + ": largura");
            assertEquals(64, clothes.getHeight(), profession + ": altura");
            assertTrue(painted(clothes, 0, 44, 28, 20) > 100, profession + " sem casaco que se veja");
            assertTrue(painted(clothes, 32, 0, 32, 18) > 0, profession + " sem nada na cabeça");
        }
    }

    /** A camada é de recorte: meia transparência apareceria opaca. Pixel fora do molde nunca aparece. */
    @Test
    void theClothesStayInsideTheModelWithoutHalfTransparency() throws IOException {
        for (ProfessionType profession : ProfessionType.values()) {
            BufferedImage clothes = read(profession);

            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) {
                    int alpha = clothes.getRGB(x, y) >>> 24;

                    assertTrue(alpha == 0 || alpha == 255, profession + ": meia transparência em " + x + "," + y);
                    assertTrue(alpha == 0 || onTheModel(x, y), profession + ": pixel fora do molde em " + x + "," + y);
                }
            }
        }
    }

    /** O rosto fica livre: a roupa não cobre os olhos, na sétima linha da cabeça. */
    @Test
    void theEyesAreNeverCovered() throws IOException {
        for (ProfessionType profession : ProfessionType.values()) {
            BufferedImage clothes = read(profession);

            assertEquals(0, painted(clothes, 9, 14, 6, 1) + painted(clothes, 41, 14, 6, 1), profession + " de olho tapado");
        }
    }

    @Test
    void noTwoProfessionsShareTheSameClothes() throws IOException {
        Set<String> seen = new HashSet<>();

        for (ProfessionType profession : ProfessionType.values()) {
            BufferedImage clothes = read(profession);
            StringBuilder pixels = new StringBuilder();

            for (int argb : clothes.getRGB(0, 0, 64, 64, null, 0, 64)) {
                pixels.append(argb).append(' ');
            }

            assertTrue(seen.add(pixels.toString()), profession + " com a roupa de outro ofício");
        }
    }

    @Test
    void whoHasNoProfessionHasNoClothes() {
        assertNull(ProfessionClothing.textureOf(null));
        assertNull(ProfessionClothing.textureOf("PROFESSION_OF_A_NEWER_SERVER"));
        assertFalse(ProfessionClothing.dresses(null, false));
        assertFalse(ProfessionClothing.dresses("MINER", true), "o bebê não usa roupa de ofício");
        assertTrue(ProfessionClothing.dresses("MINER", false));
    }

    private static BufferedImage read(ProfessionType profession) throws IOException {
        net.minecraft.util.Identifier texture = ProfessionClothing.textureOf(profession.name());

        assertTrue(texture != null, profession + " sem textura");
        assertEquals("villagecolony", texture.getNamespace());

        return ImageIO.read(ASSETS.resolve(texture.getPath()).toFile());
    }

    private static int painted(BufferedImage image, int u, int v, int width, int height) {
        int count = 0;

        for (int x = u; x < u + width; x++) {
            for (int y = v; y < v + height; y++) {
                if (image.getRGB(x, y) >>> 24 != 0) {
                    count++;
                }
            }
        }

        return count;
    }

    private static boolean onTheModel(int x, int y) {
        for (int[] face : MODEL_FACES) {
            if (x >= face[0] && x < face[0] + face[2] && y >= face[1] && y < face[1] + face[3]) {
                return true;
            }
        }

        return false;
    }
}
