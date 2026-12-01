package app.fleetpulse.core.commands.adapters.web;

import app.fleetpulse.core.commands.adapters.web.CommandDtos.ApprovalInput;
import app.fleetpulse.core.commands.adapters.web.CommandDtos.CommandResponse;
import app.fleetpulse.core.commands.adapters.web.CommandDtos.EngineRequestInput;
import app.fleetpulse.core.commands.adapters.web.CommandDtos.EngineRequestResponse;
import app.fleetpulse.core.commands.application.AnswerEngineRequestUseCase;
import app.fleetpulse.core.commands.application.ListEngineRequestsUseCase;
import app.fleetpulse.core.commands.application.RequestEngineStopUseCase;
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

/** Engine stop requests of drivers without the direct permission (US-13, Confluence 4.5 B). */
@RestController
@RequestMapping("/api/v1")
class EngineRequestController {

    private final RequestEngineStopUseCase requestStop;
    private final ListEngineRequestsUseCase listRequests;
    private final AnswerEngineRequestUseCase answerRequest;
    private final CurrentUser currentUser;

    EngineRequestController(RequestEngineStopUseCase requestStop, ListEngineRequestsUseCase listRequests,
                            AnswerEngineRequestUseCase answerRequest, CurrentUser currentUser) {
        this.requestStop = requestStop;
        this.listRequests = listRequests;
        this.answerRequest = answerRequest;
        this.currentUser = currentUser;
    }

    @PostMapping("/vehicles/{vehicleId}/engine-requests")
    @ResponseStatus(HttpStatus.CREATED)
    EngineRequestResponse request(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                  @PathVariable UUID vehicleId, @RequestBody EngineRequestInput input) {
        return EngineRequestResponse.of(requestStop.request(currentUser.id(authorization), vehicleId, input.reason()));
    }

    @GetMapping("/engine-requests")
    List<EngineRequestResponse> waiting(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return listRequests.listWaiting(currentUser.id(authorization)).stream()
                .map(EngineRequestResponse::of).toList();
    }

    @PostMapping("/engine-requests/{requestId}/approve")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CommandResponse approve(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                            @PathVariable UUID requestId, @RequestBody ApprovalInput input) {
        return CommandResponse.of(answerRequest.approve(currentUser.id(authorization), requestId,
                input.confirmations()));
    }

    @PostMapping("/engine-requests/{requestId}/reject")
    EngineRequestResponse reject(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                 @PathVariable UUID requestId) {
        return EngineRequestResponse.of(answerRequest.reject(currentUser.id(authorization), requestId));
    }
}
