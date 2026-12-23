package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec2;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TerrainPlannerTest {
    private static final TerrainBoundary FOUR_BY_FOUR = new TerrainBoundary(List.of(
            new Vec2(0, 0), new Vec2(4, 0),
            new Vec2(4, 4), new Vec2(0, 4)));

    @Test
    void createsOneColumnPerInteriorBlockCell() {
        TerrainSettings settings = TerrainSettings.hill(5.0, 2.0, 64.0);
        TerrainPlan plan = TerrainPlanner.createPlan(FOUR_BY_FOUR, settings, 0, 0, 100);

        assertEquals(16, plan.totalColumns());
        assertFalse(plan.isEmpty());
        assertTrue(plan.columnsByChunk().values().stream().flatMap(List::stream)
                .allMatch(column -> column.surfaceY() >= 64 && column.surfaceY() <= 69));
    }

    @Test
    void groupsNegativeWorldCoordinatesUsingFloorDivision() {
        TerrainSettings settings = TerrainSettings.hill(4.0, 2.0, 64.0);
        TerrainPlan plan = TerrainPlanner.createPlan(FOUR_BY_FOUR, settings, -2, -2, 100);

        assertTrue(plan.columnsByChunk().containsKey(new ChunkCoordinate(-1, -1)));
        assertTrue(plan.columnsByChunk().containsKey(new ChunkCoordinate(0, 0)));
    }

    @Test
    void rejectsPlansWhoseBoundingAreaExceedsSafetyLimit() {
        TerrainSettings settings = TerrainSettings.hill(4.0, 2.0, 64.0);
        assertThrows(IllegalArgumentException.class,
                () -> TerrainPlanner.createPlan(FOUR_BY_FOUR, settings, 0, 0, 10));
    }

    @Test
    void planAndChunkListsAreImmutable() {
        TerrainSettings settings = TerrainSettings.hill(4.0, 2.0, 64.0);
        TerrainPlan plan = TerrainPlanner.createPlan(FOUR_BY_FOUR, settings, 0, 0, 100);
        assertThrows(UnsupportedOperationException.class, () -> plan.columnsByChunk().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> plan.columnsByChunk().values().iterator().next().clear());
    }
}
