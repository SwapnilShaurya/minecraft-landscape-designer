package dev.landscapedesigner.geometry;

import java.util.ArrayList;
import java.util.List;

/** Converts editable curves into approximately evenly spaced points. */
public final class ShapeSampler {
    private static final int LENGTH_ESTIMATE_DIVISIONS = 32;

    private ShapeSampler() { }

    /** Samples a spline by approximate arc length; includes its first and final endpoints. */
    public static List<Vec2> sampleBySpacing(Spline spline, double spacing) {
        if (!Double.isFinite(spacing) || spacing <= 0.0) {
            throw new IllegalArgumentException("spacing must be a finite positive value");
        }

        List<Vec2> result = new ArrayList<>();
        List<BezierCurve> segments = spline.segments();

        for (int segmentIndex = 0; segmentIndex < segments.size(); segmentIndex++) {
            BezierCurve curve = segments.get(segmentIndex);
            int divisions = Math.max(8, (int) Math.ceil(
                    curve.approximateLength(LENGTH_ESTIMATE_DIVISIONS) / Math.max(spacing / 4.0, 0.05)));
            List<Vec2> dense = curve.sample(divisions);

            if (result.isEmpty()) result.add(dense.getFirst());

            double distanceSinceLastOutput = 0.0;
            Vec2 previous = dense.getFirst();

            for (int i = 1; i < dense.size(); i++) {
                Vec2 current = dense.get(i);
                double edgeRemaining = previous.distanceTo(current);

                while (edgeRemaining > 1.0e-9
                        && distanceSinceLastOutput + edgeRemaining >= spacing) {
                    double needed = spacing - distanceSinceLastOutput;
                    double fraction = needed / edgeRemaining;
                    Vec2 emitted = previous.lerp(current, fraction);
                    result.add(emitted);
                    previous = emitted;
                    edgeRemaining = previous.distanceTo(current);
                    distanceSinceLastOutput = 0.0;
                }

                distanceSinceLastOutput += edgeRemaining;
                previous = current;
            }

            if (segmentIndex < segments.size() - 1
                    && !result.getLast().equals(dense.getLast())) {
                result.add(dense.getLast());
            }
        }

        Vec2 endpoint = segments.getLast().evaluate(1.0);
        if (!result.getLast().equals(endpoint)) result.add(endpoint);
        return List.copyOf(result);
    }
}
