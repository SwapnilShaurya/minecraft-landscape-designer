package dev.landscapedesigner.terrain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TerrainPresetCatalogTest {
    @Test
    void exposesImmutableBuiltInPresetsWithUniqueIds() {
        assertTrue(TerrainPresetCatalog.all().size() >= 5);
        assertEquals(TerrainPresetCatalog.all().size(),
                TerrainPresetCatalog.all().stream().map(TerrainPreset::id).distinct().count());
        assertThrows(UnsupportedOperationException.class,
                () -> TerrainPresetCatalog.all().clear());
    }

    @Test
    void resolvesPresetAndCreatesSettingsAtRequestedBaseElevation() {
        TerrainPreset preset = TerrainPresetCatalog.findById("broad_plateau").orElseThrow();
        TerrainSettings settings = preset.createSettings(72.0);

        assertEquals(TerrainProfile.PLATEAU, settings.profile());
        assertEquals(14.0, settings.amplitude());
        assertEquals(72.0, settings.baseElevation());
    }

    @Test
    void unknownPresetIdsReturnEmpty() {
        assertTrue(TerrainPresetCatalog.findById("missing").isEmpty());
        assertTrue(TerrainPresetCatalog.findById(null).isEmpty());
    }
}
