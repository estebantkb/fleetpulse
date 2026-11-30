package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.adapters.persistence.InMemoryAuditLog;
import app.fleetpulse.core.commands.adapters.persistence.InMemoryCommandStore;
import app.fleetpulse.core.commands.adapters.persistence.InMemoryEngineRequestStore;
import app.fleetpulse.core.commands.adapters.persistence.InMemoryFleetDirectory;
import app.fleetpulse.core.commands.application.port.PublishCommandEventPort;
import app.fleetpulse.core.commands.application.port.SendToDevicePort;
import app.fleetpulse.core.commands.domain.Actor;
import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.LiveState;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static app.fleetpulse.core.commands.domain.DomainFixtures.ADMIN;
import static app.fleetpulse.core.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static app.fleetpulse.core.commands.domain.DomainFixtures.DRIVER;
import static app.fleetpulse.core.commands.domain.DomainFixtures.NOW;
import static app.fleetpulse.core.commands.domain.DomainFixtures.OWNER;
import static app.fleetpulse.core.commands.domain.DomainFixtures.PHONE_ONLY_VEHICLE;

/** Every use case wired with the in-memory adapters, a clock the test moves and recording fakes. */
class CommandTestBed {

    final InMemoryFleetDirectory directory = new InMemoryFleetDirectory();
    final InMemoryCommandStore commandStore = new InMemoryCommandStore();
    final InMemoryEngineRequestStore requestStore = new InMemoryEngineRequestStore();
    final InMemoryAuditLog audit = new InMemoryAuditLog();
    final List<UUID> sentToDevice = new ArrayList<>();
    final List<UUID> published = new ArrayList<>();
    final MutableClock clock = new MutableClock(NOW);

    final SendCommandUseCase send;
    final ReconfirmCommandUseCase reconfirm;
    final CancelCommandUseCase cancel;
    final RecordDeviceResultUseCase deviceResult;
    final WatchSafeParkingUseCase watchSafeParking;
    final ListCommandsUseCase listCommands;
    final RequestEngineStopUseCase requestStop;
    final AnswerEngineRequestUseCase answer;
    final ExpireEngineRequestsUseCase expire;
    final ListEngineRequestsUseCase listRequests;

    CommandTestBed() {
        for (Actor actor : List.of(ADMIN, OWNER, DRIVER)) {
            directory.putActor(actor);
        }
        directory.putVehicle(COBAN_VEHICLE);
        directory.putVehicle(PHONE_ONLY_VEHICLE);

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
        SendToDevicePort device = command -> sentToDevice.add(command.id());
        CommandLookup lookup = new CommandLookup(directory, directory, directory, commandStore, requestStore);
        CommandJournal journal = new CommandJournal(commandStore, requestStore, audit, events, clock);

        send = new SendCommandUseCase(lookup, journal, device, clock);
        reconfirm = new ReconfirmCommandUseCase(lookup, journal, device, clock);
        cancel = new CancelCommandUseCase(lookup, journal, clock);
        deviceResult = new RecordDeviceResultUseCase(lookup, journal, clock);
        watchSafeParking = new WatchSafeParkingUseCase(lookup, journal, commandStore, clock);
        listCommands = new ListCommandsUseCase(lookup, commandStore);
        requestStop = new RequestEngineStopUseCase(lookup, journal, clock);
        answer = new AnswerEngineRequestUseCase(lookup, journal, clock);
        expire = new ExpireEngineRequestsUseCase(journal, requestStore, clock);
        listRequests = new ListEngineRequestsUseCase(lookup, requestStore);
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
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
