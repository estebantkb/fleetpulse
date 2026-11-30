package com.fleetpulse.coreapi.commands.adapters.device;

import com.fleetpulse.coreapi.commands.application.port.SendToDevicePort;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Logs the command the GPS gateway would send to the Coban. The HTTP call to the GPS gateway and
 * the GPS103 messages and timeout come with the field test (FTW-99); the device answer arrives on
 * {@code /internal/v1/commands/{id}/device-result}.
 */
@Component
class LoggingDeviceGateway implements SendToDevicePort {

    private static final Logger log = LoggerFactory.getLogger(LoggingDeviceGateway.class);

    @Override
    public void send(VehicleCommand command) {
        log.info("Command {} {} for vehicle {} handed to the GPS gateway",
                command.id(), command.type(), command.vehicleId());
    }
}
