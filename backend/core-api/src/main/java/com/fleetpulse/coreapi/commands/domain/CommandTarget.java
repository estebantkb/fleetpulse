package com.fleetpulse.coreapi.commands.domain;

import java.util.UUID;

/**
 * The vehicle data the commands module needs: its account, who answers for it (RN-04) and
 * whether a Coban device is installed (RN-23). Owner and driver may be null.
 */
public record CommandTarget(UUID vehicleId, UUID accountId, UUID ownerId, UUID driverId, boolean hasCoban) {
}
