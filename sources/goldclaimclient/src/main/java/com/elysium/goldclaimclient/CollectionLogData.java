package com.elysium.goldclaimclient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

record CollectionLogData(String initialCategory, int initialPage, String theme,
        Map<String, Category> categories) {
    enum Filter { ALL, OWNED, MISSING }

    record Category(List<Entry> entries) {
        int total() {
            return this.entries.size();
        }

        int ownedCount() {
            return (int)this.entries.stream().filter(Entry::owned).count();
        }
    }

    record Entry(String id, String name, boolean owned) {}

    record Visible(String category, Entry entry) {}

    static final String EVERYTHING = "Everything";

    /**
     * Owned and missing entries are both searchable by name; an empty query shows the selected category.
     * The virtual Everything category lists every category in order.
     */
    List<Visible> visible(List<String> order, String selectedCategory, String query, boolean globalSearch,
            Filter filter) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        boolean global = EVERYTHING.equals(selectedCategory) || globalSearch && !needle.isEmpty();
        List<Visible> result = new ArrayList<>();
        for (String categoryName : order) {
            if (!global && !categoryName.equals(selectedCategory)) continue;
            Category category = this.categories.get(categoryName);
            if (category == null) continue;
            for (Entry entry : category.entries()) {
                if (filter == Filter.OWNED && !entry.owned()) continue;
                if (filter == Filter.MISSING && entry.owned()) continue;
                if (!needle.isEmpty() && !entry.name().toLowerCase(Locale.ROOT).contains(needle)) continue;
                result.add(new Visible(categoryName, entry));
            }
        }
        return result;
    }
}
