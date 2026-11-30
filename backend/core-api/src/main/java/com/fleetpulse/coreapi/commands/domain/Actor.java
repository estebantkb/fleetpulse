package com.fleetpulse.coreapi.commands.domain;

import java.util.UUID;

/** The signed-in user as the commands module sees it (Keycloak role and engine permission). */
public record Actor(UUID userId, UUID accountId, Role role, boolean canStopEngineDirectly) {

    public enum Role { ACCOUNT_ADMIN, VEHICLE_OWNER, DRIVER }
}
