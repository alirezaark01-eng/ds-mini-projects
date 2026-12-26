package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import logic.GasStationSimulator;
import logic.GasStationSimulator.BatchSummary;
import logic.GasStationSimulator.ServiceScenario;

public class StationFrame extends JFrame {
    private static final Color BAR_BG = new Color(7, 22, 43);
    private static final Color ACCENT = new Color(56, 189, 248);

    private final StationPanel stationPanel = new StationPanel();
    private final JTextArea logArea = new JTextArea(14, 34);
    private final JLabel statsLabel = new JLabel();
    private final JProgressBar progressBar = new JProgressBar(0, 100);

    private final JSpinner pumpsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 6, 1));
    private final JSpinner capacitySpinner = new JSpinner(new SpinnerNumberModel(40, 1, 200, 1));
    private final JSpinner maxTicksSpinner = new JSpinner(new SpinnerNumberModel(1440, 20, 2880, 60));
    private final JComboBox<ServiceScenario> scenarioBox = new JComboBox<>(ServiceScenario.values());
    private final JSlider speedSlider = new JSlider(20, 400, 150);

    private final Timer simTimer;
    private final Timer scanTimer;
    private GasStationSimulator simulator;
    private long seed = 42L;
    private boolean reportShownForRun = false;

    public StationFrame() {
        super("P02 - Gas Station Simulation (Robot Telemetry HUD)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));

        initSimulator();

        JButton startStopBtn = new JButton("Start / Pause");
        JButton stepBtn = new JButton("Step");
        JButton reportBtn = new JButton("Finish & Report");
        JButton batchBtn = new JButton("Batch x25");
        JButton resetBtn = new JButton("Reset");

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        topBar.setBackground(BAR_BG);
        topBar.add(startStopBtn);
        topBar.add(stepBtn);
        topBar.add(reportBtn);
        topBar.add(batchBtn);
        topBar.add(resetBtn);
        topBar.add(makeLabel("Scenario:"));
        topBar.add(scenarioBox);
        topBar.add(makeLabel("Pumps:"));
        topBar.add(pumpsSpinner);
        topBar.add(makeLabel("Cap:"));
        topBar.add(capacitySpinner);
        topBar.add(makeLabel("Min:"));
        topBar.add(maxTicksSpinner);
        topBar.add(makeLabel("Speed:"));
        topBar.add(speedSlider);

        logArea.setEditable(false);
        logArea.setBackground(new Color(4, 14, 28));
        logArea.setForeground(new Color(186, 230, 253));
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);

        progressBar.setStringPainted(true);
        progressBar.setBackground(BAR_BG);
        progressBar.setForeground(ACCENT);

        statsLabel.setForeground(new Color(224, 242, 254));
        statsLabel.setFont(new Font("Consolas", Font.BOLD, 12));

        JPanel bottomBar = new JPanel(new BorderLayout(8, 4));
        bottomBar.setBackground(BAR_BG);
        bottomBar.add(progressBar, BorderLayout.NORTH);
        bottomBar.add(statsLabel, BorderLayout.SOUTH);

        add(topBar, BorderLayout.NORTH);
        add(stationPanel, BorderLayout.CENTER);
        add(logScroll, BorderLayout.EAST);
        add(bottomBar, BorderLayout.SOUTH);

        simTimer = new Timer(150, e -> advanceOneTick());
        scanTimer = new Timer(45, e -> stationPanel.advanceScanline());
        scanTimer.start();

        startStopBtn.addActionListener(e -> {
            if (simulator.isFinished()) {
                showReportDialog();
                return;
            }
            if (simTimer.isRunning()) {
                simTimer.stop();
            } else {
                simTimer.start();
            }
        });
        stepBtn.addActionListener(e -> {
            simTimer.stop();
            advanceOneTick();
        });
        reportBtn.addActionListener(e -> {
            simTimer.stop();
            showReportDialog();
        });
        batchBtn.addActionListener(e -> {
            simTimer.stop();
            runBatchDialog();
        });
        resetBtn.addActionListener(e -> {
            simTimer.stop();
            seed++;
            initSimulator();
            logArea.setText("");
        });
        scenarioBox.addActionListener(e -> {
            simTimer.stop();
            initSimulator();
            logArea.setText("");
        });
        speedSlider.addChangeListener(e -> simTimer.setDelay(420 - speedSlider.getValue()));

        setSize(1280, 600);
        setLocationRelativeTo(null);
    }

    private JLabel makeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(186, 230, 253));
        l.setFont(new Font("Consolas", Font.BOLD, 12));
        return l;
    }

    private void initSimulator() {
        int pumps = (Integer) pumpsSpinner.getValue();
        int cap = (Integer) capacitySpinner.getValue();
        int maxTicks = (Integer) maxTicksSpinner.getValue();
        ServiceScenario scenario = (ServiceScenario) scenarioBox.getSelectedItem();
        reportShownForRun = false;
        simulator = new GasStationSimulator(pumps, cap, maxTicks, scenario, seed);
        stationPanel.setSimulator(simulator);
        updateStatsLabel();
    }

    private void advanceOneTick() {
        GasStationSimulator.StepSummary summary = simulator.step();
        logArea.append(summary.eventLog() + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
        stationPanel.repaint();
        updateStatsLabel();

        if (summary.finished()) {
            simTimer.stop();
            if (!reportShownForRun) {
                reportShownForRun = true;
                showReportDialog();
            }
        }
    }

    private void showReportDialog() {
        StringBuilder sb = new StringBuilder(simulator.buildReport());
        sb.append("\n--- Hourly Queue & Wait Profile ---\n");
        double[] hq = simulator.getHourlyQueueAverages();
        double[] hw = simulator.getHourlyWaitAverages();
        for (int h = 0; h < hq.length; h++) {
            sb.append(String.format("Hour %02d (%s): AvgQ=%.2f | AvgWait=%.2f min%n",
                    h + 1, GasStationSimulator.formatClock(h * 60), hq[h], hw[h]));
        }
        JTextArea reportArea = new JTextArea(sb.toString());
        reportArea.setEditable(false);
        reportArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(reportArea),
                "Simulation Final Results",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void runBatchDialog() {
        int pumps = (Integer) pumpsSpinner.getValue();
        int cap = (Integer) capacitySpinner.getValue();
        int maxTicks = (Integer) maxTicksSpinner.getValue();
        ServiceScenario scenario = (ServiceScenario) scenarioBox.getSelectedItem();

        BatchSummary b = GasStationSimulator.runBatch(25, pumps, cap, maxTicks, scenario, seed);
        String msg = String.format(
                "Batch Runs: %d | %s%n"
                        + "Mean Avg Wait: %.2f min | Mean Max Wait: %.2f min | Mean Std Wait: %.2f min%n"
                        + "Mean Queue: %.2f | Peak Queue: %d | Mean Remaining: %.2f%n"
                        + "Pump Utilizations (%%): %s%n"
                        + "Hourly Avg Queue: %s%n"
                        + "Hourly Avg Wait : %s",
                b.runs(),
                b.scenario().label,
                b.meanAvgWait(),
                b.meanMaxWait(),
                b.meanStdWait(),
                b.meanQueueLength(),
                b.peakQueueLength(),
                b.meanRemainingQueue(),
                Arrays.toString(b.meanPumpUtilizations()),
                Arrays.toString(b.hourlyQueueLengths()),
                Arrays.toString(b.hourlyWaitTimes())
        );
        JTextArea area = new JTextArea(msg);
        area.setEditable(false);
        area.setFont(new Font("Consolas", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Batch Stability Summary", JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateStatsLabel() {
        int pct = (int) ((simulator.getCurrentTick() * 100.0) / simulator.getMaxTicks());
        progressBar.setValue(pct);
        progressBar.setString(String.format("HORIZON: %d / %d MIN (%s) - %d%%",
                simulator.getCurrentTick(), simulator.getMaxTicks(),
                GasStationSimulator.formatClock(simulator.getCurrentTick()), pct));

        statsLabel.setText(String.format(
                "  Q:%d/%d | MaxQ:%d | Arr:%d | Drop:%d | Done:%d | AvgWait:%.2f | StdWait:%.2f | Util:%.1f%%",
                simulator.getQueueSize(),
                simulator.getMaxQueueCapacity(),
                simulator.getMaxQueueLength(),
                simulator.getTotalArrivals(),
                simulator.getTotalRejected(),
                simulator.getTotalCompleted(),
                simulator.getAverageWaitTicks(),
                simulator.getStdDevWaitTicks(),
                simulator.getAveragePumpUtilization()
        ));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StationFrame().setVisible(true));
    }
}