package com.fleetpulse.coreapi.commands.adapters.web;

import com.fleetpulse.coreapi.commands.domain.CommandStatus;
import com.fleetpulse.coreapi.commands.domain.CommandType;
import com.fleetpulse.coreapi.commands.domain.EngineRequest;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.time.Instant;
import java.util.UUID;

/** Request and response bodies of 4.6 (schemas CommandInput, Command and EngineRequest). */
final class CommandDtos {

    private CommandDtos() {
    }

    record CommandInput(CommandType type, String reason, int confirmations) {
    }

    record EngineRequestInput(String reason) {
    }

    record ApprovalInput(int confirmations) {
    }

    record DeviceResultInput(boolean accepted) {
    }

    record CommandResponse(UUID id, UUID vehicleId, CommandType type, CommandStatus status, UUID userId,
                           String reason, double speedAtRequest, boolean reconfirmationRequired,
                           UUID engineRequestId, Instant createdAt, Instant resultAt) {

        static CommandResponse of(VehicleCommand command) {
            return new CommandResponse(command.id(), command.vehicleId(), command.type(), command.status(),
                    command.userId(), command.reason() == null ? null : command.reason().value(),
                    command.speedAtRequest(), command.reconfirmationRequired(), command.engineRequestId(),
                    command.createdAt(), command.resultAt());
        }
    }

    record EngineRequestResponse(UUID id, UUID vehicleId, String reason, EngineRequest.Status status,
                                 UUID requestedBy, UUID answeredBy, Instant createdAt, Instant expiresAt,
                                 Instant answeredAt) {

        static EngineRequestResponse of(EngineRequest request) {
            return new EngineRequestResponse(request.id(), request.vehicleId(), request.reason().value(),
                    request.status(), request.requestedBy(), request.answeredBy(), request.createdAt(),
                    request.expiresAt(), request.answeredAt());
        }
    }

    /** Common error format of 4.6. */
    record ApiError(String code, String message, Object details) {
    }
}
