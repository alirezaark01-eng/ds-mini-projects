# P04_WikiCrawler — English Wikipedia Crawler (Battle of Waterloo)

An interactive Java Swing desktop application and graph-crawling engine that explores the article link graph of **English Wikipedia (`en.wikipedia.org`)** starting from **`Battle of Waterloo`**. It implements **Depth-First Search (DFS)** with a manual linked stack (`ManualStack<T>`) and **Breadth-First Search (BFS)** with a manual linked queue (`ManualQueue<T>`), supports selective execution (`DFS`, `BFS`, or `Both`), renders an interactive dark-mode graph canvas, computes comparison metrics, and exports structured JSON graphs and summary reports.

---

## 1. Theoretical Background & Algorithms

A directed unweighted graph $G = (V, E)$ models Wikipedia articles as vertices $V$ and valid internal article hyperlinks as directed edges $(u, v) \in E$. Starting at the root node $s = \text{Battle of Waterloo}$ (depth $0$), the crawler explores reachable articles up to `maxDepth` and `maxNodes`.

### 1.1 Depth-First Search (DFS) — Manual Stack (LIFO)

- **Data Structure:** `ManualStack<CrawlItem>` (Last-In, First-Out).
- **Behavior:** Pops the most recently pushed article and immediately plunges down its outgoing link chain until hitting `maxDepth` or a dead end before backtracking.
- **Link Ordering:** Outgoing links are pushed in reverse order (`links.size() - 1` down to `0`) so that popping preserves natural left-to-right article order.
- **Strengths & Trade-offs:** Reveals deep thematic chains early; however, under a tight `maxNodes` budget, it can over-invest in one branch and miss broad neighborhood hubs.

### 1.2 Breadth-First Search (BFS) — Manual Queue (FIFO)

- **Data Structure:** `ManualQueue<CrawlItem>` (First-In, First-Out).
- **Behavior:** Expands all articles at depth $d$ before enqueueing any article at depth $d + 1$, guaranteeing the **shortest link-distance (hop count)** from `Battle of Waterloo` to every discovered node within the crawl budget.
- **Strengths & Trade-offs:** Ideal for structural neighborhood mapping and hub discovery; consumes more memory on high-degree frontier layers.

### 1.3 Complexity Analysis

Let $V'$ be discovered nodes and $E'$ be recorded edges within `maxNodes`, `maxDepth`, and `maxLinksPerPage`:

