package com.gt30pro.launcher;

public final class SearchQueryTest {
    public static void main(String[] args) {
        check("kAlK", "kalkulator", true);
        check("jam", "Jam Dunia", true);
        check("  jam  ", "Jam Dunia", true);
        check("", "Jam Dunia", false);
        check("   ", "Jam Dunia", false);
        check(null, "Jam Dunia", false);
        check("jam", null, false);
        check("XYZ", "Jam Dunia", false);
        check("jadwal", "jadwal mengajar", true);
        System.out.println("SearchQueryTest: clean/match OK");
    }
    private static void check(String query, String label, boolean expected) {
        boolean actual = SearchQuery.matches(label, query);
        if (actual != expected) throw new AssertionError("matches(\"" + label + "\",\"" + query + "\") == " + actual + " expected " + expected);
        if (query == null) return;
        String cleaned = SearchQuery.clean(query);
        if (cleaned.isEmpty() != query.trim().isEmpty()) throw new AssertionError("clean(\"" + query + "\") wrong blank handling");
    }
}
