package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.ShapeSampler;
import dev.landscapedesigner.geometry.Spline;
import dev.landscapedesigner.geometry.Vec2;

import java.util.List;
import java.util.Objects;

/** Immutable polygon footprint sampled from a closed designer spline. */
public record TerrainBoundary(List<Vec2> points) {
    private static final double AREA_EPSILON = 1.0e-8;

    public TerrainBoundary {
        points = List.copyOf(points);
        if (points.size() < 3) {
            throw new IllegalArgumentException("A terrain boundary requires at least three points");
        }
        points.forEach(point -> {
            Objects.requireNonNull(point, "boundary point");
            if (!Double.isFinite(point.x()) || !Double.isFinite(point.y())) {
                throw new IllegalArgumentException("Boundary coordinates must be finite");
            }
        });
        if (Math.abs(signedDoubleArea(points)) <= AREA_EPSILON) {
            throw new IllegalArgumentException("A terrain boundary must enclose a non-zero area");
        }
    }

    /** Converts a closed Bézier spline into a sampled polygon footprint. */
    public static TerrainBoundary fromSpline(Spline spline, double spacing) {
        Objects.requireNonNull(spline, "spline");
        if (!spline.closed()) {
            throw new IllegalArgumentException("Terrain boundaries require a closed spline");
        }
        List<Vec2> sampled = ShapeSampler.sampleBySpacing(spline, spacing);
        // Closed splines include their first point again as the final sample.
        if (sampled.size() > 1 && sampled.getFirst().equals(sampled.getLast())) {
            sampled = sampled.subList(0, sampled.size() - 1);
        }
        return new TerrainBoundary(sampled);
    }

    private static double signedDoubleArea(List<Vec2> vertices) {
        double area = 0.0;
        for (int i = 0; i < vertices.size(); i++) {
            Vec2 current = vertices.get(i);
            Vec2 next = vertices.get((i + 1) % vertices.size());
            area += current.x() * next.y() - next.x() * current.y();
        }
        return area;
    }
}
