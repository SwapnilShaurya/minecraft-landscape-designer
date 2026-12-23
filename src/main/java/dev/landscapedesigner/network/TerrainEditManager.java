package dev.landscapedesigner.network;

import dev.landscapedesigner.geometry.Vec2;
import dev.landscapedesigner.terrain.TerrainBoundary;
import dev.landscapedesigner.terrain.TerrainPlan;
import dev.landscapedesigner.terrain.TerrainPlanner;
import dev.landscapedesigner.terrain.TerrainPreset;
import dev.landscapedesigner.terrain.TerrainPresetCatalog;
import dev.landscapedesigner.terrain.TerrainSettings;
import dev.landscapedesigner.terrain.TerrainColumn;
import dev.landscapedesigner.terrain.TerrainPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative, bounded terrain edits. It never force-loads chunks,
 * ignores non-natural terrain and block entities, and records changes for undo.
 */
public final class TerrainEditManager {
    private static final int MAX_COLUMNS = 1024;
    private static final int MAX_BLOCK_CHANGES = 8192;
    private static final int BLOCKS_PER_TICK = 96;
    private static final int MAX_HEIGHT_DELTA = 48;
    private static final ArrayDeque<EditJob> JOBS = new ArrayDeque<>();
    private static final Map<UUID, UndoRecord> UNDO = new HashMap<>();

    private TerrainEditManager() { }

    public static void handle(ServerPlayer player, TerrainApplyPayload payload) {
        var server = player.level().getServer();
        var hostProfile = server.getSingleplayerProfile();
        boolean isSingleplayerHost = server.isSingleplayer()
                && hostProfile != null && hostProfile.id().equals(player.getUUID());
        if (!isSingleplayerHost
                && !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            player.sendSystemMessage(Component.literal(
                    "Landscape Designer terrain edits require operator permissions on this server."));
            return;
        }
        if (JOBS.stream().anyMatch(job -> job.player.getUUID().equals(player.getUUID()))) {
            player.sendSystemMessage(Component.literal("A terrain operation is already running."));
            return;
        }
        try {
            if (payload.undo()) {
                queueUndo(player);
            } else {
                queueApply(player, payload);
            }
        } catch (IllegalArgumentException | ArithmeticException exception) {
            player.sendSystemMessage(Component.literal("Terrain edit rejected: " + exception.getMessage()));
        }
    }

    private static void queueApply(ServerPlayer player, TerrainApplyPayload payload) {
        if (payload.boundary().size() < 3 || payload.boundary().size() > 256) {
            throw new IllegalArgumentException("outline must contain 3–256 points");
        }
        validateScale(payload.heightScale());
        validateScale(payload.widthScale());
        validateScale(payload.smoothnessScale());
        if (!Float.isFinite(payload.rotationDegrees())
                || !Float.isFinite(payload.previewDistance())
                || payload.rotationDegrees() < -180.0F || payload.rotationDegrees() > 180.0F
                || payload.previewDistance() < 3.0F || payload.previewDistance() > 12.0F) {
            throw new IllegalArgumentException("invalid preview transform");
        }

        TerrainBoundary original = new TerrainBoundary(payload.boundary());
        TerrainPreset preset = TerrainPresetCatalog.findById(payload.presetId())
                .orElseThrow(() -> new IllegalArgumentException("unknown terrain preset"));
        TerrainPalette palette = TerrainPalette.byId(payload.paletteId());
        Placement placement = transformForPlayer(player, original,
                payload.rotationDegrees(), payload.previewDistance());
        TerrainSettings settings = new TerrainSettings(preset.profile(),
                preset.amplitude() * payload.heightScale(),
                preset.falloffWidth() * payload.widthScale(),
                preset.exponent() * payload.smoothnessScale(), 0.0);
        TerrainPlan plan = TerrainPlanner.createPlan(placement.boundary,
                settings, placement.originX, placement.originZ, MAX_COLUMNS);
        List<BlockChange> changes = planChanges(player, plan, palette);
        if (changes.isEmpty()) {
            player.sendSystemMessage(Component.literal(
                    "No safe terrain blocks found. Try an open natural area."));
            return;
        }
        if (changes.size() > MAX_BLOCK_CHANGES) {
            throw new IllegalArgumentException("edit exceeds the safe block-change limit");
        }
        JOBS.addLast(new EditJob(player, player.level(), changes, false));
        player.sendSystemMessage(Component.literal(
                "Terrain edit queued: " + changes.size() + " block changes. Applying gradually…"));
    }

