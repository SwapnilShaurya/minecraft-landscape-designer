package dev.landscapedesigner.terrain;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Small built-in material sets used by the first world-edit prototype. */
public enum TerrainPalette {
    NATURAL("natural", Blocks.GRASS_BLOCK.defaultBlockState(),
            Blocks.DIRT.defaultBlockState(), Blocks.STONE.defaultBlockState()),
    ROCKY("rocky", Blocks.STONE.defaultBlockState(),
            Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState()),
    SANDY("sandy", Blocks.SAND.defaultBlockState(),
            Blocks.SAND.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState());

    private final String id;
    private final BlockState surface;
    private final BlockState fill;
    private final BlockState core;

    TerrainPalette(String id, BlockState surface, BlockState fill, BlockState core) {
        this.id = id;
        this.surface = surface;
        this.fill = fill;
        this.core = core;
    }

    public String id() { return id; }
    public BlockState surface() { return surface; }
    public BlockState fill() { return fill; }
    public BlockState core() { return core; }

    public static TerrainPalette byId(String id) {
        for (TerrainPalette palette : values()) {
            if (palette.id.equals(id)) return palette;
        }
        throw new IllegalArgumentException("Unknown terrain material palette");
    }

    public static TerrainPalette next(String id) {
        TerrainPalette[] values = values();
        for (int i = 0; i < values.length; i++) {
            if (values[i].id.equals(id)) return values[(i + 1) % values.length];
        }
        return values[0];
    }
}
