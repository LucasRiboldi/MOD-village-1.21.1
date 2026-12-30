package com.villagecolony.core.coordination;

import com.villagecolony.core.coordination.BlockReserve.StockClass;
import com.villagecolony.core.type.ResourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** ADR-062, Regra 340: a reserva de cada bloco sai da classe dele, medida nas vilas geradas. */
class BlockReserveTest {

    @Test
    void aPieceTheVillagesUseByTheThousandIsAVillagePieceAndKeepsTwelve() {
        assertEquals(StockClass.VILLAGE, BlockReserve.classOf("minecraft:oak_stairs", true));
        assertEquals(48, BlockReserve.reserveOf("minecraft:oak_stairs", true));
    }

    @Test
    void aWorkbenchTheVillagesHaveUnderTenOfIsSpecialAndKeepsOne() {
        assertEquals(StockClass.SPECIAL, BlockReserve.classOf("minecraft:crafting_table", true));
        assertEquals(StockClass.SPECIAL, BlockReserve.classOf("minecraft:stone_bricks", true));
        assertEquals(2, BlockReserve.reserveOf("minecraft:cartography_table", true));
    }

    @Test
    void aCraftedBlockOutsideTheVillagesKeepsFour() {
        assertEquals(StockClass.CRAFTED, BlockReserve.classOf("minecraft:glass", true));
        assertEquals(16, BlockReserve.reserveOf("minecraft:polished_andesite", true));
    }

    /**
     * Regra 799 (jogo da 0.4.347: 74 fornalhas e 109 baús feitos para a reserva, e o fundidor parado sem pedregulho): peça de
     * oficina não é tijolo, e quatro bastam.
     */
    @Test
    void aWorkshopPieceKeepsFour() {
        for (String piece : new String[] {"minecraft:furnace", "minecraft:chest", "minecraft:barrel", "minecraft:composter",
                "minecraft:grindstone", "minecraft:cauldron"}) {
            assertEquals(StockClass.FEW, BlockReserve.classOf(piece, true), piece);
            assertEquals(4, BlockReserve.reserveOf(piece, true), piece);
        }

        assertEquals(2, BlockReserve.reserveOf("minecraft:blast_furnace", true), "a que já guardava menos continua");
    }

    /** Regra 647: quatro velas de cada cor. */
    @Test
    void eachColourOfCandleKeepsFour() {
        for (String candle : new String[] {"minecraft:candle", "minecraft:red_candle", "minecraft:light_blue_candle"}) {
            assertEquals(StockClass.FEW, BlockReserve.classOf(candle, true));
            assertEquals(4, BlockReserve.reserveOf(candle, true));
        }
    }

    /** Regra 715: cama, estandarte e barco quase não empilham, e fica um de cada. */
    @Test
    void whatBarelyStacksKeepsOne() {
        for (String boat : new String[] {"minecraft:oak_boat", "minecraft:cherry_chest_boat", "minecraft:bamboo_raft",
                "minecraft:blue_bed", "minecraft:pink_banner"}) {
            assertEquals(1, BlockReserve.reserveOf(boat, true));
        }
    }

    @Test
    void whatTheVillagerTakesFromTheWorldIsRawUpTo256() {
        assertEquals(StockClass.RAW, BlockReserve.classOf("minecraft:oak_log", false));
        assertEquals(StockClass.RAW, BlockReserve.classOf("minecraft:stone", true), "a pedra tem receita, e é natural");
        assertEquals(256, BlockReserve.reserveOf("minecraft:wheat", true));
    }

    @Test
    void theModBenchesAreNeverStocked() {
        assertEquals(StockClass.NEVER, BlockReserve.classOf("villagecolony:carpenter_bench", true));
        assertEquals(0, BlockReserve.reserveOf("villagecolony:miner_bench", true));
    }

    @Test
    void theResourceTypesFollowTheirProduction() {
        assertEquals(48, BlockReserve.reserveOf(ResourceType.OAK_PLANKS));
        assertEquals(16, BlockReserve.reserveOf(ResourceType.GLASS));
        assertEquals(256, BlockReserve.reserveOf(ResourceType.OAK_LOG));
    }
}