    private static Placement transformForPlayer(
            ServerPlayer player, TerrainBoundary boundary, float rotationDegrees, float distance
    ) {
        double minX = boundary.points().stream().mapToDouble(Vec2::x).min().orElseThrow();
        double maxX = boundary.points().stream().mapToDouble(Vec2::x).max().orElseThrow();
        double minZ = boundary.points().stream().mapToDouble(Vec2::y).min().orElseThrow();
        double maxZ = boundary.points().stream().mapToDouble(Vec2::y).max().orElseThrow();
        double centerX = (minX + maxX) * 0.5;
        double centerZ = (minZ + maxZ) * 0.5;

        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        net.minecraft.world.phys.Vec3 forward =
                new net.minecraft.world.phys.Vec3(look.x, 0.0, look.z);
        if (forward.lengthSqr() < 1.0E-6) {
            forward = new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0);
        } else {
            forward = forward.normalize();
        }
        net.minecraft.world.phys.Vec3 right =
                new net.minecraft.world.phys.Vec3(-forward.z, 0.0, forward.x);
        double angle = Math.toRadians(rotationDegrees);
        double cosine = Math.cos(angle);
        double sine = Math.sin(angle);
        net.minecraft.world.phys.Vec3 rotatedRight = right.scale(cosine).add(forward.scale(sine));
        net.minecraft.world.phys.Vec3 rotatedForward = forward.scale(cosine).subtract(right.scale(sine));

        net.minecraft.world.phys.Vec3 anchor = player.position().add(forward.scale(distance));
        int anchorX = (int) Math.floor(anchor.x);
        int anchorZ = (int) Math.floor(anchor.z);
        double fractionX = anchor.x - anchorX;
        double fractionZ = anchor.z - anchorZ;

