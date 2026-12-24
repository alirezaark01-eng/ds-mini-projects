package logic;

import java.util.Arrays;

public class MazeSolverDFS {
    public enum CellState {
        UNVISITED,
        VISITED,
        BACKTRACKED,
        PATH
    }

    public enum ActionType {
        INIT,
        POP,
        PUSH,
        DEAD_END,
        FOUND_GOAL,
        NO_PATH
    }

    public record StepResult(
            int row,
            int col,
            ActionType action,
            String message,
            boolean finished,
            boolean foundPath
    ) {}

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

    private int activeR;
    private int activeC;
    private boolean hasActiveCell;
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
        this.activeR = startR;
        this.activeC = startC;

        if (isValidFreeCell(startR, startC)) {
            visited[startR][startC] = true;
            states[startR][startC] = CellState.VISITED;
            stack.push(encode(startR, startC));
            this.hasActiveCell = true;
        }
    }

    public StepResult step() {
        if (finished) {
            return new StepResult(
                    activeR,
                    activeC,
                    foundPath ? ActionType.FOUND_GOAL : ActionType.NO_PATH,
                    foundPath ? "Goal already reached" : "No path exists",
                    true,
                    foundPath
            );
        }

        if (stack.isEmpty()) {
            finished = true;
            foundPath = false;
            hasActiveCell = false;
            return new StepResult(-1, -1, ActionType.NO_PATH, "Stack empty: no path found", true, false);
        }

        // Classic iterative DFS: pop one cell, check goal, push all unvisited neighbors.
        int encoded = stack.pop();
        int r = encoded / cols;
        int c = encoded % cols;
        activeR = r;
        activeC = c;
        hasActiveCell = true;

        if (r == goalR && c == goalC) {
            reconstructPath(r, c);
            finished = true;
            foundPath = true;
            return new StepResult(r, c, ActionType.FOUND_GOAL, "POP (" + r + "," + c + ") -> GOAL REACHED", true, true);
        }

        states[r][c] = CellState.VISITED;
        int pushedCount = 0;
        StringBuilder pushedCoords = new StringBuilder();

        for (int d = 0; d < 4; d++) {
            int nr = r + DR[d];
            int nc = c + DC[d];
            if (isValidFreeCell(nr, nc) && !visited[nr][nc]) {
                visited[nr][nc] = true;
                parentR[nr][nc] = r;
                parentC[nr][nc] = c;
                states[nr][nc] = CellState.VISITED;
                stack.push(encode(nr, nc));
                pushedCount++;
                if (pushedCoords.length() > 0) {
                    pushedCoords.append(", ");
                }
                pushedCoords.append("(").append(nr).append(",").append(nc).append(")");
            }
        }

        if (pushedCount > 0) {
            return new StepResult(
                    r,
                    c,
                    ActionType.PUSH,
                    "POP (" + r + "," + c + ") -> PUSH " + pushedCoords,
                    false,
                    false
            );
        }

        if (!(r == startR && c == startC)) {
            states[r][c] = CellState.BACKTRACKED;
        }
        return new StepResult(
                r,
                c,
                ActionType.DEAD_END,
                "POP (" + r + "," + c + ") -> DEAD END / BACKTRACK",
                false,
                false
        );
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

    public int getActiveR() {
        return activeR;
    }

    public int getActiveC() {
        return activeC;
    }

    public boolean hasActiveCell() {
        return hasActiveCell;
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