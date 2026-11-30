package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.CommandTarget;

import java.util.Optional;
import java.util.UUID;

/** Account, owner, driver and device of a vehicle (fleet module). */
public interface LoadVehiclePort {

    Optional<CommandTarget> loadVehicle(UUID vehicleId);
}
