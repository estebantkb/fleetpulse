package com.fleetpulse.coreapi.application.port.out;

import com.fleetpulse.coreapi.domain.user.ManagedUser;
import com.fleetpulse.coreapi.domain.user.NewUser;
import java.util.List;
import java.util.UUID;

/** The profiles of the users ({@code user_profile}) and their vehicles. */
public interface UserDirectoryPort {
    boolean emailExists(String email);

    boolean vehiclesBelongTo(List<UUID> vehicleIds, UUID accountId);

    /** Saves the profile and assigns the vehicles to the user, in one transaction. */
    ManagedUser save(UUID accountId, String keycloakId, NewUser user);
}
