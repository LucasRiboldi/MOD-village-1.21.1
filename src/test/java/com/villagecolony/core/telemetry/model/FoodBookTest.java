package com.villagecolony.core.telemetry.model;

import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.telemetry.model.FoodBook.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O registro de comida — Regra 787. */
class FoodBookTest {

    @Test
    void theSameFactIsSummedAndTheOthersStayApart() {
        FoodBook book = new FoodBook();
        book.add(Kind.HARVESTED, "carrot", "farm", 3, 0);
        book.add(Kind.HARVESTED, "carrot", "farm", 2, 0);
        book.add(Kind.COOKED, "cookie", "a1b2c3d4", 8, 140);
        book.add(Kind.COOKED, "cookie", "a1b2c3d4", 8, 160);
        book.add(Kind.MISSING, "egg", "cake: none stored", 1, 0);

        assertEquals(List.of(
                new Row(Kind.HARVESTED, "carrot", "farm", 2, 5, 0),
                new Row(Kind.COOKED, "cookie", "a1b2c3d4", 2, 16, 300),
                new Row(Kind.MISSING, "egg", "cake: none stored", 1, 1, 0)), book.take());
    }

    @Test
    void whatWasTakenIsNotWrittenAgain() {
        FoodBook book = new FoodBook();
        book.add(Kind.EATEN, "bread", "supper", 4, 0);
        book.take();

        assertTrue(book.take().isEmpty());
    }

    @Test
    void nothingIsNotAFact() {
        FoodBook book = new FoodBook();
        book.add(Kind.HARVESTED, "wheat", "farm", 0, 0);

        assertTrue(book.take().isEmpty());
    }
}
