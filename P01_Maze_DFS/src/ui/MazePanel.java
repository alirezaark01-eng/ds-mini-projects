package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;
import logic.MazeGenerator;
import logic.MazeSolverDFS;

public class MazePanel extends JPanel {
    private MazeSolverDFS solver;

    public void setSolver(MazeSolverDFS solver) {
        this.solver = solver;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (solver == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g;
        int[][] grid = solver.getGrid();
        MazeSolverDFS.CellState[][] states = solver.getStates();
        int rowCount = grid.length;
        int colCount = grid[0].length;
        int cellW = Math.max(4, getWidth() / colCount);
        int cellH = Math.max(4, getHeight() / rowCount);

        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < colCount; c++) {
                g2.setColor(resolveCellColor(grid[r][c], states[r][c], r, c));
                g2.fillRect(c * cellW, r * cellH, cellW, cellH);

                g2.setColor(new Color(0, 0, 0, 30));
                g2.drawRect(c * cellW, r * cellH, cellW, cellH);
            }
        }

        if (solver.hasActiveCell() && !solver.isFinished()) {
            int ar = solver.getActiveR();
            int ac = solver.getActiveC();
            g2.setColor(Color.MAGENTA);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawRect(ac * cellW + 1, ar * cellH + 1, Math.max(1, cellW - 2), Math.max(1, cellH - 2));
        }
    }

    private Color resolveCellColor(int cellValue, MazeSolverDFS.CellState state, int r, int c) {
        if (cellValue == MazeGenerator.WALL) {
            return Color.DARK_GRAY;
        }
        if (r == solver.getStartR() && c == solver.getStartC()) {
            return Color.GREEN;
        }
        if (r == solver.getGoalR() && c == solver.getGoalC()) {
            return Color.RED;
        }
        return switch (state) {
            case PATH -> Color.CYAN;
            case BACKTRACKED -> new Color(235, 130, 130);
            case VISITED -> Color.YELLOW;
            case UNVISITED -> Color.WHITE;
        };
    }
}