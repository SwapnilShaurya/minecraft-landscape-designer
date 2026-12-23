package dev.landscapedesigner.geometry;

import java.util.List;
import java.util.Objects;

/** Captured freehand stroke in designer-plane coordinates. */
public record BrushStroke(List<Vec2> samples, double radius) {
    public BrushStroke {
        samples = List.copyOf(samples);
        if (samples.isEmpty()) throw new IllegalArgumentException("A brush stroke needs a sample");
        if (!Double.isFinite(radius) || radius <= 0.0) {
            throw new IllegalArgumentException("radius must be a finite positive value");
        }
        samples.forEach(sample -> Objects.requireNonNull(sample, "sample"));
    }

    public double approximateLength() {
        double length = 0.0;
        for (int i = 1; i < samples.size(); i++) {
            length += samples.get(i - 1).distanceTo(samples.get(i));
        }
        return length;
    }
}
