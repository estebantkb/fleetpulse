package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.Actor;

import java.util.Optional;
import java.util.UUID;

/** Role, account and engine permission of a user (users module, Keycloak). */
public interface LoadActorPort {

    Optional<Actor> loadActor(UUID userId);
}
