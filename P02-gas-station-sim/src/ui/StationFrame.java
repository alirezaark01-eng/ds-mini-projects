package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import logic.GasStationSimulator;

public class StationFrame extends JFrame {
    private final StationPanel stationPanel = new StationPanel();
    private final JTextArea logArea = new JTextArea(14, 34);
    private final JLabel statsLabel = new JLabel();

    private final JSpinner pumpsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 8, 1));
    private final JSpinner capacitySpinner = new JSpinner(new SpinnerNumberModel(12, 1, 100, 1));
    private final JSlider speedSlider = new JSlider(20, 400, 140);

    private final Timer timer;
    private GasStationSimulator simulator;
    private long seed = 42L;

    public StationFrame() {
        super("P02 - Gas Station Simulation (FIFO Queue)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        initSimulator();

        JButton startStopBtn = new JButton("Start / Pause");
        JButton stepBtn = new JButton("Step");
        JButton resetBtn = new JButton("Reset");

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        topBar.add(startStopBtn);
        topBar.add(stepBtn);
        topBar.add(resetBtn);
        topBar.add(new JLabel("Pumps:"));
        topBar.add(pumpsSpinner);
        topBar.add(new JLabel("Queue Cap:"));
        topBar.add(capacitySpinner);
        topBar.add(new JLabel("Speed:"));
        topBar.add(speedSlider);

        logArea.setEditable(false);
        JScrollPane logScroll = new JScrollPane(logArea);

        add(topBar, BorderLayout.NORTH);
        add(stationPanel, BorderLayout.CENTER);
        add(logScroll, BorderLayout.EAST);
        add(statsLabel, BorderLayout.SOUTH);

        timer = new Timer(140, e -> advanceOneTick());

        startStopBtn.addActionListener(e -> {
            if (timer.isRunning()) {
                timer.stop();
            } else {
                timer.start();
            }
        });
        stepBtn.addActionListener(e -> {
            timer.stop();
            advanceOneTick();
        });
        resetBtn.addActionListener(e -> {
            timer.stop();
            seed++;
            initSimulator();
            logArea.setText("");
        });
        speedSlider.addChangeListener(e -> timer.setDelay(420 - speedSlider.getValue()));

        setSize(980, 520);
        setLocationRelativeTo(null);
    }

    private void initSimulator() {
        int pumps = (Integer) pumpsSpinner.getValue();
        int cap = (Integer) capacitySpinner.getValue();
        simulator = new GasStationSimulator(pumps, cap, 0.55, 2, 6, seed);
        stationPanel.setSimulator(simulator);
        updateStatsLabel();
    }

    private void advanceOneTick() {
        GasStationSimulator.StepSummary summary = simulator.step();
        logArea.append(summary.eventLog() + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
        stationPanel.repaint();
        updateStatsLabel();
    }

    private void updateStatsLabel() {
        statsLabel.setText(String.format(
                "Tick: %d | Queue: %d | MaxQ: %d | Arrived: %d | Rejected: %d | Done: %d | AvgWait: %.2f | MaxWait: %d | Util: %.1f%%",
                simulator.getCurrentTick(),
                simulator.getQueueSize(),
                simulator.getMaxQueueLength(),
                simulator.getTotalArrivals(),
                simulator.getTotalRejected(),
                simulator.getTotalCompleted(),
                simulator.getAverageWaitTicks(),
                simulator.getMaxWaitTicks(),
                simulator.getAveragePumpUtilization()
        ));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StationFrame().setVisible(true));
    }
}