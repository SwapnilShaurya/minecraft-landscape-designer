package dev.landscapedesigner.geometry;

import java.util.ArrayList;
import java.util.List;

/** Immutable open or closed sequence of Bézier control points. */
public record Spline(List<ControlPoint> points, boolean closed) {
    public Spline {
        points = List.copyOf(points);
        if (points.size() < 2) {
            throw new IllegalArgumentException("A spline requires at least two control points");
        }
    }

    public int segmentCount() { return closed ? points.size() : points.size() - 1; }

    public List<BezierCurve> segments() {
        List<BezierCurve> result = new ArrayList<>(segmentCount());
        for (int i = 0; i < segmentCount(); i++) {
            result.add(new BezierCurve(points.get(i), points.get((i + 1) % points.size())));
        }
        return List.copyOf(result);
    }

    public double approximateLength(int divisionsPerSegment) {
        return segments().stream()
                .mapToDouble(curve -> curve.approximateLength(divisionsPerSegment))
                .sum();
    }
}
