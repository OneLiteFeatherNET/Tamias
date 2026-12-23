package net.theevilreaper.tamias.common.util;

import net.minestom.server.utils.Direction;

/**
 * The {@link DirectionFaceHelper} class provides utility methods to handle the direction of a face.
 * It's used to parse a face from a string.
 *
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DirectionFaceHelper {

    /**
     * Parses a face from a string. If the string is empty, the method returns {@link Direction#NORTH}.
     *
     * @param face the face to parse
     * @return the parsed face
     */
    public static Direction parseDirection(String face) {
        if (face.trim().isEmpty()) return Direction.NORTH;

        Direction direction = null;

        var horizontalValues = Direction.HORIZONTAL;

        for (int i = 0; i < horizontalValues.length && direction == null; i++) {
            if (!horizontalValues[i].name().equals(face)) continue;
            direction = horizontalValues[i];
        }
        return direction == null ? Direction.NORTH : direction;
    }

    private DirectionFaceHelper() {
        // Prevent instantiation
    }
}
