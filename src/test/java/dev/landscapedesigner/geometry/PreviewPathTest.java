package dev.landscapedesigner.geometry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PreviewPathTest {
    @Test
    void projectsDesignerCoordinatesOntoHorizontalWorldPlane() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(4, 0))), false);

        PreviewPath preview = PreviewPath.fromSpline(spline, 1.0, 72.0);

        assertEquals(new Vec3(0, 72, 0), preview.points().getFirst());
        assertEquals(new Vec3(4, 72, 0), preview.points().getLast());
        assertEquals(4.0, preview.approximateLength(), 1.0e-6);
        assertFalse(preview.closed());
    }

    @Test
    void preservesClosedSplineMetadataAndReturnsImmutablePoints() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(4, 0)),
                new ControlPoint(new Vec2(2, 3))), true);

        PreviewPath preview = PreviewPath.fromSpline(spline, 0.5, 64.0);

        assertTrue(preview.closed());
        assertEquals(preview.points().getFirst(), preview.points().getLast());
        assertThrows(UnsupportedOperationException.class, () -> preview.points().clear());
    }

    @Test
    void rejectsInvalidElevationAndSpacing() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(1, 0))), false);

        assertThrows(IllegalArgumentException.class,
                () -> PreviewPath.fromSpline(spline, 1.0, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> PreviewPath.fromSpline(spline, 0.0, 64.0));
    }
}
