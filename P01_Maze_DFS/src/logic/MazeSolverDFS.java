package logic;

import java.util.Arrays;

public class MazeSolverDFS {
    public enum CellState {
        UNVISITED,
        VISITED,
        BACKTRACKED,

        PATH
    }

    public record StepResult(int row, int col, CellState state, boolean finished, boolean foundPath) {}

    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private final int rows;
    private final int cols;
    private final int[][] grid;
    private final int startR;
    private final int startC;
    private final int goalR;
    private final int goalC;

    private final boolean[][] visited;
    private final int[][] parentR;
    private final int[][] parentC;
    private final CellState[][] states;
    private final IntStack stack;

    private boolean finished;
    private boolean foundPath;

    public MazeSolverDFS(int[][] grid, int startR, int startC, int goalR, int goalC) {
        this.rows = grid.length;
        this.cols = grid[0].length;
        this.grid = grid;
        this.startR = startR;
        this.startC = startC;
        this.goalR = goalR;
        this.goalC = goalC;

        this.visited = new boolean[rows][cols];
        this.parentR = new int[rows][cols];
        this.parentC = new int[rows][cols];
        this.states = new CellState[rows][cols];

        for (int r = 0; r < rows; r++) {
            Arrays.fill(parentR[r], -1);
            Arrays.fill(parentC[r], -1);
            Arrays.fill(states[r], CellState.UNVISITED);
        }

        this.stack = new IntStack(rows * cols * 2);
        if (isValidFreeCell(startR, startC)) {
            visited[startR][startC] = true;
            stack.push(encode(startR, startC));
        }
    }

    public StepResult step() {
        if (finished) {
            return new StepResult(-1, -1, CellState.PATH, true, foundPath);
        }
        if (stack.isEmpty()) {
            finished = true;
            foundPath = false;
            return new StepResult(-1, -1, CellState.BACKTRACKED, true, false);
        }

        int current = stack.pop();
        int r = current / cols;
        int c = current % cols;

        if (r == goalR && c == goalC) {
            reconstructPath(r, c);
            finished = true;
            foundPath = true;
            return new StepResult(r, c, CellState.PATH, true, true);
        }

        states[r][c] = CellState.VISITED;
        boolean pushedNeighbor = pushUnvisitedNeighbors(r, c);

        if (!pushedNeighbor && !(r == startR && c == startC)) {
            states[r][c] = CellState.BACKTRACKED;
        }
        return new StepResult(r, c, states[r][c], false, false);
    }

    private boolean pushUnvisitedNeighbors(int r, int c) {
        boolean pushedAny = false;
        for (int d = 0; d < 4; d++) {
            int nr = r + DR[d];
            int nc = c + DC[d];
            if (isValidFreeCell(nr, nc) && !visited[nr][nc]) {
                visited[nr][nc] = true;
                parentR[nr][nc] = r;
                parentC[nr][nc] = c;
                stack.push(encode(nr, nc));
                pushedAny = true;
            }
        }
        return pushedAny;
    }

    private void reconstructPath(int r, int c) {
        while (r != -1 && c != -1) {
            states[r][c] = CellState.PATH;
            int prevR = parentR[r][c];
            int prevC = parentC[r][c];
            r = prevR;
            c = prevC;
        }
    }

    private boolean isValidFreeCell(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols && grid[r][c] == MazeGenerator.FREE;
    }

    public int[][] getGrid() {
        return grid;
    }

    public CellState[][] getStates() {
        return states;
    }

    public int getStartR() {
        return startR;
    }

    public int getStartC() {
        return startC;
    }

    public int getGoalR() {
        return goalR;
    }

    public int getGoalC() {
        return goalC;
    }

    public boolean isFinished() {
        return finished;
    }

    public boolean isFoundPath() {
        return foundPath;
    }

    private int encode(int r, int c) {
        return r * cols + c;
    }
}