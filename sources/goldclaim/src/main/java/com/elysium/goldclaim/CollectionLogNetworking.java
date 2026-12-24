package com.elysium.goldclaim;

import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CollectionLogNetworking {
    static final Identifier DATA_CHANNEL = new Identifier("goldclaim", "collection_log_data");
    static final Identifier THEME_CHANNEL = new Identifier("goldclaim", "collection_log_theme");
    static final int PROTOCOL = 2;
    static final int MAX_ENTRIES_PER_CATEGORY = 4096;
    static final int MAX_ENTRIES_TOTAL = 8192;
    private static final int MAX_PACKET_BYTES = 1_000_000;
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/CollectionLog");

    private CollectionLogNetworking() {}

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(THEME_CHANNEL, (server, player, handler, buffer, responseSender) -> {
            String theme = buffer.readString(8);
            if (buffer.isReadable() || !HeraldStateStore.validTheme(theme)) {
                LOGGER.warn("Rejected invalid Collection Log theme request from {}.", player.getGameProfile().getName());
                return;
            }
            server.execute(() -> {
                HeraldStateStore state = GoldClaimMod.heraldState();
                if (state != null) state.setTheme(player.getUuid(), theme);
            });
        });
    }

    static boolean open(ServerPlayerEntity player, String category, int page) {
        if (!ServerPlayNetworking.canSend(player, DATA_CHANNEL)) return false;
        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (catalog == null || state == null) return false;

        CollectionCatalog.seedCosmetics(player.getServer(), List.of(player.getUuid()), state, catalog);
        RecordingPipeline.evaluateMilestones(player);
        PacketByteBuf buffer = PacketByteBufs.create();
        if (!writeSnapshot(buffer, catalog, state.collection(player.getUuid()), category, page,
                state.theme(player.getUuid()))) {
            buffer.release();
            LOGGER.error("Refusing to send an oversized Collection Log snapshot to {}.",
                player.getGameProfile().getName());
            return false;
        }
        ServerPlayNetworking.send(player, DATA_CHANNEL, buffer);
        return true;
    }

    /**
     * Writes every obtainable catalog entry with a server-decided owned flag. The catalog never contains
     * withheld or unreleased entries, so owned keys outside it are neither listed nor counted.
     */
    static boolean writeSnapshot(PacketByteBuf buffer, CollectionCatalog catalog, Set<String> owned,
            String category, int page, String theme) {
        buffer.writeVarInt(PROTOCOL);
        buffer.writeString(category, 32);
        buffer.writeVarInt(page);
        buffer.writeString(theme, 8);
        buffer.writeVarInt(catalog.categories().size());
        int total = 0;
        for (String currentCategory : catalog.categories()) {
            List<CollectionCatalog.Entry> entries = catalog.entries(currentCategory);
            total += entries.size();
            if (entries.size() > MAX_ENTRIES_PER_CATEGORY || total > MAX_ENTRIES_TOTAL) return false;
            buffer.writeString(currentCategory, 32);
            buffer.writeVarInt(entries.size());
            for (CollectionCatalog.Entry entry : entries) {
                buffer.writeString(entry.id(), 128);
                buffer.writeString(entry.name(), 128);
                buffer.writeBoolean(owned.contains(CollectionCatalog.key(entry.category(), entry.id())));
            }
        }
        return buffer.readableBytes() <= MAX_PACKET_BYTES;
    }
}
