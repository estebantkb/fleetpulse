package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.CommandTarget;

import java.util.Optional;
import java.util.UUID;

/** Account, owner, driver and device of a vehicle (fleet module). */
public interface LoadCommandTargetPort {

    Optional<CommandTarget> loadTarget(UUID vehicleId);
}
