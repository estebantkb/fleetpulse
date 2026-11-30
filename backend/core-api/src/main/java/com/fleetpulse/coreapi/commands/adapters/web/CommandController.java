package com.fleetpulse.coreapi.commands.adapters.web;

import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.CommandInput;
import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.CommandResponse;
import com.fleetpulse.coreapi.commands.application.VehicleCommandService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Engine and door commands of a vehicle (US-12, Confluence 4.5 and 4.6). */
@RestController
@RequestMapping("/api/v1/vehicles/{vehicleId}/commands")
class CommandController {

    private final VehicleCommandService commands;
    private final CurrentUser currentUser;

    CommandController(VehicleCommandService commands, CurrentUser currentUser) {
        this.commands = commands;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<CommandResponse> list(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                               @PathVariable UUID vehicleId) {
        return commands.list(currentUser.id(authorization), vehicleId).stream().map(CommandResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    CommandResponse send(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                         @PathVariable UUID vehicleId, @RequestBody CommandInput input) {
        return CommandResponse.of(commands.send(currentUser.id(authorization), vehicleId, input.type(),
                input.reason(), input.confirmations()));
    }

    @PostMapping("/{commandId}/cancel")
    CommandResponse cancel(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                           @PathVariable UUID vehicleId, @PathVariable UUID commandId) {
        return CommandResponse.of(commands.cancel(currentUser.id(authorization), vehicleId, commandId));
    }

    @PostMapping("/{commandId}/reconfirm")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CommandResponse reconfirm(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                              @PathVariable UUID vehicleId, @PathVariable UUID commandId) {
        return CommandResponse.of(commands.reconfirm(currentUser.id(authorization), vehicleId, commandId));
    }
}
