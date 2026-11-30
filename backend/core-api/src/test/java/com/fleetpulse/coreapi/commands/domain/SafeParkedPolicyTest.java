package com.fleetpulse.coreapi.commands.domain;

import org.junit.jupiter.api.Test;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.NOW;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SafeParkedPolicyTest {

    @Test
    void RN09_safelyParkedWhenOnlineStoppedAndRecent() {
        assertTrue(SafeParkedPolicy.isSafelyParked(new LiveState(true, NOW.minusSeconds(29), 0), NOW));
    }

    @Test
    void RN09_notSafelyParkedWhenAnyConditionFails() {
        assertFalse(SafeParkedPolicy.isSafelyParked(new LiveState(false, NOW.minusSeconds(5), 0), NOW), "offline");
        assertFalse(SafeParkedPolicy.isSafelyParked(new LiveState(true, NOW.minusSeconds(5), 1), NOW), "moving");
        assertFalse(SafeParkedPolicy.isSafelyParked(new LiveState(true, NOW.minusSeconds(30), 0), NOW), "30 s old");
        assertFalse(SafeParkedPolicy.isSafelyParked(new LiveState(true, NOW.plusSeconds(5), 0), NOW), "future time");
        assertFalse(SafeParkedPolicy.isSafelyParked(LiveState.unknown(), NOW), "no position");
    }
}
