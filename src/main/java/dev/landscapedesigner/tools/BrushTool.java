package dev.landscapedesigner.tools;

import dev.landscapedesigner.core.DesignSession;
import dev.landscapedesigner.core.DesignMode;
import dev.landscapedesigner.geometry.Vec2;

import java.util.Objects;

/** Pointer-style interface for recording freehand strokes into a design session. */
public final class BrushTool {
    private final DesignSession session;

    public BrushTool(DesignSession session) {
        this.session = Objects.requireNonNull(session, "session");
    }

    public boolean pointerDown(Vec2 position) {
        if (session.mode() != DesignMode.BRUSH) session.setMode(DesignMode.BRUSH);
        return session.beginBrushStroke(position);
    }

    public boolean pointerMove(Vec2 position) {
        return session.appendBrushSample(position);
    }

    public boolean pointerUp() {
        return session.finishBrushStroke();
    }

    public boolean cancel() {
        return session.cancelBrushStroke();
    }
}
