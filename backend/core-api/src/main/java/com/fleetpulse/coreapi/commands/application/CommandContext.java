package com.fleetpulse.coreapi.commands.application;

import com.fleetpulse.coreapi.commands.application.port.AppendAuditEventPort;
import com.fleetpulse.coreapi.commands.application.port.AuditEvent;
import com.fleetpulse.coreapi.commands.application.port.LoadActorPort;
import com.fleetpulse.coreapi.commands.application.port.LoadCommandTargetPort;
import com.fleetpulse.coreapi.commands.application.port.LoadLiveStatePort;
import com.fleetpulse.coreapi.commands.application.port.PublishCommandEventPort;
import com.fleetpulse.coreapi.commands.application.port.SaveCommandPort;
import com.fleetpulse.coreapi.commands.application.port.SaveEngineRequestPort;
import com.fleetpulse.coreapi.commands.domain.Actor;
import com.fleetpulse.coreapi.commands.domain.CommandException;
import com.fleetpulse.coreapi.commands.domain.CommandTarget;
import com.fleetpulse.coreapi.commands.domain.EngineRequest;
import com.fleetpulse.coreapi.commands.domain.LiveState;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Lookups and the "save, audit, publish" step shared by both services, so every transition is
 * recorded the same way (RN-10).
 */
public class CommandContext {

    private final LoadActorPort actors;
    private final LoadCommandTargetPort targets;
    private final LoadLiveStatePort liveStates;
    private final SaveCommandPort commands;
    private final SaveEngineRequestPort requests;
    private final AppendAuditEventPort audit;
    private final PublishCommandEventPort events;
    private final Clock clock;

    public CommandContext(LoadActorPort actors, LoadCommandTargetPort targets, LoadLiveStatePort liveStates,
                          SaveCommandPort commands, SaveEngineRequestPort requests, AppendAuditEventPort audit,
                          PublishCommandEventPort events, Clock clock) {
        this.actors = actors;
        this.targets = targets;
        this.liveStates = liveStates;
        this.commands = commands;
        this.requests = requests;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    Actor actor(UUID userId) {
        return actors.loadActor(userId)
                .orElseThrow(() -> CommandException.forbidden("UNKNOWN_USER", "The user is not registered"));
    }

    CommandTarget target(UUID vehicleId) {
        return targets.loadTarget(vehicleId)
                .orElseThrow(() -> CommandException.notFound("VEHICLE_NOT_FOUND", "Vehicle not found"));
    }

    LiveState liveState(UUID vehicleId) {
        return liveStates.loadLiveState(vehicleId);
    }

    Instant now() {
        return clock.instant();
    }

    /** Saves the command, appends its new status to the audit log and notifies the apps. */
    void record(VehicleCommand command, UUID userId) {
        commands.save(command);
        audit.append(new AuditEvent(command.id(), "COMMAND", command.vehicleId(), userId,
                command.type() + ":" + command.status(),
                command.reason() == null ? null : command.reason().value(),
                command.speedAtRequest(), now()));
        events.commandChanged(command);
    }

    /** Saves the request, appends its new status to the audit log and notifies the apps. */
    void record(EngineRequest request, UUID userId) {
        requests.save(request);
        audit.append(new AuditEvent(request.id(), "ENGINE_REQUEST", request.vehicleId(), userId,
                "ENGINE_REQUEST:" + request.status(), request.reason().value(), null, now()));
        events.engineRequestChanged(request);
    }

    /** Notifies a change that is not a status transition (the reconfirmation flag). */
    void publish(VehicleCommand command) {
        commands.save(command);
        events.commandChanged(command);
    }
}
