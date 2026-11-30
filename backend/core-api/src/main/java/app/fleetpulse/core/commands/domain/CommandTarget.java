package app.fleetpulse.core.commands.domain;

import java.util.UUID;

/**
 * The vehicle data the commands module needs: its account, who answers for it (RN-04) and
 * whether a Coban device is installed. Owner and driver may be null.
 */
public record CommandTarget(UUID vehicleId, UUID accountId, UUID ownerId, UUID driverId, boolean hasCoban) {

    /** Only a Coban with relay executes commands; a phone only reports positions (RN-23). */
    public boolean canReceiveCommands() {
        return hasCoban;
    }
}
