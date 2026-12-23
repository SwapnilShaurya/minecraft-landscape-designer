package dev.landscapedesigner.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.landscapedesigner.core.DesignSession;
import dev.landscapedesigner.core.DesignSnapshot;
import dev.landscapedesigner.geometry.PreviewPath;
import dev.landscapedesigner.network.TerrainApplyPayload;
import dev.landscapedesigner.terrain.TerrainBoundary;
import dev.landscapedesigner.terrain.TerrainPalette;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import dev.landscapedesigner.geometry.Spline;
import dev.landscapedesigner.geometry.Vec3;
import dev.landscapedesigner.terrain.TerrainBoundary;
import dev.landscapedesigner.terrain.TerrainPlan;
import dev.landscapedesigner.terrain.TerrainPlanner;
import dev.landscapedesigner.terrain.TerrainPresetCatalog;
import dev.landscapedesigner.terrain.TerrainPreviewEdge;
import dev.landscapedesigner.terrain.TerrainPreviewMesh;
import dev.landscapedesigner.terrain.TerrainSettings;
import net.minecraft.gizmos.Gizmos;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.levelgen.Heightmap;

public final class LandscapeDesignerClient implements ClientModInitializer {
    public static final DesignSession SESSION = new DesignSession();
    public static boolean PREVIEW_ENABLED = true;
    public static String SELECTED_PRESET_ID = "rounded_hill";
    public static double HEIGHT_SCALE = 1.0;
    public static double WIDTH_SCALE = 1.0;
    public static double SMOOTHNESS_SCALE = 1.0;
    public static float ROTATION_DEGREES = 0.0F;
    public static float PREVIEW_DISTANCE = 5.0F;
    public static String SELECTED_PALETTE_ID = "natural";

    /** Adjusts preview-only terrain shaping controls; values remain within safe bounds. */
    public static void adjustTerrainParameter(int parameter, double delta) {
        switch (parameter) {
            case 0 -> HEIGHT_SCALE = clampScale(HEIGHT_SCALE + delta);
            case 1 -> WIDTH_SCALE = clampScale(WIDTH_SCALE + delta);
            case 2 -> SMOOTHNESS_SCALE = clampScale(SMOOTHNESS_SCALE + delta);
            default -> throw new IllegalArgumentException("Unknown terrain parameter: " + parameter);
        }
    }

    public static void rotatePreview(float delta) {
        ROTATION_DEGREES = ((ROTATION_DEGREES + delta + 540.0F) % 360.0F) - 180.0F;
    }

    public static void adjustPreviewDistance(float delta) {
        PREVIEW_DISTANCE = Math.max(3.0F, Math.min(12.0F, PREVIEW_DISTANCE + delta));
    }

    public static String cycleTerrainPalette() {
        TerrainPalette next = TerrainPalette.next(SELECTED_PALETTE_ID);
        SELECTED_PALETTE_ID = next.id();
        return next.name();
    }

    public static String selectedTerrainPaletteName() {
        try { return TerrainPalette.byId(SELECTED_PALETTE_ID).name(); }
        catch (IllegalArgumentException ignored) { return "Natural"; }
    }

