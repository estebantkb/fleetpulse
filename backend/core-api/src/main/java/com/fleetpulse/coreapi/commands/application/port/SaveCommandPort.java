package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

/** Stores the operational state of a command (table {@code vehicle_command}). */
public interface SaveCommandPort {

    void save(VehicleCommand command);
}
