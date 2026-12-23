package dev.landscapedesigner.geometry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BrushFootprintTest {
    @Test
    void singleSampleCreatesClosedCircularFootprint() {
        List<Vec2> outline = BrushFootprint.outline(
                new BrushStroke(List.of(new Vec2(4, 7)), 2.0));

        assertEquals(20, outline.size());
        assertEquals(2.0, outline.getFirst().distanceTo(new Vec2(4, 7)), 1.0e-9);
        assertTrue(Math.abs(signedDoubleArea(outline)) > 1.0);
    }

    @Test
    void straightStrokeCreatesAConsistentWidthFootprint() {
        List<Vec2> outline = BrushFootprint.outline(new BrushStroke(
                List.of(new Vec2(0, 0), new Vec2(5, 0)), 1.5));

        assertEquals(4, outline.size());
        assertEquals(3.0, outline.get(0).distanceTo(outline.get(3)), 1.0e-9);
        assertEquals(3.0, outline.get(1).distanceTo(outline.get(2)), 1.0e-9);
        assertTrue(Math.abs(signedDoubleArea(outline)) > 1.0);
    }

    @Test
    void footprintIsImmutable() {
        List<Vec2> outline = BrushFootprint.outline(new BrushStroke(
                List.of(new Vec2(0, 0), new Vec2(2, 1)), 1.0));
        assertThrows(UnsupportedOperationException.class,
                () -> outline.add(new Vec2(3, 3)));
    }

    private static double signedDoubleArea(List<Vec2> points) {
        double area = 0.0;
        for (int i = 0; i < points.size(); i++) {
            Vec2 a = points.get(i);
            Vec2 b = points.get((i + 1) % points.size());
            area += a.x() * b.y() - b.x() * a.y();
        }
        return area;
    }
}
