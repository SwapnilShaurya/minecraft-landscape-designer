package dev.landscapedesigner.terrain;

/** Desired surface elevation for one world X/Z column; no block states are changed. */
public record TerrainColumn(int x, int z, int surfaceY, double exactElevation) {
    public TerrainColumn {
        if (!Double.isFinite(exactElevation)) {
            throw new IllegalArgumentException("Exact elevation must be finite");
        }
    }
}
