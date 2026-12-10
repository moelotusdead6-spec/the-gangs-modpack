package com.elysium.goldclaim;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.PermissionHolder;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.InheritanceNode;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class RankService {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/Ranks");
    static final Set<String> GANG = Set.of("grimmnm", "brooklyn0_0", "vendettaaaaaaa", "ale432",
        "cletus_jp", "hauntdhollow", "starhauntu", "koolkat404", "wooberson", "kunoisback");
    private static LuckPerms permissions;
    private static boolean migrated;
    private static int ticks;
    private static Method ouxRefresh;
    private static boolean ouxUnavailable;

    static final String BADGE_PERMISSION_PREFIX = "oux.badges.";
    static final String BADGE_TEAM_PREFIX = "oux_badges_";
    // Teams from GoldClaim <= 1.0.65, Rank Badges and the gangs_hub datapack; Oux Badges now owns rank teams.
    static final List<String> LEGACY_TEAMS = List.of("00_owner", "01_mod", "02_gang", "03_drifters",
        "owner", "rankbadges_owner", "mod", "rankbadges_mod", "player", "rankbadges_player");

    /**
     * Ranks are shown by Oux Badges (config/oux-badges.json). Each badge key starts with its tab position
     * because vanilla sorts the player list by team name, and Oux Badges names teams oux_badges_&lt;key&gt;.
     */
    enum Rank {
        OWNER("1_owner"),
        MOD("2_mod"),
        GANG("3_gang"),
        DRIFTERS("4_drifter");

        final String badge;

        Rank(String badge) {
            this.badge = badge;
        }

        String permission() {
            return BADGE_PERMISSION_PREFIX + badge;
        }

        String team() {
            return BADGE_TEAM_PREFIX + badge;
        }
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            migrated = false;
            try {
                permissions = LuckPermsProvider.get();
            } catch (IllegalStateException | NoClassDefFoundError unavailable) {
                LOGGER.error("LuckPerms unavailable: rank-group migration cannot run and Oux Badges cannot show ranks.", unavailable);
                return;
            }
            LuckPerms api = permissions;
            CompletableFuture.runAsync(() -> migrate(api)).whenComplete((ignored, failure) -> {
                if (failure != null) {
                    LOGGER.error("Rank migration failed. Player is deleted only after all users, groups and tracks save; restart to retry.", failure);
                } else {
                    server.execute(() -> {
                        migrated = true;
                        refresh(server);
                        removeLegacyTeams(server.getScoreboard());
                        LOGGER.info("Rank migration complete: Owner > Mod > Gang > Drifters; Player group removed.");
                    });
                }
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks >= 20) {
                ticks = 0;
                refresh(server);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            permissions = null;
            migrated = false;
            ticks = 0;
        });
    }

    static Rank rank(String name, boolean owner, boolean moderator) {
        if (owner || "oux_y".equalsIgnoreCase(name)) return Rank.OWNER;
        if (moderator || "rootamiss".equalsIgnoreCase(name)) return Rank.MOD;
        return GANG.contains(name.toLowerCase(Locale.ROOT)) ? Rank.GANG : Rank.DRIFTERS;
    }

    static boolean ready() {
        return migrated;
    }

    static Rank currentRank(java.util.UUID uuid, String name, boolean operator) {
        User user = permissions == null ? null : permissions.getUserManager().getUser(uuid);
        Set<String> groups = new java.util.HashSet<>();
        if (user != null) {
            groups.add(user.getPrimaryGroup());
            for (Group group : user.getInheritedGroups(user.getQueryOptions())) groups.add(group.getName());
        }
        Rank rank = rank(name, groups.contains("owner"),
            groups.contains("mod") || groups.contains("moderator") || operator);
        return rank == Rank.DRIFTERS && groups.contains("gang") ? Rank.GANG : rank;
    }

    static String claimRank(java.util.UUID uuid, String name, boolean operator) {
        if (name == null || name.isBlank()) return null;
        if (permissions == null || permissions.getUserManager().getUser(uuid) == null) return null;
        return switch (currentRank(uuid, name, operator)) {
            case OWNER -> "owner";
            case MOD -> "mod";
            case GANG -> "gang";
            case DRIFTERS -> "drifter";
        };
    }

    static void apply(ServerPlayerEntity player, MinecraftServer server) {
        User user = permissions == null ? null : permissions.getUserManager().getUser(player.getUuid());
        Set<String> groups = new java.util.HashSet<>();
        if (user != null) {
            groups.add(user.getPrimaryGroup());
            for (Group group : user.getInheritedGroups(user.getQueryOptions())) groups.add(group.getName());
            if (migrated && ensureMembership(user, player.getGameProfile().getName())) {
                permissions.getUserManager().saveUser(user).whenComplete((ignored, failure) -> {
                    if (failure != null) LOGGER.error("Could not persist ranks for {}", player.getUuid(), failure);
                });
            }
        }
        Rank rank = currentRank(player.getUuid(), player.getGameProfile().getName(), player.hasPermissionLevel(2));
        // Oux Badges re-checks every 5 seconds; refresh now so a new or changed rank shows immediately.
        if (user != null && grantBadge(user, rank)) refreshBadge(player);
    }

    /** Gives the user exactly one rank badge permission, held only in memory and never saved. */
    static boolean grantBadge(PermissionHolder holder, Rank rank) {
        boolean changed = false;
        for (Node node : new ArrayList<>(holder.transientData().toCollection())) {
            if (node.getKey().startsWith(BADGE_PERMISSION_PREFIX) && !node.getKey().equals(rank.permission())) {
                changed |= holder.transientData().remove(node).wasSuccessful();
            }
        }
        changed |= holder.transientData().add(Node.builder(rank.permission()).build()).wasSuccessful();
        return changed;
    }

    private static void refreshBadge(ServerPlayerEntity player) {
        if (ouxUnavailable) return;
        try {
            if (ouxRefresh == null) {
                ouxRefresh = Class.forName("oux_badges_hiec7dbm.BadgeRuntime")
                    .getMethod("refreshPlayer", ServerPlayerEntity.class, Logger.class);
            }
            ouxRefresh.invoke(null, player, LOGGER);
        } catch (InvocationTargetException failure) {
            LOGGER.error("Oux Badges could not refresh the badge for {}", player.getGameProfile().getName(), failure.getCause());
        } catch (ReflectiveOperationException | LinkageError missing) {
            ouxUnavailable = true;
            LOGGER.warn("Oux Badges is not installed; rank badges will not be shown.", missing);
        }
    }

    private static void refresh(MinecraftServer server) {
        removeLegacyTeams(server.getScoreboard());
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) apply(player, server);
    }

    private static void removeLegacyTeams(Scoreboard scoreboard) {
        for (String name : LEGACY_TEAMS) {
            Team team = scoreboard.getTeam(name);
            if (team != null) scoreboard.removeTeam(team);
        }
    }

    static synchronized void migrate(LuckPerms api) {
        var groups = api.getGroupManager();
        groups.loadAllGroups().join();
        Group drifters = groups.createAndLoadGroup("drifters").join();
        groups.createAndLoadGroup("gang").join();
        Group old = groups.getGroup("player");
        if (old != null) {
            validateInheritance(groups.getLoadedGroups());
            for (Node node : old.data().toCollection()) {
                for (Node existing : drifters.data().toCollection()) {
                    if (node.getKey().equals(existing.getKey()) && node.getContexts().equals(existing.getContexts())
                            && !node.equals(existing, net.luckperms.api.node.NodeEqualityPredicate.EXACT)) {
                        throw new IllegalStateException("Player and Drifters have conflicting values/expiry for "
                            + node.getKey() + ". Resolve the conflict before migrating; Player is retained.");
                    }
                }
            }
            for (Node node : old.data().toCollection()) drifters.data().add(node);
            replaceParents(drifters);
            groups.saveGroup(drifters).join();
            for (Group group : groups.getLoadedGroups()) {
                if (!group.getName().equals("player") && replaceParents(group)) groups.saveGroup(group).join();
            }
        }
        Set<java.util.UUID> users = new java.util.HashSet<>(api.getUserManager().getUniqueUsers().join());
        for (User user : api.getUserManager().getLoadedUsers()) users.add(user.getUniqueId());
        for (var id : users) {
            User user = api.getUserManager().loadUser(id).join();
            try {
                boolean changed = replaceParents(user);
                if ("player".equals(user.getPrimaryGroup())) {
                    user.data().add(InheritanceNode.builder("drifters").build());
                    user.setPrimaryGroup("drifters");
                    changed = true;
                }
                changed |= ensureMembership(user, user.getUsername());
                if (changed) api.getUserManager().saveUser(user).join();
            } finally {
                api.getUserManager().cleanupUser(user);
            }
        }
        if (old != null) {
            api.getTrackManager().loadAllTracks().join();
            for (var track : api.getTrackManager().getLoadedTracks()) {
                if (!track.containsGroup("player")) continue;
                List<String> replacement = trackGroups(track.getGroups());
                track.clearGroups();
                for (String name : replacement) {
                    Group group = groups.getGroup(name);
                    if (group == null) throw new IllegalStateException("Track references missing group " + name);
                    track.appendGroup(group);
                }
                api.getTrackManager().saveTrack(track).join();
            }
            groups.deleteGroup(old).join();
        }
    }

    private static void validateInheritance(Set<Group> groups) {
        var graph = new java.util.HashMap<String, Set<String>>();
        for (Group group : groups) {
            String name = group.getName().equals("player") ? "drifters" : group.getName();
            Set<String> parents = graph.computeIfAbsent(name, ignored -> new java.util.HashSet<>());
            for (Node node : group.data().toCollection()) {
                if (node instanceof InheritanceNode parent && parent.getValue()) {
                    String target = parent.getGroupName().equals("player") ? "drifters" : parent.getGroupName();
                    if (name.equals("drifters") && parent.getGroupName().equals("player")) continue;
                    parents.add(target);
                }
            }
        }
        validateInheritance(graph, "drifters", new java.util.HashSet<>());
    }

    static void validateInheritance(java.util.Map<String, Set<String>> graph, String group, Set<String> path) {
        if (!path.add(group)) throw new IllegalStateException("Player-to-Drifters migration would create an inheritance cycle at " + group);
        for (String parent : graph.getOrDefault(group, Set.of())) validateInheritance(graph, parent, path);
        path.remove(group);
    }

    static List<String> trackGroups(List<String> names) {
        Set<String> result = new LinkedHashSet<>();
        for (String name : names) result.add(name.equals("player") ? "drifters" : name);
        return new ArrayList<>(result);
    }

    private static boolean replaceParents(PermissionHolder holder) {
        boolean changed = false;
        for (Node node : new ArrayList<>(holder.data().toCollection())) {
            if (node instanceof InheritanceNode parent && parent.getGroupName().equals("player")) {
                // toBuilder retains contexts, value and expiry, including negative/temporary membership.
                if (!(holder instanceof Group group && group.getName().equals("drifters"))) {
                    holder.data().add(parent.toBuilder().group("drifters").build());
                }
                holder.data().remove(node);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean ensureMembership(User user, String name) {
        boolean changed = false;
        if ("default".equals(user.getPrimaryGroup()) || "player".equals(user.getPrimaryGroup())) {
            changed |= user.data().add(InheritanceNode.builder("drifters").build()).wasSuccessful();
            changed |= user.setPrimaryGroup("drifters").wasSuccessful();
        }
        if (name != null && GANG.contains(name.toLowerCase(Locale.ROOT))) {
            changed |= user.data().add(InheritanceNode.builder("gang").build()).wasSuccessful();
        }
        return changed;
    }
}
