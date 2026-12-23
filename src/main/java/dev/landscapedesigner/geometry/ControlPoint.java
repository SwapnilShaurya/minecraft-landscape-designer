package dev.landscapedesigner.geometry;

import java.util.Objects;

/**
 * Spline anchor with relative incoming/outgoing Bézier handle offsets.
 * Relative handles preserve their shape when the anchor is moved.
 */
public record ControlPoint(Vec2 anchor, Vec2 incomingHandle, Vec2 outgoingHandle) {
    public ControlPoint {
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(incomingHandle, "incomingHandle");
        Objects.requireNonNull(outgoingHandle, "outgoingHandle");
    }

    public ControlPoint(Vec2 anchor) {
        this(anchor, Vec2.ZERO, Vec2.ZERO);
    }

    public Vec2 incomingPosition() { return anchor.add(incomingHandle); }
    public Vec2 outgoingPosition() { return anchor.add(outgoingHandle); }

    public ControlPoint moveTo(Vec2 newAnchor) {
        return new ControlPoint(newAnchor, incomingHandle, outgoingHandle);
    }
}
