package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.EngineRequest;

/** Stores an engine stop request (table {@code engine_request}). */
public interface SaveEngineRequestPort {

    void save(EngineRequest request);
}
