package dev.landscapedesigner.geometry;

import java.util.List;
import java.util.Objects;

/**
 * Immutable world-space path produced from an editable 2D spline.
 *
 * Designer X maps to world X, designer Y maps to world Z, and elevation is
 * supplied separately. This data does not read or modify Minecraft world state.
 */
public record PreviewPath(List<Vec3> points, boolean closed) {
    public PreviewPath {
        points = List.copyOf(points);
        if (points.size() < 2) {
            throw new IllegalArgumentException("A preview path requires at least two points");
        }
        points.forEach(Objects::requireNonNull);
    }

    /** Projects a spline onto the horizontal world plane at the supplied elevation. */
    public static PreviewPath fromSpline(Spline spline, double spacing, double elevation) {
        Objects.requireNonNull(spline, "spline");
        if (!Double.isFinite(elevation)) {
            throw new IllegalArgumentException("elevation must be finite");
        }
        List<Vec3> worldPoints = ShapeSampler.sampleBySpacing(spline, spacing).stream()
                .map(point -> new Vec3(point.x(), elevation, point.y()))
                .toList();
        return new PreviewPath(worldPoints, spline.closed());
    }

    public double approximateLength() {
        double length = 0.0;
        for (int i = 1; i < points.size(); i++) {
            length += points.get(i - 1).distanceTo(points.get(i));
        }
        return length;
    }
}
