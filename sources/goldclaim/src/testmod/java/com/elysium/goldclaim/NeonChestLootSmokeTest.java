package com.elysium.goldclaim;

import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

final class NeonChestLootSmokeTest {
    private static final RareRotation.Pool NEONS = RareRotation.Pool.NEONS;
    private static final UUID KILLER = new UUID(0, 100);
    private static final Identifier CHEST = new Identifier("chests/desert_pyramid");
    private static final String RECEIPT = "goldclaim:rsw_neon";

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            try {
                run(server);
            } catch (Exception failure) {
                throw new IllegalStateException("Rotating rare smoke failed", failure);
            }
            server.stop(false);
        });
    }

    private static void run(MinecraftServer server) throws Exception {
        ServerWorld rsw = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, new Identifier(GoldClaimMod.RSW_DIMENSION)));
        require(rsw != null, "Missing actual RSW world");
        var owner = player(server, rsw, ChampionshipService.OWNER, "Oux_y");
        var mod = player(server, rsw, KILLER, "Mod");
        var console = server.getCommandSource();
        var dispatcher = server.getCommandManager().getDispatcher();
        var file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("goldclaim/rotating-rares.json");
        if (Boolean.getBoolean("goldclaim.rotationSmoke.replay")) {
            require(RareRotation.active(NEONS).equals(List.of(NEONS.initial.get(1))), "Rotation did not survive restart");
            require(BossHallOfFame.history(mod).hasKill(KILLER, "minecraft:wither"), "First kill did not survive restart");
            Files.writeString(Path.of("neon-chest-smoke-passed.txt"), "PASS: rotation and boss first kill survived restart.\n");
            return;
        }

        require(RareRotation.active(NEONS).equals(NEONS.initial), "Current live pair was not carried over");
        require(NEONS.initial.stream().allMatch(Registries.ITEM::containsId), "Missing live neon signs");
        require(NEONS.items().size() > 45, "Actual neon pool should span pages");
        require(dispatcher.getRoot().getChild("rotatingrares").canUse(console), "Console denied");
        require(!dispatcher.getRoot().getChild("rotatingrares").canUse(mod.getCommandSource().withLevel(4)), "Op allowed");
        require(!dispatcher.getRoot().getChild("rotatingrares").canUse(mod.getCommandSource().withEntity(owner)), "Spoofed owner allowed");
        require(dispatcher.execute("rotatingrares", owner.getCommandSource()) == 1, "Owner could not open GUI");
        var menu = (GenericContainerScreenHandler) owner.currentScreenHandler;
        require(menu.getInventory().getStack(53).isOf(net.minecraft.item.Items.ARROW), "Missing next page");
        menu.onSlotClick(53, 0, SlotActionType.PICKUP, owner);
        require(owner.currentScreenHandler != menu, "Could not navigate pages");
        var alternative = NEONS.items().stream().filter(id -> !NEONS.initial.contains(id)).findFirst().orElseThrow();
        require(dispatcher.execute("rotatingrares neons toggle " + alternative, console) == 0, "Third active sign accepted");

        var table = server.getLootManager().getLootTable(CHEST);
        var rswContext = context(rsw, owner);
        long winningSeed = -1L;
        for (long seed = 1; seed <= 20000; seed++) {
            var chest = new SimpleInventory(54);
            table.supplyInventory(chest, rswContext, seed);
            var drawn = neonSlots(chest);
            if (drawn.stream().anyMatch(slot -> Registries.ITEM.getId(chest.getStack(slot).getItem()).equals(NEONS.initial.get(0)))) {
                winningSeed = seed;
                break;
            }
        }
        require(winningSeed > 0, "No Space Visor via actual chest fill");
        var wild = new SimpleInventory(54);
        table.supplyInventory(wild, context(server.getOverworld(), null), winningSeed);
        require(neonSlots(wild).isEmpty(), "Wild received an RSW neon");

        var fresh = new SimpleInventory(54);
        table.supplyInventory(fresh, rswContext, winningSeed);
        var chestMenu = new GenericContainerScreenHandler(net.minecraft.screen.ScreenHandlerType.GENERIC_9X6, 50,
            owner.getInventory(), fresh, 6);
        int lootSlot = neonSlots(fresh).get(0);
        chestMenu.onSlotClick(lootSlot, 0, SlotActionType.QUICK_MOVE, owner);
        require(!owner.getInventory().isEmpty() && fresh.getStack(lootSlot).isEmpty(), "Shift-click did not deliver the rare");
        require(owner.getInventory().main.stream().noneMatch(stack -> stack.getNbt() != null && stack.getNbt().getBoolean(RECEIPT)),
            "Claim metadata was not removed");
        int page = NEONS.items().indexOf(NEONS.initial.get(0)) / 45;
        dispatcher.execute("rotatingrares", owner.getCommandSource());
        for (int index = 0; index < page; index++) owner.currentScreenHandler.onSlotClick(53, 0, SlotActionType.PICKUP, owner);
        owner.currentScreenHandler.onSlotClick(NEONS.items().indexOf(NEONS.initial.get(0)) % 45, 0, SlotActionType.PICKUP, owner);
        require(RareRotation.active(NEONS).equals(List.of(NEONS.initial.get(1))), "GUI did not toggle the sign");
        require(new RareRotation(file).selected(NEONS).equals(RareRotation.active(NEONS)), "Rotation was not saved immediately");
        fresh.clear();
        table.supplyInventory(fresh, rswContext, winningSeed);
        require(neonSlots(fresh).stream().noneMatch(slot ->
            Registries.ITEM.getId(fresh.getStack(slot).getItem()).equals(NEONS.initial.get(0))), "Disabled sign still rolled");

        var wither = EntityType.WITHER.create(rsw);
        require(wither != null && wither.damage(rsw.getDamageSources().playerAttack(mod), 1000), "Wither did not take killing damage");
        require(BossHallOfFame.history(mod).hasKill(KILLER, "minecraft:wither"), "Fabric death did not record boss credit");
        var dragon = EntityType.ENDER_DRAGON.create(rsw);
        require(dragon != null && dragon.damagePart(dragon.head, rsw.getDamageSources().playerAttack(mod), 1000), "Dragon did not take killing damage");
        require(BossHallOfFame.history(mod).hasKill(KILLER, "minecraft:ender_dragon"), "Dragon lethal hit was not credited");

        Files.writeString(Path.of("neon-chest-smoke-passed.txt"), "PASS: actual RSW chest fills, claim, GUI paging and toggles, cap/auth, "
            + "saved rotation, and Wither/dragon credit.\n");
    }

    private static ServerPlayerEntity player(MinecraftServer server, ServerWorld world, UUID uuid, String name) {
        var player = new ServerPlayerEntity(server, world, new GameProfile(uuid, name));
        player.networkHandler = new ServerPlayNetworkHandler(server, new ClientConnection(NetworkSide.SERVERBOUND), player);
        return player;
    }

    private static LootContextParameterSet context(ServerWorld world, ServerPlayerEntity player) {
        var builder = new LootContextParameterSet.Builder(world).add(LootContextParameters.ORIGIN, Vec3d.ZERO);
        if (player != null) builder.add(LootContextParameters.THIS_ENTITY, player);
        return builder.build(LootContextTypes.CHEST);
    }

    private static List<Integer> neonSlots(SimpleInventory inventory) {
        var slots = new ArrayList<Integer>();
        for (int i = 0; i < inventory.size(); i++) {
            var nbt = inventory.getStack(i).getNbt();
            if (nbt != null && nbt.getBoolean(RECEIPT)) slots.add(i);
        }
        return slots;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
