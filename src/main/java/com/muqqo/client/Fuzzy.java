package com.muqqo.client;

import java.util.Locale;

// Forgiving text matching for the search boxes: substring first, then loose letter order, then small typos
final class Fuzzy {
    static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ').trim();
    }

    // Lower is a better match, -1 means no match
    static int score(String query, String... targets) {
        int best = -1;
        for (String raw : targets) {
            int s = single(query, normalize(raw));
            if (s >= 0 && (best < 0 || s < best)) best = s;
        }
        return best;
    }

    private static int single(String q, String t) {
        int idx = t.indexOf(q);
        if (idx == 0) return 0;
        if (idx > 0) return t.charAt(idx - 1) == ' ' ? 1 : 2;
        if (isSubsequence(q.replace(" ", ""), t.replace(" ", ""))) return 10;
        int limit = Math.max(1, q.length() / 3);
        int best = Integer.MAX_VALUE;
        for (String word : t.split(" ")) {
            best = Math.min(best, levenshtein(q, word));
            if (word.length() > q.length()) best = Math.min(best, levenshtein(q, word.substring(0, q.length())));
        }
        return best <= limit ? 20 + best : -1;
    }

    private static boolean isSubsequence(String q, String t) {
        int i = 0;
        for (int j = 0; j < t.length() && i < q.length(); j++) {
            if (q.charAt(i) == t.charAt(j)) i++;
        }
        return i == q.length();
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] swap = prev;
            prev = cur;
            cur = swap;
        }
        return prev[b.length()];
    }
}
