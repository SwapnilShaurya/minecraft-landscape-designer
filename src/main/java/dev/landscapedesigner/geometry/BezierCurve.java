package dev.landscapedesigner.geometry;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Cubic Bézier segment joining two control points. */
public record BezierCurve(ControlPoint start, ControlPoint end) {
    public BezierCurve {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
    }

    public Vec2 evaluate(double t) {
        double u = clamp01(t);
        Vec2 p0 = start.anchor();
        Vec2 p1 = start.outgoingPosition();
        Vec2 p2 = end.incomingPosition();
        Vec2 p3 = end.anchor();
        double v = 1.0 - u;

        return p0.multiply(v * v * v)
                .add(p1.multiply(3.0 * v * v * u))
                .add(p2.multiply(3.0 * v * u * u))
                .add(p3.multiply(u * u * u));
    }

    public Vec2 derivative(double t) {
        double u = clamp01(t);
        Vec2 p0 = start.anchor();
        Vec2 p1 = start.outgoingPosition();
        Vec2 p2 = end.incomingPosition();
        Vec2 p3 = end.anchor();
        double v = 1.0 - u;

        return p1.subtract(p0).multiply(3.0 * v * v)
                .add(p2.subtract(p1).multiply(6.0 * v * u))
                .add(p3.subtract(p2).multiply(3.0 * u * u));
    }

    public List<Vec2> sample(int divisions) {
        if (divisions < 1) throw new IllegalArgumentException("divisions must be at least 1");
        List<Vec2> points = new ArrayList<>(divisions + 1);
        for (int i = 0; i <= divisions; i++) points.add(evaluate((double) i / divisions));
        return List.copyOf(points);
    }

    public double approximateLength(int divisions) {
        List<Vec2> points = sample(Math.max(1, divisions));
        double length = 0.0;
        for (int i = 1; i < points.size(); i++) {
            length += points.get(i - 1).distanceTo(points.get(i));
        }
        return length;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
