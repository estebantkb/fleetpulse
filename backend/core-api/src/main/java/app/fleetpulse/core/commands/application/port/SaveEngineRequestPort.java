package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.EngineRequest;

/** Stores an engine stop request (table {@code engine_request}). */
public interface SaveEngineRequestPort {

    void save(EngineRequest request);
}
