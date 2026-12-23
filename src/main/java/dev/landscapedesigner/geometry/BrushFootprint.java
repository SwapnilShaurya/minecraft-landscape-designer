package dev.landscapedesigner.geometry;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Converts a freehand centerline stroke into a closed footprint polygon. */
public final class BrushFootprint {
    private static final int CIRCLE_SEGMENTS = 20;

    private BrushFootprint() { }

    public static List<Vec2> outline(BrushStroke stroke) {
        Objects.requireNonNull(stroke, "stroke");
        List<Vec2> samples = stroke.samples();
        double radius = stroke.radius();
        if (samples.size() == 1) {
            Vec2 center = samples.getFirst();
            List<Vec2> circle = new ArrayList<>(CIRCLE_SEGMENTS);
            for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
                double angle = Math.PI * 2.0 * i / CIRCLE_SEGMENTS;
                circle.add(center.add(new Vec2(Math.cos(angle), Math.sin(angle)).multiply(radius)));
            }
            return List.copyOf(circle);
        }

        List<Vec2> left = new ArrayList<>(samples.size());
        List<Vec2> right = new ArrayList<>(samples.size());
        for (int i = 0; i < samples.size(); i++) {
            Vec2 current = samples.get(i);
            Vec2 tangent;
            if (i == 0) {
                tangent = samples.get(1).subtract(current).normalized();
            } else if (i == samples.size() - 1) {
                tangent = current.subtract(samples.get(i - 1)).normalized();
            } else {
                tangent = samples.get(i + 1).subtract(samples.get(i - 1)).normalized();
                if (tangent.lengthSquared() < 1.0e-12) {
                    tangent = samples.get(i + 1).subtract(current).normalized();
                }
            }
            Vec2 normal = tangent.perpendicular();
            left.add(current.add(normal.multiply(radius)));
            right.add(current.subtract(normal.multiply(radius)));
        }

        List<Vec2> polygon = new ArrayList<>(left.size() + right.size());
        polygon.addAll(left);
        for (int i = right.size() - 1; i >= 0; i--) polygon.add(right.get(i));
        return List.copyOf(polygon);
    }
}
