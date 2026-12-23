package com.elysium.goldclaim;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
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
    private static boolean done;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (done) return;
            done = true;
            try {
                run(server);
                Files.writeString(Path.of("collection-smoke-passed.txt"), String.join("\n", RESULTS) + "\n");
            } catch (Exception failure) {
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
        RecordingPipeline.record(new RecordingPipeline.PlayerJoin(veteran, false, System.currentTimeMillis()), false);
        require(state.collection(veteran.getUuid()).contains(
            CollectionCatalog.key(CollectionCatalog.BOSSES, "botania:doppleganger")),
            "Pre-release Hall of Fame kill was not backfilled on join");
        pass("pre-release Hall of Fame kills (incl. Gaia hard) backfill into the log on join");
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
