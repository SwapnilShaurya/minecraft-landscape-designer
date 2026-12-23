package dev.landscapedesigner.core;

import dev.landscapedesigner.geometry.BrushStroke;
import dev.landscapedesigner.geometry.ControlPoint;
import dev.landscapedesigner.geometry.Vec2;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Mutable editing document owned by the client editor.
 *
 * All mutations are intended to run on the Minecraft client thread. Consumers
 * should use snapshot() when they need a stable view for rendering or preview.
 */
public final class DesignSession {
    private final List<ControlPoint> curvePoints = new ArrayList<>();
    private final List<BrushStroke> brushStrokes = new ArrayList<>();
    private final List<Vec2> activeBrushSamples = new ArrayList<>();

    private DesignMode mode = DesignMode.CURVE;
    private DesignSettings settings = DesignSettings.DEFAULT;
    private int selectedPointIndex = -1;
    private boolean curveClosed;
    private boolean brushStrokeActive;

    public DesignMode mode() {
        return mode;
    }

    public void setMode(DesignMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        if (mode != DesignMode.BRUSH) {
            cancelBrushStroke();
        }
    }

    public DesignSettings settings() {
        return settings;
    }

    public void setSettings(DesignSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public int addControlPoint(Vec2 position) {
        Objects.requireNonNull(position, "position");
        if (curveClosed) {
            throw new IllegalStateException("Reopen the curve before adding another point");
        }
        curvePoints.add(new ControlPoint(position));
        selectedPointIndex = curvePoints.size() - 1;
        return selectedPointIndex;
    }

    public boolean selectControlPoint(int index) {
        if (index < 0 || index >= curvePoints.size()) {
            selectedPointIndex = -1;
            return false;
        }
        selectedPointIndex = index;
        return true;
    }

    public boolean moveSelectedPoint(Vec2 position) {
        Objects.requireNonNull(position, "position");
        if (!hasSelection()) return false;
        curvePoints.set(selectedPointIndex, curvePoints.get(selectedPointIndex).moveTo(position));
        return true;
    }

    public boolean setSelectedHandles(Vec2 incomingOffset, Vec2 outgoingOffset) {
        Objects.requireNonNull(incomingOffset, "incomingOffset");
        Objects.requireNonNull(outgoingOffset, "outgoingOffset");
        if (!hasSelection()) return false;
        ControlPoint selected = curvePoints.get(selectedPointIndex);
        curvePoints.set(selectedPointIndex,
                new ControlPoint(selected.anchor(), incomingOffset, outgoingOffset));
        return true;
    }

    public boolean removeSelectedPoint() {
        if (!hasSelection()) return false;
        curvePoints.remove(selectedPointIndex);
        selectedPointIndex = curvePoints.isEmpty()
                ? -1
                : Math.min(selectedPointIndex, curvePoints.size() - 1);
        if (curvePoints.size() < 3) curveClosed = false;
        return true;
    }

    public boolean setCurveClosed(boolean closed) {
        if (closed && curvePoints.size() < 3) return false;
        curveClosed = closed;
        return true;
    }

    public boolean beginBrushStroke(Vec2 firstSample) {
        Objects.requireNonNull(firstSample, "firstSample");
        if (mode != DesignMode.BRUSH || brushStrokeActive) return false;
        activeBrushSamples.clear();
        activeBrushSamples.add(firstSample);
        brushStrokeActive = true;
        return true;
    }

    public boolean appendBrushSample(Vec2 sample) {
        Objects.requireNonNull(sample, "sample");
        if (!brushStrokeActive) return false;
        Vec2 last = activeBrushSamples.getLast();
        if (last.distanceTo(sample) < settings.brushSampleSpacing()) return false;
        activeBrushSamples.add(sample);
        return true;
    }

    public boolean finishBrushStroke() {
        if (!brushStrokeActive) return false;
        if (!activeBrushSamples.isEmpty()) {
            brushStrokes.add(new BrushStroke(activeBrushSamples, settings.brushRadius()));
        }
        activeBrushSamples.clear();
        brushStrokeActive = false;
        return true;
    }

    public boolean cancelBrushStroke() {
        if (!brushStrokeActive) return false;
        activeBrushSamples.clear();
        brushStrokeActive = false;
        return true;
    }

    public boolean removeLastBrushStroke() {
        if (brushStrokes.isEmpty()) return false;
        brushStrokes.removeLast();
        return true;
    }

    public DesignSnapshot snapshot() {
        return new DesignSnapshot(curvePoints, curveClosed, brushStrokes,
                activeBrushSamples, selectedPointIndex, mode, settings);
    }

    public void clear() {
        curvePoints.clear();
        brushStrokes.clear();
        activeBrushSamples.clear();
        selectedPointIndex = -1;
        curveClosed = false;
        brushStrokeActive = false;
    }

    private boolean hasSelection() {
        return selectedPointIndex >= 0 && selectedPointIndex < curvePoints.size();
    }
}
