package com.elysium.goldclaim;

import com.google.gson.JsonObject;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Posts one Hall of Fame recap per Sunday 19:00 America/New_York, catching up once after downtime. */
final class WeeklyRecap {
    static final ZoneId ZONE = ZoneId.of("America/New_York");
    static final long RETRY_MILLIS = TimeUnit.MINUTES.toMillis(10);

    interface Poster {
        /** Queues the embed; completion receives true only after Discord accepted it. */
        boolean post(JsonObject embed, Consumer<Boolean> completion);
    }

    private volatile boolean inFlight;
    private volatile long retryAt;

    /** The most recent Sunday 19:00 New York time at or before {@code nowMillis}, in epoch millis. */
    static long latestBoundary(long nowMillis) {
        ZonedDateTime now = Instant.ofEpochMilli(nowMillis).atZone(ZONE);
        ZonedDateTime boundary = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
            .withHour(19).withMinute(0).withSecond(0).withNano(0);
        if (boundary.isAfter(now)) boundary = boundary.minusWeeks(1);
        return boundary.toInstant().toEpochMilli();
    }

    /** Returns true when a recap was queued for posting. */
    boolean tick(HeraldStateStore state, Poster poster, long now) {
        if (state == null || poster == null || this.inFlight || now < this.retryAt) return false;
        long boundary = latestBoundary(now);
        if (!state.recapDue(boundary)) return false;
        HeraldStateStore.RecapSnapshot snapshot = state.recapSnapshot(now);
        if (snapshot.empty()) {
            state.recapHandled(boundary, snapshot);
            return false;
        }
        this.inFlight = true;
        boolean queued = poster.post(HallOfFame.recapEmbed(snapshot, boundary), posted -> {
            if (posted) {
                state.recapHandled(boundary, snapshot);
            } else {
                this.retryAt = now + RETRY_MILLIS;
            }
            this.inFlight = false;
        });
        if (!queued) {
            this.inFlight = false;
            this.retryAt = Math.max(this.retryAt, now + RETRY_MILLIS);
        }
        return queued;
    }
}
