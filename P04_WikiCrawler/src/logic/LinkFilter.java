package logic;

import java.util.Set;

public class LinkFilter {
    private static final Set<String> DISALLOWED_PREFIXES = Set.of(
            "category:", "file:", "image:", "help:", "special:",
            "wikipedia:", "portal:", "talk:", "template:", "draft:",
            "module:", "mediawiki:", "timedtext:"
    );

    public static boolean isValidArticleTitle(String title) {
        if (title == null || title.isBlank()) {
            return false;
        }
        String normalized = title.replace('_', ' ').trim();
        if (normalized.contains("#")) {
            return false;
        }
        String lower = normalized.toLowerCase();
        for (String prefix : DISALLOWED_PREFIXES) {
            if (lower.startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    public static String normalizeTitle(String title) {
        return title.replace('_', ' ').trim();
    }
}