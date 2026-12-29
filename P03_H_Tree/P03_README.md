# P03: H-Tree Fractal Visualizer (Recursion & Swing)

An interactive Java (Swing) fractal visualizer for the **H-Tree** mini-project, separating recursive geometry generation from rendering, animation, telemetry, and image/vector export.

## Project Structure

```text
P03_H_Tree/
├── README.md
├── report.pdf
├── outputs/
└── src/
    ├── logic/
    │   ├── ScaleMode.java
    │   ├── Segment.java
    │   ├── HTreeGenerator.java
    │   └── SvgExporter.java
    └── ui/
        ├── HTreePanel.java
        └── HTreeFrame.java
```

## Core Features & Recent Changes

- **User-Driven Startup:** No default H-Tree is rendered on launch; enter a depth (`1–8`), choose the scaling mode, and click **Draw** or **Animate**.
- **Normal Scaling Mode (`ScaleMode.HALF`):** Uses `size / 2.0` recursion (`SQRT_2` removed) with `Segment` geometry aligned to clean non-overlapping corner placement.
- **Recursive Engine (`HTreeGenerator`):** Base case `depth == 0`, total H-shape count $\frac{4^n - 1}{3}$, time complexity $O(4^n)$, and call-stack space complexity $O(n)$.
- **Depth Styling & Export (`SvgExporter` & `HTreePanel`):** Depth-based color gradients, stroke weights, step-by-step/animated playback with null-safe `animationTimer` handling, live status telemetry, and **Export PNG** / **Export SVG**.
- **Responsive Dark Toolbar (`HTreeFrame`):** Two-row styled control bar with horizontal scroll fallback so **Export PNG** and **Export SVG** remain accessible in compact/minimized windows.

## Build & Run

From the `P03_H_Tree` project root containing `src/`:

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out ui.HTreeFrame
```

On Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName } > sources.txt
javac -encoding UTF-8 -d out "@sources.txt"
java -cp out ui.HTreeFrame
```