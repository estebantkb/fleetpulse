package com.fleetpulse.coreapi.commands.application;

import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryAuditLog;
import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryCommandStore;
import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryEngineRequestStore;
import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryFleetDirectory;
import com.fleetpulse.coreapi.commands.application.port.PublishCommandEventPort;
import com.fleetpulse.coreapi.commands.domain.Actor;
import com.fleetpulse.coreapi.commands.domain.EngineRequest;
import com.fleetpulse.coreapi.commands.domain.LiveState;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.DRIVER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.NOW;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.OWNER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.PHONE_ONLY_VEHICLE;

/** Both services wired with the in-memory adapters, a clock the test moves and recording fakes. */
class CommandTestBed {

    final InMemoryFleetDirectory directory = new InMemoryFleetDirectory();
    final InMemoryCommandStore commandStore = new InMemoryCommandStore();
    final InMemoryEngineRequestStore requestStore = new InMemoryEngineRequestStore();
    final InMemoryAuditLog audit = new InMemoryAuditLog();
    final List<UUID> sentToDevice = new ArrayList<>();
    final List<UUID> published = new ArrayList<>();
    final MutableClock clock = new MutableClock(NOW);

    final VehicleCommandService commands;
    final EngineRequestService requests;

    CommandTestBed() {
        for (Actor actor : List.of(ADMIN, OWNER, DRIVER)) {
            directory.putActor(actor);
        }
        directory.putTarget(COBAN_VEHICLE);
        directory.putTarget(PHONE_ONLY_VEHICLE);

        PublishCommandEventPort events = new PublishCommandEventPort() {
            @Override
            public void commandChanged(VehicleCommand command) {
                published.add(command.id());
            }

            @Override
            public void engineRequestChanged(EngineRequest request) {
                published.add(request.id());
            }
        };
        CommandContext context = new CommandContext(directory, directory, directory, commandStore, requestStore,
                audit, events, clock);
        commands = new VehicleCommandService(context, commandStore, command -> sentToDevice.add(command.id()));
        requests = new EngineRequestService(context, requestStore, commands);
    }

    void vehicleIs(LiveState state) {
        directory.putLiveState(COBAN_VEHICLE.vehicleId(), state);
    }

    LiveState parkedNow() {
        return new LiveState(true, clock.instant().minusSeconds(2), 0);
    }

    LiveState movingNow() {
        return new LiveState(true, clock.instant().minusSeconds(2), 45);
    }

    static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
