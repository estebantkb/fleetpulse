package com.fleetpulse.coreapi.commands.application;

import com.fleetpulse.coreapi.commands.application.port.LoadEngineRequestPort;
import com.fleetpulse.coreapi.commands.domain.Actor;
import com.fleetpulse.coreapi.commands.domain.CommandException;
import com.fleetpulse.coreapi.commands.domain.CommandPolicy;
import com.fleetpulse.coreapi.commands.domain.CommandTarget;
import com.fleetpulse.coreapi.commands.domain.EngineRequest;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.util.List;
import java.util.UUID;

/** Use cases of US-13: a driver without permission asks for the engine stop; admin or owner answers. */
public class EngineRequestService {

    private final CommandContext context;
    private final LoadEngineRequestPort requests;
    private final VehicleCommandService commands;

    public EngineRequestService(CommandContext context, LoadEngineRequestPort requests,
                                VehicleCommandService commands) {
        this.context = context;
        this.requests = requests;
        this.commands = commands;
    }

    public EngineRequest request(UUID driverId, UUID vehicleId, String reason) {
        CommandTarget target = context.target(vehicleId);
        CommandPolicy.checkCanRequestStop(context.actor(driverId), target);

        EngineRequest request = EngineRequest.open(target, driverId, reason, context.now());
        context.record(request, driverId);
        return request;
    }

    /** WAITING requests the user can answer. */
    public List<EngineRequest> listWaiting(UUID userId) {
        Actor actor = context.actor(userId);
        return requests.findWaiting().stream()
                .filter(request -> CommandPolicy.canAnswerRequest(actor, context.target(request.vehicleId())))
                .toList();
    }

    /** Approves with two confirmations and creates the PENDING engine stop (continues as US-12). */
    public VehicleCommand approve(UUID approverId, UUID requestId, int confirmations) {
        Actor approver = context.actor(approverId);
        EngineRequest request = waitingRequest(approver, requestId);
        CommandTarget target = context.target(request.vehicleId());
        CommandPolicy.checkCanCommand(approver, target);

        request.approve(approverId, confirmations, context.now());
        VehicleCommand command = commands.startApprovedStop(approver, target, request);
        context.record(request, approverId);
        return command;
    }

    public EngineRequest reject(UUID approverId, UUID requestId) {
        Actor approver = context.actor(approverId);
        EngineRequest request = waitingRequest(approver, requestId);

        request.reject(approverId, context.now());
        context.record(request, approverId);
        return request;
    }

    /**
     * Expires every WAITING request older than 10 minutes.
     *
     * @return how many requests expired
     */
    public int expireDue() {
        int expired = 0;
        for (EngineRequest request : requests.findWaiting()) {
            if (request.expireIfDue(context.now())) {
                context.record(request, null);
                expired++;
            }
        }
        return expired;
    }

    private EngineRequest waitingRequest(Actor approver, UUID requestId) {
        EngineRequest request = requests.findById(requestId)
                .orElseThrow(() -> CommandException.notFound("REQUEST_NOT_FOUND", "Request not found"));
        CommandPolicy.checkCanAnswerRequest(approver, context.target(request.vehicleId()));
        if (request.expireIfDue(context.now())) {
            context.record(request, null);
        }
        return request;
    }
}
