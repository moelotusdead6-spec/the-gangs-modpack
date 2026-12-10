package com.elysium.goldclaim;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.Test;
import static org.junit.Assert.*;

public class ClaimToolStateTest {
    @Test
    public void cooldownIsPerUuidAndSurvivesSaveAtExactTenMinuteBoundary() {
        UUID player = UUID.randomUUID();
        ClaimToolState state = new ClaimToolState();
        assertEquals(0L, state.remainingMillis(player, 1_000L));
        state.recordUse(player, 1_000L);
        ClaimToolState restored = ClaimToolState.fromNbt(state.writeNbt(new NbtCompound()));
        assertEquals(600_000L, restored.remainingMillis(player, 1_000L));
        assertEquals(1L, restored.remainingMillis(player, 600_999L));
        assertEquals(0L, restored.remainingMillis(player, 601_000L));
        assertEquals(0L, restored.remainingMillis(UUID.randomUUID(), 1_000L));
    }
}
