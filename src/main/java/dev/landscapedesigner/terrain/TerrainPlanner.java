package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Converts a procedural height field into a bounded, immutable, chunk-grouped column plan.
 * It deliberately has no Minecraft world access and performs no block modifications.
 */
public final class TerrainPlanner {
    private TerrainPlanner() { }

    public static TerrainPlan createPlan(
            TerrainBoundary boundary,
            TerrainSettings settings,
            int originX,
            int originZ,
            int maximumColumns
    ) {
        Objects.requireNonNull(boundary, "boundary");
        Objects.requireNonNull(settings, "settings");
        if (maximumColumns <= 0) {
            throw new IllegalArgumentException("Maximum columns must be positive");
        }

        double minX = boundary.points().stream().mapToDouble(Vec2::x).min().orElseThrow();
        double maxX = boundary.points().stream().mapToDouble(Vec2::x).max().orElseThrow();
        double minZ = boundary.points().stream().mapToDouble(Vec2::y).min().orElseThrow();
        double maxZ = boundary.points().stream().mapToDouble(Vec2::y).max().orElseThrow();

        int startX = floorToInt(minX);
        int endX = ceilToInt(maxX) - 1;
        int startZ = floorToInt(minZ);
        int endZ = ceilToInt(maxZ) - 1;
        long width = Math.max(0L, (long) endX - startX + 1L);
        long depth = Math.max(0L, (long) endZ - startZ + 1L);
        if (width > maximumColumns || depth > maximumColumns
                || width * depth > maximumColumns) {
            throw new IllegalArgumentException("Terrain plan exceeds the configured column limit");
        }

        Map<ChunkCoordinate, List<TerrainColumn>> grouped = new TreeMap<>();
        for (long z = startZ; z <= endZ; z++) {
            for (long x = startX; x <= endX; x++) {
                int localX = (int) x;
                int localZ = (int) z;
                Vec2 sample = new Vec2(x + 0.5, z + 0.5);
                if (!TerrainGenerator.contains(boundary, sample)) continue;

                double elevation = TerrainGenerator.heightAt(boundary, sample, settings);
                int worldX = Math.addExact(originX, localX);
                int worldZ = Math.addExact(originZ, localZ);
                int surfaceY = (int) Math.floor(elevation + 0.5);
                TerrainColumn column = new TerrainColumn(worldX, worldZ, surfaceY, elevation);
                ChunkCoordinate chunk = new ChunkCoordinate(
                        Math.floorDiv(worldX, 16), Math.floorDiv(worldZ, 16));
                grouped.computeIfAbsent(chunk, ignored -> new ArrayList<>()).add(column);
            }
        }
        return new TerrainPlan(grouped);
    }

    private static int floorToInt(double value) {
        double floored = Math.floor(value);
        if (floored < Integer.MIN_VALUE || floored > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Terrain boundary exceeds supported coordinate range");
        }
        return (int) floored;
    }

    private static int ceilToInt(double value) {
        double ceiled = Math.ceil(value);
        if (ceiled < Integer.MIN_VALUE || ceiled > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Terrain boundary exceeds supported coordinate range");
        }
        return (int) ceiled;
    }
}
