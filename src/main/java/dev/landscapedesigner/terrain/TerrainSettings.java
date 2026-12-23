package dev.landscapedesigner.terrain;

import java.util.Objects;

/** Immutable parameters for a procedural terrain height field. */
public record TerrainSettings(
        TerrainProfile profile,
        double amplitude,
        double falloffWidth,
        double exponent,
        double baseElevation
) {
    public TerrainSettings {
        Objects.requireNonNull(profile, "profile");
        if (!Double.isFinite(amplitude) || amplitude <= 0.0) {
            throw new IllegalArgumentException("Amplitude must be finite and positive");
        }
        if (!Double.isFinite(falloffWidth) || falloffWidth <= 0.0) {
            throw new IllegalArgumentException("Falloff width must be finite and positive");
        }
        if (!Double.isFinite(exponent) || exponent <= 0.0) {
            throw new IllegalArgumentException("Exponent must be finite and positive");
        }
        if (!Double.isFinite(baseElevation)) {
            throw new IllegalArgumentException("Base elevation must be finite");
        }
    }

    public static TerrainSettings hill(double height, double falloffWidth, double baseElevation) {
        return new TerrainSettings(TerrainProfile.HILL, height, falloffWidth, 1.0, baseElevation);
    }
}
