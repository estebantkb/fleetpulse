package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.EngineRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoadEngineRequestPort {

    Optional<EngineRequest> findById(UUID requestId);

    /** WAITING requests of every account. */
    List<EngineRequest> findWaiting();
}
