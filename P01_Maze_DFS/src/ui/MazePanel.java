package ui;

import java.awt.Color;
import java.awt.Graphics;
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

        int[][] grid = solver.getGrid();
        MazeSolverDFS.CellState[][] states = solver.getStates();
        int rowCount = grid.length;
        int colCount = grid[0].length;
        int cellW = Math.max(4, getWidth() / colCount);
        int cellH = Math.max(4, getHeight() / rowCount);

        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < colCount; c++) {
                g.setColor(resolveCellColor(grid[r][c], states[r][c], r, c, rowCount, colCount));
                g.fillRect(c * cellW, r * cellH, cellW, cellH);
            }
        }
    }

    private Color resolveCellColor(
            int cellValue,
            MazeSolverDFS.CellState state,
            int r,
            int c,
            int rowCount,
            int colCount
    ) {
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
            case BACKTRACKED -> Color.LIGHT_GRAY;
            case VISITED -> Color.YELLOW;
            case UNVISITED -> Color.WHITE;
        };
    }
}
