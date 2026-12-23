package dev.landscapedesigner.core;

/** User-adjustable drawing settings; values are expressed in editor-plane blocks. */
public record DesignSettings(double brushRadius, double brushSampleSpacing) {
    public static final DesignSettings DEFAULT = new DesignSettings(3.0, 0.75);

    public DesignSettings {
        if (!Double.isFinite(brushRadius) || brushRadius <= 0.0) {
            throw new IllegalArgumentException("brushRadius must be finite and positive");
        }
        if (!Double.isFinite(brushSampleSpacing) || brushSampleSpacing <= 0.0) {
            throw new IllegalArgumentException("brushSampleSpacing must be finite and positive");
        }
    }

    public DesignSettings withBrushRadius(double radius) {
        return new DesignSettings(radius, brushSampleSpacing);
    }

    public DesignSettings withBrushSampleSpacing(double spacing) {
        return new DesignSettings(brushRadius, spacing);
    }
}
