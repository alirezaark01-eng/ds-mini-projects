package logic;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GraphExporter {
    public static void exportJson(File file, CrawlResult result) throws IOException {
        if (result == null) {
            return;
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            w.write("{\n");
            w.write("  \"algorithm\": \"" + escape(result.algorithm()) + "\",\n");
            w.write("  \"startTitle\": \"" + escape(result.startTitle()) + "\",\n");
            w.write("  \"startUrl\": \"" + escape(result.startUrl()) + "\",\n");
            w.write("  \"nodeCount\": " + result.discoveryOrder().size() + ",\n");
            w.write("  \"edgeCount\": " + result.edgeCount() + ",\n");
            w.write("  \"maxDepthReached\": " + result.maxDepthReached() + ",\n");
            w.write("  \"elapsedMillis\": " + result.elapsedMillis() + ",\n");

            w.write("  \"nodes\": [\n");
            List<String> nodes = result.discoveryOrder();
            for (int i = 0; i < nodes.size(); i++) {
                String n = nodes.get(i);
                int d = result.depthByNode().getOrDefault(n, 0);
                w.write("    {\"id\": \"" + escape(n) + "\", \"depth\": " + d + "}");
                w.write(i + 1 < nodes.size() ? ",\n" : "\n");
            }
            w.write("  ],\n");

            w.write("  \"edges\": [\n");
            boolean firstEdge = true;
            for (Map.Entry<String, Set<String>> entry : result.adjacency().entrySet()) {
                String src = entry.getKey();
                for (String dst : entry.getValue()) {
                    if (!firstEdge) {
                        w.write(",\n");
                    }
                    firstEdge = false;
                    w.write("    {\"source\": \"" + escape(src) + "\", \"target\": \"" + escape(dst) + "\"}");
                }
            }
            w.write("\n  ]\n");
            w.write("}\n");
        }
    }

    public static String buildSingleSummary(CrawlResult r) {
        return """
                === %s Crawl Summary ===
                Start: %s (%s)
                Nodes Discovered : %d
                Edges Built      : %d
                Max Depth        : %d
                Top Hub (Degree) : %s
                Elapsed (ms)     : %d

                First 12 Nodes: %s
                """.formatted(
                r.algorithm(),
                r.startTitle(),
                r.startUrl(),
                r.discoveryOrder().size(),
                r.edgeCount(),
                r.maxDepthReached(),
                r.topHubNode(),
                r.elapsedMillis(),
                r.discoveryOrder().subList(0, Math.min(12, r.discoveryOrder().size()))
        );
    }

    public static String buildComparisonText(CrawlResult dfs, CrawlResult bfs) {
        if (dfs != null && bfs == null) {
            return buildSingleSummary(dfs);
        }
        if (bfs != null && dfs == null) {
            return buildSingleSummary(bfs);
        }
        if (dfs == null) {
            return "No crawl data available.";
        }
        return """
                === DFS vs BFS Comparison ===
                Start: %s (%s)

                Metric              | DFS (ManualStack) | BFS (ManualQueue)
                --------------------+-------------------+------------------
                Nodes Discovered    | %-17d | %-17d
                Edges Built         | %-17d | %-17d
                Max Depth Reached   | %-17d | %-17d
                Top Hub (Degree)    | %-17s | %-17s
                Elapsed (ms)        | %-17d | %-17d

                First 10 DFS Nodes: %s
                First 10 BFS Nodes: %s
                """.formatted(
                dfs.startTitle(),
                dfs.startUrl(),
                dfs.discoveryOrder().size(), bfs.discoveryOrder().size(),
                dfs.edgeCount(), bfs.edgeCount(),
                dfs.maxDepthReached(), bfs.maxDepthReached(),
                dfs.topHubNode(), bfs.topHubNode(),
                dfs.elapsedMillis(), bfs.elapsedMillis(),
                dfs.discoveryOrder().subList(0, Math.min(10, dfs.discoveryOrder().size())),
                bfs.discoveryOrder().subList(0, Math.min(10, bfs.discoveryOrder().size()))
        );
    }

    public static void exportComparison(File file, CrawlResult dfs, CrawlResult bfs) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            w.write(buildComparisonText(dfs, bfs));
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}