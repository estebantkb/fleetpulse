package app.fleetpulse.core.commands.adapters.web;

import app.fleetpulse.core.commands.adapters.web.CommandDtos.CommandInput;
import app.fleetpulse.core.commands.adapters.web.CommandDtos.CommandResponse;
import app.fleetpulse.core.commands.application.CancelCommandUseCase;
import app.fleetpulse.core.commands.application.ListCommandsUseCase;
import app.fleetpulse.core.commands.application.ReconfirmCommandUseCase;
import app.fleetpulse.core.commands.application.SendCommandUseCase;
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

/** Engine and door commands of a vehicle (US-12, Confluence 4.5 and 4.6). Thin: one use case per call. */
@RestController
@RequestMapping("/api/v1/vehicles/{vehicleId}/commands")
class CommandController {

    private final ListCommandsUseCase listCommands;
    private final SendCommandUseCase sendCommand;
    private final CancelCommandUseCase cancelCommand;
    private final ReconfirmCommandUseCase reconfirmCommand;
    private final CurrentUser currentUser;

    CommandController(ListCommandsUseCase listCommands, SendCommandUseCase sendCommand,
                      CancelCommandUseCase cancelCommand, ReconfirmCommandUseCase reconfirmCommand,
                      CurrentUser currentUser) {
        this.listCommands = listCommands;
        this.sendCommand = sendCommand;
        this.cancelCommand = cancelCommand;
        this.reconfirmCommand = reconfirmCommand;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<CommandResponse> list(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                               @PathVariable UUID vehicleId) {
        return listCommands.list(currentUser.id(authorization), vehicleId).stream()
                .map(CommandResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    CommandResponse send(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                         @PathVariable UUID vehicleId, @RequestBody CommandInput input) {
        return CommandResponse.of(sendCommand.send(currentUser.id(authorization), vehicleId, input.type(),
                input.reason(), input.confirmations()));
    }

    @PostMapping("/{commandId}/cancel")
    CommandResponse cancel(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                           @PathVariable UUID vehicleId, @PathVariable UUID commandId) {
        return CommandResponse.of(cancelCommand.cancel(currentUser.id(authorization), vehicleId, commandId));
    }

    @PostMapping("/{commandId}/reconfirm")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CommandResponse reconfirm(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                              @PathVariable UUID vehicleId, @PathVariable UUID commandId) {
        return CommandResponse.of(reconfirmCommand.reconfirm(currentUser.id(authorization), vehicleId, commandId));
    }
}
