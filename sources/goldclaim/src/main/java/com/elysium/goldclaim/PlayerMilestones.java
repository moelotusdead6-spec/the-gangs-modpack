package com.elysium.goldclaim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Per-player Hall of Fame milestone thresholds; each key fires once per player, ever. */
final class PlayerMilestones {
    static final int[] PLUSHIES = {10, 50, 100, 250, 500, 1000};
    static final int[] LOG_PERCENT = {25, 50, 75, 90, 100};
    static final int[] NEONS = {25, 50};
    static final int[] PLAYTIME_HOURS = {10, 50, 100, 250, 500};
    static final int[] KIT_STREAK_WEEKS = {4, 12, 26, 52};
    static final long TICKS_PER_HOUR = 20L * 60 * 60;

    record Milestone(String key, String text) {}

    private PlayerMilestones() {}

    /**
     * Collection milestones currently met. Only lit entries still in the catalog count, so a catalog that grows
     * lowers percentages instead of re-firing anything (fired keys are never removed).
     */
    static List<Milestone> collection(Set<String> lit, CollectionCatalog catalog) {
        Map<String, Integer> owned = new HashMap<>();
        int ownedTotal = 0;
        for (CollectionCatalog.Entry entry : catalog.entries()) {
            if (lit.contains(CollectionCatalog.key(entry.category(), entry.id()))) {
                owned.merge(entry.category(), 1, Integer::sum);
                ownedTotal++;
            }
        }
        Map<String, Integer> totals = catalog.categoryCounts();
        int total = totals.values().stream().mapToInt(Integer::intValue).sum();
        List<Milestone> met = new ArrayList<>();
        int plushies = owned.getOrDefault(CollectionCatalog.PLUSHIES, 0)
            + owned.getOrDefault(CollectionCatalog.LARGE_PLUSHIES, 0);
        for (int threshold : PLUSHIES) {
            if (plushies >= threshold) met.add(new Milestone("plushies:" + threshold, "collected **" + threshold + " plushies**"));
        }
        int neons = owned.getOrDefault(CollectionCatalog.NEONS, 0);
        for (int threshold : NEONS) {
            if (neons >= threshold) met.add(new Milestone("neons:" + threshold, "found **" + threshold + " neon signs**"));
        }
        for (int threshold : LOG_PERCENT) {
            if (total > 0 && (long)ownedTotal * 100 >= (long)threshold * total) {
                met.add(new Milestone("log:" + threshold, "reached **" + threshold + "% Collection Log completion**"));
            }
        }
        for (String category : catalog.categories()) {
            int size = totals.getOrDefault(category, 0);
            if (size > 0 && owned.getOrDefault(category, 0) >= size) {
                met.add(new Milestone("category:" + category, "completed the **" + category + "** Collection Log category"));
            }
        }
        return met;
    }

    static List<Milestone> playtime(long ticks) {
        List<Milestone> met = new ArrayList<>();
        for (int hours : PLAYTIME_HOURS) {
            if (ticks >= hours * TICKS_PER_HOUR) met.add(new Milestone("playtime:" + hours, "played for **" + hours + " hours**"));
        }
        return met;
    }

    /** Weekly kit streak lengths that post: 4, 12, 26 and 52 weeks, then every further 52 weeks. */
    static boolean kitStreak(int weeks) {
        for (int threshold : KIT_STREAK_WEEKS) if (weeks == threshold) return true;
        return weeks > 52 && weeks % 52 == 0;
    }

    static String kitStreakKey(long streakId, int weeks) {
        return "kit-streak:" + streakId + ":" + weeks;
    }

    /** Kit-streak keys at or below the current streak length, for the silent deploy baseline. */
    static List<String> kitStreakKeys(long streakId, int weeks) {
        List<String> keys = new ArrayList<>();
        for (int length = 1; length <= weeks; length++) {
            if (kitStreak(length)) keys.add(kitStreakKey(streakId, length));
        }
        return keys;
    }
}
