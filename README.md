# Landscape Designer

A Fabric mod for Minecraft Java Edition 26.3 that turns hand-drawn outlines into editable procedural landforms.

## Prototype status

The first end-to-end terrain-generation prototype is implemented. It includes:

- A vanilla-styled editor opened with **N** (rebindable in Controls).
- **Curve mode:** place and move control points, edit Bézier handles, and close a three-or-more-point outline.
- **Brush mode:** drag a freehand stroke to create a closed terrain footprint.
- Six built-in hill, plateau and valley presets.
- Height, width and smoothness controls.
- Natural, rocky and sandy material palettes.
- A live, client-only wireframe preview with rotation and placement-distance controls.
- An explicit **Apply** action that sends a compact request to the server.
- Server-authoritative, chunk-aware block edits, gradual application, and one-step undo.

Previewing never edits blocks. Applying terrain is a separate action.

## Safe world-editing limits

The prototype deliberately has a narrow editing scope:

- The planner is capped at 1,024 terrain columns and 8,192 block changes per operation.
- The server applies at most 96 block changes per tick.
- It does not force-load chunks; unloaded areas are skipped.
- It respects the world border and vanilla interaction/spawn-protection checks.
- Raised terrain is added only into air.
- Valley excavation only affects a whitelist of natural terrain blocks.
- Block entities, water and other non-natural obstructions are skipped.
- The singleplayer host can apply edits. On multiplayer servers, the player needs the server's gamemaster/operator permission.
- Undo stores the most recent completed operation in server memory. It is not retained after a server restart, and blocks changed by something else after generation are skipped during undo.

Use a new test world or a backup when trying the first build. The prototype is not intended to replace a full world-editing or backup tool.

## Requirements

- Minecraft Java Edition 26.3
- Java 25 JDK
- Fabric Loader 0.19.x (0.19.5 is the recommended 26.3 release)
- Fabric API for Minecraft 26.3 (builds against 0.170.0+26.3)
- Gradle

The mod must be installed on both client and server when playing on a dedicated multiplayer server.

## In-game test

1. Launch Minecraft 26.3 with Fabric Loader and Fabric API installed.
2. Create or enter a test world and press **N**.
3. In Curve mode, place at least three points and select **Close curve**. Alternatively, switch to Brush mode and drag a footprint in the canvas.
4. Choose a terrain preset and material palette. Adjust height, width, smoothness, rotation and preview distance.
5. Check the wireframe preview in the world ahead of your player.
6. Select **Apply**. The server reports progress and completion in chat.
7. Select **Undo** to reverse the latest completed operation.

If the outline is too large, invalid, obstructed or outside loaded chunks, the server rejects or skips unsafe parts rather than forcing chunks to load or replacing protected blocks.

## Build

Use Gradle with a Java 25 JDK:

```bash
gradle build
```

The mod JAR is produced in `build/libs`. Unit tests cover the geometry, brush footprint, terrain profile, boundary conversion, planning and preview mesh.

## Architecture

- Geometry and terrain planning are independent of Minecraft world APIs.
- The client owns editor input and non-destructive preview.
- The server validates each edit request and performs all world mutations.
- Terrain is planned by column and grouped by chunk.
- Block changes are bounded, processed incrementally, and recorded for undo.
- Presets describe procedural rules rather than fixed block dumps.

## License

All rights reserved until a project license is deliberately selected.
