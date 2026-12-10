package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 452: o portão longe só serve com a rua do grafo encostada na frente dele. */
class PenStreetTest {

    private static final ColonyPos HUB = new ColonyPos(0, 64, 0);
    private static final ColonyPos TIP = new ColonyPos(20, 64, 0);

    private static final RoadGraph STREET = new RoadGraph(
            List.of(new RoadGraph.Node(HUB, Set.of(RoadGraph.Role.HUB)),
                    new RoadGraph.Node(TIP, Set.of(RoadGraph.Role.ENDPOINT))),
            List.of(new RoadGraph.Edge(HUB, TIP, List.of(HUB, new ColonyPos(10, 64, 0), TIP),
                    RoadGraph.RoadClass.PRIMARY)));

    @Test
    void aGateBesideTheStreetIsLinked() {
        assertTrue(PenStreet.touches(STREET, new BlockPos(10, 64, 2)), "a frente do portão a 2 da rua");
        assertTrue(PenStreet.touches(STREET, new BlockPos(21, 64, -1)), "a frente do portão junto da ponta");
    }

    @Test
    void aGateAwayFromTheStreetIsNot() {
        assertFalse(PenStreet.touches(STREET, new BlockPos(10, 64, 3)), "a 3 da rua não encosta");
        assertFalse(PenStreet.touches(STREET, new BlockPos(40, 64, 0)), "além da ponta");
    }
}
