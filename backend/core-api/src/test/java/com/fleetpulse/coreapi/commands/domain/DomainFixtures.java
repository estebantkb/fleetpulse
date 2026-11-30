package com.fleetpulse.coreapi.commands.domain;

import com.fleetpulse.coreapi.commands.domain.Actor.Role;

import java.time.Instant;
import java.util.UUID;

/** Shared test data: one account with a Coban vehicle, its owner and its driver. */
public final class DomainFixtures {

    public static final Instant NOW = Instant.parse("2026-11-30T15:00:00Z");
    public static final UUID ACCOUNT = UUID.randomUUID();
    public static final UUID OTHER_ACCOUNT = UUID.randomUUID();

    public static final Actor ADMIN = new Actor(UUID.randomUUID(), ACCOUNT, Role.ACCOUNT_ADMIN, false);
    public static final Actor OWNER = new Actor(UUID.randomUUID(), ACCOUNT, Role.VEHICLE_OWNER, false);
    public static final Actor DRIVER = new Actor(UUID.randomUUID(), ACCOUNT, Role.DRIVER, false);
    public static final Actor TRUSTED_DRIVER = new Actor(DRIVER.userId(), ACCOUNT, Role.DRIVER, true);
    public static final Actor OTHER_DRIVER = new Actor(UUID.randomUUID(), ACCOUNT, Role.DRIVER, true);
    public static final Actor FOREIGN_ADMIN = new Actor(UUID.randomUUID(), OTHER_ACCOUNT, Role.ACCOUNT_ADMIN, false);

    public static final CommandTarget COBAN_VEHICLE =
            new CommandTarget(UUID.randomUUID(), ACCOUNT, OWNER.userId(), DRIVER.userId(), true);
    public static final CommandTarget PHONE_ONLY_VEHICLE =
            new CommandTarget(UUID.randomUUID(), ACCOUNT, OWNER.userId(), DRIVER.userId(), false);

    public static final String REASON = "Vehicle reported stolen";

    private DomainFixtures() {
    }

    public static LiveState parked() {
        return new LiveState(true, NOW.minusSeconds(5), 0);
    }

    public static LiveState moving() {
        return new LiveState(true, NOW.minusSeconds(5), 60);
    }

    public static LiveState offline() {
        return new LiveState(false, NOW.minusSeconds(5), 0);
    }
}
