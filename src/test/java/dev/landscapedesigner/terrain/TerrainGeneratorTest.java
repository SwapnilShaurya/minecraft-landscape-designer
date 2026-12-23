package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec2;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TerrainGeneratorTest {
    private static final List<Vec2> SQUARE = List.of(
            new Vec2(0, 0), new Vec2(10, 0),
            new Vec2(10, 10), new Vec2(0, 10));

    @Test
    void hillRisesSmoothlyFromBoundaryToConfiguredHeight() {
        TerrainSettings settings = TerrainSettings.hill(12.0, 2.0, 64.0);

        assertEquals(64.0, TerrainGenerator.heightAt(SQUARE, new Vec2(0, 5), settings), 1.0e-9);
        assertEquals(76.0, TerrainGenerator.heightAt(SQUARE, new Vec2(5, 5), settings), 1.0e-9);
        assertEquals(64.0, TerrainGenerator.heightAt(SQUARE, new Vec2(-1, 5), settings), 1.0e-9);
        assertTrue(TerrainGenerator.heightAt(SQUARE, new Vec2(0.5, 5), settings) > 64.0);
        assertTrue(TerrainGenerator.heightAt(SQUARE, new Vec2(0.5, 5), settings) < 76.0);
    }

    @Test
    void valleyLowersTerrainByConfiguredDepth() {
        TerrainSettings settings = new TerrainSettings(
                TerrainProfile.VALLEY, 9.0, 2.0, 1.0, 70.0);

        assertEquals(61.0, TerrainGenerator.heightAt(SQUARE, new Vec2(5, 5), settings), 1.0e-9);
        assertEquals(70.0, TerrainGenerator.heightAt(SQUARE, new Vec2(0, 5), settings), 1.0e-9);
    }

    @Test
    void plateauUsesAFlatInteriorAndAProgressiveShoulder() {
        TerrainSettings settings = new TerrainSettings(
                TerrainProfile.PLATEAU, 8.0, 2.0, 1.0, 60.0);

        assertEquals(68.0, TerrainGenerator.heightAt(SQUARE, new Vec2(5, 5), settings), 1.0e-9);
        assertEquals(60.0, TerrainGenerator.heightAt(SQUARE, new Vec2(0, 5), settings), 1.0e-9);
    }

    @Test
    void calculatesNearestDistanceToPolygonBoundary() {
        assertEquals(3.0, TerrainGenerator.distanceToBoundary(SQUARE, new Vec2(3, 5)), 1.0e-9);
        assertEquals(0.0, TerrainGenerator.distanceToBoundary(SQUARE, new Vec2(0, 5)), 1.0e-9);
    }

    @Test
    void rejectsInvalidBoundariesAndCoordinates() {
        TerrainSettings settings = TerrainSettings.hill(10, 3, 64);
        assertThrows(IllegalArgumentException.class,
                () -> TerrainGenerator.heightAt(List.of(new Vec2(0, 0), new Vec2(1, 1)),
                        Vec2.ZERO, settings));
        assertThrows(IllegalArgumentException.class,
                () -> TerrainGenerator.heightAt(SQUARE, new Vec2(Double.NaN, 1), settings));
        assertThrows(IllegalArgumentException.class,
                () -> new TerrainSettings(TerrainProfile.HILL, 0, 2, 1, 64));
    }
}
