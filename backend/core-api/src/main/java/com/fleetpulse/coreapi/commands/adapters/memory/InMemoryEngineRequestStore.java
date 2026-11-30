package com.fleetpulse.coreapi.commands.adapters.memory;

import com.fleetpulse.coreapi.commands.application.port.LoadEngineRequestPort;
import com.fleetpulse.coreapi.commands.application.port.SaveEngineRequestPort;
import com.fleetpulse.coreapi.commands.domain.EngineRequest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Temporary store of {@code engine_request} until the Core API is connected to PostgreSQL (FTW-43). */
public class InMemoryEngineRequestStore implements SaveEngineRequestPort, LoadEngineRequestPort {

    private final Map<UUID, EngineRequest> requests = new ConcurrentHashMap<>();

    @Override
    public void save(EngineRequest request) {
        requests.put(request.id(), request);
    }

    @Override
    public Optional<EngineRequest> findById(UUID requestId) {
        return Optional.ofNullable(requests.get(requestId));
    }

    @Override
    public List<EngineRequest> findWaiting() {
        return requests.values().stream()
                .filter(request -> request.status() == EngineRequest.Status.WAITING)
                .toList();
    }
}
