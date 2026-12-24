# P01 - Maze Solver (Iterative DFS)

Iterative Depth-First Search (DFS) maze solver in Java using Swing with a manual dynamic-array stack (`IntStack`), separated from the UI layer.

## Project Structure

```text
p01-maze-dfs/
├── src/
│   ├── logic/
│   │   ├── IntStack.java
│   │   ├── MazeGenerator.java
│   │   └── MazeSolverDFS.java
│   └── ui/
│       ├── MazeFrame.java
│       └── MazePanel.java
└── README.md
```

## Build and Run

### Windows (PowerShell)

```powershell
javac -encoding UTF-8 -d out src/logic/*.java src/ui/*.java
java -cp out ui.MazeFrame
```

### Linux / macOS

```bash
javac -encoding UTF-8 -d out src/logic/*.java src/ui/*.java
java -cp out ui.MazeFrame
```

## Visualization Legend

* **Dark Gray:** Wall (`WALL`)
* **Green:** Start cell
* **Red:** Goal cell
* **Yellow:** Visited / pushed frontier cell
* **Light Red (`BACKTRACKED`):** Dead end / explored branch with no further unvisited neighbors
* **Cyan:** Reconstructed solution path (`PATH`)
* **Magenta border:** Currently popped active cell during step execution

## Input File Format

* `#` or `1` represents a wall; other non-empty tokens represent free cells.
* Rows may be space-separated or compact character grids, and must have consistent width.