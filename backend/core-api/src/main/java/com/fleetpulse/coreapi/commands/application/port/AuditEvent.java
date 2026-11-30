package com.fleetpulse.coreapi.commands.application.port;

import java.time.Instant;
import java.util.UUID;

/**
 * One transition of a command or a request, with the data RN-10 asks for: user, time, reason,
 * speed and result. {@code speedKmh} is null for requests.
 */
public record AuditEvent(UUID entityId, String entityType, UUID vehicleId, UUID userId, String action,
                         String reason, Double speedKmh, Instant at) {
}
