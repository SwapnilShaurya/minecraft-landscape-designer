package dev.landscapedesigner.terrain;

/** Minecraft-independent chunk coordinate used to group planned columns. */
public record ChunkCoordinate(int x, int z) implements Comparable<ChunkCoordinate> {
    @Override
    public int compareTo(ChunkCoordinate other) {
        int zOrder = Integer.compare(z, other.z);
        return zOrder != 0 ? zOrder : Integer.compare(x, other.x);
    }
}
