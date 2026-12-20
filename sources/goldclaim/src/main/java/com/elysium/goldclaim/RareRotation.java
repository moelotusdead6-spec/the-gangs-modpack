package com.elysium.goldclaim;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class RareRotation {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/RareRotation");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String NEON_NAMESPACE = "neon-wall-wonders-gwbzt3mk";
    private static final int PAGE_SIZE = 45;
    private static RareRotation current;

    enum Pool {
        NEONS("neons", "Neon Signs", 2, List.of(new Identifier(NEON_NAMESPACE, "neon_space_visor"),
            new Identifier(NEON_NAMESPACE, "neon_maze_ghost")));

        final String key;
        final String label;
        final int limit;
        final List<Identifier> initial;

        Pool(String key, String label, int limit, List<Identifier> initial) {
            this.key = key;
            this.label = label;
            this.limit = limit;
            this.initial = initial;
        }

        List<Identifier> items() {
            return Registries.ITEM.getIds().stream().filter(this::includes).sorted().toList();
        }

        boolean includes(Identifier id) {
            return id != null && switch (this) {
                case NEONS -> id.getNamespace().equals(NEON_NAMESPACE) && id.getPath().startsWith("neon_");
            };
        }
    }

    private final Path file;
    private EnumMap<Pool, List<Identifier>> selection;

    RareRotation(Path file) throws IOException {
        this.file = file;
        this.selection = new EnumMap<>(Pool.class);
        for (Pool pool : Pool.values()) selection.put(pool, pool.initial);
        if (Files.notExists(file)) {
            write(selection);
        } else {
            var root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            for (Pool pool : Pool.values()) {
                var values = root.getAsJsonArray(pool.key);
                if (values == null) throw new IOException("Missing pool: " + pool.key);
                var ids = new ArrayList<Identifier>();
                for (var value : values) {
                    Identifier id = value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                        ? Identifier.tryParse(value.getAsString()) : null;
                    if (!pool.includes(id) || ids.contains(id) || ids.size() >= pool.limit) {
                        throw new IOException("Invalid selection for " + pool.key);
                    }
                    ids.add(id);
                }
                selection.put(pool, List.copyOf(ids));
            }
        }
        for (Pool pool : Pool.values()) {
            for (var id : selection.get(pool)) {
                if (!Registries.ITEM.containsId(id)) LOGGER.warn("Active rare {} is not installed; it will not roll.", id);
            }
        }
    }

    void toggle(Pool pool, Identifier id) throws IOException {
        if (!pool.includes(id)) throw new IllegalArgumentException("That item is not in " + pool.label + ".");
        var next = new ArrayList<>(selection.get(pool));
        if (!next.remove(id)) {
            if (!Registries.ITEM.containsId(id)) throw new IllegalArgumentException("That rare is not installed.");
            if (next.size() >= pool.limit) {
                throw new IllegalArgumentException("Only " + pool.limit + " can be active. Disable one first.");
            }
            next.add(id);
        }
        var updated = new EnumMap<>(selection);
        updated.put(pool, List.copyOf(next));
        write(updated);
        selection = updated;
    }

    List<Identifier> selected(Pool pool) {
        return selection.get(pool);
    }

    private void write(EnumMap<Pool, List<Identifier>> updated) throws IOException {
        var root = new JsonObject();
        updated.forEach((pool, ids) -> root.add(pool.key, GSON.toJsonTree(ids.stream().map(Identifier::toString).toList())));
        Files.createDirectories(file.getParent());
        Path stage = Files.createTempFile(file.getParent(), "rotating-rares-", ".tmp");
        try {
            Files.writeString(stage, GSON.toJson(root) + "\n");
            Files.move(stage, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(stage);
        }
    }

    static List<Identifier> active(Pool pool) {
        return current == null ? List.of() : current.selected(pool);
    }

    static String name(Identifier id) {
        var item = Registries.ITEM.get(id);
        var text = item.getName();
        if (text.getContent() instanceof net.minecraft.text.TranslatableTextContent translation
                && !net.minecraft.util.Language.getInstance().hasTranslation(translation.getKey())) {
            return HallOfFame.titleCase(id.getPath());
        }
        return text.getString();
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            Path path = FabricLoader.getInstance().getConfigDir().resolve("goldclaim").resolve("rotating-rares.json");
            try {
                current = new RareRotation(path);
            } catch (IOException | JsonParseException | IllegalStateException | ClassCastException failure) {
                current = null;
                LOGGER.error("Rotating rares disabled: could not load {}. The file was not reset.", path, failure);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> current = null);
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var root = CommandManager.literal("rotatingrares").requires(ChampionshipService::isAdmin)
                .executes(ctx -> openOrList(ctx.getSource(), Pool.NEONS));
            for (Pool pool : Pool.values()) {
                root.then(CommandManager.literal(pool.key).executes(ctx -> openOrList(ctx.getSource(), pool))
                    .then(CommandManager.literal("toggle").then(CommandManager.argument("item", StringArgumentType.greedyString())
                        .executes(ctx -> change(ctx.getSource(), pool,
                            Identifier.tryParse(StringArgumentType.getString(ctx, "item")))))));
            }
            dispatcher.register(root);
        });
    }

    private static int openOrList(ServerCommandSource source, Pool pool) {
        if (current == null) return unavailable(source);
        if (source.getEntity() instanceof ServerPlayerEntity player && ChampionshipService.OWNER.equals(player.getUuid())) {
            open(player, pool, 0);
        } else {
            source.sendFeedback(() -> Text.literal(status(pool)), false);
        }
        return 1;
    }

    private static int unavailable(ServerCommandSource source) {
        source.sendError(Text.literal("[Rotating Rares] Configuration is unavailable; check the server log."));
        return 0;
    }

    private static String status(Pool pool) {
        var items = active(pool);
        return "[Rotating Rares] " + pool.label + ": " + (items.isEmpty() ? "None active" : String.join(", ",
            items.stream().map(Identifier::toString).toList()));
    }

    private static int change(ServerCommandSource source, Pool pool, Identifier id) {
        if (current == null) return unavailable(source);
        try {
            current.toggle(pool, id);
        } catch (IllegalArgumentException failure) {
            source.sendError(Text.literal("[Rotating Rares] " + failure.getMessage()));
            return 0;
        } catch (IOException failure) {
            LOGGER.error("Could not save the {} rotation.", pool.key, failure);
            source.sendError(Text.literal("[Rotating Rares] Could not save; the active selection did not change."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal(status(pool)), false);
        var hall = GoldClaimMod.hallOfFame();
        if (hall != null) hall.rotation(pool.label, active(pool).stream().map(RareRotation::name).toList());
        return 1;
    }

    private static void open(ServerPlayerEntity owner, Pool pool, int page) {
        owner.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, inventory, player) ->
            new Menu(id, owner, pool, page), Text.literal("Rotating Rares: " + pool.label)));
    }

    private static final class Menu extends GenericContainerScreenHandler {
        private final ServerPlayerEntity owner;
        private final Pool pool;
        private final List<Identifier> items;
        private final int page;

        Menu(int id, ServerPlayerEntity owner, Pool pool, int page) {
            super(ScreenHandlerType.GENERIC_9X6, id, owner.getInventory(), new SimpleInventory(54), 6);
            this.owner = owner;
            this.pool = pool;
            this.items = pool.items();
            this.page = page;
            refresh();
        }

        private void refresh() {
            int offset = page * PAGE_SIZE;
            var active = active(pool);
            for (int slot = 0; slot < PAGE_SIZE && offset + slot < items.size(); slot++) {
                Identifier id = items.get(offset + slot);
                boolean enabled = active.contains(id);
                var stack = new ItemStack(Registries.ITEM.get(id));
                var lore = new NbtList();
                lore.add(NbtString.of(Text.Serializer.toJson(Text.literal(enabled ? "Active - click to disable"
                    : "Inactive - click to enable").formatted(enabled ? Formatting.GREEN : Formatting.GRAY))));
                stack.getOrCreateSubNbt("display").put("Lore", lore);
                getInventory().setStack(slot, stack);
            }
            getInventory().setStack(49, new ItemStack(Items.PAPER).setCustomName(Text.literal(
                active.size() + "/" + pool.limit + " active | Page " + (page + 1))));
            if (page > 0) getInventory().setStack(45, new ItemStack(Items.ARROW).setCustomName(Text.literal("Previous page")));
            if (offset + PAGE_SIZE < items.size()) {
                getInventory().setStack(53, new ItemStack(Items.ARROW).setCustomName(Text.literal("Next page")));
            }
            sendContentUpdates();
        }

        @Override
        public boolean canUse(PlayerEntity player) {
            return player == owner && ChampionshipService.OWNER.equals(player.getUuid());
        }

        @Override
        public ItemStack quickMove(PlayerEntity player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity player) {
            if (!canUse(player) || owner.currentScreenHandler != this || slot < 0 || button != 0
                    || action != SlotActionType.PICKUP || !getCursorStack().isEmpty()) return;
            int offset = page * PAGE_SIZE;
            if (slot == 45 && page > 0) open(owner, pool, page - 1);
            else if (slot == 53 && offset + PAGE_SIZE < items.size()) open(owner, pool, page + 1);
            else if (slot < PAGE_SIZE && offset + slot < items.size()) {
                if (change(owner.getCommandSource(), pool, items.get(offset + slot)) != 0) refresh();
            }
        }
    }
}
