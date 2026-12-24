/*
 * Decompiled with CFR 0.152.
 *
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  com.google.gson.GsonBuilder
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParser
 *  com.mojang.authlib.GameProfile
 *  com.mojang.brigadier.arguments.ArgumentType
 *  com.mojang.brigadier.arguments.IntegerArgumentType
 *  com.mojang.brigadier.arguments.StringArgumentType
 *  com.mojang.brigadier.builder.LiteralArgumentBuilder
 *  com.mojang.brigadier.context.CommandContext
 *  com.mojang.brigadier.tree.CommandNode
 *  net.fabricmc.api.ModInitializer
 *  net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
 *  net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
 *  net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
 *  net.fabricmc.fabric.api.event.player.AttackEntityCallback
 *  net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
 *  net.fabricmc.fabric.api.event.player.UseBlockCallback
 *  net.fabricmc.fabric.api.event.player.UseEntityCallback
 *  net.fabricmc.fabric.api.event.player.UseItemCallback
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
 *  net.minecraft.entity.ai.pathing.WaterPathNodeMaker4
 *  net.minecraft.entity.ai.pathing.WaterPathNodeMaker68
 *  net.minecraft.entity.ai.pathing.WaterPathNodeMaker69
 *  net.minecraft.util.TypedActionResult
 *  net.minecraft.util.crash.CrashReportSection3
 *  net.minecraft.util.crash.CrashReportSection4
 *  net.minecraft.util.crash.CrashReportSection7
 *  net.minecraft.item.map.MapBannerMarker99
 *  net.minecraft.item.Items
 *  net.minecraft.loot.condition.LootConditionConsumingBuilder8
 *  net.minecraft.loot.condition.LootConditionConsumingBuilder8$class_4310
 *  net.minecraft.advancement.CriterionMerger5
 *  net.minecraft.advancement.CriterionMerger7
 *  net.minecraft.server.command.ServerCommandSource
 *  net.minecraft.server.command.CommandManager
 *  net.minecraft.util.math.BlockPos
 *  net.minecraft.util.math.Direction
 *  net.minecraft.util.hit.HitResult4
 *  net.minecraft.util.hit.HitResult8
 *  net.minecraft.util.math.Vec3d
 *  net.minecraft.util.shape.FractionalPairList7
 *  net.minecraft.nbt.NbtList
 *  net.minecraft.nbt.NbtString
 *  net.minecraft.nbt.NbtElement
 *  net.minecraft.text.ClickEvent
 *  net.minecraft.text.ClickEvent$Action
 *  net.minecraft.text.Text
 *  net.minecraft.text.Text$class_2562
 *  net.minecraft.text.HoverEvent
 *  net.minecraft.text.HoverEvent$class_5247
 *  net.minecraft.text.Style
 *  net.minecraft.network.packet.Packet
 *  net.minecraft.scoreboard.Team
 *  net.minecraft.scoreboard.Scoreboard
 *  net.minecraft.client.render.VertexFormatElement0
 *  net.minecraft.scoreboard.ServerScoreboard
 *  net.minecraft.server.world.ServerWorld
 *  net.minecraft.server.network.ServerPlayerEntity
 *  net.minecraft.client.gui.screen.advancement.AdvancementTabType8
 *  net.minecraft.client.gui.screen.pack.PackListWidget8
 *  net.minecraft.client.gui.screen.world.EditWorldScreen4
 *  net.minecraft.client.gui.screen.world.CreateWorldScreen0
 *  net.minecraft.text.TextColor
 *  net.minecraft.registry.RegistryKey
 *  net.minecraft.network.packet.s2c.play.SubtitleS2CPacket
 *  net.minecraft.network.packet.s2c.play.TitleS2CPacket
 *  net.minecraft.client.render.entity.model.PolarBearEntityModel5
 *  net.minecraft.loot.entry.LootPoolEntry24
 *  net.minecraft.server.MinecraftServer
 *  org.slf4j.Logger
 *  org.slf4j.LoggerFactory
 */
package com.elysium.goldclaim;

