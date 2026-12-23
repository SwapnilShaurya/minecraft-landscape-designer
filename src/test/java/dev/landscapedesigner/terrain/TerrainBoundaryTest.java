package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.ControlPoint;
import dev.landscapedesigner.geometry.Spline;
import dev.landscapedesigner.geometry.Vec2;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TerrainBoundaryTest {
    @Test
    void samplesClosedSplineIntoImmutableFootprintWithoutDuplicateEndpoint() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(8, 0)),
                new ControlPoint(new Vec2(4, 7))), true);

        TerrainBoundary boundary = TerrainBoundary.fromSpline(spline, 0.5);

        assertTrue(boundary.points().size() >= 3);
        assertNotEquals(boundary.points().getFirst(), boundary.points().getLast());
        assertThrows(UnsupportedOperationException.class, () -> boundary.points().clear());
    }

    @Test
    void rejectsOpenAndDegenerateBoundaries() {
        Spline open = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(5, 0)),
                new ControlPoint(new Vec2(5, 5))), false);
        assertThrows(IllegalArgumentException.class, () -> TerrainBoundary.fromSpline(open, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new TerrainBoundary(List.of(
                new Vec2(0, 0), new Vec2(1, 1), new Vec2(2, 2))));
    }
}
