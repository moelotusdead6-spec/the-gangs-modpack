package com.elysium.goldclaim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CollectionCatalog {
    static final String PLUSHIES = "Plushies";
    static final String LARGE_PLUSHIES = "Large Plushies";
    static final String COSMETICS = "Cosmetics";
    static final String MOUNTS = "Mounts";
    static final String NEONS = "Neon Signs";
    static final String ARTIFACTS = "Artifacts";
    static final String BOSSES = "Bosses";

    record Entry(String category, String id, String name) {}

    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/CollectionCatalog");
    static final List<String> CATEGORIES = List.of(
        PLUSHIES, LARGE_PLUSHIES, COSMETICS, MOUNTS, NEONS, ARTIFACTS, BOSSES);
    // Artifacts with a live source (event reward table); the rest of the mod is withheld and never listed.
    static final List<String> OBTAINABLE_ARTIFACTS = List.of(
        "artifacts:anglers_hat", "artifacts:antidote_vessel", "artifacts:aqua_dashers", "artifacts:bunny_hoppers",
        "artifacts:charm_of_sinking", "artifacts:chorus_totem", "artifacts:cloud_in_a_bottle", "artifacts:cowboy_hat",
        "artifacts:cross_necklace", "artifacts:digging_claws", "artifacts:flippers", "artifacts:golden_hook",
        "artifacts:helium_flamingo", "artifacts:kitty_slippers", "artifacts:lucky_scarf",
        "artifacts:night_vision_goggles", "artifacts:novelty_drinking_hat", "artifacts:obsidian_skull",
        "artifacts:panic_necklace", "artifacts:pickaxe_heater", "artifacts:rooted_boots", "artifacts:running_shoes",
        "artifacts:scarf_of_invisibility", "artifacts:snorkel", "artifacts:snowshoes", "artifacts:steadfast_spikes",
        "artifacts:superstitious_hat", "artifacts:umbrella", "artifacts:universal_attractor",
        "artifacts:villager_hat", "artifacts:whoopee_cushion");

    static final String PLUSHIE_MODS_RESOURCE = "goldclaim/collection-plushies.json";

    private final Map<String, Entry> entries = new HashMap<>();
    private final Map<String, String> plushieAliases;
    private final List<Entry> ordered;

    private CollectionCatalog(List<Entry> entries) {
        this(entries, Map.of());
    }

    private CollectionCatalog(List<Entry> entries, Map<String, String> plushieAliases) {
        this.plushieAliases = Map.copyOf(plushieAliases);
        Map<String, Entry> unique = new LinkedHashMap<>();
        for (Entry entry : entries) {
            String key = key(entry.category(), entry.id());
            if (unique.putIfAbsent(key, entry) != null) {
                LOGGER.warn("Duplicate Collection Log entry ignored: {}", key);
            }
        }
        this.entries.putAll(unique);
        this.ordered = unique.values().stream().sorted(Comparator
            .comparingInt((Entry entry) -> CATEGORIES.indexOf(entry.category()))
            .thenComparing(Entry::id)).toList();
    }

    static CollectionCatalog create() {
        List<Entry> entries = new ArrayList<>();
        Map<String, String> aliases = new HashMap<>();
        addPlushies(entries);
        JsonObject modPlushies = readResource(PLUSHIE_MODS_RESOURCE);
        if (modPlushies == null) {
            LOGGER.error("Collection Log plushie list {} is unavailable; only Gangs Plushies are listed.",
                PLUSHIE_MODS_RESOURCE);
        } else {
            addModPlushies(entries, aliases, modPlushies, id -> {
                Identifier parsed = Identifier.tryParse(id);
                return parsed != null && Registries.ITEM.containsId(parsed);
            });
        }
        addCosmetics(entries);
        addMounts(entries);
        for (Identifier id : RareRotation.Pool.NEONS.items()) {
            entries.add(new Entry(NEONS, id.toString(), RareRotation.name(id)));
        }
        for (String id : OBTAINABLE_ARTIFACTS) addRegistered(entries, ARTIFACTS, id);
        for (Map.Entry<String, String> boss : BossHallOfFame.catalog().entrySet()) {
            entries.add(new Entry(BOSSES, boss.getKey(), boss.getValue()));
        }
        CollectionCatalog catalog = new CollectionCatalog(entries, aliases);
        LOGGER.info("Collection Log catalog built: {} entries ({})", catalog.ordered.size(), catalog.categoryCounts());
        return catalog;
    }

    private static void addRegistered(List<Entry> entries, String category, String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        if (id == null || !Registries.ITEM.containsId(id)) {
            LOGGER.warn("Collection catalog item is not registered and was excluded: {}", itemId);
            return;
        }
        entries.add(new Entry(category, id.toString(), Registries.ITEM.get(id).getName().getString()));
    }

    private static void addPlushies(List<Entry> entries) {
        if (!FabricLoader.getInstance().isModLoaded("gangsplushies")) {
            LOGGER.error("Gangs Plushies is not loaded; plushie categories are unavailable.");
            return;
        }
        JsonObject roster = readResource("gangsplushies/roster.json");
        JsonObject mobRoster = readResource("gangsplushies/mob-roster.json");
        JsonObject large = readResource("gangsplushies/large-variants.json");
        if (roster == null || mobRoster == null || large == null) {
            LOGGER.error("Gangs Plushies catalog resources are unavailable; plushie categories are empty.");
            return;
        }
        Map<String, String> names = new HashMap<>();
        addRoster(entries, names, roster.getAsJsonArray("entries"), PLUSHIES, false);
        addRoster(entries, names, mobRoster.getAsJsonArray("entries"), PLUSHIES, true);
        for (var element : large.getAsJsonArray("variants")) {
            JsonObject variant = element.getAsJsonObject();
            String base = variant.get("baseId").getAsString();
            String baseName = names.get(base);
            if (baseName != null) entries.add(new Entry(LARGE_PLUSHIES, base + "_large", "Large " + baseName));
            else LOGGER.warn("Large plushie variant {} has no base roster entry and was excluded.", base);
        }
    }

    static void addRoster(List<Entry> entries, Map<String, String> names, JsonArray roster,
            String category, boolean mobs) {
        if (roster == null) {
            LOGGER.error("Missing entries array in Gangs Plushies roster; {} entries were skipped.", category);
            return;
        }
        int withheld = 0;
        for (var element : roster) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            String name = entry.get("name").getAsString();
            if (mobs && entry.has("labels") && contains(entry.getAsJsonArray("labels"), "mob_withheld")) {
                withheld++;
                continue;
            }
            names.put(id, name);
            entries.add(new Entry(category, id, name));
        }
        if (mobs) LOGGER.info("Excluded {} explicitly withheld mob plushies from the catalog.", withheld);
    }

    /**
     * Adds the other mods' plushies (item-id entries) to Plushies. Items that are not registered are skipped,
     * and an alias (an in-world variant of a base plushie) is kept only when its base entry was added.
     */
    static void addModPlushies(List<Entry> entries, Map<String, String> aliases, JsonObject list,
            Predicate<String> registered) {
        JsonObject listed = list.getAsJsonObject("entries");
        if (listed == null) {
            LOGGER.error("Collection Log plushie list has no entries object; no mod plushies were added.");
            return;
        }
        Set<String> added = new HashSet<>();
        int missing = 0;
        for (Map.Entry<String, JsonElement> entry : listed.entrySet()) {
            if (!registered.test(entry.getKey())) {
                missing++;
                continue;
            }
            entries.add(new Entry(PLUSHIES, entry.getKey(), entry.getValue().getAsString()));
            added.add(entry.getKey());
        }
        JsonObject variants = list.getAsJsonObject("aliases");
        if (variants != null) {
            for (Map.Entry<String, JsonElement> alias : variants.entrySet()) {
                String base = alias.getValue().getAsString();
                if (added.contains(base) && !added.contains(alias.getKey())) aliases.put(alias.getKey(), base);
            }
        }
        if (missing > 0) LOGGER.warn("{} listed mod plushies are not registered and were excluded.", missing);
        LOGGER.info("Added {} mod plushies and {} variant aliases to the Collection Log.", added.size(), aliases.size());
    }

    static CollectionCatalog of(List<Entry> entries) {
        return new CollectionCatalog(entries);
    }

    static CollectionCatalog of(List<Entry> entries, Map<String, String> plushieAliases) {
        return new CollectionCatalog(entries, plushieAliases);
    }

    /** The Plushies entry an item id credits: its own entry, or its base plushie's when it is a variant. */
    Entry plushie(String itemId) {
        return this.get(PLUSHIES, this.plushieAliases.getOrDefault(itemId, itemId));
    }

    private static boolean contains(JsonArray array, String value) {
        for (var element : array) if (value.equals(element.getAsString())) return true;
        return false;
    }

    private static JsonObject readResource(String path) {
        try (InputStream input = CollectionCatalog.class.getClassLoader().getResourceAsStream(path)) {
            if (input == null) return null;
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("Could not read catalog resource {}.", path, failure);
            return null;
        }
    }

    // Gangs Cosmetics 2.x registers as "gangscosmetics" but keeps its classes in the old gangshats package.
    static boolean cosmeticsLoaded() {
        return FabricLoader.getInstance().isModLoaded("gangscosmetics")
            || FabricLoader.getInstance().isModLoaded("gangshats");
    }

    private static void addCosmetics(List<Entry> entries) {
        if (!cosmeticsLoaded()) {
            LOGGER.error("Gangs Cosmetics is not loaded; cosmetic catalog is unavailable.");
            return;
        }
        try {
            Class<?> type = Class.forName("com.thegangs.gangshats.CosmeticItems");
            Collection<?> catalog = (Collection<?>)type.getMethod("all").invoke(null);
            for (Object value : catalog) {
                if (!(value instanceof Item item)) continue;
                String id = Registries.ITEM.getId(item).toString();
                entries.add(new Entry(COSMETICS, id, item.getName().getString()));
            }
        } catch (ReflectiveOperationException | ClassCastException failure) {
            LOGGER.error("Could not enumerate the installed Gangs Cosmetics item catalog.", failure);
        }
        // Wardrobe model cosmetics (hats, body, wings) have no item; they unlock by reward id.
        try {
            Class<?> type = Class.forName("com.thegangs.gangshats.CosmeticCatalog");
            Class<?> entryType = Class.forName("com.thegangs.gangshats.CosmeticCatalog$Entry");
            var rewardId = entryType.getMethod("rewardId");
            var name = entryType.getMethod("name");
            for (Object value : (Collection<?>)type.getMethod("entries").invoke(null)) {
                entries.add(new Entry(COSMETICS, (String)rewardId.invoke(value), (String)name.invoke(value)));
            }
        } catch (ReflectiveOperationException | ClassCastException failure) {
            LOGGER.error("Could not enumerate the installed Gangs Cosmetics wardrobe catalog.", failure);
        }
    }

    private static void addMounts(List<Entry> entries) {
        if (!FabricLoader.getInstance().isModLoaded("gangsmounts")) {
            LOGGER.error("Gangs Mounts is not loaded; mount catalog is unavailable.");
            return;
        }
        try {
            Class<?> type = Class.forName("com.gangs.mounts.MountService");
            Collection<?> ids = (Collection<?>)type.getMethod("ids").invoke(null);
            var name = type.getMethod("name", String.class);
            for (Object value : ids) {
                String id = (String)value;
                Object text = name.invoke(null, id);
                entries.add(new Entry(MOUNTS, id, ((Text)text).getString()));
            }
        } catch (ReflectiveOperationException | ClassCastException failure) {
            LOGGER.error("Could not enumerate the installed Gangs Mounts catalog.", failure);
        }
    }

    Entry get(String category, String id) {
        return this.entries.get(key(category, id));
    }

    List<Entry> entries() {
        return this.ordered;
    }

    List<Entry> entries(String category) {
        return this.ordered.stream().filter(entry -> entry.category().equals(category)).toList();
    }

    List<String> categories() {
        return CATEGORIES;
    }

    Map<String, Integer> categoryCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (String category : CATEGORIES) counts.put(category, this.entries(category).size());
        return Map.copyOf(counts);
    }

    static String key(String category, String id) {
        return category + ":" + id;
    }

    static void seedCosmetics(MinecraftServer server, Collection<UUID> players, HeraldStateStore state,
            CollectionCatalog catalog) {
        if (!cosmeticsLoaded()) return;
        try {
            Class<?> type = Class.forName("com.thegangs.gangshats.CosmeticUnlockState");
            Object unlockState = type.getMethod("get", MinecraftServer.class).invoke(null, server);
            java.lang.reflect.Method unlocks = null;
            try {
                unlocks = type.getMethod("unlocks", UUID.class);
            } catch (NoSuchMethodException ignored) {
                // Older releases expose hasUnlock instead of the full unlock set.
            }
            var hasUnlock = type.getMethod("hasUnlock", UUID.class, String.class);
            for (var uuid : players) {
                if (unlocks != null) {
                    Object values = unlocks.invoke(unlockState, uuid);
                    if (values instanceof Collection<?> valuesCollection) {
                        for (Object value : valuesCollection) {
                            if (value instanceof String id) recordUnlock(uuid, id, state, catalog);
                        }
                        continue;
                    }
                }
                for (Entry entry : catalog.entries()) {
                    if ((COSMETICS.equals(entry.category()) || MOUNTS.equals(entry.category()))
                            && Boolean.TRUE.equals(hasUnlock.invoke(unlockState, uuid, entry.id()))) {
                        state.recordCollection(uuid, entry.category(), entry.id());
                    }
                }
            }
        } catch (ReflectiveOperationException | ClassCastException failure) {
            LOGGER.error("Could not seed Collection Log cosmetics from wardrobe unlocks.", failure);
        }
    }

    private static void recordUnlock(UUID uuid, String id, HeraldStateStore state, CollectionCatalog catalog) {
        String category = catalog.get(MOUNTS, id) == null ? COSMETICS : MOUNTS;
        if (catalog.get(category, id) != null) state.recordCollection(uuid, category, id);
    }

}
