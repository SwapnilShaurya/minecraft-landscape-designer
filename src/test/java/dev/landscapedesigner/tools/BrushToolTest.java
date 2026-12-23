package dev.landscapedesigner.tools;

import dev.landscapedesigner.core.DesignSession;
import dev.landscapedesigner.geometry.Vec2;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BrushToolTest {
    @Test
    void recordsStrokeAndFiltersSamplesByConfiguredSpacing() {
        DesignSession session = new DesignSession();
        BrushTool brush = new BrushTool(session);

        assertTrue(brush.pointerDown(new Vec2(0, 0)));
        assertFalse(brush.pointerMove(new Vec2(0.2, 0)));
        assertTrue(brush.pointerMove(new Vec2(1, 0)));
        assertTrue(brush.pointerUp());

        var snapshot = session.snapshot();
        assertEquals(1, snapshot.brushStrokes().size());
        assertEquals(2, snapshot.brushStrokes().getFirst().samples().size());
        assertFalse(snapshot.activeBrushSamples().isEmpty() == false
                && brush.pointerUp());
    }

    @Test
    void switchingAwayFromBrushCancelsUnfinishedStroke() {
        DesignSession session = new DesignSession();
        BrushTool brush = new BrushTool(session);
        brush.pointerDown(new Vec2(0, 0));

        session.setMode(dev.landscapedesigner.core.DesignMode.SELECT);

        assertTrue(session.snapshot().activeBrushSamples().isEmpty());
        assertFalse(brush.pointerUp());
    }
}
