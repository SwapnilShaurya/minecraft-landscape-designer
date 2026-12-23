package dev.landscapedesigner.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.landscapedesigner.core.DesignSession;
import dev.landscapedesigner.core.DesignSnapshot;
import dev.landscapedesigner.geometry.PreviewPath;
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

public final class LandscapeDesignerClient implements ClientModInitializer {
    public static final DesignSession SESSION = new DesignSession();
    public static boolean PREVIEW_ENABLED = true;
    public static String SELECTED_PRESET_ID = "rounded_hill";
    public static double HEIGHT_SCALE = 1.0;
    public static double WIDTH_SCALE = 1.0;
    public static double SMOOTHNESS_SCALE = 1.0;

    /** Adjusts preview-only terrain shaping controls; values remain within safe bounds. */
    public static void adjustTerrainParameter(int parameter, double delta) {
        switch (parameter) {
            case 0 -> HEIGHT_SCALE = clampScale(HEIGHT_SCALE + delta);
            case 1 -> WIDTH_SCALE = clampScale(WIDTH_SCALE + delta);
            case 2 -> SMOOTHNESS_SCALE = clampScale(SMOOTHNESS_SCALE + delta);
            default -> throw new IllegalArgumentException("Unknown terrain parameter: " + parameter);
        }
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
                    && LandscapeDesignerScreen.isEditorOpen()) {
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
        net.minecraft.world.phys.Vec3 origin = client.player.position()
                .add(forward.scale(5.0)).add(0.0, 0.15, 0.0);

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
                    .add(right.scale(localX)).add(forward.scale(localZ));
            if (first == null) first = world;
            if (previous != null) {
                Gizmos.line(previous, world, 0xFF62D6C5, 2.0F);
            }
            previous = world;
        }
        if (path.closed() && previous != null && first != null) {
            Gizmos.line(previous, first, 0xFF62D6C5, 2.0F);
            emitTerrainMeshPreview(client, spline, path, origin, right, forward, centerX, centerZ);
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
            TerrainBoundary boundary = TerrainBoundary.fromSpline(spline, 0.5);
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
                        edge.start(), origin, right, forward, centerX, centerZ);
                net.minecraft.world.phys.Vec3 end = toWorldPreviewPoint(
                        edge.end(), origin, right, forward, centerX, centerZ);
                Gizmos.line(start, end, 0xFF62D6C5, 1.25F);
            }
        } catch (IllegalArgumentException ignored) {
            // Oversized or degenerate outlines still retain their safe curve-only preview.
        }
    }

    private static net.minecraft.world.phys.Vec3 toWorldPreviewPoint(
            Vec3 point,
            net.minecraft.world.phys.Vec3 origin,
            net.minecraft.world.phys.Vec3 right,
            net.minecraft.world.phys.Vec3 forward,
            double centerX,
            double centerZ
    ) {
        double localX = point.x() - centerX;
        double localZ = point.z() - centerZ;
        return origin.add(right.scale(localX)).add(forward.scale(localZ)).add(0.0, point.y(), 0.0);
    }
}