import com.elysium.goldclaim.ClaimManager;
import com.elysium.goldclaim.GoldClaimConfig;
import com.elysium.goldclaim.data.Claim;
import com.elysium.goldclaim.data.SelectionManager;
import com.elysium.goldclaim.mixin.CommandNodeAccessor;
import com.elysium.goldclaim.portal.ClaimPortalRegistry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.command.CommandSource;
import net.minecraft.block.AbstractCauldronBlock;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.ComparatorBlock;
import net.minecraft.block.ComposterBlock;
import net.minecraft.block.DaylightDetectorBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.NoteBlock;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Style;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.WorldView;
import net.minecraft.world.World;
import net.minecraft.world.Heightmap;
import net.minecraft.util.WorldSavePath;
import net.minecraft.network.packet.Packet;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.inventory.Inventory;
import net.minecraft.text.TextColor;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoldClaimMod
implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger((String)"GoldClaim");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Predicate<ServerCommandSource> PUBLIC_COMMAND = source -> true;
    private static final String OVERWORLD_DIMENSION = "minecraft:overworld";
    private static final Identifier OPENBLOCKS_ELEVATOR = new Identifier("openblocks", "elevator_block");
    private static GoldClaimMod INSTANCE;
    private GoldClaimConfig config;
    private ClaimManager claimManager;
    private SelectionManager selectionManager;
    private final KitService kitService = new KitService();
    private final ChampionshipService championshipService = new ChampionshipService(this.kitService);
    private HallOfFame hallOfFame;
    private HeraldStateStore heraldState;
    private CollectionCatalog collectionCatalog;
    private final WeeklyRecap weeklyRecap = new WeeklyRecap();

    static HallOfFame hallOfFame() {
        return INSTANCE == null ? null : INSTANCE.hallOfFame;
    }

    static HeraldStateStore heraldState() {
        return INSTANCE == null ? null : INSTANCE.heraldState;
    }

    static CollectionCatalog collectionCatalog() {
        return INSTANCE == null ? null : INSTANCE.collectionCatalog;
    }

    public static void recordCollectionPickup(ServerPlayerEntity player, ItemStack stack) {
        RecordingPipeline.record(new RecordingPipeline.Pickup(player, stack), false);
    }

    public static void sweepCollectionLogs(ServerPlayerEntity viewer, net.minecraft.screen.ScreenHandler handler) {
        CollectionLogBook.sweep(viewer, handler);
    }

    private KitsHttpServer kitsHttpServer;
    private final RswResetService rswResetService = new RswResetService();
    private final RswDragonFightService rswDragonFightService = new RswDragonFightService();
    private final TeleportPreparation teleportPreparation = new TeleportPreparation(this.rswResetService);
    private final RswEndCityService rswEndCities = new RswEndCityService();
    private ChunkGenerator rswEndGenerator;
    private final RswEntrySearch rswEntrySearch = new RswEntrySearch(
        this.rswResetService, this::isSafeRandomTeleportDestination, this::completeRswEntry);
    private ServerWorld configuredPvpDaylightWorld;
    private ServerWorld configuredPvpWeatherWorld;
    private final Map<UUID, String> playerBorderWorlds = new HashMap<>();
    private ClaimPortalRegistry portalRegistry;
    private final Path lastWildLocationsPath = Path.of("config", "goldclaim", "last-wild-locations.json");
    private final Path playerHomesPath = Path.of("config", "goldclaim", "player-homes.json");
    private final Map<UUID, SavedLocation> lastWildLocations = new HashMap<UUID, SavedLocation>();
    private final Map<UUID, Map<String, SavedHome>> playerHomes = new HashMap<UUID, Map<String, SavedHome>>();
    private final Map<UUID, VisualizationSession> visualizationSessions = new HashMap<UUID, VisualizationSession>();
    private final Map<UUID, String> lastClaimNotificationByPlayer = new HashMap<UUID, String>();
    private final Map<UUID, Integer> pendingHubTeleports = new HashMap<UUID, Integer>();
    private final Set<UUID> playersInPvp = new HashSet<UUID>();
    private static final long TELEPORT_REQUEST_TIMEOUT_MS = 60000L;
    private static final String PVP_DIMENSION = "multiworld:pvp";
    public static final String RSW_DIMENSION = "multiworld:rsw";
    public static final String RSW_NETHER_DIMENSION = "multiworld:rsw_nether";
    public static final String RSW_THE_END_DIMENSION = "multiworld:rsw_the_end";
    public static final List<String> RSW_DIMENSIONS = List.of(RSW_DIMENSION, RSW_NETHER_DIMENSION, RSW_THE_END_DIMENSION);
    static final double RSW_OVERWORLD_BORDER = 7000.0;
    private static final double RSW_OTHER_BORDER = 10000.0;
    private int worldMaintenanceTicks;
    private int playerMaintenanceTicks;
    private boolean initializeTestingWorlds;
    private final Map<UUID, TeleportRequest> pendingTeleportRequestsByTarget = new HashMap<UUID, TeleportRequest>();
    private final Map<UUID, UUID> pendingTeleportRequestTargetByRequester = new HashMap<UUID, UUID>();
    private static final TextColor HUB_TITLE_COLOR;

    public static boolean isHubWorld(ServerWorld world) {
        return INSTANCE != null && GoldClaimMod.INSTANCE.config != null && GoldClaimMod.INSTANCE.config.portalHubDimension.equals(world.getRegistryKey().getValue().toString());
    }

    static boolean shouldAllowPlayerDamage(boolean pendingHubTeleport, boolean hubFullyInvulnerable, boolean victimInHub, boolean attackerIsPlayer, boolean attackerInHub) {
        if (pendingHubTeleport || (hubFullyInvulnerable && victimInHub)) {
            return false;
        }
        return !attackerIsPlayer || !victimInHub || !attackerInHub;
    }

    public static boolean isRswWorld(String dimensionId) {
        return RSW_DIMENSIONS.contains(dimensionId);
    }

    public static boolean isRswWorld(ServerWorld world) {
        return world != null && isRswWorld(world.getRegistryKey().getValue().toString());
    }

    public static boolean isTestingWorld(ServerWorld world) {
        String dimensionId = world.getRegistryKey().getValue().toString();
        return PVP_DIMENSION.equals(dimensionId) || isRswWorld(dimensionId);
    }

    public static boolean isPvpWorld(ServerWorld world) {
        return PVP_DIMENSION.equals(world.getRegistryKey().getValue().toString());
    }

    private static final Map<UUID, Long> LAST_PORTAL_WARNING = new HashMap<>();

    public static void notifyWildPortalDisabled(ServerPlayerEntity player, String portalType) {
        long now = System.currentTimeMillis();
        Long last = LAST_PORTAL_WARNING.get(player.getUuid());
        if (last == null || now - last > 5000L) {
            LAST_PORTAL_WARNING.put(player.getUuid(), now);
            player.sendMessage(Text.literal("§c" + portalType + " portals do not activate in the wild Overworld. Access " + portalType + " via the Resetting World (RSW)!"), false);
        }
    }

    public static boolean shouldKeepInventoryOnDeath(ServerPlayerEntity player) {
        return GoldClaimMod.isPvpWorld(player.getServerWorld());
    }

    public static boolean shouldFreezeHubFallingBlocks(ServerWorld world) {
        return GoldClaimMod.isHubWorld(world) && GoldClaimMod.INSTANCE.config.freezeHubFallingBlocks;
    }

    public static boolean shouldFreezeHubFluids(ServerWorld world) {
        return GoldClaimMod.isHubWorld(world) && GoldClaimMod.INSTANCE.config.freezeHubFluids;
    }

    public static boolean shouldPreventHubFire(ServerWorld world) {
        return GoldClaimMod.isHubWorld(world) && GoldClaimMod.INSTANCE.config.preventHubFire;
    }

    public static boolean shouldPreserveUnsupportedHubBlocks(WorldView world) {
        ServerWorld serverWorld;
        return world instanceof ServerWorld && GoldClaimMod.isHubWorld(serverWorld = (ServerWorld)world) && GoldClaimMod.INSTANCE.config.preserveUnsupportedHubBlocks;
    }

    public void onInitialize() {
        INSTANCE = this;
        RareRotation.register();
        NeonChestLoot.register();
        BossHallOfFame.register();
        if (hasBetterEnd()) {
            RswEndBiomeSource.registerCodec();
        }
        BannedContent.register();
        GobberPolicy.register();
        AlexCavesProtection.register();
        RankService.register();
        WaystonePolicy.register();
        this.config = GoldClaimConfig.load();
        HubTeleportPolicy.register();
        HubProjectilePolicy.register();
        Path claimsPath = Path.of("config", "goldclaim", "claims.json");
        this.claimManager = new ClaimManager(claimsPath, this.config);
        new ClaimMapSync(this.claimManager).register();
        this.selectionManager = new SelectionManager();
        this.portalRegistry = new ClaimPortalRegistry(Path.of("config", "goldclaim", "claim-portals.json"), this.config);
        this.loadLastWildLocations();
        this.loadPlayerHomes();
        ServerLifecycleEvents.SERVER_STARTING.register(this::ensureCustomGenerators);
        ServerWorldEvents.LOAD.register((server, world) -> {
            if (world.getRegistryKey() == World.END && hasBetterEnd()
                    && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("multiworld")) {
                this.registerRswEndGenerator(world);
            }
            if (world.getRegistryKey() == World.NETHER) {
                this.ensureCustomGenerators(server);
            }
            applyFireSpreadRule(world.getGameRules(), server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            this.claimManager.setRankResolver((uuid, name) -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
                return RankService.claimRank(uuid, name, player != null && player.hasPermissionLevel(2));
            });
            this.ensureCustomGenerators(server);
            this.rswResetService.initialize(System.currentTimeMillis());
            this.kitService.initialize(server);
            this.championshipService.load(server);
            this.heraldState = new HeraldStateStore(
                net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("goldclaim-herald.json"),
                this.existingPlayerIds(server), System.currentTimeMillis());
            this.collectionCatalog = CollectionCatalog.create();
            CollectionCatalog.seedCosmetics(server, this.existingPlayerIds(server), this.heraldState,
                this.collectionCatalog);
            RecordingPipeline.seedExistingMilestones(this.heraldState, this.collectionCatalog);
            this.hallOfFame = new HallOfFame(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(HallOfFame.CONFIG));
            this.kitsHttpServer = new KitsHttpServer(this.config.kitsHttpBindAddress, this.config.kitsHttpPort,
                task -> server.execute(task), uuid -> this.kitService.availability(server, uuid));
            this.kitsHttpServer.start();
            this.portalRegistry.syncToServer(server);
            this.forcePublicCommandPermissions(server);
            this.runGangsFixesLoad(server);
            this.initializeTestingWorlds = true;
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                server.execute(() -> {
                    this.kitService.initialize(server);
                    this.forcePublicCommandPermissions(server);
                    this.runGangsFixesLoad(server);
                });
            }

        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            this.championshipService.save();
            if (this.heraldState != null) {
                this.heraldState.close();
                this.heraldState = null;
            }
            this.collectionCatalog = null;
            if (this.hallOfFame != null) {
                this.hallOfFame.close();
                this.hallOfFame = null;
            }
            if (this.kitsHttpServer != null) {
                this.kitsHttpServer.stop();
                this.kitsHttpServer = null;
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                rememberRswLocation(player);
            }
            this.saveLastWildLocations();
            this.savePlayerHomes();
        });
        this.registerEvents();
        this.registerPvpGraveProtection();
        CollectionLogNetworking.register();
        CollectionLogBook.register();
        this.registerCommands();
        this.registerDisconnectCleanup();
        this.registerTickHandlers();
        GroundCleanup.register();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("enhancedcelestials")) {
            CelestialPolicy.register();
        }
        this.registerJoinHandler();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("placeholder-api")) {
            KitPlaceholders.register(this.kitService);
        }
        new RswMapSync(this.rswResetService::generation).register();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void registerPvpGraveProtection() {
        try {
            Class<?> listenerType = Class.forName("eu.pb4.graves.event.PlayerGraveCreationEvent");
            Class<?> resultType = Class.forName("eu.pb4.graves.event.PlayerGraveCreationEvent$CreationResult");
            Object allow = resultType.getField("ALLOW").get(null);
            Object block = resultType.getField("BLOCK_SILENT").get(null);
            Object listener = java.lang.reflect.Proxy.newProxyInstance(listenerType.getClassLoader(), new Class<?>[]{listenerType}, (proxy, method, arguments) -> {
                if (method.getName().equals("shouldCreate")) {
                    return arguments[0] instanceof ServerPlayerEntity player && shouldKeepInventoryOnDeath(player) ? block : allow;
                }
                return switch (method.getName()) {
                    case "toString" -> "GoldClaim PVP grave protection";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == arguments[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                };
            });
            ((net.fabricmc.fabric.api.event.Event)listenerType.getField("EVENT").get(null)).register(listener);
            LOGGER.info("Universal Graves inventory capture disabled only in {}.", PVP_DIMENSION);
        } catch (ClassNotFoundException absent) {
            LOGGER.info("Universal Graves is not installed; vanilla PVP inventory protection remains active.");
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not register PVP grave protection", failure);
        }
    }

    private void registerEvents() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity)) {
                return true;
            }
            ServerPlayerEntity victim = (ServerPlayerEntity)entity;
            Entity attacker = source.getAttacker();
            boolean attackerIsPlayer = attacker instanceof ServerPlayerEntity;
            boolean attackerInHub = attackerIsPlayer
                    && GoldClaimMod.isHubWorld(((ServerPlayerEntity)attacker).getServerWorld());
            return GoldClaimMod.shouldAllowPlayerDamage(
                    this.pendingHubTeleports.containsKey(victim.getUuid()),
                    this.config.hubFullyInvulnerable,
                    GoldClaimMod.isHubWorld(victim.getServerWorld()),
                    attackerIsPlayer,
                    attackerInHub
            );
        });
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            ItemStack usedStack = player.getStackInHand(hand);
            if (usedStack.isOf(Items.ARROW)) {
                if (world.isClient) {
                    return ActionResult.SUCCESS;
                }
                if (player instanceof ServerPlayerEntity) {
                    ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
                    BlockPos pos = hitResult.getBlockPos();
                    if (serverPlayer.isSneaking()) {
                        this.selectionManager.setPortalBase(serverPlayer.getUuid(), pos);
                        serverPlayer.sendMessage((Text)Text.literal((String)("Portal base selected at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ".")));
                        return ActionResult.SUCCESS;
                    }
                    this.identifyClaim(serverPlayer, world.getRegistryKey().getValue().toString(), pos);
                    return ActionResult.SUCCESS;
                }
                return ActionResult.PASS;
            }
            if (!(player instanceof ServerPlayerEntity)) {
                return ActionResult.PASS;
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            BlockPos pos = hitResult.getBlockPos();
            String dimension = world.getRegistryKey().getValue().toString();
            if (usedStack.isOf(this.config.getClaimToolItem())) {
                this.handleClaimSelection(serverPlayer, dimension, pos);
                return ActionResult.SUCCESS;
            }
            if (PVP_DIMENSION.equals(dimension)) {
                return ActionResult.PASS;
            }
            if (this.isUniversalGraveOwner(serverPlayer, world, pos)) {
                return ActionResult.PASS;
            }
            boolean fullAccess = this.canModifyClaim(serverPlayer, dimension, pos);
            if (!fullAccess && this.isSensitiveClaimBlock(world, pos, serverPlayer.getMainHandStack())) {
                this.deny(serverPlayer, "You cannot access containers or machines in this claim.");
                return ActionResult.FAIL;
            }
            if (!fullAccess && !this.claimManager.canInteract(serverPlayer.getUuid(), serverPlayer.getGameProfile().getName(), serverPlayer.hasPermissionLevel(2), dimension, pos.getX(), pos.getZ())) {
                this.deny(serverPlayer, "You cannot interact here. This area is claimed.");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (hand != Hand.MAIN_HAND || !player.getMainHandStack().isOf(Items.ARROW)) {
                return TypedActionResult.pass(player.getMainHandStack());
            }
            if (world.isClient) {
                return TypedActionResult.success(player.getMainHandStack());
            }
            if (!(player instanceof ServerPlayerEntity)) {
                return TypedActionResult.pass(player.getMainHandStack());
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            this.identifyClaim(serverPlayer, new BlockPos(serverPlayer.getBlockX(), serverPlayer.getBlockY(), serverPlayer.getBlockZ()));
            return TypedActionResult.success(player.getMainHandStack());
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (world.isClient) {
                return true;
            }
            String dimensionId = world.getRegistryKey().getValue().toString();
            if (PVP_DIMENSION.equals(dimensionId)) {
                if (player.hasPermissionLevel(2)) {
                    return true;
                }
                if (player instanceof ServerPlayerEntity) {
                    ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
                    this.deny(serverPlayer, "Only operators can break blocks in PVP.");
                }
                return false;
            }
            if (this.portalRegistry.isProtectedBase(dimensionId, pos.getX(), pos.getY(), pos.getZ())) {
                if (player instanceof ServerPlayerEntity) {
                    ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
                    this.deny(serverPlayer, "This portal base is locked. Use /claim portal remove <id> as an op.");
                }
                return false;
            }
            if (player instanceof ServerPlayerEntity serverPlayer && this.isUniversalGraveOwner(serverPlayer, world, pos)) {
                return true;
            }
            boolean allowed = player instanceof ServerPlayerEntity serverPlayer
                ? this.canModifyClaim(serverPlayer, dimensionId, pos)
                : this.claimManager.canModify(player.getUuid(), player.getGameProfile().getName(), player.hasPermissionLevel(2), dimensionId, pos.getX(), pos.getZ());
            if (!allowed && player instanceof ServerPlayerEntity) {
                ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
                this.deny(serverPlayer, "You cannot break blocks in this claim.");
            }
            return allowed;
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!this.config.protectEntityInteractions || world.isClient || !(player instanceof ServerPlayerEntity)) {
                return ActionResult.PASS;
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            BlockPos pos = entity.getBlockPos();
            String dimension = world.getRegistryKey().getValue().toString();
            if (PVP_DIMENSION.equals(dimension)) {
                return ActionResult.PASS;
            }
            if (!this.canModifyClaim(serverPlayer, dimension, pos)) {
                this.deny(serverPlayer, "You cannot use entities in this claim.");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity)) {
                return ActionResult.PASS;
            }
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
            String dimension = world.getRegistryKey().getValue().toString();
            if (PVP_DIMENSION.equals(dimension)) {
                return ActionResult.PASS;
            }
            if (entity instanceof ServerPlayerEntity) {
                if (dimension.equals(this.config.portalHubDimension)) {
                    this.deny(serverPlayer, "PvP is disabled in the hub.");
                    return ActionResult.FAIL;
                }
                return ActionResult.PASS;
            }
            boolean tamedPet = entity instanceof TameableEntity pet && pet.isTamed();
            if (!this.config.protectEntityInteractions
                    || !tamedPet && (entity instanceof Monster || entity.getType().getSpawnGroup() == SpawnGroup.MONSTER)) {
                return ActionResult.PASS;
            }
            BlockPos pos = entity.getBlockPos();
            if (!this.canModifyClaim(serverPlayer, dimension, pos)) {
                this.deny(serverPlayer, "You cannot damage entities in this claim.");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
    }

    private boolean isSensitiveClaimBlock(World world, BlockPos pos, ItemStack mainHandStack) {
        var blockEntity = world.getBlockEntity(pos);
        var block = world.getBlockState(pos).getBlock();
        if (blockEntity instanceof Inventory || blockEntity instanceof NamedScreenHandlerFactory
                || blockEntity instanceof SignBlockEntity
                || block instanceof AbstractCauldronBlock || block instanceof BeehiveBlock
                || block instanceof CampfireBlock || block instanceof ComposterBlock || block instanceof EnderChestBlock
                || block instanceof ComparatorBlock || block instanceof RepeaterBlock
                || block instanceof DaylightDetectorBlock || block instanceof NoteBlock
                || !mainHandStack.isEmpty() && mainHandStack.getItem() instanceof BlockItem
                    && OPENBLOCKS_ELEVATOR.equals(Registries.BLOCK.getId(block))) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (ItemStorage.SIDED.find(world, pos, side) != null
                    || FluidStorage.SIDED.find(world, pos, side) != null) {
                return true;
            }
        }
        return ItemStorage.SIDED.find(world, pos, null) != null
            || FluidStorage.SIDED.find(world, pos, null) != null;
    }

    public boolean canUseItemOnClaim(ServerPlayerEntity player, ItemUsageContext context) {
        World world = context.getWorld();
        if (!this.canUseItemAtClaim(player, world, context.getBlockPos())) {
            return false;
        }
        if (context.getStack().getItem() instanceof BlockItem) {
            BlockPos placed = new ItemPlacementContext(context).getBlockPos();
            return this.canUseItemAtClaim(player, world, placed);
        }
        return true;
    }

    public boolean canUseItemAtClaim(ServerPlayerEntity player, World world, BlockPos pos) {
        String dimension = world.getRegistryKey().getValue().toString();
        if (PVP_DIMENSION.equals(dimension)) {
            return true;
        }
        boolean allowed = this.canModifyClaim(player, dimension, pos);
        if (!allowed) {
            this.deny(player, "You cannot place blocks or use items in this claim.");
        }
        return allowed;
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            TrashCommand.register(dispatcher);
            MailboxService.register(dispatcher, registryAccess);
            dispatcher.register(CommandManager.literal("claim")
                .then(CommandManager.literal("trustlist")
                    .executes(ctx -> this.listClaimTrust(ctx.getSource()))));
            dispatcher.register(CommandManager.literal("claimblocks")
                .executes(ctx -> this.showClaimBlocks(ctx.getSource())));
            dispatcher.register(CommandManager.literal("gangskit")
                .then(CommandManager.literal("weekly_1").executes(ctx -> this.kitService.claim(ctx.getSource(), 0)))
                .then(CommandManager.literal("weekly_2").executes(ctx -> this.kitService.claim(ctx.getSource(), 1)))
                .then(CommandManager.literal("weekly_3").executes(ctx -> this.kitService.claim(ctx.getSource(), 2)))
                .then(CommandManager.literal("monthly").executes(ctx -> this.kitService.claim(ctx.getSource(), 3)))
                .then(CommandManager.literal("event").requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.argument("targets", net.minecraft.command.argument.EntityArgumentType.players())
                        .executes(ctx -> this.kitService.giveEvent(ctx.getSource(),
                            net.minecraft.command.argument.EntityArgumentType.getPlayers(ctx, "targets"))))));
            this.championshipService.register(dispatcher);
            CollectionLogCommand.register(dispatcher);
            dispatcher.register(CommandManager.literal("claim")
                .then(CommandManager.literal("trust")
                    .then(CommandManager.literal("all").executes(ctx -> this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.FULL, true)))
                    .then(CommandManager.literal("interact")
                        .then(CommandManager.literal("all").executes(ctx -> this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.INTERACT, true)))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                            .suggests(this::suggestOnlinePlayerNames)
                            .executes(ctx -> this.trustPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"), true))))
                    .then(CommandManager.literal("manager")
                        .then(CommandManager.literal("all").executes(ctx -> this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.MANAGER, true)))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                            .suggests(this::suggestOnlinePlayerNames)
                            .executes(ctx -> this.trustManager(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
                    .then(CommandManager.argument("player", StringArgumentType.word())
                        .suggests(this::suggestOnlinePlayerNames)
                        .executes(ctx -> this.trustPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
                .then(CommandManager.literal("untrust")
                    .then(CommandManager.literal("all").executes(ctx -> this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.FULL, false)))
                    .then(CommandManager.literal("interact")
                        .then(CommandManager.literal("all").executes(ctx -> this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.INTERACT, false)))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                            .suggests(this::suggestOnlinePlayerNames)
                            .executes(ctx -> this.untrustPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"), true))))
                    .then(CommandManager.literal("manager")
                        .then(CommandManager.literal("all").executes(ctx -> this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.MANAGER, false)))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                            .suggests(this::suggestOnlinePlayerNames)
                            .executes(ctx -> this.untrustManager(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
                    .then(CommandManager.argument("player", StringArgumentType.word())
                        .suggests(this::suggestOnlinePlayerNames)
                        .executes(ctx -> this.untrustPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"))))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"claim").executes(ctx -> this.sendHelp((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"help").executes(ctx -> this.sendHelp((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"info").executes(ctx -> this.showClaimInfo((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"visualize").executes(ctx -> this.visualizeClaimAtFeet((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"list").executes(ctx -> this.listClaims((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"expand").then(CommandManager.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)1)).executes(ctx -> this.expandClaimAtFeet((ServerCommandSource)ctx.getSource(), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"amount")))))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"admin").then(CommandManager.literal((String)"help").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource())))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"create").executes(ctx -> this.sendAdminCreateUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"x1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"x2", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z2", (ArgumentType)IntegerArgumentType.integer()).executes(ctx -> this.createAdminClaim((ServerCommandSource)ctx.getSource(), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x2"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z2"))))))))).then(CommandManager.literal((String)"unclaim").executes(ctx -> this.unclaimAdminAtFeet((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"trust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminTrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))))).then(CommandManager.literal((String)"untrust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminUntrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player"))))))).then(CommandManager.literal((String)"unclaim").executes(ctx -> this.unclaimAtFeet((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"trust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.trustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))))).then(CommandManager.literal((String)"untrust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.untrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"portal").then(CommandManager.literal((String)"help").executes(ctx -> this.sendPortalHelp((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"add").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.addClaimPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"addhub").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.addHubPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"remove").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.removeClaimPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"delete").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.removeClaimPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"list").executes(ctx -> this.listClaimPortals((ServerCommandSource)ctx.getSource())))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"adminclaim").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"help").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource())))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"create").executes(ctx -> this.sendAdminCreateUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"x1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"x2", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z2", (ArgumentType)IntegerArgumentType.integer()).executes(ctx -> this.createAdminClaim((ServerCommandSource)ctx.getSource(), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x2"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z2"))))))))).then(CommandManager.literal((String)"unclaim").executes(ctx -> this.unclaimAdminAtFeet((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"trust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminTrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))))).then(CommandManager.literal((String)"untrust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminUntrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player"))))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"goldclaimadmin").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"help").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource())))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"create").executes(ctx -> this.sendAdminCreateUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"x1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"x2", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z2", (ArgumentType)IntegerArgumentType.integer()).executes(ctx -> this.createAdminClaim((ServerCommandSource)ctx.getSource(), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x2"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z2"))))))))).then(CommandManager.literal((String)"unclaim").executes(ctx -> this.unclaimAdminAtFeet((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"trust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminTrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))))).then(CommandManager.literal((String)"untrust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminUntrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player"))))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"gcadmin").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"help").executes(ctx -> this.sendAdminHelp((ServerCommandSource)ctx.getSource())))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"create").executes(ctx -> this.sendAdminCreateUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"x1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z1", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"x2", (ArgumentType)IntegerArgumentType.integer()).then(CommandManager.argument((String)"z2", (ArgumentType)IntegerArgumentType.integer()).executes(ctx -> this.createAdminClaim((ServerCommandSource)ctx.getSource(), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z1"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x2"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z2"))))))))).then(CommandManager.literal((String)"unclaim").executes(ctx -> this.unclaimAdminAtFeet((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"trust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminTrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))))).then(CommandManager.literal((String)"untrust").then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.adminUntrustPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player"))))));
            for (String root : List.of("adminclaim", "goldclaimadmin", "gcadmin", "claim")) {
                var admin = CommandManager.literal(root.equals("claim") ? "admin" : root)
                    .then(CommandManager.literal("trustlist")
                        .executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.listClaimTrust(ctx.getSource()) : 0))
                    .then(CommandManager.literal("trust")
                        .then(CommandManager.literal("all").executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.FULL, true) : 0))
                        .then(CommandManager.literal("interact")
                            .then(CommandManager.literal("all").executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.INTERACT, true) : 0))
                            .then(CommandManager.argument("player", StringArgumentType.word()).suggests(this::suggestOnlinePlayerNames)
                                .executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.trustPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"), true) : 0)))
                        .then(CommandManager.literal("manager")
                            .then(CommandManager.literal("all").executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.MANAGER, true) : 0))
                            .then(CommandManager.argument("player", StringArgumentType.word()).suggests(this::suggestOnlinePlayerNames)
                                .executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.trustManager(ctx.getSource(), StringArgumentType.getString(ctx, "player")) : 0))))
                    .then(CommandManager.literal("untrust")
                        .then(CommandManager.literal("all").executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.FULL, false) : 0))
                        .then(CommandManager.literal("interact")
                            .then(CommandManager.literal("all").executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.INTERACT, false) : 0))
                            .then(CommandManager.argument("player", StringArgumentType.word()).suggests(this::suggestOnlinePlayerNames)
                                .executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.untrustPlayer(ctx.getSource(), StringArgumentType.getString(ctx, "player"), true) : 0)))
                        .then(CommandManager.literal("manager")
                            .then(CommandManager.literal("all").executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.setPublicTrust(ctx.getSource(), Claim.TrustLevel.MANAGER, false) : 0))
                            .then(CommandManager.argument("player", StringArgumentType.word()).suggests(this::suggestOnlinePlayerNames)
                                .executes(ctx -> this.requireAdminClaim(ctx.getSource()) ? this.untrustManager(ctx.getSource(), StringArgumentType.getString(ctx, "player")) : 0))));
                dispatcher.register(root.equals("claim") ? CommandManager.literal("claim").then(admin) : admin);
                var ranks = CommandManager.literal(root.equals("claim") ? "admin" : root);
                for (String rank : List.of("owner", "mod", "gang", "drifter", "drifters", "moderator")) {
                    String canonical = rank.equals("drifters") ? "drifter" : rank.equals("moderator") ? "mod" : rank;
                    ranks.then(CommandManager.literal("trust").then(CommandManager.literal("@" + rank)
                        .executes(ctx -> this.setAdminRankTrust(ctx.getSource(), canonical, true))));
                    ranks.then(CommandManager.literal("untrust").then(CommandManager.literal("@" + rank)
                        .executes(ctx -> this.setAdminRankTrust(ctx.getSource(), canonical, false))));
                }
                dispatcher.register(root.equals("claim") ? CommandManager.literal("claim").then(ranks) : ranks);
            }
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"gcportal").then(CommandManager.literal((String)"help").executes(ctx -> this.sendPortalHelp((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"add").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.addClaimPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"addhub").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.addHubPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"remove").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.removeClaimPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"delete").then(CommandManager.argument((String)"id", (ArgumentType)StringArgumentType.word()).executes(ctx -> this.removeClaimPortal((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"id")))))).then(CommandManager.literal((String)"list").executes(ctx -> this.listClaimPortals((ServerCommandSource)ctx.getSource()))));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("hub").executes(ctx -> this.teleportToHub((ServerCommandSource)ctx.getSource())));
            dispatcher.register(this.publicCommand("workshop").executes(ctx -> this.teleportToWorkshop(ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("wild").executes(ctx -> this.teleportToWild((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("pvp").executes(ctx -> this.teleportToTestingWorld((ServerCommandSource)ctx.getSource(), PVP_DIMENSION, "PVP", true)));
            dispatcher.register(this.publicCommand("rsw")
                .executes(ctx -> this.teleportToRsw(ctx.getSource()))
                .then(CommandManager.literal("dragon").requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("status")
                        .executes(ctx -> this.rswDragonFightService.status(ctx.getSource())))
                    .then(CommandManager.literal("reset")
                        .then(CommandManager.literal("confirm")
                            .executes(ctx -> this.rswDragonFightService.requestReset(ctx.getSource(), this.rswResetService)))))
                .then(CommandManager.literal("reset").requires(source -> source.hasPermissionLevel(2))
                    .executes(ctx -> this.requestRswReset(ctx.getSource()))));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("rtp").executes(ctx -> this.randomTeleport((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("randomteleport").executes(ctx -> this.randomTeleport((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)this.publicCommand("sethome").executes(ctx -> this.sendSetHomeUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).executes(ctx -> this.setHome((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name")))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"delhome").executes(ctx -> this.sendDelHomeUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"confirm").then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).suggests(this::suggestOwnHomeNames).executes(ctx -> this.confirmDeleteHome((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name")))))).then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).suggests(this::suggestOwnHomeNames).executes(ctx -> this.promptDeleteHome((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name")))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)this.publicCommand("home").executes(ctx -> this.sendHomeUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"list").requires(PUBLIC_COMMAND).executes(ctx -> this.listHomes((ServerCommandSource)ctx.getSource())))).then(CommandManager.literal((String)"public").requires(PUBLIC_COMMAND).then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).suggests(this::suggestOwnHomeNames).executes(ctx -> this.setHomeVisibility((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name"), true))))).then(CommandManager.literal((String)"private").requires(PUBLIC_COMMAND).then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).suggests(this::suggestOwnHomeNames).executes(ctx -> this.setHomeVisibility((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name"), false))))).then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).suggests(this::suggestOwnHomeNames).executes(ctx -> this.teleportToHome((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name")))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"phome").executes(ctx -> this.sendPublicHomeUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.literal((String)"list").executes(ctx -> this.listPublicHomes((ServerCommandSource)ctx.getSource())))).then(CommandManager.argument((String)"name", (ArgumentType)StringArgumentType.greedyString()).executes(ctx -> this.teleportToPublicHome((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"name")))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"tpa").executes(ctx -> this.sendTpaUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).suggests(this::suggestTeleportPlayerNames).executes(ctx -> this.requestTeleportToPlayer((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))));
            dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"tpahere").executes(ctx -> this.sendTpaHereUsage((ServerCommandSource)ctx.getSource()))).then(CommandManager.argument((String)"player", (ArgumentType)StringArgumentType.word()).suggests(this::suggestTeleportPlayerNames).executes(ctx -> this.requestTeleportPlayerHere((ServerCommandSource)ctx.getSource(), StringArgumentType.getString((CommandContext)ctx, (String)"player")))));
            dispatcher.register((LiteralArgumentBuilder)CommandManager.literal((String)"tpaccept").executes(ctx -> this.acceptTeleportRequest((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)CommandManager.literal((String)"tpdecline").executes(ctx -> this.declineTeleportRequest((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("tpdeny").executes(ctx -> this.declineTeleportRequest((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)CommandManager.literal((String)"servertps").executes(ctx -> this.showTps((ServerCommandSource)ctx.getSource())));
            dispatcher.register((LiteralArgumentBuilder)this.publicCommand("feed").executes(ctx -> this.feedPlayer((ServerCommandSource)ctx.getSource())));
            dispatcher.register(this.publicCommand("claimtool").executes(ctx -> ClaimToolState.give(ctx.getSource())));
        });
    }

    private LiteralArgumentBuilder<ServerCommandSource> publicCommand(String name) {
        return CommandManager.literal((String)name).requires(PUBLIC_COMMAND);
    }

    private void forcePublicCommandPermissions(MinecraftServer server) {
        HashMap<String, String> commandStatus = new HashMap<String, String>();
        for (String commandName : List.of("hub", "workshop", "wild", "pvp", "rtp", "randomteleport", "sethome", "delhome", "home", "phome", "tpa", "tpahere", "tpaccept", "tpdecline", "servertps", "feed", "claimtool")) {
            CommandNode node = server.getCommandManager().getDispatcher().getRoot().getChild(commandName);
            if (node != null) {
                this.forcePublicCommandTree(node);
                commandStatus.put(commandName, "public");
                continue;
            }
            commandStatus.put(commandName, "missing");
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            server.getCommandManager().sendCommandTree(player);
        }
        LOGGER.info("Command permissions: /hub={}, /workshop={}, /wild={}, /pvp={}, /rtp={}, /randomteleport={}, /sethome={}, /delhome={}, /home={}, /phome={}, /tpa={}, /tpahere={}, /tpaccept={}, /tpdecline={}, /servertps={}, /feed={} (server-side override active)", new Object[]{commandStatus.get("hub"), commandStatus.get("workshop"), commandStatus.get("wild"), commandStatus.get("pvp"), commandStatus.get("rtp"), commandStatus.get("randomteleport"), commandStatus.get("sethome"), commandStatus.get("delhome"), commandStatus.get("home"), commandStatus.get("phome"), commandStatus.get("tpa"), commandStatus.get("tpahere"), commandStatus.get("tpaccept"), commandStatus.get("tpdecline"), commandStatus.get("servertps"), commandStatus.get("feed")});
    }

    private void forcePublicCommandTree(CommandNode node) {
        ((CommandNodeAccessor)node).goldclaim$setRequirement(source -> true);
        for (Object child : node.getChildren()) {
            if (child instanceof CommandNode) {
                this.forcePublicCommandTree((CommandNode)child);
            }
        }
    }

    private void registerDisconnectCleanup() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            this.evacuateLegacyPlayer(newPlayer);
            rememberRswLocation(oldPlayer);
            this.selectionManager.clear(oldPlayer.getUuid());
            this.visualizationSessions.remove(oldPlayer.getUuid());
            this.pendingHubTeleports.remove(oldPlayer.getUuid());
            if (!alive && GoldClaimMod.isPvpWorld(oldPlayer.getServerWorld())) {
                newPlayer.getInventory().clone(oldPlayer.getInventory());
                newPlayer.experienceLevel = oldPlayer.experienceLevel;
                newPlayer.totalExperience = oldPlayer.totalExperience;
                newPlayer.experienceProgress = oldPlayer.experienceProgress;
                newPlayer.sendAbilitiesUpdate();
                this.teleportToHub(newPlayer, false);
                return;
            }
            // Only fall back to the hub on death when the player has no bed/anchor spawn point set;
            // otherwise let vanilla respawn them at their set spawn point.
            if (!alive && newPlayer.getSpawnPointPosition() == null) {
                this.teleportToHub(newPlayer, false);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> {
            ServerPlayerEntity player = handler.getPlayer();
            if (player != null) {
                RecordingPipeline.record(new RecordingPipeline.PlayerLeave(player, System.currentTimeMillis()), false);
                rememberRswLocation(player);
                this.playerBorderWorlds.remove(player.getUuid());
                this.pendingHubTeleports.remove(player.getUuid());
                this.clearTeleportRequestsForPlayer(player, server);
                this.rememberWildLocation(player);
            }
        }));
    }

    private void runGangsFixesLoad(MinecraftServer server) {
        server.getGameRules().get(GameRules.KEEP_INVENTORY).set(false, server);
        for (ServerWorld world : server.getWorlds()) {
            applyFireSpreadRule(world.getGameRules(), server);
        }

        ServerScoreboard scoreboard = server.getScoreboard();
        for (String teamName : new String[]{"rankbadges_owner", "rankbadges_mod", "rankbadges_player", "owner", "mod", "player"}) {
            Team team = scoreboard.getTeam(teamName);
            if (team != null) {
                team.setColor(Formatting.RESET);
            }
        }

        for (String objectiveName : new String[]{"gangs_time", "gangs_cycle_start", "gangs_claimed_w1", "gangs_claimed_w2",
                "gangs_claimed_w3", "gangs_claimed_m", "gangs_perm_w1", "gangs_perm_w2", "gangs_perm_w3", "gangs_perm_m", "gangs_temp"}) {
            if (scoreboard.getNullableObjective(objectiveName) == null) {
                scoreboard.addObjective(objectiveName, ScoreboardCriterion.DUMMY, Text.literal(objectiveName), ScoreboardCriterion.RenderType.INTEGER);
            }
        }

        this.applyDefaultGroupPermissions();
    }

    private void applyDefaultGroupPermissions() {
        String[][] permissions = {
            {"essentialcommands.nickname.self", "true"},
            {"essentialcommands.nickname.style.color", "true"},
            {"essentialcommands.nickname.style.fancy", "true"},
            {"essentialcommands.nickname.style.hover", "true"},
            {"essentialcommands.nickname.style.click", "true"},
            {"essentialcommands.feed.self", "true"},
            {"essentialcommands.home.self", "true"},
            {"essentialcommands.home.tp", "true"},
            {"essentialcommands.home.set", "true"},
            {"essentialcommands.home.delete", "true"},
            {"essentialcommands.rtp", "true"},
            {"essentialcommands.randomteleport", "true"},
            {"goldclaim.command.feed", "true"},
            {"goldclaim.command.home", "true"},
            {"goldclaim.command.sethome", "true"},
            {"goldclaim.command.delhome", "true"},
            {"goldclaim.command.rtp", "true"},
            {"goldclaim.command.randomteleport", "true"},
            {"goldclaim.command.pvp", "true"},
            {"universal_graves.list", "true"},
            {"gangshats.command.hat", "true"},
            {"gangshats.command.nick", "true"},
            {"gangsales.command.ec", "true"},
            {"skieskits.command.base", "true"},
            {"skieskits.command.claim", "true"},
            {"kits.kit.1_weekly_1", "true"},
            {"kits.kit.2_weekly_2", "false"},
            {"kits.kit.3_weekly_3", "false"},
            {"kits.kit.4_monthly", "false"},
            {"gangsales.command.gs", "true"},
            {"gangsales.command.gs.history", "true"},
            {"gangsales.command.gs.mine", "true"},
            {"gangsales.command.gs.add", "true"},
        };
        try {
            LuckPerms luckPerms = LuckPermsProvider.get();
            Group defaultGroup = luckPerms.getGroupManager().getGroup("default");
            if (defaultGroup == null) {
                LOGGER.warn("LuckPerms default group not found; skipping permission setup.");
                return;
            }
            for (String[] permission : permissions) {
                defaultGroup.data().add(Node.builder(permission[0]).value(Boolean.parseBoolean(permission[1])).build());
            }
            luckPerms.getGroupManager().saveGroup(defaultGroup).join();
        } catch (IllegalStateException e) {
            LOGGER.warn("LuckPerms API not available; skipping permission setup.", e);
        }
    }

    private void registerJoinHandler() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> {
            ServerPlayerEntity player = handler.getPlayer();
            boolean firstJoin = this.isFirstJoin(player, server);
            if (LegacyDimensionPolicy.isClosed(player.getServerWorld())) {
                this.evacuateLegacyPlayer(player);
            }
            this.kitService.join(player);
            this.championshipService.join(player);
            MailboxService.join(player);
            if (firstJoin) {
                this.giveFirstJoinTools(player);
            }
            RecordingPipeline.record(new RecordingPipeline.PlayerJoin(player, firstJoin, System.currentTimeMillis()), false);
            CollectionLogBook.join(player);
            this.assignDefaultRankTeam(player, server);
            this.pendingHubTeleports.put(player.getUuid(), 20);
            this.forcePublicCommandPermissions(server);
            server.getCommandManager().sendCommandTree(player);
            server.getCommandFunctionManager().getFunction(new Identifier("gangs_kits", "check_join_notify")).ifPresent(function ->
                server.getCommandFunctionManager().execute(function, player.getCommandSource().withLevel(2).withSilent())
            );
        }));
    }

    private Set<UUID> existingPlayerIds(MinecraftServer server) {
        Set<UUID> players = new HashSet<>();
        Path directory = server.getSavePath(WorldSavePath.PLAYERDATA);
        if (!Files.isDirectory(directory)) return players;
        try (var files = Files.list(directory)) {
            files.map(path -> path.getFileName().toString())
                .filter(name -> name.endsWith(".dat"))
                .map(name -> name.substring(0, name.length() - 4))
                .forEach(name -> {
                    try {
                        players.add(UUID.fromString(name));
                    } catch (IllegalArgumentException ignored) {
                        LOGGER.warn("Ignoring malformed player-data filename while seeding Herald state: {}", name);
                    }
                });
        } catch (IOException failure) {
            LOGGER.error("Could not seed existing players from {}.", directory, failure);
        }
        return players;
    }

    private void assignDefaultRankTeam(ServerPlayerEntity player, MinecraftServer server) {
        RankService.apply(player, server);
    }

    private boolean isFirstJoin(ServerPlayerEntity player, MinecraftServer server) {
        Path playerDataFile = server.getSavePath(WorldSavePath.PLAYERDATA).resolve(player.getUuidAsString() + ".dat");
        return !Files.exists(playerDataFile, new LinkOption[0]);
    }

    private void giveFirstJoinTools(ServerPlayerEntity player) {
        if (!this.config.giveClaimKitOnFirstJoin) {
            return;
        }
        ItemStack claimTool = new ItemStack((ItemConvertible)this.config.getClaimToolItem());
        claimTool.setCustomName((Text)Text.literal((String)"Claim Tool").setStyle(Style.EMPTY.withItalic(Boolean.valueOf(false))));
        this.setLore(claimTool, "Right-click two corners of land to create a claim.");
        ItemStack claimInspector = new ItemStack((ItemConvertible)Items.ARROW);
        claimInspector.setCustomName((Text)Text.literal((String)"Claim Inspector").setStyle(Style.EMPTY.withItalic(Boolean.valueOf(false))));
        this.setLore(claimInspector, "Right-click a block to see who owns this claim.");
        this.giveOrDrop(player, claimTool);
        this.giveOrDrop(player, claimInspector);
    }

    private void setLore(ItemStack stack, String line) {
        NbtCompound display = stack.getOrCreateSubNbt("display");
        NbtList loreList = new NbtList();
        MutableText loreText = Text.literal((String)line).setStyle(Style.EMPTY.withItalic(Boolean.valueOf(false)).withColor(Formatting.GRAY));
        loreList.add(NbtString.of(Text.Serializer.toJson((Text)loreText)));
        display.put("Lore", (NbtElement)loreList);
    }

    private void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private void registerTickHandlers() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            RecordingPipeline.flushNotices(server);
            if (this.heraldState != null && server.getTicks() % 100 == 0) {
                if (this.hallOfFame != null && !HallOfFame.testScope()) {
                    this.weeklyRecap.tick(this.heraldState, this.hallOfFame::priority, System.currentTimeMillis());
                }
                this.heraldState.flushAsync();
            }
            if (this.heraldState != null && this.hallOfFame != null && !HallOfFame.testScope()
                    && server.getTicks() % 1200 == 0) {
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    RecordingPipeline.playtime(this.heraldState, this.hallOfFame::priority, player.getUuid(),
                        player.getGameProfile().getName(),
                        player.getStatHandler().getStat(Stats.CUSTOM, Stats.PLAY_TIME),
                        !player.isCreative() && !player.isSpectator());
                }
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                this.evacuateLegacyPlayer(player);
            }
            if (this.initializeTestingWorlds) {
                this.initializeTestingWorlds = false;
                this.ensureTestingWorlds(server);
            }
            if (++this.worldMaintenanceTicks >= 1200) {
                this.worldMaintenanceTicks = 0;
                this.maintainTestingWorlds(server);
            }
            this.rswResetService.tick(server,
                playerToEvacuate -> this.teleportToHub(playerToEvacuate, false, false),
                (activeServer, seed) -> {
                    this.createMultiworld(activeServer, RSW_DIMENSION, "NORMAL", seed);
                    this.createMultiworld(activeServer, RSW_NETHER_DIMENSION, "NETHER", seed);
                    this.createMultiworld(activeServer, RSW_THE_END_DIMENSION, "THE_END", seed,
                        hasBetterEnd() ? RswEndBiomeSource.GENERATOR_ID : null);
                },
                activeServer -> {
                    for (String rswDim : RSW_DIMENSIONS) {
                        ServerWorld rswWorld = this.getWorld(activeServer, rswDim);
                        if (rswWorld != null) {
                            applyFireSpreadRule(rswWorld.getGameRules(), activeServer);
                        }
                        this.applyWorldBorder(activeServer, rswDim, rswBorder(rswDim));
                    }
                    ServerWorld rswEnd = this.getWorld(activeServer, RSW_THE_END_DIMENSION);
                    if (rswEnd != null) {
                        RswDragonFightService.ensureDragonFight(rswEnd);
                    }
                    return rswEnd != null && this.rswEndCities.prepare(rswEnd);
                });
            this.rswEntrySearch.tick();
            this.teleportPreparation.tick();
            this.rswDragonFightService.tick(server, this.rswResetService);
            this.championshipService.tick(server);
            if (server.getTicks() % 20 == 0) {
                DifficultySync.sync(server);
            }
            boolean runPlayerMaintenance = false;
            if (++this.playerMaintenanceTicks >= 20) {
                this.playerMaintenanceTicks = 0;
                runPlayerMaintenance = true;
                ServerScoreboard scoreboard = server.getScoreboard();
                ScoreboardObjective objective = scoreboard.getNullableObjective("gangs_time");
                if (objective == null) {
                    objective = scoreboard.addObjective("gangs_time", ScoreboardCriterion.DUMMY, Text.literal("Gangs Time"), ScoreboardCriterion.RenderType.INTEGER);
                }
                scoreboard.getPlayerScore("#epoch", objective).setScore((int)(System.currentTimeMillis() / 1000L));
                this.kitService.tick(server);
            }

            ServerPlayerEntity player;
            if (!this.pendingTeleportRequestsByTarget.isEmpty()) {
                long now = System.currentTimeMillis();
                Iterator<Map.Entry<UUID, TeleportRequest>> requestIterator = this.pendingTeleportRequestsByTarget.entrySet().iterator();
                while (requestIterator.hasNext()) {
                    ServerPlayerEntity target;
                    Map.Entry<UUID, TeleportRequest> entry2 = requestIterator.next();
                    TeleportRequest request = entry2.getValue();
                    if (now - request.createdAtMs < 60000L) continue;
                    requestIterator.remove();
                    this.pendingTeleportRequestTargetByRequester.remove(request.requesterUuid);
                    ServerPlayerEntity requester = server.getPlayerManager().getPlayer(request.requesterUuid);
                    if (requester != null) {
                        requester.sendMessage((Text)Text.literal((String)("Your teleport request to " + request.targetName + " expired.")), false);
                    }
                    if ((target = server.getPlayerManager().getPlayer(request.targetUuid)) == null) continue;
                    target.sendMessage((Text)Text.literal((String)("Teleport request from " + request.requesterName + " expired.")), false);
                }
            }
            if (!this.pendingHubTeleports.isEmpty()) {
                Iterator<Map.Entry<UUID, Integer>> pendingIterator = this.pendingHubTeleports.entrySet().iterator();
                while (pendingIterator.hasNext()) {
                    Map.Entry<UUID, Integer> entry = pendingIterator.next();
                    player = server.getPlayerManager().getPlayer(entry.getKey());
                    if (player == null || player.isDisconnected()) {
                        pendingIterator.remove();
                        continue;
                    }
                    // Fiw restores pre-verification coordinates, even after a dimension change.
                    if (LoginVerification.isPending(player.getUuid())) continue;
                    int ticksRemaining = entry.getValue() - 1;
                    if (ticksRemaining > 0) {
                        entry.setValue(ticksRemaining);
                        continue;
                    }
                    pendingIterator.remove();
                    this.teleportToHub(player, true, false);
                }
            }
            if (!this.visualizationSessions.isEmpty()) {
                Iterator<Map.Entry<UUID, VisualizationSession>> iterator = this.visualizationSessions.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<UUID, VisualizationSession> entry = iterator.next();
                    player = server.getPlayerManager().getPlayer(entry.getKey());
                    if (player == null || player.isDisconnected()) {
                        iterator.remove();
                        continue;
                    }
                    VisualizationSession session = entry.getValue();
                    this.renderClaimOutlineFrame(player, session.claim, session.phase);
                    ++session.phase;
                    --session.ticksRemaining;
                    if (session.ticksRemaining > 0) continue;
                    iterator.remove();
                }
            }
            if (runPlayerMaintenance) {
                for (ServerPlayerEntity player2 : server.getPlayerManager().getPlayerList()) {
                    String dimensionId = player2.getServerWorld().getRegistryKey().getValue().toString();
                    if (!dimensionId.equals(this.playerBorderWorlds.put(player2.getUuid(), dimensionId))) {
                        this.syncPlayerBorder(player2);
                    }
                    if (isRswWorld(dimensionId) && this.rswResetService.isClosed()) {
                        this.teleportToHub(player2, false, false);
                        continue;
                    }
                    if (RSW_DIMENSION.equals(dimensionId)
                            && !player2.getServerWorld().getWorldBorder().contains(player2.getBoundingBox())) {
                        if (this.rswEntrySearch.isPending(player2.getUuid())) continue;
                        ServerWorld rswWorld = player2.getServerWorld();
                        Vec3d inside = this.borderReturnTarget(rswWorld, player2, player2.getX(), player2.getZ());
                        if (inside == null) {
                            this.rswEntrySearch.requestDeferred(player2.getCommandSource(), player2, rswWorld,
                                this.config.rswEntrySearchRadius);
                            continue;
                        }
                        player2.teleport(rswWorld, inside.x, inside.y, inside.z, player2.getYaw(), player2.getPitch());
                        player2.fallDistance = 0.0f;
                        this.syncPlayerBorder(player2);
                        player2.sendMessage(Text.literal("You were outside the RSW border and were moved back inside it."), false);
                    }
                    if (PVP_DIMENSION.equals(dimensionId)) {
                        if (this.playersInPvp.add(player2.getUuid())) {
                            this.disablePvpFlight(player2);
                        }
                    } else {
                        this.playersInPvp.remove(player2.getUuid());
                    }
                    this.updateClaimEntryNotification(player2);
                }
            }
        });
    }

    private static boolean hasBetterEnd() {
        var loader = net.fabricmc.loader.api.FabricLoader.getInstance();
        return loader.isModLoaded("betterend") && loader.isModLoaded("bclib");
    }

    private void registerRswEndGenerator(ServerWorld end) {
        try {
            if (this.rswEndGenerator == null) {
                this.rswEndGenerator = RswEndBiomeSource.createGenerator(end);
            }
            this.invokeStatic(Class.forName("me.isaiah.multiworld.command.CreateCommand"),
                "registerCustomGenerator", new Identifier(RswEndBiomeSource.GENERATOR_ID), this.rswEndGenerator);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot register the RSW-only BetterEnd biome generator", failure);
        }
    }

    private void ensureCustomGenerators(MinecraftServer server) {
        try {
            Class<?> createCommandClass = Class.forName("me.isaiah.multiworld.command.CreateCommand");
            ServerWorld nether = server.getWorld(World.NETHER);
            if (nether != null) {
                ChunkGenerator netherGen = nether.getChunkManager().getChunkGenerator();
                Identifier rswNetherId = new Identifier("gangs", "rsw_nether");
                for (Method m : createCommandClass.getMethods()) {
                    if (m.getName().equals("registerCustomGenerator") && m.getParameterCount() == 2) {
                        m.invoke(null, rswNetherId, netherGen);
                        break;
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Failed to register custom RSW Nether generator", e);
        }
    }

    private void ensureTestingWorlds(MinecraftServer server) {
        this.ensureCustomGenerators(server);
        this.createMultiworldIfMissing(server, PVP_DIMENSION, "VOID");
        if (!this.rswResetService.isClosed()) {
            this.createMultiworldIfMissing(server, RSW_DIMENSION, "NORMAL");
            this.createMultiworldIfMissing(server, RSW_NETHER_DIMENSION, "NETHER");
            this.createMultiworldIfMissing(server, RSW_THE_END_DIMENSION, "THE_END");
        }
        this.applyWorldBorder(server, PVP_DIMENSION, 1000.0);
        if (this.config.hubBorderEnabled) {
            this.applyHubBorder(server);
        }
        for (String rswDim : RSW_DIMENSIONS) {
            this.applyWorldBorder(server, rswDim, rswBorder(rswDim));
            ServerWorld rswWorld = this.getWorld(server, rswDim);
            if (rswWorld != null) {
                applyFireSpreadRule(rswWorld.getGameRules(), server);
            }
        }
        ServerWorld rswEnd = this.getWorld(server, RSW_THE_END_DIMENSION);
        if (rswEnd != null) {
            RswDragonFightService.ensureDragonFight(rswEnd);
        }
        this.applyPvpWorldRules(server);
    }

    static void applyFireSpreadRule(GameRules rules, MinecraftServer server) {
        rules.get(GameRules.DO_FIRE_TICK).set(false, server);
    }

    private void applyPvpWorldRules(MinecraftServer server) {
        ServerWorld pvpWorld = this.getWorld(server, PVP_DIMENSION);
        if (pvpWorld == null) {
            return;
        }
        if (pvpWorld.getGameRules() == server.getOverworld().getGameRules()) {
            LOGGER.error("PVP shares overworld gamerules; refusing to freeze other dimensions' weather and daylight.");
            return;
        }
        if (this.configuredPvpDaylightWorld != pvpWorld) {
            pvpWorld.setTimeOfDay(6000L);
            pvpWorld.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(false, server);
            this.configuredPvpDaylightWorld = pvpWorld;
        }
        if (this.configuredPvpWeatherWorld != pvpWorld) {
            pvpWorld.getGameRules().get(GameRules.DO_WEATHER_CYCLE).set(false, server);
            pvpWorld.setWeather(0, 0, false, false);
            this.configuredPvpWeatherWorld = pvpWorld;
        }
        for (ServerPlayerEntity player : pvpWorld.getPlayers()) {
            this.disablePvpFlight(player);
        }
    }

    private void disablePvpFlight(ServerPlayerEntity player) {
        if (player.getAbilities().creativeMode) {
            return;
        }
        boolean changed = player.getAbilities().flying;
        player.getAbilities().flying = false;
        if (changed) {
            player.sendAbilitiesUpdate();
        }
    }

    private void maintainTestingWorlds(MinecraftServer server) {
        this.ensureTestingWorlds(server);
    }

    private void createMultiworldIfMissing(MinecraftServer server, String dimensionId, String generatorName) {
        if (this.getWorld(server, dimensionId) != null) {
            return;
        }
        this.createMultiworld(server, dimensionId, generatorName, ThreadLocalRandom.current().nextLong());
    }

    private void createMultiworld(MinecraftServer server, String dimensionId, String generatorName, long seed) {
        this.createMultiworld(server, dimensionId, generatorName, seed, null);
    }

    private void createMultiworld(MinecraftServer server, String dimensionId, String generatorName, long seed,
                                 String customGenerator) {
        try {
            Class<?> createCommandClass = Class.forName("me.isaiah.multiworld.command.CreateCommand");
            Class<?> multiworldClass = Class.forName("me.isaiah.multiworld.MultiworldMod");
            this.ensureCustomGenerators(server);
            Object generator = this.invokeStatic(createCommandClass, "get_chunk_gen", server,
                customGenerator == null ? generatorName : customGenerator);
            if (generator == null) {
                throw new IllegalStateException("Unknown Multiworld generator: " + generatorName);
            }
            if (customGenerator != null && customGenerator.equals(RswEndBiomeSource.GENERATOR_ID)
                    && !(((ChunkGenerator)generator).getBiomeSource() instanceof RswEndBiomeSource)) {
                throw new IllegalStateException("RSW BetterEnd generator was not registered");
            }
            Identifier dimTypeId = (Identifier) this.invokeStatic(createCommandClass, "get_dim_id", generatorName);
            if (dimTypeId == null) {
                dimTypeId = new Identifier("minecraft", "overworld");
            }
            ServerWorld world = (ServerWorld)this.invokeStatic(multiworldClass, "create_world", dimensionId,
                dimTypeId, generator, server.getSaveProperties().getDifficulty(), seed);
            this.invokeStatic(createCommandClass, "make_config", world, generatorName, seed,
                customGenerator != null ? customGenerator : ("VOID".equals(generatorName) ? generatorName : null));
        }
        catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Could not create {} with Multiworld generator {}.", dimensionId, generatorName, e);
        }
        if (this.getWorld(server, dimensionId) == null) {
            LOGGER.error("Multiworld creation returned without loading {}.", dimensionId);
        }
    }

    private Object invokeStatic(Class<?> owner, String methodName, Object... arguments) throws ReflectiveOperationException {
        for (Method method : owner.getMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == arguments.length) {
                return method.invoke(null, arguments);
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + methodName);
    }

    static double rswBorder(String dimensionId) {
        return RSW_DIMENSION.equals(dimensionId) ? RSW_OVERWORLD_BORDER : RSW_OTHER_BORDER;
    }

    private void applyHubBorder(MinecraftServer server) {
        if (!"gangs:hub".equals(this.config.portalHubDimension)) {
            LOGGER.error("Hub border not applied: configured hub {} is not gangs:hub", this.config.portalHubDimension);
            return;
        }
        ServerWorld world = this.getWorld(server, this.config.portalHubDimension);
        if (world == null) {
            LOGGER.error("Hub border not applied: configured hub {} is not loaded", this.config.portalHubDimension);
            return;
        }
        if (!world.getDimensionEntry().matchesKey(RegistryKey.of(RegistryKeys.DIMENSION_TYPE,
                new Identifier("gangssnow", "hub")))) {
            LOGGER.debug("Christmas hub border skipped: hub is not the seasonal dimension type.");
            return;
        }
        for (ServerWorld other : server.getWorlds()) {
            if (other != world && other.getWorldBorder() == world.getWorldBorder()) {
                LOGGER.error("Hub border not applied: configured hub {} shares a border with {}",
                    this.config.portalHubDimension, other.getRegistryKey().getValue());
                return;
            }
        }
        var border = world.getWorldBorder();
        if (border.getCenterX() != 1.0 || border.getCenterZ() != 141.0 || border.getSize() != 400.0
                || border.getWarningBlocks() != 0) {
            border.setCenter(1.0, 141.0);
            border.setSize(400.0);
            border.setWarningBlocks(0);
            LOGGER.info("Christmas hub border set to X=-199..201, Z=-59..341.");
            for (ServerPlayerEntity player : world.getPlayers()) {
                this.syncPlayerBorder(player);
            }
        }
    }

    private void applyWorldBorder(MinecraftServer server, String dimensionId, double size) {
        ServerWorld world = this.getWorld(server, dimensionId);
        if (world == null) {
            return;
        }
        world.getWorldBorder().setCenter(0.0, 0.0);
        world.getWorldBorder().setSize(size);
        world.getWorldBorder().setWarningBlocks(isRswWorld(dimensionId) ? 50 : 0);
        world.getWorldBorder().setWarningTime(15);
        for (ServerPlayerEntity player : world.getPlayers()) {
            this.syncPlayerBorder(player);
        }
    }

    private void syncPlayerBorder(ServerPlayerEntity player) {
        player.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.WorldBorderInitializeS2CPacket(player.getServerWorld().getWorldBorder()));
    }

    private ServerWorld getWorld(MinecraftServer server, String dimensionId) {
        Identifier id = Identifier.tryParse(dimensionId);
        if (id == null) {
            return null;
        }
        RegistryKey<World> key = RegistryKey.of(RegistryKeys.WORLD, id);
        return server.getWorld(key);
    }

    private void rememberWildLocation(ServerPlayerEntity player) {
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        if (!OVERWORLD_DIMENSION.equals(dimension)) {
            return;
        }
        this.rememberWildLocationFromPosition(player.getUuid(), dimension, player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
    }

    private void rememberWildLocationFromPosition(UUID playerUuid, String dimension, double x, double y, double z, float yaw, float pitch) {
        SavedLocation nextLocation = new SavedLocation(dimension, x, y, z, yaw, pitch);
        SavedLocation currentLocation = this.lastWildLocations.get(playerUuid);
        if (nextLocation.equals(currentLocation)) {
            return;
        }
        this.lastWildLocations.put(playerUuid, nextLocation);
        this.saveLastWildLocations();
    }

    private void loadLastWildLocations() {
        this.lastWildLocations.clear();
        if (!Files.exists(this.lastWildLocationsPath, new LinkOption[0])) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(this.lastWildLocationsPath);){
            JsonElement root = JsonParser.parseReader((Reader)reader);
            if (!root.isJsonArray()) {
                return;
            }
            for (JsonElement element : root.getAsJsonArray()) {
                JsonObject obj;
                if (!element.isJsonObject() || !(obj = element.getAsJsonObject()).has("playerUuid") || !obj.has("worldId") || !obj.has("x") || !obj.has("y") || !obj.has("z")) continue;
                try {
                    UUID playerUuid = UUID.fromString(obj.get("playerUuid").getAsString());
                    SavedLocation location = new SavedLocation(obj.get("worldId").getAsString(), obj.get("x").getAsDouble(), obj.get("y").getAsDouble(), obj.get("z").getAsDouble(), obj.has("yaw") ? obj.get("yaw").getAsFloat() : 0.0f, obj.has("pitch") ? obj.get("pitch").getAsFloat() : 0.0f);
                    this.lastWildLocations.put(playerUuid, location);
                }
                catch (IllegalArgumentException illegalArgumentException) {}
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }

    private void saveLastWildLocations() {
        try {
            Files.createDirectories(this.lastWildLocationsPath.getParent(), new FileAttribute[0]);
            try (BufferedWriter writer = Files.newBufferedWriter(this.lastWildLocationsPath, new OpenOption[0]);){
                JsonArray entries = new JsonArray();
                for (Map.Entry<UUID, SavedLocation> entry : this.lastWildLocations.entrySet()) {
                    SavedLocation location = entry.getValue();
                    JsonObject obj = new JsonObject();
                    obj.addProperty("playerUuid", entry.getKey().toString());
                    obj.addProperty("worldId", location.worldId);
                    obj.addProperty("x", (Number)location.x);
                    obj.addProperty("y", (Number)location.y);
                    obj.addProperty("z", (Number)location.z);
                    obj.addProperty("yaw", (Number)Float.valueOf(location.yaw));
                    obj.addProperty("pitch", (Number)Float.valueOf(location.pitch));
                    entries.add((JsonElement)obj);
                }
                GSON.toJson((JsonElement)entries, (Appendable)writer);
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }

    private void updateClaimEntryNotification(ServerPlayerEntity player) {
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        Optional<Claim> claimOpt = this.claimManager.getClaimAt(dimension, player.getBlockX(), player.getBlockZ());
        String currentKey = claimOpt.map(this::claimKey).orElse("");
        String previousKey = this.lastClaimNotificationByPlayer.get(player.getUuid());
        if (currentKey.isEmpty()) {
            this.lastClaimNotificationByPlayer.remove(player.getUuid());
            return;
        }
        if (!currentKey.equals(previousKey)) {
            Claim claim = claimOpt.get();
            player.sendMessage((Text)Text.literal((String)("You entered " + this.getClaimOwnerLabel(claim) + " in " + this.getClaimDimensionLabel(claim.dimension) + ".")), true);
            this.lastClaimNotificationByPlayer.put(player.getUuid(), currentKey);
        }
    }

    private String claimKey(Claim claim) {
        return claim.dimension + "|" + claim.minX + "|" + claim.maxX + "|" + claim.minZ + "|" + claim.maxZ + "|" + claim.ownerUuid + "|" + claim.adminClaim;
    }

    private String getClaimOwnerLabel(Claim claim) {
        if (claim.adminClaim) {
            return "an admin claim";
        }
        if (claim.ownerName != null && !claim.ownerName.isBlank()) {
            return claim.ownerName + "'s claim";
        }
        return "a player claim (owner: " + claim.ownerUuid + ")";
    }

    private void handleClaimSelection(ServerPlayerEntity player, String dimension, BlockPos currentPos) {
        UUID playerUuid = player.getUuid();
        Optional<BlockPos> firstCorner = this.selectionManager.getFirstCorner(playerUuid);
        if (firstCorner.isEmpty()) {
            this.selectionManager.setFirstCorner(playerUuid, currentPos);
            player.sendMessage((Text)Text.literal((String)("First corner set at " + currentPos.getX() + ", " + currentPos.getZ() + ". Right-click second corner with your gold shovel.")));
            return;
        }
        BlockPos first = firstCorner.get();
        int minX = Math.min(first.getX(), currentPos.getX());
        int maxX = Math.max(first.getX(), currentPos.getX());
        int minZ = Math.min(first.getZ(), currentPos.getZ());
        int maxZ = Math.max(first.getZ(), currentPos.getZ());
        ClaimManager.CreateResult result = this.claimManager.createClaim(playerUuid, player.getName().getString(), dimension, minX, maxX, minZ, maxZ);
        if (!result.success()) {
            if (result.error() == ClaimManager.CreateError.TOO_SMALL) {
                player.sendMessage((Text)Text.literal((String)("Claim too small. Minimum size is " + this.config.minimumClaimWidth + "x" + this.config.minimumClaimDepth + ".")));
            } else if (result.error() == ClaimManager.CreateError.CLAIM_LIMIT_EXCEEDED) {
                player.sendMessage((Text)Text.literal((String)("Claim limit exceeded. Max blocks per dimension is " + this.config.maxClaimBlocksPerPlayerPerDimension + ".")));
            } else {
                player.sendMessage((Text)Text.literal((String)"That area overlaps an existing claim."));
            }
            this.selectionManager.clear(playerUuid);
            return;
        }
        this.selectionManager.clear(playerUuid);
        int width = maxX - minX + 1;
        int depth = maxZ - minZ + 1;
        player.sendMessage((Text)Text.literal((String)("Claim created: " + width + "x" + depth + " from [" + minX + "," + minZ + "] to [" + maxX + "," + maxZ + "].")));
        this.claimManager.getClaimAt(dimension, player.getBlockX(), player.getBlockZ()).ifPresent(claim -> this.showClaimOutline(player, (Claim)claim));
    }

    private int sendHelp(ServerCommandSource source) {
        source.sendFeedback(() -> Text.literal((String)("Claim tool: hold a gold shovel, right-click 2 corners to claim (minimum " + this.config.minimumClaimWidth + "x" + this.config.minimumClaimDepth + ", max " + this.config.maxClaimBlocksPerPlayerPerDimension + " blocks per dimension).")), false);
        source.sendFeedback(() -> Text.literal((String)"Commands: /claim info, /claim visualize, /claim expand <amount>, /claim list, /claim trust <player|uuid>, /claim trust interact <player|uuid>, /claim trust manager <player|uuid>, /claim untrust <player|uuid>, /claim untrust interact <player|uuid>, /claim untrust manager <player|uuid>, /claim unclaim"), false);
        source.sendFeedback(() -> Text.literal("View claim permissions: /claim trustlist. View your claim-block allowance: /claimblocks."), false);
        source.sendFeedback(() -> Text.literal((String)"Homes: /sethome <name>, /home <name>, /home list, /delhome <name>, /home public <name>, /home private <name>, /phome <name>, /phome list (up to 10 per player)"), false);
        source.sendFeedback(() -> Text.literal((String)"Admin: /claim admin help"), false);
        return 1;
    }

    private int sendSetHomeUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /sethome <name>"));
        return 0;
    }

    private int sendDelHomeUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /delhome <name> or /delhome confirm <name>"));
        return 0;
    }

    private int sendHomeUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /home <name>, /home list, /home public <name>, /home private <name>"));
        return 0;
    }

    private int sendPublicHomeUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /phome <name> or /phome list"));
        return 0;
    }

    private int sendTpaUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /tpa <player>"));
        return 0;
    }

    private int sendTpaHereUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /tpahere <player>"));
        return 0;
    }

    private int requestTeleportToPlayer(ServerCommandSource source, String targetName) {
        return this.createTeleportRequest(source, targetName, TeleportRequestType.REQUESTER_TO_TARGET);
    }

    private int requestTeleportPlayerHere(ServerCommandSource source, String targetName) {
        return this.createTeleportRequest(source, targetName, TeleportRequestType.TARGET_TO_REQUESTER);
    }

    private int createTeleportRequest(ServerCommandSource source, String targetName, TeleportRequestType requestType) {
        ServerPlayerEntity previousRequester;
        TeleportRequest replacedIncoming;
        ServerPlayerEntity previousTarget;
        ServerPlayerEntity requester;
        try {
            requester = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        ServerPlayerEntity target = source.getServer().getPlayerManager().getPlayer(targetName);
        if (target == null) {
            source.sendError((Text)Text.literal((String)("Player is not online: " + targetName)));
            return 0;
        }
        if (target.getUuid().equals(requester.getUuid())) {
            source.sendError((Text)Text.literal((String)"You cannot send a teleport request to yourself."));
            return 0;
        }
        TeleportRequest replacedOutgoing = this.removeTeleportRequestByRequester(requester.getUuid());
        if (replacedOutgoing != null && (previousTarget = source.getServer().getPlayerManager().getPlayer(replacedOutgoing.targetUuid)) != null) {
            previousTarget.sendMessage((Text)Text.literal((String)(requester.getName().getString() + " cancelled their previous teleport request.")), false);
        }
        if ((replacedIncoming = this.removeTeleportRequestByTarget(target.getUuid())) != null && (previousRequester = source.getServer().getPlayerManager().getPlayer(replacedIncoming.requesterUuid)) != null) {
            previousRequester.sendMessage((Text)Text.literal((String)(target.getName().getString() + " already had a pending request. Yours was replaced.")), false);
        }
        ServerPlayerEntity destinationPlayer = requestType == TeleportRequestType.REQUESTER_TO_TARGET ? target : requester;
        TeleportRequest request = new TeleportRequest(requester.getUuid(), requester.getName().getString(), target.getUuid(), target.getName().getString(), requestType, System.currentTimeMillis(), destinationPlayer, this.rswResetService.generation());
        this.pendingTeleportRequestsByTarget.put(target.getUuid(), request);
        this.pendingTeleportRequestTargetByRequester.put(requester.getUuid(), target.getUuid());
        if (requestType == TeleportRequestType.REQUESTER_TO_TARGET) {
            requester.sendMessage((Text)Text.literal((String)("Teleport request sent to " + target.getName().getString() + ".")), false);
            this.sendTeleportRequestPrompt(target, request, Text.literal((String)(requester.getName().getString() + " wants to teleport to your exact position and facing when you accept. ")));
        } else {
            requester.sendMessage((Text)Text.literal((String)("Teleport-here request sent to " + target.getName().getString() + ".")), false);
            this.sendTeleportRequestPrompt(target, request, Text.literal((String)(requester.getName().getString() + " wants you to teleport to their saved position and facing from when they sent this request. ")));
        }
        return 1;
    }

    private void sendTeleportRequestPrompt(ServerPlayerEntity target, TeleportRequest request, MutableText prefix) {
        MutableText prompt = Text.empty();
        prompt.append((Text)prefix.formatted(Formatting.YELLOW));
        prompt.append((Text)this.actionButton("[Accept]", "/tpaccept", Formatting.GREEN, "Accept teleport request from " + request.requesterName));
        prompt.append(ScreenTexts.SPACE);
        prompt.append((Text)this.actionButton("[Decline]", "/tpdecline", Formatting.RED, "Decline teleport request from " + request.requesterName));
        target.sendMessage((Text)prompt, false);
        this.playTeleportRequestPing(target);
    }

    private void playTeleportRequestPing(ServerPlayerEntity target) {
        RegistryEntry<net.minecraft.sound.SoundEvent> sound = SoundEvents.BLOCK_NOTE_BLOCK_PLING;
        target.networkHandler.sendPacket((Packet)new PlaySoundS2CPacket(sound, SoundCategory.MASTER, target.getX(), target.getY(), target.getZ(), 1.0f, 1.5f, target.getWorld().getRandom().nextLong()));
    }

    private int acceptTeleportRequest(ServerCommandSource source) {
        ServerPlayerEntity target;
        try {
            target = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        TeleportRequest request = this.removeTeleportRequestByTarget(target.getUuid());
        if (request == null) {
            source.sendError((Text)Text.literal((String)"You have no pending teleport requests."));
            return 0;
        }
        ServerPlayerEntity requester = source.getServer().getPlayerManager().getPlayer(request.requesterUuid);
        if (requester == null) {
            target.sendMessage((Text)Text.literal((String)"That player is no longer online."), false);
            return 0;
        }
        ServerPlayerEntity teleportingPlayer = request.requestType == TeleportRequestType.REQUESTER_TO_TARGET ? requester : target;
        ServerPlayerEntity destinationPlayer = request.requestType == TeleportRequestType.REQUESTER_TO_TARGET ? target : requester;
        if (!this.preparePlayerTeleport(teleportingPlayer, destinationPlayer, request)) return 0;
        requester.sendMessage((Text)Text.literal((String)(target.getName().getString() + " accepted your teleport request.")), false);
        target.sendMessage((Text)Text.literal((String)("You accepted " + requester.getName().getString() + "'s teleport request.")), false);
        return 1;
    }

    private boolean preparePlayerTeleport(ServerPlayerEntity teleportingPlayer, ServerPlayerEntity destinationPlayer, TeleportRequest request) {
        boolean captureAtAcceptance = request.requestType == TeleportRequestType.REQUESTER_TO_TARGET;
        ServerWorld destinationWorld = captureAtAcceptance ? destinationPlayer.getServerWorld() : request.destinationWorld;
        long destinationGeneration = captureAtAcceptance ? this.rswResetService.generation() : request.destinationGeneration;
        if (destinationWorld.getServer().getWorld(destinationWorld.getRegistryKey()) != destinationWorld
                || (RSW_DIMENSIONS.contains(destinationWorld.getRegistryKey().getValue().toString())
                    && destinationGeneration != this.rswResetService.generation())) {
            teleportingPlayer.sendMessage(Text.literal("Teleport destination changed since the request. Send a new request."), false);
            return false;
        }
        if (LegacyDimensionPolicy.deny(teleportingPlayer, destinationWorld)) return false;
        Vec3d destination = captureAtAcceptance ? destinationPlayer.getPos() : request.destination;
        float yaw = captureAtAcceptance ? destinationPlayer.getYaw() : request.yaw;
        float pitch = captureAtAcceptance ? destinationPlayer.getPitch() : request.pitch;
        return this.teleportPreparation.request(teleportingPlayer, destinationWorld,
            () -> new TeleportPreparation.Destination(BlockPos.ofFloored(destination),
                () -> {
                    teleportingPlayer.teleport(destinationWorld, destination.x, destination.y, destination.z, yaw, pitch);
                    return true;
                }),
            () -> !destinationPlayer.isDisconnected() && destinationPlayer.isAlive() && !destinationPlayer.isRemoved(),
            "Teleported to " + destinationPlayer.getName().getString() + ".");
    }

    private int declineTeleportRequest(ServerCommandSource source) {
        ServerPlayerEntity target;
        try {
            target = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        TeleportRequest request = this.removeTeleportRequestByTarget(target.getUuid());
        if (request == null) {
            source.sendError((Text)Text.literal((String)"You have no pending teleport requests."));
            return 0;
        }
        target.sendMessage((Text)Text.literal((String)("You declined " + request.requesterName + "'s teleport request.")), false);
        ServerPlayerEntity requester = source.getServer().getPlayerManager().getPlayer(request.requesterUuid);
        if (requester != null) {
            requester.sendMessage((Text)Text.literal((String)(target.getName().getString() + " declined your teleport request.")), false);
        }
        return 1;
    }

    private TeleportRequest removeTeleportRequestByTarget(UUID targetUuid) {
        TeleportRequest request = this.pendingTeleportRequestsByTarget.remove(targetUuid);
        if (request != null) {
            this.pendingTeleportRequestTargetByRequester.remove(request.requesterUuid);
        }
        return request;
    }

    private TeleportRequest removeTeleportRequestByRequester(UUID requesterUuid) {
        UUID targetUuid = this.pendingTeleportRequestTargetByRequester.remove(requesterUuid);
        if (targetUuid == null) {
            return null;
        }
        return this.pendingTeleportRequestsByTarget.remove(targetUuid);
    }

    private void clearTeleportRequestsForPlayer(ServerPlayerEntity player, MinecraftServer server) {
        ServerPlayerEntity requester;
        TeleportRequest incoming;
        ServerPlayerEntity target;
        TeleportRequest outgoing = this.removeTeleportRequestByRequester(player.getUuid());
        if (outgoing != null && (target = server.getPlayerManager().getPlayer(outgoing.targetUuid)) != null) {
            target.sendMessage((Text)Text.literal((String)(player.getName().getString() + " went offline. Their teleport request was cancelled.")), false);
        }
        if ((incoming = this.removeTeleportRequestByTarget(player.getUuid())) != null && (requester = server.getPlayerManager().getPlayer(incoming.requesterUuid)) != null) {
            requester.sendMessage((Text)Text.literal((String)(player.getName().getString() + " went offline. Your teleport request was cancelled.")), false);
        }
    }

    private int setHome(ServerCommandSource source, String homeName) {
        String homeKey;
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        if (LegacyDimensionPolicy.isClosed(player.getServerWorld())) {
            source.sendError(Text.literal(LegacyDimensionPolicy.MESSAGE));
            return 0;
        }
        String normalizedHomeName = this.normalizeHomeName(homeName);
        if (normalizedHomeName.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Home name cannot be empty."));
            return 0;
        }
        Map<String, SavedHome> homes = this.getOrCreateHomesForPlayer(player.getUuid());
        if (!homes.containsKey(homeKey = normalizedHomeName.toLowerCase()) && homes.size() >= 10) {
            source.sendError((Text)Text.literal((String)"Home limit reached. You can save up to 10 homes."));
            return 0;
        }
        SavedHome savedHome = new SavedHome(normalizedHomeName, player.getName().getString(), player.getWorld().getRegistryKey().getValue().toString(), player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch(), false);
        homes.put(homeKey, savedHome);
        this.savePlayerHomes();
        source.sendFeedback(() -> Text.literal((String)("Saved home '" + savedHome.displayName + "'.")), false);
        return 1;
    }

    private int promptDeleteHome(ServerCommandSource source, String homeName) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String normalizedHomeName = this.normalizeHomeName(homeName);
        if (normalizedHomeName.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Home name cannot be empty."));
            return 0;
        }
        Map<String, SavedHome> homes = this.playerHomes.get(player.getUuid());
        if (homes == null || homes.isEmpty()) {
            source.sendError((Text)Text.literal((String)"You do not have any homes saved."));
            return 0;
        }
        SavedHome existingHome = homes.get(normalizedHomeName.toLowerCase());
        if (existingHome == null) {
            source.sendError((Text)Text.literal((String)("Unknown home: " + normalizedHomeName)));
            return 0;
        }
        MutableText prompt = Text.literal((String)("Delete home '" + existingHome.displayName + "'? "));
        prompt.append((Text)this.actionButton("[Confirm Delete]", "/delhome confirm " + existingHome.displayName, Formatting.RED, "Delete this home now"));
        prompt.append(ScreenTexts.SPACE);
        prompt.append((Text)this.suggestButton("[Cancel]", "/home list", Formatting.GRAY, "Do nothing and show your homes again"));
        source.sendFeedback(() -> prompt, false);
        return 1;
    }

    private int confirmDeleteHome(ServerCommandSource source, String homeName) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String normalizedHomeName = this.normalizeHomeName(homeName);
        if (normalizedHomeName.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Home name cannot be empty."));
            return 0;
        }
        Map<String, SavedHome> homes = this.playerHomes.get(player.getUuid());
        if (homes == null || homes.isEmpty()) {
            source.sendError((Text)Text.literal((String)"You do not have any homes saved."));
            return 0;
        }
        SavedHome removedHome = homes.remove(normalizedHomeName.toLowerCase());
        if (removedHome == null) {
            source.sendError((Text)Text.literal((String)("Unknown home: " + normalizedHomeName)));
            return 0;
        }
        if (homes.isEmpty()) {
            this.playerHomes.remove(player.getUuid());
        }
        this.savePlayerHomes();
        source.sendFeedback(() -> Text.literal((String)("Deleted home '" + removedHome.displayName + "'.")), false);
        return 1;
    }

    private int teleportToHome(ServerCommandSource source, String homeName) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String normalizedHomeName = this.normalizeHomeName(homeName);
        if (normalizedHomeName.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Home name cannot be empty."));
            return 0;
        }
        Map<String, SavedHome> homes = this.playerHomes.get(player.getUuid());
        if (homes == null || homes.isEmpty()) {
            source.sendError((Text)Text.literal((String)"You do not have any homes saved."));
            return 0;
        }
        SavedHome savedHome = homes.get(normalizedHomeName.toLowerCase());
        if (savedHome == null) {
            source.sendError((Text)Text.literal((String)("Unknown home: " + normalizedHomeName)));
            return 0;
        }
        return this.teleportPlayerToSavedHome(player, savedHome, "Teleported to home '");
    }

    private int teleportToPublicHome(ServerCommandSource source, String homeName) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String normalizedHomeName = this.normalizeHomeName(homeName);
        if (normalizedHomeName.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Home name cannot be empty."));
            return 0;
        }
        List<SavedHome> matches = this.findPublicHomesByName(normalizedHomeName);
        if (matches.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown public home: " + normalizedHomeName)));
            return 0;
        }
        if (matches.size() > 1) {
            source.sendError((Text)Text.literal((String)("Public home '" + normalizedHomeName + "' is ambiguous. Ask an admin to rename or privatize duplicates.")));
            return 0;
        }
        SavedHome savedHome = matches.get(0);
        return this.teleportPlayerToSavedHome(player, savedHome, "Teleported to public home '", true);
    }

    private int teleportPlayerToSavedHome(ServerPlayerEntity player, SavedHome savedHome, String successPrefix) {
        return this.teleportPlayerToSavedHome(player, savedHome, successPrefix, false);
    }

    private int teleportPlayerToSavedHome(ServerPlayerEntity player, SavedHome savedHome, String successPrefix, boolean includeOwner) {
        ServerCommandSource source = player.getCommandSource();
        if (LegacyDimensionPolicy.isClosed(savedHome.worldId)) {
            source.sendError(Text.literal(LegacyDimensionPolicy.MESSAGE));
            return 0;
        }
        Identifier targetId = Identifier.tryParse((String)savedHome.worldId);
        if (targetId == null) {
            source.sendError((Text)Text.literal((String)("Saved home has an invalid dimension: " + savedHome.worldId)));
            return 0;
        }
        RegistryKey targetKey = RegistryKey.of((RegistryKey)RegistryKeys.WORLD, (Identifier)targetId);
        ServerWorld targetWorld = player.getServer().getWorld(targetKey);
        if (targetWorld == null) {
            source.sendError((Text)Text.literal((String)("Home world is not loaded: " + savedHome.worldId)));
            return 0;
        }
        this.loadDestinationArea(targetWorld, savedHome.x, savedHome.z);
        player.teleport(targetWorld, savedHome.x, savedHome.y, savedHome.z, savedHome.yaw, savedHome.pitch);
        String ownerSuffix = includeOwner ? " owned by " + savedHome.ownerName : "";
        source.sendFeedback(() -> Text.literal((String)(successPrefix + savedHome.displayName + "'" + ownerSuffix + ".")), false);
        return 1;
    }

    private int setHomeVisibility(ServerCommandSource source, String homeName, boolean isPublic) {
        SavedHome conflict;
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String normalizedHomeName = this.normalizeHomeName(homeName);
        if (normalizedHomeName.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Home name cannot be empty."));
            return 0;
        }
        Map<String, SavedHome> homes = this.playerHomes.get(player.getUuid());
        if (homes == null || homes.isEmpty()) {
            source.sendError((Text)Text.literal((String)"You do not have any homes saved."));
            return 0;
        }
        String homeKey = normalizedHomeName.toLowerCase();
        SavedHome currentHome = homes.get(homeKey);
        if (currentHome == null) {
            source.sendError((Text)Text.literal((String)("Unknown home: " + normalizedHomeName)));
            return 0;
        }
        if (currentHome.isPublic == isPublic) {
            source.sendError((Text)Text.literal((String)("Home '" + currentHome.displayName + "' is already " + (isPublic ? "public" : "private") + ".")));
            return 0;
        }
        if (isPublic && (conflict = this.findConflictingPublicHome(player.getUuid(), homeKey)) != null) {
            source.sendError((Text)Text.literal((String)("Cannot make '" + currentHome.displayName + "' public because '" + conflict.displayName + "' from " + conflict.ownerName + " already uses that public name.")));
            return 0;
        }
        SavedHome updatedHome = currentHome.withVisibility(isPublic).withOwnerName(player.getName().getString());
        homes.put(homeKey, updatedHome);
        this.savePlayerHomes();
        source.sendFeedback(() -> Text.literal((String)("Home '" + updatedHome.displayName + "' is now " + (isPublic ? "public" : "private") + ".")), false);
        return 1;
    }

    private int listHomes(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Map<String, SavedHome> homes = this.playerHomes.get(player.getUuid());
        if (homes == null || homes.isEmpty()) {
            source.sendError((Text)Text.literal((String)"You do not have any homes saved."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Your homes:"), false);
        for (SavedHome home : homes.values()) {
            MutableText line = Text.literal((String)"- ");
            line.append((Text)this.actionButton("[Teleport]", "/home " + home.displayName, Formatting.GREEN, "Teleport to this home"));
            line.append(ScreenTexts.SPACE);
            line.append((Text)this.actionButton(home.isPublic ? "[Make Private]" : "[Make Public]", home.isPublic ? "/home private " + home.displayName : "/home public " + home.displayName, home.isPublic ? Formatting.GOLD : Formatting.AQUA, home.isPublic ? "Make this home private" : "Make this home public"));
            line.append(ScreenTexts.SPACE);
            line.append((Text)this.actionButton("[Delete]", "/delhome " + home.displayName, Formatting.RED, "Open a delete confirmation prompt"));
            line.append(ScreenTexts.SPACE);
            line.append((Text)Text.literal((String)(home.displayName + " (" + (home.isPublic ? "public" : "private") + ")")).formatted(Formatting.WHITE));
            if (home.isPublic) {
                line.append((Text)Text.literal((String)(" via /phome " + home.displayName)).formatted(Formatting.GRAY));
            }
            source.sendFeedback(() -> line, false);
        }
        return 1;
    }

    private int listPublicHomes(ServerCommandSource source) {
        ArrayList<SavedHome> publicHomes = new ArrayList<SavedHome>();
        for (Map<String, SavedHome> homes : this.playerHomes.values()) {
            for (SavedHome home : homes.values()) {
                if (!home.isPublic) continue;
                publicHomes.add(home);
            }
        }
        if (publicHomes.isEmpty()) {
            source.sendError((Text)Text.literal((String)"There are no public homes available."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Public homes:"), false);
        for (SavedHome home : publicHomes) {
            MutableText line = Text.literal((String)"- ");
            line.append((Text)this.actionButton("[Teleport]", "/phome " + home.displayName, Formatting.GREEN, "Teleport to this public home"));
            line.append(ScreenTexts.SPACE);
            line.append((Text)Text.literal((String)(home.displayName + " by " + home.ownerName)).formatted(Formatting.WHITE));
            line.append((Text)Text.literal((String)(" in " + home.worldId)).formatted(Formatting.GRAY));
            source.sendFeedback(() -> line, false);
        }
        return 1;
    }

    private void loadPlayerHomes() {
        this.playerHomes.clear();
        if (!Files.exists(this.playerHomesPath, new LinkOption[0])) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(this.playerHomesPath);){
            JsonElement root = JsonParser.parseReader((Reader)reader);
            if (!root.isJsonArray()) {
                return;
            }
            for (JsonElement element : root.getAsJsonArray()) {
                JsonObject obj;
                if (!element.isJsonObject() || !(obj = element.getAsJsonObject()).has("playerUuid") || !obj.has("name") || !obj.has("worldId") || !obj.has("x") || !obj.has("y") || !obj.has("z")) continue;
                try {
                    UUID playerUuid = UUID.fromString(obj.get("playerUuid").getAsString());
                    String homeName = obj.get("name").getAsString();
                    String ownerName = obj.has("ownerName") ? obj.get("ownerName").getAsString() : "Unknown";
                    SavedHome home = new SavedHome(homeName, ownerName, obj.get("worldId").getAsString(), obj.get("x").getAsDouble(), obj.get("y").getAsDouble(), obj.get("z").getAsDouble(), obj.has("yaw") ? obj.get("yaw").getAsFloat() : 0.0f, obj.has("pitch") ? obj.get("pitch").getAsFloat() : 0.0f, obj.has("public") && obj.get("public").getAsBoolean());
                    this.getOrCreateHomesForPlayer(playerUuid).put(homeName.toLowerCase(), home);
                }
                catch (IllegalArgumentException illegalArgumentException) {}
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }

    private void savePlayerHomes() {
        try {
            Files.createDirectories(this.playerHomesPath.getParent(), new FileAttribute[0]);
            try (BufferedWriter writer = Files.newBufferedWriter(this.playerHomesPath, new OpenOption[0]);){
                JsonArray entries = new JsonArray();
                for (Map.Entry<UUID, Map<String, SavedHome>> playerEntry : this.playerHomes.entrySet()) {
                    for (SavedHome home : playerEntry.getValue().values()) {
                        JsonObject obj = new JsonObject();
                        obj.addProperty("playerUuid", playerEntry.getKey().toString());
                        obj.addProperty("name", home.displayName);
                        obj.addProperty("ownerName", home.ownerName);
                        obj.addProperty("public", Boolean.valueOf(home.isPublic));
                        obj.addProperty("worldId", home.worldId);
                        obj.addProperty("x", (Number)home.x);
                        obj.addProperty("y", (Number)home.y);
                        obj.addProperty("z", (Number)home.z);
                        obj.addProperty("yaw", (Number)Float.valueOf(home.yaw));
                        obj.addProperty("pitch", (Number)Float.valueOf(home.pitch));
                        entries.add((JsonElement)obj);
                    }
                }
                GSON.toJson((JsonElement)entries, (Appendable)writer);
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }

    private Map<String, SavedHome> getOrCreateHomesForPlayer(UUID playerUuid) {
        return this.playerHomes.computeIfAbsent(playerUuid, ignored -> new LinkedHashMap());
    }

    private boolean isUniversalGravesGrave(WorldView world, BlockPos pos) {
        Identifier blockId = Registries.BLOCK.getId(world.getBlockState(pos).getBlock());
        return "universal_graves".equals(blockId.getNamespace()) && "grave".equals(blockId.getPath());
    }

    private boolean isUniversalGraveOwner(ServerPlayerEntity player, WorldView world, BlockPos pos) {
        if (!this.isUniversalGravesGrave(world, pos)) {
            return false;
        }
        try {
            Object blockEntity = world.getBlockEntity(pos);
            if (blockEntity == null) {
                return false;
            }
            Method getGrave = blockEntity.getClass().getMethod("getGrave", new Class[0]);
            Object grave = getGrave.invoke(blockEntity, new Object[0]);
            if (grave == null) {
                return false;
            }
            Object profile = grave.getClass().getMethod("getProfile").invoke(grave);
            return profile instanceof GameProfile owner && player.getUuid().equals(owner.getId());
        }
        catch (ReflectiveOperationException e) {
            LOGGER.error("Could not check Universal Graves ownership at {} for {}.", pos, player.getUuid(), e);
            return false;
        }
    }

    private CompletableFuture<Suggestions> suggestOwnHomeNames(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        ServerPlayerEntity player;
        try {
            player = context.getSource().getPlayerOrThrow();
        }
        catch (Exception e) {
            return builder.buildFuture();
        }
        Map<String, SavedHome> homes = this.playerHomes.get(player.getUuid());
        if (homes == null || homes.isEmpty()) {
            return builder.buildFuture();
        }
        ArrayList<String> names = new ArrayList<String>();
        for (SavedHome home : homes.values()) {
            names.add(home.displayName);
        }
        return CommandSource.suggestMatching(names, builder);
    }

    private CompletableFuture<Suggestions> suggestOnlinePlayerNames(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        ArrayList<String> names = new ArrayList<String>();
        for (ServerPlayerEntity player : context.getSource().getServer().getPlayerManager().getPlayerList()) {
            names.add(player.getGameProfile().getName());
        }
        return CommandSource.suggestMatching(names, builder);
    }

    private CompletableFuture<Suggestions> suggestTeleportPlayerNames(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        return CommandSource.suggestMatching(context.getSource().getServer().getPlayerManager().getPlayerList().stream()
            .filter(player -> player != context.getSource().getEntity())
            .map(player -> player.getGameProfile().getName()), builder);
    }

    private String normalizeHomeName(String homeName) {
        return homeName == null ? "" : homeName.trim();
    }

    private List<SavedHome> findPublicHomesByName(String homeName) {
        String homeKey = homeName.toLowerCase();
        ArrayList<SavedHome> matches = new ArrayList<SavedHome>();
        for (Map<String, SavedHome> homes : this.playerHomes.values()) {
            SavedHome home = homes.get(homeKey);
            if (home == null || !home.isPublic) continue;
            matches.add(home);
        }
        return matches;
    }

    private SavedHome findConflictingPublicHome(UUID ownerUuid, String homeKey) {
        for (Map.Entry<UUID, Map<String, SavedHome>> entry : this.playerHomes.entrySet()) {
            SavedHome home;
            if (entry.getKey().equals(ownerUuid) || (home = entry.getValue().get(homeKey)) == null || !home.isPublic) continue;
            return home;
        }
        return null;
    }

    private MutableText actionButton(String label, String command, Formatting color, String hoverText) {
        return Text.literal((String)label).styled(style -> style.withColor(color).withUnderline(Boolean.valueOf(true)).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal((String)hoverText))));
    }

    private MutableText suggestButton(String label, String command, Formatting color, String hoverText) {
        return Text.literal((String)label).styled(style -> style.withColor(color).withUnderline(Boolean.valueOf(true)).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal((String)hoverText))));
    }

    private int sendAdminHelp(ServerCommandSource source) {
        if (!StaffLocatePolicy.canManageAdminClaim(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to use admin claim commands."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Admin commands: /claim admin create <x1> <z1> <x2> <z2>, /claim admin unclaim, /claim admin trust <player|uuid>, /claim admin untrust <player|uuid>"), false);
        source.sendFeedback(() -> Text.literal("While standing in an admin claim: /claim admin trustlist, /claim admin trust interact <player|all>, /claim admin untrust interact <player|all>."), false);
        source.sendFeedback(() -> Text.literal("Offline trust accepts recorded player names or UUIDs. Rank trust: /adminclaim trust <@owner|@mod|@gang|@drifter>; /adminclaim untrust <rank> removes only that dynamic rank grant."), false);
        source.sendFeedback(() -> Text.literal((String)"Portal commands: /claim portal add <id>, /claim portal addhub <id>, /claim portal remove <id>, /claim portal list"), false);
        source.sendFeedback(() -> Text.literal((String)"Fallback roots: /adminclaim, /goldclaimadmin, /gcadmin"), false);
        return 1;
    }

    private int sendPortalHelp(ServerCommandSource source) {
        if (!this.hasAdminPermission(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to manage portals."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Portal commands: /claim portal ... or /gcportal ..."), false);
        source.sendFeedback(() -> Text.literal((String)"Examples: /gcportal add <id>, /gcportal addhub <id>, /gcportal remove|delete <id>, /gcportal list"), false);
        source.sendFeedback(() -> Text.literal((String)"Base selection: sneak + right-click a block with an arrow to set the portal base (one-point selection)."), false);
        return 1;
    }

    private int sendAdminCreateUsage(ServerCommandSource source) {
        source.sendError((Text)Text.literal((String)"Usage: /claim admin create <x1> <z1> <x2> <z2>"));
        return 0;
    }

    private int showClaimInfo(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        Optional<Claim> claimOpt = this.claimManager.getClaimAt(dimension, player.getBlockX(), player.getBlockZ());
        if (claimOpt.isEmpty()) {
            source.sendFeedback(() -> Text.literal((String)"No claim at your current location."), false);
            return 1;
        }
        Claim claim = claimOpt.get();
        String ownerLabel = this.getClaimOwnerLabel(claim);
        source.sendFeedback(() -> Text.literal("Public trust: regular=" + claim.trustAll + ", interact=" + claim.interactAll + ", manager=" + claim.managerAll), false);
        source.sendFeedback(() -> Text.literal((String)("Claim owner: " + ownerLabel + " | Type: " + (claim.adminClaim ? "admin" : "player") + " | Size: " + claim.width() + "x" + claim.depth() + " | Dimension: " + this.getClaimDimensionLabel(claim.dimension) + " | Corners: [" + claim.minX + "," + claim.minZ + "] -> [" + claim.maxX + "," + claim.maxZ + "]")), false);
        this.showClaimOutline(player, claim);
        return 1;
    }

    private int addClaimPortal(ServerCommandSource source, String portalId) {
        ServerPlayerEntity player;
        if (!this.hasAdminPermission(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to manage portals."));
            return 0;
        }
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<BlockPos> baseOpt = this.selectionManager.getPortalBase(player.getUuid());
        if (baseOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Select portal base first: sneak + right-click a block with an arrow."));
            return 0;
        }
        BlockPos base = baseOpt.get();
        ClaimPortalRegistry.Result result = this.portalRegistry.addClaimSide(player, this.claimManager, portalId, base);
        if (!result.success) {
            source.sendError((Text)Text.literal((String)result.message));
            return 0;
        }
        this.selectionManager.clearPortalBase(player.getUuid());
        source.sendFeedback(() -> Text.literal((String)result.message), false);
        return 1;
    }

    private int addHubPortal(ServerCommandSource source, String portalId) {
        ServerPlayerEntity player;
        if (!this.hasAdminPermission(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to manage portals."));
            return 0;
        }
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String worldId = player.getWorld().getRegistryKey().getValue().toString();
        if (!this.config.portalHubDimension.equals(worldId)) {
            source.sendError((Text)Text.literal((String)("Run this command in the hub dimension: " + this.config.portalHubDimension + ".")));
            return 0;
        }
        Optional<BlockPos> baseOpt = this.selectionManager.getPortalBase(player.getUuid());
        if (baseOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)"Select portal base first: sneak + right-click a block with an arrow."));
            return 0;
        }
        BlockPos base = baseOpt.get();
        ClaimPortalRegistry.Result result = this.portalRegistry.addHubSide(player, portalId, base);
        if (!result.success) {
            source.sendError((Text)Text.literal((String)result.message));
            return 0;
        }
        this.selectionManager.clearPortalBase(player.getUuid());
        source.sendFeedback(() -> Text.literal((String)result.message), false);
        return 1;
    }

    private int removeClaimPortal(ServerCommandSource source, String portalId) {
        if (!this.hasAdminPermission(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to manage portals."));
            return 0;
        }
        ClaimPortalRegistry.Result result = this.portalRegistry.removePortal(portalId, source.getServer());
        if (!result.success) {
            source.sendError((Text)Text.literal((String)result.message));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)result.message), false);
        return 1;
    }

    private int listClaimPortals(ServerCommandSource source) {
        if (!this.hasAdminPermission(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to manage portals."));
            return 0;
        }
        List<ClaimPortalRegistry.ClaimPortalRecord> portals = this.portalRegistry.listPortals();
        if (portals.isEmpty()) {
            source.sendFeedback(() -> Text.literal((String)"No claim portals are registered."), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal((String)("Registered claim portals: " + portals.size())), false);
        for (ClaimPortalRegistry.ClaimPortalRecord record : portals) {
            source.sendFeedback(() -> Text.literal((String)(record.portalId + " | claim " + record.claimDimension + " [" + record.claimMinX + "," + record.claimMinZ + "] -> [" + record.claimMaxX + "," + record.claimMaxZ + "]")), false);
        }
        return 1;
    }

    private int teleportToHub(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        if (!this.teleportToHub(player)) {
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Teleported to hub."), false);
        return 1;
    }

    private boolean teleportToHub(ServerPlayerEntity player) {
        return this.teleportToHub(player, true, true);
    }

    private int teleportToWorkshop(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Only players can run this command."));
            return 0;
        }
        if (!this.teleportToHub(player, true, false, 13.5, 58, 281.5, 0.0f, 0.0f)) {
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Teleported to the workshop."), false);
        return 1;
    }

    void evacuateLegacyPlayer(ServerPlayerEntity player) {
        if (!LegacyDimensionPolicy.isClosed(player.getServerWorld())) return;
        if (!this.teleportToHub(player, false)
                || LegacyDimensionPolicy.isClosed(player.getServerWorld())) {
            LOGGER.error("Cannot evacuate player {} from closed dimension {}; disconnecting instead of trapping them.",
                player.getUuid(), player.getServerWorld().getRegistryKey().getValue());
            player.networkHandler.disconnect(Text.literal("Cannot reach the hub. Please contact an administrator."));
            return;
        }
        player.sendMessage(Text.literal(LegacyDimensionPolicy.MESSAGE), false);
    }

    private boolean teleportToHub(ServerPlayerEntity player, boolean rememberLocation) {
        return this.teleportToHub(player, rememberLocation, false);
    }

    private boolean teleportToHub(ServerPlayerEntity player, boolean rememberLocation, boolean showTitle) {
        return this.teleportToHub(player, rememberLocation, showTitle,
            (double)this.config.hubTeleportX + 0.5, this.config.hubTeleportY,
            (double)this.config.hubTeleportZ + 0.5, this.config.hubTeleportYaw, this.config.hubTeleportPitch);
    }

    private boolean teleportToHub(ServerPlayerEntity player, boolean rememberLocation, boolean showTitle,
            double x, double y, double z, float yaw, float pitch) {
        Identifier targetId;
        if (LegacyDimensionPolicy.isClosed(this.config.portalHubDimension)) {
            player.sendMessage(Text.literal("Hub configuration points to a closed dimension. Contact an administrator."), false);
            LOGGER.error("Hub configuration targets closed dimension {}.", this.config.portalHubDimension);
            return false;
        }
        this.pendingHubTeleports.remove(player.getUuid());
        if (rememberLocation) {
            this.rememberWildLocation(player);
        }
        if ((targetId = Identifier.tryParse((String)this.config.portalHubDimension)) == null) {
            player.sendMessage((Text)Text.literal((String)("Invalid hub dimension in config: " + this.config.portalHubDimension)));
            return false;
        }
        RegistryKey targetKey = RegistryKey.of((RegistryKey)RegistryKeys.WORLD, (Identifier)targetId);
        ServerWorld targetWorld = player.getServer().getWorld(targetKey);
        if (targetWorld == null) {
            player.sendMessage((Text)Text.literal((String)("Hub world is not loaded: " + this.config.portalHubDimension)));
            return false;
        }
        this.loadDestinationArea(targetWorld, x, z);
        player.teleport(targetWorld, x, y, z, yaw, pitch);
        this.syncPlayerBorder(player);
        if (showTitle) {
            this.sendHubWildTitle(player, "Welcome to the Hub");
        }
        return true;
    }

    private int teleportToWild(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        if (!this.teleportToWild(player)) {
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Teleported to wild."), false);
        return 1;
    }

    private boolean teleportToWild(ServerPlayerEntity player) {
        return this.teleportToWild(player, true);
    }

    private boolean teleportToWild(ServerPlayerEntity player, boolean showTitle) {
        Identifier targetId;
        this.pendingHubTeleports.remove(player.getUuid());
        SavedLocation savedLocation = this.lastWildLocations.get(player.getUuid());
        targetId = Identifier.tryParse((String)OVERWORLD_DIMENSION);
        if (targetId == null) {
            player.sendMessage((Text)Text.literal((String)"Invalid wild destination dimension."));
            return false;
        }
        RegistryKey targetKey = RegistryKey.of((RegistryKey)RegistryKeys.WORLD, (Identifier)targetId);
        ServerWorld targetWorld = player.getServer().getWorld(targetKey);
        if (targetWorld == null) {
            player.sendMessage((Text)Text.literal((String)("Wild world is not loaded: " + OVERWORLD_DIMENSION)));
            return false;
        }
        if (savedLocation != null && OVERWORLD_DIMENSION.equals(savedLocation.worldId)) {
            this.loadDestinationArea(targetWorld, savedLocation.x, savedLocation.z);
            player.teleport(targetWorld, savedLocation.x, savedLocation.y, savedLocation.z, savedLocation.yaw, savedLocation.pitch);
            if (showTitle) {
                this.sendHubWildTitle(player, "The Wild");
            }
            return true;
        }
        BlockPos spawn = targetWorld.getSpawnPos();
        this.loadDestinationArea(targetWorld, (double)spawn.getX() + 0.5, (double)spawn.getZ() + 0.5);
        player.teleport(targetWorld, (double)spawn.getX() + 0.5, (double)spawn.getY(), (double)spawn.getZ() + 0.5, targetWorld.getSpawnAngle(), 0.0f);
        if (showTitle) {
            this.sendHubWildTitle(player, "The Wild");
        }
        return true;
    }

    private int teleportToTestingWorld(ServerCommandSource source, String dimensionId, String label, boolean voidWorld) {
        if (isRswWorld(dimensionId) && this.rswResetService.isClosed()) {
            source.sendError(Text.literal("RSW is resetting and is temporarily closed."));
            return 0;
        }
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError(Text.literal("Only players can run this command."));
            return 0;
        }
        ServerWorld targetWorld = this.getWorld(player.getServer(), dimensionId);
        if (targetWorld == null) {
            source.sendError(Text.literal(label + " is not loaded."));
            return 0;
        }
        BlockPos spawn = targetWorld.getSpawnPos();
        double x = spawn.getX() + 0.5;
        double y = voidWorld ? 68.0 : spawn.getY();
        double z = spawn.getZ() + 0.5;
        this.loadDestinationArea(targetWorld, x, z);
        player.teleport(targetWorld, x, y, z, targetWorld.getSpawnAngle(), 0.0f);
        this.syncPlayerBorder(player);
        this.sendHubWildTitle(player, label);
        source.sendFeedback(() -> Text.literal("Teleported to " + label + "."), false);
        return 1;
    }

    public static void rememberRswLocation(ServerPlayerEntity player) {
        if (INSTANCE == null || !RSW_DIMENSION.equals(player.getServerWorld().getRegistryKey().getValue().toString())) {
            return;
        }
        try {
            INSTANCE.rswResetService.remember(player.getUuid(), new RswResetService.Location(
                player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch()));
        } catch (IOException | IllegalArgumentException failure) {
            LOGGER.error("Could not persist RSW return location for {}", player.getUuid(), failure);
            player.sendMessage(Text.literal("[RSW] Your return location could not be saved. Please notify an operator."), false);
        }
    }

    private int requestRswReset(ServerCommandSource source) {
        if (!source.hasPermissionLevel(2)) {
            source.sendError(Text.literal("Only server operators can reset RSW."));
            return 0;
        }
        try {
            var result = this.rswResetService.requestManualReset(System.currentTimeMillis());
            if (result == RswResetService.ManualResetResult.ALREADY_PENDING) {
                long seconds = Math.max(0, (this.rswResetService.resetAt() - System.currentTimeMillis() + 999) / 1000);
                source.sendError(Text.literal("RSW already has an earlier or manual reset pending in "
                    + seconds + " seconds. Its countdown was not changed."));
                return 0;
            }
            LOGGER.info("Manual RSW reset requested by {}; deadline={}", source.getName(), this.rswResetService.resetAt());
            source.getServer().getPlayerManager().broadcast(Text.literal(
                "[RSW] RSW will reset in 15:00 (operator request). Central Overworld pregeneration may take a few hours; other worlds stay open."), false);
            source.sendFeedback(() -> Text.literal("RSW reset scheduled; the normal 15-minute countdown has started."), true);
            return 1;
        } catch (IOException | IllegalStateException failure) {
            LOGGER.error("Manual RSW reset request failed for {}", source.getName(), failure);
            source.sendError(Text.literal("Could not schedule RSW reset: " + failure.getMessage()));
            return 0;
        }
    }

    private int teleportToRsw(ServerCommandSource source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (this.rswResetService.isClosed()) {
            source.sendError(Text.literal("RSW is resetting or awaiting recovery and is temporarily closed."));
            return 0;
        }
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ServerWorld world = this.getWorld(source.getServer(), RSW_DIMENSION);
        if (world == null) {
            source.sendError(Text.literal("RSW is not loaded."));
            return 0;
        }
        boolean alreadyInRsw = player.getServerWorld() == world;
        if (alreadyInRsw && RswLanding.isSafe(world, player.getPos(), player.getWidth(),
                Math.max(1.8, player.getHeight()))) {
            rememberRswLocation(player);
            source.sendFeedback(() -> Text.literal("You are already at your current RSW location."), false);
            return 1;
        }
        RswResetService.Location saved = alreadyInRsw
            ? new RswResetService.Location(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch())
            : this.rswResetService.location(player.getUuid());
        if (saved != null) {
            double x = saved.x();
            double y = saved.y();
            double z = saved.z();
            var border = world.getWorldBorder();
            double[] clamped = BorderClamp.inside(x, z, border.getBoundWest(), border.getBoundEast(),
                border.getBoundNorth(), border.getBoundSouth(), BorderClamp.MARGIN);
            this.loadDestinationArea(world, clamped[0], clamped[1]);
            if (clamped[0] != x || clamped[1] != z
                    || !RswLanding.isSafe(world, new Vec3d(x, y, z), player.getWidth(),
                        Math.max(1.8, player.getHeight()))) {
                Vec3d inside = this.borderReturnTarget(world, player, x, z);
                if (inside == null) {
                    source.sendFeedback(() -> Text.literal(
                        "Your previous RSW position is unsafe; finding safe ground near 0,0."), false);
                    return this.rswEntrySearch.request(source, player, world, this.config.rswEntrySearchRadius);
                }
                x = inside.x;
                y = inside.y;
                z = inside.z;
                player.sendMessage(Text.literal("Your last RSW position was unsafe; you were moved to safe ground inside the border."), false);
            }
            player.teleport(world, x, y, z, saved.yaw(), saved.pitch());
            player.fallDistance = 0.0f;
            this.syncPlayerBorder(player);
            rememberRswLocation(player);
            this.sendHubWildTitle(player, "RSW");
            return 1;
        }
        return this.rswEntrySearch.request(source, player, world, this.config.rswEntrySearchRadius);
    }

    /**
     * Destination for any RSW End to RSW Overworld travel (exit portal, structure portals, mod items).
     * Uses the player's valid RSW spawn point, otherwise schedules the safe-ground search near RSW 0,0.
     * Returns null to keep the player in the End until a safe destination is ready.
     */
    public static net.minecraft.world.TeleportTarget rswEndExitTarget(ServerPlayerEntity player, ServerWorld rsw) {
        if (INSTANCE == null) return null;
        return INSTANCE.endExitTarget(player, rsw);
    }

    private net.minecraft.world.TeleportTarget endExitTarget(ServerPlayerEntity player, ServerWorld rsw) {
        if (this.rswResetService.isClosed()) {
            this.endExitMessage(player, "RSW is resetting or awaiting recovery and is temporarily closed.");
            return null;
        }
        Vec3d spawn = RswEndExit.validSpawn(player, rsw);
        if (spawn != null) {
            this.loadDestinationArea(rsw, spawn.x, spawn.z);
            return new net.minecraft.world.TeleportTarget(spawn, Vec3d.ZERO, player.getSpawnAngle(), 0.0f);
        }
        if (!this.rswEntrySearch.isPending(player.getUuid())) {
            this.rswEntrySearch.requestDeferred(player.getCommandSource(), player, rsw, this.config.rswEntrySearchRadius);
        }
        return null;
    }

    private final Map<java.util.UUID, Long> endExitMessages = new HashMap<>();

    private void endExitMessage(ServerPlayerEntity player, String message) {
        long now = System.currentTimeMillis();
        Long last = this.endExitMessages.get(player.getUuid());
        if (last == null || now - last >= 5000L) {
            this.endExitMessages.put(player.getUuid(), now);
            player.sendMessage(Text.literal("[RSW] " + message), false);
        }
    }

    private void completeRswEntry(RswEntrySearch.Entry entry) {
        BlockPos origin = entry.landing;
        ServerWorld world = entry.world;
        ServerPlayerEntity player = entry.player;
        double x = origin.getX() + 0.5;
        double z = origin.getZ() + 0.5;
        this.loadDestinationArea(world, x, z);
        player.teleport(world, x, origin.getY(), z, world.getSpawnAngle(), 0.0f);
        player.fallDistance = 0.0f;
        this.syncPlayerBorder(player);
        rememberRswLocation(player);
        this.sendHubWildTitle(player, "RSW");
        if (origin.getX() != 0 || origin.getZ() != 0) {
            entry.source.sendFeedback(() -> Text.literal("RSW 0,0 is unsafe; landed on the nearest safe ground at "
                + origin.getX() + ", " + origin.getZ() + "."), false);
        }
    }

    private int randomTeleport(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        return this.randomTeleport(player) ? 1 : 0;
    }

    static int minimumRtpCoordinate(double borderEdge, int margin) {
        return (int)Math.ceil(borderEdge + margin - 0.5);
    }

    static int maximumRtpCoordinate(double borderEdge, int margin) {
        return (int)Math.floor(borderEdge - margin - 0.5);
    }

    private boolean randomTeleport(ServerPlayerEntity player) {
        String currentDim = player.getServerWorld().getRegistryKey().getValue().toString();
        boolean inRsw = RSW_DIMENSION.equals(currentDim);
        boolean inWild = this.config.wildDimension.equals(currentDim);
        if (!inRsw && !inWild) {
            player.sendMessage(Text.literal("Random teleport is only allowed in the wild Overworld and RSW Overworld."), false);
            return false;
        }
        if (inRsw && this.rswResetService.isClosed()) {
            player.sendMessage(Text.literal("RSW is resetting; random teleport is temporarily unavailable."), false);
            return false;
        }
        String dimensionId = inRsw ? RSW_DIMENSION : this.config.wildDimension;
        Identifier targetId = Identifier.tryParse(dimensionId);
        if (targetId == null) {
            player.sendMessage(Text.literal("Invalid random teleport dimension: " + dimensionId));
            return false;
        }
        RegistryKey targetKey = RegistryKey.of((RegistryKey)RegistryKeys.WORLD, (Identifier)targetId);
        ServerWorld targetWorld = player.getServer().getWorld(targetKey);
        if (targetWorld == null) {
            player.sendMessage(Text.literal("Random teleport world is not loaded: " + dimensionId));
            return false;
        }
        BlockPos spawn = targetWorld.getSpawnPos();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int radius = Math.max(1, this.config.randomTeleportRadius);
        int attempts = Math.max(1, this.config.randomTeleportAttempts);
        var border = targetWorld.getWorldBorder();
        int minX = minimumRtpCoordinate(border.getBoundWest(), 250);
        int maxX = maximumRtpCoordinate(border.getBoundEast(), 250);
        int minZ = minimumRtpCoordinate(border.getBoundNorth(), 250);
        int maxZ = maximumRtpCoordinate(border.getBoundSouth(), 250);
        if (inRsw && (minX > maxX || minZ > maxZ)) {
            player.sendMessage(Text.literal("RSW's border is too small for safe random teleport."), false);
            return false;
        }
        int[] remaining = {attempts};
        return this.teleportPreparation.request(player, targetWorld, () -> {
            if (remaining[0]-- <= 0) return null;
            double angle = random.nextDouble(Math.PI * 2.0);
            double distance = Math.sqrt(random.nextDouble()) * (double)radius;
            int x = inRsw ? random.nextInt(minX, maxX + 1) : spawn.getX() + (int)Math.round(Math.cos(angle) * distance);
            int z = inRsw ? random.nextInt(minZ, maxZ + 1) : spawn.getZ() + (int)Math.round(Math.sin(angle) * distance);
            return new TeleportPreparation.Destination(new BlockPos(x, 0, z), () -> {
                int y = targetWorld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos feetPos = new BlockPos(x, y, z);
                if (!targetWorld.isInBuildLimit(feetPos.up())
                        || !border.contains(feetPos) || !this.isSafeRandomTeleportDestination(targetWorld, feetPos)) return false;
                this.pendingHubTeleports.remove(player.getUuid());
                player.teleport(targetWorld, x + 0.5, y, z + 0.5, player.getYaw(), player.getPitch());
                this.syncPlayerBorder(player);
                return true;
            });
        }, () -> true, "Randomly teleported in " + (inRsw ? "RSW" : "the overworld") + ".");
    }

    private boolean isSafeRandomTeleportDestination(ServerWorld world, BlockPos feetPos) {
        BlockPos groundPos = feetPos.down();
        BlockPos headPos = feetPos.up();
        BlockState groundState = world.getBlockState(groundPos);
        BlockState feetState = world.getBlockState(feetPos);
        BlockState headState = world.getBlockState(headPos);
        return groundState.isSolidBlock((WorldView)world, groundPos) && groundState.getFluidState().isEmpty() && feetState.isAir() && feetState.getFluidState().isEmpty() && headState.isAir() && headState.getFluidState().isEmpty();
    }

    private void sendHubWildTitle(ServerPlayerEntity player, String message) {
        MutableText titleText = Text.literal((String)message).setStyle(Style.EMPTY.withColor(HUB_TITLE_COLOR));
        player.networkHandler.sendPacket((Packet)new TitleFadeS2CPacket(5, 50, 5));
        player.networkHandler.sendPacket((Packet)new SubtitleS2CPacket((Text)Text.empty()));
        player.networkHandler.sendPacket((Packet)new TitleS2CPacket((Text)titleText));
    }

    /** No unchecked fallback: callers must use the safe entry search when nearby ground is unsafe. */
    static Vec3d borderReturnTarget(ServerWorld world, ServerPlayerEntity player, double x, double z) {
        var border = world.getWorldBorder();
        double[] clamped = BorderClamp.inside(x, z, border.getBoundWest(), border.getBoundEast(),
            border.getBoundNorth(), border.getBoundSouth(), BorderClamp.MARGIN);
        double length = Math.hypot(clamped[0], clamped[1]);
        for (int step = 0; step <= 64; step += 4) {
            double scale = length <= step ? 0.0 : (length - step) / length;
            int bx = MathHelper.floor(clamped[0] * scale);
            int bz = MathHelper.floor(clamped[1] * scale);
            world.getChunk(bx >> 4, bz >> 4);
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            Vec3d candidate = new Vec3d(bx + 0.5, y, bz + 0.5);
            if (RswLanding.isSafe(world, candidate, player.getWidth(), Math.max(1.8, player.getHeight()))) {
                return candidate;
            }
            if (scale == 0.0) break;
        }
        return null;
    }

    private void loadDestinationArea(ServerWorld world, double x, double z) {
        int centerChunkX = Math.floorDiv((int)Math.floor(x), 16);
        int centerChunkZ = Math.floorDiv((int)Math.floor(z), 16);
        for (int chunkX = centerChunkX - 1; chunkX <= centerChunkX + 1; ++chunkX) {
            for (int chunkZ = centerChunkZ - 1; chunkZ <= centerChunkZ + 1; ++chunkZ) {
                world.getChunk(chunkX, chunkZ);
            }
        }
    }

    private int showTps(ServerCommandSource source) {
        double mspt = this.getAverageMsPerTick(source.getServer());
        if (mspt <= 0.0) {
            source.sendFeedback(() -> Text.literal((String)"TPS unavailable right now."), false);
            return 1;
        }
        double tps = Math.min(20.0, 1000.0 / mspt);
        source.sendFeedback(() -> Text.literal((String)String.format("Server TPS: %.2f | MSPT: %.2f", tps, mspt)), false);
        return 1;
    }

    private int feedPlayer(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SATURATION, 20, 255, true, false, true));
        player.sendMessage((Text)Text.literal((String)"You have been fed."), false);
        return 1;
    }

    private double getAverageMsPerTick(Object server) {
        Double directValue = this.invokeNumericServerMetric(server, "getAverageNanosPerTick");
        if (directValue != null && directValue > 0.0) {
            return directValue / 1000000.0;
        }
        Double fallbackValue = this.invokeNumericServerMetric(server, "getAverageTickTime");
        if (fallbackValue != null && fallbackValue > 0.0) {
            return fallbackValue;
        }
        Double finalFallback = this.invokeNumericServerMetric(server, "getTickTime");
        if (finalFallback != null && finalFallback > 0.0) {
            return finalFallback;
        }
        return -1.0;
    }

    private Double invokeNumericServerMetric(Object server, String methodName) {
        try {
            Method method = server.getClass().getMethod(methodName, new Class[0]);
            Object value = method.invoke(server, new Object[0]);
            if (value instanceof Number) {
                Number number = (Number)value;
                return number.doubleValue();
            }
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            // empty catch block
        }
        return null;
    }

    public static GoldClaimMod getInstance() {
        return INSTANCE;
    }

    public boolean hasClaimAt(World world, BlockPos pos) {
        return this.claimManager.getClaimAt(world.getRegistryKey().getValue().toString(),
            pos.getX(), pos.getZ()).isPresent();
    }

    public void identifyClaim(ServerPlayerEntity player, BlockPos pos) {
        this.identifyClaim(player, player.getWorld().getRegistryKey().getValue().toString(), pos);
    }

    private void identifyClaim(ServerPlayerEntity player, String dimension, BlockPos pos) {
        Optional<Claim> claimOpt = this.claimManager.getClaimAt(dimension, pos.getX(), pos.getZ());
        if (claimOpt.isEmpty()) {
            player.sendMessage((Text)Text.literal((String)"No claim here."), true);
            return;
        }
        Claim claim = claimOpt.get();
        player.sendMessage((Text)Text.literal((String)("Claim: " + this.getClaimOwnerLabel(claim) + " | " + this.getClaimDimensionLabel(claim.dimension) + " | " + claim.width() + "x" + claim.depth())), true);
        this.showClaimOutline(player, claim);
    }

    private int visualizeClaimAtFeet(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        Optional<Claim> claimOpt = this.claimManager.getClaimAt(dimension, player.getBlockX(), player.getBlockZ());
        if (claimOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)"No claim at your current location."));
            return 0;
        }
        this.showClaimOutline(player, claimOpt.get());
        source.sendFeedback(() -> Text.literal((String)"Claim border visualization shown."), false);
        return 1;
    }

    private int listClaims(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        List<Claim> claims = this.claimManager.getClaimsForOwner(player.getUuid());
        if (claims.isEmpty()) {
            source.sendFeedback(() -> Text.literal((String)"You do not own any claims yet."), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal((String)("You own " + claims.size() + " claim(s).")), false);
        for (int i = 0; i < claims.size(); ++i) {
            Claim claim = claims.get(i);
            int idx = i + 1;
            String type = claim.adminClaim ? "[admin] " : "";
            source.sendFeedback(() -> Text.literal((String)("#" + idx + " " + type + this.getClaimDimensionLabel(claim.dimension) + " [" + claim.minX + "," + claim.minZ + "] -> [" + claim.maxX + "," + claim.maxZ + "]")), false);
        }
        return 1;
    }

    private int listClaimTrust(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        Optional<Claim> claimOpt = this.claimManager.getClaimAt(dimension, player.getBlockX(), player.getBlockZ());
        if (claimOpt.isEmpty()) {
            source.sendError(Text.literal("No claim at your current location."));
            return 0;
        }
        Claim claim = claimOpt.get();
        source.sendFeedback(() -> Text.literal("Claim trust list for " + this.getClaimOwnerLabel(claim) + ":"), false);
        Claim.TrustLevel publicLevel = ClaimTrustList.publicLevel(claim);
        if (publicLevel != null) {
            source.sendFeedback(() -> Text.literal("- PUBLIC: " + publicLevel), false);
        }
        List<ClaimTrustList.Entry> entries = ClaimTrustList.entries(claim, uuid -> {
            ServerPlayerEntity online = source.getServer().getPlayerManager().getPlayer(uuid);
            if (online != null) {
                return online.getGameProfile().getName();
            }
            return source.getServer().getUserCache().getByUuid(uuid)
                .map(GameProfile::getName).orElse(null);
        });
        for (ClaimTrustList.Entry entry : entries) {
            source.sendFeedback(() -> Text.literal("- " + entry.display() + ": " + entry.level()), false);
        }
        for (String rank : new java.util.TreeSet<>(claim.trustedRanks)) {
            source.sendFeedback(() -> Text.literal("- @" + rank + ": FULL (dynamic current rank)"), false);
        }
        if (entries.stream().anyMatch(ClaimTrustList.Entry::unresolved)) {
            source.sendFeedback(() -> Text.literal(
                "Uncached or invalid entries are shown separately; older name entries may refer to the same player."), false);
        }
        if (entries.isEmpty() && publicLevel == null && claim.trustedRanks.isEmpty()) {
            source.sendFeedback(() -> Text.literal("No players are trusted in this claim."), false);
        }
        return 1;
    }

    private int showClaimBlocks(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        int used = this.claimManager.getTotalClaimBlocks(player.getUuid(), dimension);
        int limit = this.config.maxClaimBlocksPerPlayerPerDimension;
        source.sendFeedback(() -> Text.literal("Claim blocks in " + this.getClaimDimensionLabel(dimension)
            + ": used " + used + " / " + limit + ", remaining " + Math.max(0, limit - used) + "."), false);
        return 1;
    }

    private int expandClaimAtFeet(ServerCommandSource source, int amount) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        ClaimManager.ExpandResult result = this.claimManager.expandClaimAt(player.getUuid(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), amount, this.getHorizontalLookDirection(player), this.config.allowOpsBypass, player.hasPermissionLevel(2) || this.isAdminClaimManager(source, player));
        if (!result.success()) {
            if (result.error() == ClaimManager.ExpandError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No claim at your location."));
            } else if (result.error() == ClaimManager.ExpandError.NOT_OWNER) {
                source.sendError((Text)Text.literal((String)"You can only expand your own claim."));
            } else if (result.error() == ClaimManager.ExpandError.CLAIM_LIMIT_EXCEEDED) {
                int availableArea;
                int addedArea;
                int missingArea = Math.max(0, (addedArea = Math.max(0, result.addedArea())) - (availableArea = Math.max(0, result.availableArea())));
                source.sendError((Text)Text.literal((String)("Not enough claim blocks to expand by " + amount + ". Need " + addedArea + " additional blocks, have " + availableArea + " available" + (String)(missingArea > 0 ? " (short by " + missingArea + ")." : "."))));
            } else {
                source.sendError((Text)Text.literal((String)"Expansion overlaps another claim."));
            }
            return 0;
        }
        Claim claim = result.claim();
        int remainingBlocks = this.config.maxClaimBlocksPerPlayerPerDimension - this.claimManager.getTotalClaimBlocks(player.getUuid(), player.getWorld().getRegistryKey().getValue().toString());
        source.sendFeedback(() -> Text.literal((String)("Claim expanded by " + amount + ". New size: " + claim.width() + "x" + claim.depth() + ". Remaining claim blocks in this dimension: " + Math.max(0, remainingBlocks) + ".")), false);
        this.showClaimOutline(player, claim);
        return 1;
    }

    private Direction getHorizontalLookDirection(ServerPlayerEntity player) {
        Direction facing = player.getHorizontalFacing();
        if (facing.getAxis().isHorizontal()) {
            return facing;
        }
        Vec3d look = player.getRotationVec(1.0f);
        if (Math.abs(look.x) > Math.abs(look.z)) {
            return look.x >= 0.0 ? Direction.EAST : Direction.WEST;
        }
        return look.z >= 0.0 ? Direction.SOUTH : Direction.NORTH;
    }

    private int unclaimAtFeet(ServerCommandSource source) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        boolean removed = this.claimManager.removeClaimAt(player.getUuid(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, player.hasPermissionLevel(2));
        if (!removed) {
            source.sendError((Text)Text.literal((String)"No removable claim at your location."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Claim removed."), false);
        return 1;
    }

    private int createAdminClaim(ServerCommandSource source, int x1, int z1, int x2, int z2) {
        ServerPlayerEntity player;
        if (!StaffLocatePolicy.canManageAdminClaim(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to create admin claims."));
            return 0;
        }
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        int minZ = Math.min(z1, z2);
        int maxZ = Math.max(z1, z2);
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        ClaimManager.CreateResult result = this.claimManager.createAdminClaim(dimension, minX, maxX, minZ, maxZ);
        if (!result.success()) {
            if (result.error() == ClaimManager.CreateError.TOO_SMALL) {
                source.sendError((Text)Text.literal((String)("Admin claim too small. Minimum size is " + this.config.minimumClaimWidth + "x" + this.config.minimumClaimDepth + ".")));
            } else {
                source.sendError((Text)Text.literal((String)"Admin claim overlaps an existing claim."));
            }
            return 0;
        }
        this.claimManager.getClaimAt(dimension, player.getBlockX(), player.getBlockZ()).ifPresent(claim -> this.showClaimOutline(player, (Claim)claim));
        source.sendFeedback(() -> Text.literal((String)("Admin claim created: [" + minX + "," + minZ + "] -> [" + maxX + "," + maxZ + "].")), false);
        return 1;
    }

    private int unclaimAdminAtFeet(ServerCommandSource source) {
        ServerPlayerEntity player;
        if (!StaffLocatePolicy.canManageAdminClaim(source)) {
            source.sendError((Text)Text.literal((String)"You do not have permission to remove admin claims."));
            return 0;
        }
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        boolean removed = this.claimManager.removeAdminClaimAt(player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ());
        if (!removed) {
            source.sendError((Text)Text.literal((String)"No admin claim at your location."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)"Admin claim removed."), false);
        return 1;
    }

    private int setAdminRankTrust(ServerCommandSource source, String rank, boolean enabled) throws CommandSyntaxException {
        if (!this.requireAdminClaim(source)) return 0;
        ServerPlayerEntity player = source.getPlayerOrThrow();
        ClaimManager.TrustResult result = this.claimManager.setAdminRankTrustAt(
            player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(),
            rank, enabled, true);
        if (!result.success() && result.error() != ClaimManager.TrustError.ALREADY_TRUSTED
                && result.error() != ClaimManager.TrustError.NOT_TRUSTED) {
            source.sendError(Text.literal("Stand in an admin claim to change rank trust."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("@" + rank + " " + (enabled
            ? "has full building and interaction access in this admin claim, following current rank membership."
            : "rank trust removed. Individual and public grants remain unchanged.")), false);
        return 1;
    }

    private int adminTrustPlayer(ServerCommandSource source, String targetName) {
        ServerPlayerEntity player;
        if (!this.requireAdminClaim(source)) {
            return 0;
        }
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<GameProfile> profileOpt = this.resolveTargetProfile(source, targetName);
        if (profileOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown player: " + targetName + ". Use exact name or UUID.")));
            return 0;
        }
        ClaimManager.TrustResult trusted = this.claimManager.trustPlayerAt(player.getUuid(), profileOpt.get().getId(), profileOpt.get().getName(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, true);
        if (!trusted.success()) {
            if (trusted.error() == ClaimManager.TrustError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No admin claim at your location."));
            } else {
                if (trusted.error() == ClaimManager.TrustError.ALREADY_TRUSTED) {
                    source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " (" + String.valueOf(((GameProfile)profileOpt.get()).getId()) + ") is already trusted in this admin claim.")), false);
                    return 1;
                }
                source.sendError((Text)Text.literal((String)"Stand in an admin claim to trust players there."));
            }
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " (" + String.valueOf(((GameProfile)profileOpt.get()).getId()) + ") is now trusted in this admin claim.")), false);
        ServerPlayerEntity targetPlayer = source.getServer().getPlayerManager().getPlayer(profileOpt.get().getId());
        if (targetPlayer != null && !targetPlayer.getUuid().equals(player.getUuid())) {
            targetPlayer.sendMessage((Text)Text.literal((String)("You were trusted in an admin claim by " + player.getName().getString() + ".")));
        }
        return 1;
    }

    private int adminUntrustPlayer(ServerCommandSource source, String targetName) {
        ServerPlayerEntity player;
        if (!this.requireAdminClaim(source)) {
            return 0;
        }
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<GameProfile> profileOpt = this.resolveTargetProfile(source, targetName);
        if (profileOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown player: " + targetName + ". Use exact name or UUID.")));
            return 0;
        }
        ClaimManager.TrustResult untrusted = this.claimManager.untrustPlayerAt(player.getUuid(), profileOpt.get().getId(), profileOpt.get().getName(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, true);
        if (!untrusted.success()) {
            if (untrusted.error() == ClaimManager.TrustError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No admin claim at your location."));
            } else {
                if (untrusted.error() == ClaimManager.TrustError.NOT_TRUSTED) {
                    source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " is not trusted in this admin claim.")), false);
                    return 1;
                }
                source.sendError((Text)Text.literal((String)"Stand in an admin claim to untrust players there."));
            }
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " (" + String.valueOf(((GameProfile)profileOpt.get()).getId()) + ") is no longer trusted in this admin claim.")), false);
        ServerPlayerEntity targetPlayer = source.getServer().getPlayerManager().getPlayer(profileOpt.get().getId());
        if (targetPlayer != null && !targetPlayer.getUuid().equals(player.getUuid())) {
            targetPlayer.sendMessage((Text)Text.literal((String)("You were untrusted in an admin claim by " + player.getName().getString() + ".")));
        }
        return 1;
    }

    private int setPublicTrust(ServerCommandSource source, Claim.TrustLevel level, boolean enabled) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        } catch (Exception failure) {
            source.sendError(Text.literal("Only players can run this command."));
            return 0;
        }
        boolean adminClaim = this.isAdminClaimManager(source, player);
        ClaimManager.TrustResult result = this.claimManager.setPublicTrustAt(player.getUuid(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), level, enabled, adminClaim);
        if (!result.success()) {
            source.sendError(Text.literal(result.error() == ClaimManager.TrustError.NOT_FOUND ? "No claim at your location." : "You cannot change public trust here. Public manager access can only be changed by the claim owner."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Public " + level.name().toLowerCase(java.util.Locale.ROOT) + " trust " + (enabled ? "enabled for all current and future players." : "disabled. Explicit player trust remains unchanged.")), false);
        if (enabled && level == Claim.TrustLevel.MANAGER) {
            source.sendFeedback(() -> Text.literal(adminClaim ? "Everyone has full building access; only admins can manage this admin claim." : "Everyone can now manage, expand, or remove this claim."), false);
        }
        return 1;
    }

    private int trustPlayer(ServerCommandSource source, String targetName) {
        return this.trustPlayer(source, targetName, false);
    }

    private int trustPlayer(ServerCommandSource source, String targetName, boolean interactOnly) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<GameProfile> profileOpt = this.resolveTargetProfile(source, targetName);
        if (profileOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown player: " + targetName + ". Use exact name or UUID.")));
            return 0;
        }
        ClaimManager.TrustResult trusted = this.claimManager.trustPlayerAt(player.getUuid(), profileOpt.get().getId(), profileOpt.get().getName(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, player.hasPermissionLevel(2) || this.isAdminClaimManager(source, player), interactOnly);
        if (!trusted.success()) {
            if (trusted.error() == ClaimManager.TrustError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No claim at your location."));
            } else {
                if (trusted.error() == ClaimManager.TrustError.ALREADY_TRUSTED) {
                    source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " (" + String.valueOf(((GameProfile)profileOpt.get()).getId()) + ") is already trusted in this claim.")), false);
                    return 1;
                }
                source.sendError((Text)Text.literal((String)"Stand in your claim to trust players there."));
            }
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + (interactOnly ? " may now interact in this claim." : " is now trusted in this claim."))), false);
        ServerPlayerEntity targetPlayer = source.getServer().getPlayerManager().getPlayer(profileOpt.get().getId());
        if (targetPlayer != null && !targetPlayer.getUuid().equals(player.getUuid())) {
            targetPlayer.sendMessage((Text)Text.literal((String)("You were trusted in a claim by " + player.getName().getString() + ".")));
        }
        return 1;
    }

    private int trustManager(ServerCommandSource source, String targetName) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<GameProfile> profileOpt = this.resolveTargetProfile(source, targetName);
        if (profileOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown player: " + targetName + ". Use exact name or UUID.")));
            return 0;
        }
        ClaimManager.TrustResult managed = this.claimManager.managePlayerAt(player.getUuid(), profileOpt.get().getId(), profileOpt.get().getName(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, player.hasPermissionLevel(2) || this.isAdminClaimManager(source, player));
        if (!managed.success()) {
            if (managed.error() == ClaimManager.TrustError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No claim at your location."));
            } else {
                if (managed.error() == ClaimManager.TrustError.ALREADY_TRUSTED) {
                    source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " is already a manager of this claim.")), false);
                    return 1;
                }
                source.sendError((Text)Text.literal((String)"Stand in your claim, as its owner, to appoint managers there."));
            }
            return 0;
        }
        source.sendFeedback(() -> Text.literal(profileOpt.get().getName() + (this.isAdminClaimManager(source, player) ? " has full access; only admins can manage this admin claim." : " is now a manager of this claim and has full control over it.")), false);
        ServerPlayerEntity targetPlayer = source.getServer().getPlayerManager().getPlayer(profileOpt.get().getId());
        if (targetPlayer != null && !targetPlayer.getUuid().equals(player.getUuid())) {
            targetPlayer.sendMessage(Text.literal("You were made a manager of a claim by " + player.getName().getString() + (this.isAdminClaimManager(source, player) ? ". Admin claim management remains restricted to admins." : ". You now have full control over it.")));
        }
        return 1;
    }

    private int untrustManager(ServerCommandSource source, String targetName) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<GameProfile> profileOpt = this.resolveTargetProfile(source, targetName);
        if (profileOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown player: " + targetName + ". Use exact name or UUID.")));
            return 0;
        }
        ClaimManager.TrustResult unmanaged = this.claimManager.unmanagePlayerAt(player.getUuid(), profileOpt.get().getId(), profileOpt.get().getName(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, player.hasPermissionLevel(2) || this.isAdminClaimManager(source, player));
        if (!unmanaged.success()) {
            if (unmanaged.error() == ClaimManager.TrustError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No claim at your location."));
            } else {
                if (unmanaged.error() == ClaimManager.TrustError.NOT_TRUSTED) {
                    source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " is not a manager of this claim.")), false);
                    return 1;
                }
                source.sendError((Text)Text.literal((String)"Stand in your claim, as its owner, to remove managers there."));
            }
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " is no longer a manager of this claim.")), false);
        ServerPlayerEntity targetPlayer = source.getServer().getPlayerManager().getPlayer(profileOpt.get().getId());
        if (targetPlayer != null && !targetPlayer.getUuid().equals(player.getUuid())) {
            targetPlayer.sendMessage((Text)Text.literal((String)("You are no longer a manager of a claim owned by " + player.getName().getString() + ".")));
        }
        return 1;
    }

    private int untrustPlayer(ServerCommandSource source, String targetName) {
        return this.untrustPlayer(source, targetName, false);
    }

    private int untrustPlayer(ServerCommandSource source, String targetName, boolean interactOnly) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        }
        catch (Exception e) {
            source.sendError((Text)Text.literal((String)"Only players can run this command."));
            return 0;
        }
        Optional<GameProfile> profileOpt = this.resolveTargetProfile(source, targetName);
        if (profileOpt.isEmpty()) {
            source.sendError((Text)Text.literal((String)("Unknown player: " + targetName + ". Use exact name or UUID.")));
            return 0;
        }
        ClaimManager.TrustResult untrusted = this.claimManager.untrustPlayerAt(player.getUuid(), profileOpt.get().getId(), profileOpt.get().getName(), player.getWorld().getRegistryKey().getValue().toString(), player.getBlockX(), player.getBlockZ(), this.config.allowOpsBypass, player.hasPermissionLevel(2) || this.isAdminClaimManager(source, player), interactOnly);
        if (!untrusted.success()) {
            if (untrusted.error() == ClaimManager.TrustError.NOT_FOUND) {
                source.sendError((Text)Text.literal((String)"No claim at your location."));
            } else {
                if (untrusted.error() == ClaimManager.TrustError.NOT_TRUSTED) {
                    source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + " is not trusted in this claim.")), false);
                    return 1;
                }
                source.sendError((Text)Text.literal((String)"Stand in your claim to untrust players there."));
            }
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)(((GameProfile)profileOpt.get()).getName() + (interactOnly ? " can no longer interact in this claim." : " is no longer trusted in this claim."))), false);
        ServerPlayerEntity targetPlayer = source.getServer().getPlayerManager().getPlayer(profileOpt.get().getId());
        if (targetPlayer != null && !targetPlayer.getUuid().equals(player.getUuid())) {
            targetPlayer.sendMessage((Text)Text.literal((String)("You were untrusted in a claim by " + player.getName().getString() + ".")));
        }
        return 1;
    }

    private Optional<GameProfile> resolveTargetProfile(ServerCommandSource source, String input) {
        try {
            UUID uuid = UUID.fromString(input);
            ServerPlayerEntity player = source.getServer().getPlayerManager().getPlayer(uuid);
            if (player != null) {
                return Optional.of(player.getGameProfile());
            }
            return source.getServer().getUserCache().getByUuid(uuid);
        }
        catch (IllegalArgumentException e) {
        }
        for (ServerPlayerEntity player : source.getServer().getPlayerManager().getPlayerList()) {
            if (player.getGameProfile().getName().equalsIgnoreCase(input)) {
                return Optional.of(player.getGameProfile());
            }
        }
        if (!input.matches("[A-Za-z0-9_]{1,16}")) return Optional.empty();
        // Use recorded identities only; offline-mode lookups can invent a different UUID.
        Path cache = Path.of("usercache.json");
        if (!Files.exists(cache)) return Optional.empty();
        try (var reader = Files.newBufferedReader(cache)) {
            for (var entry : com.google.gson.JsonParser.parseReader(reader).getAsJsonArray()) {
                var profile = entry.getAsJsonObject();
                if (!profile.has("name") || !profile.has("uuid")) {
                    throw new IllegalStateException("Invalid offline profile cache entry");
                }
                String name = profile.get("name").getAsString();
                if (name.equalsIgnoreCase(input)) {
                    return Optional.of(new GameProfile(UUID.fromString(profile.get("uuid").getAsString()), name));
                }
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
            LOGGER.error("Cannot resolve offline claim player from usercache.json", failure);
            source.sendError(Text.literal("Offline player cache could not be read; see the server log."));
        }
        return Optional.empty();
    }

    private String getClaimDimensionLabel(String claimDimensionId) {
        if ("minecraft:overworld".equals(claimDimensionId)) {
            return "Wild";
        }
        return claimDimensionId;
    }

    private void showClaimOutline(ServerPlayerEntity player, Claim claim) {
        this.visualizationSessions.put(player.getUuid(), new VisualizationSession(claim, Math.max(1, this.config.visualizationDurationTicks)));
    }

    private void renderClaimOutlineFrame(ServerPlayerEntity player, Claim claim, int phase) {
        World class_19372 = player.getWorld();
        if (!(class_19372 instanceof ServerWorld)) {
            return;
        }
        ServerWorld serverWorld = (ServerWorld)class_19372;
        int step = Math.max(1, this.config.visualizationParticleStep);
        int frame = Math.floorMod(phase, step);
        int y = player.getBlockY() + this.config.visualizationHeightOffset;
        for (int x = claim.minX; x <= claim.maxX; ++x) {
            if (Math.floorMod(x - claim.minX, step) != frame) continue;
            this.spawnBorderParticle(serverWorld, x, y, claim.minZ, player);
            this.spawnBorderParticle(serverWorld, x, y, claim.maxZ, player);
        }
        for (int z = claim.minZ; z <= claim.maxZ; ++z) {
            if (Math.floorMod(z - claim.minZ, step) != frame) continue;
            this.spawnBorderParticle(serverWorld, claim.minX, y, z, player);
            this.spawnBorderParticle(serverWorld, claim.maxX, y, z, player);
        }
        if (frame == 0) {
            this.spawnBorderParticle(serverWorld, claim.minX, y, claim.minZ, player);
            this.spawnBorderParticle(serverWorld, claim.minX, y, claim.maxZ, player);
            this.spawnBorderParticle(serverWorld, claim.maxX, y, claim.minZ, player);
            this.spawnBorderParticle(serverWorld, claim.maxX, y, claim.maxZ, player);
        }
    }

    private void spawnBorderParticle(ServerWorld world, int x, int y, int z, ServerPlayerEntity viewer) {
        world.spawnParticles(viewer, (ParticleEffect)ParticleTypes.END_ROD, true, (double)x + 0.5, (double)y + 0.15, (double)z + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
    }

    private void deny(ServerPlayerEntity player, String message) {
        player.sendMessage((Text)Text.literal((String)message), this.config.denyMessageInActionBar);
    }

    private boolean hasAdminPermission(ServerCommandSource source) {
        return source.hasPermissionLevel(2);
    }

    private boolean isAdminClaimManager(ServerCommandSource source, ServerPlayerEntity player) {
        return this.isAdminClaimAt(source, player.getWorld().getRegistryKey().getValue().toString(),
            player.getBlockX(), player.getBlockZ());
    }

    private boolean isAdminClaimAt(ServerCommandSource source, String dimension, int x, int z) {
        return this.claimManager.getClaimAt(dimension, x, z).map(claim -> claim.adminClaim).orElse(false)
            && StaffLocatePolicy.canManageAdminClaim(source);
    }

    private boolean canModifyClaim(ServerPlayerEntity player, String dimension, BlockPos pos) {
        return this.claimManager.canModify(player.getUuid(), player.getGameProfile().getName(),
                player.hasPermissionLevel(2), dimension, pos.getX(), pos.getZ())
            || this.isAdminClaimAt(player.getCommandSource(), dimension, pos.getX(), pos.getZ());
    }

    private boolean requireAdminClaim(ServerCommandSource source) {
        if (!StaffLocatePolicy.canManageAdminClaim(source)) {
            source.sendError(Text.literal("Only admins can manage admin claims."));
            return false;
        }
        ServerPlayerEntity player = source.getPlayer();
        if (player == null || !this.isAdminClaimManager(source, player)) {
            source.sendError(Text.literal("Stand in an admin claim to use this command."));
            return false;
        }
        return true;
    }

    static {
        HUB_TITLE_COLOR = TextColor.fromRgb((int)4286945);
    }

    private static final class SavedLocation {
        private final String worldId;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;

        private SavedLocation(String worldId, double x, double y, double z, float yaw, float pitch) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof SavedLocation)) {
                return false;
            }
            SavedLocation other = (SavedLocation)obj;
            return Double.compare(this.x, other.x) == 0 && Double.compare(this.y, other.y) == 0 && Double.compare(this.z, other.z) == 0 && Float.compare(this.yaw, other.yaw) == 0 && Float.compare(this.pitch, other.pitch) == 0 && this.worldId.equals(other.worldId);
        }

        public int hashCode() {
            int result = this.worldId.hashCode();
            result = 31 * result + Double.hashCode(this.x);
            result = 31 * result + Double.hashCode(this.y);
            result = 31 * result + Double.hashCode(this.z);
            result = 31 * result + Float.hashCode(this.yaw);
            result = 31 * result + Float.hashCode(this.pitch);
            return result;
        }
    }

    private static enum TeleportRequestType {
        REQUESTER_TO_TARGET,
        TARGET_TO_REQUESTER;

    }

    private static final class TeleportRequest {
        private final UUID requesterUuid;
        private final String requesterName;
        private final UUID targetUuid;
        private final String targetName;
        private final TeleportRequestType requestType;
        private final long createdAtMs;
        private final ServerWorld destinationWorld;
        private final Vec3d destination;
        private final float yaw;
        private final float pitch;
        private final long destinationGeneration;

        private TeleportRequest(UUID requesterUuid, String requesterName, UUID targetUuid, String targetName, TeleportRequestType requestType, long createdAtMs, ServerPlayerEntity destinationPlayer, long destinationGeneration) {
            this.requesterUuid = requesterUuid;
            this.requesterName = requesterName;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
            this.requestType = requestType;
            this.createdAtMs = createdAtMs;
            this.destinationWorld = destinationPlayer.getServerWorld();
            this.destination = destinationPlayer.getPos();
            this.yaw = destinationPlayer.getYaw();
            this.pitch = destinationPlayer.getPitch();
            this.destinationGeneration = destinationGeneration;
        }
    }

    private static final class SavedHome {
        private final String displayName;
        private final String ownerName;
        private final String worldId;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;
        private final boolean isPublic;

        private SavedHome(String displayName, String ownerName, String worldId, double x, double y, double z, float yaw, float pitch, boolean isPublic) {
            this.displayName = displayName;
            this.ownerName = ownerName;
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.isPublic = isPublic;
        }

        private SavedHome withVisibility(boolean nextPublic) {
            return new SavedHome(this.displayName, this.ownerName, this.worldId, this.x, this.y, this.z, this.yaw, this.pitch, nextPublic);
        }

        private SavedHome withOwnerName(String nextOwnerName) {
            return new SavedHome(this.displayName, nextOwnerName, this.worldId, this.x, this.y, this.z, this.yaw, this.pitch, this.isPublic);
        }
    }

    private static class VisualizationSession {
        private final Claim claim;
        private int ticksRemaining;
        private int phase;

        private VisualizationSession(Claim claim, int ticksRemaining) {
            this.claim = claim;
            this.ticksRemaining = ticksRemaining;
            this.phase = 0;
        }
    }
}
