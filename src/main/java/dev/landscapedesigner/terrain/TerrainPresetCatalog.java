package dev.landscapedesigner.terrain;

import java.util.List;
import java.util.Optional;

/** Built-in, deterministic starter presets for common terrain forms. */
public final class TerrainPresetCatalog {
    private static final List<TerrainPreset> PRESETS = List.of(
            new TerrainPreset("gentle_hill", "Gentle Hill", TerrainProfile.HILL, 5.0, 4.0, 1.0),
            new TerrainPreset("rounded_hill", "Rounded Hill", TerrainProfile.HILL, 12.0, 6.0, 1.5),
            new TerrainPreset("high_mound", "High Mound", TerrainProfile.HILL, 24.0, 8.0, 1.2),
            new TerrainPreset("broad_plateau", "Broad Plateau", TerrainProfile.PLATEAU, 14.0, 4.0, 1.0),
            new TerrainPreset("shallow_valley", "Shallow Valley", TerrainProfile.VALLEY, 6.0, 5.0, 1.0),
            new TerrainPreset("deep_valley", "Deep Valley", TerrainProfile.VALLEY, 16.0, 7.0, 1.25)
    );

    private TerrainPresetCatalog() { }

    public static List<TerrainPreset> all() {
        return PRESETS;
    }

    public static Optional<TerrainPreset> findById(String id) {
        if (id == null) return Optional.empty();
        return PRESETS.stream().filter(preset -> preset.id().equals(id)).findFirst();
    }
}
