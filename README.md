# Landscape Designer

A Fabric mod for Minecraft Java Edition 26.3 focused on an in-world, curve-based landscape design workflow.

The long-term goal is a vanilla-styled editor for paths, terrain forms, rivers, lakes, forests and biome-like zones. Development is split into small, testable milestones.

## Current status — editor prototype and preview geometry

- Fabric project metadata and Gradle build configuration.
- Minecraft-independent 2D/3D geometry primitives.
- Cubic Bézier curve evaluation, derivatives and sampling.
- Multi-segment open/closed spline model.
- Freehand brush-stroke data model.
- Arc-length-based spline sampling.
- Unit tests for core geometry and preview projection.

The geometry package has no Minecraft imports. This keeps its mathematics independently testable and reusable by preview and generation systems. The editor opens with **N**, supports canvas point placement and dragging, and exposes incoming/outgoing Bézier handles. `PreviewPath` projects sampled splines into immutable world-space X/Z points at a chosen elevation; it is preview data only and does not edit terrain. The editor session now stores curve points, relative handles, closed/open state, brush strokes, selection and immutable snapshots. Curve and brush tools expose input-independent editing commands.

## Requirements

- Minecraft Java Edition 26.3
- Java 25 JDK
- Fabric Loader 0.19.5 or newer in the 0.19.x line (0.19.5 is the recommended 26.3 release)
- Fabric API for Minecraft 26.3 (builds against 0.170.0+26.3)
- Gradle

## Build

Use Gradle 9.9.4 with a Java 25 JDK:

```bash
gradle build
```

The mod JAR is produced in `build/libs`.

## Roadmap

1. Geometry core and tests.
2. Editor session, selection and tool state.
3. In-world curve drawing and handles.
4. Vanilla-styled editor screen.
5. Non-destructive world preview (renderer integration in progress).
6. Batched, server-authoritative world generation.
7. Terrain, paths, water, vegetation, presets and undo/redo.

## Design principles

- Geometry is separate from block palettes and generation rules.
- Preview is separate from committed world edits.
- Large operations are chunk-aware and bounded per tick.
- World changes are validated and designed to be undoable.
- Presets describe procedural rules, not fixed block dumps.

## License

All rights reserved until a project license is deliberately selected.

## In-game editor prototype

The first client screen is opened with **N** (rebindable in Minecraft's Controls menu).
It provides a vanilla-style curve canvas, point controls, curve closure, and clear action.
The current screen is a GUI prototype. Curve edits are converted to preview-path data, but world rendering and terrain modification are not implemented yet.
