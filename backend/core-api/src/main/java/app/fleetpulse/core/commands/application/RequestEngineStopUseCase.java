package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.CommandTarget;
import app.fleetpulse.core.commands.domain.EngineRequest;

import java.time.Clock;
import java.util.UUID;

/** US-13: a driver without the direct permission asks for the engine stop with a reason (RN-24). */
public class RequestEngineStopUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final Clock clock;

    public RequestEngineStopUseCase(CommandLookup lookup, CommandJournal journal, Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.clock = clock;
    }

    public EngineRequest request(UUID driverId, UUID vehicleId, String reason) {
        CommandTarget vehicle = lookup.vehicle(vehicleId);
        CommandPolicy.checkCanRequestStop(lookup.actor(driverId), vehicle);

        EngineRequest request = EngineRequest.open(vehicle, driverId, reason, clock.instant());
        journal.record(request, driverId);
        return request;
    }
}
