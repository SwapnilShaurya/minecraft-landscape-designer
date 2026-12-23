package dev.landscapedesigner.terrain;

/** Cross-section style used when shaping a closed terrain boundary. */
public enum TerrainProfile {
    /** A smoothly rising landform. */
    HILL,
    /** A broad, flat-topped raised area with a softer shoulder. */
    PLATEAU,
    /** A depression whose depth follows the same smooth falloff as a hill. */
    VALLEY
}
