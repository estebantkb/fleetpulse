package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.VehicleCommand;

/** Hands an authorized command to the GPS gateway, which sends the GPS103 message to the Coban. */
public interface SendToDevicePort {

    void send(VehicleCommand command);
}
