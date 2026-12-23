package dev.landscapedesigner.core;

import dev.landscapedesigner.geometry.Vec2;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DesignSessionTest {
    @Test
    void addsSelectsMovesAndDeletesControlPoints() {
        DesignSession session = new DesignSession();
        int first = session.addControlPoint(new Vec2(1, 2));
        int second = session.addControlPoint(new Vec2(5, 6));

        assertEquals(0, first);
        assertEquals(1, second);
        assertTrue(session.selectControlPoint(0));
        assertTrue(session.moveSelectedPoint(new Vec2(3, 4)));
        assertEquals(new Vec2(3, 4), session.snapshot().curvePoints().getFirst().anchor());

        assertTrue(session.removeSelectedPoint());
        assertEquals(1, session.snapshot().curvePoints().size());
    }

    @Test
    void closedCurveRequiresAtLeastThreePoints() {
        DesignSession session = new DesignSession();
        session.addControlPoint(new Vec2(0, 0));
        session.addControlPoint(new Vec2(1, 0));
        assertFalse(session.setCurveClosed(true));

        session.addControlPoint(new Vec2(1, 1));
        assertTrue(session.setCurveClosed(true));
        assertTrue(session.snapshot().curveClosed());
    }

    @Test
    void snapshotsAreImmutableCopies() {
        DesignSession session = new DesignSession();
        session.addControlPoint(new Vec2(0, 0));
        var snapshot = session.snapshot();
        session.addControlPoint(new Vec2(1, 1));

        assertEquals(1, snapshot.curvePoints().size());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.curvePoints().clear());
    }

    @Test
    void movingPointPreservesItsRelativeHandles() {
        DesignSession session = new DesignSession();
        session.addControlPoint(new Vec2(2, 3));
        session.setSelectedHandles(new Vec2(-1, 0), new Vec2(1, 0));
        session.moveSelectedPoint(new Vec2(8, 9));

        var point = session.snapshot().curvePoints().getFirst();
        assertEquals(new Vec2(7, 9), point.incomingPosition());
        assertEquals(new Vec2(9, 9), point.outgoingPosition());
    }
}
