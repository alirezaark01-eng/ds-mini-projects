package logic;

import java.awt.Color;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

public class SvgExporter {

    public static void export(File file, int width, int height, int maxDepth, List<Segment> segments) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write(String.format(Locale.US,
                    "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\">\n",
                    width, height, width, height));
            writer.write(String.format(Locale.US, "  <rect width=\"100%%\" height=\"100%%\" fill=\"#0f172a\"/>\n"));

            for (Segment s : segments) {
                Color color = colorForDepth(s.depth(), maxDepth);
                float stroke = strokeForDepth(s.depth(), maxDepth);
                String hex = String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
                writer.write(String.format(Locale.US,
                        "  <line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" stroke=\"%s\" stroke-width=\"%.2f\" stroke-linecap=\"round\"/>\n",
                        s.x1(), s.y1(), s.x2(), s.y2(), hex, stroke));
            }
            writer.write("</svg>\n");
        }
    }

    public static Color colorForDepth(int depth, int maxDepth) {
        int safeMax = Math.max(1, maxDepth);
        float t = 1.0f - (float) (depth - 1) / (float) safeMax;
        t = Math.max(0f, Math.min(1f, t));
        float hue = 0.55f - 0.35f * t; // Cyan/blue at root -> emerald/amber at deeper levels
        return Color.getHSBColor(hue, 0.78f, 0.96f);
    }

    public static float strokeForDepth(int depth, int maxDepth) {
        int safeMax = Math.max(1, maxDepth);
        float ratio = (float) depth / (float) safeMax;
        return 1.0f + ratio * 4.5f;
    }
}