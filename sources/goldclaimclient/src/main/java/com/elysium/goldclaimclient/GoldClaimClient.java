package com.elysium.goldclaimclient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GoldClaimClient implements ClientModInitializer {
    static final Identifier DATA_CHANNEL = new Identifier("goldclaim", "collection_log_data");
    static final Identifier THEME_CHANNEL = new Identifier("goldclaim", "collection_log_theme");
    static final List<String> CATEGORY_ORDER = List.of(
        "Plushies", "Large Plushies", "Cosmetics", "Mounts", "Neon Signs", "Artifacts", "Bosses");
    private static final int PROTOCOL = 2;
    private static final int MAX_CATEGORIES = 7;
    private static final int MAX_ENTRIES_PER_CATEGORY = 4096;
    private static final int MAX_ENTRIES_TOTAL = 8192;
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaimClient/CollectionLog");

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DATA_CHANNEL, (client, handler, buffer, responseSender) -> {
            try {
                CollectionLogData data = decode(buffer);
                client.execute(() -> client.setScreen(new CollectionLogScreen(data)));
            } catch (RuntimeException failure) {
                LOGGER.error("Rejected invalid Collection Log data from the server.", failure);
                client.execute(() -> {
                    if (client.player != null) client.player.sendMessage(
                        Text.literal("[Collection Log] The server sent invalid log data."), false);
                });
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> {
                if (client.currentScreen instanceof CollectionLogScreen) client.setScreen(null);
            }));
    }

    static void sendTheme(String theme) {
        if (!ClientPlayNetworking.canSend(THEME_CHANNEL)) return;
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeString(theme, 8);
        ClientPlayNetworking.send(THEME_CHANNEL, buffer);
    }

    static CollectionLogData decode(PacketByteBuf buffer) {
        if (buffer.readVarInt() != PROTOCOL) throw new IllegalArgumentException("Unsupported Collection Log protocol");
        String initialCategory = buffer.readString(32);
        int initialPage = buffer.readVarInt();
        String theme = buffer.readString(8);
        int categoryCount = buffer.readVarInt();
        if (initialPage < 1 || !List.of("", "Plushies", "Large Plushies", "Cosmetics", "Mounts",
                "Neon Signs", "Artifacts", "Bosses").contains(initialCategory)
                || !List.of("Light", "Mid", "Dark").contains(theme)
                || categoryCount != MAX_CATEGORIES) {
            throw new IllegalArgumentException("Invalid Collection Log header");
        }

        Map<String, CollectionLogData.Category> categories = new LinkedHashMap<>();
        int total = 0;
        for (String expectedCategory : CATEGORY_ORDER) {
            String category = buffer.readString(32);
            int count = buffer.readVarInt();
            if (!expectedCategory.equals(category) || count < 0 || count > MAX_ENTRIES_PER_CATEGORY
                    || total + count > MAX_ENTRIES_TOTAL) {
                throw new IllegalArgumentException("Invalid Collection Log category data");
            }
            List<CollectionLogData.Entry> entries = new ArrayList<>(count);
            for (int index = 0; index < count; index++) {
                String id = buffer.readString(128);
                String name = buffer.readString(128);
                boolean owned = buffer.readBoolean();
                if (id.isBlank() || name.isBlank()) throw new IllegalArgumentException("Empty catalog entry");
                entries.add(new CollectionLogData.Entry(id, name, owned));
            }
            categories.put(category, new CollectionLogData.Category(List.copyOf(entries)));
            total += count;
        }
        if (buffer.isReadable()) throw new IllegalArgumentException("Trailing Collection Log packet data");
        return new CollectionLogData(initialCategory, initialPage, theme, Map.copyOf(categories));
    }
}
