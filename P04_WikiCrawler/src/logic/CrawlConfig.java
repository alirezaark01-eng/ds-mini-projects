package logic;

public record CrawlConfig(
        String startTitle,
        int maxDepth,
        int maxNodes,
        int maxLinksPerPage,
        long delayMillis,
        String userAgent
) {
    public static final String LANGUAGE = "en";
    public static final String WATERLOO_TITLE = "Battle of Waterloo";

    public static CrawlConfig defaultEnglishWaterloo() {
        return new CrawlConfig(
                WATERLOO_TITLE,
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