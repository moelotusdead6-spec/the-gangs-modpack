package com.elysium.goldclaimclient;

import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/**
 * Mirrors the server's goldclaim:collection_log registration so registry sync matches. Behaviour is entirely
 * server-side; this client copy only supplies the name, model and matching item settings.
 */
public final class GoldClaimClientItems implements ModInitializer {
    static final Identifier COLLECTION_LOG = new Identifier("goldclaim", "collection_log");

    @Override
    public void onInitialize() {
        Registry.register(Registries.ITEM, COLLECTION_LOG,
            new Item(new Item.Settings().maxCount(1).fireproof().rarity(Rarity.EPIC)));
    }
}
