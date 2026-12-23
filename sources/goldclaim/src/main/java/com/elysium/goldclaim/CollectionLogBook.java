package com.elysium.goldclaim;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/**
 * The Collection Log book is a key, not storage: log data lives server-side. Each book carries its owner and
 * a random instance id; the server remembers one current instance per player. Only that instance, held by its
 * owner, opens the log. Every other copy is inert and is deleted when used, ticked in a player inventory, or
 * seen in an opened container. Copies inside unloaded chunks cannot be reached without force-loading, so they
 * stay inert until their container is next opened or picked up.
 */
final class CollectionLogBook {
    static final Identifier ID = new Identifier("goldclaim", "collection_log");
    static final String TAG = "GoldClaimCollectionLog";
    static final String NAME = "Collection Log";
    static final long SUMMON_COOLDOWN_MILLIS = 5_000;

    enum Status { NOT_A_LOG, VALID, OTHER_OWNER, STALE }
    enum Summon { ALREADY_CARRIED, MOVE_FROM_ENDER_CHEST, ISSUE, COOLDOWN, INVENTORY_FULL }

    private static final Map<UUID, Long> LAST_ISSUE = new ConcurrentHashMap<>();
    private static Item item;

    private CollectionLogBook() {}

    static void register() {
        item = Registry.register(Registries.ITEM, ID,
            new CollectionLogItem(new Item.Settings().maxCount(1).fireproof().rarity(Rarity.EPIC)));
    }

    static boolean isLog(ItemStack stack) {
        return item != null && stack.isOf(item);
    }

    static Status status(NbtCompound tag, UUID holder, HeraldStateStore state) {
        if (tag == null || !tag.containsUuid("Owner") || !tag.containsUuid("Instance")) return Status.NOT_A_LOG;
        UUID owner = tag.getUuid("Owner");
        if (!tag.getUuid("Instance").equals(state.bookInstance(owner))) return Status.STALE;
        return owner.equals(holder) ? Status.VALID : Status.OTHER_OWNER;
    }

    static Summon plan(boolean carried, boolean inEnderChest, boolean hasRoom, boolean coolingDown) {
        if (carried) return Summon.ALREADY_CARRIED;
        if (!hasRoom) return Summon.INVENTORY_FULL;
        if (inEnderChest) return Summon.MOVE_FROM_ENDER_CHEST;
        return coolingDown ? Summon.COOLDOWN : Summon.ISSUE;
    }

    private static ItemStack create(ServerPlayerEntity owner, UUID instance) {
        ItemStack stack = new ItemStack(item);
        NbtCompound tag = new NbtCompound();
        tag.putUuid("Owner", owner.getUuid());
        tag.putString("OwnerName", owner.getGameProfile().getName());
        tag.putUuid("Instance", instance);
        stack.setSubNbt(TAG, tag);
        return stack;
    }

