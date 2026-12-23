package dev.landscapedesigner.network;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Registers the serverbound terrain-edit request and bounded server tick worker. */
public final class TerrainNetwork {
    private TerrainNetwork() { }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(
                TerrainApplyPayload.TYPE, TerrainApplyPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TerrainApplyPayload.TYPE,
                (payload, context) -> TerrainEditManager.handle(context.player(), payload));
        ServerTickEvents.END_SERVER_TICK.register(TerrainEditManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> TerrainEditManager.clear());
    }
}