        List<Vec2> transformed = new ArrayList<>(boundary.points().size());
        for (Vec2 point : boundary.points()) {
            double localX = point.x() - centerX;
            double localZ = point.y() - centerZ;
            transformed.add(new Vec2(
                    fractionX + rotatedRight.x * localX + rotatedForward.x * localZ,
                    fractionZ + rotatedRight.z * localX + rotatedForward.z * localZ));
        }
        return new Placement(new TerrainBoundary(transformed), anchorX, anchorZ);
    }

    private static List<BlockChange> planChanges(
            ServerPlayer player, TerrainPlan plan, TerrainPalette palette
    ) {
        ServerLevel level = player.level();
        List<BlockChange> changes = new ArrayList<>();
        for (List<TerrainColumn> chunkColumns : plan.columnsByChunk().values()) {
            for (TerrainColumn column : chunkColumns) {
                BlockPos surfaceProbe = new BlockPos(column.x(), player.blockPosition().getY(), column.z());
                // Never query a heightmap until the target chunk is already loaded.
                if (!level.isLoaded(surfaceProbe)
                        || !level.getWorldBorder().isWithinBounds(surfaceProbe)) continue;
                int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        column.x(), column.z());
                int delta = column.surfaceY();
                if (delta == 0 || Math.abs(delta) > MAX_HEIGHT_DELTA) continue;
                int targetY = groundY + delta;
                if (targetY <= level.getMinY() + 1 || targetY >= level.getMaxY() - 1) continue;

                List<BlockChange> columnChanges = delta > 0
                        ? buildRaisedColumn(player, level, column.x(), column.z(),
                                groundY, targetY, palette)
                        : buildLoweredColumn(player, level, column.x(), column.z(),
                                groundY, targetY, palette);
                if (columnChanges == null) continue;
                if (changes.size() + columnChanges.size() > MAX_BLOCK_CHANGES) {
                    throw new IllegalArgumentException("edit exceeds the safe block-change limit");
                }
                changes.addAll(columnChanges);
            }
        }
        return List.copyOf(changes);
    }

    private static List<BlockChange> buildRaisedColumn(
            ServerPlayer player, ServerLevel level, int x, int z,
            int groundY, int targetY, TerrainPalette palette
    ) {
        List<BlockChange> result = new ArrayList<>();
        for (int y = groundY; y < targetY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!canEdit(player, level, pos) || !level.getBlockState(pos).isAir()) return null;
        }
        for (int y = groundY; y < targetY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState desired = y == targetY - 1 ? palette.surface()
                    : (targetY - y <= 4 ? palette.fill() : palette.core());
            result.add(new BlockChange(pos, Blocks.AIR.defaultBlockState(), desired));
        }
        return result;
    }

    private static List<BlockChange> buildLoweredColumn(
            ServerPlayer player, ServerLevel level, int x, int z,
            int groundY, int targetY, TerrainPalette palette
    ) {
        List<BlockChange> result = new ArrayList<>();
        for (int y = targetY - 1; y < groundY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!canEdit(player, level, pos) || !isNaturalTerrain(level.getBlockState(pos))) return null;
        }
        for (int y = targetY - 1; y < groundY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState before = level.getBlockState(pos);
            BlockState after = y == targetY - 1 ? palette.surface() : Blocks.AIR.defaultBlockState();
            if (!before.equals(after)) result.add(new BlockChange(pos, before, after));
        }
        return result;
    }

    private static boolean canEdit(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.isInWorldBounds(pos)
                && level.getWorldBorder().isWithinBounds(pos)
                && level.mayInteract(player, pos)
                && level.getBlockEntity(pos) == null;
    }

    private static boolean isNaturalTerrain(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.STONE) || state.is(Blocks.ANDESITE)
                || state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE)
                || state.is(Blocks.DEEPSLATE) || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE) || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY) || state.is(Blocks.SNOW_BLOCK);
    }

    private static void queueUndo(ServerPlayer player) {
        UndoRecord record = UNDO.get(player.getUUID());
        if (record == null || record.level != player.level()) {
            player.sendSystemMessage(Component.literal("There is no terrain edit to undo in this world."));
            return;
        }
        List<BlockChange> reverse = new ArrayList<>(record.changes.size());
        for (int i = record.changes.size() - 1; i >= 0; i--) {
            BlockChange change = record.changes.get(i);
            reverse.add(new BlockChange(change.position, change.after, change.before));
        }
        JOBS.addLast(new EditJob(player, record.level, List.copyOf(reverse), true));
        player.sendSystemMessage(Component.literal("Undo queued…"));
    }

    private static void validateScale(double value) {
        if (!Double.isFinite(value) || value < 0.5 || value > 2.0) {
            throw new IllegalArgumentException("terrain scale is outside the allowed range");
        }
    }

    public static void clear() {
        JOBS.clear();
        UNDO.clear();
    }

    public static void tick(MinecraftServer server) {
        EditJob job = JOBS.peekFirst();
        if (job == null) return;
        int processed = 0;
        while (processed < BLOCKS_PER_TICK && job.index < job.changes.size()) {
            BlockChange change = job.changes.get(job.index++);
            processed++;
            if (!job.level.isLoaded(change.position)
                    || !job.level.getBlockState(change.position).equals(change.before)) continue;
            if (job.level.setBlock(change.position, change.after, 3, 512)) {
                job.applied.add(change);
            }
        }
        if (job.index < job.changes.size()) return;

        JOBS.removeFirst();
        UUID playerId = job.player.getUUID();
        if (job.undo) {
            UNDO.remove(playerId);
            job.player.sendSystemMessage(Component.literal(
                    "Undo complete. Restored " + job.applied.size() + " blocks."));
        } else {
            UNDO.put(playerId, new UndoRecord(job.level, List.copyOf(job.applied)));
            job.player.sendSystemMessage(Component.literal(
                    "Terrain generation complete. Changed " + job.applied.size() + " blocks. Undo is available."));
        }
    }

    private record Placement(TerrainBoundary boundary, int originX, int originZ) { }
    private record BlockChange(BlockPos position, BlockState before, BlockState after) { }
    private record UndoRecord(ServerLevel level, List<BlockChange> changes) { }

    private static final class EditJob {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final List<BlockChange> changes;
        private final boolean undo;
        private final List<BlockChange> applied = new ArrayList<>();
        private int index;

        private EditJob(ServerPlayer player, ServerLevel level, List<BlockChange> changes, boolean undo) {
            this.player = player;
            this.level = level;
            this.changes = changes;
            this.undo = undo;
        }
    }
}
