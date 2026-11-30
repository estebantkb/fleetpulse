package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.AppendAuditEventPort;
import app.fleetpulse.core.commands.application.port.AuditEvent;
import app.fleetpulse.core.commands.application.port.PublishCommandEventPort;
import app.fleetpulse.core.commands.application.port.SaveCommandPort;
import app.fleetpulse.core.commands.application.port.SaveEngineRequestPort;
import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.util.UUID;

/**
 * Records every transition the same way: save the state, append it to the immutable audit log
 * (RN-10) and notify the apps. Used by all use cases so no transition skips the audit (DRY).
 */
public class CommandJournal {

    private final SaveCommandPort commands;
    private final SaveEngineRequestPort requests;
    private final AppendAuditEventPort audit;
    private final PublishCommandEventPort events;
    private final Clock clock;

    public CommandJournal(SaveCommandPort commands, SaveEngineRequestPort requests, AppendAuditEventPort audit,
                          PublishCommandEventPort events, Clock clock) {
        this.commands = commands;
        this.requests = requests;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    /** @param userId who caused the transition; null when the system did (device answer timeout, expiry) */
    void record(VehicleCommand command, UUID userId) {
        commands.save(command);
        audit.append(new AuditEvent(command.id(), "COMMAND", command.vehicleId(), userId,
                command.type() + ":" + command.status(),
                command.reason() == null ? null : command.reason().value(),
                command.speedAtRequest(), clock.instant()));
        events.commandChanged(command);
    }

    void record(EngineRequest request, UUID userId) {
        requests.save(request);
        audit.append(new AuditEvent(request.id(), "ENGINE_REQUEST", request.vehicleId(), userId,
                "ENGINE_REQUEST:" + request.status(), request.reason().value(), null, clock.instant()));
        events.engineRequestChanged(request);
    }

    /** A change that is not a status transition (the reconfirmation flag): saved and notified, not audited. */
    void publish(VehicleCommand command) {
        commands.save(command);
        events.commandChanged(command);
    }
}
