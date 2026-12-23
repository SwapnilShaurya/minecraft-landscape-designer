package dev.landscapedesigner.terrain;

import dev.landscapedesigner.geometry.Vec2;

import java.util.List;
import java.util.Objects;

/**
 * Pure, Minecraft-independent height-field calculations for a closed 2D boundary.
 * This class only calculates elevations; it never reads or modifies a world.
 */
public final class TerrainGenerator {
    private static final double GEOMETRY_EPSILON = 1.0e-9;

    private TerrainGenerator() { }

    /** Tests whether a point is inside or directly on a sampled terrain boundary. */
    public static boolean contains(TerrainBoundary boundary, Vec2 position) {
        Objects.requireNonNull(boundary, "boundary");
        Objects.requireNonNull(position, "position");
        requireFinite(position);
        return containsOrTouchesBoundary(boundary.points(), position);
    }

    /** Samples a generated elevation from a curve-derived closed boundary. */
    public static double heightAt(TerrainBoundary boundary, Vec2 position, TerrainSettings settings) {
        Objects.requireNonNull(boundary, "boundary");
        return heightAt(boundary.points(), position, settings);
    }

    /**
     * Returns the generated elevation at a ground-plane position.
     * Positions outside the polygon retain the configured base elevation.
     */
    public static double heightAt(List<Vec2> boundary, Vec2 position, TerrainSettings settings) {
        validateBoundary(boundary);
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(settings, "settings");
        requireFinite(position);

        if (!containsOrTouchesBoundary(boundary, position)) {
            return settings.baseElevation();
        }

        double distance = distanceToBoundary(boundary, position);
        double t = clamp(distance / settings.falloffWidth(), 0.0, 1.0);
        double eased = smoothstep(t);
        double strength = switch (settings.profile()) {
            case HILL, VALLEY -> Math.pow(eased, settings.exponent());
            case PLATEAU -> Math.pow(smootherstep(t), settings.exponent());
        };
        double direction = settings.profile() == TerrainProfile.VALLEY ? -1.0 : 1.0;
        return settings.baseElevation() + direction * settings.amplitude() * strength;
    }

    /** Returns the shortest horizontal distance from a point to any polygon edge. */
    public static double distanceToBoundary(List<Vec2> boundary, Vec2 position) {
        validateBoundary(boundary);
        Objects.requireNonNull(position, "position");
        requireFinite(position);

        double minimum = Double.POSITIVE_INFINITY;
        for (int i = 0; i < boundary.size(); i++) {
            Vec2 start = boundary.get(i);
            Vec2 end = boundary.get((i + 1) % boundary.size());
            minimum = Math.min(minimum, distanceToSegment(position, start, end));
        }
        return minimum;
    }

    private static boolean containsOrTouchesBoundary(List<Vec2> polygon, Vec2 point) {
        boolean inside = false;
        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            Vec2 a = polygon.get(j);
            Vec2 b = polygon.get(i);
            if (distanceToSegment(point, a, b) <= GEOMETRY_EPSILON) return true;

            boolean crosses = (a.y() > point.y()) != (b.y() > point.y());
            if (crosses) {
                double intersectionX = a.x()
                        + (point.y() - a.y()) * (b.x() - a.x()) / (b.y() - a.y());
                if (point.x() < intersectionX) inside = !inside;
            }
        }
        return inside;
    }

    private static double distanceToSegment(Vec2 point, Vec2 start, Vec2 end) {
        Vec2 segment = end.subtract(start);
        double lengthSquared = segment.lengthSquared();
        if (lengthSquared <= GEOMETRY_EPSILON * GEOMETRY_EPSILON) {
            return point.distanceTo(start);
        }
        double t = clamp(point.subtract(start).dot(segment) / lengthSquared, 0.0, 1.0);
        return point.distanceTo(start.add(segment.multiply(t)));
    }

    private static void validateBoundary(List<Vec2> boundary) {
        Objects.requireNonNull(boundary, "boundary");
        if (boundary.size() < 3) {
            throw new IllegalArgumentException("A terrain boundary requires at least three points");
        }
        for (Vec2 point : boundary) {
            Objects.requireNonNull(point, "boundary point");
            requireFinite(point);
        }
    }

    private static void requireFinite(Vec2 point) {
        if (!Double.isFinite(point.x()) || !Double.isFinite(point.y())) {
            throw new IllegalArgumentException("Coordinates must be finite");
        }
    }

    private static double smoothstep(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double smootherstep(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
