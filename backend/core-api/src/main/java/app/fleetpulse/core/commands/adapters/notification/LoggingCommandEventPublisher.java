package app.fleetpulse.core.commands.adapters.notification;

import app.fleetpulse.core.commands.application.port.PublishCommandEventPort;
import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.VehicleCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Logs the live updates until the WebSocket channels exist (FTW-60). No reasons or personal data. */
@Component
class LoggingCommandEventPublisher implements PublishCommandEventPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingCommandEventPublisher.class);

    @Override
    public void commandChanged(VehicleCommand command) {
        log.info("vehicle.{}.commands: command {} {} {} reconfirmationRequired={}", command.vehicleId(),
                command.id(), command.type(), command.status(), command.reconfirmationRequired());
    }

    @Override
    public void engineRequestChanged(EngineRequest request) {
        log.info("account.{}.engine-requests: request {} for vehicle {} {}", request.accountId(),
                request.id(), request.vehicleId(), request.status());
    }
}
