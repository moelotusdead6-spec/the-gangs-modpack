package com.elysium.goldclaim;

import com.brutalbosses.entity.capability.BossCapEntity;
import com.elysium.goldclaim.mixin.GaiaGuardianAccess;
import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;

public final class BossHallOfFame {
    private static final String DATA = "goldclaim-boss-first-kills";
    private static final Map<String, String> BOSSES = Map.ofEntries(
        Map.entry("minecraft:ender_dragon", "Ender Dragon"),
        Map.entry("minecraft:wither", "Wither"),
        Map.entry("bosses_of_mass_destruction:lich", "Night Lich"),
        Map.entry("bosses_of_mass_destruction:gauntlet", "Nether Gauntlet"),
        Map.entry("bosses_of_mass_destruction:obsidilith", "Obsidilith"),
        Map.entry("bosses_of_mass_destruction:void_blossom", "Void Blossom"),
        Map.entry("alexscaves:forsaken", "Forsaken"),
        Map.entry("alexscaves:hullbreaker", "Hullbreaker"),
        Map.entry("alexscaves:luxtructosaurus", "Luxtructosaurus"),
        Map.entry("alexscaves:magnetron", "Magnetron"),
        Map.entry("alexscaves:tremorzilla", "Tremorzilla"),
        Map.entry("alexsmobs:void_worm", "Void Worm"),
        Map.entry("soulsweapons:accursed_lord_boss", "The Decaying King"),
        Map.entry("soulsweapons:chaos_monarch", "Monarch of Chaos"),
        Map.entry("soulsweapons:draugr_boss", "Old Champion's Remains"),
        Map.entry("soulsweapons:day_stalker", "Day Stalker"),
        Map.entry("soulsweapons:night_prowler", "Night Prowler"),
        Map.entry("soulsweapons:moonknight", "Fallen Icon / Harbinger of Moonlight"),
        Map.entry("soulsweapons:frost_giant", "Frost Giant"),
        Map.entry("soulsweapons:returning_knight", "Returning Knight"),
        Map.entry("spellbladenext:magus", "Archmagus"),
        Map.entry("botania:doppleganger", "Guardian of Gaia"));
    // Bosses the Hall of Fame does not post: they get a Collection Log entry only, so Herald output is unchanged.
    private static final Map<String, String> LOG_ONLY_BOSSES = Map.of(
        "soulsweapons:night_shade", "Frenzied Shade",
        "minecraft:warden", "Warden",
        "deeperdarker:stalker", "Stalker",
        "hybrid_aquatic:karkinos", "Karkinos",
        "hybrid_aquatic:shell_beast", "Shell Beast");
    static final String GAIA_II_ENTRY = "botania:doppleganger#hard";
    private static final String BRUTAL_PREFIX = "brutalbosses/";
    // Brutal Bosses types, type id -> {base mob, display name}. The Hall of Fame records these as
    // "brutalbosses/<type>"; dummyboss is a loot-table filler. gangs_rsw_enderman is the pack's RSW-only enderman
    // Uzsahe (data/brutalbosses/bosses/gangs_rsw_enderman.json), named apart from the stock vindicator Uzsahe.
    private static final Map<String, String[]> BRUTAL_BOSSES = Map.ofEntries(
        brutal("archmageboss", "wandering_trader", "Agizahr the Archmage"),
        brutal("blazeboss", "blaze", "Gaze the Withering"),
        brutal("cavespiderboss", "cave_spider", "Arag the Lurker"),
        brutal("drownedboss", "drowned", "Sargent the Soaked"),
        brutal("endervindicatorboss", "vindicator", "Uzsahe the Endborn"),
        brutal("evilchickenboss", "chicken", "Evil Chicken"),
        brutal("evokerboss", "evoker", "Rumak the Dark"),
        brutal("evokersummoner", "evoker", "Vouzhul the Darkmaster"),
        brutal("ghastboss", "ghast", "Gboom the Bloated"),
        brutal("guardianboss", "guardian", "Esdras the Eager"),
        brutal("huskboss", "husk", "Fisk of the Sand"),
        brutal("irongolemboss", "iron_golem", "Glem the Construct"),
        brutal("madcowboss", "mooshroom", "Gowl the Mad"),
        brutal("phantomboss", "phantom", "Chrz the quick"),
        brutal("piglinbruteboss", "piglin_brute", "Samuel the Pit Master"),
        brutal("pillagerboss", "pillager", "Pelgrim the Sharpshooter"),
        brutal("rabbitboss", "rabbit", "Kip the Swift"),
        brutal("shulkerboss", "shulker", "Kali the Old"),
        brutal("skeletonshieldboss", "skeleton", "Brog the Bulwark"),
        brutal("snowgolemboss", "snow_golem", "Jack the Cold"),
        brutal("strayboss", "stray", "Ewart the Cold"),
        brutal("vexboss", "vex", "Kex the Mean"),
        brutal("vindicatorboss", "vindicator", "Klaudius Bloodglare"),
        brutal("witchboss", "witch", "Silvana Heartfire"),
        brutal("witherskeletonrangedboss", "wither_skeleton", "Fenire the Fiery"),
        brutal("witherskeletonshieldboss", "wither_skeleton", "Veril the Withered"),
        brutal("zoglinboss", "zoglin", "Gork the Big"),
        brutal("zombieboss", "zombie", "Corvin the Rotten"),
        brutal("zombietoxicboss", "zombie", "Yomach the Toxic"),
        brutal("gangs_rsw_enderman", "enderman", "Uzsahe the Endborn (RSW Enderman)"));

