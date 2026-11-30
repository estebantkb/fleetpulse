package com.fleetpulse.coreapi.commands.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * Domain service of RN-09: the vehicle is safely parked when the device is online and its
 * latest valid position is less than 30 seconds old and reports 0 km/h. The values are the
 * first proposal and are confirmed in the field test (FTW-99).
 */
public final class SafeParkedPolicy {

    public static final Duration MAX_POSITION_AGE = Duration.ofSeconds(30);

    private SafeParkedPolicy() {
    }

    public static boolean isSafelyParked(LiveState state, Instant now) {
        if (!state.online() || state.lastValidPositionAt() == null || state.speedKmh() != 0) {
            return false;
        }
        Duration age = Duration.between(state.lastValidPositionAt(), now);
        return !age.isNegative() && age.compareTo(MAX_POSITION_AGE) < 0;
    }
}
