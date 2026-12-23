package dev.landscapedesigner.geometry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShapeSamplerTest {
    @Test
    void samplesStraightSplineAtApproximatelyRequestedSpacing() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(10, 0))), false);

        List<Vec2> points = ShapeSampler.sampleBySpacing(spline, 2.0);

        assertEquals(new Vec2(0, 0), points.getFirst());
        assertEquals(new Vec2(10, 0), points.getLast());
        assertEquals(6, points.size());
        for (int i = 1; i < points.size(); i++) {
            assertEquals(2.0, points.get(i - 1).distanceTo(points.get(i)), 1.0e-6);
        }
    }

    @Test
    void doesNotRestartSpacingAtSplineSegmentBoundaries() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(3, 0)),
                new ControlPoint(new Vec2(6, 0))), false);

        List<Vec2> points = ShapeSampler.sampleBySpacing(spline, 2.0);

        assertEquals(new Vec2(0, 0), points.getFirst());
        assertEquals(new Vec2(6, 0), points.getLast());
        assertEquals(4, points.size());
        assertEquals(2.0, points.get(1).x(), 1.0e-5);
        assertEquals(4.0, points.get(2).x(), 1.0e-5);
    }

    @Test
    void rejectsNonPositiveSpacing() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(1, 0))), false);

        assertThrows(IllegalArgumentException.class,
                () -> ShapeSampler.sampleBySpacing(spline, 0.0));
    }
}
