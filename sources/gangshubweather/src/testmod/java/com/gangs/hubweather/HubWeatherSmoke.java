package com.gangs.hubweather;

import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameStateChangeS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec2f;
import net.minecraft.world.GameRules;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class HubWeatherSmoke implements DedicatedServerModInitializer {
    private static final RegistryKey<World> HUB = RegistryKey.of(RegistryKeys.WORLD, new Identifier("gangs", "hub"));
    private static final RegistryKey<World> RSW = RegistryKey.of(RegistryKeys.WORLD, new Identifier("multiworld", "rsw"));
    private int ticks;
    private boolean started;
    private boolean rswInitialized;
    private boolean rswWeatherCycle;

    @Override
    public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void start(MinecraftServer server) {
        ServerWorld hub = server.getWorld(HUB);
        require(hub != null && hub.getDimension().hasSkyLight(), "Skylit hub is missing");
        server.getGameRules().get(GameRules.DO_WEATHER_CYCLE).set(true, server);
        server.getOverworld().setWeather(100000, 0, false, false);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                hub.setBlockState(new BlockPos(x, 200, z), Blocks.STONE.getDefaultState());
                for (int y = 201; y < 256; y++) {
                    hub.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState());
                }
            }
        }
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                boolean edge = x == 0 || x == 7 || z == 0 || z == 7;
                hub.setBlockState(new BlockPos(x, 201, z),
                    edge ? Blocks.STONE.getDefaultState() : Blocks.WATER.getDefaultState());
            }
        }
        int result = server.getCommandManager().executeWithPrefix(server.getCommandSource(),
            "execute in gangs:hub positioned 8 202 8 run player WeatherFixture spawn");
        require(result > 0, "Test player could not be spawned");
        ServerPlayerEntity player = server.getPlayerManager().getPlayer("WeatherFixture");
        require(player != null, "Test player is missing");
        var position = player.getPos();
        var messages = new java.util.ArrayList<String>();
        CommandOutput output = new CommandOutput() {
            public void sendMessage(Text message) { messages.add(message.getString()); }
            public boolean shouldReceiveFeedback() { return true; }
            public boolean shouldTrackOutput() { return true; }
            public boolean shouldBroadcastConsoleToOps() { return false; }
        };
        ServerCommandSource source = new ServerCommandSource(output, position,
            new Vec2f(player.getPitch(), player.getYaw()), hub, 4, player.getName().getString(),
            player.getDisplayName(), server, player);
        int workshop = server.getCommandManager().executeWithPrefix(source, "workshop");
        require(workshop == 0 && player.getWorld() == hub && player.getPos().equals(position),
            "Workshop was not safely disabled");
        require(messages.contains("The workshop is unavailable while the holiday hub is active."),
            "Workshop did not report the holiday restriction");
        started = true;
    }

    private void tick(MinecraftServer server) {
        if (!started || ++ticks < 200) return;
        ServerWorld hub = server.getWorld(HUB);
        require(hub != null && hub.isRaining() && !hub.isThundering(), "Hub weather is not snowy");
        require(!server.getOverworld().isRaining(), "Overworld weather leaked");
        require(server.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE), "Weather cycle changed");
        ServerPlayerEntity player = server.getPlayerManager().getPlayer("WeatherFixture");
        require(player != null && player.getWorld() == hub
                && player.getX() == 0.5 && player.getZ() == -5.5 && player.getYaw() == 0.0f,
            "Joining player did not arrive at the holiday hub spawn");
        ServerWorld rsw = server.getWorld(RSW);
        require(rsw != null, "RSW is missing");
        if (!rswInitialized) {
            rswWeatherCycle = rsw.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE);
            rsw.setWeather(100000, 0, false, false);
            rswInitialized = true;
        }
        require(rsw.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE) == rswWeatherCycle,
            "RSW weather cycle changed");
        if (ticks < 320) return;
        require(!rsw.isRaining(), "RSW weather leaked");
        verifyWeatherSync(server, hub, server.getOverworld(), rsw);
        boolean snow = false;
        for (int x = 0; x < 16 && !snow; x++) {
            for (int z = 0; z < 16; z++) {
                if (hub.getBlockState(new BlockPos(x, 201, z)).isOf(Blocks.SNOW)) {
                    snow = true;
                    break;
                }
            }
        }
        boolean ice = false;
        for (int x = 1; x < 7 && !ice; x++) {
            for (int z = 1; z < 7; z++) {
                if (hub.getBlockState(new BlockPos(x, 201, z)).isOf(Blocks.ICE)) {
                    ice = true;
                    break;
                }
            }
        }
        if ((!snow || !ice) && ticks < 3000) return;
        require(snow, "Natural snow did not accumulate");
        require(ice, "Water did not naturally freeze");
        if (Files.exists(Path.of("hub-furniture-smoke-enabled.txt"))) {
            verifyFurniture(hub);
            verifyExistingPlushies(hub);
        }
        try {
            Files.writeString(Path.of("hub-weather-smoke-passed.txt"),
                "PASS: hub join, weather synchronization packets, snow and freezing, Wild and RSW isolation, and workshop feedback.\n");
        } catch (IOException e) {
            throw new IllegalStateException("Cannot record smoke test result", e);
        }
        started = false;
        server.stop(false);
    }

    private static void verifyExistingPlushies(ServerWorld hub) {
        record Sample(BlockPos pos, String id) {}
        List<Sample> samples = List.of(
            new Sample(new BlockPos(71, 62, 228), "a_man_with_plushies:ragedude_plush"),
            new Sample(new BlockPos(72, 62, 228), "a_man_with_plushies:blue_pikmin_plush"),
            new Sample(new BlockPos(61, 62, 256), "a_man_with_plushies:fully_puffed_pufferfish_plush"),
            new Sample(new BlockPos(62, 62, 256), "a_man_with_plushies:animdude_plush_standing")
        );
        for (Sample sample : samples) {
            String actual = Registries.BLOCK.getId(hub.getBlockState(sample.pos()).getBlock()).toString();
            require(sample.id().equals(actual), "Existing plushie is missing at " + sample.pos() + ": " + actual);
        }
    }

    private static void verifyFurniture(ServerWorld hub) {
        record Sample(BlockPos pos, String hash) {}
        List<Sample> samples = List.of(
            new Sample(new BlockPos(-7, 61, -3), "08bf92d118904a6e5330860707fc2a0246776f71136646e67d83c62fa6ba79e1"),
            new Sample(new BlockPos(-7, 61, 6), "b384dbac5547ea044a0b306285c5a77da741790fd53d9563d62e5323212ff93f"),
            new Sample(new BlockPos(-9, 64, 8), "ea9043bfab0b320ca1ba58441af0386bbcc035d73f5e9f2bbaf77dcddadb35b8"),
            new Sample(new BlockPos(-4, 65, 87), "a9a6ef8c8f98bfbfda709984f4d38e88147371ee6e9cdcb20afb209f19684252"),
            new Sample(new BlockPos(-31, 65, -10), "9ed621e93a8694964a07a4f091363db646976bba2eb866d716de0e4a196f3a80"),
            new Sample(new BlockPos(-198, 59, -13), "e4387514dd09bb1c9635c102a66b2288200d48e26f252ba29acc0f0c2c973efb"),
            new Sample(new BlockPos(48, 59, 262), "6fb0112c51320d9bcf5602562894bb4e672c36de7712ea41e3652c84e6615dfb"),
            new Sample(new BlockPos(-199, 59, -12), "9e5297d3bb24bdfbe39dca2634cd50bff3427a6c90f586f81e4172d6c4025b52"),
            new Sample(new BlockPos(-26, 65, -6), "fdb7810aed1f793a27d147bd70567daeceed44af3e4fe6344202437c626ad267")
        );
        for (Sample sample : samples) {
            BlockState state = hub.getBlockState(sample.pos());
            try {
                Object data = state.getBlock().getClass().getMethod(
                    "getData", BlockState.class, BlockView.class, BlockPos.class)
                    .invoke(state.getBlock(), state, hub, sample.pos());
                require(data != null && sample.hash().equals(data.getClass().getMethod("getHash").invoke(data)),
                    "Furniture model did not resolve at " + sample.pos());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not inspect furniture at " + sample.pos(), e);
            }
        }
    }

    private static void verifyWeatherSync(MinecraftServer server, ServerWorld hub, ServerWorld wild, ServerWorld rsw) {
        List<GameStateChangeS2CPacket> packets = new ArrayList<>();
        ServerPlayerEntity player = new ServerPlayerEntity(server, hub, new GameProfile(UUID.randomUUID(), "WeatherPackets"));
        player.networkHandler = new ServerPlayNetworkHandler(server, new ClientConnection(NetworkSide.SERVERBOUND), player) {
            @Override public void sendPacket(Packet<?> packet) {
                if (packet instanceof GameStateChangeS2CPacket weather) packets.add(weather);
            }
        };
        server.getPlayerManager().sendWorldInfo(player, hub);
        require(hasPacket(packets, GameStateChangeS2CPacket.RAIN_STARTED, 0)
                && hasPacket(packets, GameStateChangeS2CPacket.RAIN_GRADIENT_CHANGED, 1)
                && hasPacket(packets, GameStateChangeS2CPacket.THUNDER_GRADIENT_CHANGED, 0),
            "Joining hub did not synchronize snowy weather");
        for (ServerWorld clear : List.of(wild, rsw)) {
            packets.clear();
            server.getPlayerManager().sendWorldInfo(player, clear);
            require(hasPacket(packets, GameStateChangeS2CPacket.RAIN_STOPPED, 0)
                    && hasPacket(packets, GameStateChangeS2CPacket.RAIN_GRADIENT_CHANGED, clear.getRainGradient(1))
                    && hasPacket(packets, GameStateChangeS2CPacket.THUNDER_GRADIENT_CHANGED, clear.getThunderGradient(1)),
                "Leaving hub did not synchronize clear weather");
        }
    }

    private static boolean hasPacket(List<GameStateChangeS2CPacket> packets,
            GameStateChangeS2CPacket.Reason reason, float value) {
        return packets.stream().anyMatch(packet -> packet.getReason() == reason && packet.getValue() == value);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("Hub weather smoke failed: " + message);
    }
}
