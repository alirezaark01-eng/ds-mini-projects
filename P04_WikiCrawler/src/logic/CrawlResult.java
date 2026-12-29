package logic;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record CrawlResult(
        String algorithm,
        String startTitle,
        String startUrl,
        List<String> discoveryOrder,
        Map<String, Integer> depthByNode,
        Map<String, Set<String>> adjacency,
        int edgeCount,
        int maxDepthReached,
        long elapsedMillis
) {
    public String topHubNode() {
        String best = startTitle;
        int bestDegree = -1;
        for (Map.Entry<String, Set<String>> entry : adjacency.entrySet()) {
            int deg = entry.getValue().size();
            if (deg > bestDegree) {
                bestDegree = deg;
                best = entry.getKey();
            }
        }
        return best + " (" + Math.max(0, bestDegree) + ")";
    }
}
