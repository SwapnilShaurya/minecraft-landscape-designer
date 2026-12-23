package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec2;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TerrainPreviewMeshTest {
    @Test
    void connectsEachAdjacentGridPairExactlyOnce() {
        TerrainBoundary boundary = new TerrainBoundary(List.of(
                new Vec2(0, 0), new Vec2(2, 0),
                new Vec2(2, 2), new Vec2(0, 2)));
        TerrainSettings settings = TerrainSettings.hill(4.0, 2.0, 64.0);
        TerrainPlan plan = TerrainPlanner.createPlan(boundary, settings, 0, 0, 16);

        TerrainPreviewMesh mesh = TerrainPreviewMesh.fromPlan(plan);

        assertEquals(4, mesh.edges().size());
        assertTrue(mesh.edges().stream().allMatch(edge ->
                edge.start().y() >= 64.0 && edge.end().y() >= 64.0));
    }

    @Test
    void emptyPlanProducesEmptyMesh() {
        TerrainPreviewMesh mesh = TerrainPreviewMesh.fromPlan(new TerrainPlan(java.util.Map.of()));
        assertTrue(mesh.edges().isEmpty());
    }

    @Test
    void meshEdgesAreImmutable() {
        TerrainPreviewMesh mesh = new TerrainPreviewMesh(List.of());
        assertThrows(UnsupportedOperationException.class, () -> mesh.edges().clear());
    }
}
