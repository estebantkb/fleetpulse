package com.fleetpulse.coreapi.commands.adapters.web;

import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.CommandResponse;
import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.DeviceResultInput;
import com.fleetpulse.coreapi.commands.application.VehicleCommandService;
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

    private final VehicleCommandService commands;

    DeviceResultController(VehicleCommandService commands) {
        this.commands = commands;
    }

    @PostMapping("/internal/v1/commands/{commandId}/device-result")
    CommandResponse deviceResult(@PathVariable UUID commandId, @RequestBody DeviceResultInput input) {
        return CommandResponse.of(commands.applyDeviceResult(commandId, input.accepted()));
    }
}
