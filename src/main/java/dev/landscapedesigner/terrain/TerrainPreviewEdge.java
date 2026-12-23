package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec3;

import java.util.Objects;

/** One wireframe edge in a generated terrain preview mesh. */
public record TerrainPreviewEdge(Vec3 start, Vec3 end) {
    public TerrainPreviewEdge {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
    }
}
