package com.elysium.goldclaim;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class HallOfFame implements AutoCloseable {
    static final String CONFIG = "goldclaim-hall-of-fame-webhook.txt";
    static final String PLACEHOLDER = "PASTE_DISCORD_WEBHOOK_URL_HERE";
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/HallOfFame");
    private static final Pattern WEBHOOK = Pattern.compile(
        "https://discord(?:app)?\\.com/api/webhooks/[0-9]{1,20}/[A-Za-z0-9_-]+");
    private static final int GOLD = 0xF5B942;
    private static final int PURPLE = 0x8B5CF6;
    private static final int BLUE = 0x3498DB;
    private static final int CYAN = 0x00F5FF;
    private static final int PINK = 0xFF36D3;
    private static final int CRIMSON = 0xA82139;
    private static final int FIRST_KILL = 0xF37930;
    private static final String[] MEDALS = {"\uD83E\uDD47", "\uD83E\uDD48", "\uD83E\uDD49"};
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final long MINUTE = TimeUnit.MINUTES.toNanos(1);
    private static final String DEFAULT_STEVE_UUID = "c06f89064c8a49119c29ea1dbd1aab82";

    private final Path config;
    private final LongSupplier clock;
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(64), task -> {
            Thread thread = new Thread(task, "GoldClaim Hall of Fame");
            thread.setDaemon(true);
            return thread;
        });
    private final RateLimit pulls = new RateLimit();
    private final RateLimit sentPulls = new RateLimit();
    private Long lastPreview;
    private volatile URI endpoint;
    private HttpClient client;

    HallOfFame(Path config) {
        this(config, System::nanoTime, null);
        if (!testScope()) submit(this::load);
    }

    HallOfFame(Path config, LongSupplier clock, URI endpoint) {
        this.config = config;
        this.clock = clock;
        this.endpoint = endpoint;
    }

    static final class RateLimit {
        private final Map<UUID, Long> last = new HashMap<>();

        boolean allows(UUID player, long now) {
            this.last.values().removeIf(time -> now - time >= MINUTE);
            return !this.last.containsKey(player);
        }

        void posted(UUID player, long now) {
            this.last.put(player, now);
        }
    }

    static URI parseEndpoint(String content) {
        String value = content.strip();
        if (PLACEHOLDER.equals(value)) return null;
        if (!WEBHOOK.matcher(value).matches()) throw new IllegalArgumentException("Invalid Discord webhook URL");
        return URI.create(value);
    }

    private void load() {
        try {
            Files.createDirectories(this.config.getParent());
            if (Files.notExists(this.config, LinkOption.NOFOLLOW_LINKS)) {
                Files.writeString(this.config, PLACEHOLDER + "\n", StandardOpenOption.CREATE_NEW);
            }
            if (!Files.isRegularFile(this.config, LinkOption.NOFOLLOW_LINKS) || Files.size(this.config) > 4096) {
                throw new IOException("Invalid webhook file");
            }
            this.endpoint = parseEndpoint(Files.readString(this.config));
        } catch (IOException | IllegalArgumentException | SecurityException failure) {
            this.endpoint = null;
            LOGGER.warn("Hall of Fame is disabled: check the webhook URL on line 1 of {}.", CONFIG);
        }
    }

    void pull(ServerPlayerEntity player, List<ItemStack> items) {
        if (testScope() || this.endpoint == null || GoldClaimMod.isTestingWorld(player.getServerWorld())) return;
        ChampionshipService.Reward best = null;
        ChampionshipService.Category category = null;
        ItemStack bestStack = null;
        int strength = 0;
        for (ItemStack stack : items) {
            if (stack.isEmpty()) continue;
            var reward = ChampionshipService.reward(stack);
            var candidate = ChampionshipService.categorize(reward.id(), reward.large());
            if (candidate == null) continue;
            int priority = switch (candidate) {
                case LARGE_PLUSHIE -> 3;
                case RARE_ARTIFACT -> 2;
                case GANG_SWORD -> 1;
                default -> 0;
            };
            if (priority > strength) {
                strength = priority;
                best = reward;
                bestStack = stack;
                category = candidate;
            }
        }
        if (best == null) return;
        String item = itemName(best, bestStack);
        announcePlayer(player.getUuid(), pullEmbed(category, player.getUuid(), player.getGameProfile().getName(), item));
    }

    static boolean testScope() {
        return Boolean.getBoolean("goldclaim.hallOfFame.testScope");
    }

    void neon(ServerPlayerEntity player, String item) {
        if (testScope()) return;
        announcePlayer(player.getUuid(), neonEmbed(player.getUuid(), player.getGameProfile().getName(), item));
    }

    void boss(ServerPlayerEntity player, String boss, boolean first, List<String> assists) {
        if (testScope()) return;
        announceBoss(player.getUuid(), player.getGameProfile().getName(), boss, first, assists);
    }

    void announceBoss(UUID player, String name, String boss, boolean first, List<String> assists) {
        if (this.endpoint == null) return;
        var embed = bossEmbed(player, name, boss, first, assists);
        if (first) send(List.of(embed));
        else announcePlayer(player, embed);
    }

    void rotation(String pool, List<String> active) {
        if (testScope() || this.endpoint == null) return;
        send(List.of(rotationEmbed(pool, active)));
    }

    void eventStart(String name, long leadMillis) {
        if (this.endpoint != null) send(List.of(eventStartEmbed(name, leadMillis)));
    }

    boolean priority(JsonObject embed, Consumer<Boolean> completion) {
        if (testScope() || this.endpoint == null) {
            completion.accept(false);
            return false;
        }
        return submit(() -> {
            URI url = this.endpoint;
            boolean posted = url != null && post(url, List.of(embed));
            completion.accept(posted);
        });
    }

    static JsonObject welcomeEmbed(UUID player, String name, boolean returning) {
        JsonObject welcome = embed(returning ? "Welcome Back!" : "Welcome to The Gangs!",
            returning ? "Good to have you back, **" + safe(name, 80) + "**. Your next adventure is waiting."
                : "A new face joins the crew: **" + safe(name, 80) + "**. Make yourself at home!",
            GOLD);
        avatar(welcome, "thumbnail", player, 64);
        return welcome;
    }

    static JsonObject kitStreakEmbed(UUID player, String name, int streak) {
        JsonObject notice = embed("\uD83D\uDCE6 Weekly Kit Streak!",
            safe(name, 80) + " claimed a weekly kit for **" + streak + " consecutive weeks**.", GOLD);
        avatar(notice, "thumbnail", player, 64);
        return notice;
    }

    static JsonObject serverMilestoneEmbed(String milestone, long count) {
        return embed("\uD83C\uDFC6 Server Milestone!",
            "The server reached **" + count + " " + safe(milestone, 80) + "**.", PURPLE);
    }

    static JsonObject milestoneEmbed(UUID player, String name, List<String> achievements) {
        String who = "**" + safe(name, 80) + "**";
        String description = achievements.size() == 1 ? who + " " + achievements.get(0) + "!"
            : who + " reached new milestones:\n" + String.join("\n",
                achievements.stream().limit(10).map(text -> "\u2022 " + text).toList());
        JsonObject milestone = embed("\uD83C\uDFC5 MILESTONE!", description, GOLD);
        avatar(milestone, "thumbnail", player, 64);
        return milestone;
    }

    static final String RECAP_NEON = "NEON_SIGN";
    private static final int RECAP_PULL_LINES = 10;
    private static final int RECAP_NAME_LIST = 15;

    /** The Sunday recap: top pulls, boss kills, new players, and most active player when session data exists. */
    static JsonObject recapEmbed(HeraldStateStore.RecapSnapshot recap, long boundary) {
        String week = java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)
            .format(java.time.Instant.ofEpochMilli(boundary).atZone(WeeklyRecap.ZONE));
        JsonObject embed = embed("\uD83D\uDCF0 Weekly Recap",
            "Here's what the gang got up to since the last recap.", GOLD);
        JsonArray fields = new JsonArray();
        if (!recap.pulls().isEmpty()) {
            var pulls = recap.pulls().stream()
                .sorted(java.util.Comparator.comparingInt(pull -> recapRank(pull.category()))).toList();
            List<String> lines = new java.util.ArrayList<>(pulls.stream().limit(RECAP_PULL_LINES)
                .map(pull -> recapIcon(pull.category()) + " **" + safe(pull.name(), 32) + "** \u2014 "
                    + safe(pull.item(), 60)).toList());
            if (pulls.size() > RECAP_PULL_LINES) lines.add("\u2026and " + (pulls.size() - RECAP_PULL_LINES) + " more");
            field(fields, "\uD83C\uDFC6 Top pulls", String.join("\n", lines));
        }
        int kills = recap.bossKills().values().stream().mapToInt(Integer::intValue).sum();
        if (kills > 0) {
            int best = recap.bossKills().values().stream().mapToInt(Integer::intValue).max().orElse(0);
            List<String> leaders = recap.bossKills().entrySet().stream().filter(entry -> entry.getValue() == best)
                .map(entry -> recapName(recap, entry.getKey())).sorted().limit(3).toList();
            field(fields, "\u2694\uFE0F Boss kills", "**" + kills + "** boss " + (kills == 1 ? "kill" : "kills")
                + "\nTop boss killer: " + String.join(", ", leaders.stream().map(leader -> "**" + safe(leader, 32) + "**").toList())
                + " (" + best + ")");
        }
        if (!recap.newPlayers().isEmpty()) {
            List<String> names = recap.newPlayers().stream().limit(RECAP_NAME_LIST)
                .map(uuid -> safe(recapName(recap, uuid), 32)).toList();
            String more = recap.newPlayers().size() > RECAP_NAME_LIST
                ? " and " + (recap.newPlayers().size() - RECAP_NAME_LIST) + " more" : "";
            field(fields, "\uD83D\uDC4B New players", "**" + recap.newPlayers().size() + "** joined the gang: "
                + String.join(", ", names) + more);
        }
        recap.activeMillis().entrySet().stream().filter(entry -> entry.getValue() > 0)
            .max(java.util.Map.Entry.<String, Long>comparingByValue()
                .thenComparing(entry -> recapName(recap, entry.getKey()), java.util.Comparator.reverseOrder()))
            .ifPresent(active -> field(fields, "\u23F1\uFE0F Most active",
                "**" + safe(recapName(recap, active.getKey()), 32) + "** \u2014 "
                    + hoursMinutes(active.getValue()) + " online"));
        embed.add("fields", fields);
        var footer = new JsonObject();
        footer.addProperty("text", "Week ending " + week + " \u2022 7 PM Eastern");
        embed.add("footer", footer);
        return embed;
    }

    /** Chat-safe plain text of an embed, for the owner-only preview that never posts. */
    static List<String> plainText(JsonObject embed) {
        List<String> lines = new java.util.ArrayList<>();
        lines.add(unmark(embed.get("title").getAsString()));
        lines.add(unmark(embed.get("description").getAsString()));
        if (embed.has("fields")) {
            for (var element : embed.getAsJsonArray("fields")) {
                JsonObject field = element.getAsJsonObject();
                lines.add(unmark(field.get("name").getAsString()));
                for (String value : field.get("value").getAsString().split("\n")) lines.add("  " + unmark(value));
            }
        }
        if (embed.has("footer")) lines.add(unmark(embed.getAsJsonObject("footer").get("text").getAsString()));
        return lines;
    }

    private static String unmark(String text) {
        return text.replace("**", "").replaceAll("\\\\([\\\\`*_~|<>\\[\\]])", "$1");
    }

    private static void field(JsonArray fields, String name, String value) {
        var field = new JsonObject();
        field.addProperty("name", name);
        field.addProperty("value", value.length() > 1024 ? value.substring(0, 1021) + "..." : value);
        fields.add(field);
    }

    private static int recapRank(String category) {
        if (ChampionshipService.Category.LARGE_PLUSHIE.name().equals(category)) return 0;
        if (ChampionshipService.Category.RARE_ARTIFACT.name().equals(category)) return 1;
        return 2;
    }

    private static String recapIcon(String category) {
        if (ChampionshipService.Category.LARGE_PLUSHIE.name().equals(category)) return "\uD83E\uDDF8";
        if (ChampionshipService.Category.RARE_ARTIFACT.name().equals(category)) return "\u2728";
        return "\u26A1";
    }

    private static String hoursMinutes(long millis) {
        long minutes = Math.max(0L, millis) / 60_000L;
        return minutes >= 60 ? minutes / 60 + "h " + minutes % 60 + "m" : minutes + "m";
    }

    private static String recapName(HeraldStateStore.RecapSnapshot recap, String uuid) {
        String name = recap.names().get(uuid);
        return name == null || name.isBlank() ? "A player" : name;
    }

    static JsonObject eventStartEmbed(String name, long leadMillis) {
        String timing = leadMillis > 0
            ? "\nFirst drop in " + ChampionshipService.formatDuration(leadMillis) + "."
            : "";
        return embed("Event Starting", safe(name, 120) + timing, PURPLE);
    }

    private void announcePlayer(UUID uuid, JsonObject embed) {
        long now = this.clock.getAsLong();
        if (this.endpoint == null || !this.pulls.allows(uuid, now)) return;
        if (submit(() -> {
            URI url = this.endpoint;
            if (url != null && this.sentPulls.allows(uuid, this.clock.getAsLong())) {
                post(url, List.of(embed));
                this.sentPulls.posted(uuid, this.clock.getAsLong());
            }
        })) {
            this.pulls.posted(uuid, now);
        }
    }

    static String itemName(ChampionshipService.Reward reward, ItemStack stack) {
        if (reward.large() && stack.getNbt() != null) {
            var plushie = stack.getNbt().getCompound("Plushie");
            String name = plushie.getString("Name");
            if (!name.isBlank()) return name;
            String id = plushie.getString("Id");
            if (!id.isBlank()) return titleCase(id.replaceFirst("_large$", ""));
        }
        return switch (reward.id()) {
            case "gangshats:sword_skymeteor" -> "Skymeteor Sword";
            case "gangshats:sword_tree" -> "Tree Sword";
            case "gangshats:sword_vine" -> "Vine Sword";
            default -> titleCase(reward.id().substring(reward.id().indexOf(':') + 1));
        };
    }

    static String titleCase(String id) {
        return String.join(" ", java.util.Arrays.stream(id.split("_"))
            .filter(part -> !part.isEmpty())
            .map(part -> part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1)).toList());
    }

    record Standing(String uuid, String name, int points) {}

    void sessionEnd(String event, List<Map.Entry<String, ChampionshipService.Standing>> board, boolean finale) {
        if (testScope() || this.endpoint == null) return;
        var top = board.stream().limit(3)
            .map(entry -> new Standing(entry.getKey(), entry.getValue().name, entry.getValue().points)).toList();
        send(sessionEmbeds(event, top, finale));
    }

    static List<JsonObject> sessionEmbeds(String event, List<Standing> top, boolean finale) {
        var board = embed("Championship Leaderboard", safe(event, 120), PURPLE);
        var fields = new JsonArray();
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            Standing entry = top.get(i);
            var field = new JsonObject();
            field.addProperty("name", MEDALS[i] + " " + safe(entry.name(), 80));
            field.addProperty("value", entry.points() + " points");
            fields.add(field);
        }
        if (fields.isEmpty()) board.addProperty("description", safe(event, 120) + "\nNo points scored yet.");
        else board.add("fields", fields);
        var footer = new JsonObject();
        footer.addProperty("text", "Hall of Fame");
        board.add("footer", footer);
        if (!finale || top.isEmpty() || top.get(0).points() <= 0) return List.of(board);
        Standing winner = top.get(0);
        var crown = embed("\uD83D\uDC51 CHAMPION CROWNED!", safe(winner.name(), 80) + " \u2022 " + winner.points() + " points", GOLD);
        UUID winnerId = null;
        try {
            if (winner.uuid() != null) {
                var parsed = UUID.fromString(winner.uuid());
                if (parsed.toString().equalsIgnoreCase(winner.uuid())) winnerId = parsed;
            }
        } catch (IllegalArgumentException failure) {
            // Older or malformed standings may not contain a usable UUID.
        }
        avatar(crown, "image", winnerId, 256);
        return List.of(board, crown);
    }

    int preview(ServerCommandSource source, Preview type) {
        if (testScope()) {
            previewEmbed(type);
            source.sendFeedback(() -> Text.literal("[Hall of Fame] Test scope: built " + type.command
                + " without sending to Discord."), false);
            return 1;
        }
        long now = System.nanoTime();
        if (this.lastPreview != null && now - this.lastPreview < MINUTE) {
            source.sendError(Text.literal("[Hall of Fame] Wait one minute between previews."));
            return 0;
        }
        if (!submit(() -> {
            load();
            URI url = this.endpoint;
            boolean posted = url != null && post(url, List.of(previewEmbed(type)));
            source.getServer().execute(() -> {
                if (posted) source.sendFeedback(() -> Text.literal("[Hall of Fame] Posted the " + type.command + " sample."), false);
                else source.sendError(Text.literal("[Hall of Fame] Preview failed. Check the webhook config and server log."));
            });
        })) {
            source.sendError(Text.literal("[Hall of Fame] The announcement queue is unavailable."));
            return 0;
        }
        this.lastPreview = now;
        source.sendFeedback(() -> Text.literal("[Hall of Fame] Checking the config and sending the preview asynchronously."), false);
        return 1;
    }

    enum Preview {
        LARGE_PLUSHIE("large-plushie"), RARE_ARTIFACT("rare-artifact"), SPECIAL_SWORD("special-sword"),
        LEADERBOARD("leaderboard"), CHAMPION("champion"), NEON("neon"), BOSS("boss"),
        FIRST_KILL("first-kill"), ROTATION("rotation"), EVENT_START("event-start");

        final String command;

        Preview(String command) {
            this.command = command;
        }
    }

    static JsonObject previewEmbed(Preview type) {
        UUID sample = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
        var top = List.of(new Standing(sample.toString(), "Steve (sample)", 65),
            new Standing("", "Alex (sample)", 45), new Standing("", "Sam (sample)", 25));
        JsonObject embed = switch (type) {
            case LARGE_PLUSHIE -> pullEmbed(ChampionshipService.Category.LARGE_PLUSHIE, sample, "Steve (sample)", "Large Pikachu");
            case RARE_ARTIFACT -> pullEmbed(ChampionshipService.Category.RARE_ARTIFACT, sample, "Steve (sample)", "Cloud in a Bottle");
            case SPECIAL_SWORD -> pullEmbed(ChampionshipService.Category.GANG_SWORD, sample, "Steve (sample)", "Skymeteor Sword");
            case LEADERBOARD -> sessionEmbeds("Sample championship", top, false).get(0);
            case CHAMPION -> sessionEmbeds("Sample championship", top, true).get(1);
            case NEON -> neonEmbed(sample, "Steve (sample)", "Neon Space Visor");
            case BOSS -> bossEmbed(sample, "Steve (sample)", "Night Lich", false, List.of());
            case FIRST_KILL -> bossEmbed(sample, "Steve (sample)", "Guardian of Gaia", true, List.of("Alex (sample)"));
            case ROTATION -> rotationEmbed("Neon Signs", List.of("Neon Space Visor", "Neon Maze Ghost"));
            case EVENT_START -> eventStartEmbed("Sample championship", 300_000);
        };
        embed.addProperty("title", "[PREVIEW] " + embed.get("title").getAsString());
        return embed;
    }

    static JsonObject neonEmbed(UUID player, String name, String item) {
        var neon = embed("\u26A1 NEON SIGN FOUND!", safe(name, 80) + " found **" + safe(item, 180)
            + "** in RSW loot.", CYAN);
        avatar(neon, "thumbnail", player, 64);
        var footer = new JsonObject();
        footer.addProperty("text", "\uD83E\uDE77 RSW Neon Collection");
        neon.add("footer", footer);
        return neon;
    }

    static JsonObject rotationEmbed(String pool, List<String> active) {
        String names = active.isEmpty() ? "None active" : String.join("\n",
            active.stream().map(item -> "\u2022 **" + safe(item, 180) + "**").toList());
        return embed("\u26A1 Weekly RSW Rares: " + safe(pool, 80), names, PINK);
    }

    static JsonObject bossEmbed(UUID player, String name, String boss, boolean first, List<String> assists) {
        var defeat = embed(first ? "\uD83D\uDD25 FIRST KILL!" : "\uD83D\uDC80 BOSS DEFEATED!",
            safe(name, 80) + " defeated **" + safe(boss, 180) + "**.", first ? FIRST_KILL : CRIMSON);
        avatar(defeat, "thumbnail", player, 64);
        if (!assists.isEmpty()) {
            var fields = new JsonArray();
            var field = new JsonObject();
            field.addProperty("name", "Fought alongside");
            field.addProperty("value", String.join(", ", assists.stream().limit(20).map(playerName -> safe(playerName, 32)).toList()));
            fields.add(field);
            defeat.add("fields", fields);
        }
        return defeat;
    }

    static JsonObject pullEmbed(ChampionshipService.Category category, UUID player, String name, String item) {
        String description = safe(name, 80) + " pulled **" + safe(item, 180) + "**!";
        JsonObject embed = switch (category) {
            case LARGE_PLUSHIE -> embed("\uD83E\uDDF8 LARGE PLUSHIE PULLED!", description, GOLD);
            case RARE_ARTIFACT -> embed("\u2728 RARE PULL!", description, PURPLE);
            case GANG_SWORD -> embed("\u2694\uFE0F SPECIAL SWORD!", description, BLUE);
            default -> throw new IllegalArgumentException("Not a Hall of Fame reward");
        };
        avatar(embed, "thumbnail", player, 64);
        return embed;
    }

    private static JsonObject embed(String title, String description, int color) {
        var embed = new JsonObject();
        embed.addProperty("title", title);
        embed.addProperty("description", description);
        embed.addProperty("color", color);
        return embed;
    }

    private static void avatar(JsonObject embed, String field, UUID uuid, int size) {
        if (uuid == null) LOGGER.warn("Using the default Hall of Fame avatar: missing or invalid player UUID.");
        String identity = uuid == null ? DEFAULT_STEVE_UUID : uuid.toString().replace("-", "");
        var image = new JsonObject();
        image.addProperty("url", "https://minotar.net/helm/" + identity + "/" + size);
        embed.add(field, image);
    }

    private static String safe(String text, int limit) {
        String flat = text.replaceAll("[\\p{Cntrl}\\p{Cf}]", " ").replace("@", "\uFF20");
        if (flat.length() > limit) {
            int end = Character.isHighSurrogate(flat.charAt(limit - 1)) ? limit - 1 : limit;
            flat = flat.substring(0, end);
        }
        return flat.replaceAll("([\\\\`*_~|<>\\[\\]])", "\\\\$1");
    }

    static JsonObject payload(List<JsonObject> embeds) {
        var payload = new JsonObject();
        var mentions = new JsonObject();
        mentions.add("parse", new JsonArray());
        payload.add("allowed_mentions", mentions);
        var values = new JsonArray();
        embeds.forEach(values::add);
        payload.add("embeds", values);
        return payload;
    }

    private boolean send(List<JsonObject> embeds) {
        return submit(() -> {
            URI url = this.endpoint;
            if (url != null) post(url, embeds);
        });
    }

    private boolean submit(Runnable job) {
        try {
            this.worker.execute(job);
            return true;
        } catch (RejectedExecutionException failure) {
            LOGGER.warn("Hall of Fame announcement skipped: the send queue is unavailable.");
            return false;
        }
    }

    private boolean post(URI url, List<JsonObject> embeds) {
        try {
            if (this.client == null) {
                this.client = HttpClient.newBuilder().connectTimeout(TIMEOUT).followRedirects(HttpClient.Redirect.NEVER).build();
            }
            HttpRequest request = HttpRequest.newBuilder(url).timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload(embeds).toString())).build();
            int status = this.client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status >= 200 && status < 300) return true;
            LOGGER.warn("Hall of Fame announcement was not accepted by Discord (HTTP {}).", status);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Hall of Fame announcement interrupted.");
        } catch (IOException | RuntimeException failure) {
            // Exception messages and response bodies can contain the webhook credential.
            LOGGER.warn("Hall of Fame announcement failed to send.");
        }
        return false;
    }

    @Override
    public void close() {
        this.worker.shutdownNow();
    }
}
