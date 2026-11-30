package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoadCommandPort {

    Optional<VehicleCommand> findById(UUID commandId);

    /** Commands of a vehicle, newest first. */
    List<VehicleCommand> findByVehicle(UUID vehicleId);

    /** Engine stops that are PENDING and wait for the safe parked state. */
    List<VehicleCommand> findAwaitingSafeParking();
}
