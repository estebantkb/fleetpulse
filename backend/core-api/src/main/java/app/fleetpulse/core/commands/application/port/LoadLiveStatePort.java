package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.LiveState;

import java.util.UUID;

/** Live state of the device of a vehicle (tracking module, Redis). Unknown when never reported. */
public interface LoadLiveStatePort {

    LiveState loadLiveState(UUID vehicleId);
}
