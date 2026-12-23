package com.elysium.goldclaim;

import static org.junit.Assert.*;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;

public class RecordingPipelineTest {
    @Test
    public void suppressesPickupRecordingInTestScopes() {
        AtomicBoolean consumed = new AtomicBoolean();
        RecordingPipeline.Event event = new RecordingPipeline.Pickup(null, null);

        RecordingPipeline.dispatch(event, true, false, ignored -> consumed.set(true));
        assertFalse(consumed.get());
        RecordingPipeline.dispatch(event, false, true, ignored -> consumed.set(true));
        assertFalse(consumed.get());

        RecordingPipeline.dispatch(event, false, false, ignored -> consumed.set(true));
        assertTrue(consumed.get());
    }
}
