package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import logic.GasStationSimulator;
import logic.Pump;
import logic.Vehicle;

public class StationPanel extends JPanel {
    private GasStationSimulator simulator;

    public StationPanel() {
        setBackground(new Color(248, 250, 252));
    }

    public void setSimulator(GasStationSimulator simulator) {
        this.simulator = simulator;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (simulator == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));

        Pump[] pumps = simulator.getPumps();
        int pumpBoxW = 130;
        int pumpBoxH = 88;
        int gap = 16;
        int startX = 24;
        int pumpY = 28;

        g2.setColor(new Color(15, 23, 42));
        g2.drawString("PUMPS (FIFO Dispatch)", startX, 18);

        for (int i = 0; i < pumps.length; i++) {
            Pump p = pumps[i];
            int x = startX + i * (pumpBoxW + gap);
            g2.setColor(p.isBusy() ? new Color(254, 243, 199) : new Color(220, 252, 231));
            g2.fillRoundRect(x, pumpY, pumpBoxW, pumpBoxH, 12, 12);
            g2.setColor(p.isBusy() ? new Color(217, 119, 6) : new Color(22, 163, 74));
            g2.drawRoundRect(x, pumpY, pumpBoxW, pumpBoxH, 12, 12);

            g2.setColor(new Color(15, 23, 42));
            g2.drawString("Pump #" + p.id, x + 12, pumpY + 24);
            if (p.isBusy()) {
                Vehicle v = p.getCurrentVehicle();
                g2.drawString("Vehicle: V" + v.id, x + 12, pumpY + 48);
                g2.drawString("Left: " + p.getRemainingTicks() + " ticks", x + 12, pumpY + 70);
            } else {
                g2.drawString("Status: IDLE", x + 12, pumpY + 48);
                g2.drawString("Served: " + p.getServedCount(), x + 12, pumpY + 70);
            }
        }

        int queueY = pumpY + pumpBoxH + 56;
        g2.setColor(new Color(15, 23, 42));
        g2.drawString("WAITING QUEUE (Front -> Back): " + simulator.getQueueSize(), startX, queueY - 12);

        Vehicle[] queued = simulator.getQueueSnapshot();
        int maxDraw = Math.min(queued.length, 18);
        int cardW = 68;
        int cardH = 54;
        for (int i = 0; i < maxDraw; i++) {
            Vehicle v = queued[i];
            int x = startX + i * (cardW + 8);
            g2.setColor(new Color(219, 234, 254));
            g2.fillRoundRect(x, queueY, cardW, cardH, 8, 8);
            g2.setColor(new Color(37, 99, 235));
            g2.drawRoundRect(x, queueY, cardW, cardH, 8, 8);
            g2.setColor(new Color(15, 23, 42));
            g2.drawString("V" + v.id, x + 10, queueY + 22);
            g2.drawString("s=" + v.serviceDuration, x + 10, queueY + 42);
        }
        if (queued.length > maxDraw) {
            g2.drawString("+" + (queued.length - maxDraw) + " more", startX + maxDraw * (cardW + 8) + 6, queueY + 32);
        }
    }
}