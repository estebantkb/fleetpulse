package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.LoadCommandPort;
import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.util.List;
import java.util.UUID;

/** Command history of a vehicle for the admin, its owner and its driver (RN-05). */
public class ListCommandsUseCase {

    private final CommandLookup lookup;
    private final LoadCommandPort commands;

    public ListCommandsUseCase(CommandLookup lookup, LoadCommandPort commands) {
        this.lookup = lookup;
        this.commands = commands;
    }

    public List<VehicleCommand> list(UUID userId, UUID vehicleId) {
        CommandPolicy.checkCanView(lookup.actor(userId), lookup.vehicle(vehicleId));
        return commands.findByVehicle(vehicleId);
    }
}
