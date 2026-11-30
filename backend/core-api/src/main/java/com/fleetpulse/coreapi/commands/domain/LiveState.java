package com.fleetpulse.coreapi.commands.domain;

import java.time.Instant;

/** Live state of the device: online flag, time of the latest valid position and its speed. */
public record LiveState(boolean online, Instant lastValidPositionAt, double speedKmh) {

    public static LiveState unknown() {
        return new LiveState(false, null, 0);
    }
}
