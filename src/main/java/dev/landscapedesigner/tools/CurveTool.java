package dev.landscapedesigner.tools;

import dev.landscapedesigner.core.DesignSession;
import dev.landscapedesigner.geometry.Vec2;

import java.util.Objects;

/** Commands for creating and editing the session's Bézier control-point chain. */
public final class CurveTool {
    private final DesignSession session;

    public CurveTool(DesignSession session) {
        this.session = Objects.requireNonNull(session, "session");
    }

    public int placePoint(Vec2 position) {
        return session.addControlPoint(position);
    }

    public boolean selectPoint(int index) {
        return session.selectControlPoint(index);
    }

    public boolean dragSelectedAnchor(Vec2 position) {
        return session.moveSelectedPoint(position);
    }

    public boolean setSelectedHandles(Vec2 incomingOffset, Vec2 outgoingOffset) {
        return session.setSelectedHandles(incomingOffset, outgoingOffset);
    }

    public boolean deleteSelectedPoint() {
        return session.removeSelectedPoint();
    }

    public boolean setClosed(boolean closed) {
        return session.setCurveClosed(closed);
    }
}
