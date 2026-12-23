package dev.landscapedesigner.geometry;

import java.util.ArrayList;
import java.util.List;

/** Converts editable curves into approximately evenly spaced points. */
public final class ShapeSampler {
    private static final int LENGTH_ESTIMATE_DIVISIONS = 32;

    private ShapeSampler() { }

    /**
     * Samples a spline by approximate arc length. Spacing is carried across
     * segment boundaries, so adding another Bézier segment does not restart
     * the sampling interval. The first and final endpoints are included.
     */
    public static List<Vec2> sampleBySpacing(Spline spline, double spacing) {
        if (!Double.isFinite(spacing) || spacing <= 0.0) {
            throw new IllegalArgumentException("spacing must be a finite positive value");
        }

        List<Vec2> densePath = new ArrayList<>();
        for (BezierCurve curve : spline.segments()) {
            int divisions = Math.max(8, (int) Math.ceil(
                    curve.approximateLength(LENGTH_ESTIMATE_DIVISIONS)
                            / Math.max(spacing / 4.0, 0.05)));
            List<Vec2> segmentSamples = curve.sample(divisions);

            if (densePath.isEmpty()) {
                densePath.addAll(segmentSamples);
            } else {
                densePath.addAll(segmentSamples.subList(1, segmentSamples.size()));
            }
        }

        List<Vec2> result = new ArrayList<>();
        Vec2 first = densePath.getFirst();
        result.add(first);

        double distanceUntilNextSample = spacing;
        Vec2 previous = first;

        for (int i = 1; i < densePath.size(); i++) {
            Vec2 current = densePath.get(i);
            double edgeRemaining = previous.distanceTo(current);

            while (edgeRemaining > 1.0e-9 && edgeRemaining >= distanceUntilNextSample) {
                double fraction = distanceUntilNextSample / edgeRemaining;
                Vec2 emitted = previous.lerp(current, fraction);
                result.add(emitted);
                previous = emitted;
                edgeRemaining = previous.distanceTo(current);
                distanceUntilNextSample = spacing;
            }

            distanceUntilNextSample -= edgeRemaining;
            previous = current;
        }

        Vec2 endpoint = densePath.getLast();
        if (!result.getLast().equals(endpoint)) {
            result.add(endpoint);
        }
        return List.copyOf(result);
    }
}
