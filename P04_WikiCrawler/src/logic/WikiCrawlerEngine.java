package logic;

import ds.ManualQueue;
import ds.ManualStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class WikiCrawlerEngine {
    private record CrawlItem(String title, int depth) {}

    private final WikiClient client = new WikiClient();

    public record CrawlBatch(CrawlResult dfs, CrawlResult bfs) {}

    public CrawlBatch crawl(CrawlConfig config, Consumer<String> onLog) throws IOException, InterruptedException {
        CrawlResult dfsResult = null;
        CrawlResult bfsResult = null;

        if (config.mode().runsDfs()) {
            dfsResult = crawlDfs(config, onLog);
        }
        if (config.mode().runsBfs()) {
            if (dfsResult != null && onLog != null) {
                onLog.accept("--- Switching to BFS ---");
            }
            bfsResult = crawlBfs(config, onLog);
        }
        return new CrawlBatch(dfsResult, bfsResult);
    }

    public CrawlResult crawlDfs(CrawlConfig config, Consumer<String> onLog) throws IOException, InterruptedException {
        long startTime = System.currentTimeMillis();
        ManualStack<CrawlItem> stack = new ManualStack<>();
        Set<String> visited = new HashSet<>();
        List<String> order = new ArrayList<>();
        Map<String, Integer> depthMap = new LinkedHashMap<>();
        Map<String, Set<String>> adj = new LinkedHashMap<>();
        int edges = 0;
        int maxDepthReached = 0;

        String root = LinkFilter.normalizeTitle(config.startTitle());
        stack.push(new CrawlItem(root, 0));

        while (!stack.isEmpty() && order.size() < config.maxNodes()) {
            CrawlItem current = stack.pop();
            if (visited.contains(current.title()) || current.depth() > config.maxDepth()) {
                continue;
            }
            visited.add(current.title());
            order.add(current.title());
            depthMap.put(current.title(), current.depth());
            maxDepthReached = Math.max(maxDepthReached, current.depth());
            adj.putIfAbsent(current.title(), new LinkedHashSet<>());

            if (onLog != null) {
                onLog.accept(String.format("[DFS d=%d] %s (%d/%d)", current.depth(), current.title(), order.size(), config.maxNodes()));
            }

            if (current.depth() == config.maxDepth()) {
                continue;
            }

            List<String> links = client.fetchOutgoingLinks(current.title(), config.maxLinksPerPage(), config.userAgent());
            for (int i = links.size() - 1; i >= 0; i--) {
                String target = links.get(i);
                if (adj.get(current.title()).add(target)) {
                    edges++;
                }
                if (!visited.contains(target) && order.size() + stack.size() < config.maxNodes() * 3) {
                    stack.push(new CrawlItem(target, current.depth() + 1));
                }
            }
            sleepPolite(config.delayMillis());
        }

        return new CrawlResult("DFS", root, config.startUrl(), order, depthMap, adj, edges, maxDepthReached,
                System.currentTimeMillis() - startTime);
    }

    public CrawlResult crawlBfs(CrawlConfig config, Consumer<String> onLog) throws IOException, InterruptedException {
        long startTime = System.currentTimeMillis();
        ManualQueue<CrawlItem> queue = new ManualQueue<>();
        Set<String> visited = new HashSet<>();
        List<String> order = new ArrayList<>();
        Map<String, Integer> depthMap = new LinkedHashMap<>();
        Map<String, Set<String>> adj = new LinkedHashMap<>();
        int edges = 0;
        int maxDepthReached = 0;

        String root = LinkFilter.normalizeTitle(config.startTitle());
        visited.add(root);
        queue.enqueue(new CrawlItem(root, 0));

        while (!queue.isEmpty() && order.size() < config.maxNodes()) {
            CrawlItem current = queue.dequeue();
            if (current.depth() > config.maxDepth()) {
                continue;
            }
            order.add(current.title());
            depthMap.put(current.title(), current.depth());
            maxDepthReached = Math.max(maxDepthReached, current.depth());
            adj.putIfAbsent(current.title(), new LinkedHashSet<>());

            if (onLog != null) {
                onLog.accept(String.format("[BFS d=%d] %s (%d/%d)", current.depth(), current.title(), order.size(), config.maxNodes()));
            }

            if (current.depth() == config.maxDepth()) {
                continue;
            }

            List<String> links = client.fetchOutgoingLinks(current.title(), config.maxLinksPerPage(), config.userAgent());
            for (String target : links) {
                if (adj.get(current.title()).add(target)) {
                    edges++;
                }
                if (!visited.contains(target) && visited.size() < config.maxNodes() * 2) {
                    visited.add(target);
                    queue.enqueue(new CrawlItem(target, current.depth() + 1));
                }
            }
            sleepPolite(config.delayMillis());
        }

        return new CrawlResult("BFS", root, config.startUrl(), order, depthMap, adj, edges, maxDepthReached,
                System.currentTimeMillis() - startTime);
    }

    private void sleepPolite(long millis) throws InterruptedException {
        if (millis > 0) {
            Thread.sleep(millis);
        }
    }
}