- **Time Complexity:** $O(V' + E')$ for traversal bookkeeping, plus network I/O latency bounded by `delayMillis` per fetched article.
- **Space Complexity:** $O(V')$ for `visited`, `adjacency`, `depthMap`, and the manual stack/queue frontier.

---

## 2. Project Architecture & Class Breakdown

The codebase separates custom data structures, crawling/export logic, and Swing presentation into three packages:

| Package | Class / Record | Responsibility |
| :--- | :--- | :--- |
| `ds` | `ManualStack<T>` | Generic singly-linked LIFO stack (`push`, `pop`, `peek`, `isEmpty`, `size`); throws `EmptyStackException` on invalid access. |
| `ds` | `ManualQueue<T>` | Generic singly-linked FIFO queue with `head` and `tail` pointers (`enqueue`, `dequeue`, `isEmpty`, `size`). |
| `logic` | `CrawlConfig` | Immutable record locking `LANGUAGE = "en"` and `WATERLOO_TITLE = "Battle of Waterloo"`, holding `CrawlMode` (`DFS`, `BFS`, `BOTH`), `maxDepth`, `maxNodes`, `maxLinksPerPage`, `delayMillis`, and `userAgent`. |
| `logic` | `CrawlResult` | Immutable snapshot storing `algorithm`, `startTitle`, `startUrl`, `discoveryOrder`, `depthByNode`, `adjacency`, `edgeCount`, `maxDepthReached`, `elapsedMillis`, and `topHubNode()`. |
| `logic` | `LinkFilter` | Normalizes underscores/whitespace, rejects anchor links (`#`), and filters non-article namespaces (`Category:`, `File:`, `Help:`, `Special:`, `Wikipedia:`, `Portal:`, `Talk:`, `Template:`, `Draft:`, `Module:`, `MediaWiki:`, `TimedText:`). |
| `logic` | `WikiClient` | Queries `https://en.wikipedia.org/w/api.php` (`action=query&format=json&prop=links&plnamespace=0&pllimit=max`) via `java.net.http.HttpClient`, attaches a custom `User-Agent`, unescapes JSON strings, and deduplicates outgoing links. |
| `logic` | `WikiCrawlerEngine` | Orchestrates `crawl(CrawlConfig, Consumer<String>)`, `crawlDfs`, and `crawlBfs` without artificial `visited` or stack-size caps that would block deeper hops; returns `CrawlBatch(dfs, bfs)`. |
| `logic` | `GraphExporter` | Writes UTF-8 JSON graph files (`outputs/dfs_graph.json`, `outputs/bfs_graph.json`) and formatted comparison/summary text (`outputs/comparison_summary.txt`) with null-safe single-mode handling. |
| `ui` | `CrawlerFrame` | Dark-mode Swing dashboard with `DFS` / `BFS` / `Both` selectors, `SwingWorker` background execution, tabbed `Interactive Graph` / `Comparison Table` / `Live Crawl Log` views, pan/zoom canvas (`GraphCanvasPanel`), and conditional `Show DFS/BFS Graph` toggle when `Both` results exist. |

---

## 3. Data Filtering, API Politeness & Safety Controls

- **Namespace & Self-Loop Filtering:** Only main-namespace (`plnamespace=0`) articles passing `LinkFilter.isValidArticleTitle` and differing from the current article are kept.
- **Cycle Prevention:** Both crawlers track visited titles so previously explored articles are not re-expanded as new discovery steps.
- **Polite Rate Limiting:** `sleepPolite(delayMillis)` pauses between API calls (default `180L` ms in UI runs, `200L` ms in `defaultEnglishWaterloo()`).
- **Custom `User-Agent`:** Every MediaWiki API request includes an explicit identification header as expected by Wikimedia API etiquette.
- **UI Responsiveness:** Network crawling runs off the Event Dispatch Thread inside `SwingWorker`, streaming progress lines to the `Live Crawl Log` tab.

---

## 4. Directory Structure

```text
P04_WikiCrawler_DFS_BFS/
├── README.md
├── report.pdf
├── outputs/
│   ├── dfs_graph.json
│   ├── bfs_graph.json
│   └── comparison_summary.txt
└── src/
    ├── ds/
    │   ├── ManualStack.java
    │   └── ManualQueue.java
    ├── logic/
    │   ├── CrawlConfig.java
    │   ├── CrawlResult.java
    │   ├── LinkFilter.java
    │   ├── WikiClient.java
    │   ├── GraphExporter.java
    │   └── WikiCrawlerEngine.java
    └── ui/
        └── CrawlerFrame.java
```

---

## 5. Compilation & Execution Guide

Run all commands from the project root (`P04_WikiCrawler_DFS_BFS` or `P04_WikiCrawler`).

### Linux / macOS / Git Bash

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out ui.CrawlerFrame
```

### Windows PowerShell (5.1+ — BOM-free UTF-8 response file)

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = [string[]](Get-ChildItem -Recurse -Filter *.java src).FullName
[System.IO.File]::WriteAllLines("$PWD\sources.txt", $files, (New-Object System.Text.UTF8Encoding($false)))
javac -encoding UTF-8 -d out "@sources.txt"
java -cp out ui.CrawlerFrame
```


---

## 6. Interactive Dashboard & Controls

- **Top Toolbar:** Displays the locked target (`Battle of Waterloo (EN)`), algorithm radio buttons (`DFS`, `BFS`, `Both`), numeric inputs (`Depth`, `Nodes`, `Links`), `Run Crawl`, `Reset View`, and `Export JSON & Report`.
- **Interactive Graph Tab:**
    - Depth-column layout with the root article highlighted in green, `BFS` nodes in blue (`#38BDF8`), and `DFS` nodes in amber (`#FBBF24`).
    - **Drag** to pan, **Mouse Wheel** to zoom (`0.35x`–`2.8x`), and **Hover** over a node to inspect its title and hop depth.
    - The graph toggle button (`Show DFS Graph` / `Show BFS Graph`) appears only after a `Both` crawl so single-algorithm runs stay uncluttered.
- **Comparison Table Tab:** Side-by-side metrics for `Nodes Discovered`, `Edges Built`, `Max Depth Reached`, `Top Hub (Degree)`, and `Elapsed (ms)` (showing `-` for algorithms not run in single-mode).
- **Live Crawl Log Tab:** Real-time `[DFS d=...]` / `[BFS d=...]` trace lines followed by the exported summary text.

---

## 7. Exported Artifacts & Output Formats

Clicking **Export JSON & Report** writes available artifacts under `outputs/`:

- `outputs/dfs_graph.json` (when DFS was executed)
- `outputs/bfs_graph.json` (when BFS was executed)
- `outputs/comparison_summary.txt` (comparison table for `Both`, or single-algorithm summary for `DFS` / `BFS`)

JSON schema example:

```json
{
  "algorithm": "BFS",
  "startTitle": "Battle of Waterloo",
  "startUrl": "[https://en.wikipedia.org/wiki/Battle_of_Waterloo](https://en.wikipedia.org/wiki/Battle_of_Waterloo)",
  "nodeCount": 150,
  "edgeCount": 420,
  "maxDepthReached": 3,
  "elapsedMillis": 18450,
  "nodes": [
    {"id": "Battle of Waterloo", "depth": 0}
  ],
  "edges": [
    {"source": "Battle of Waterloo", "target": "Napoleon"}
  ]
}
```
