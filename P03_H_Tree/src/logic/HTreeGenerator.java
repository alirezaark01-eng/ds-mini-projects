package logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HTreeGenerator {

    public static final int MAX_SAFE_DEPTH = 8;

    public List<Segment> generate(double centerX, double centerY, double length, int depth, ScaleMode mode) {
        if (depth <= 0 || length <= 0.0) {
            return Collections.emptyList();
        }
        ScaleMode effectiveMode = (mode == null) ? ScaleMode.SQRT_2 : mode;
        List<Segment> segments = new ArrayList<>(estimateSegmentCount(depth));
        drawHTree(centerX, centerY, length, depth, effectiveMode, segments);
        return segments;
    }

    private void drawHTree(double x, double y, double length, int depth, ScaleMode mode, List<Segment> out) {
        if (depth == 0) {
            return;
        }

        double half = length / 2.0;
        double leftX = x - half;
        double rightX = x + half;
        double topY = y - half;
        double bottomY = y + half;

        // Horizontal crossbar centered at (x, y)
        out.add(new Segment(leftX, y, rightX, y, depth, true));
        // Left and right vertical bars of length L
        out.add(new Segment(leftX, topY, leftX, bottomY, depth, false));
        out.add(new Segment(rightX, topY, rightX, bottomY, depth, false));

        double nextLength = mode.nextLength(length);
        int nextDepth = depth - 1;

        // Four endpoints: (x - L/2, y + L/2), (x - L/2, y - L/2), (x + L/2, y + L/2), (x + L/2, y - L/2)
        drawHTree(leftX, bottomY, nextLength, nextDepth, mode, out);
        drawHTree(leftX, topY, nextLength, nextDepth, mode, out);
        drawHTree(rightX, bottomY, nextLength, nextDepth, mode, out);
        drawHTree(rightX, topY, nextLength, nextDepth, mode, out);
    }

    public static long totalHShapes(int depth) {
        if (depth <= 0) {
            return 0L;
        }
        long pow4 = 1L;
        for (int i = 0; i < depth; i++) {
            pow4 *= 4L;
        }
        return (pow4 - 1L) / 3L;
    }

    public static int estimateSegmentCount(int depth) {
        long shapes = totalHShapes(depth);
        long total = shapes * 3L;
        return (total > Integer.MAX_VALUE / 2) ? Integer.MAX_VALUE / 2 : (int) total;
    }
}