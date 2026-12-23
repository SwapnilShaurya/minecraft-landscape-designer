package dev.landscapedesigner.terrain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Immutable, deterministic terrain column plan grouped by chunk coordinates. */
public record TerrainPlan(Map<ChunkCoordinate, List<TerrainColumn>> columnsByChunk) {
    public TerrainPlan {
        Objects.requireNonNull(columnsByChunk, "columnsByChunk");
        Map<ChunkCoordinate, List<TerrainColumn>> copy = new TreeMap<>();
        columnsByChunk.forEach((chunk, columns) -> {
            Objects.requireNonNull(chunk, "chunk coordinate");
            List<TerrainColumn> sorted = new ArrayList<>(columns);
            sorted.sort((a, b) -> {
                int zOrder = Integer.compare(a.z(), b.z());
                return zOrder != 0 ? zOrder : Integer.compare(a.x(), b.x());
            });
            copy.put(chunk, List.copyOf(sorted));
        });
        columnsByChunk = Collections.unmodifiableMap(copy);
    }

    public int totalColumns() {
        return columnsByChunk.values().stream().mapToInt(List::size).sum();
    }

    public boolean isEmpty() {
        return columnsByChunk.isEmpty();
    }
}
