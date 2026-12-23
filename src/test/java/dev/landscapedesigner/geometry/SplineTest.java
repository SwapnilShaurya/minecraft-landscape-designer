package dev.landscapedesigner.geometry;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SplineTest {
    @Test
    void openSplineHasOneFewerSegmentsThanPoints() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(5, 0)),
                new ControlPoint(new Vec2(10, 0))), false);
        assertEquals(2, spline.segmentCount());
        assertEquals(2, spline.segments().size());
    }

    @Test
    void closedSplineConnectsLastPointToFirst() {
        Spline spline = new Spline(List.of(
                new ControlPoint(new Vec2(0, 0)),
                new ControlPoint(new Vec2(5, 0)),
                new ControlPoint(new Vec2(5, 5))), true);
        assertEquals(3, spline.segmentCount());
        assertEquals(new Vec2(0, 0), spline.segments().getLast().evaluate(1));
    }

    @Test
    void rejectsInsufficientPoints() {
        assertThrows(IllegalArgumentException.class,
                () -> new Spline(List.of(new ControlPoint(Vec2.ZERO)), false));
    }
}
