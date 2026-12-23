package logic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class MazeGenerator {
    public static final int WALL = 1;
    public static final int FREE = 0;

    private static final int[] DR = {-2, 2, 0, 0};
    private static final int[] DC = {0, 0, -2, 2};

    public int[][] generateRandom(int rows, int cols, long seed) {
        int oddRows = rows % 2 == 0 ? rows + 1 : rows;
        int oddCols = cols % 2 == 0 ? cols + 1 : cols;
        int[][] grid = new int[oddRows][oddCols];
        for (int[] row : grid) {
            Arrays.fill(row, WALL);
        }

        Random rng = new Random(seed);
        IntStack stack = new IntStack(oddRows * oddCols);
        grid[1][1] = FREE;
        stack.push(encode(1, 1, oddCols));

        while (!stack.isEmpty()) {
            int current = stack.peek();
            int cr = current / oddCols;
            int cc = current % oddCols;
            List<Integer> candidates = collectUnvisitedNeighbors(grid, cr, cc, oddRows, oddCols);

            if (candidates.isEmpty()) {
                stack.pop();
            } else {
                int dir = candidates.get(rng.nextInt(candidates.size()));
                int nr = cr + DR[dir];
                int nc = cc + DC[dir];
                grid[cr + DR[dir] / 2][cc + DC[dir] / 2] = FREE;
                grid[nr][nc] = FREE;
                stack.push(encode(nr, nc, oddCols));
            }
        }

        grid[oddRows - 2][oddCols - 2] = FREE;
        return grid;
    }

    public int[][] loadFromFile(Path filePath) throws IOException {
        List<String> lines = Files.readAllLines(filePath);
        List<int[]> parsedRows = new ArrayList<>();

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] tokens = line.contains(" ") ? line.split("\\s+") : line.split("");
            int[] row = new int[tokens.length];
            for (int i = 0; i < tokens.length; i++) {
                if ("#".equals(tokens[i]) || "1".equals(tokens[i])) {
                    row[i] = WALL;
                } else {
                    row[i] = FREE;
                }
            }
            parsedRows.add(row);
        }

        if (parsedRows.isEmpty()) {
            throw new IllegalArgumentException("Maze file is empty");
        }

        int cols = parsedRows.get(0).length;
        int[][] grid = new int[parsedRows.size()][cols];
        for (int r = 0; r < parsedRows.size(); r++) {
            if (parsedRows.get(r).length != cols) {
                throw new IllegalArgumentException("Inconsistent row width in maze file");
            }
            grid[r] = parsedRows.get(r);
        }
        return grid;
    }

    private List<Integer> collectUnvisitedNeighbors(int[][] grid, int r, int c, int rows, int cols) {
        List<Integer> dirs = new ArrayList<>(4);
        for (int d = 0; d < 4; d++) {
            int nr = r + DR[d];
            int nc = c + DC[d];
            if (nr > 0 && nr < rows - 1 && nc > 0 && nc < cols - 1 && grid[nr][nc] == WALL) {
                dirs.add(d);
            }
        }
        return dirs;
    }

    private static int encode(int r, int c, int cols) {
        return r * cols + c;
    }
}