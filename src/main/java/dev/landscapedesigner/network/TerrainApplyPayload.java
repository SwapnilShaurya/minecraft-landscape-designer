package dev.landscapedesigner.network;

import dev.landscapedesigner.LandscapeDesigner;
import dev.landscapedesigner.geometry.Vec2;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Client request for a bounded terrain edit, or an undo request. */
public record TerrainApplyPayload(
        boolean undo,
        List<Vec2> boundary,
        String presetId,
        String paletteId,
        double heightScale,
        double widthScale,
        double smoothnessScale,
        float rotationDegrees,
        float previewDistance
) implements CustomPacketPayload {
    public static final Type<TerrainApplyPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(LandscapeDesigner.MOD_ID, "terrain_edit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerrainApplyPayload> STREAM_CODEC =
            StreamCodec.of(TerrainApplyPayload::write, TerrainApplyPayload::read);

    public TerrainApplyPayload {
        boundary = List.copyOf(boundary);
    }

    private static void write(RegistryFriendlyByteBuf buffer, TerrainApplyPayload payload) {
        buffer.writeBoolean(payload.undo());
        if (payload.undo()) return;
        buffer.writeVarInt(payload.boundary().size());
        for (Vec2 point : payload.boundary()) {
            buffer.writeDouble(point.x());
            buffer.writeDouble(point.y());
        }
        buffer.writeUtf(payload.presetId(), 32);
        buffer.writeUtf(payload.paletteId(), 32);
        buffer.writeDouble(payload.heightScale());
        buffer.writeDouble(payload.widthScale());
        buffer.writeDouble(payload.smoothnessScale());
        buffer.writeFloat(payload.rotationDegrees());
        buffer.writeFloat(payload.previewDistance());
    }

    private static TerrainApplyPayload read(RegistryFriendlyByteBuf buffer) {
        boolean undo = buffer.readBoolean();
        if (undo) return new TerrainApplyPayload(true, List.of(), "", "", 1, 1, 1, 0, 5);
        int count = buffer.readVarInt();
        if (count < 3 || count > 256) {
            throw new IllegalArgumentException("Invalid terrain boundary point count");
        }
        List<Vec2> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(new Vec2(buffer.readDouble(), buffer.readDouble()));
        }
        return new TerrainApplyPayload(false, points, buffer.readUtf(32), buffer.readUtf(32),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readFloat(), buffer.readFloat());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
