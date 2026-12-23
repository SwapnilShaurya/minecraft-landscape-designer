package dev.landscapedesigner.terrain;

import java.util.Objects;

/** Reusable terrain-shaping parameters independent of a world or base elevation. */
public record TerrainPreset(
        String id,
        String displayName,
        TerrainProfile profile,
        double amplitude,
        double falloffWidth,
        double exponent
) {
    public TerrainPreset {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Preset id must not be blank");
        }
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Preset display name must not be blank");
        }
        Objects.requireNonNull(profile, "profile");
        if (!Double.isFinite(amplitude) || amplitude <= 0.0
                || !Double.isFinite(falloffWidth) || falloffWidth <= 0.0
                || !Double.isFinite(exponent) || exponent <= 0.0) {
            throw new IllegalArgumentException("Preset dimensions must be finite and positive");
        }
    }

    public TerrainSettings createSettings(double baseElevation) {
        return new TerrainSettings(profile, amplitude, falloffWidth, exponent, baseElevation);
    }
}
