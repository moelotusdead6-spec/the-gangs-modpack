package com.elysium.goldclaim;

import static org.junit.Assert.*;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class HallOfFameTest {
    private static final UUID STEVE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
    private static final String STEVE_AVATAR = "https://minotar.net/helm/8667ba71b85a4004af54457a9734eed7";

    @Test
    public void previewIncludesNeonAndBothBossEmbedsWithoutMentionParsing() {
        var previews = Arrays.stream(HallOfFame.Preview.values()).map(HallOfFame::previewEmbed).toList();
        var payload = HallOfFame.payload(previews);
        assertFalse(payload.has("content"));
        assertTrue(payload.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").isEmpty());
        var embeds = payload.getAsJsonArray("embeds");
        assertEquals(10, embeds.size());
        assertEquals("[PREVIEW] \uD83E\uDDF8 LARGE PLUSHIE PULLED!", embeds.get(0).getAsJsonObject().get("title").getAsString());
        assertEquals(0xF5B942, embeds.get(0).getAsJsonObject().get("color").getAsInt());
        assertTrue(embeds.get(0).getAsJsonObject().getAsJsonObject("thumbnail").get("url").getAsString().endsWith("/64"));
        assertEquals("[PREVIEW] \u2728 RARE PULL!", embeds.get(1).getAsJsonObject().get("title").getAsString());
        assertEquals(0x8B5CF6, embeds.get(1).getAsJsonObject().get("color").getAsInt());
        assertEquals("[PREVIEW] \u2694\uFE0F SPECIAL SWORD!", embeds.get(2).getAsJsonObject().get("title").getAsString());
        assertEquals(0x3498DB, embeds.get(2).getAsJsonObject().get("color").getAsInt());
        var standings = embeds.get(3).getAsJsonObject().getAsJsonArray("fields");
        assertEquals("\uD83E\uDD47 Steve (sample)", standings.get(0).getAsJsonObject().get("name").getAsString());
        assertTrue(standings.get(1).getAsJsonObject().get("name").getAsString().startsWith("\uD83E\uDD48 "));
        assertTrue(standings.get(2).getAsJsonObject().get("name").getAsString().startsWith("\uD83E\uDD49 "));
        assertEquals("65 points", standings.get(0).getAsJsonObject().get("value").getAsString());
        var champion = embeds.get(4).getAsJsonObject();
        assertEquals("[PREVIEW] \uD83D\uDC51 CHAMPION CROWNED!", champion.get("title").getAsString());
        assertEquals(STEVE_AVATAR + "/256", champion.getAsJsonObject("image").get("url").getAsString());
        var neon = embeds.get(5).getAsJsonObject();
        assertEquals(0x00F5FF, neon.get("color").getAsInt());
        assertTrue(neon.get("description").getAsString().contains("Neon Space Visor"));
        assertEquals(STEVE_AVATAR + "/64", neon.getAsJsonObject("thumbnail").get("url").getAsString());
        var repeat = embeds.get(6).getAsJsonObject();
        var first = embeds.get(7).getAsJsonObject();
        assertTrue(repeat.get("title").getAsString().contains("BOSS DEFEATED"));
        assertTrue(first.get("title").getAsString().contains("FIRST KILL"));
        assertNotEquals(repeat.get("color"), first.get("color"));
        assertTrue(first.getAsJsonArray("fields").toString().contains("Alex (sample)"));
    }

    @Test
    public void onlyRealEventStartsReachTheRecordingConsumer() {
        var start = new RecordingPipeline.EventStart("@everyone: Holiday Drop", 300_000);
        var recorded = new ArrayList<RecordingPipeline.Event>();
        RecordingPipeline.dispatch(start, true, false, recorded::add);
        RecordingPipeline.dispatch(start, false, true, recorded::add);
        RecordingPipeline.dispatch(start, false, false, recorded::add);
        assertEquals(List.of(start), recorded);
        var embed = HallOfFame.eventStartEmbed(start.name(), start.leadMillis());
        String text = embed.get("description").getAsString();
        assertTrue(text.contains("Holiday Drop"));
        assertFalse(text.contains("@everyone"));
        assertTrue(text.contains("First drop in "));
    }

    @Test
    public void bossAvatarUsesUuidEvenWhenPlayerNameEndsWithUnderscores() {
        var boss = HallOfFame.bossEmbed(UUID.fromString("a5d6c28d-5974-4114-bc04-df74a8fc54e4"),
            "Xander_____", "Wither", false, List.of());
        assertEquals("https://minotar.net/helm/a5d6c28d59744114bc04df74a8fc54e4/64",
            boss.getAsJsonObject("thumbnail").get("url").getAsString());
    }

    @Test
    public void championWithUnusableUuidGetsDefaultAvatarWithoutNameLookup() {
        for (String id : new String[] {null, "", "1-1-1-1-1"}) {
            var winner = new HallOfFame.Standing(id, "Xander_____", 50);
            var champion = HallOfFame.sessionEmbeds("Final", List.of(winner), true).get(1);
            assertEquals("https://minotar.net/helm/c06f89064c8a49119c29ea1dbd1aab82/256",
                champion.getAsJsonObject("image").get("url").getAsString());
        }
    }

    @Test
    public void onlyFinalWithScoredWinnerCrownsAndUserTextCannotMention() {
        var winners = List.of(new HallOfFame.Standing(STEVE.toString(), "@everyone", 50));
        assertEquals(1, HallOfFame.sessionEmbeds("@here", winners, false).size());
        assertEquals(1, HallOfFame.sessionEmbeds("Final", List.of(), true).size());
        assertEquals(1, HallOfFame.sessionEmbeds("Final", List.of(new HallOfFame.Standing(STEVE.toString(), "Steve", 0)), true).size());
        var embeds = HallOfFame.sessionEmbeds("@here", winners, true).toString();
        assertFalse(embeds.contains("@here"));
        assertFalse(embeds.contains("@everyone"));
        var pull = HallOfFame.pullEmbed(ChampionshipService.Category.LARGE_PLUSHIE, STEVE, "Steve", "@here **").toString();
        assertFalse(pull.contains("@here"));
        var boss = HallOfFame.bossEmbed(STEVE, "@everyone", "@here", true, List.of("@everyone")).toString();
        var rotation = HallOfFame.rotationEmbed("@here", List.of("@everyone")).toString();
        assertFalse(boss.contains("@everyone") || boss.contains("@here"));
        assertFalse(rotation.contains("@everyone") || rotation.contains("@here"));
    }

    @Test
    public void playerCooldownExpiresAtExactlyOneMinuteAndIsIndependent() {
        var cooldown = new HallOfFame.RateLimit();
        var alex = new UUID(0, 1);
        long start = 100;
        long minute = TimeUnit.MINUTES.toNanos(1);
        assertTrue(cooldown.allows(STEVE, start));
        cooldown.posted(STEVE, start);
        assertTrue(cooldown.allows(alex, start));
        assertFalse(cooldown.allows(STEVE, start + minute - 1));
        assertTrue(cooldown.allows(STEVE, start + minute));
    }

    @Test
    public void firstKillPostsInsideCooldownWithoutConsumingTheNormalAllowance() throws Exception {
        var received = new LinkedBlockingQueue<String>();
        var webhook = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        webhook.createContext("/", request -> {
            try (request) {
                var body = new String(request.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                request.sendResponseHeaders(204, -1);
                received.add(JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("embeds")
                    .get(0).getAsJsonObject().get("title").getAsString());
            }
        });
        webhook.start();
        var uri = URI.create("http://127.0.0.1:" + webhook.getAddress().getPort());
        var alex = new UUID(0, 1);
        try (var hall = new HallOfFame(Path.of("unused"), () -> 100L, uri)) {
            hall.announceBoss(STEVE, "Steve", "Wither", false, List.of());
            hall.announceBoss(STEVE, "Steve", "Wither", false, List.of());
            hall.announceBoss(STEVE, "Steve", "Night Lich", true, List.of());
            hall.announceBoss(STEVE, "Steve", "Night Lich", false, List.of());
            hall.announceBoss(alex, "Alex", "Wither", true, List.of());
            hall.announceBoss(alex, "Alex", "Wither", false, List.of());

            assertEquals("\uD83D\uDC80 BOSS DEFEATED!", received.poll(5, TimeUnit.SECONDS));
            assertEquals("\uD83D\uDD25 FIRST KILL!", received.poll(5, TimeUnit.SECONDS));
            assertEquals("\uD83D\uDD25 FIRST KILL!", received.poll(5, TimeUnit.SECONDS));
            assertEquals("\uD83D\uDC80 BOSS DEFEATED!", received.poll(5, TimeUnit.SECONDS));
        } finally {
            webhook.stop(0);
        }
    }

    @Test
    public void placeholderDisablesAndOnlyHttpsDiscordWebhookIsAccepted() {
        assertNull(HallOfFame.parseEndpoint(HallOfFame.PLACEHOLDER + "\n"));
        assertEquals("discord.com", HallOfFame.parseEndpoint("https://discord.com/api/webhooks/123/fake_token").getHost());
        for (String invalid : List.of("", "https://discord.com.example/api/webhooks/123/fake_token",
                "http://discord.com/api/webhooks/123/fake_token", "https://discord.com/api/webhooks/123/fake_token?wait=true")) {
            var error = assertThrows(IllegalArgumentException.class, () -> HallOfFame.parseEndpoint(invalid));
            assertFalse(error.getMessage().contains("fake_token"));
        }
    }
}