    public static void applyTerrain() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        DesignSnapshot snapshot = SESSION.snapshot();
        if (!snapshot.curveClosed() || snapshot.curvePoints().size() < 3) {
            client.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Close a curve with at least 3 points before generating terrain."), false);
            return;
        }
        try {
            Spline spline = new Spline(snapshot.curvePoints(), true);
            TerrainBoundary boundary = TerrainBoundary.fromSpline(spline, 0.5);
            if (boundary.points().size() > 256) {
                client.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "This outline is too detailed. Simplify it before generating."), false);
                return;
            }
            ClientPlayNetworking.send(new TerrainApplyPayload(false, boundary.points(),
                    SELECTED_PRESET_ID, SELECTED_PALETTE_ID, HEIGHT_SCALE, WIDTH_SCALE,
                    SMOOTHNESS_SCALE, ROTATION_DEGREES, PREVIEW_DISTANCE));
            client.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Terrain generation request sent to the server."), false);
        } catch (IllegalArgumentException exception) {
            client.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Cannot generate this outline: " + exception.getMessage()), false);
        }
    }

    public static void undoTerrain() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        ClientPlayNetworking.send(new TerrainApplyPayload(true, java.util.List.of(),
                "", "", 1, 1, 1, 0, 5));
    }

    private static double clampScale(double value) {
        return Math.max(0.5, Math.min(2.0, Math.round(value * 100.0) / 100.0));
    }
    private static final KeyMapping OPEN_EDITOR = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.landscape_designer.open", InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_N, KeyMapping.Category.MISC)
    );

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_EDITOR.consumeClick()) {
                client.gui.setScreen(new LandscapeDesignerScreen());
            }
            if (PREVIEW_ENABLED && client.player != null
                    && client.level != null && LandscapeDesignerScreen.isEditorOpen()) {
                emitWorldPreview(client);
            }
        });
    }
    public static String cycleTerrainPreset() {
        var presets = TerrainPresetCatalog.all();
        int current = 0;
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i).id().equals(SELECTED_PRESET_ID)) {
                current = i;
                break;
            }
        }
        SELECTED_PRESET_ID = presets.get((current + 1) % presets.size()).id();
        return presets.get((current + 1) % presets.size()).displayName();
    }

    public static String selectedTerrainPresetName() {
        return TerrainPresetCatalog.findById(SELECTED_PRESET_ID)
                .map(preset -> preset.displayName()).orElse("Unknown");
    }

    /**
     * Emits a temporary, client-only curve preview. Gizmos are collected for this tick
     * and never alter blocks or send world-edit packets.
     */
    private static void emitWorldPreview(Minecraft client) {
        DesignSnapshot snapshot = SESSION.snapshot();
        if (snapshot.curvePoints().size() < 2) return;

        Spline spline = new Spline(snapshot.curvePoints(), snapshot.curveClosed());
        PreviewPath path = PreviewPath.fromSpline(spline, 0.25, 0.0);

        net.minecraft.world.phys.Vec3 look = client.player.getLookAngle();
        net.minecraft.world.phys.Vec3 forward =
                new net.minecraft.world.phys.Vec3(look.x, 0.0, look.z);
        if (forward.lengthSqr() < 1.0E-6) {
            forward = new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0);
        } else {
            forward = forward.normalize();
        }
        net.minecraft.world.phys.Vec3 right =
                new net.minecraft.world.phys.Vec3(-forward.z, 0.0, forward.x);
        double angle = Math.toRadians(ROTATION_DEGREES);
        net.minecraft.world.phys.Vec3 rotatedRight = right.scale(Math.cos(angle)).add(forward.scale(Math.sin(angle)));
        net.minecraft.world.phys.Vec3 rotatedForward = forward.scale(Math.cos(angle)).subtract(right.scale(Math.sin(angle)));
        net.minecraft.world.phys.Vec3 origin = client.player.position()
                .add(forward.scale(PREVIEW_DISTANCE)).add(0.0, 0.15, 0.0);

        double minX = path.points().stream().mapToDouble(Vec3::x).min().orElse(0.0);
        double maxX = path.points().stream().mapToDouble(Vec3::x).max().orElse(0.0);
        double minZ = path.points().stream().mapToDouble(Vec3::z).min().orElse(0.0);
        double maxZ = path.points().stream().mapToDouble(Vec3::z).max().orElse(0.0);
        double centerX = (minX + maxX) * 0.5;
        double centerZ = (minZ + maxZ) * 0.5;

        net.minecraft.world.phys.Vec3 previous = null;
        net.minecraft.world.phys.Vec3 first = null;
        for (Vec3 point : path.points()) {
            double localX = point.x() - centerX;
            double localZ = point.z() - centerZ;
            net.minecraft.world.phys.Vec3 world = origin
                    .add(rotatedRight.scale(localX)).add(rotatedForward.scale(localZ));
            if (first == null) first = world;
            if (previous != null) {
                Gizmos.line(previous, world, 0xFF62D6C5, 2.0F);
            }
            previous = world;
        }
        if (path.closed() && previous != null && first != null) {
            Gizmos.line(previous, first, 0xFF62D6C5, 2.0F);
            emitTerrainMeshPreview(client, spline, path, origin, rotatedRight, rotatedForward, centerX, centerZ);
        }
    }

    private static void emitTerrainMeshPreview(
            Minecraft client,
            Spline spline,
            PreviewPath path,
            net.minecraft.world.phys.Vec3 origin,
            net.minecraft.world.phys.Vec3 right,
            net.minecraft.world.phys.Vec3 forward,
            double centerX,
            double centerZ
    ) {
        try {
            TerrainBoundary originalBoundary = TerrainBoundary.fromSpline(spline, 0.5);
            TerrainBoundary boundary = transformBoundary(originalBoundary, centerX, centerZ, right, forward);
            TerrainSettings presetSettings = TerrainPresetCatalog.findById(SELECTED_PRESET_ID)
                    .orElseThrow().createSettings(0.0);
            TerrainSettings settings = new TerrainSettings(presetSettings.profile(),
                    presetSettings.amplitude() * HEIGHT_SCALE,
                    presetSettings.falloffWidth() * WIDTH_SCALE,
                    presetSettings.exponent() * SMOOTHNESS_SCALE,
                    presetSettings.baseElevation());
            TerrainPlan plan = TerrainPlanner.createPlan(boundary, settings, 0, 0, 1024);
            TerrainPreviewMesh mesh = TerrainPreviewMesh.fromPlan(plan);
            for (TerrainPreviewEdge edge : mesh.edges()) {
                net.minecraft.world.phys.Vec3 start = toWorldPreviewPoint(
                        client, edge.start(), origin, right, forward);
                net.minecraft.world.phys.Vec3 end = toWorldPreviewPoint(
                        client, edge.end(), origin, right, forward);
                Gizmos.line(start, end, 0xFF62D6C5, 1.25F);
            }
        } catch (IllegalArgumentException ignored) {
            // Oversized or degenerate outlines still retain their safe curve-only preview.
        }
    }

    private static TerrainBoundary transformBoundary(
            TerrainBoundary boundary, double centerX, double centerZ,
            net.minecraft.world.phys.Vec3 right, net.minecraft.world.phys.Vec3 forward
    ) {
        double angle = Math.toRadians(ROTATION_DEGREES);
        net.minecraft.world.phys.Vec3 rotatedRight = right.scale(Math.cos(angle)).add(forward.scale(Math.sin(angle)));
        net.minecraft.world.phys.Vec3 rotatedForward = forward.scale(Math.cos(angle)).subtract(right.scale(Math.sin(angle)));
        return new TerrainBoundary(boundary.points().stream().map(point -> {
            double x = point.x() - centerX;
            double z = point.y() - centerZ;
            return new dev.landscapedesigner.geometry.Vec2(
                    rotatedRight.x * x + rotatedForward.x * z,
                    rotatedRight.z * x + rotatedForward.z * z);
        }).toList());
    }

    private static net.minecraft.world.phys.Vec3 toWorldPreviewPoint(
            Minecraft client, Vec3 point, net.minecraft.world.phys.Vec3 origin,
            net.minecraft.world.phys.Vec3 right, net.minecraft.world.phys.Vec3 forward
    ) {
        net.minecraft.world.phys.Vec3 horizontal = origin.add(right.scale(point.x())).add(forward.scale(point.z()));
        int x = net.minecraft.util.Mth.floor(horizontal.x);
        int z = net.minecraft.util.Mth.floor(horizontal.z);
        int groundY = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new net.minecraft.world.phys.Vec3(horizontal.x, groundY + point.y(), horizontal.z);
    }
}
