package com.elysium.goldclaim;

import com.brutalbosses.entity.capability.BossCapEntity;
import com.elysium.goldclaim.mixin.GaiaGuardianAccess;
import com.mojang.authlib.GameProfile;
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

    private BossHallOfFame() {}

    static Map<String, String> catalog() {
        return BOSSES;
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
                id = "brutalbosses/" + capability.getBossType().getID();
                name = entity.getName().getString();
            }
        }
        if (name == null) return;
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
