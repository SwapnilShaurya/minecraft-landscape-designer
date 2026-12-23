package dev.landscapedesigner.geometry;

/** Immutable two-dimensional vector used by the editor's ground-plane geometry. */
public record Vec2(double x, double y) {
    public static final Vec2 ZERO = new Vec2(0.0, 0.0);

    public Vec2 add(Vec2 other) { return new Vec2(x + other.x, y + other.y); }
    public Vec2 subtract(Vec2 other) { return new Vec2(x - other.x, y - other.y); }
    public Vec2 multiply(double scalar) { return new Vec2(x * scalar, y * scalar); }
    public double dot(Vec2 other) { return x * other.x + y * other.y; }
    public double lengthSquared() { return dot(this); }
    public double length() { return Math.sqrt(lengthSquared()); }
    public double distanceTo(Vec2 other) { return subtract(other).length(); }

    public Vec2 normalized() {
        double magnitude = length();
        return magnitude == 0.0 ? ZERO : multiply(1.0 / magnitude);
    }

    public Vec2 perpendicular() { return new Vec2(-y, x); }
    public Vec2 lerp(Vec2 other, double t) {
        return multiply(1.0 - t).add(other.multiply(t));
    }
}
