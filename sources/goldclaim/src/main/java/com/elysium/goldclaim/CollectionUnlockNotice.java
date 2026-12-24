package com.elysium.goldclaim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Private chat notices for newly lit Collection Log entries, combined per player for each server tick. */
final class CollectionUnlockNotice {
    static final int LISTED_NAMES = 5;
    private static final String PREFIX = "Congratulations, your collection log has been updated — ";

    private final Map<UUID, List<String>> pending = new LinkedHashMap<>();

    synchronized void add(UUID player, String entryName) {
        if (player == null || entryName == null || entryName.isBlank()) return;
        this.pending.computeIfAbsent(player, ignored -> new ArrayList<>()).add(entryName);
    }

    synchronized Map<UUID, String> drain() {
        Map<UUID, String> messages = new LinkedHashMap<>();
        this.pending.forEach((player, names) -> messages.put(player, message(names)));
        this.pending.clear();
        return messages;
    }

    static String message(List<String> names) {
        if (names.size() == 1) return PREFIX + "a new entry has been added: " + names.get(0);
        List<String> listed = names.subList(0, Math.min(LISTED_NAMES, names.size()));
        String text = PREFIX + names.size() + " new entries have been added: " + String.join(", ", listed);
        int more = names.size() - listed.size();
        return more > 0 ? text + " and " + more + " more" : text;
    }
}
