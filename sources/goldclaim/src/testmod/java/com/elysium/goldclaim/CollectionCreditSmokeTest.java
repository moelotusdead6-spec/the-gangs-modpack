package com.elysium.goldclaim;

import com.brutalbosses.entity.BossType;
import com.brutalbosses.entity.BossTypeManager;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.text.Text;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

/** Live-server proof for Collection Log credit routes and bound-book dupe/loss rules. */
final class CollectionCreditSmokeTest {
    private static final List<String> RESULTS = new ArrayList<>();
    private static final long CHAMPIONSHIP_TIMEOUT_TICKS = 20L * 60 * 5;
    private static boolean started;
    private static boolean done;
    private static int championshipStart;
    private static ServerPlayerEntity contestant;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (done) return;
            try {
                if (!started) {
                    started = true;
                    run(server);
                    startChampionship(server);
                    championshipStart = server.getTicks();
                    return;
                }
                if (server.getTicks() - championshipStart > CHAMPIONSHIP_TIMEOUT_TICKS) {
                    throw new IllegalStateException("Test championship did not finish within 5 minutes");
                }
                if (!championshipDone(server)) return;
                done = true;
                Files.writeString(Path.of("collection-smoke-passed.txt"), String.join("\n", RESULTS) + "\n");
            } catch (Exception failure) {
                done = true;
                try {
                    Files.writeString(Path.of("collection-smoke-failed.txt"), String.join("\n", RESULTS) + "\nFAIL "
                        + failure + "\n");
                } catch (java.io.IOException ignored) {
                    // The thrown failure below still reports it.
                }
                server.stop(false);
                throw new IllegalStateException("Collection credit smoke failed after: " + RESULTS, failure);
            }
            server.stop(false);
        });
    }

    private static void run(MinecraftServer server) throws Exception {
        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
        HeraldStateStore state = GoldClaimMod.heraldState();
        require(catalog != null && state != null, "Collection catalog/state not ready");
        StringBuilder counts = new StringBuilder("COUNTS:");
        for (String category : CollectionCatalog.CATEGORIES) {
            counts.append(' ').append(category).append('=').append(catalog.entries(category).size());
        }
        pass(counts.toString());

        ServerWorld overworld = server.getOverworld();
        ServerWorld pvp = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, new Identifier("multiworld:pvp")));
        require(pvp != null, "multiworld:pvp was not created");
        List<CollectionCatalog.Entry> plushies = catalog.entries(CollectionCatalog.PLUSHIES);
        List<CollectionCatalog.Entry> neons = catalog.entries(CollectionCatalog.NEONS);
        List<CollectionCatalog.Entry> artifacts = catalog.entries(CollectionCatalog.ARTIFACTS);
        require(!plushies.isEmpty() && neons.size() >= 6 && artifacts.size() >= 3, "Catalog mods missing on smoke server");

        ServerPlayerEntity taker = player(server, overworld, "Taker");
        UUID id = taker.getUuid();
        SimpleInventory chest = new SimpleInventory(54);
        GenericContainerScreenHandler menu = menu(taker, chest);

        CollectionCatalog.Entry plush = plushies.get(0);
        chest.setStack(0, plushie(plush.id()));
        menu.onSlotClick(0, 0, SlotActionType.PICKUP, taker);
        require(chest.getStack(0).isEmpty() && !menu.getCursorStack().isEmpty(), "Plushie click-take did not move");
        require(owned(state, id, plush), "Plushie click-take was not credited");
        menu.setCursorStack(ItemStack.EMPTY);
        pass("chest click-take plushie " + plush.id() + " credited");

        int neonBefore = state.counter("neonSigns");
        CollectionCatalog.Entry neon = neons.get(0);
        chest.setStack(1, item(neon.id()));
        menu.onSlotClick(1, 0, SlotActionType.QUICK_MOVE, taker);
        require(chest.getStack(1).isEmpty(), "Neon shift-click did not move");
        require(owned(state, id, neon), "Neon shift-click was not credited");
        require(state.counter("neonSigns") == neonBefore + 1, "neonSigns counter did not increment once");
        pass("chest shift-click neon " + neon.id() + " credited, neonSigns +1");

        int creditsBefore = state.collection(id).size();
        chest.setStack(2, item(neon.id()));
        menu.onSlotClick(2, 0, SlotActionType.QUICK_MOVE, taker);
        chest.setStack(3, item(neon.id()));
        menu.onSlotClick(3, 0, SlotActionType.PICKUP, taker);
        menu.setCursorStack(ItemStack.EMPTY);
        require(state.collection(id).size() == creditsBefore, "Repeat take added a credit");
        require(state.counter("neonSigns") == neonBefore + 1, "Repeat take incremented neonSigns");
        pass("repeat neon takes (shift-click + click) credit once, counter unchanged");

        CollectionCatalog.Entry artifact = artifacts.get(0);
        taker.getInventory().main.set(4, ItemStack.EMPTY);
        chest.setStack(4, item(artifact.id()));
        menu.onSlotClick(4, 4, SlotActionType.SWAP, taker);
        require(owned(state, id, artifact), "Artifact hotbar-swap take was not credited");
        pass("chest hotbar-swap artifact " + artifact.id() + " credited");

        CollectionCatalog.Entry ownNeon = neons.get(1);
        taker.getInventory().main.set(10, item(ownNeon.id()));
        int ownSlot = slotOf(menu, taker.getInventory(), 10);
        menu.onSlotClick(ownSlot, 0, SlotActionType.PICKUP, taker);
        menu.onSlotClick(ownSlot, 0, SlotActionType.PICKUP, taker);
        menu.onSlotClick(ownSlot, 0, SlotActionType.QUICK_MOVE, taker);
        require(!owned(state, id, ownNeon), "Clicking own inventory slot credited");
        pass("own inventory slot clicks never credit");

        CollectionCatalog.Entry gift = neons.get(2);
        require(taker.getInventory().insertStack(item(gift.id())), "Gift delivery failed");
        require(owned(state, id, gift), "insertStack delivery (pickup/gift/mail/sales) was not credited");
        pass("insertStack delivery (ground pickup, gift, mailbox, Gang Sales) credited");

        ServerPlayerEntity target = player(server, overworld, "GiveTarget");
        online(server, target);
        CollectionCatalog.Entry consoleGive = neons.get(6);
        CollectionCatalog.Entry selfGive = neons.get(7);
        server.getCommandManager().executeWithPrefix(server.getCommandSource(), "give GiveTarget " + consoleGive.id());
        server.getCommandManager().executeWithPrefix(target.getCommandSource().withLevel(4), "give @s " + selfGive.id());
        server.getCommandManager().executeWithPrefix(server.getCommandSource(),
            "execute as GiveTarget run give @s " + neons.get(8).id());
        require(holds(target.getInventory(), consoleGive.id()) && holds(target.getInventory(), selfGive.id())
            && holds(target.getInventory(), neons.get(8).id()), "/give did not deliver the items");
        require(state.collection(target.getUuid()).isEmpty(), "/give lit a Collection Log slot");
        require(target.getInventory().insertStack(item(neons.get(9).id())) && owned(state, target.getUuid(), neons.get(9)),
            "Credit stayed suppressed after the /give command finished");
        pass("/give (console, op self-give, execute-as) delivers but never lights a slot; normal delivery after still credits");

        ServerPlayerEntity giver = player(server, overworld, "Giver");
        CollectionCatalog.Entry traded = neons.get(3);
        require(giver.getInventory().insertStack(item(traded.id())), "Giver delivery failed");
        int giverSlot = -1;
        for (int slot = 0; slot < giver.getInventory().main.size(); slot++) {
            if (Registries.ITEM.getId(giver.getInventory().main.get(slot).getItem()).toString().equals(traded.id())) {
                giverSlot = slot;
            }
        }
        SimpleInventory tradeChest = new SimpleInventory(54);
        GenericContainerScreenHandler giverMenu = menu(giver, tradeChest);
        giverMenu.onSlotClick(slotOf(giverMenu, giver.getInventory(), giverSlot), 0, SlotActionType.QUICK_MOVE, giver);
        require(!tradeChest.isEmpty(), "Giver could not deposit into trade chest");
        GenericContainerScreenHandler receiverMenu = menu(taker, tradeChest);
        int deposited = firstFilled(tradeChest);
        receiverMenu.onSlotClick(deposited, 0, SlotActionType.QUICK_MOVE, taker);
        require(owned(state, giver.getUuid(), traded), "Giver lost their slot after trading");
        require(owned(state, id, traded), "Trade-via-chest did not light receiver's slot");
        pass("trade-via-chest: receiver lit, giver stays lit");

        ServerPlayerEntity creative = player(server, overworld, "Creative");
        creative.getAbilities().creativeMode = true;
        SimpleInventory creativeChest = new SimpleInventory(54);
        GenericContainerScreenHandler creativeMenu = menu(creative, creativeChest);
        creativeChest.setStack(0, item(neons.get(4).id()));
        creativeMenu.onSlotClick(0, 0, SlotActionType.QUICK_MOVE, creative);
        creative.getInventory().insertStack(plushie(plush.id()));
        require(state.collection(creative.getUuid()).isEmpty(), "Creative player was credited");
        pass("creative: chest take + insertStack never credit");

        ServerPlayerEntity fighter = player(server, pvp, "Fighter");
        SimpleInventory pvpChest = new SimpleInventory(54);
        GenericContainerScreenHandler pvpMenu = menu(fighter, pvpChest);
        pvpChest.setStack(0, item(neons.get(5).id()));
        pvpMenu.onSlotClick(0, 0, SlotActionType.QUICK_MOVE, fighter);
        fighter.getInventory().insertStack(plushie(plush.id()));
        require(state.collection(fighter.getUuid()).isEmpty(), "PvP world player was credited");
        pass("multiworld:pvp: chest take + insertStack never credit");

        bossChecks(server, state, overworld);
        releaseChecks(server, state, catalog, overworld);
        bookChecks(server, state, overworld);
    }

    private static void bossChecks(MinecraftServer server, HeraldStateStore state, ServerWorld world) {
        String wither = CollectionCatalog.key(CollectionCatalog.BOSSES, "minecraft:wither");
        ServerPlayerEntity slayer = player(server, world, "Slayer");
        killWither(world, slayer);
        require(state.collection(slayer.getUuid()).contains(wither), "Survival Wither kill did not light the Bosses entry");
        pass("survival boss kill lights the Bosses entry");

        ServerPlayerEntity cheater = player(server, world, "CreativeSlayer");
        cheater.getAbilities().creativeMode = true;
        killWither(world, cheater);
        require(state.collection(cheater.getUuid()).isEmpty(), "Creative boss kill was credited");
        pass("creative boss kill never lights the log");

        ServerPlayerEntity veteran = player(server, world, "Veteran");
        BossHallOfFame.history(veteran).record(veteran.getUuid(), "botania:doppleganger/hard");
        BossHallOfFame.history(veteran).record(veteran.getUuid(), "brutalbosses/brutalbosses:gangs_rsw_enderman");
        RecordingPipeline.record(new RecordingPipeline.PlayerJoin(veteran, false, System.currentTimeMillis()), false);
        Set<String> seeded = state.collection(veteran.getUuid());
        require(seeded.contains(CollectionCatalog.key(CollectionCatalog.BOSSES, BossHallOfFame.GAIA_II_ENTRY)),
            "Hall of Fame Gaia II kill was not seeded into Guardian of Gaia II on join");
        require(!seeded.contains(CollectionCatalog.key(CollectionCatalog.BOSSES, "botania:doppleganger")),
            "Gaia II history lit the base Guardian of Gaia entry");
        require(seeded.contains(CollectionCatalog.key(CollectionCatalog.BOSSES, "minecraft:enderman#brutalbosses:gangs_rsw_enderman")),
            "RSW Uzsahe history was not seeded on join");
        int seededSize = seeded.size();
        RecordingPipeline.record(new RecordingPipeline.PlayerJoin(veteran, false, System.currentTimeMillis()), false);
        require(state.collection(veteran.getUuid()).size() == seededSize, "Rejoin re-seeded or changed boss entries");
        pass("Hall of Fame history seeds Guardian of Gaia II (not base Gaia) and RSW Uzsahe on join; rejoin is idempotent");

        int bossKills = state.counter("bossKills");
        ServerPlayerEntity brute = player(server, world, "BruteSlayer");
        killBrutal(world, brute, EntityType.ZOMBIE, "brutalbosses:zombieboss");
        String corvin = CollectionCatalog.key(CollectionCatalog.BOSSES, "minecraft:zombie#brutalbosses:zombieboss");
        require(state.collection(brute.getUuid()).contains(corvin), "Brutal Bosses zombieboss kill did not light Corvin");
        require(state.counter("bossKills") == bossKills + 1, "Brutal kill was not counted for the recap");
        killBrutal(world, brute, EntityType.ENDERMAN, "brutalbosses:gangs_rsw_enderman");
        require(state.collection(brute.getUuid()).contains(
            CollectionCatalog.key(CollectionCatalog.BOSSES, "minecraft:enderman#brutalbosses:gangs_rsw_enderman")),
            "RSW Uzsahe kill did not light its own entry");
        require(!state.collection(brute.getUuid()).contains(
            CollectionCatalog.key(CollectionCatalog.BOSSES, "minecraft:vindicator#brutalbosses:endervindicatorboss")),
            "RSW Uzsahe kill lit the stock Uzsahe entry");
        pass("Brutal Bosses kills light their own entries (Corvin, RSW Uzsahe kept apart from stock Uzsahe) and count");

        ServerPlayerEntity warden = player(server, world, "WardenSlayer");
        int beforeWarden = state.counter("bossKills");
        killEntity(world, warden, EntityType.WARDEN);
        require(state.collection(warden.getUuid()).contains(CollectionCatalog.key(CollectionCatalog.BOSSES, "minecraft:warden")),
            "Survival Warden kill did not light the log-only Warden entry");
        require(state.counter("bossKills") == beforeWarden, "Log-only Warden kill went through the Hall of Fame boss path");
        ServerPlayerEntity creativeWarden = player(server, world, "CreativeWarden");
        creativeWarden.getAbilities().creativeMode = true;
        killEntity(world, creativeWarden, EntityType.WARDEN);
        require(state.collection(creativeWarden.getUuid()).isEmpty(), "Creative Warden kill lit the log");
        pass("log-only Warden: survival kill lights the entry with no Hall of Fame boss post; creative never lights");
    }

    private static void killBrutal(ServerWorld world, ServerPlayerEntity attacker, EntityType<? extends MobEntity> type,
            String bossType) {
        MobEntity mob = type.create(world);
        require(mob != null, "Could not create " + bossType);
        mob.refreshPositionAndAngles(world.getSpawnPos(), 0.0F, 0.0F);
        world.spawnEntity(mob);
        BossType boss = BossTypeManager.instance.bosses.get(new Identifier(bossType));
        require(boss != null, "Brutal Bosses type " + bossType + " is not loaded");
        RswRoamingBosses.promote(mob, boss);
        mob.damage(world.getDamageSources().playerAttack(attacker), 1.0E7F);
        require(mob.isDead(), bossType + " survived the kill");
        mob.discard();
    }

    private static void killEntity(ServerWorld world, ServerPlayerEntity attacker, EntityType<? extends LivingEntity> type) {
        LivingEntity mob = type.create(world);
        require(mob != null, "Could not create " + type);
        mob.refreshPositionAndAngles(world.getSpawnPos(), 0.0F, 0.0F);
        world.spawnEntity(mob);
        mob.damage(world.getDamageSources().playerAttack(attacker), 1.0E7F);
        require(mob.isDead(), type + " survived the kill");
        mob.discard();
    }

    private static void releaseChecks(MinecraftServer server, HeraldStateStore state, CollectionCatalog catalog,
            ServerWorld world) throws Exception {
        require(catalog.entries(CollectionCatalog.BOSSES).size() == 58, "Bosses total is not 58");
        require(catalog.get(CollectionCatalog.BOSSES, BossHallOfFame.GAIA_II_ENTRY) != null
            && catalog.get(CollectionCatalog.BOSSES, "minecraft:warden") != null
            && catalog.get(CollectionCatalog.BOSSES, "deeperdarker:stalker") != null
            && catalog.get(CollectionCatalog.BOSSES, "hybrid_aquatic:karkinos") != null
            && catalog.get(CollectionCatalog.BOSSES, "hybrid_aquatic:shell_beast") != null
            && catalog.get(CollectionCatalog.BOSSES, "minecraft:elder_guardian") == null, "Boss decisions not applied");
        pass("Bosses = 58 with Gaia II, Warden, Stalker, Karkinos, Shell Beast; Elder Guardian absent");

        List<CollectionCatalog.Entry> modPlushies = catalog.entries(CollectionCatalog.PLUSHIES).stream()
            .filter(entry -> !entry.id().startsWith("cobblemon:") && entry.id().contains(":")
                && Registries.ITEM.containsId(new Identifier(entry.id())))
            .toList();
        require(modPlushies.size() >= 6, "Mod plushies are missing from the live catalog");
        List<String> notices = new ArrayList<>();
        ServerPlayerEntity collector = capturing(server, world, "Collector", notices);
        online(server, collector);
        CollectionCatalog.Entry single = modPlushies.get(0);
        require(collector.getInventory().insertStack(item(single.id())) && owned(state, collector.getUuid(), single),
            "Mod plushie " + single.id() + " was not credited");
        RecordingPipeline.flushNotices(server);
        String expected = "Congratulations, your collection log has been updated \u2014 a new entry has been added: "
            + single.name();
        require(notices.size() == 1 && notices.get(0).equals(expected), "Single unlock notice wrong: " + notices);
        pass("mod plushie " + single.id() + " (" + single.name() + ") credited; single notice: " + notices.get(0));

        notices.clear();
        collector.getInventory().insertStack(item(single.id()));
        RecordingPipeline.flushNotices(server);
        require(notices.isEmpty(), "Duplicate plushie sent a notice: " + notices);
        pass("duplicate of an already-lit entry: no notice");

        notices.clear();
        for (int index = 1; index <= 3; index++) collector.getInventory().insertStack(item(modPlushies.get(index).id()));
        RecordingPipeline.flushNotices(server);
        require(notices.size() == 1 && notices.get(0).contains("3 new entries have been added: "),
            "Batch unlock notice wrong: " + notices);
        pass("batch of 3 new entries in one tick: one combined notice: " + notices.get(0));

        List<String> creativeNotices = new ArrayList<>();
        ServerPlayerEntity builder = capturing(server, world, "CreativeCollector", creativeNotices);
        builder.getAbilities().creativeMode = true;
        online(server, builder);
        builder.getInventory().insertStack(item(modPlushies.get(4 % modPlushies.size()).id()));
        server.getCommandManager().executeWithPrefix(server.getCommandSource(),
            "give CreativeCollector " + modPlushies.get(0).id());
        RecordingPipeline.flushNotices(server);
        require(creativeNotices.isEmpty() && state.collection(builder.getUuid()).isEmpty(),
            "Creative or /give lit an entry or sent a notice: " + creativeNotices);
        pass("creative pickup and /give: nothing lit, no notice");

        List<String> overflowNotices = new ArrayList<>();
        ServerPlayerEntity finder = capturing(server, world, "OverflowFinder", overflowNotices);
        online(server, finder);
        require(finder.getInventory().insertStack(CollectionCredit.testReward(item(modPlushies.get(5).id()))),
            "Tagged test reward could not be picked up");
        RecordingPipeline.flushNotices(server);
        require(overflowNotices.isEmpty() && state.collection(finder.getUuid()).isEmpty(),
            "A test-scope reward picked up later lit an entry: " + overflowNotices);
        require(finder.getInventory().insertStack(item(modPlushies.get(5).id()))
            && owned(state, finder.getUuid(), modPlushies.get(5)), "Untagged copy of the same plushie was not credited");
        pass("test-scope reward picked up off the ground by a survival player: nothing lit, no notice; "
            + "a normal copy of the same plushie still lights");

        milestoneChecks(state, catalog);
        recapPreviewCheck(state);
        kitCheck(server, state, world);
    }

    private static void milestoneChecks(HeraldStateStore state, CollectionCatalog catalog) {
        require(!state.markMilestonesSeeded(), "Deploy milestone seeding did not run at boot");
        List<CollectionCatalog.Entry> plushies = catalog.entries(CollectionCatalog.PLUSHIES);
        List<JsonObject> posts = new ArrayList<>();
        WeeklyRecap.Poster capture = (embed, completion) -> {
            posts.add(embed);
            completion.accept(true);
            return true;
        };
        UUID veteran = UUID.randomUUID();
        for (int index = 0; index < 60; index++) state.recordCollection(veteran, plushies.get(index).category(), plushies.get(index).id());
        RecordingPipeline.seedCollectionMilestones(state, catalog, veteran);
        List<String> fired = RecordingPipeline.announce(state, capture, veteran, "Veteran",
            PlayerMilestones.collection(state.collection(veteran), catalog));
        require(fired.isEmpty() && posts.isEmpty(), "Seeded past milestones posted: " + fired);
        pass("existing progress (60 plushies) seeds 10 and 50 silently: zero posts");

        UUID climber = UUID.randomUUID();
        for (int index = 0; index < 9; index++) state.recordCollection(climber, plushies.get(index).category(), plushies.get(index).id());
        RecordingPipeline.seedCollectionMilestones(state, catalog, climber);
        state.recordCollection(climber, plushies.get(9).category(), plushies.get(9).id());
        fired = RecordingPipeline.announce(state, capture, climber, "Climber",
            PlayerMilestones.collection(state.collection(climber), catalog));
        require(fired.size() == 1 && fired.get(0).contains("10 plushies") && posts.size() == 1,
            "10th plushie did not fire exactly one milestone: " + fired);
        fired = RecordingPipeline.announce(state, capture, climber, "Climber",
            PlayerMilestones.collection(state.collection(climber), catalog));
        require(fired.isEmpty() && posts.size() == 1, "Milestone re-fired");
        pass("live 10th plushie fires one milestone post exactly once; re-check silent");
    }

    private static void recapPreviewCheck(HeraldStateStore state) {
        long now = System.currentTimeMillis();
        HeraldStateStore.RecapSnapshot before = state.recapSnapshot(now);
        Long boundary = state.recapBoundary();
        List<String> preview = ChampionshipService.recapPreview(state, now);
        require(!preview.isEmpty() && preview.get(0).startsWith("[Hall of Fame] Recap preview"), "Recap preview empty");
        require(state.recapSnapshot(now).equals(before) && java.util.Objects.equals(boundary, state.recapBoundary()),
            "Recap preview changed recap state");
        pass("recap preview rendered without posting or resetting:\n    " + String.join("\n    ", preview));
    }

    private static void kitCheck(MinecraftServer server, HeraldStateStore state, ServerWorld world) {
        List<String> messages = new ArrayList<>();
        ServerPlayerEntity claimer = capturing(server, world, "KitClaimer", messages);
        try {
            online(server, claimer);
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
        KitService service = new KitService();
        service.initialize(server);
        service.join(claimer);
        var scoreboard = server.getScoreboard();
        scoreboard.getPlayerScore("KitClaimer", scoreboard.getNullableObjective("gangs_cycle_start"))
            .setScore((int)(System.currentTimeMillis() / 1000 - 22L * 86400L));
        require(service.claim(claimer.getCommandSource(), 0) == 1, "Weekly kit claim failed: " + messages);
        require(!claimer.getInventory().isEmpty(), "Kit delivered nothing");
        require(state.kitStreak(claimer.getUuid()).length() == 1, "Kit claim did not start a streak");
        RecordingPipeline.flushNotices(server);
        long notices = messages.stream().filter(message -> message.startsWith("Congratulations")).count();
        require(notices <= 1, "Kit flooded unlock notices: " + messages);
        require(service.claim(claimer.getCommandSource(), 0) == 0, "Duplicate kit claim accepted");
        require(state.kitStreak(claimer.getUuid()).length() == 1, "Duplicate claim changed the streak");
        pass("weekly kit claim delivers, streak = 1 (no milestone below 4 weeks), " + notices
            + " combined unlock notice, duplicate refused");
    }

    private static ServerPlayerEntity capturing(MinecraftServer server, ServerWorld world, String name, List<String> sink) {
        var player = new ServerPlayerEntity(server, world, new GameProfile(UUID.randomUUID(), name)) {
            @Override public void sendMessage(Text text, boolean overlay) {
                sink.add(text.getString());
            }
        };
        player.networkHandler = new ServerPlayNetworkHandler(server, new ClientConnection(NetworkSide.SERVERBOUND), player);
        return player;
    }

    // ---- Holiday Drop Championship in test scope: runs across ticks after the synchronous checks ----

    private static ChampionshipService championship() throws Exception {
        Field field = GoldClaimMod.class.getDeclaredField("championshipService");
        field.setAccessible(true);
        return (ChampionshipService) field.get(GoldClaimMod.getInstance());
    }

    private static void startChampionship(MinecraftServer server) throws Exception {
        contestant = player(server, server.getOverworld(), "Contestant");
        online(server, contestant);
        ChampionshipService service = championship();
        require(service.real.store.session == null, "Real championship already has a session on the smoke world");
        require(server.getCommandManager().executeWithPrefix(server.getCommandSource(), "event test start lead 1") == 1,
            "/event test start failed");
        require(service.test.store.session != null && service.test.store.session.state == ChampionshipService.State.RUNNING,
            "Test championship did not start");
        pass("Holiday Drop Championship: /event test start lead 1 started a TEST session (30 s drops)");
    }

    private static boolean championshipDone(MinecraftServer server) throws Exception {
        ChampionshipService service = championship();
        ChampionshipService.Session session = service.test.store.session;
        if (session.state == ChampionshipService.State.RUNNING) {
            contestant.getInventory().clear();
            return false;
        }
        require(session.state == ChampionshipService.State.COMPLETED && session.dropsFired == ChampionshipService.DROPS,
            "Test championship ended as " + session.state + " after " + session.dropsFired + " drops");
        ChampionshipService.Standing standing = service.test.store.players.values().stream()
            .filter(entry -> "Contestant".equals(entry.name)).findFirst().orElse(null);
        require(standing != null && standing.drops == ChampionshipService.DROPS && standing.points > 0,
            "Contestant was not scored for every test drop");
        require(service.real.store.session == null && service.real.store.players.isEmpty(),
            "Test championship touched the real scope");
        int lit = GoldClaimMod.heraldState().collection(contestant.getUuid()).size();
        require(lit == 0, "Test championship drops lit " + lit + " Collection Log entries");
        pass("Holiday Drop Championship TEST completed " + session.dropsFired + "/" + ChampionshipService.DROPS
            + " drops; Contestant scored " + standing.points + " points over " + standing.drops
            + " drops; real scope untouched; test drops lit 0 log entries");
        return true;
    }

    private static void killWither(ServerWorld world, ServerPlayerEntity attacker) {
        WitherEntity wither = EntityType.WITHER.create(world);
        require(wither != null, "Could not create Wither");
        wither.refreshPositionAndAngles(world.getSpawnPos(), 0.0F, 0.0F);
        world.spawnEntity(wither);
        wither.damage(world.getDamageSources().playerAttack(attacker), 5000.0F);
        require(wither.isDead(), "Wither survived the kill");
        wither.discard();
    }

    private static void bookChecks(MinecraftServer server, HeraldStateStore state, ServerWorld world) throws Exception {
        ServerPlayerEntity owner = player(server, world, "BookOwner");
        online(server, owner);
        CollectionLogBook.join(owner);
        CollectionLogBook.join(owner);
        require(books(owner.getInventory()) == 1, "Join did not grant exactly one book");
        UUID firstInstance = state.bookInstance(owner.getUuid());
        pass("first join grants exactly one bound book; rejoin grants none");

        require(CollectionLogBook.summon(owner), "Summon while carried failed");
        UUID rebound = state.bookInstance(owner.getUuid());
        require(books(owner.getInventory()) == 1 && !firstInstance.equals(rebound)
            && CollectionLogBook.status(owner.getInventory().getStack(bookSlot(owner.getInventory())).getSubNbt(
                CollectionLogBook.TAG), owner.getUuid(), state) == CollectionLogBook.Status.VALID,
            "Summon while carried issued a copy or left the carried book unusable");
        pass("/log while carrying issues no extra copy and rebinds the carried book");
        firstInstance = rebound;

        int carried = bookSlot(owner.getInventory());
        ItemStack book = owner.getInventory().main.get(carried);
        ItemStack clone = book.copy();
        owner.getInventory().main.set(carried + 1 >= 36 ? 0 : carried + 1, clone);
        CollectionLogBook.inventoryCheck(owner, clone);
        require(clone.isEmpty() && books(owner.getInventory()) == 1, "Duplicate in own inventory survived");
        pass("cloned duplicate in own inventory is deleted on inventory tick");

        SimpleInventory stash = new SimpleInventory(54);
        stash.setStack(0, book.copy());
        CollectionLogBook.sweep(owner, menu(owner, stash));
        require(stash.getStack(0).isEmpty(), "Duplicate stashed in chest survived while owner carries current");
        pass("stashed duplicate in a chest crumbles on open while owner carries the book");

        ItemStack moved = owner.getInventory().removeStack(bookSlot(owner.getInventory()));
        owner.getEnderChestInventory().setStack(5, moved);
        require(CollectionLogBook.summon(owner), "Summon from ender chest failed");
        require(books(owner.getInventory()) == 1 && books(owner.getEnderChestInventory()) == 0,
            "Ender chest recall duplicated the book");
        pass("/log recalls the book from ender chest without a new copy");
        firstInstance = state.bookInstance(owner.getUuid());

        ItemStack left = owner.getInventory().removeStack(bookSlot(owner.getInventory()));
        SimpleInventory leftBehind = new SimpleInventory(54);
        leftBehind.setStack(0, left);
        require(CollectionLogBook.summon(owner), "Lost-book reissue failed");
        UUID second = state.bookInstance(owner.getUuid());
        require(!firstInstance.equals(second) && books(owner.getInventory()) == 1, "Lost book was not reissued once");
        ServerPlayerEntity looter = player(server, world, "Looter");
        CollectionLogBook.sweep(looter, menu(looter, leftBehind));
        require(leftBehind.getStack(0).isEmpty(), "Old copy left behind survived reissue");
        pass("lost/left-behind book: /log reissues one, the old copy crumbles when its chest opens");

        ItemStack staleInHand = book.copy();
        CollectionLogBook.use(looter, staleInHand);
        require(staleInHand.isEmpty(), "Stale copy used by another player did not crumble");
        pass("stale copy crumbles on use");

        ItemStack current = owner.getInventory().getStack(bookSlot(owner.getInventory()));
        owner.getInventory().main.set(bookSlot(owner.getInventory()) == 20 ? 21 : 20, current.copy());
        owner.getEnderChestInventory().setStack(3, current.copy());
        SimpleInventory copyChest = new SimpleInventory(54);
        copyChest.setStack(7, current.copy());
        int opensBefore = CollectionLogCommand.opened;
        for (String alias : CollectionLogCommand.aliases()) {
            require(server.getCommandManager().executeWithPrefix(owner.getCommandSource(), alias) == 1,
                "/" + alias + " failed to summon");
            require(books(owner.getInventory()) == 1 && books(owner.getEnderChestInventory()) == 0,
                "/" + alias + " left more than one copy with the player");
        }
        ItemStack usable = owner.getInventory().getStack(bookSlot(owner.getInventory()));
        require(CollectionLogBook.status(usable.getSubNbt(CollectionLogBook.TAG), owner.getUuid(), state)
            == CollectionLogBook.Status.VALID, "Summoned book is not usable");
        require(CollectionLogBook.status(copyChest.getStack(7).getSubNbt(CollectionLogBook.TAG), owner.getUuid(), state)
            == CollectionLogBook.Status.STALE, "Chest copy stayed usable after /log");
        CollectionLogBook.sweep(owner, menu(owner, copyChest));
        require(copyChest.getStack(7).isEmpty(), "Chest copy survived being opened after /log");
        require(CollectionLogCommand.opened == opensBefore && owner.currentScreenHandler == owner.playerScreenHandler,
            "/log or /collection opened the log");
        CollectionLogBook.use(owner, usable);
        require(CollectionLogCommand.opened == opensBefore + 1, "Right-clicking the summoned book did not open the log");
        pass("/log and /collection only summon: copies in inventory + ender chest deleted, chest copy dead and "
            + "crumbles on open, exactly one usable book, no GUI; right-click opens it");

        UUID beforeCooldown = state.bookInstance(owner.getUuid());
        owner.getInventory().removeStack(bookSlot(owner.getInventory()));
        require(!CollectionLogBook.summon(owner) && books(owner.getInventory()) == 0
            && beforeCooldown.equals(state.bookInstance(owner.getUuid())), "Reissue cooldown did not hold");
        pass("rapid repeat reissue blocked by cooldown (no spam copies)");

        for (int slot = 0; slot < owner.getInventory().main.size(); slot++) {
            owner.getInventory().main.set(slot, item("minecraft:dirt"));
        }
        require(!CollectionLogBook.summon(owner), "Full inventory summon reported success");
        pass("full inventory: /log refuses instead of dropping a copy");
    }

    private static void online(MinecraftServer server, ServerPlayerEntity player) throws Exception {
        PlayerManager manager = server.getPlayerManager();
        manager.getPlayerList().add(player);
        for (Field field : PlayerManager.class.getDeclaredFields()) {
            if (!Map.class.isAssignableFrom(field.getType())) continue;
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<Object, Object> map = (Map<Object, Object>) field.get(manager);
            map.put(player.getUuid(), player);
            if (manager.getPlayer(player.getUuid()) == player) return;
            map.remove(player.getUuid());
        }
        throw new IllegalStateException("Could not register fake player as online");
    }

    private static ServerPlayerEntity player(MinecraftServer server, ServerWorld world, String name) {
        var player = new ServerPlayerEntity(server, world, new GameProfile(UUID.randomUUID(), name));
        player.networkHandler = new ServerPlayNetworkHandler(server, new ClientConnection(NetworkSide.SERVERBOUND), player);
        return player;
    }

    private static GenericContainerScreenHandler menu(ServerPlayerEntity player, SimpleInventory chest) {
        return new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X6, 77, player.getInventory(), chest, 6);
    }

    private static int slotOf(GenericContainerScreenHandler menu, Inventory inventory, int index) {
        for (int slot = 0; slot < menu.slots.size(); slot++) {
            if (menu.slots.get(slot).inventory == inventory && menu.slots.get(slot).getIndex() == index) return slot;
        }
        throw new IllegalStateException("No menu slot for inventory index " + index);
    }

    private static int firstFilled(Inventory inventory) {
        for (int slot = 0; slot < inventory.size(); slot++) if (!inventory.getStack(slot).isEmpty()) return slot;
        return -1;
    }

    private static ItemStack item(String id) {
        ItemStack stack = new ItemStack(Registries.ITEM.get(new Identifier(id)));
        require(!stack.isEmpty(), "Missing item " + id);
        return stack;
    }

    private static ItemStack plushie(String id) {
        ItemStack stack = item(ChampionshipService.PLUSHIE);
        NbtCompound plushie = new NbtCompound();
        plushie.putString("Id", id);
        stack.setSubNbt("Plushie", plushie);
        return stack;
    }

    private static boolean owned(HeraldStateStore state, UUID player, CollectionCatalog.Entry entry) {
        return state.collection(player).contains(entry.category() + ":" + entry.id());
    }

    private static boolean holds(Inventory inventory, String id) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (Registries.ITEM.getId(inventory.getStack(slot).getItem()).toString().equals(id)) return true;
        }
        return false;
    }

    private static int books(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.size(); slot++) if (CollectionLogBook.isLog(inventory.getStack(slot))) count++;
        return count;
    }

    private static int bookSlot(Inventory inventory) {
        for (int slot = 0; slot < inventory.size(); slot++) if (CollectionLogBook.isLog(inventory.getStack(slot))) return slot;
        throw new IllegalStateException("No book carried");
    }

    private static void pass(String line) {
        RESULTS.add("PASS " + line);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
