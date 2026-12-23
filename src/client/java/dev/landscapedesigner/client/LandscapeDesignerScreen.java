package dev.landscapedesigner.client;

import dev.landscapedesigner.core.DesignSnapshot;
import dev.landscapedesigner.core.DesignMode;
import dev.landscapedesigner.tools.BrushTool;
import dev.landscapedesigner.geometry.BrushFootprint;
import dev.landscapedesigner.geometry.BrushStroke;
import dev.landscapedesigner.geometry.BezierCurve;
import dev.landscapedesigner.geometry.ControlPoint;
import dev.landscapedesigner.geometry.Spline;
import dev.landscapedesigner.geometry.Vec2;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class LandscapeDesignerScreen extends Screen {
    private static final int PANEL_WIDTH = 520;
    private static final int PANEL_HEIGHT = 282;
    private static final int CANVAS_WIDTH = 320;
    private static final int CANVAS_HEIGHT = 132;
    private static boolean editorOpen;
    private final BrushTool brushTool = new BrushTool(LandscapeDesignerClient.SESSION);
    private boolean draggingPoint;
    private boolean draggingBrush;
    // 1 = incoming handle (middle mouse), 2 = outgoing handle (right mouse).
    private int draggingHandle;

    public LandscapeDesignerScreen() {
        super(Component.literal("Landscape Designer"));
    }

    public static boolean isEditorOpen() { return editorOpen; }

    @Override
    protected void init() {
        editorOpen = true;
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int buttonY = top + PANEL_HEIGHT - 30;

        this.addRenderableWidget(Button.builder(Component.literal(modeButtonLabel()), button -> {
                    LandscapeDesignerClient.toggleAuthoringMode();
                    button.setMessage(Component.literal(modeButtonLabel()));
                })
                .bounds(left + 12, top + 8, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(previewButtonLabel()), button -> {
                    LandscapeDesignerClient.PREVIEW_ENABLED = !LandscapeDesignerClient.PREVIEW_ENABLED;
                    button.setMessage(Component.literal(previewButtonLabel()));
                })
                .bounds(left + PANEL_WIDTH - 110, top + 8, 98, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(terrainPresetButtonLabel()), button -> {
                    LandscapeDesignerClient.cycleTerrainPreset();
                    button.setMessage(Component.literal(terrainPresetButtonLabel()));
                })
                .bounds(left + 116, top + 8, 132, 20).build());
        addScaleControl(left + 356, top + 68, "Height", 0);
        addScaleControl(left + 356, top + 102, "Width", 1);
        this.addRenderableWidget(Button.builder(Component.literal(paletteButtonLabel()), button -> {
                    LandscapeDesignerClient.cycleTerrainPalette();
                    button.setMessage(Component.literal(paletteButtonLabel()));
                })
                .bounds(left + 254, top + 8, 144, 20).build());
        addScaleControl(left + 356, top + 136, "Smoothness", 2);
        this.addRenderableWidget(Button.builder(Component.literal("Rotate -15°"),
                        button -> LandscapeDesignerClient.rotatePreview(-15))
                .bounds(left + 356, top + 170, 72, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Rotate +15°"),
                        button -> LandscapeDesignerClient.rotatePreview(15))
                .bounds(left + 432, top + 170, 72, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Nearer"),
                        button -> LandscapeDesignerClient.adjustPreviewDistance(-1))
                .bounds(left + 356, top + 198, 72, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Farther"),
                        button -> LandscapeDesignerClient.adjustPreviewDistance(1))
                .bounds(left + 432, top + 198, 72, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Add point"), button -> addPoint())
                .bounds(left + 12, buttonY, 82, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Remove point/stroke"),
                        button -> {
                            if (LandscapeDesignerClient.SESSION.mode() == DesignMode.BRUSH) {
                                LandscapeDesignerClient.SESSION.removeLastBrushStroke();
                            } else {
                                LandscapeDesignerClient.SESSION.removeSelectedPoint();
                            }
                        })
                .bounds(left + 100, buttonY, 92, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close curve"), button -> {
                    boolean closed = !LandscapeDesignerClient.SESSION.snapshot().curveClosed();
                    LandscapeDesignerClient.SESSION.setCurveClosed(closed);
                })
                .bounds(left + 198, buttonY, 82, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Clear"),
                        button -> LandscapeDesignerClient.SESSION.clear())
                .bounds(left + 286, buttonY, 62, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Apply"),
                        button -> LandscapeDesignerClient.applyTerrain())
                .bounds(left + 356, buttonY, 72, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Undo"),
                        button -> LandscapeDesignerClient.undoTerrain())
                .bounds(left + 432, buttonY, 72, 20).build());
    }

    private void addScaleControl(int x, int y, String label, int parameter) {
        this.addRenderableWidget(Button.builder(Component.literal("-"),
                        button -> LandscapeDesignerClient.adjustTerrainParameter(parameter, -0.1))
                .bounds(x + 104, y, 24, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+"),
                        button -> LandscapeDesignerClient.adjustTerrainParameter(parameter, 0.1))
                .bounds(x + 134, y, 24, 20).build());
    }

    private static String scaleText(double value) {
        return String.format(java.util.Locale.ROOT, "x%.1f", value);
    }

    private static String modeButtonLabel() {
        return "Mode: " + LandscapeDesignerClient.selectedAuthoringModeName();
    }

    private static String paletteButtonLabel() {
        return "Material: " + LandscapeDesignerClient.selectedTerrainPaletteName();
    }

    private static String terrainPresetButtonLabel() {
        return "Terrain: " + LandscapeDesignerClient.selectedTerrainPresetName();
    }

    private static String previewButtonLabel() {
        return "Preview: " + (LandscapeDesignerClient.PREVIEW_ENABLED ? "ON" : "OFF");
    }

    @Override
    public void removed() {
        editorOpen = false;
        super.removed();
    }

    private void addPoint() {
        DesignSnapshot snapshot = LandscapeDesignerClient.SESSION.snapshot();
        int index = snapshot.curvePoints().size();
        double x = 1.5 + index * 3.2;
        double y = 2.5 + (index % 2 == 0 ? 0.0 : 2.0);
        LandscapeDesignerClient.SESSION.addControlPoint(new Vec2(x, y));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int canvasLeft = left + 20;
        int canvasTop = top + 52;

        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE0101010);
        graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xE0262626);
        graphics.fill(canvasLeft, canvasTop, canvasLeft + CANVAS_WIDTH, canvasTop + CANVAS_HEIGHT, 0xFF101820);
        graphics.fill(canvasLeft, canvasTop, canvasLeft + CANVAS_WIDTH, canvasTop + 1, 0xFF59636B);
        graphics.fill(canvasLeft, canvasTop + CANVAS_HEIGHT - 1,
                canvasLeft + CANVAS_WIDTH, canvasTop + CANVAS_HEIGHT, 0xFF59636B);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int canvasLeft = left + 20;
        int canvasTop = top + 52;

        graphics.text(this.font, "Landscape Designer", left + 12, top + 32, 0xFFFFFFFF, true);
        graphics.text(this.font, LandscapeDesignerClient.SESSION.mode() == DesignMode.BRUSH
                ? "Drag inside canvas to paint a footprint"
                : "Click to add points • Drag anchors or Bézier handles",
                left + 12, top + 43, 0xFFB8C4CC, false);
        graphics.text(this.font, "Terrain controls", left + 356, top + 48, 0xFFFFFFFF, true);
        graphics.text(this.font, "Height  " + scaleText(LandscapeDesignerClient.HEIGHT_SCALE),
                left + 356, top + 74, 0xFFE0E0E0, false);
        graphics.text(this.font, "Width   " + scaleText(LandscapeDesignerClient.WIDTH_SCALE),
                left + 356, top + 108, 0xFFE0E0E0, false);
        graphics.text(this.font, "Smooth  " + scaleText(LandscapeDesignerClient.SMOOTHNESS_SCALE),
                left + 356, top + 142, 0xFFE0E0E0, false);
        graphics.text(this.font, "Rotation: " + Math.round(LandscapeDesignerClient.ROTATION_DEGREES) + "°",
                left + 356, top + 224, 0xFFE0E0E0, false);
        graphics.text(this.font, "Distance: " + String.format(java.util.Locale.ROOT, "%.0f", LandscapeDesignerClient.PREVIEW_DISTANCE),
                left + 432, top + 224, 0xFFE0E0E0, false);
        drawCurve(graphics, canvasLeft, canvasTop);

        DesignSnapshot snapshot = LandscapeDesignerClient.SESSION.snapshot();
        graphics.text(this.font, "Points: " + snapshot.curvePoints().size()
                + "    Brush strokes: " + snapshot.brushStrokes().size()
                + "    " + (snapshot.curveClosed() ? "Closed" : "Open"),
                left + 14, top + PANEL_HEIGHT - 48, 0xFFE0E0E0, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (!isInsideCanvas(event.x(), event.y())) return false;

        int canvasLeft = (this.width - PANEL_WIDTH) / 2 + 20;
        int canvasTop = (this.height - PANEL_HEIGHT) / 2 + 52;
        if (LandscapeDesignerClient.SESSION.mode() == DesignMode.BRUSH) {
            if (event.button() != 0) return false;
            draggingBrush = brushTool.pointerDown(toWorld(event.x(), event.y(), canvasLeft, canvasTop));
            return draggingBrush;
        }
        int nearest = findNearestPoint(event.x(), event.y(), canvasLeft, canvasTop);

        // Right-drag edits the outgoing handle; middle-drag edits the incoming handle.
        if ((event.button() == 1 || event.button() == 2) && nearest >= 0) {
            LandscapeDesignerClient.SESSION.selectControlPoint(nearest);
            draggingHandle = event.button() == 2 ? 1 : 2;
            updateDraggedHandle(event.x(), event.y(), canvasLeft, canvasTop);
            return true;
        }
        if (event.button() != 0) return false;

        if (nearest >= 0) {
            LandscapeDesignerClient.SESSION.selectControlPoint(nearest);
            draggingPoint = true;
        } else {
            LandscapeDesignerClient.SESSION.addControlPoint(toWorld(event.x(), event.y(), canvasLeft, canvasTop));
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (draggingBrush) {
            int canvasLeft = (this.width - PANEL_WIDTH) / 2 + 20;
            int canvasTop = (this.height - PANEL_HEIGHT) / 2 + 52;
            if (isInsideCanvas(event.x(), event.y())) {
                brushTool.pointerMove(toWorld(event.x(), event.y(), canvasLeft, canvasTop));
            }
            return true;
        }
        if (draggingHandle != 0) {
            int canvasLeft = (this.width - PANEL_WIDTH) / 2 + 20;
            int canvasTop = (this.height - PANEL_HEIGHT) / 2 + 52;
            if (isInsideCanvas(event.x(), event.y())) {
                updateDraggedHandle(event.x(), event.y(), canvasLeft, canvasTop);
            }
            return true;
        }
        if (draggingPoint) {
            int canvasLeft = (this.width - PANEL_WIDTH) / 2 + 20;
            int canvasTop = (this.height - PANEL_HEIGHT) / 2 + 52;
            if (isInsideCanvas(event.x(), event.y())) {
                LandscapeDesignerClient.SESSION.moveSelectedPoint(
                        toWorld(event.x(), event.y(), canvasLeft, canvasTop));
            }
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingBrush) {
            brushTool.pointerUp();
            draggingBrush = false;
        }
        draggingPoint = false;
        draggingHandle = 0;
        return super.mouseReleased(event);
    }

    private void updateDraggedHandle(double mouseX, double mouseY, int canvasLeft, int canvasTop) {
        DesignSnapshot snapshot = LandscapeDesignerClient.SESSION.snapshot();
        int selected = snapshot.selectedPointIndex();
        if (selected < 0 || selected >= snapshot.curvePoints().size()) return;
        ControlPoint point = snapshot.curvePoints().get(selected);
        Vec2 offset = toWorld(mouseX, mouseY, canvasLeft, canvasTop).subtract(point.anchor());
        Vec2 incoming = draggingHandle == 1 ? offset : point.incomingHandle();
        Vec2 outgoing = draggingHandle == 2 ? offset : point.outgoingHandle();
        LandscapeDesignerClient.SESSION.setSelectedHandles(incoming, outgoing);
    }

    private boolean isInsideCanvas(double x, double y) {
        int left = (this.width - PANEL_WIDTH) / 2 + 20;
        int top = (this.height - PANEL_HEIGHT) / 2 + 52;
        return x >= left && x < left + CANVAS_WIDTH && y >= top && y < top + CANVAS_HEIGHT;
    }

    private int findNearestPoint(double mouseX, double mouseY, int canvasLeft, int canvasTop) {
        List<ControlPoint> points = LandscapeDesignerClient.SESSION.snapshot().curvePoints();
        int nearest = -1;
        double nearestDistance = 10.0;
        for (int i = 0; i < points.size(); i++) {
            Vec2 screen = toCanvas(points.get(i).anchor(), canvasLeft, canvasTop);
            double distance = Math.hypot(screen.x() - mouseX, screen.y() - mouseY);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = i;
            }
        }
        return nearest;
    }

    private Vec2 toWorld(double mouseX, double mouseY, int canvasLeft, int canvasTop) {
        return new Vec2((mouseX - canvasLeft - 18.0) / 18.0,
                (mouseY - canvasTop - 18.0) / 18.0);
    }

    private void drawCurve(GuiGraphicsExtractor graphics, int left, int top) {
        DesignSnapshot snapshot = LandscapeDesignerClient.SESSION.snapshot();
        for (BrushStroke stroke : snapshot.brushStrokes()) {
            List<Vec2> outline = BrushFootprint.outline(stroke);
            for (int i = 0; i < outline.size(); i++) {
                drawLine(graphics, toCanvas(outline.get(i), left, top),
                        toCanvas(outline.get((i + 1) % outline.size()), left, top), 0xFFFFB86C);
            }
        }
        for (int i = 1; i < snapshot.activeBrushSamples().size(); i++) {
            drawLine(graphics, toCanvas(snapshot.activeBrushSamples().get(i - 1), left, top),
                    toCanvas(snapshot.activeBrushSamples().get(i), left, top), 0xFFFFD6A5);
        }
        List<ControlPoint> points = snapshot.curvePoints();
        if (points.isEmpty()) {
            if (snapshot.brushStrokes().isEmpty() && snapshot.activeBrushSamples().isEmpty()) {
                graphics.text(this.font, LandscapeDesignerClient.SESSION.mode() == DesignMode.BRUSH
                                ? "Drag here to draw a freehand terrain footprint"
                                : "Click anywhere in this area to place your first point",
                        left + 16, top + 58, 0xFF9AA7B0, false);
            }
            return;
        }
        for (int i = 0; i < points.size(); i++) {
            ControlPoint point = points.get(i);
            Vec2 anchor = toCanvas(point.anchor(), left, top);
            if (i == snapshot.selectedPointIndex()) {
                drawHandle(graphics, point.anchor(), point.incomingPosition(), left, top, 0xFF8AB4F8);
                drawHandle(graphics, point.anchor(), point.outgoingPosition(), left, top, 0xFFFFB86C);
            }
            graphics.fill((int) anchor.x() - 3, (int) anchor.y() - 3,
                    (int) anchor.x() + 4, (int) anchor.y() + 4,
                    i == snapshot.selectedPointIndex() ? 0xFFFFD166 : 0xFF70C1B3);
        }
        if (points.size() < 2) return;
        Spline spline = new Spline(points, snapshot.curveClosed());
        for (BezierCurve segment : spline.segments()) {
            List<Vec2> samples = segment.sample(48);
            for (int i = 1; i < samples.size(); i++) {
                drawLine(graphics, toCanvas(samples.get(i - 1), left, top),
                        toCanvas(samples.get(i), left, top), 0xFF70C1B3);
            }
        }
    }

    private void drawHandle(GuiGraphicsExtractor graphics, Vec2 anchorPoint, Vec2 handlePoint,
                            int left, int top, int color) {
        if (handlePoint.equals(anchorPoint)) return;
        Vec2 anchor = toCanvas(anchorPoint, left, top);
        Vec2 handle = toCanvas(handlePoint, left, top);
        drawLine(graphics, anchor, handle, color);
        graphics.fill((int) handle.x() - 3, (int) handle.y() - 3,
                (int) handle.x() + 4, (int) handle.y() + 4, color);
    }

    private Vec2 toCanvas(Vec2 point, int left, int top) {
        return new Vec2(left + 18 + point.x() * 18.0, top + 18 + point.y() * 18.0);
    }

    private void drawLine(GuiGraphicsExtractor graphics, Vec2 from, Vec2 to, int color) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.round(from.x() + dx * t);
            int y = (int) Math.round(from.y() + dy * t);
            graphics.fill(x, y, x + 2, y + 2, color);
        }
    }
}
