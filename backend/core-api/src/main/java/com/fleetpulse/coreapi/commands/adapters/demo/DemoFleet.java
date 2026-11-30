package com.fleetpulse.coreapi.commands.adapters.demo;

import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryFleetDirectory;
import com.fleetpulse.coreapi.commands.domain.Actor;
import com.fleetpulse.coreapi.commands.domain.Actor.Role;
import com.fleetpulse.coreapi.commands.domain.CommandTarget;
import com.fleetpulse.coreapi.commands.domain.LiveState;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * Demo data for the {@code demo} profile only (local and QA, never production): one account with
 * an admin, an owner, a driver without the direct permission, a Coban vehicle and a phone-only
 * vehicle. The internal endpoint plays the GPS gateway and sets the live state of a vehicle.
 */
@Profile("demo")
@RestController
class DemoFleet {

    static final UUID ACCOUNT = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    static final UUID ADMIN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OWNER = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID DRIVER = UUID.fromString("33333333-3333-3333-3333-333333333333");
    static final UUID COBAN_VEHICLE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    static final UUID PHONE_VEHICLE = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private final InMemoryFleetDirectory directory;

    DemoFleet(InMemoryFleetDirectory directory) {
        this.directory = directory;
        directory.putActor(new Actor(ADMIN, ACCOUNT, Role.ACCOUNT_ADMIN, false));
        directory.putActor(new Actor(OWNER, ACCOUNT, Role.VEHICLE_OWNER, false));
        directory.putActor(new Actor(DRIVER, ACCOUNT, Role.DRIVER, false));
        directory.putTarget(new CommandTarget(COBAN_VEHICLE, ACCOUNT, OWNER, DRIVER, true));
        directory.putTarget(new CommandTarget(PHONE_VEHICLE, ACCOUNT, OWNER, DRIVER, false));
    }

    record LiveStateInput(boolean online, double speedKmh) {
    }

    /** A new valid position with this speed, reported now. */
    @PutMapping("/internal/v1/demo/vehicles/{vehicleId}/live-state")
    LiveState liveState(@PathVariable UUID vehicleId, @RequestBody LiveStateInput input) {
        LiveState state = new LiveState(input.online(), Instant.now(), input.speedKmh());
        directory.putLiveState(vehicleId, state);
        return state;
    }
}