    private BossHallOfFame() {}

    private static Map.Entry<String, String[]> brutal(String type, String mob, String name) {
        return Map.entry("brutalbosses:" + type, new String[]{"minecraft:" + mob, name});
    }

    /** Collection Log boss entries, entry id -> name. Brutal Bosses ids are "<base mob>#<boss type>". */
    static Map<String, String> catalog() {
        Map<String, String> entries = new HashMap<>(BOSSES);
        entries.putAll(LOG_ONLY_BOSSES);
        entries.put(GAIA_II_ENTRY, "Guardian of Gaia II");
        for (Map.Entry<String, String[]> boss : BRUTAL_BOSSES.entrySet()) {
            entries.put(boss.getValue()[0] + "#" + boss.getKey(), boss.getValue()[1]);
        }
        return Map.copyOf(entries);
    }

    /**
     * Maps a Hall of Fame kill id to its Collection Log entry id: Gaia's "/hard" kill lights Guardian of Gaia II
     * ("<base mob>#hard", rendered with the base model), and a Brutal Bosses kill lights its own boss-type entry.
     * Unknown ids are returned unchanged (and match no entry).
     */
    static String entryId(String hallOfFameId) {
        if (hallOfFameId.endsWith("/hard")) {
            return hallOfFameId.substring(0, hallOfFameId.length() - "/hard".length()) + "#hard";
        }
        if (hallOfFameId.startsWith(BRUTAL_PREFIX)) {
            String type = hallOfFameId.substring(BRUTAL_PREFIX.length());
            String[] boss = BRUTAL_BOSSES.get(type);
            if (boss != null) return boss[0] + "#" + type;
        }
        return hallOfFameId;
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!HallOfFame.testScope()) {
                server.getOverworld().getPersistentStateManager().getOrCreate(History::new, History::new, DATA);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof EnderDragonEntity)) defeated(entity, source);
        });
    }

    public static void defeated(LivingEntity entity, DamageSource source) {
        if (HallOfFame.testScope() || !(source.getAttacker() instanceof ServerPlayerEntity player)
                || GoldClaimMod.isPvpWorld(player.getServerWorld())) return;
        String id = Registries.ENTITY_TYPE.getId(entity.getType()).toString();
        String name = BOSSES.get(id);
        List<String> assists = List.of();
        // The @Pseudo accessor only exists when Botania is present; referencing it otherwise throws IllegalClassLoadError.
        if ("botania:doppleganger".equals(id) && FabricLoader.getInstance().isModLoaded("botania")
                && entity instanceof GaiaGuardianAccess gaia) {
            if (gaia.goldclaim$isHardMode()) {
                id += "/hard";
                name = "Guardian of Gaia II";
            }
            var players = player.getServer().getPlayerManager();
            var cache = player.getServer().getUserCache();
            assists = gaia.goldclaim$attackers().stream().distinct().filter(uuid -> !uuid.equals(player.getUuid()))
                .map(uuid -> {
                    var online = players.getPlayer(uuid);
                    return online != null ? online.getGameProfile().getName()
                        : cache == null ? "" : cache.getByUuid(uuid).map(GameProfile::getName).orElse("");
                })
                .filter(assist -> !assist.isBlank()).toList();
        } else if (FabricLoader.getInstance().isModLoaded("brutalbosses") && entity instanceof BossCapEntity modded) {
            var capability = modded.getBossCap();
            if (capability != null && capability.isBoss()) {
                id = BRUTAL_PREFIX + capability.getBossType().getID();
                name = entity.getName().getString();
            }
        }
        if (name == null) {
            if (LOG_ONLY_BOSSES.containsKey(id)) RecordingPipeline.record(new RecordingPipeline.LogBoss(player, id), false);
            return;
        }
        RecordingPipeline.record(new RecordingPipeline.Boss(player, id, name, assists), false);
    }

    static History history(ServerPlayerEntity player) {
        return player.getServer().getOverworld().getPersistentStateManager()
            .getOrCreate(History::new, History::new, DATA);
    }

    /** Hall of Fame kill ids (including "/hard" variants) already on record for this player. */
    static List<String> kills(ServerPlayerEntity player) {
        if (HallOfFame.testScope() || player.getServer() == null) return List.of();
        return List.copyOf(history(player).entries.getCompound(player.getUuid().toString()).getKeys());
    }

    static final class History extends PersistentState {
        private final NbtCompound entries;

        History() {
            this(new NbtCompound());
        }

        History(NbtCompound data) {
            this.entries = data.getCompound("kills");
        }

        boolean record(UUID player, String boss) {
            if (hasKill(player, boss)) return false;
            String key = player.toString();
            NbtCompound bosses = entries.getCompound(key);
            bosses.putBoolean(boss, true);
            entries.put(key, bosses);
            markDirty();
            return true;
        }

        boolean hasKill(UUID player, String boss) {
            return entries.getCompound(player.toString()).getBoolean(boss);
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt) {
            nbt.put("kills", entries.copy());
            return nbt;
        }
    }
}
