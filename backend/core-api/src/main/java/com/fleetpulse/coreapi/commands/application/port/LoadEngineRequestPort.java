package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.EngineRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoadEngineRequestPort {

    Optional<EngineRequest> findById(UUID requestId);

    /** WAITING requests of every account. */
    List<EngineRequest> findWaiting();
}
