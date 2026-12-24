package ui;

import java.awt.BorderLayout;
import java.io.IOException;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import logic.MazeGenerator;
import logic.MazeSolverDFS;

public class MazeFrame extends JFrame {
    private static final int DEFAULT_ROWS = 21;
    private static final int DEFAULT_COLS = 21;

    private final MazeGenerator generator = new MazeGenerator();
    private final MazePanel mazePanel = new MazePanel();
    private final JLabel statusLabel = new JLabel("Ready");
    private final Timer timer;

    private MazeSolverDFS solver;

    public MazeFrame() {
        super("P01 - Maze DFS");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JButton startStopBtn = new JButton("Start/Stop");
        JButton stepBtn = new JButton("Step");
        JButton randomBtn = new JButton("Random Maze");
        JButton loadBtn = new JButton("Load File");
        JSlider speedSlider = new JSlider(10, 250, 50);

        timer = new Timer(50, e -> advanceOneStep());

        startStopBtn.addActionListener(e -> toggleTimer());
        stepBtn.addActionListener(e -> {
            timer.stop();
            advanceOneStep();
        });
        randomBtn.addActionListener(e -> loadRandomMaze());
        loadBtn.addActionListener(e -> loadMazeFromChooser());
        speedSlider.addChangeListener(e -> timer.setDelay(260 - speedSlider.getValue()));

        JPanel controls = new JPanel();
        controls.add(startStopBtn);
        controls.add(stepBtn);
        controls.add(randomBtn);
        controls.add(loadBtn);
        controls.add(new JLabel("Speed:"));
        controls.add(speedSlider);
        controls.add(statusLabel);

        add(mazePanel, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);

        setSize(760, 820);
        setLocationRelativeTo(null);
        loadRandomMaze();
    }

    private void toggleTimer() {
        if (timer.isRunning()) {
            timer.stop();
            statusLabel.setText("Paused");
        } else {
            timer.start();
            statusLabel.setText("Running");
        }
    }

    private void advanceOneStep() {
        if (solver == null) {
            return;
        }
        MazeSolverDFS.StepResult result = solver.step();
        mazePanel.repaint();
        if (result.finished()) {
            timer.stop();
            statusLabel.setText(result.foundPath() ? "Path found" : "No path found");
        }
    }

    private void loadRandomMaze() {
        timer.stop();
        int[][] grid = generator.generateRandom(DEFAULT_ROWS, DEFAULT_COLS, System.nanoTime());
        initSolver(grid);
        statusLabel.setText("Random maze loaded");
    }

    private void loadMazeFromChooser() {
        timer.stop();
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            int[][] grid = generator.loadFromFile(chooser.getSelectedFile().toPath());
            initSolver(grid);
            statusLabel.setText("Maze loaded from file");
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void initSolver(int[][] grid) {
        int goalR = grid.length - 2;
        int goalC = grid[0].length - 2;
        this.solver = new MazeSolverDFS(grid, 1, 1, goalR, goalC);
        mazePanel.setSolver(this.solver);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MazeFrame().setVisible(true));
    }
}