package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.VehicleCommand;

/** Stores the operational state of a command (table {@code vehicle_command}). */
public interface SaveCommandPort {

    void save(VehicleCommand command);
}
