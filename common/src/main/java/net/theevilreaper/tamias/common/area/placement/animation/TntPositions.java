package net.theevilreaper.tamias.common.area.placement.animation;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Helper methods for the block positions of the TNT which are shared by several animations.
 *
 * @author theEvilReaper
 * @version 1.0.0
 * @since 1.0.0
 */
final class TntPositions {

    private TntPositions() {
        // No instance allowed for a utility class
    }

    /**
     * Returns the point with the average x and z of all positions on the given height.
     *
     * @param positions the positions, at least one is required
     * @param y         the height of the returned point
     * @return the average point, it is not aligned to a block
     */
    static Vec average(List<Vec> positions, double y) {
        double sumX = 0;
        double sumZ = 0;
        for (Vec position : positions) {
            sumX += position.x();
            sumZ += position.z();
        }
        return new Vec(sumX / positions.size(), y, sumZ / positions.size());
    }

    /**
     * Takes the position whose block centre is nearest to the given point and removes it from the list. The height is
     * ignored.
     *
     * @param positions the open positions, the taken one is removed
     * @param from      the point to measure the distance from
     * @return the nearest position, null if the list is empty
     */
    static @Nullable Vec takeNearest(List<Vec> positions, Point from) {
        if (positions.isEmpty()) return null;
        int nearest = 0;
        double nearestDistance = Double.MAX_VALUE;
        for (int i = 0; i < positions.size(); i++) {
            Vec position = positions.get(i);
            double dx = position.x() + 0.5 - from.x();
            double dz = position.z() + 0.5 - from.z();
            double distance = dx * dx + dz * dz;
            if (distance < nearestDistance) {
                nearest = i;
                nearestDistance = distance;
            }
        }
        return positions.remove(nearest);
    }
}
