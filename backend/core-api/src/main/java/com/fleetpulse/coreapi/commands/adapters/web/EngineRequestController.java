package com.fleetpulse.coreapi.commands.adapters.web;

import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.ApprovalInput;
import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.CommandResponse;
import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.EngineRequestInput;
import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.EngineRequestResponse;
import com.fleetpulse.coreapi.commands.application.EngineRequestService;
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

    private final EngineRequestService requests;
    private final CurrentUser currentUser;

    EngineRequestController(EngineRequestService requests, CurrentUser currentUser) {
        this.requests = requests;
        this.currentUser = currentUser;
    }

    @PostMapping("/vehicles/{vehicleId}/engine-requests")
    @ResponseStatus(HttpStatus.CREATED)
    EngineRequestResponse request(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                  @PathVariable UUID vehicleId, @RequestBody EngineRequestInput input) {
        return EngineRequestResponse.of(requests.request(currentUser.id(authorization), vehicleId, input.reason()));
    }

    @GetMapping("/engine-requests")
    List<EngineRequestResponse> waiting(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return requests.listWaiting(currentUser.id(authorization)).stream().map(EngineRequestResponse::of).toList();
    }

    @PostMapping("/engine-requests/{requestId}/approve")
    @ResponseStatus(HttpStatus.ACCEPTED)
    CommandResponse approve(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                            @PathVariable UUID requestId, @RequestBody ApprovalInput input) {
        return CommandResponse.of(requests.approve(currentUser.id(authorization), requestId, input.confirmations()));
    }

    @PostMapping("/engine-requests/{requestId}/reject")
    EngineRequestResponse reject(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                 @PathVariable UUID requestId) {
        return EngineRequestResponse.of(requests.reject(currentUser.id(authorization), requestId));
    }
}
