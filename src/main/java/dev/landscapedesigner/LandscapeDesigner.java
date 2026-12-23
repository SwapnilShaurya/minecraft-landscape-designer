package dev.landscapedesigner;

import net.fabricmc.api.ModInitializer;
import dev.landscapedesigner.network.TerrainNetwork;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entry point. Client UI and world editing will be registered separately. */
public final class LandscapeDesigner implements ModInitializer {
    public static final String MOD_ID = "landscape_designer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        TerrainNetwork.initialize();
        LOGGER.info("Landscape Designer initialized. Server-authoritative terrain editing is ready.");
    }
}
