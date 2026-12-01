package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.LoadActorPort;
import app.fleetpulse.core.commands.application.port.LoadCommandPort;
import app.fleetpulse.core.commands.application.port.LoadEngineRequestPort;
import app.fleetpulse.core.commands.application.port.LoadLiveStatePort;
import app.fleetpulse.core.commands.application.port.LoadVehiclePort;
import app.fleetpulse.core.commands.domain.Actor;
import app.fleetpulse.core.commands.domain.CommandException;
import app.fleetpulse.core.commands.domain.CommandTarget;
import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.LiveState;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.util.UUID;

/** Reads shared by the use cases, with the "not found" and "unknown user" answers in one place (DRY). */
public class CommandLookup {

    private final LoadActorPort actors;
    private final LoadVehiclePort vehicles;
    private final LoadLiveStatePort liveStates;
    private final LoadCommandPort commands;
    private final LoadEngineRequestPort requests;

    public CommandLookup(LoadActorPort actors, LoadVehiclePort vehicles, LoadLiveStatePort liveStates,
                         LoadCommandPort commands, LoadEngineRequestPort requests) {
        this.actors = actors;
        this.vehicles = vehicles;
        this.liveStates = liveStates;
        this.commands = commands;
        this.requests = requests;
    }

    Actor actor(UUID userId) {
        return actors.loadActor(userId)
                .orElseThrow(() -> CommandException.forbidden("UNKNOWN_USER", "The user is not registered"));
    }

    CommandTarget vehicle(UUID vehicleId) {
        return vehicles.loadVehicle(vehicleId)
                .orElseThrow(() -> CommandException.notFound("VEHICLE_NOT_FOUND", "Vehicle not found"));
    }

    LiveState liveState(UUID vehicleId) {
        return liveStates.loadLiveState(vehicleId);
    }

    VehicleCommand command(UUID commandId) {
        return commands.findById(commandId)
                .orElseThrow(() -> CommandException.notFound("COMMAND_NOT_FOUND", "Command not found"));
    }

    /** A command that belongs to the vehicle of the URL. */
    VehicleCommand command(UUID vehicleId, UUID commandId) {
        VehicleCommand command = command(commandId);
        if (!command.vehicleId().equals(vehicleId)) {
            throw CommandException.notFound("COMMAND_NOT_FOUND", "Command not found");
        }
        return command;
    }

    EngineRequest request(UUID requestId) {
        return requests.findById(requestId)
                .orElseThrow(() -> CommandException.notFound("REQUEST_NOT_FOUND", "Request not found"));
    }
}