    /** First join (or first join after this update) grants the book once. */
    static void join(ServerPlayerEntity player) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (state == null || item == null) return;
        sweep(player.getInventory(), state, null);
        sweep(player.getEnderChestInventory(), state, null);
        if (state.bookInstance(player.getUuid()) == null) {
            if (player.getInventory().getEmptySlot() < 0) {
                player.sendMessage(Text.literal("[Collection Log] Make room in your inventory, then use /log "
                    + "to receive your Collection Log.").formatted(Formatting.GOLD), false);
                return;
            }
            player.getInventory().insertStack(create(player, state.issueBook(player.getUuid())));
        }
    }

    /**
     * /log and /collection: brings the player's book to them and never opens the log. Every summon binds the
     * delivered book to a fresh instance, so every other copy anywhere (chests, unloaded chunks, other players)
     * goes stale at once; copies in the player's inventory, cursor, and ender chest are deleted immediately.
     */
    static boolean summon(ServerPlayerEntity player) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (state == null || item == null) return false;
        UUID owner = player.getUuid();
        sweep(player.getInventory(), state, null);
        sweep(player.getEnderChestInventory(), state, null);
        int carriedSlot = findCurrent(player.getInventory(), owner, state);
        int enderSlot = findCurrent(player.getEnderChestInventory(), owner, state);
        long now = System.currentTimeMillis();
        boolean cooling = now - LAST_ISSUE.getOrDefault(owner, Long.MIN_VALUE / 2) < SUMMON_COOLDOWN_MILLIS;
        Summon plan = plan(carriedSlot >= 0, enderSlot >= 0, player.getInventory().getEmptySlot() >= 0, cooling);
        switch (plan) {
            case ALREADY_CARRIED -> {
                ItemStack kept = player.getInventory().getStack(carriedSlot);
                rebind(kept, state.issueBook(owner));
                purge(player);
                player.sendMessage(Text.literal("[Collection Log] Your Collection Log is with you. Right-click it "
                    + "to open.").formatted(Formatting.GOLD), false);
                return true;
            }
            case INVENTORY_FULL -> {
                player.sendMessage(Text.literal("[Collection Log] Your inventory is full. Free a slot and try "
                    + "again.").formatted(Formatting.RED), false);
                return false;
            }
            case MOVE_FROM_ENDER_CHEST -> {
                ItemStack moved = player.getEnderChestInventory().removeStack(enderSlot);
                player.getEnderChestInventory().markDirty();
                rebind(moved, state.issueBook(owner));
                player.getInventory().insertStack(moved);
                purge(player);
                player.sendMessage(Text.literal("[Collection Log] Your Collection Log returns from your ender "
                    + "chest. Right-click it to open.").formatted(Formatting.GOLD), false);
                return true;
            }
            case COOLDOWN -> {
                player.sendMessage(Text.literal("[Collection Log] Your Collection Log is still on its way. "
                    + "Try again in a few seconds.").formatted(Formatting.GRAY), false);
                return false;
            }
            default -> {
                boolean replaced = state.bookInstance(owner) != null;
                player.getInventory().insertStack(create(player, state.issueBook(owner)));
                LAST_ISSUE.put(owner, now);
                purge(player);
                player.sendMessage(Text.literal(replaced
                    ? "[Collection Log] Your Collection Log flies to you. The copy you left behind has crumbled."
                    : "[Collection Log] Your Collection Log is bound to you.").formatted(Formatting.GOLD), false);
                return true;
            }
        }
    }

    private static void rebind(ItemStack stack, UUID instance) {
        stack.getOrCreateSubNbt(TAG).putUuid("Instance", instance);
    }

    /** Deletes every copy of the owner's book (and every inert book) the player holds, except the current one. */
    private static void purge(ServerPlayerEntity player) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        UUID owner = player.getUuid();
        int keptSlot = findCurrent(player.getInventory(), owner, state);
        ItemStack kept = keptSlot >= 0 ? player.getInventory().getStack(keptSlot) : ItemStack.EMPTY;
        for (Inventory inventory : new Inventory[] {player.getInventory(), player.getEnderChestInventory()}) {
            boolean changed = false;
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (stack != kept && isLog(stack) && (ownedBy(stack, owner) || isInert(stack, state, null))) {
                    inventory.setStack(slot, ItemStack.EMPTY);
                    changed = true;
                }
            }
            if (changed) inventory.markDirty();
        }
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        if (cursor != kept && isLog(cursor) && (ownedBy(cursor, owner) || isInert(cursor, state, null))) {
            player.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
        }
        player.currentScreenHandler.sendContentUpdates();
    }

    private static boolean ownedBy(ItemStack stack, UUID owner) {
        NbtCompound tag = stack.getSubNbt(TAG);
        return tag != null && tag.containsUuid("Owner") && owner.equals(tag.getUuid("Owner"));
    }

    static void use(ServerPlayerEntity player, ItemStack stack) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (state == null) return;
        switch (status(stack.getSubNbt(TAG), player.getUuid(), state)) {
            case VALID -> CollectionLogCommand.open(player);
            case OTHER_OWNER -> player.sendMessage(Text.literal("[Collection Log] This log is bound to "
                + stack.getSubNbt(TAG).getString("OwnerName") + ".").formatted(Formatting.RED), true);
            case STALE, NOT_A_LOG -> {
                stack.setCount(0);
                player.sendMessage(Text.literal("[Collection Log] This old copy crumbles to dust. Use /log to "
                    + "summon your current one.").formatted(Formatting.GRAY), false);
            }
        }
    }

    /** Removes inert copies and extra copies of a current instance from a player's own inventory. */
    static void inventoryCheck(ServerPlayerEntity player, ItemStack stack) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (state == null) return;
        Status status = status(stack.getSubNbt(TAG), player.getUuid(), state);
        if (status == Status.STALE || status == Status.NOT_A_LOG) {
            stack.setCount(0);
            return;
        }
        Inventory inventory = player.getInventory();
        UUID instance = stack.getSubNbt(TAG).getUuid("Instance");
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack other = inventory.getStack(slot);
            if (other == stack) return;
            if (isLog(other) && other.getSubNbt(TAG) != null && other.getSubNbt(TAG).containsUuid("Instance")
                    && instance.equals(other.getSubNbt(TAG).getUuid("Instance"))) {
                stack.setCount(0);
                return;
            }
        }
    }

    /** Called when any container screen opens; deletes inert copies and duplicates of carried books. */
    static void sweep(ServerPlayerEntity viewer, ScreenHandler handler) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (state == null || item == null) return;
        boolean changed = false;
        for (Slot slot : handler.slots) {
            if (slot.inventory instanceof PlayerInventory) continue;
            ItemStack stack = slot.getStack();
            if (!isLog(stack)) continue;
            if (isInert(stack, state, viewer)) {
                slot.setStackNoCallbacks(ItemStack.EMPTY);
                slot.inventory.markDirty();
                changed = true;
            }
        }
        if (changed) handler.sendContentUpdates();
    }

    private static int sweep(Inventory inventory, HeraldStateStore state, ServerPlayerEntity ignored) {
        int removed = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (isLog(stack) && isInert(stack, state, null)) {
                inventory.setStack(slot, ItemStack.EMPTY);
                removed++;
            }
        }
        if (removed > 0) inventory.markDirty();
        return removed;
    }

    /** Inert: not current, or a stored duplicate of a current book its online owner already carries. */
    private static boolean isInert(ItemStack stack, HeraldStateStore state, ServerPlayerEntity viewer) {
        Status status = status(stack.getSubNbt(TAG), null, state);
        if (status == Status.STALE || status == Status.NOT_A_LOG) return true;
        if (viewer == null) return false;
        UUID owner = stack.getSubNbt(TAG).getUuid("Owner");
        ServerPlayerEntity online = viewer.getServer().getPlayerManager().getPlayer(owner);
        return online != null && findCurrent(online.getInventory(), owner, state) >= 0;
    }

    private static int findCurrent(Inventory inventory, UUID owner, HeraldStateStore state) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (isLog(stack) && status(stack.getSubNbt(TAG), owner, state) == Status.VALID) return slot;
        }
        return -1;
    }
}
