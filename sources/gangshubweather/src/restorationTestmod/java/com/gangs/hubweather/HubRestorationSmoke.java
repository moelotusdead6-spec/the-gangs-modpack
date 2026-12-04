package com.gangs.hubweather;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class HubRestorationSmoke implements DedicatedServerModInitializer {
    private static final RegistryKey<World> HUB = RegistryKey.of(RegistryKeys.WORLD, new Identifier("gangs", "hub"));

    @Override
    public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTED.register(this::test);
    }

    private void test(MinecraftServer server) {
        require(!FabricLoader.getInstance().isModLoaded("gangshubweather"), "Holiday weather mod remains installed");
        ServerWorld hub = server.getWorld(HUB);
        require(hub != null && !hub.getDimension().hasSkyLight(), "Original hub dimension type was not restored");
        require(hub.getBiome(new BlockPos(0, 64, 0)).matchesKey(
                RegistryKey.of(RegistryKeys.BIOME, new Identifier("gangs", "hub_void"))),
            "Original hub biome was not restored");
        require(server.getWorld(RegistryKey.of(RegistryKeys.WORLD, new Identifier("multiworld", "rsw"))) != null,
            "RSW is missing after restoration");
        int spawned = server.getCommandManager().executeWithPrefix(server.getCommandSource(),
            "execute in gangs:hub positioned 0 70 0 run player RestoreTest spawn");
        require(spawned > 0, "Test player could not be spawned");
        ServerPlayerEntity player = server.getPlayerManager().getPlayer("RestoreTest");
        require(player != null, "Test player is missing");
        int workshop = server.getCommandManager().executeWithPrefix(player.getCommandSource().withLevel(4), "workshop");
        require(workshop > 0 && player.getWorld() == hub && player.getX() == 13.5
                && player.getY() == 58 && player.getZ() == 281.5,
            "Workshop command was not restored");
        try {
            Files.writeString(Path.of("hub-restoration-smoke-passed.txt"),
                "PASS: original hub dimension and biome, RSW, and workshop restoration.\n");
        } catch (IOException e) {
            throw new IllegalStateException("Cannot record restoration test result", e);
        }
        server.stop(false);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("Hub restoration smoke failed: " + message);
    }
}
