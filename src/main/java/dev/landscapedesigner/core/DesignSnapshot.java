package dev.landscapedesigner.core;

import dev.landscapedesigner.geometry.BrushStroke;
import dev.landscapedesigner.geometry.ControlPoint;
import dev.landscapedesigner.geometry.Vec2;

import java.util.List;

/** Immutable view of the current editor document, safe for preview consumers. */
public record DesignSnapshot(
        List<ControlPoint> curvePoints,
        boolean curveClosed,
        List<BrushStroke> brushStrokes,
        List<Vec2> activeBrushSamples,
        int selectedPointIndex,
        DesignMode mode,
        DesignSettings settings
) {
    public DesignSnapshot {
        curvePoints = List.copyOf(curvePoints);
        brushStrokes = List.copyOf(brushStrokes);
        activeBrushSamples = List.copyOf(activeBrushSamples);
    }
}
