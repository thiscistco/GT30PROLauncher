package com.gt30pro.launcher;

import java.util.Locale;

/**
 * Pure query matching for the shared search box. Kept free of Android classes
 * so the rules are unit-testable from a plain JVM.
 */
final class SearchQuery {
    /** Trimmed Locale.ROOT lower-case form used for every comparison. */
    static String clean(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    /** Case-insensitive substring match; blank or null queries match nothing. */
    static boolean matches(String label, String query) {
        String needle=clean(query);
        if(needle.isEmpty() || label==null) return false;
        return label.toLowerCase(Locale.ROOT).contains(needle);
    }

    private SearchQuery() { }
}
