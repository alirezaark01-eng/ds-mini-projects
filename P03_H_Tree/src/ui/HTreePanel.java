package ui;

import logic.HTreeGenerator;
import logic.ScaleMode;
import logic.Segment;
import logic.SvgExporter;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class HTreePanel extends JPanel {

    private final HTreeGenerator generator = new HTreeGenerator();
    private List<Segment> segments = Collections.emptyList();
    private int visibleCount = 0;
    private int currentDepth = 0;
    private ScaleMode scaleMode = ScaleMode.HALF;

    private Timer animationTimer;
    private Consumer<String> onProgress;

    public HTreePanel() {
        setBackground(new Color(0x0f, 0x17, 0x2a));
        animationTimer = new Timer(100, e -> {
            if (visibleCount < segments.size()) {
                visibleCount++;
                repaint();
                notifyProgress();
            } else {
                stopAnimation();
                notifyProgress();
            }
        });
    }

    public void setOnProgress(Consumer<String> onProgress) {
        this.onProgress = onProgress;
    }

    public boolean hasSegments() {
        return !segments.isEmpty();
    }

    public void rebuild(int depth, ScaleMode mode, boolean animate) {
        stopAnimation();
        this.currentDepth = Math.max(1, Math.min(HTreeGenerator.MAX_SAFE_DEPTH, depth));
        this.scaleMode = (mode == null) ? ScaleMode.HALF : mode;

        int w = Math.max(400, getWidth());
        int h = Math.max(400, getHeight());
        double initialSize = Math.min(w, h) / 2.0;

        this.segments = generator.generate(w / 2.0, h / 2.0, initialSize, this.currentDepth, this.scaleMode);
        this.visibleCount = animate ? 0 : segments.size();
        repaint();
        notifyProgress();

        if (animate && !segments.isEmpty() && animationTimer != null) {
            animationTimer.start();
        }
    }

    public void stepOnce() {
        stopAnimation();
        if (visibleCount < segments.size()) {
            visibleCount = Math.min(segments.size(), visibleCount + 3);
            repaint();
            notifyProgress();
        }
    }

    public void showAll() {
        stopAnimation();
        visibleCount = segments.size();
        repaint();
        notifyProgress();
    }

    public void stopAnimation() {
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
    }

    public void setAnimationDelayMs(int delayMs) {
        if (animationTimer != null) {
            animationTimer.setDelay(Math.max(1, delayMs));
        }
    }

    public void exportPng(File file) throws IOException {
        if (segments.isEmpty()) {
            throw new IOException("No H-Tree generated yet.");
        }
        int w = Math.max(800, getWidth());
        int h = Math.max(800, getHeight());
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        renderScene(g2, w, h, segments.size());
        g2.dispose();
        ImageIO.write(image, "PNG", file);
    }

    public void exportSvg(File file) throws IOException {
        if (segments.isEmpty()) {
            throw new IOException("No H-Tree generated yet.");
        }
        int w = Math.max(800, getWidth());
        int h = Math.max(800, getHeight());
        double initialSize = Math.min(w, h) / 2.0;
        List<Segment> exportSegments = generator.generate(w / 2.0, h / 2.0, initialSize, currentDepth, scaleMode);
        SvgExporter.export(file, w, h, currentDepth, exportSegments);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        renderScene(g2, getWidth(), getHeight(), visibleCount);
        g2.dispose();
    }

    private void renderScene(Graphics2D g2, int width, int height, int limit) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        g2.setColor(new Color(0x0f, 0x17, 0x2a));
        g2.fillRect(0, 0, width, height);

        int count = Math.min(limit, segments.size());
        for (int i = 0; i < count; i++) {
            Segment s = segments.get(i);
            g2.setColor(SvgExporter.colorForDepth(s.depth(), currentDepth));
            float strokeWidth = SvgExporter.strokeForDepth(s.depth(), currentDepth);
            g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(s.x1(), s.y1(), s.x2(), s.y2()));
        }
    }

    private void notifyProgress() {
        if (onProgress != null) {
            if (currentDepth <= 0 || segments.isEmpty()) {
                onProgress.accept("Enter depth and ratio, then click Draw or Animate.");
                return;
            }
            long hCount = HTreeGenerator.totalHShapes(currentDepth);
            String msg = String.format(
                    "Depth: %d | H-Shapes: %d | Segments: %d / %d | Stack: O(%d) | Time: O(4^%d)",
                    currentDepth, hCount, visibleCount, segments.size(), currentDepth, currentDepth
            );
            onProgress.accept(msg);
        }
    }
}