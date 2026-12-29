package logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HTreeGenerator {

    public static final int MAX_SAFE_DEPTH = 8;

    public List<Segment> generate(double centerX, double centerY, double size, int depth, ScaleMode mode) {
        if (depth <= 0 || size <= 0.0) {
            return Collections.emptyList();
        }
        ScaleMode effectiveMode = (mode == null) ? ScaleMode.HALF : mode;
        List<Segment> segments = new ArrayList<>(estimateSegmentCount(depth));
        generateLines(depth, centerX, centerY, size, effectiveMode, segments);
        return segments;
    }

    private void generateLines(int n, double x, double y, double size, ScaleMode mode, List<Segment> out) {
        if (n == 0) {
            return;
        }

        double x0 = x - size / 2.0;
        double x1 = x + size / 2.0;
        double y0 = y - size / 2.0;
        double y1 = y + size / 2.0;

        out.add(new Segment(x0, y, x1, y, n, true));
        out.add(new Segment(x0, y0, x0, y1, n, false));
        out.add(new Segment(x1, y0, x1, y1, n, false));

        double nextSize = mode.nextSize(size);
        generateLines(n - 1, x0, y0, nextSize, mode, out);
        generateLines(n - 1, x0, y1, nextSize, mode, out);
        generateLines(n - 1, x1, y0, nextSize, mode, out);
        generateLines(n - 1, x1, y1, nextSize, mode, out);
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