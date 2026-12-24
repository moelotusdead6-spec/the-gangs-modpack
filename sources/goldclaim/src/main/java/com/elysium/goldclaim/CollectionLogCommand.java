package com.elysium.goldclaim;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Set;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** /log and /collection only summon the bound book; right-clicking the book is the only way to open the log. */
final class CollectionLogCommand {
    private CollectionLogCommand() {}

    static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        for (String alias : aliases()) {
            dispatcher.register(CommandManager.literal(alias).executes(context -> summon(context.getSource())));
        }
    }

    static List<String> aliases() {
        return List.of("log", "collection");
    }

    private static int summon(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (GoldClaimMod.collectionCatalog() == null || GoldClaimMod.heraldState() == null) {
            source.sendError(Text.literal("[Collection Log] The log is not available right now."));
            return 0;
        }
        return CollectionLogBook.summon(player) ? 1 : 0;
    }

    static int opened;

    /** Opens the log for the holder of a valid book: the GUI when the client mod is present, else a chat summary. */
    static void open(ServerPlayerEntity player) {
        opened++;
        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (catalog == null || state == null) {
            player.sendMessage(Text.literal("[Collection Log] The log is not available right now.")
                .formatted(Formatting.RED), false);
            return;
        }
        if (CollectionLogNetworking.open(player, "", 1)) return;
        CollectionCatalog.seedCosmetics(player.getServer(), List.of(player.getUuid()), state, catalog);
        RecordingPipeline.evaluateMilestones(player);
        Set<String> owned = state.collection(player.getUuid());
        MutableText message = Text.literal("Collection Log  ").formatted(Formatting.GOLD, Formatting.BOLD)
            .append(Text.literal(countOwned(catalog.entries(), owned) + " / " + catalog.entries().size()
                + " collected").formatted(Formatting.GRAY));
        for (String category : catalog.categories()) {
            List<CollectionCatalog.Entry> entries = catalog.entries(category);
            message.append(Text.literal("\n" + category + ": " + countOwned(entries, owned) + " / " + entries.size())
                .formatted(Formatting.AQUA));
        }
        player.sendMessage(message, false);
    }

    private static int countOwned(List<CollectionCatalog.Entry> entries, Set<String> owned) {
        return (int)entries.stream()
            .filter(entry -> owned.contains(CollectionCatalog.key(entry.category(), entry.id())))
            .count();
    }
}