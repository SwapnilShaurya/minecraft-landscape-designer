package dev.landscapedesigner.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.landscapedesigner.core.DesignSession;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class LandscapeDesignerClient implements ClientModInitializer {
    public static final DesignSession SESSION = new DesignSession();
    private static final KeyMapping OPEN_EDITOR = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.landscape_designer.open", InputConstants.Type.KEYBOARD,
                    GLFW.GLFW_KEY_O, KeyMapping.Category.MISC)
    );

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_EDITOR.consumeClick()) {
                Minecraft.getInstance().setScreen(new LandscapeDesignerScreen());
            }
        });
    }
}
