package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable wireframe mesh derived from a terrain plan, independent of rendering APIs. */
public record TerrainPreviewMesh(List<TerrainPreviewEdge> edges) {
    public TerrainPreviewMesh {
        edges = List.copyOf(edges);
        edges.forEach(edge -> Objects.requireNonNull(edge, "edge"));
    }

    /**
     * Connects neighboring column centers into a height-field wireframe.
     * Only right and forward neighbors are emitted, so each grid edge appears once.
     */
    public static TerrainPreviewMesh fromPlan(TerrainPlan plan) {
        Objects.requireNonNull(plan, "plan");
        Map<Long, TerrainColumn> columns = new HashMap<>();
        plan.columnsByChunk().values().forEach(list -> list.forEach(column ->
                columns.put(key(column.x(), column.z()), column)));

        List<TerrainPreviewEdge> edges = new ArrayList<>();
        for (List<TerrainColumn> chunkColumns : plan.columnsByChunk().values()) {
            for (TerrainColumn column : chunkColumns) {
                if (column.x() != Integer.MAX_VALUE) {
                    TerrainColumn right = columns.get(key(column.x() + 1, column.z()));
                    if (right != null) edges.add(edge(column, right));
                }
                if (column.z() != Integer.MAX_VALUE) {
                    TerrainColumn forward = columns.get(key(column.x(), column.z() + 1));
                    if (forward != null) edges.add(edge(column, forward));
                }
            }
        }
        return new TerrainPreviewMesh(edges);
    }

    private static TerrainPreviewEdge edge(TerrainColumn a, TerrainColumn b) {
        return new TerrainPreviewEdge(
                new Vec3(a.x() + 0.5, a.exactElevation(), a.z() + 0.5),
                new Vec3(b.x() + 0.5, b.exactElevation(), b.z() + 0.5));
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFF_FFFFL);
    }
}
