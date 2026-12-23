package com.elysium.goldclaimclient;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Builds Collection Log plushie icons through Gangs Plushies' own factory, so the icon carries the full
// render data (species, aspects, model) instead of a hand-written NBT stub.
final class PlushieIcons {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/CollectionLog");
    private static final String LARGE_SUFFIX = "_large";
    private static final Map<String, ItemStack> CACHE = new HashMap<>();
    private static Map<String, Object> entries;
    private static Method stackFactory;
    private static Object noFinish;
    private static boolean unavailable;

    private PlushieIcons() {}

    /** Returns the real plushie stack for a catalog id, or {@link ItemStack#EMPTY} when it cannot be built. */
    static ItemStack stack(String catalogId) {
        ItemStack cached = CACHE.get(catalogId);
        if (cached != null) return cached;
        ItemStack built = build(catalogId);
        CACHE.put(catalogId, built);
        return built;
    }

    private static ItemStack build(String catalogId) {
        if (!load()) return ItemStack.EMPTY;
        Object entry = entries.get(catalogId);
        if (entry == null && catalogId.endsWith(LARGE_SUFFIX)) {
            entry = entries.get(catalogId.substring(0, catalogId.length() - LARGE_SUFFIX.length()));
        }
        if (entry == null) {
            LOGGER.warn("No Gangs Plushies roster entry for Collection Log icon {}; drawing a placeholder.", catalogId);
            return ItemStack.EMPTY;
        }
        try {
            return (ItemStack)stackFactory.invoke(null, entry, noFinish);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            LOGGER.warn("Could not build Collection Log plushie icon {}; drawing a placeholder.", catalogId, failure);
            return ItemStack.EMPTY;
        }
    }

    private static boolean load() {
        if (entries != null) return true;
        if (unavailable) return false;
        try {
            Class<?> rosterEntry = Class.forName("com.gangs.plushies.catalog.RosterEntry");
            Class<?> finish = Class.forName("com.gangs.plushies.catalog.PlushieFinish");
            Method id = rosterEntry.getMethod("id");
            Map<String, Object> byId = new HashMap<>();
            Object roster = Class.forName("com.gangs.plushies.catalog.PlushieRoster").getMethod("bundled").invoke(null);
            addAll(byId, (List<?>)roster.getClass().getMethod("entries").invoke(roster), id);
            addAll(byId, (List<?>)Class.forName("com.gangs.plushies.catalog.MobPlushieCatalog")
                .getMethod("entries").invoke(null), id);
            stackFactory = Class.forName("com.gangs.plushies.PlushieData").getMethod("stack", rosterEntry, finish);
            noFinish = finish.getField("NONE").get(null);
            entries = byId;
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            unavailable = true;
            LOGGER.warn("Gangs Plushies catalog is unavailable; Collection Log plushies use placeholders.", failure);
            return false;
        }
    }

    private static void addAll(Map<String, Object> byId, List<?> list, Method id) throws ReflectiveOperationException {
        for (Object entry : list) byId.putIfAbsent((String)id.invoke(entry), entry);
    }
}
