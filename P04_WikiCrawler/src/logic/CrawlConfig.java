package logic;

public record CrawlConfig(
        String startTitle,
        CrawlMode mode,
        int maxDepth,
        int maxNodes,
        int maxLinksPerPage,
        long delayMillis,
        String userAgent
) {
    public static final String LANGUAGE = "en";
    public static final String WATERLOO_TITLE = "Battle of Waterloo";

    public enum CrawlMode {
        DFS("DFS only"),
        BFS("BFS only"),
        BOTH("DFS + BFS Compare");

        private final String label;

        CrawlMode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public boolean runsDfs() {
            return this == DFS || this == BOTH;
        }

        public boolean runsBfs() {
            return this == BFS || this == BOTH;
        }
    }

    public static CrawlConfig defaultEnglishWaterloo() {
        return new CrawlConfig(
                WATERLOO_TITLE,
                CrawlMode.BOTH,
                2,
                80,
                25,
                200L,
                "DSA_MiniProject04_WikiCrawler/1.0 (student-project@example.edu)"
        );
    }

    public String startUrl() {
        String encoded = startTitle.trim().replace(' ', '_');
        return "https://" + LANGUAGE + ".wikipedia.org/wiki/" + encoded;
    }
}