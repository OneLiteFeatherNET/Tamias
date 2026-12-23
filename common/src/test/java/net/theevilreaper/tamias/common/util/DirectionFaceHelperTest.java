package net.theevilreaper.tamias.common.util;

import net.minestom.server.utils.Direction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DirectionFaceHelperTest {

    @ParameterizedTest
    @ValueSource(strings = { "NORTH", "SOUTH", "EAST", "WEST" })
    void testValidDirectionParsing(String face) {
        Direction parsedDirection = DirectionFaceHelper.parseDirection(face);
        assertNotNull(parsedDirection);
        assertNotEquals(Direction.UP, parsedDirection);
        assertNotEquals(Direction.DOWN, parsedDirection);
    }

    @Test
    void testInvalidDirectionParsing() {
        assertEquals(Direction.NORTH, DirectionFaceHelper.parseDirection("INVALID"));
        assertEquals(Direction.NORTH, DirectionFaceHelper.parseDirection(""));
    }
}
