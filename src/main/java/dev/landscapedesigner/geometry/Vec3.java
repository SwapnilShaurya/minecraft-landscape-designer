package dev.landscapedesigner.geometry;

/** Immutable world-space vector. Minecraft adapters convert this to native positions. */
public record Vec3(double x, double y, double z) {
    public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);

    public Vec3 add(Vec3 other) { return new Vec3(x + other.x, y + other.y, z + other.z); }
    public Vec3 subtract(Vec3 other) { return new Vec3(x - other.x, y - other.y, z - other.z); }
    public Vec3 multiply(double scalar) { return new Vec3(x * scalar, y * scalar, z * scalar); }
    public double dot(Vec3 other) { return x * other.x + y * other.y + z * other.z; }
    public double length() { return Math.sqrt(dot(this)); }
    public double distanceTo(Vec3 other) { return subtract(other).length(); }
    public Vec3 lerp(Vec3 other, double t) {
        return multiply(1.0 - t).add(other.multiply(t));
    }
}
