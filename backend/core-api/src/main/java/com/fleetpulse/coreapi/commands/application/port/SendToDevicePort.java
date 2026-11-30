package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

/** Hands an authorized command to the GPS gateway, which sends the GPS103 message to the Coban. */
public interface SendToDevicePort {

    void send(VehicleCommand command);
}
