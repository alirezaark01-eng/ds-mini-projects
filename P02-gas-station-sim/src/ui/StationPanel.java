package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import logic.GasStationSimulator;
import logic.Pump;
import logic.Vehicle;

public class StationPanel extends JPanel {
    private static final Color BG_TOP = new Color(5, 16, 33);
    private static final Color BG_BOTTOM = new Color(10, 32, 62);
    private static final Color GRID_COLOR = new Color(34, 211, 238, 22);
    private static final Color CYAN = new Color(56, 189, 248);
    private static final Color CYAN_BRIGHT = new Color(125, 211, 252);
    private static final Color AMBER = new Color(251, 191, 36);
    private static final Color EMERALD = new Color(52, 211, 153);
    private static final Color CORAL = new Color(248, 113, 113);
    private static final Color PANEL_FILL = new Color(11, 37, 71, 210);

    private GasStationSimulator simulator;
    private int scanY = 0;

    public StationPanel() {
        setBackground(BG_TOP);
    }

    public void setSimulator(GasStationSimulator simulator) {
        this.simulator = simulator;
        repaint();
    }

    public void advanceScanline() {
        int h = Math.max(1, getHeight());
        scanY = (scanY + 9) % h;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOTTOM));
        g2.fillRect(0, 0, w, h);

        drawBlueprintGrid(g2, w, h);
        drawScanline(g2, w, h);

        if (simulator == null) {
            return;
        }

        drawHudHeader(g2, w);
        drawPumpBays(g2, w);
        drawFlowConduit(g2, w);
        drawQueueTrack(g2, w);
        drawCircularPointersBar(g2, w);
    }

    private void drawBlueprintGrid(Graphics2D g2, int w, int h) {
        g2.setColor(GRID_COLOR);
        int step = 28;
        for (int x = 0; x < w; x += step) {
            g2.drawLine(x, 0, x, h);
        }
        for (int y = 0; y < h; y += step) {
            g2.drawLine(0, y, w, y);
        }
    }

    private void drawScanline(Graphics2D g2, int w, int h) {
        g2.setPaint(new GradientPaint(0, scanY - 18, new Color(56, 189, 248, 0),
                0, scanY, new Color(56, 189, 248, 34)));
        g2.fillRect(0, Math.max(0, scanY - 18), w, 18);
        g2.setColor(new Color(125, 211, 252, 65));
        g2.drawLine(0, scanY, w, scanY);
    }

    private void drawHudHeader(Graphics2D g2, int w) {
        g2.setColor(CYAN_BRIGHT);
        g2.setFont(new Font("Consolas", Font.BOLD, 13));
        String status = simulator.isFinished() ? "STATUS: SCAN COMPLETE" : "STATUS: LIVE TELEMETRY";
        g2.drawString("OPTIC-ANALYZER // CLOCK " + GasStationSimulator.formatClock(simulator.getCurrentTick()), 20, 24);
        g2.drawString(status, w - 230, 24);

        g2.setColor(new Color(56, 189, 248, 120));
        g2.drawLine(20, 32, w - 20, 32);
    }

    private void drawPumpBays(Graphics2D g2, int w) {
        Pump[] pumps = simulator.getPumps();
        int margin = 20;
        int gap = 14;
        int bayW = Math.max(120, (w - margin * 2 - gap * (pumps.length - 1)) / pumps.length);
        int bayH = 112;
        int y = 52;

        for (int i = 0; i < pumps.length; i++) {
            Pump p = pumps[i];
            int x = margin + i * (bayW + gap);
            boolean busy = p.isBusy();
            Color accent = busy ? AMBER : EMERALD;

            g2.setColor(PANEL_FILL);
            g2.fillRoundRect(x, y, bayW, bayH, 10, 10);
            g2.setStroke(new BasicStroke(1.6f));
            g2.setColor(accent);
            g2.drawRoundRect(x, y, bayW, bayH, 10, 10);
            drawCornerBrackets(g2, x, y, bayW, bayH, accent);

            g2.setFont(new Font("Consolas", Font.BOLD, 12));
            g2.setColor(CYAN_BRIGHT);
            g2.drawString("BAY-0" + p.id, x + 12, y + 22);

            g2.setColor(accent);
            g2.drawString(busy ? "[FUELING]" : "[STANDBY]", x + bayW - 92, y + 22);

            if (busy) {
                Vehicle v = p.getCurrentVehicle();
                drawSchematicCar(g2, x + 12, y + 34, 58, 28, AMBER, "V" + v.id);
                g2.setColor(Color.WHITE);
                g2.drawString("REM: " + p.getRemainingTicks() + "m", x + 80, y + 52);
                g2.setColor(CYAN_BRIGHT);
                g2.drawString("SRV: " + v.serviceDuration + "m", x + 80, y + 68);

                int barX = x + 12;
                int barY = y + 84;
                int barW = bayW - 24;
                g2.setColor(new Color(15, 23, 42));
                g2.fillRect(barX, barY, barW, 12);
                g2.setColor(AMBER);
                g2.fillRect(barX, barY, (int) (barW * p.getProgress()), 12);
                g2.setColor(new Color(148, 163, 184));
                g2.drawRect(barX, barY, barW, 12);
            } else {
                g2.setColor(new Color(148, 163, 184));
                g2.drawString("NO VEHICLE IN BAY", x + 12, y + 56);
                g2.setColor(EMERALD);
                g2.drawString("SERVED: " + p.getServedCount(), x + 12, y + 88);
            }
        }
    }

    private void drawFlowConduit(Graphics2D g2, int w) {
        int y = 194;
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{7f, 6f}, 0f));
        g2.setColor(new Color(56, 189, 248, 150));
        g2.drawLine(36, y, w - 36, y);
        g2.setStroke(new BasicStroke(1.5f));

        drawArrow(g2, w / 2 - 90, y, true);
        g2.setFont(new Font("Consolas", Font.PLAIN, 11));
        g2.setColor(CYAN_BRIGHT);
        g2.drawString("FIFO DISPATCH CONDUIT (FRONT -> BAYS)", w / 2 - 68, y - 6);
    }

    private void drawQueueTrack(Graphics2D g2, int w) {
        int margin = 20;
        int y = 216;
        int trackH = 112;

        g2.setColor(PANEL_FILL);
        g2.fillRoundRect(margin, y, w - margin * 2, trackH, 10, 10);
        g2.setColor(new Color(56, 189, 248, 140));
        g2.drawRoundRect(margin, y, w - margin * 2, trackH, 10, 10);

        int cap = simulator.getMaxQueueCapacity();
        int size = simulator.getQueueSize();
        boolean nearFull = size >= cap;

        g2.setFont(new Font("Consolas", Font.BOLD, 12));
        g2.setColor(nearFull ? CORAL : CYAN_BRIGHT);
        g2.drawString(String.format("FIFO BUFFER QUEUE // %d / %d SLOTS", size, cap), margin + 14, y + 22);

        Vehicle[] queued = simulator.getQueueSnapshot();
        int carW = 72;
        int carH = 54;
        int gap = 10;
        int availW = w - margin * 2 - 28;
        int maxSlots = Math.max(1, availW / (carW + gap));
        int drawCount = Math.min(queued.length, maxSlots);

        int startX = margin + 14;
        int carY = y + 38;

        for (int i = 0; i < maxSlots; i++) {
            int x = startX + i * (carW + gap);
            if (i < drawCount) {
                Vehicle v = queued[i];
                Color c = i == 0 ? EMERALD : CYAN;
                drawSchematicCar(g2, x, carY, carW, carH, c, "V" + v.id);
                g2.setFont(new Font("Consolas", Font.PLAIN, 10));
                g2.setColor(Color.WHITE);
                g2.drawString("s=" + v.serviceDuration + "m", x + 16, carY + carH - 6);
                if (i == 0) {
                    g2.setColor(EMERALD);
                    g2.drawString("HEAD", x + 18, carY - 3);
                }
            } else {
                g2.setColor(new Color(30, 64, 108, 90));
                g2.drawRoundRect(x, carY, carW, carH, 8, 8);
            }
        }

        if (queued.length > drawCount) {
            g2.setColor(AMBER);
            g2.setFont(new Font("Consolas", Font.BOLD, 12));
            g2.drawString("+" + (queued.length - drawCount) + " OVERFLOW", w - margin - 115, y + 22);
        }
    }

    private void drawCircularPointersBar(Graphics2D g2, int w) {
        int margin = 20;
        int y = 346;
        g2.setFont(new Font("Consolas", Font.PLAIN, 12));
        g2.setColor(CYAN_BRIGHT);
        g2.drawString(String.format(
                "CIRCULAR ARRAY POINTERS  |  headIdx: %d  |  tailIdx: %d  |  LAST EVENT: %s",
                simulator.getQueueHeadIndex(),
                simulator.getQueueTailIndex(),
                simulator.getLastEvent()
        ), margin, y + 18);
    }

    private void drawSchematicCar(Graphics2D g2, int x, int y, int w, int h, Color color, String label) {
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 38));
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawRoundRect(x, y, w, h, 10, 10);
        g2.drawLine(x + 12, y + 6, x + w - 12, y + 6);
        g2.setFont(new Font("Consolas", Font.BOLD, 12));
        g2.setColor(Color.WHITE);
        g2.drawString(label, x + 10, y + 23);
    }

    private void drawCornerBrackets(Graphics2D g2, int x, int y, int w, int h, Color c) {
        int len = 10;
        g2.setColor(c);
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawLine(x, y, x + len, y);
        g2.drawLine(x, y, x, y + len);
        g2.drawLine(x + w, y + h, x + w - len, y + h);
        g2.drawLine(x + w, y + h, x + w, y + h - len);
    }

    private void drawArrow(Graphics2D g2, int x, int y, boolean up) {
        int d = up ? -6 : 6;
        Polygon p = new Polygon(
                new int[]{x, x - 5, x + 5},
                new int[]{y + d, y, y},
                3
        );
        g2.fillPolygon(p);
    }
}