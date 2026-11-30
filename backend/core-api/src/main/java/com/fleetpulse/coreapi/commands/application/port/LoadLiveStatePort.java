package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.LiveState;

import java.util.UUID;

/** Live state of the device of a vehicle (tracking module, Redis). Unknown when never reported. */
public interface LoadLiveStatePort {

    LiveState loadLiveState(UUID vehicleId);
}
