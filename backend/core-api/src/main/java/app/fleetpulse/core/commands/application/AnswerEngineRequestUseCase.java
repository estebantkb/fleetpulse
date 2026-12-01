package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.domain.Actor;
import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.CommandTarget;
import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.util.UUID;

/**
 * US-13: the account admin or the vehicle owner approves a request with two confirmations, which
 * creates a PENDING engine stop that continues as US-12, or rejects it (RN-24).
 */
public class AnswerEngineRequestUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final Clock clock;

    public AnswerEngineRequestUseCase(CommandLookup lookup, CommandJournal journal, Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.clock = clock;
    }

    public VehicleCommand approve(UUID approverId, UUID requestId, int confirmations) {
        Actor approver = lookup.actor(approverId);
        EngineRequest request = openRequest(approver, requestId);
        CommandTarget vehicle = lookup.vehicle(request.vehicleId());
        CommandPolicy.checkCanCommand(approver, vehicle);

        request.approve(approverId, confirmations, clock.instant());
        VehicleCommand command = VehicleCommand.fromApprovedRequest(vehicle, request, approverId,
                lookup.liveState(vehicle.vehicleId()), clock.instant());
        journal.record(request, approverId);
        journal.record(command, approverId);
        return command;
    }

    public EngineRequest reject(UUID approverId, UUID requestId) {
        EngineRequest request = openRequest(lookup.actor(approverId), requestId);

        request.reject(approverId, clock.instant());
        journal.record(request, approverId);
        return request;
    }

    /** Loads the request, checks the approver and records the expiry if it was due. */
    private EngineRequest openRequest(Actor approver, UUID requestId) {
        EngineRequest request = lookup.request(requestId);
        CommandPolicy.checkCanAnswerRequest(approver, lookup.vehicle(request.vehicleId()));
        if (request.expireIfDue(clock.instant())) {
            journal.record(request, null);
        }
        return request;
    }
}
