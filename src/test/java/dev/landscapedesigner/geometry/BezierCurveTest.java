package dev.landscapedesigner.geometry;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BezierCurveTest {
    @Test
    void straightLineCurveHasExpectedEndpointsAndMidpoint() {
        ControlPoint start = new ControlPoint(new Vec2(0, 0), Vec2.ZERO, new Vec2(3, 0));
        ControlPoint end = new ControlPoint(new Vec2(10, 0), new Vec2(-3, 0), Vec2.ZERO);
        BezierCurve curve = new BezierCurve(start, end);

        assertEquals(new Vec2(0, 0), curve.evaluate(0));
        assertEquals(new Vec2(10, 0), curve.evaluate(1));
        assertEquals(5.0, curve.evaluate(0.5).x(), 1.0e-9);
        assertEquals(0.0, curve.evaluate(0.5).y(), 1.0e-9);
    }

    @Test
    void parameterIsClampedToCurveDomain() {
        BezierCurve curve = new BezierCurve(new ControlPoint(new Vec2(2, 4)),
                new ControlPoint(new Vec2(8, 4)));
        assertEquals(curve.evaluate(0), curve.evaluate(-10));
        assertEquals(curve.evaluate(1), curve.evaluate(10));
    }

    @Test
    void samplingIncludesBothEndpoints() {
        BezierCurve curve = new BezierCurve(new ControlPoint(new Vec2(1, 2)),
                new ControlPoint(new Vec2(9, 2)));
        var points = curve.sample(12);
        assertEquals(13, points.size());
        assertEquals(curve.evaluate(0), points.getFirst());
        assertEquals(curve.evaluate(1), points.getLast());
    }
}
