package app.fleetpulse.core.commands.adapters.web;

import app.fleetpulse.core.commands.adapters.web.CommandDtos.CommandResponse;
import app.fleetpulse.core.commands.adapters.web.CommandDtos.DeviceResultInput;
import app.fleetpulse.core.commands.application.RecordDeviceResultUseCase;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Answer of the Coban, reported by the GPS gateway. Internal: the API gateway only routes
 * {@code /api/**}, so this path is reachable only inside the compose network.
 */
@RestController
class DeviceResultController {

    private final RecordDeviceResultUseCase recordDeviceResult;

    DeviceResultController(RecordDeviceResultUseCase recordDeviceResult) {
        this.recordDeviceResult = recordDeviceResult;
    }

    @PostMapping("/internal/v1/commands/{commandId}/device-result")
    CommandResponse deviceResult(@PathVariable UUID commandId, @RequestBody DeviceResultInput input) {
        return CommandResponse.of(recordDeviceResult.record(commandId, input.accepted()));
    }
}
