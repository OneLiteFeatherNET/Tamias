package net.theevilreaper.tamias.common.area.placement.animation;

import net.minestom.server.coordinate.Vec;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TntPositionsTest {

    @Test
    void testAverageUsesTheGivenHeight() {
        Vec average = TntPositions.average(List.of(new Vec(0, 10, 2), new Vec(3, 20, -4)), 5);

        assertEquals(new Vec(1.5, 5, -1), average);
    }

    @Test
    void testTakeNearestRemovesTheNearestPosition() {
        Vec near = new Vec(2, 0, 0);
        Vec far = new Vec(8, 0, 0);
        List<Vec> positions = new ArrayList<>(List.of(far, near));

        assertEquals(near, TntPositions.takeNearest(positions, new Vec(0.5, 50, 0.5)));
        assertEquals(List.of(far), positions);
    }

    @Test
    void testTakeNearestMeasuresToTheBlockCentre() {
        Vec west = new Vec(-2, 0, 0);
        Vec east = new Vec(3, 0, 0);
        List<Vec> positions = new ArrayList<>(List.of(east, west));

        // The corner of the east block is closer, but the centre of the west block wins
        assertEquals(west, TntPositions.takeNearest(positions, new Vec(0.6, 0, 0.5)));
    }

    @Test
    void testTakeNearestReturnsNullWithoutPositions() {
        assertNull(TntPositions.takeNearest(new ArrayList<>(), Vec.ZERO));
    }
}
